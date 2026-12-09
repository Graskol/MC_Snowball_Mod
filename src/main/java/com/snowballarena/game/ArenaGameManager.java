package com.snowballarena.game;

import com.snowballarena.entity.AirDropEntity;
import com.snowballarena.entity.GiantTntEntity;
import com.snowballarena.item.MysteryFireworkItem;
import com.snowballarena.item.SkyLadderItem;
import com.snowballarena.map.ArenaMapType;
import com.snowballarena.map.LobbyBuilder;
import com.snowballarena.map.MapBlueprint;
import com.snowballarena.network.ArenaEffectPacket;
import com.snowballarena.network.ModNetwork;
import com.snowballarena.network.SyncPlayerStatePacket;
import com.snowballarena.registry.ModDimensions;
import com.snowballarena.registry.ModItems;
import com.snowballarena.world.BatchBlockBreaker;
import com.snowballarena.world.FastBlockPlacer;
import com.snowballarena.world.PackedBlockPool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class ArenaGameManager {
    public enum Phase {
        LOBBY,
        COUNTDOWN,
        RUNNING,
        CELEBRATING
    }

    public static final int AIRDROP_BEACON_FIREWORK_COUNT = 10;
    public static final int COYOTE_SERVER_AIR_TOLERANCE_TICKS = 10;
    public static final int RECONNECT_GRACE_TICKS = 300;
    public static final int LOGIN_TELEPORT_DELAY_TICKS = 6;

    private static final Map<MinecraftServer, ArenaGameManager> INSTANCES = new HashMap<>();

    private final MinecraftServer server;
    private final ArenaConfig config = new ArenaConfig();
    private final Random random = new Random();

    private Phase phase = Phase.LOBBY;
    private boolean lobbyBuilt = false;
    private boolean rulesConfigured = false;
    private final Set<ResourceKey<Level>> coldSweptDimensions = new HashSet<>();

    @Nullable
    private ArenaMapType selectedLobbyMap = null; // null = random
    private ArenaMapType activeMap = ArenaMapType.SNOWBALL;

    private PackedBlockPool aliveBlocks = new PackedBlockPool();
    private int initialBlockCount = 1;
    private int currentMapMaxY = 135;
    private int currentMapSpan = 84;
    private List<BlockPos> currentSpawns = Collections.emptyList();

    private static final AABB LOBBY_VEHICLE_AABB = new AABB(-90.0, 70.0, 170.0, 100.0, 165.0, 390.0);
    private final BatchBlockBreaker batchBlockBreaker = new BatchBlockBreaker();
    private final ServerVolleyPool serverVolleyPool = new ServerVolleyPool();
    private int lastSyncedRemainingPct = 100;

    // Per-tick primitive cache of alive opponents' feet positions for zero-alloc sabotage checks
    private int aliveFootCount = 0;
    private ServerPlayer[] cachedAlivePlayers = new ServerPlayer[32];
    private ArenaPlayerState[] cachedAliveStates = new ArenaPlayerState[32];
    private int[] cachedFootX = new int[32];
    private int[] cachedFootY = new int[32];
    private int[] cachedFootZ = new int[32];
    private int[] cachedLastX = new int[32];
    private int[] cachedLastY = new int[32];
    private int[] cachedLastZ = new int[32];
    private int[] cachedLastTick = new int[32];
    private boolean[] cachedHasLast = new boolean[32];

    private static final class LobbyParkourState {
        int checkpointIndex = -1;
        long startTick = -1;
        boolean finished = false;
        int maxBoatMilestone = 0;
        int maxBoatMeters = 0;
    }

    private static final class ActiveSkyLadder {
        final UUID ownerUuid;
        final ServerLevel level;
        final int axisX;
        final int startY;
        final int axisZ;
        final Direction dir;
        final int totalSteps;
        int nextStep = 0;

        ActiveSkyLadder(UUID ownerUuid, ServerLevel level, int axisX, int startY, int axisZ, Direction dir, int totalSteps) {
            this.ownerUuid = ownerUuid;
            this.level = level;
            this.axisX = axisX;
            this.startY = startY;
            this.axisZ = axisZ;
            this.dir = dir;
            this.totalSteps = totalSteps;
        }
    }

    private static final class DisconnectedGraceEntry {
        int remainingTicks;
        final Vec3 savedPos;
        final float savedYaw;
        final float savedPitch;
        boolean reconnecting = false;

        DisconnectedGraceEntry(int remainingTicks, Vec3 savedPos, float savedYaw, float savedPitch) {
            this.remainingTicks = remainingTicks;
            this.savedPos = savedPos;
            this.savedYaw = savedYaw;
            this.savedPitch = savedPitch;
        }
    }

    private static final class LandingFireworkBeacon {
        final ServerLevel level;
        final UUID dropUuid;
        Vec3 lastPos;
        int remaining;
        int cooldownTicks;

        LandingFireworkBeacon(ServerLevel level, AirDropEntity drop) {
            this.level = level;
            this.dropUuid = drop.getUUID();
            this.lastPos = drop.position();
            this.remaining = AIRDROP_BEACON_FIREWORK_COUNT;
            this.cooldownTicks = 0;
        }
    }

    private static final Block[] SKY_LADDER_STAIRS = {
            Blocks.OAK_STAIRS, Blocks.SPRUCE_STAIRS, Blocks.BIRCH_STAIRS, Blocks.JUNGLE_STAIRS,
            Blocks.ACACIA_STAIRS, Blocks.DARK_OAK_STAIRS, Blocks.CRIMSON_STAIRS, Blocks.WARPED_STAIRS,
            Blocks.CHERRY_STAIRS, Blocks.BAMBOO_STAIRS, Blocks.COBBLESTONE_STAIRS, Blocks.STONE_BRICK_STAIRS,
            Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.BRICK_STAIRS, Blocks.SANDSTONE_STAIRS,
            Blocks.RED_SANDSTONE_STAIRS, Blocks.PURPUR_STAIRS, Blocks.QUARTZ_STAIRS, Blocks.NETHER_BRICK_STAIRS,
            Blocks.RED_NETHER_BRICK_STAIRS, Blocks.PRISMARINE_BRICK_STAIRS
    };

    private static final Block[] SKY_LADDER_SUPPORT_BLOCKS = {
            Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS, Blocks.JUNGLE_PLANKS,
            Blocks.ACACIA_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.CRIMSON_PLANKS, Blocks.WARPED_PLANKS,
            Blocks.CHERRY_PLANKS, Blocks.BAMBOO_MOSAIC, Blocks.OAK_LOG, Blocks.BIRCH_LOG,
            Blocks.DEEPSLATE_TILES, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE,
            Blocks.PURPUR_BLOCK, Blocks.END_STONE_BRICKS, Blocks.AMETHYST_BLOCK, Blocks.HONEYCOMB_BLOCK,
            Blocks.COPPER_BLOCK, Blocks.OXIDIZED_COPPER, Blocks.MOSS_BLOCK, Blocks.CYAN_CONCRETE,
            Blocks.MAGENTA_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.SHROOMLIGHT, Blocks.OCHRE_FROGLIGHT
    };

    private final Map<UUID, ArenaPlayerState> playerStates = new HashMap<>();
    private final Map<UUID, Vec3> countdownAnchorPos = new HashMap<>();
    private final Map<UUID, LobbyParkourState> lobbyParkourStates = new HashMap<>();
    private final Map<UUID, Integer> fireworkUses = new HashMap<>();
    private final Map<UUID, Long> lastThrowServerTick = new HashMap<>();
    private final Map<UUID, Integer> pendingLoginTeleports = new HashMap<>();
    private final Map<UUID, DisconnectedGraceEntry> disconnectedGrace = new HashMap<>();
    private final Map<UUID, UUID> activeFlyingTnt = new HashMap<>();
    private final Map<UUID, Long> lastTntLaunchTick = new HashMap<>();
    private final List<LandingFireworkBeacon> activeDropBeacons = new ArrayList<>();
    private final List<ActiveSkyLadder> activeSkyLadders = new ArrayList<>();

    private final List<Integer> scheduledDropTicks = new ArrayList<>();
    private int nextDropIndex = 0;

    private int countdownTicks = 0;
    private int matchTicks = 0;
    private int shatterPacketsThisTick = 0;
    private int currentSupplyIntervalTicks = 600;
    private int nextSupplyTick = 600;
    private int celebratingTicks = 0;
    private int nextElimOrder = 1;
    private int totalParticipants = 0;
    private boolean soloPractice = false;

    private String victoryWinnerName = "";
    private UUID victoryWinnerUuid = null;

    private ArenaGameManager(MinecraftServer server) {
        this.server = server;
    }

    public static synchronized ArenaGameManager get(MinecraftServer server) {
        return INSTANCES.computeIfAbsent(server, ArenaGameManager::new);
    }

    public static synchronized void clearServer(MinecraftServer server) {
        ArenaGameManager mgr = INSTANCES.remove(server);
        if (mgr != null) {
            mgr.serverVolleyPool.clear();
            mgr.batchBlockBreaker.clear();
            mgr.pendingLoginTeleports.clear();
            mgr.disconnectedGrace.clear();
        }
        FastBlockPlacer.clearPendingLightSync();
    }

    public ArenaConfig getConfig() {
        return config;
    }

    public Phase getPhase() {
        return phase;
    }

    public boolean isManagedLevel(Level level) {
        ResourceKey<Level> key = level.dimension();
        return key.equals(ModDimensions.ARENA) || key.equals(ModDimensions.ARENA_SNOW);
    }

    public boolean isHost(ServerPlayer player) {
        return player.hasPermissions(2) || server.isSingleplayerOwner(player.getGameProfile());
    }

    public void onServerStarted() {
        configureServerAndRules();
        ensureLobbyBuilt();
    }

    private void configureServerAndRules() {
        if (rulesConfigured) {
            return;
        }
        rulesConfigured = true;
        server.setFlightAllowed(true);
        GameRules rules = server.getGameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
        rules.getRule(GameRules.RULE_DOENTITYDROPS).set(false, server);
        rules.getRule(GameRules.RULE_DOBLOCKDROPS).set(false, server);
        rules.getRule(GameRules.RULE_SNOW_ACCUMULATION_HEIGHT).set(0, server);
        rules.getRule(GameRules.RULE_FALL_DAMAGE).set(false, server);
        rules.getRule(GameRules.RULE_KEEPINVENTORY).set(true, server);
        rules.getRule(GameRules.RULE_RANDOMTICKING).set(0, server);
        rules.getRule(GameRules.RULE_DOFIRETICK).set(false, server);

        applyWorldAtmosphere(6000L, false);
    }

    private void applyWorldAtmosphere(long dayTime, boolean raining) {
        ServerLevel overworld = server.overworld();
        overworld.setDayTime(dayTime);
        if (raining) {
            overworld.setWeatherParameters(0, 24000 * 10, true, false);
        } else {
            overworld.setWeatherParameters(24000 * 10, 0, false, false);
        }

        float rainLevel = raining ? 1.0F : 0.0F;
        overworld.setRainLevel(rainLevel);
        for (ResourceKey<Level> key : List.of(ModDimensions.ARENA, ModDimensions.ARENA_SNOW)) {
            ServerLevel lvl = server.getLevel(key);
            if (lvl != null) {
                lvl.setRainLevel(rainLevel);
            }
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendAtmosphereToPlayer(player, dayTime, raining);
        }
    }

    private void sendAtmosphereToPlayer(ServerPlayer player, long dayTime, boolean raining) {
        if (player.hasDisconnected()) {
            return;
        }
        long gameTime = server.overworld().getGameTime();
        float rainLevel = raining ? 1.0F : 0.0F;
        player.connection.send(new ClientboundSetTimePacket(gameTime, dayTime, false));
        player.connection.send(new ClientboundGameEventPacket(
                raining ? ClientboundGameEventPacket.START_RAINING : ClientboundGameEventPacket.STOP_RAINING,
                0.0F));
        player.connection.send(new ClientboundGameEventPacket(
                ClientboundGameEventPacket.RAIN_LEVEL_CHANGE,
                rainLevel));
    }

    public void ensureLobbyBuilt() {
        if (lobbyBuilt) {
            return;
        }
        ServerLevel arena = server.getLevel(ModDimensions.ARENA);
        if (arena == null) {
            return;
        }
        FastBlockPlacer.clearNonAirInBounds(arena, -82, 82, 171, 96, 156, 384);
        FastBlockPlacer.applyBlueprint(arena, LobbyBuilder.build());
        lobbyBuilt = true;
        populateLobbyChests(arena);
        maintainLobbyMinecart();
    }

    public void onPlayerLogin(ServerPlayer player) {
        configureServerAndRules();
        ensureLobbyBuilt();
        DisconnectedGraceEntry grace = disconnectedGrace.get(player.getUUID());
        if (grace != null) {
            grace.reconnecting = true;
        }
        pendingLoginTeleports.put(player.getUUID(), LOGIN_TELEPORT_DELAY_TICKS);
    }

    private void tickPendingLoginTeleports() {
        if (pendingLoginTeleports.isEmpty()) {
            return;
        }
        var it = pendingLoginTeleports.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> entry = it.next();
            int left = entry.getValue() - 1;
            if (left <= 0) {
                UUID id = entry.getKey();
                it.remove();
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null && !player.hasDisconnected()) {
                    completeDeferredPlayerLogin(player);
                }
            } else {
                entry.setValue(left);
            }
        }
    }

    private void completeDeferredPlayerLogin(ServerPlayer player) {
        if (phase == Phase.LOBBY) {
            sendToLobby(player);
            sendAtmosphereToPlayer(player, 6000L, false);
            return;
        }
        UUID id = player.getUUID();
        DisconnectedGraceEntry grace = disconnectedGrace.remove(id);
        ArenaPlayerState existing = playerStates.get(id);
        ServerLevel arenaLevel = server.getLevel(activeMap.getDimension());

        if (grace != null && existing != null && existing.isAlive()
                && (phase == Phase.COUNTDOWN || phase == Phase.RUNNING) && arenaLevel != null) {
            player.stopRiding();
            player.stopFallFlying();
            player.setGameMode(GameType.ADVENTURE);
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
            enforceArenaInventory(player);

            if (phase == Phase.COUNTDOWN) {
                Vec3 pos = countdownAnchorPos.getOrDefault(id, grace.savedPos);
                player.teleportTo(arenaLevel, pos.x, pos.y, pos.z, grace.savedYaw, grace.savedPitch);
            } else {
                boolean safeSpot = false;
                if (grace.savedPos.y >= activeMap.getDeathY() + 2.0) {
                    int bx = Mth.floor(grace.savedPos.x);
                    int by = Mth.floor(grace.savedPos.y);
                    int bz = Mth.floor(grace.savedPos.z);
                    for (int dy = 0; dy >= -2; dy--) {
                        BlockPos check = new BlockPos(bx, by + dy, bz);
                        if (!arenaLevel.getBlockState(check).getCollisionShape(arenaLevel, check).isEmpty()) {
                            safeSpot = true;
                            break;
                        }
                    }
                }
                if (safeSpot) {
                    player.teleportTo(arenaLevel, grace.savedPos.x, grace.savedPos.y, grace.savedPos.z,
                            grace.savedYaw, grace.savedPitch);
                } else {
                    teleportToRandomAliveSurface(player);
                }
            }
            existing.updateLastStood(player.blockPosition().below(), matchTicks);
            sendAtmosphereToPlayer(player, activeMap.getDayTime(), activeMap.isRaining());
            broadcastSyncAll();
            return;
        }

        ArenaPlayerState state = playerStates.computeIfAbsent(id, k -> new ArenaPlayerState());
        state.resetForMatch(false);
        player.setGameMode(GameType.SPECTATOR);
        if (arenaLevel != null) {
            player.teleportTo(arenaLevel, 0.5, activeMap.getBaseY() + 26.0, 0.5, 0.0F, 35.0F);
        }
        sendAtmosphereToPlayer(player, activeMap.getDayTime(), activeMap.isRaining());
        syncPlayerState(player);
    }

    public void onPlayerLogout(ServerPlayer player) {
        UUID id = player.getUUID();
        lastThrowServerTick.remove(id);
        lobbyParkourStates.remove(id);
        pendingLoginTeleports.remove(id);
        if (phase == Phase.COUNTDOWN || phase == Phase.RUNNING) {
            ArenaPlayerState state = playerStates.get(id);
            if (state != null && state.isAlive()) {
                Vec3 pos = (phase == Phase.COUNTDOWN && countdownAnchorPos.containsKey(id))
                        ? countdownAnchorPos.get(id)
                        : player.position();
                disconnectedGrace.put(id, new DisconnectedGraceEntry(
                        RECONNECT_GRACE_TICKS, pos, player.getYRot(), player.getXRot()));
                broadcastSyncAll();
            }
        } else {
            countdownAnchorPos.remove(id);
        }
    }

    public void sendToLobby(ServerPlayer player) {
        ensureLobbyBuilt();
        ServerLevel lobbyLevel = server.getLevel(ModDimensions.ARENA);
        if (lobbyLevel == null) {
            return;
        }
        player.stopRiding();
        player.stopFallFlying();
        stripArenaElytra(player);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.setGameMode(GameType.ADVENTURE);
        player.getInventory().clearContent();
        player.removeAllEffects();
        lobbyParkourStates.remove(player.getUUID());
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(20.0F);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();

        if (isHost(player)) {
            player.getInventory().setItem(0, new ItemStack(ModItems.HOST_START_ITEM.get()));
            player.getInventory().setItem(1, new ItemStack(ModItems.HOST_MAP_SELECTOR.get()));
        }
        player.getInventory().setItem(8, new ItemStack(ModItems.ARENA_HANDBOOK.get()));

        BlockPos spawn = LobbyBuilder.SPAWN_POS;
        player.teleportTo(lobbyLevel, spawn.getX() + 0.5, spawn.getY() + 0.1, spawn.getZ() + 0.5, 180.0F, 0.0F);
        syncPlayerState(player);
    }

    public void cycleSelectedMap(ServerPlayer host) {
        if (!isHost(host) || phase != Phase.LOBBY) {
            return;
        }
        if (selectedLobbyMap == null) {
            selectedLobbyMap = ArenaMapType.values()[0];
        } else {
            int nextOrd = selectedLobbyMap.ordinal() + 1;
            selectedLobbyMap = (nextOrd >= ArenaMapType.values().length) ? null : ArenaMapType.values()[nextOrd];
        }
        host.playNotifySound(SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
        broadcastSyncAll();
    }

    public void startMatchFromItem(ServerPlayer host) {
        if (!isHost(host)) {
            return;
        }
        startMatch(host, selectedLobbyMap);
    }

    public boolean startMatch(@Nullable ServerPlayer initiator, @Nullable ArenaMapType requestedMap) {
        if (phase != Phase.LOBBY) {
            return false;
        }

        List<ServerPlayer> players = new ArrayList<>();
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (!sp.hasDisconnected()) {
                players.add(sp);
            }
        }
        if (players.isEmpty()) {
            return false;
        }

        configureServerAndRules();

        // Clear previous arena first
        clearCurrentArena();

        // Pick target map
        if (requestedMap != null) {
            activeMap = requestedMap;
        } else if (selectedLobbyMap != null) {
            activeMap = selectedLobbyMap;
        } else {
            ArenaMapType[] all = ArenaMapType.values();
            activeMap = all[random.nextInt(all.length)];
        }

        ServerLevel targetLevel = server.getLevel(activeMap.getDimension());
        if (targetLevel == null) {
            return false;
        }

        // Cold sweep once per dimension so stale blocks from an earlier crashed run are wiped cleanly
        if (!coldSweptDimensions.contains(activeMap.getDimension())) {
            FastBlockPlacer.clearNonAirInBounds(targetLevel, -62, 92, -62, 62, 180, 62);
            coldSweptDimensions.add(activeMap.getDimension());
        }

        cleanupArenaEntities();

        // Build arena blueprint (pristine cached base -> weathered ruined copy when integrity < 100%)
        MapBlueprint pristine = activeMap.buildBlueprint();
        MapBlueprint blueprint = pristine.createWeatheredCopy(config.initialMapIntegrityPercent, random);
        aliveBlocks = FastBlockPlacer.applyBlueprint(targetLevel, blueprint);
        initialBlockCount = Math.max(1, pristine.getBlockCount());
        currentMapMaxY = Math.max(activeMap.getBaseY() + 24, blueprint.getMaxY());
        int[] bpBounds = blueprint.getBounds();
        currentMapSpan = Math.max(80, Math.max(bpBounds[3] - bpBounds[0], bpBounds[5] - bpBounds[2]));
        currentSpawns = new ArrayList<>(blueprint.getSpawnPoints());
        Collections.shuffle(currentSpawns, random);

        // Reset match tracking
        playerStates.clear();
        countdownAnchorPos.clear();
        pendingLoginTeleports.clear();
        disconnectedGrace.clear();
        lobbyParkourStates.clear();
        fireworkUses.clear();
        lastThrowServerTick.clear();
        activeFlyingTnt.clear();
        lastTntLaunchTick.clear();
        activeDropBeacons.clear();
        activeSkyLadders.clear();
        serverVolleyPool.clear();
        batchBlockBreaker.clear();
        aliveFootCount = 0;
        lastSyncedRemainingPct = config.initialMapIntegrityPercent;
        nextElimOrder = 1;
        matchTicks = 0;
        currentSupplyIntervalTicks = config.initialSupplyDelayTicks;
        nextSupplyTick = currentSupplyIntervalTicks;
        countdownTicks = 60; // 3 seconds spawn lock countdown
        celebratingTicks = 0;
        victoryWinnerName = "";
        victoryWinnerUuid = null;

        totalParticipants = players.size();
        soloPractice = (totalParticipants <= 1 && config.allowSoloPractice);

        // Prepare players & distribute spawns evenly
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer sp = players.get(i);
            ArenaPlayerState st = new ArenaPlayerState();
            st.resetForMatch(true);
            playerStates.put(sp.getUUID(), st);

            sp.stopFallFlying();
            stripArenaElytra(sp);
            sp.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            sp.setGameMode(GameType.ADVENTURE);
            sp.getInventory().clearContent();
            sp.getInventory().setItem(0, new ItemStack(ModItems.INFINITE_SNOWBALL.get()));
            sp.removeAllEffects();
            sp.setHealth(sp.getMaxHealth());
            sp.getFoodData().setFoodLevel(20);
            sp.getFoodData().setSaturation(20.0F);
            sp.setDeltaMovement(Vec3.ZERO);
            sp.resetFallDistance();

            BlockPos spawnPos = currentSpawns.isEmpty()
                    ? new BlockPos(0, activeMap.getBaseY() + 10, 0)
                    : currentSpawns.get(i % currentSpawns.size());
            float yaw = (float) (Math.toDegrees(Math.atan2(-spawnPos.getX(), -spawnPos.getZ())));
            BlockPos below = spawnPos.below();
            VoxelShape floorShape = targetLevel.getBlockState(below).getCollisionShape(targetLevel, below);
            double floorTopY = floorShape.isEmpty() ? spawnPos.getY() : (below.getY() + floorShape.max(Direction.Axis.Y));
            Vec3 anchor = new Vec3(spawnPos.getX() + 0.5, floorTopY, spawnPos.getZ() + 0.5);
            countdownAnchorPos.put(sp.getUUID(), anchor);
            sp.teleportTo(targetLevel, anchor.x, anchor.y, anchor.z, yaw, 0.0F);
        }

        // Apply time & weather via overworld/PrimaryLevelData + packet sync after dimension teleport
        applyWorldAtmosphere(activeMap.getDayTime(), activeMap.isRaining());

        // Schedule ceil(N * 1.7) air-drops across [300, 3600] ticks (15s .. 180s)
        scheduleAirDrops(totalParticipants);

        phase = Phase.COUNTDOWN;

        broadcastSyncAll();
        return true;
    }

    private void scheduleAirDrops(int playerCount) {
        scheduledDropTicks.clear();
        nextDropIndex = 0;
        int totalDrops = config.calculateInitialAirDropCount(playerCount);
        int startTick = 160;   // 8s
        int endTick = 3600;    // 180s
        if (totalDrops <= 0) {
            return;
        }
        double window = (double) (endTick - startTick) / totalDrops;
        for (int i = 0; i < totalDrops; i++) {
            int lo = startTick + (int) Math.round(i * window);
            int hi = startTick + (int) Math.round((i + 1) * window);
            int span = Math.max(1, hi - lo);
            scheduledDropTicks.add(lo + random.nextInt(span));
        }
        Collections.sort(scheduledDropTicks);
    }

    public void stopMatchAndReturnToLobby(@Nullable ServerPlayer initiator) {
        if (phase == Phase.LOBBY) {
            if (initiator != null) {
                sendToLobby(initiator);
            }
            return;
        }
        cleanupArenaEntities();
        clearCurrentArena();
        phase = Phase.LOBBY;
        playerStates.clear();
        countdownAnchorPos.clear();
        pendingLoginTeleports.clear();
        disconnectedGrace.clear();
        fireworkUses.clear();
        activeFlyingTnt.clear();
        lastTntLaunchTick.clear();
        scheduledDropTicks.clear();
        activeDropBeacons.clear();
        activeSkyLadders.clear();
        serverVolleyPool.clear();
        batchBlockBreaker.clear();
        aliveFootCount = 0;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendToLobby(player);
        }
        applyWorldAtmosphere(6000L, false);
        broadcastSyncAll();
    }

    private void clearCurrentArena() {
        serverVolleyPool.clear();
        batchBlockBreaker.clear();
        if (aliveBlocks != null && !aliveBlocks.isEmpty()) {
            ServerLevel prevLevel = server.getLevel(activeMap.getDimension());
            if (prevLevel != null) {
                FastBlockPlacer.clearTracked(prevLevel, aliveBlocks);
            }
        }
    }

    private void cleanupArenaEntities() {
        for (ResourceKey<Level> key : List.of(ModDimensions.ARENA, ModDimensions.ARENA_SNOW)) {
            ServerLevel level = server.getLevel(key);
            if (level == null) {
                continue;
            }
            List<Entity> toDiscard = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof ServerPlayer)) {
                    if (key.equals(ModDimensions.ARENA) && entity instanceof Minecart && entity.getZ() > 200.0) {
                        continue;
                    }
                    toDiscard.add(entity);
                }
            }
            for (Entity entity : toDiscard) {
                entity.discard();
            }
        }
    }

    public void tick() {
        FastBlockPlacer.tickDelayedLightSync(server);
        tickPendingLoginTeleports();

        // Maintain base buffs, health, hunger, and lobby parkour state for all online players
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            maintainPlayerVitals(player);
            if (phase == Phase.LOBBY && player.level().dimension().equals(ModDimensions.ARENA)) {
                tickLobbyParkour(player);
            }
        }

        switch (phase) {
            case LOBBY -> {
                if (server.getTickCount() % 20 == 0) {
                    maintainLobbyMinecart();
                    broadcastSyncAll();
                }
                if (server.getTickCount() % 200 == 0) {
                    ServerLevel arena = server.getLevel(ModDimensions.ARENA);
                    if (arena != null) {
                        populateLobbyChests(arena);
                    }
                }
            }
            case COUNTDOWN -> tickCountdown();
            case RUNNING -> tickRunning();
            case CELEBRATING -> tickCelebrating();
        }

        if (phase == Phase.RUNNING || phase == Phase.CELEBRATING) {
            batchBlockBreaker.flushDirtySections(server);
        }
    }

    public static boolean exceedsCountdownAnchorTolerance(double x, double y, double z, Vec3 anchor) {
        double dx = x - anchor.x;
        double dy = y - anchor.y;
        double dz = z - anchor.z;
        return (dx * dx + dz * dz) > 0.01 || Math.abs(dy) > 0.15;
    }

    private boolean tickDisconnectedGrace() {
        if (disconnectedGrace.isEmpty()) {
            return false;
        }
        boolean anyExpired = false;
        var it = disconnectedGrace.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, DisconnectedGraceEntry> entry = it.next();
            DisconnectedGraceEntry grace = entry.getValue();
            if (grace.reconnecting) {
                continue;
            }
            grace.remainingTicks--;
            if (grace.remainingTicks <= 0) {
                UUID id = entry.getKey();
                it.remove();
                countdownAnchorPos.remove(id);
                ArenaPlayerState st = playerStates.get(id);
                if (st != null && st.isAlive()) {
                    st.markEliminated(nextElimOrder++, matchTicks);
                    anyExpired = true;
                }
            }
        }
        return anyExpired;
    }

    private void tickCountdown() {
        if (tickDisconnectedGrace() && !soloPractice) {
            checkWinCondition();
            if (phase != Phase.COUNTDOWN) {
                return;
            }
        }
        if (disconnectedGrace.isEmpty() && countdownTicks % 20 == 0 && countdownTicks > 0) {
            int sec = countdownTicks / 20;
            String color = sec == 1 ? "§c§l" : (sec == 2 ? "§6§l" : "§e§l");
            sendTitleToAll(Component.literal(color + sec), Component.literal("§7位置已锁定 · 准备开战！" + activeMap.getDisplayName()), 2, 18, 2);
            playSoundToAll(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0F, sec == 1 ? 1.5F : 1.0F);
        }
        ServerLevel arenaLevel = server.getLevel(activeMap.getDimension());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ArenaPlayerState st = playerStates.get(player.getUUID());
            if (st != null && st.isAlive()) {
                if (matchTicks % 10 == 0 || !player.getInventory().getItem(0).is(ModItems.INFINITE_SNOWBALL.get())) {
                    enforceArenaInventory(player);
                }
                Vec3 anchor = countdownAnchorPos.get(player.getUUID());
                if (anchor != null && arenaLevel != null) {
                    if (player.level() != arenaLevel) {
                        player.teleportTo(arenaLevel, anchor.x, anchor.y, anchor.z, player.getYRot(), player.getXRot());
                        player.setDeltaMovement(Vec3.ZERO);
                        player.resetFallDistance();
                    } else if (exceedsCountdownAnchorTolerance(player.getX(), player.getY(), player.getZ(), anchor)) {
                        // RelativeMovement.ROTATION with player.getYRot()/getXRot() sends 0 delta so client mouse look stays untouched
                        player.connection.teleport(anchor.x, anchor.y, anchor.z,
                                player.getYRot(), player.getXRot(), RelativeMovement.ROTATION);
                        player.setDeltaMovement(Vec3.ZERO);
                        player.hurtMarked = true;
                        player.resetFallDistance();
                    }
                } else if (player.getY() < activeMap.getDeathY()) {
                    teleportToRandomAliveSurface(player);
                }
            }
        }

        if (!disconnectedGrace.isEmpty()) {
            countdownTicks = Math.max(countdownTicks, 20);
            if (server.getTickCount() % 10 == 0) {
                broadcastSyncAll();
            }
            return;
        }

        countdownTicks--;
        if (countdownTicks <= 0) {
            countdownAnchorPos.clear();
            phase = Phase.RUNNING;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                ArenaPlayerState st = playerStates.get(p.getUUID());
                if (st != null && st.isAlive()) {
                    st.updateLastStood(p.blockPosition().below(), 0);
                }
            }
            sendTitleToAll(Component.literal("§b§l开战！"), Component.literal("§f自由移动！狂丢雪球击碎脚下方块！"), 2, 24, 6);
            playSoundToAll(SoundEvents.ENDER_DRAGON_GROWL, 0.7F, 1.3F);
            broadcastSyncAll();
            if (!soloPractice) {
                checkWinCondition();
            }
        } else if (countdownTicks % 5 == 0) {
            broadcastSyncAll();
        }
    }

    private void tickRunning() {
        matchTicks++;
        shatterPacketsThisTick = 0;

        if (tickDisconnectedGrace() && !soloPractice) {
            checkWinCondition();
            if (phase != Phase.RUNNING) {
                return;
            }
        }

        // 0. Refresh alive-player foot cache once, then advance virtual snowballs & shockwave shells
        refreshAliveFootCache();
        serverVolleyPool.tick(this);
        batchBlockBreaker.tick(aliveBlocks, this::creditBlocksBroken);

        // 1. Spawn scheduled air-drops, overtime drops, progressive supplies & beacons
        while (nextDropIndex < scheduledDropTicks.size() && matchTicks >= scheduledDropTicks.get(nextDropIndex)) {
            spawnScheduledAirDrop();
            nextDropIndex++;
        }
        if (matchTicks > 3600 && (matchTicks - 3600) % Math.max(40, config.overtimeAirDropIntervalTicks) == 0) {
            spawnScheduledAirDrop();
        }
        if (nextSupplyTick > 0 && matchTicks >= nextSupplyTick) {
            distributePeriodicSupplyToAlivePlayers();
            currentSupplyIntervalTicks = config.calculateNextSupplyIntervalTicks(
                    currentSupplyIntervalTicks, getRemainingBlocksPercent());
            nextSupplyTick += currentSupplyIntervalTicks;
        }
        tickLandingFireworkBeacons();
        tickSkyLadders();

        // 2. Update each player's state, buffs, firework rocket thrust, telemetry & death checks
        List<ServerPlayer> newlyEliminatedThisTick = new ArrayList<>();

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ArenaPlayerState st = playerStates.get(player.getUUID());
            if (st == null || !st.isAlive()) {
                if (player.isSpectator() && player.level().dimension().equals(activeMap.getDimension())) {
                    if (player.getY() < 60.0 || player.position().horizontalDistance() > 120.0) {
                        player.teleportTo((ServerLevel) player.level(), 0.5, currentMapMaxY + 14.0, 0.5, player.getYRot(), 35.0F);
                    }
                }
                continue;
            }

            if (matchTicks % 10 == 0 || !player.getInventory().getItem(0).is(ModItems.INFINITE_SNOWBALL.get())) {
                enforceArenaInventory(player);
            }

            st.tick();

            if (st.consumeElytraJustEnded()) {
                stripArenaElytra(player);
                player.stopFallFlying();
            }

            if (player.onGround()) {
                st.updateLastStood(player.blockPosition().below(), matchTicks);
            }

            // Smooth vertical + forward facing firework thrust
            if (st.getFireworkTicks() > 0) {
                Vec3 cur = player.getDeltaMovement();
                Vec3 look = player.getLookAngle();
                Vec3 horiz = new Vec3(look.x, 0.0, look.z);
                if (horiz.lengthSqr() < 1.0e-4) {
                    float yawRad = (float) Math.toRadians(player.getYRot());
                    horiz = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad));
                } else {
                    horiz = horiz.normalize();
                }
                double nextVx = cur.x * 0.55 + horiz.x * config.fireworkHorizontalSpeed * 0.45;
                double nextVz = cur.z * 0.55 + horiz.z * config.fireworkHorizontalSpeed * 0.45;
                player.setDeltaMovement(nextVx, config.fireworkThrustVy, nextVz);
                player.hurtMarked = true;
                player.resetFallDistance();
                if (st.getFireworkTicks() % 2 == 0) {
                    ModNetwork.sendToDimension(activeMap.getDimension(),
                            new ArenaEffectPacket(ArenaEffectPacket.FIREWORK_THRUST, player.getX(), player.getY(), player.getZ(), 1.0F, 0));
                }
            }

            // Void fall check
            if (player.getY() < activeMap.getDeathY()) {
                if (tryActivateSkyTotem(player)) {
                    continue;
                }
                if (soloPractice) {
                    teleportToRandomAliveSurface(player);
                } else {
                    boolean sabCredited = st.hasRecentSaboteur(matchTicks, 100)
                            && st.getLastSaboteurUuid() != null
                            && !st.getLastSaboteurUuid().equals(player.getUUID());
                    if (sabCredited) {
                        ArenaPlayerState killerSt = playerStates.get(st.getLastSaboteurUuid());
                        if (killerSt != null) {
                            killerSt.incrementEliminations();
                        }
                    }

                    st.markEliminated(nextElimOrder++, matchTicks);
                    stripArenaElytra(player);
                    player.stopFallFlying();
                    newlyEliminatedThisTick.add(player);

                    player.setGameMode(GameType.SPECTATOR);
                    player.setDeltaMovement(Vec3.ZERO);
                    ServerLevel arenaLevel = server.getLevel(activeMap.getDimension());
                    if (arenaLevel != null) {
                        player.teleportTo(arenaLevel, 0.5, currentMapMaxY + 14.0, 0.5, 0.0F, 40.0F);
                    }
                    playSoundToAll(SoundEvents.WITHER_SPAWN, 0.45F, 1.5F);
                }
            }
        }

        if (!soloPractice && !newlyEliminatedThisTick.isEmpty()) {
            checkWinCondition(newlyEliminatedThisTick);
        }

        if (phase == Phase.RUNNING) {
            int remainingPct = getRemainingBlocksPercent();
            if (matchTicks % 20 == 0 || (matchTicks % 10 == 0 && remainingPct != lastSyncedRemainingPct)) {
                broadcastSyncAll();
            }
        }
    }

    public static boolean shouldDeclareVictory(int onlineAliveCount, int graceDisconnectedCount, boolean soloPractice) {
        if (soloPractice) {
            return false;
        }
        return (onlineAliveCount + graceDisconnectedCount) <= 1;
    }

    private void checkWinCondition() {
        checkWinCondition(Collections.emptyList());
    }

    private void checkWinCondition(List<ServerPlayer> sameTickEliminated) {
        if (phase != Phase.RUNNING || soloPractice) {
            return;
        }
        List<ServerPlayer> survivors = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (disconnectedGrace.containsKey(player.getUUID())) {
                continue;
            }
            ArenaPlayerState st = playerStates.get(player.getUUID());
            if (st != null && st.isAlive()) {
                survivors.add(player);
            }
        }

        if (!shouldDeclareVictory(survivors.size(), disconnectedGrace.size(), soloPractice)) {
            return;
        }
        if (survivors.size() == 1) {
            beginVictory(survivors.get(0));
        } else if (survivors.isEmpty() && disconnectedGrace.isEmpty()) {
            // Mutual simultaneous elimination -> pick last survivor among sameTickEliminated
            ServerPlayer clutch = sameTickEliminated.isEmpty()
                    ? null
                    : sameTickEliminated.get(sameTickEliminated.size() - 1);
            beginVictory(clutch);
        }
    }

    private void beginVictory(@Nullable ServerPlayer winner) {
        phase = Phase.CELEBRATING;
        celebratingTicks = 120; // 6 seconds
        victoryWinnerName = winner != null ? winner.getGameProfile().getName() : "虚空幸存者";
        victoryWinnerUuid = winner != null ? winner.getUUID() : null;

        if (winner != null) {
            winner.setGameMode(GameType.ADVENTURE);
            if (winner.getY() < activeMap.getDeathY() + 5) {
                teleportToRandomAliveSurface(winner);
            }
            spawnCelebrationFireworks(winner);
        }

        playSoundToAll(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F);
        broadcastSyncAll();
    }

    private void tickCelebrating() {
        celebratingTicks--;
        if (celebratingTicks % 12 == 0 && victoryWinnerUuid != null) {
            ServerPlayer winner = server.getPlayerList().getPlayer(victoryWinnerUuid);
            if (winner != null) {
                spawnCelebrationFireworks(winner);
            }
        }
        if (celebratingTicks % 5 == 0) {
            broadcastSyncAll();
        }
        if (celebratingTicks <= 0) {
            stopMatchAndReturnToLobby(null);
        }
    }

    private void spawnCelebrationFireworks(ServerPlayer winner) {
        ServerLevel level = (ServerLevel) winner.level();
        int[] colors = {0xFF5555, 0xFFAA00, 0x55FF55, 0x55FFFF, 0xFF55FF, 0xFFFF55};
        for (int i = 0; i < 4; i++) {
            double ang = random.nextDouble() * Math.PI * 2.0;
            double dist = 2.0 + random.nextDouble() * 3.5;
            ItemStack rocketStack = new ItemStack(Items.FIREWORK_ROCKET);
            CompoundTag fw = new CompoundTag();
            fw.putByte("Flight", (byte) 1);
            ListTag list = new ListTag();
            CompoundTag exp = new CompoundTag();
            exp.putByte("Type", (byte) random.nextInt(5));
            exp.putBoolean("Flicker", true);
            exp.putBoolean("Trail", true);
            exp.putIntArray("Colors", new int[]{colors[random.nextInt(colors.length)], colors[random.nextInt(colors.length)]});
            exp.putIntArray("FadeColors", new int[]{0xFFFFFF});
            list.add(exp);
            fw.put("Explosions", list);
            rocketStack.getOrCreateTag().put("Fireworks", fw);

            FireworkRocketEntity rocket = new FireworkRocketEntity(
                    level,
                    winner.getX() + Math.cos(ang) * dist,
                    winner.getY() + 1.0,
                    winner.getZ() + Math.sin(ang) * dist,
                    rocketStack
            );
            level.addFreshEntity(rocket);
        }
    }

    public boolean canThrowSnowball(ServerPlayer player) {
        if (phase != Phase.RUNNING || player.isSpectator()) {
            return false;
        }
        ArenaPlayerState st = playerStates.get(player.getUUID());
        if (st == null || !st.isAlive()) {
            return false;
        }
        long now = server.getTickCount();
        long prev = lastThrowServerTick.getOrDefault(player.getUUID(), -100L);
        int minInterval = config.getSnowballCooldownTicks();
        if (now - prev < minInterval) {
            return false;
        }
        lastThrowServerTick.put(player.getUUID(), now);
        return true;
    }

    public boolean canUseArenaPowerUp(ServerPlayer player) {
        if (phase != Phase.RUNNING || player.isSpectator()) {
            return false;
        }
        ArenaPlayerState st = playerStates.get(player.getUUID());
        return st != null && st.isAlive();
    }

    public void handleCoyoteJump(ServerPlayer player) {
        if (phase != Phase.RUNNING || player.isSpectator() || player.isFallFlying()) {
            return;
        }
        if (!(player.level() instanceof ServerLevel sl) || !sl.dimension().equals(activeMap.getDimension())) {
            return;
        }
        if (player.getY() < activeMap.getDeathY() - 1.0) {
            return;
        }
        ArenaPlayerState st = playerStates.get(player.getUUID());
        if (st == null || !st.canUseCoyoteJump(
                matchTicks,
                CoyoteJumpLogic.COYOTE_COOLDOWN_TICKS - 2,
                COYOTE_SERVER_AIR_TOLERANCE_TICKS)) {
            return;
        }
        st.recordCoyoteJump(matchTicks);
        player.resetFallDistance();
        sl.playSound(player, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SNOW_PLACE, SoundSource.PLAYERS, 0.65F, 1.45F);
        ModNetwork.sendToDimension(activeMap.getDimension(),
                new ArenaEffectPacket(ArenaEffectPacket.COYOTE_JUMP, player.getX(), player.getY() + 0.05, player.getZ(), 1.0F, 0));
    }

    public boolean isChargeVolleyActive(ServerPlayer player) {
        ArenaPlayerState st = playerStates.get(player.getUUID());
        return st != null && st.isChargeVolleyActive();
    }

    public boolean isExplosiveActive(ServerPlayer player) {
        ArenaPlayerState st = playerStates.get(player.getUUID());
        return st != null && st.isExplosiveActive();
    }

    public void registerFlyingTnt(ServerPlayer owner, GiantTntEntity tnt) {
        activeFlyingTnt.put(owner.getUUID(), tnt.getUUID());
        lastTntLaunchTick.put(owner.getUUID(), (long) server.getTickCount());
        syncPlayerState(owner);
    }

    public void onTntDetonated(@Nullable Entity owner, UUID tntUuid) {
        if (owner != null) {
            UUID cur = activeFlyingTnt.get(owner.getUUID());
            if (tntUuid.equals(cur)) {
                activeFlyingTnt.remove(owner.getUUID());
                if (owner instanceof ServerPlayer sp) {
                    syncPlayerState(sp);
                }
            }
        }
    }

    public boolean tryRemoteDetonateTnt(ServerPlayer player) {
        if (!canUseArenaPowerUp(player)) {
            return false;
        }
        UUID tntUuid = activeFlyingTnt.get(player.getUUID());
        if (tntUuid == null) {
            return false;
        }
        long elapsed = server.getTickCount() - lastTntLaunchTick.getOrDefault(player.getUUID(), -100L);
        if (elapsed < 3) {
            return false;
        }
        ServerLevel level = server.getLevel(activeMap.getDimension());
        if (level == null) {
            activeFlyingTnt.remove(player.getUUID());
            syncPlayerState(player);
            return false;
        }
        Entity entity = level.getEntity(tntUuid);
        if (entity instanceof GiantTntEntity tnt && tnt.isAlive()) {
            tnt.detonateNow(level);
            return true;
        }
        activeFlyingTnt.remove(player.getUUID());
        syncPlayerState(player);
        return false;
    }

    public void handleEnderPearlLanding(ServerLevel level, ServerPlayer player, double lx, double ly, double lz) {
        if (!level.dimension().equals(activeMap.getDimension())) {
            return;
        }
        int cx = (int) Math.floor(lx);
        int feetY = Math.max(activeMap.getDeathY() + 6, Math.min(280, (int) Math.floor(ly)));
        int cz = Math.min(163, (int) Math.floor(lz));

        if (!level.getBlockState(new BlockPos(cx, feetY, cz)).isAir()
                || !level.getBlockState(new BlockPos(cx, feetY + 1, cz)).isAir()) {
            if (level.getBlockState(new BlockPos(cx, feetY - 1, cz)).isAir()
                    && level.getBlockState(new BlockPos(cx, feetY, cz)).isAir()) {
                feetY -= 1;
            }
        }

        BlockState endStone = Blocks.END_STONE.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -5; dy <= -1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int py = feetY + dy;
                    int pz = cz + dz;
                    if (py < activeMap.getDeathY() + 1 || pz > 165) {
                        continue;
                    }
                    cursor.set(cx + dx, py, pz);
                    FastBlockPlacer.placeTrackedBlock(level, cursor, endStone, aliveBlocks);
                }
            }
        }

        player.teleportTo(level, cx + 0.5, feetY + 0.1, cz + 0.5, player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        level.playSound(null, cx + 0.5, feetY, cz + 0.5,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.1F);
    }

    @Nullable
    public ServerPlayer getOnlinePlayer(@Nullable UUID uuid) {
        return uuid != null ? server.getPlayerList().getPlayer(uuid) : null;
    }

    public void fireVirtualVolley(ServerLevel level, ServerPlayer shooter,
                                  int pellets, boolean explosive, boolean chargedVisual, float extraSpread) {
        Vec3 motion = shooter.getDeltaMovement();
        float inheritVx = (float) motion.x;
        float inheritVy = shooter.onGround() ? 0.0F : (float) motion.y;
        float inheritVz = (float) motion.z;
        long seed = random.nextLong();
        serverVolleyPool.spawnVolley(
                level, shooter,
                shooter.getX(), shooter.getEyeY() - 0.10000000149011612D, shooter.getZ(),
                shooter.getXRot(), shooter.getYRot(),
                config.snowballSpeed, config.snowballGravity, config.snowballInaccuracy, extraSpread,
                inheritVx, inheritVy, inheritVz,
                pellets, seed, explosive, chargedVisual
        );
    }

    private void creditBlocksBroken(@Nullable UUID ownerUuid, int broken) {
        if (ownerUuid != null && broken > 0) {
            ArenaPlayerState ownerState = playerStates.get(ownerUuid);
            if (ownerState != null) {
                ownerState.addBlocksBroken(broken);
            }
        }
    }

    public void handleSnowballHitBlock(ServerLevel level, @Nullable Entity owner, BlockPos hitPos,
                                       Direction hitFace, boolean explosive) {
        if (phase != Phase.RUNNING || !level.dimension().equals(activeMap.getDimension())) {
            return;
        }
        ArenaPlayerState ownerState = (owner instanceof ServerPlayer sp) ? playerStates.get(sp.getUUID()) : null;
        int hx = hitPos.getX();
        int hy = hitPos.getY();
        int hz = hitPos.getZ();

        if (!explosive) {
            BlockState broken = batchBlockBreaker.breakImmediate(level, hx, hy, hz, aliveBlocks);
            if (broken != null) {
                if (ownerState != null) {
                    ownerState.addBlocksBroken(1);
                }
                checkSabotageFromBrokenBlock(owner, hx, hy, hz, false);
                if (shatterPacketsThisTick < 16 && random.nextInt(3) == 0) {
                    shatterPacketsThisTick++;
                    level.playSound(null, hitPos, broken.getSoundType().getBreakSound(), SoundSource.BLOCKS, 0.55F, 1.05F);
                    ModNetwork.sendToDimension(activeMap.getDimension(), new ArenaEffectPacket(
                            ArenaEffectPacket.SNOWBALL_SHATTER,
                            hx + 0.5, hy + 0.5, hz + 0.5,
                            1.0F, Block.getId(broken)
                    ));
                }
            }
        } else {
            // 3x3x3 cube destruction batched via ChunkSections
            int brokenCount = 0;
            BlockState sampleState = null;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockState broken = batchBlockBreaker.breakImmediate(level, hx + dx, hy + dy, hz + dz, aliveBlocks);
                        if (broken != null) {
                            brokenCount++;
                            if (sampleState == null) {
                                sampleState = broken;
                            }
                        }
                    }
                }
            }
            if (ownerState != null && brokenCount > 0) {
                ownerState.addBlocksBroken(brokenCount);
            }
            if (brokenCount > 0) {
                checkSabotageFromBrokenBlock(owner, hx, hy, hz, true);
            }
            if (shatterPacketsThisTick < 16) {
                shatterPacketsThisTick++;
                level.playSound(null, hitPos, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 0.55F, 1.55F);
                ModNetwork.sendToDimension(activeMap.getDimension(), new ArenaEffectPacket(
                        ArenaEffectPacket.SNOWBALL_SHATTER,
                        hx + 0.5, hy + 0.5, hz + 0.5,
                        2.0F, sampleState != null ? Block.getId(sampleState) : 0
                ));
            }
        }
    }

    public void handleGiantTntExplosion(ServerLevel level, Vec3 pos, @Nullable Entity owner, float scale) {
        if (!level.dimension().equals(activeMap.getDimension())) {
            return;
        }
        double radius = 4.0 * scale; // 1.0x .. 3.5x vanilla TNT (~4.0 .. 14.0 blocks)
        UUID ownerUuid = (owner instanceof ServerPlayer ownerSp) ? ownerSp.getUUID() : null;
        int brokenCount = batchBlockBreaker.scheduleSphereBlast(
                level, pos.x, pos.y, pos.z, radius, ownerUuid, aliveBlocks);
        creditBlocksBroken(ownerUuid, brokenCount);

        // Launch players within knockback radius based on relative direction & distance
        double knockRadius = Math.max(8.5, radius * 1.65);
        for (ServerPlayer victim : server.getPlayerList().getPlayers()) {
            if (!victim.level().equals(level) || !victim.isAlive() || victim.isSpectator()) {
                continue;
            }
            Vec3 victimCenter = victim.position().add(0.0, 0.9, 0.0);
            Vec3 delta = victimCenter.subtract(pos);
            double dist = delta.length();
            if (dist > knockRadius) {
                continue;
            }

            Vec3 dir = dist < 0.08 ? new Vec3(0.0, 1.0, 0.0) : delta.normalize();
            double falloff = Math.max(0.22, 1.0 - (dist / knockRadius) * 0.72);
            double hForce = (0.95 + 0.42 * scale) * falloff;
            double vForce = (0.78 + 0.24 * scale) * falloff;

            // Self-blast chaos multiplier when owner blasts themselves!
            boolean selfBlast = (owner != null && victim.getUUID().equals(owner.getUUID()));
            if (selfBlast) {
                double selfHBonus = 1.4 + random.nextDouble() * 1.2; // 1.4x .. 2.6x
                double selfVBonus = 1.5 + random.nextDouble() * 1.3; // 1.5x .. 2.8x
                hForce *= selfHBonus;
                vForce *= selfVBonus;
                ArenaPlayerState vst = playerStates.get(victim.getUUID());
                if (vst != null) {
                    vst.beginSelfTntLaunch(victim.getY());
                }
            } else if (owner instanceof ServerPlayer ownerSp) {
                ArenaPlayerState vst = playerStates.get(victim.getUUID());
                if (vst != null) {
                    vst.recordSabotage(ownerSp.getUUID(), ownerSp.getGameProfile().getName(), "TNT", matchTicks);
                }
            }

            Vec3 push = new Vec3(dir.x * hForce, Math.max(0.45, Math.abs(dir.y) * 0.5 * vForce + vForce * 0.85), dir.z * hForce);
            Vec3 combined = victim.getDeltaMovement().add(push);
            // Clamp total vector magnitude to 3.4 b/t to keep physics stable & prevent server rejection
            if (combined.length() > 3.4) {
                combined = combined.normalize().scale(3.4);
            }
            victim.setDeltaMovement(combined);
            victim.hurtMarked = true;
            victim.resetFallDistance();
        }

        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
                Math.min(2.5F, 1.0F + scale * 0.45F), 0.75F);
        ModNetwork.sendToDimension(activeMap.getDimension(),
                new ArenaEffectPacket(ArenaEffectPacket.GIANT_TNT_BLAST, pos.x, pos.y, pos.z, scale, 0));
    }

    public boolean activateFirework(ServerPlayer player, ItemStack stack) {
        if (player.isSpectator()) {
            return false;
        }
        ArenaPlayerState st = playerStates.computeIfAbsent(player.getUUID(), id -> new ArenaPlayerState());
        UUID token = MysteryFireworkItem.getOrCreateToken(stack);
        int uses = fireworkUses.computeIfAbsent(token, k -> 3 + random.nextInt(4)); // 3..6 hidden uses
        if (uses <= 0) {
            stack.shrink(1);
            fireworkUses.remove(token);
            return false;
        }
        uses--;
        if (uses <= 0) {
            fireworkUses.remove(token);
            stack.shrink(1);
        } else {
            fireworkUses.put(token, uses);
        }

        st.beginFireworkLaunch(player.getY());
        st.startFireworkThrust(config.fireworkThrustTicks);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0F, 1.0F);
        return true;
    }

    public void activateExplosiveSnowball(ServerPlayer player, int ticks) {
        ArenaPlayerState st = playerStates.computeIfAbsent(player.getUUID(), id -> new ArenaPlayerState());
        st.addExplosiveTicks(ticks);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLAZE_AMBIENT, SoundSource.PLAYERS, 0.9F, 1.25F);
        syncPlayerState(player);
    }

    public void activateChargeVolley(ServerPlayer player, int ticks) {
        ArenaPlayerState st = playerStates.computeIfAbsent(player.getUUID(), id -> new ArenaPlayerState());
        st.addChargeVolleyTicks(ticks);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.35F);
        syncPlayerState(player);
    }

    public void activateArenaElytra(ServerPlayer player, int ticks) {
        ArenaPlayerState st = playerStates.computeIfAbsent(player.getUUID(), id -> new ArenaPlayerState());
        st.addElytraTicks(ticks);
        equipArenaElytra(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARMOR_EQUIP_ELYTRA, SoundSource.PLAYERS, 1.0F, 1.0F);
        syncPlayerState(player);
    }

    private void refreshAliveFootCache() {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        int cap = Math.max(32, players.size());
        if (cachedAlivePlayers.length < cap) {
            cachedAlivePlayers = new ServerPlayer[cap];
            cachedAliveStates = new ArenaPlayerState[cap];
            cachedFootX = new int[cap];
            cachedFootY = new int[cap];
            cachedFootZ = new int[cap];
            cachedLastX = new int[cap];
            cachedLastY = new int[cap];
            cachedLastZ = new int[cap];
            cachedLastTick = new int[cap];
            cachedHasLast = new boolean[cap];
        }
        int n = 0;
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer p = players.get(i);
            if (!p.isAlive() || p.isSpectator()) {
                continue;
            }
            ArenaPlayerState vst = playerStates.get(p.getUUID());
            if (vst == null || !vst.isAlive()) {
                continue;
            }
            cachedAlivePlayers[n] = p;
            cachedAliveStates[n] = vst;
            BlockPos bp = p.blockPosition();
            cachedFootX[n] = bp.getX();
            cachedFootY[n] = bp.getY() - 1;
            cachedFootZ[n] = bp.getZ();
            BlockPos lastPos = vst.getLastStoodPos();
            if (lastPos != null) {
                cachedHasLast[n] = true;
                cachedLastX[n] = lastPos.getX();
                cachedLastY[n] = lastPos.getY();
                cachedLastZ[n] = lastPos.getZ();
                cachedLastTick[n] = vst.getLastStoodTick();
            } else {
                cachedHasLast[n] = false;
            }
            n++;
        }
        aliveFootCount = n;
    }

    private void checkSabotageFromBrokenBlock(@Nullable Entity owner, int hitX, int hitY, int hitZ, boolean explosive) {
        if (!(owner instanceof ServerPlayer attacker) || !attacker.isAlive() || attacker.isSpectator()) {
            return;
        }
        UUID attackerId = attacker.getUUID();
        String attackerName = attacker.getGameProfile().getName();
        int radiusXZ = explosive ? 2 : 1;

        for (int i = 0; i < aliveFootCount; i++) {
            ServerPlayer victim = cachedAlivePlayers[i];
            if (victim == attacker || victim.getUUID().equals(attackerId)) {
                continue;
            }
            ArenaPlayerState vst = cachedAliveStates[i];
            if (!vst.isAlive()) {
                continue;
            }
            boolean nearFeet = Math.abs(hitX - cachedFootX[i]) <= radiusXZ
                    && Math.abs(hitZ - cachedFootZ[i]) <= radiusXZ
                    && Math.abs(hitY - cachedFootY[i]) <= 2;
            boolean nearRecentPlatform = cachedHasLast[i]
                    && (matchTicks - cachedLastTick[i]) <= 25
                    && Math.abs(hitX - cachedLastX[i]) <= radiusXZ
                    && Math.abs(hitZ - cachedLastZ[i]) <= radiusXZ
                    && Math.abs(hitY - cachedLastY[i]) <= 2;
            if (nearFeet || nearRecentPlatform) {
                vst.recordSabotage(attackerId, attackerName, explosive ? "爆破雪球" : "雪球", matchTicks);
            }
        }
    }

    public void startSkyLadder(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel) || !serverLevel.dimension().equals(activeMap.getDimension())) {
            return;
        }
        long owned = activeSkyLadders.stream().filter(l -> l.ownerUuid.equals(player.getUUID())).count();
        if (owned >= 3) {
            for (int i = 0; i < activeSkyLadders.size(); i++) {
                if (activeSkyLadders.get(i).ownerUuid.equals(player.getUUID())) {
                    activeSkyLadders.remove(i);
                    break;
                }
            }
        }
        Direction dir = Direction.fromYRot(player.getYRot());
        Direction right = dir.getClockWise();
        int px = Mth.floor(player.getX());
        int pz = Mth.floor(player.getZ());
        int minAllowedY = activeMap.getDeathY() + 1;
        int footBlockY = SkyLadderItem.resolveFootBlockY(player.getY(), player.onGround(), minAllowedY);
        int axisX = px + dir.getStepX() * 2 + right.getStepX() * 2;
        int axisZ = pz + dir.getStepZ() * 2 + right.getStepZ() * 2;

        // Place entry 2x2 platform directly at the block supporting the player's feet
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int[] uv : SkyLadderItem.ENTRY_LANDING_UV) {
            int wx = SkyLadderItem.worldX(axisX, dir, uv[0], uv[1]);
            int wz = SkyLadderItem.worldZ(axisZ, dir, uv[0], uv[1]);
            if (wz > 165) {
                continue;
            }
            cursor.set(wx, footBlockY, wz);
            if (serverLevel.getBlockState(cursor).isAir()) {
                Block support = SKY_LADDER_SUPPORT_BLOCKS[random.nextInt(SKY_LADDER_SUPPORT_BLOCKS.length)];
                FastBlockPlacer.placeTrackedBlock(serverLevel, cursor, support.defaultBlockState(), aliveBlocks);
            }
            placeSpiralSupportColumn(serverLevel, cursor, wx, footBlockY, wz, minAllowedY);
        }

        // Prevent downward velocity / lower-slab clipping so player stands cleanly on entry top (footBlockY + 1)
        Vec3 vel = player.getDeltaMovement();
        if (player.getY() < footBlockY + 1.0) {
            player.teleportTo(serverLevel, player.getX(), footBlockY + 1.02, player.getZ(), player.getYRot(), player.getXRot());
        }
        if (vel.y < 0.0) {
            player.setDeltaMovement(vel.x, 0.0, vel.z);
        }
        player.hurtMarked = true;
        player.resetFallDistance();

        int startY = footBlockY + 1;
        int totalSteps = SkyLadderItem.STEP_COUNT;
        ActiveSkyLadder ladder = new ActiveSkyLadder(player.getUUID(), serverLevel, axisX, startY, axisZ, dir, totalSteps);
        int initialEnd = Math.min(3, totalSteps);
        boolean hitCeiling = buildSpiralSteps(ladder, 0, initialEnd, cursor, minAllowedY);
        ladder.nextStep = initialEnd;
        if (!hitCeiling && ladder.nextStep < ladder.totalSteps) {
            activeSkyLadders.add(ladder);
        }

        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 0.95F);
    }

    private void placeSpiralSupportColumn(ServerLevel level, BlockPos.MutableBlockPos cursor,
                                          int wx, int sy, int wz, int minAllowedY) {
        for (int d = 1; d <= SkyLadderItem.SUPPORT_DEPTH; d++) {
            int uy = sy - d;
            if (uy >= minAllowedY) {
                cursor.set(wx, uy, wz);
                if (level.getBlockState(cursor).isAir()) {
                    Block supportBlock = SKY_LADDER_SUPPORT_BLOCKS[random.nextInt(SKY_LADDER_SUPPORT_BLOCKS.length)];
                    FastBlockPlacer.placeTrackedBlock(level, cursor, supportBlock.defaultBlockState(), aliveBlocks);
                }
            }
        }
    }

    private boolean buildSpiralSteps(ActiveSkyLadder ladder, int fromStep, int toStepExclusive,
                                     BlockPos.MutableBlockPos cursor, int minAllowedY) {
        for (int step = fromStep; step < toStepExclusive; step++) {
            int sy = ladder.startY + step;
            if (sy > 285) {
                return true;
            }
            SkyLadderItem.SpiralStepLayout layout = SkyLadderItem.computeSpiralStepLayout(ladder.startY, step);
            Direction stairFacing = SkyLadderItem.rotateClockwise(ladder.dir, layout.legIndex());

            for (int[] uv : layout.stairOffsetsUV()) {
                int wx = SkyLadderItem.worldX(ladder.axisX, ladder.dir, uv[0], uv[1]);
                int wz = SkyLadderItem.worldZ(ladder.axisZ, ladder.dir, uv[0], uv[1]);
                if (wz > 165) {
                    continue;
                }
                if (sy >= minAllowedY) {
                    cursor.set(wx, sy, wz);
                    if (ladder.level.getBlockState(cursor).isAir()) {
                        Block stairBlock = SKY_LADDER_STAIRS[random.nextInt(SKY_LADDER_STAIRS.length)];
                        BlockState stair = stairBlock.defaultBlockState()
                                .setValue(StairBlock.FACING, stairFacing)
                                .setValue(StairBlock.HALF, Half.BOTTOM);
                        FastBlockPlacer.placeTrackedBlock(ladder.level, cursor, stair, aliveBlocks);
                    }
                }
                placeSpiralSupportColumn(ladder.level, cursor, wx, sy, wz, minAllowedY);
            }

            for (int[] uv : layout.landingOffsetsUV()) {
                int wx = SkyLadderItem.worldX(ladder.axisX, ladder.dir, uv[0], uv[1]);
                int wz = SkyLadderItem.worldZ(ladder.axisZ, ladder.dir, uv[0], uv[1]);
                if (wz > 165) {
                    continue;
                }
                if (sy >= minAllowedY) {
                    cursor.set(wx, sy, wz);
                    if (ladder.level.getBlockState(cursor).isAir()) {
                        Block supportBlock = SKY_LADDER_SUPPORT_BLOCKS[random.nextInt(SKY_LADDER_SUPPORT_BLOCKS.length)];
                        FastBlockPlacer.placeTrackedBlock(ladder.level, cursor, supportBlock.defaultBlockState(), aliveBlocks);
                    }
                }
                placeSpiralSupportColumn(ladder.level, cursor, wx, sy, wz, minAllowedY);
            }

            if (sy >= minAllowedY && ladder.axisZ <= 165) {
                cursor.set(ladder.axisX, sy, ladder.axisZ);
                if (ladder.level.getBlockState(cursor).isAir()) {
                    BlockState core = (step % 4 == 0)
                            ? Blocks.SEA_LANTERN.defaultBlockState()
                            : SKY_LADDER_SUPPORT_BLOCKS[random.nextInt(SKY_LADDER_SUPPORT_BLOCKS.length)].defaultBlockState();
                    FastBlockPlacer.placeTrackedBlock(ladder.level, cursor, core, aliveBlocks);
                }
            }

            if (step % 12 == 0) {
                ladder.level.playSound(null, ladder.axisX, sy, ladder.axisZ,
                        SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7F, 1.1F);
            }
        }
        return false;
    }

    private void tickSkyLadders() {
        var it = activeSkyLadders.iterator();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int minAllowedY = activeMap.getDeathY() + 1;

        while (it.hasNext()) {
            ActiveSkyLadder ladder = it.next();
            int batchEnd = Math.min(ladder.totalSteps, ladder.nextStep + 6);
            boolean hitCeiling = buildSpiralSteps(ladder, ladder.nextStep, batchEnd, cursor, minAllowedY);
            ladder.nextStep = batchEnd;
            if (hitCeiling || ladder.nextStep >= ladder.totalSteps) {
                it.remove();
            }
        }
    }

    private ItemStack createPowerUpStack(PowerUpType type) {
        return switch (type) {
            case ENDER_PEARL -> new ItemStack(ModItems.ARENA_ENDER_PEARL.get(), 2 + random.nextInt(4));
            case FIREWORK -> {
                ItemStack fw = new ItemStack(ModItems.MYSTERY_FIREWORK.get(), 1);
                fireworkUses.put(MysteryFireworkItem.getOrCreateToken(fw), 3 + random.nextInt(4));
                yield fw;
            }
            case GIANT_TNT -> new ItemStack(ModItems.GIANT_TNT.get(), 1);
            case EXPLOSIVE_SNOWBALL -> new ItemStack(ModItems.EXPLOSIVE_SNOWBALL_BUFF.get(), 1);
            case SKY_LADDER -> new ItemStack(ModItems.SKY_LADDER.get(), 1);
            case CHARGE_VOLLEY -> new ItemStack(ModItems.CHARGE_SNOWBALL.get(), 1);
            case ARENA_ELYTRA -> new ItemStack(ModItems.ARENA_ELYTRA.get(), 1);
            case SKY_TOTEM -> new ItemStack(ModItems.SKY_TOTEM.get(), 1);
        };
    }

    private void equipArenaElytra(ServerPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(Items.ELYTRA) && chest.getTag() != null && chest.getTag().getBoolean("ArenaTempElytra")) {
            return;
        }
        ItemStack elytra = new ItemStack(Items.ELYTRA);
        elytra.getOrCreateTag().putBoolean("Unbreakable", true);
        elytra.getOrCreateTag().putBoolean("ArenaTempElytra", true);
        player.setItemSlot(EquipmentSlot.CHEST, elytra);
        player.inventoryMenu.broadcastChanges();
    }

    private void stripArenaElytra(ServerPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.isEmpty() && chest.getTag() != null && chest.getTag().getBoolean("ArenaTempElytra")) {
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        }
    }

    public void onAirDropLanded(ServerLevel level, AirDropEntity drop) {
        activeDropBeacons.add(new LandingFireworkBeacon(level, drop));
        Vec3 pos = drop.position();
        ModNetwork.sendToDimension(activeMap.getDimension(),
                new ArenaEffectPacket(ArenaEffectPacket.AIRDROP_LAND, pos.x, pos.y, pos.z, 1.0F, 0));
    }

    private void tickLandingFireworkBeacons() {
        var it = activeDropBeacons.iterator();
        while (it.hasNext()) {
            LandingFireworkBeacon beacon = it.next();
            Entity dropEntity = beacon.level.getEntity(beacon.dropUuid);
            if (dropEntity != null && dropEntity.isAlive()) {
                beacon.lastPos = dropEntity.position();
            }
            if (beacon.cooldownTicks <= 0) {
                spawnAirDropSignalFirework(beacon.level, beacon.lastPos);
                beacon.remaining--;
                beacon.cooldownTicks = 20; // 1 firework per second for 10 seconds
                if (beacon.remaining <= 0) {
                    it.remove();
                }
            } else {
                beacon.cooldownTicks--;
            }
        }
    }

    private void spawnAirDropSignalFirework(ServerLevel level, Vec3 pos) {
        ItemStack rocketStack = new ItemStack(Items.FIREWORK_ROCKET);
        CompoundTag fw = new CompoundTag();
        fw.putByte("Flight", (byte) 2);
        ListTag list = new ListTag();
        CompoundTag exp = new CompoundTag();
        exp.putByte("Type", (byte) 1); // Large Ball
        exp.putBoolean("Flicker", true);
        exp.putBoolean("Trail", true);
        exp.putIntArray("Colors", new int[]{0xFFD700, 0x33EEFF, 0xFF55FF});
        exp.putIntArray("FadeColors", new int[]{0xFFFFFF});
        list.add(exp);
        fw.put("Explosions", list);
        rocketStack.getOrCreateTag().put("Fireworks", fw);

        FireworkRocketEntity rocket = new FireworkRocketEntity(level, pos.x, pos.y + 0.6, pos.z, rocketStack);
        level.addFreshEntity(rocket);
    }

    public boolean tryPickupAirDrop(ServerLevel level, ServerPlayer player, AirDropEntity drop) {
        PowerUpType type = drop.getPowerUpType();
        if (type == PowerUpType.SKY_TOTEM && playerHasSkyTotem(player)) {
            return false;
        }

        givePowerUpToPlayer(player, type);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.9F, 1.2F);
        return true;
    }

    private void distributePeriodicSupplyToAlivePlayers() {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ArenaPlayerState st = playerStates.get(player.getUUID());
            if (st == null || !st.isAlive() || player.isSpectator()) {
                continue;
            }
            PowerUpType pick = playerHasSkyTotem(player)
                    ? PowerUpType.rollRandomExcluding(random, PowerUpType.SKY_TOTEM)
                    : PowerUpType.rollRandom(random);
            givePowerUpToPlayer(player, pick);
        }
    }

    public void givePowerUpToPlayer(ServerPlayer player, PowerUpType type) {
        switch (type) {
            case SKY_TOTEM -> {
                ItemStack totem = new ItemStack(ModItems.SKY_TOTEM.get());
                ItemStack existingSlot8 = player.getInventory().getItem(8);
                if (!existingSlot8.isEmpty() && !existingSlot8.is(ModItems.SKY_TOTEM.get())) {
                    // Relocate existing item from slot 8 into slots 1..7 if possible
                    int free = findFreeActiveSlot(player);
                    if (free >= 0) {
                        player.getInventory().setItem(free, existingSlot8.copy());
                    }
                }
                player.getInventory().setItem(8, totem);
                syncPlayerState(player);
            }
            case ENDER_PEARL -> {
                int count = 2 + random.nextInt(4); // 2..5
                insertActivePowerUp(player, new ItemStack(ModItems.ARENA_ENDER_PEARL.get(), count));
            }
            case FIREWORK -> {
                ItemStack fw = new ItemStack(ModItems.MYSTERY_FIREWORK.get(), 1);
                UUID token = MysteryFireworkItem.getOrCreateToken(fw);
                fireworkUses.put(token, 3 + random.nextInt(4)); // secret 3..6 uses
                insertActivePowerUp(player, fw);
            }
            case GIANT_TNT -> insertActivePowerUp(player, new ItemStack(ModItems.GIANT_TNT.get(), 1));
            case EXPLOSIVE_SNOWBALL -> insertActivePowerUp(player, new ItemStack(ModItems.EXPLOSIVE_SNOWBALL_BUFF.get(), 1));
            case SKY_LADDER -> insertActivePowerUp(player, new ItemStack(ModItems.SKY_LADDER.get(), 1));
            case CHARGE_VOLLEY -> insertActivePowerUp(player, new ItemStack(ModItems.CHARGE_SNOWBALL.get(), 1));
            case ARENA_ELYTRA -> insertActivePowerUp(player, new ItemStack(ModItems.ARENA_ELYTRA.get(), 1));
        }
        enforceArenaInventory(player);
        player.inventoryMenu.broadcastChanges();
    }

    private void insertActivePowerUp(ServerPlayer player, ItemStack stack) {
        // First try stacking with an existing matching item in slots 1..7
        for (int slot = 1; slot <= 7; slot++) {
            ItemStack cur = player.getInventory().getItem(slot);
            if (!cur.isEmpty() && ItemStack.isSameItemSameTags(cur, stack) && cur.getCount() < cur.getMaxStackSize()) {
                int add = Math.min(stack.getCount(), cur.getMaxStackSize() - cur.getCount());
                cur.grow(add);
                stack.shrink(add);
                if (stack.isEmpty()) {
                    return;
                }
            }
        }
        // Then try empty hotbar slots 1..7
        for (int slot = 1; slot <= 7; slot++) {
            if (player.getInventory().getItem(slot).isEmpty()) {
                player.getInventory().setItem(slot, stack);
                return;
            }
        }
        // Fallback to backpack slots 9..35
        player.getInventory().add(stack);
    }

    private int findFreeActiveSlot(ServerPlayer player) {
        for (int slot = 1; slot <= 7; slot++) {
            if (player.getInventory().getItem(slot).isEmpty()) {
                return slot;
            }
        }
        for (int slot = 9; slot < 36; slot++) {
            if (player.getInventory().getItem(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    private boolean playerHasSkyTotem(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModItems.SKY_TOTEM.get())) {
                return true;
            }
        }
        return false;
    }

    private boolean tryActivateSkyTotem(ServerPlayer player) {
        ArenaPlayerState st = playerStates.get(player.getUUID());
        int foundSlot = -1;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModItems.SKY_TOTEM.get())) {
                foundSlot = i;
                break;
            }
        }
        if (foundSlot < 0) {
            return false;
        }

        player.getInventory().setItem(foundSlot, ItemStack.EMPTY);
        ServerLevel arenaLevel = server.getLevel(activeMap.getDimension());
        if (arenaLevel == null) {
            return false;
        }

        BlockPos safeColumn = pickRandomAlivePosition();
        double destX = safeColumn != null ? safeColumn.getX() + 0.5 : 0.5;
        double destZ = safeColumn != null ? safeColumn.getZ() + 0.5 : 0.5;
        double destY = Math.max(activeMap.getBaseY() + 64.0, currentMapMaxY + 34.0);

        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        player.teleportTo(arenaLevel, destX, destY, destZ, player.getYRot(), 30.0F);

        // Vanilla Totem screen animation + sound + golden explosion
        arenaLevel.broadcastEntityEvent(player, EntityEvent.TALISMAN_ACTIVATE);
        arenaLevel.playSound(null, destX, destY, destZ, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        ModNetwork.sendToDimension(activeMap.getDimension(),
                new ArenaEffectPacket(ArenaEffectPacket.TOTEM_SAVE, destX, destY + 1.0, destZ, 1.0F, 0));

        if (st != null) {
            st.incrementTotemSaves();
        }
        syncPlayerState(player);
        return true;
    }

    private void spawnScheduledAirDrop() {
        ServerLevel level = server.getLevel(activeMap.getDimension());
        if (level == null || aliveBlocks.isEmpty()) {
            return;
        }
        BlockPos col = pickRandomAlivePosition();
        if (col == null) {
            return;
        }
        int topY = findHighestSolidY(level, col.getX(), col.getZ(), currentMapMaxY + 4, activeMap.getBaseY() - 2);
        PowerUpType type = PowerUpType.rollRandom(random);
        AirDropEntity drop = new AirDropEntity(
                level,
                col.getX() + 0.5,
                topY + 22.0,
                col.getZ() + 0.5,
                topY + 1.15,
                type
        );
        level.addFreshEntity(drop);
    }

    @Nullable
    private BlockPos pickRandomAlivePosition() {
        if (aliveBlocks == null || aliveBlocks.isEmpty()) {
            return null;
        }
        return BlockPos.of(aliveBlocks.sampleRandom(random));
    }

    private int findHighestSolidY(ServerLevel level, int x, int z, int scanTop, int scanBottom) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = scanTop; y >= scanBottom; y--) {
            cursor.set(x, y, z);
            if (!level.getBlockState(cursor).isAir()) {
                return y;
            }
        }
        return activeMap.getBaseY() + 6;
    }

    private void teleportToRandomAliveSurface(ServerPlayer player) {
        ServerLevel arenaLevel = server.getLevel(activeMap.getDimension());
        if (arenaLevel == null) {
            return;
        }
        BlockPos col = pickRandomAlivePosition();
        int tx = col != null ? col.getX() : 0;
        int tz = col != null ? col.getZ() : 0;
        int topY = findHighestSolidY(arenaLevel, tx, tz, currentMapMaxY + 4, activeMap.getBaseY() - 2);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        player.teleportTo(arenaLevel, tx + 0.5, topY + 1.5, tz + 0.5, player.getYRot(), 0.0F);
    }

    private void maintainPlayerVitals(ServerPlayer player) {
        if (!isManagedLevel(player.level()) && phase == Phase.LOBBY) {
            return;
        }
        if (player.hasEffect(MobEffects.MOVEMENT_SPEED)) {
            player.removeEffect(MobEffects.MOVEMENT_SPEED);
        }
        if (player.hasEffect(MobEffects.JUMP)) {
            player.removeEffect(MobEffects.JUMP);
        }
        if (player.getHealth() < player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(20.0F);
    }

    private void tickLobbyParkour(ServerPlayer player) {
        BlockPos feet = player.blockPosition();
        LobbyParkourState st = lobbyParkourStates.computeIfAbsent(player.getUUID(), id -> new LobbyParkourState());

        for (LobbyBuilder.Checkpoint cp : LobbyBuilder.CHECKPOINTS) {
            if (feet.equals(cp.pos())) {
                if (cp.index() == 0 && st.checkpointIndex < 0) {
                    st.checkpointIndex = 0;
                    st.startTick = server.getTickCount();
                    player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
                } else if (cp.index() > st.checkpointIndex) {
                    st.checkpointIndex = cp.index();
                    if (st.startTick < 0) {
                        st.startTick = server.getTickCount();
                    }
                    if (cp.isFinish() && !st.finished) {
                        st.finished = true;
                        spawnCelebrationFireworks(player);
                        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
                    } else if (!cp.isFinish()) {
                        player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.35F);
                    }
                }
                break;
            }
        }

        for (LobbyBuilder.BoatMilestone m : LobbyBuilder.BOAT_MILESTONES) {
            if (m.contains(player.getX(), player.getY(), player.getZ())) {
                if (m.index() > st.maxBoatMilestone) {
                    st.maxBoatMilestone = m.index();
                    st.maxBoatMeters = m.meters();
                    if (m.isFinish()) {
                        spawnCelebrationFireworks(player);
                        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
                    } else {
                        player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.4F);
                    }
                }
                break;
            }
        }

        if (player.getVehicle() instanceof Minecart cart) {
            BlockPos stationPos = LobbyBuilder.MINECART_STATION;
            double distSq = cart.distanceToSqr(stationPos.getX() + 0.5, stationPos.getY() + 0.2, stationPos.getZ() + 0.5);
            if (distSq <= 4.8 && cart.getDeltaMovement().horizontalDistance() < 0.15) {
                cart.setDeltaMovement(LobbyBuilder.MINECART_LAUNCH_DIR);
                cart.hurtMarked = true;
            }
        }

        if (player.getY() < 74.0) {
            teleportToLobbyCheckpoint(player);
        }
    }

    public void teleportToLobbyCheckpoint(ServerPlayer player) {
        if (phase != Phase.LOBBY || !player.level().dimension().equals(ModDimensions.ARENA)) {
            return;
        }
        ServerLevel lobbyLevel = (ServerLevel) player.level();
        player.stopRiding();
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();

        LobbyParkourState st = lobbyParkourStates.get(player.getUUID());
        if (st != null && st.checkpointIndex >= 0 && st.checkpointIndex < LobbyBuilder.CHECKPOINTS.size()) {
            LobbyBuilder.Checkpoint cp = LobbyBuilder.CHECKPOINTS.get(st.checkpointIndex);
            player.teleportTo(lobbyLevel, cp.pos().getX() + 0.5, cp.pos().getY() + 0.1, cp.pos().getZ() + 0.5, cp.yaw(), 0.0F);
        } else {
            BlockPos sp = LobbyBuilder.SPAWN_POS;
            player.teleportTo(lobbyLevel, sp.getX() + 0.5, sp.getY() + 0.1, sp.getZ() + 0.5, 180.0F, 0.0F);
        }
        player.playNotifySound(SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.55F, 1.35F);
    }

    private void maintainLobbyMinecart() {
        ServerLevel arena = server.getLevel(ModDimensions.ARENA);
        if (arena == null) {
            return;
        }
        BlockPos station = LobbyBuilder.MINECART_STATION;
        boolean hasStationCart = false;
        List<Entity> toDiscard = new ArrayList<>();
        List<Boat> idleBoats = new ArrayList<>();

        for (Entity entity : arena.getEntitiesOfClass(
                Entity.class, LOBBY_VEHICLE_AABB, e -> e instanceof Minecart || e instanceof Boat)) {
            if (entity instanceof Minecart cart && cart.getZ() > 200.0) {
                double dx = cart.getX() - (station.getX() + 0.5);
                double dy = cart.getY() - station.getY();
                double dz = cart.getZ() - (station.getZ() + 0.5);
                double distSq = dx * dx + dy * dy + dz * dz;
                if (distSq <= 4.5 && !hasStationCart) {
                    hasStationCart = true;
                } else if (cart.getPassengers().isEmpty() && (cart.tickCount > 40 || cart.getY() < 95.0)) {
                    toDiscard.add(cart);
                }
            } else if (entity instanceof Boat boat && boat.getZ() > 200.0 && boat.getPassengers().isEmpty()) {
                if (boat.getY() < 90.0) {
                    toDiscard.add(boat);
                } else {
                    idleBoats.add(boat);
                }
            }
        }
        for (int i = 20; i < idleBoats.size(); i++) {
            toDiscard.add(idleBoats.get(i));
        }
        for (Entity extra : toDiscard) {
            extra.discard();
        }
        if (!hasStationCart) {
            Minecart cart = new Minecart(arena, station.getX() + 0.5, station.getY() + 0.2, station.getZ() + 0.5);
            cart.setInvulnerable(true);
            arena.addFreshEntity(cart);
        }
    }

    private void populateLobbyChests(ServerLevel arena) {
        Item[] boatTypes = {
                Items.OAK_BOAT, Items.SPRUCE_BOAT, Items.BIRCH_BOAT,
                Items.CHERRY_BOAT, Items.DARK_OAK_BOAT, Items.ACACIA_BOAT,
                Items.JUNGLE_BOAT, Items.MANGROVE_BOAT, Items.BAMBOO_RAFT
        };
        if (arena.getBlockEntity(LobbyBuilder.BOAT_CHEST_POS) instanceof ChestBlockEntity boatChest) {
            boolean changed = false;
            for (int slot = 0; slot < boatChest.getContainerSize(); slot++) {
                if (boatChest.getItem(slot).isEmpty()) {
                    boatChest.setItem(slot, new ItemStack(boatTypes[slot % boatTypes.length]));
                    changed = true;
                }
            }
            if (changed) {
                boatChest.setChanged();
            }
        }
        if (arena.getBlockEntity(LobbyBuilder.ELYTRA_CHEST_POS) instanceof ChestBlockEntity elytraChest) {
            boolean changed = false;
            for (int slot = 0; slot < elytraChest.getContainerSize(); slot++) {
                if (elytraChest.getItem(slot).isEmpty()) {
                    ItemStack elytra = new ItemStack(Items.ELYTRA);
                    elytra.getOrCreateTag().putBoolean("Unbreakable", true);
                    elytraChest.setItem(slot, elytra);
                    changed = true;
                }
            }
            if (changed) {
                elytraChest.setChanged();
            }
        }
        if (arena.getBlockEntity(LobbyBuilder.FIREWORK_CHEST_POS) instanceof ChestBlockEntity fwChest) {
            boolean changed = false;
            for (int slot = 0; slot < fwChest.getContainerSize(); slot++) {
                if (fwChest.getItem(slot).isEmpty()) {
                    ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET, 64);
                    CompoundTag fwTag = new CompoundTag();
                    fwTag.putByte("Flight", (byte) 2);
                    stack.getOrCreateTag().put("Fireworks", fwTag);
                    fwChest.setItem(slot, stack);
                    changed = true;
                }
            }
            if (changed) {
                fwChest.setChanged();
            }
        }
    }

    private void enforceArenaInventory(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        // Keep Infinite Snowball in slot 0
        ItemStack slot0 = player.getInventory().getItem(0);
        if (!slot0.is(ModItems.INFINITE_SNOWBALL.get())) {
            int foundSnowball = -1;
            for (int i = 1; i < player.getInventory().getContainerSize(); i++) {
                if (player.getInventory().getItem(i).is(ModItems.INFINITE_SNOWBALL.get())) {
                    foundSnowball = i;
                    break;
                }
            }
            if (foundSnowball >= 0) {
                ItemStack existing = player.getInventory().getItem(foundSnowball);
                player.getInventory().setItem(foundSnowball, slot0.isEmpty() ? ItemStack.EMPTY : slot0.copy());
                player.getInventory().setItem(0, existing);
            } else {
                if (!slot0.isEmpty()) {
                    int free = findFreeActiveSlot(player);
                    if (free >= 0) {
                        player.getInventory().setItem(free, slot0.copy());
                    }
                }
                player.getInventory().setItem(0, new ItemStack(ModItems.INFINITE_SNOWBALL.get()));
            }
        }
        // Maintain temporary Elytra in chest slot & strip stray copies from backpack
        ArenaPlayerState playerSt = playerStates.get(player.getUUID());
        boolean wantElytra = playerSt != null && playerSt.isElytraActive();
        if (wantElytra) {
            equipArenaElytra(player);
        } else {
            stripArenaElytra(player);
        }
        // Only clean stray temporary elytra copies from main backpack & offhand (NEVER wipe armor chest slot 38!)
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack invItem = player.getInventory().items.get(i);
            if (!invItem.isEmpty() && invItem.getTag() != null && invItem.getTag().getBoolean("ArenaTempElytra")) {
                player.getInventory().items.set(i, ItemStack.EMPTY);
            }
        }
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty() && offhand.getTag() != null && offhand.getTag().getBoolean("ArenaTempElytra")) {
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
        // Keep Sky Totem strictly in slot 8 if held
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (i == 8) {
                continue;
            }
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(ModItems.SKY_TOTEM.get())) {
                ItemStack s8 = player.getInventory().getItem(8);
                if (!s8.is(ModItems.SKY_TOTEM.get())) {
                    player.getInventory().setItem(i, s8.isEmpty() ? ItemStack.EMPTY : s8.copy());
                    player.getInventory().setItem(8, st);
                } else {
                    player.getInventory().setItem(i, ItemStack.EMPTY);
                }
            }
        }
    }

    private int getRemainingBlocksPercent() {
        return (int) Math.max(0, Math.min(100, Math.round(100.0 * aliveBlocks.size() / Math.max(1, initialBlockCount))));
    }

    private int countAliveIncludingGrace() {
        int alive = disconnectedGrace.size();
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (disconnectedGrace.containsKey(sp.getUUID())) {
                continue;
            }
            ArenaPlayerState st = playerStates.get(sp.getUUID());
            if (st != null && st.isAlive()) {
                alive++;
            }
        }
        return alive;
    }

    private void broadcastSyncAll() {
        int alive = countAliveIncludingGrace();
        int remainingPct = getRemainingBlocksPercent();
        lastSyncedRemainingPct = remainingPct;
        int countdownSec = (int) Math.ceil(countdownTicks / 20.0);
        int elapsedSec = matchTicks / 20;
        String mapDisplay = (phase == Phase.LOBBY)
                ? (selectedLobbyMap == null ? "随机地图" : selectedLobbyMap.getDisplayName())
                : activeMap.getDisplayName();

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.hasDisconnected() || pendingLoginTeleports.containsKey(player.getUUID())) {
                continue;
            }
            sendSyncPacket(player, alive, remainingPct, countdownSec, elapsedSec, mapDisplay);
        }
    }

    private void syncPlayerState(ServerPlayer player) {
        int alive = countAliveIncludingGrace();
        int remainingPct = getRemainingBlocksPercent();
        lastSyncedRemainingPct = remainingPct;
        int countdownSec = (int) Math.ceil(countdownTicks / 20.0);
        int elapsedSec = matchTicks / 20;
        String mapDisplay = (phase == Phase.LOBBY)
                ? (selectedLobbyMap == null ? "随机地图" : selectedLobbyMap.getDisplayName())
                : activeMap.getDisplayName();
        sendSyncPacket(player, alive, remainingPct, countdownSec, elapsedSec, mapDisplay);
    }

    private void sendSyncPacket(ServerPlayer player, int alive, int remainingPct, int countdownSec, int elapsedSec, String mapDisplay) {
        if (player.hasDisconnected()) {
            return;
        }
        ArenaPlayerState st = playerStates.get(player.getUUID());
        int expTicks = st != null ? st.getExplosiveTicks() : 0;
        boolean hasTotem = playerHasSkyTotem(player);
        int chargeVolleyTicks = st != null ? st.getChargeVolleyTicks() : 0;
        int elytraTicks = st != null ? st.getElytraTicks() : 0;
        boolean hasFlyingTnt = activeFlyingTnt.containsKey(player.getUUID());

        int expMax = st != null ? st.getExplosiveMaxTicks() : 300;
        int chargeVolleyMax = st != null ? st.getChargeVolleyMaxTicks() : 400;
        int elytraMax = st != null ? st.getElytraMaxTicks() : 400;

        ModNetwork.sendToPlayer(player, new SyncPlayerStatePacket(
                phase.ordinal(),
                mapDisplay,
                alive,
                totalParticipants,
                elapsedSec,
                remainingPct,
                countdownSec,
                expTicks,
                hasTotem,
                victoryWinnerName,
                celebratingTicks,
                soloPractice,
                chargeVolleyTicks,
                elytraTicks,
                hasFlyingTnt,
                expMax,
                chargeVolleyMax,
                elytraMax
        ));
    }

    private void sendTitleToAll(Component title, Component subtitle, int fadeIn, int stay, int fadeOut) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.hasDisconnected()) {
                continue;
            }
            player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
            player.connection.send(new ClientboundSetTitleTextPacket(title));
            player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        }
    }

    private void playSoundToAll(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.hasDisconnected()) {
                continue;
            }
            player.playNotifySound(sound, SoundSource.PLAYERS, volume, pitch);
        }
    }
}
