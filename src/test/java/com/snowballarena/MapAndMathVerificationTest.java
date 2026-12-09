package com.snowballarena;

import com.snowballarena.client.ClientArenaState;
import com.snowballarena.entity.AirDropEntity;
import com.snowballarena.game.ArenaConfig;
import com.snowballarena.game.ArenaGameManager;
import com.snowballarena.game.ArenaPlayerState;
import com.snowballarena.game.CoyoteJumpLogic;
import com.snowballarena.game.PowerUpType;
import com.snowballarena.game.SnowballBallistics;
import com.snowballarena.item.ArenaElytraItem;
import com.snowballarena.item.ChargeSnowballItem;
import com.snowballarena.item.ExplosiveSnowballBuffItem;
import com.snowballarena.item.SkyLadderItem;
import com.snowballarena.map.ArenaMapType;
import com.snowballarena.map.ColorHourglassMap;
import com.snowballarena.map.LobbyBuilder;
import com.snowballarena.map.MapBlueprint;
import com.snowballarena.network.ArenaEffectPacket;
import com.snowballarena.network.CoyoteJumpPacket;
import com.snowballarena.network.DetonateTntPacket;
import com.snowballarena.network.FireSnowballPacket;
import com.snowballarena.network.LobbyCheckpointPacket;
import com.snowballarena.network.SnowballVolleyPacket;
import com.snowballarena.network.SyncPlayerStatePacket;
import com.snowballarena.world.BatchBlockBreaker;
import com.snowballarena.world.FastBlockPlacer;
import com.snowballarena.world.PackedBlockPool;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class MapAndMathVerificationTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void testAllArenaMapsMeetExpandedScaleHeightAndSafety() {
        assertEquals(9, ArenaMapType.values().length, "Expected 9 arena maps (Siheyuan removed; Babel/Pagoda/Helix added)");
        StringBuilder allIssues = new StringBuilder();
        for (ArenaMapType mapType : ArenaMapType.values()) {
            MapBlueprint bp = mapType.buildBlueprint();
            int count = bp.getBlockCount();
            int height = bp.getHeight();
            int[] bounds = bp.getBounds();

            Set<Block> distinctBlocks = new HashSet<>();
            for (BlockState st : bp.getBlocks().values()) {
                distinctBlocks.add(st.getBlock());
            }

            System.out.printf("MAP %-10s | blocks=%5d | height=%2d | palette=%2d | spawns=%2d | bounds=[%d..%d, %d..%d, %d..%d]%n",
                    mapType.getId(), count, height, distinctBlocks.size(), bp.getSpawnPoints().size(),
                    bounds[0], bounds[3], bounds[1], bounds[4], bounds[2], bounds[5]);

            boolean tallMap = mapType == ArenaMapType.HOURGLASS
                    || mapType == ArenaMapType.BABEL
                    || mapType == ArenaMapType.PAGODA
                    || mapType == ArenaMapType.HELIX;
            int minAllowedHeight = tallMap ? 64 : 28;
            int maxAllowedHeight = tallMap ? 78 : 48;
            int maxAllowedY = tallMap ? 176 : 148;
            List<String> issues = bp.validate(42000, 96000, minAllowedHeight, maxAllowedHeight, 16);
            int minSpawnY = bounds[4] - (tallMap ? 8 : 18);
            for (BlockPos sp : bp.getSpawnPoints()) {
                if (sp.getY() < minSpawnY) {
                    issues.add("Spawn " + sp + " is below top-tier floor Y=" + minSpawnY);
                }
            }
            if (bounds[0] < -58 || bounds[3] > 58 || bounds[1] < 95 || bounds[4] > maxAllowedY || bounds[2] < -58 || bounds[5] > 58) {
                issues.add(String.format("Bounds overflow [-58..58, 95..%d, -58..58]: [%d..%d, %d..%d, %d..%d]",
                        maxAllowedY, bounds[0], bounds[3], bounds[1], bounds[4], bounds[2], bounds[5]));
            }
            if (distinctBlocks.size() < 18) {
                issues.add("Palette too small: " + distinctBlocks.size() + " distinct blocks (< 18)");
            }
            if (!issues.isEmpty()) {
                allIssues.append("[").append(mapType.getId()).append("]: ")
                        .append(String.join("; ", issues)).append(" | ");
            }
        }
        assertTrue(allIssues.isEmpty(), "Map validation failures: " + allIssues);
    }

    @Test
    void testColorHourglassMapStructureAndRequirements() {
        MapBlueprint hg = ColorHourglassMap.build();

        // 1. 2x2 decorative Command Block pillar at waist (-1..0, 131..132, -1..0)
        for (int x = -1; x <= 0; x++) {
            for (int y = ColorHourglassMap.WAIST_Y; y <= ColorHourglassMap.WAIST_Y + 1; y++) {
                for (int z = -1; z <= 0; z++) {
                    assertTrue(hg.get(x, y, z).is(Blocks.COMMAND_BLOCK),
                            "Command block core must exist at (" + x + "," + y + "," + z + ")");
                }
            }
        }

        // 2. Upper inverted pyramid (Y=134..164): strict 1:1 gradient (only ONE square ring cheb == 3 + t per Y)
        //    and multi-category harmonizing palette (>= 45 distinct blocks across the 31 tiers)
        assertEquals(31, ColorHourglassMap.UPPER_TIER_COUNT);
        assertEquals(31, ColorHourglassMap.UPPER_TIER_PALETTES.length);
        Set<Block> upperDistinctBlocks = new HashSet<>();
        for (int t = 0; t < ColorHourglassMap.UPPER_TIER_COUNT; t++) {
            int y = ColorHourglassMap.UPPER_START_Y + t;
            int r = 3 + t;
            Set<Block> allowedAtTier = new HashSet<>();
            for (BlockState bs : ColorHourglassMap.UPPER_TIER_PALETTES[t]) {
                allowedAtTier.add(bs.getBlock());
            }
            for (int c = -r; c <= r; c++) {
                Block north = hg.get(c, y, -r).getBlock();
                Block south = hg.get(c, y, r).getBlock();
                assertTrue(allowedAtTier.contains(north), "Tier t=" + t + " Y=" + y + " unexpected block " + north);
                assertTrue(allowedAtTier.contains(south), "Tier t=" + t + " Y=" + y + " unexpected block " + south);
                upperDistinctBlocks.add(north);
                upperDistinctBlocks.add(south);
            }
            // Verify 1:1 single-ring wall step (no 2 or 3 wide horizontal ledges at same Y!)
            if (t >= 6) {
                assertTrue(hg.hasBlock(r, y, 5), "Expected 1:1 ring at x=" + r + ", y=" + y + ", z=5");
                assertFalse(hg.hasBlock(r - 1, y, 5), "Ring at y=" + y + " must be 1-wide (no inner step at " + (r - 1) + ")");
                assertFalse(hg.hasBlock(r + 1, y, 5), "Ring at y=" + y + " must be 1-wide (no outer step at " + (r + 1) + ")");
            }
        }
        assertTrue(upperDistinctBlocks.size() >= 45,
                "Upper inverted pyramid must include rich non-clay block variety (>= 45 distinct blocks), got " + upperDistinctBlocks.size());

        // 3. Sealed top skylight lid at Y=166 across [-34..34] (zero holes!)
        for (int x = -34; x <= 34; x++) {
            for (int z = -34; z <= 34; z++) {
                assertTrue(hg.hasBlock(x, 166, z), "Hourglass top lid at Y=166 must be completely sealed at (" + x + "," + z + ")");
            }
        }

        // 4. Lower chaotic pyramid (Y=96..130): 1:1 single ring on upper slope + >= 35 distinct blocks
        for (int y : new int[]{109, 115, 121, 127}) {
            int r = 134 - y;
            assertTrue(hg.hasBlock(r, y, 3), "Lower 1:1 wall missing at (" + r + "," + y + ",3)");
            assertFalse(hg.hasBlock(r - 1, y, 3), "Lower 1:1 wall must stay 1-wide at (" + (r - 1) + "," + y + ",3)");
            assertFalse(hg.hasBlock(r + 1, y, 3), "Lower 1:1 wall must stay 1-wide at (" + (r + 1) + "," + y + ",3)");
        }
        Set<Block> lowerBlocks = new HashSet<>();
        for (Long2ObjectMap.Entry<BlockState> entry : hg.getBlocks().long2ObjectEntrySet()) {
            int by = BlockPos.getY(entry.getLongKey());
            if (by >= 96 && by <= 130) {
                lowerBlocks.add(entry.getValue().getBlock());
            }
        }
        assertTrue(lowerBlocks.size() >= 35,
                "Lower chaotic pyramid should contain >= 35 distinct blocks, got " + lowerBlocks.size());
    }

    @Test
    void testLobbyParkourElementsCheckpointsAndRailConnectivity() {
        MapBlueprint lobby = LobbyBuilder.build();
        List<String> issues = lobby.validate(8000, 55000, 25, 85, 1);
        assertTrue(issues.isEmpty(), "Lobby validation failed: " + String.join("; ", issues));

        int[] bounds = lobby.getBounds();
        assertTrue(bounds[2] > 170, "Lobby minZ (" + bounds[2] + ") must stay strictly clear of arena bounds [-58..58]");
        assertEquals(10, LobbyBuilder.CHECKPOINTS.size(), "Lobby should feature 10 progressive checkpoints");

        Set<Block> blocksPresent = new HashSet<>();
        Map<BlockPos, BlockState> railNodes = new HashMap<>();
        int limeCount = 0;
        int blueIceCount = 0;
        int rafeldBlocks = 0;
        Set<Block> rafeldMaterials = new HashSet<>();

        for (Long2ObjectMap.Entry<BlockState> entry : lobby.getBlocks().long2ObjectEntrySet()) {
            long packed = entry.getLongKey();
            BlockState state = entry.getValue();
            Block b = state.getBlock();
            blocksPresent.add(b);
            if (b instanceof BaseRailBlock) {
                railNodes.put(BlockPos.of(packed), state);
            }
            if (b == Blocks.LIME_CONCRETE) {
                limeCount++;
            }
            if (b == Blocks.BLUE_ICE) {
                blueIceCount++;
            }
            int x = BlockPos.getX(packed);
            if (x >= 85 && x <= 93) {
                rafeldBlocks++;
                rafeldMaterials.add(b);
            }
        }

        assertTrue(blocksPresent.contains(Blocks.SLIME_BLOCK), "Lobby must include Slime Blocks");
        assertTrue(blocksPresent.contains(Blocks.LADDER), "Lobby must include Ladders");
        assertTrue(blocksPresent.contains(Blocks.OAK_FENCE), "Lobby must include Oak Fences");
        assertTrue(blocksPresent.contains(Blocks.IRON_BARS), "Lobby must include Iron Bars");
        assertTrue(blocksPresent.contains(Blocks.CYAN_STAINED_GLASS_PANE), "Lobby must include Glass Panes");
        assertTrue(blocksPresent.contains(Blocks.END_ROD), "Lobby must include End Rods");
        assertTrue(blocksPresent.contains(Blocks.HONEY_BLOCK), "Lobby must include Honey Blocks");
        assertTrue(blocksPresent.contains(Blocks.BLUE_ICE), "Lobby must include Blue Ice");
        assertTrue(blocksPresent.contains(Blocks.POWERED_RAIL), "Lobby must include Powered Rails");
        assertTrue(blocksPresent.contains(Blocks.ACTIVATOR_RAIL), "Lobby must include Activator Rail");
        assertTrue(blocksPresent.contains(Blocks.STONE_BUTTON), "Lobby must include Station Launch Button");
        assertTrue(limeCount >= 120, "Lobby must include parallel Easy LIME_CONCRETE parkour route, got " + limeCount);
        assertTrue(blueIceCount >= 1500, "Lobby must include 5-wide BLUE_ICE Boat Speedway, got " + blueIceCount);

        // Verify all 3 interactive Lobby Chests (Boat, Elytra, Firework) exist with open AIR lid space above
        for (BlockPos chestPos : List.of(LobbyBuilder.BOAT_CHEST_POS, LobbyBuilder.ELYTRA_CHEST_POS, LobbyBuilder.FIREWORK_CHEST_POS)) {
            assertTrue(lobby.get(chestPos.getX(), chestPos.getY(), chestPos.getZ()).is(Blocks.CHEST),
                    "Missing lobby chest at " + chestPos);
            assertFalse(lobby.hasBlock(chestPos.getX(), chestPos.getY() + 1, chestPos.getZ()),
                    "Chest lid blocked above " + chestPos);
        }

        // Verify 9 multi-elevation Boat Speedway Milestones have pressure plates over solid track
        assertEquals(9, LobbyBuilder.BOAT_MILESTONES.size());
        int minMilestoneY = 200;
        int maxMilestoneY = 0;
        for (LobbyBuilder.BoatMilestone m : LobbyBuilder.BOAT_MILESTONES) {
            int midX = (m.minX() + m.maxX()) / 2;
            int midZ = (m.minZ() + m.maxZ()) / 2;
            minMilestoneY = Math.min(minMilestoneY, m.y());
            maxMilestoneY = Math.max(maxMilestoneY, m.y());
            assertTrue(lobby.get(midX, m.y() + 1, midZ).is(Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE),
                    "Boat milestone " + m.meters() + "m must place pressure plate at (" + midX + "," + (m.y() + 1) + "," + midZ + ")");
            assertTrue(lobby.hasBlock(midX, m.y(), midZ), "Boat milestone track missing floor at " + m.meters() + "m");
        }
        assertTrue(maxMilestoneY - minMilestoneY >= 8, "Twisty boat track should descend across multiple elevations");

        // Verify Stage 2 Headhitter open-sky launch gaps are unobstructed above Y=107
        assertFalse(lobby.hasBlock(-12, 107, 218), "Stage 2 gap x=-12 must not have low ceiling blocking jump");
        assertFalse(lobby.hasBlock(-13, 107, 218), "Stage 2 gap x=-13 must not have low ceiling blocking jump");
        assertFalse(lobby.hasBlock(-16, 107, 218), "Stage 2 gap x=-16 must not have low ceiling blocking momentum jump");
        assertFalse(lobby.hasBlock(-17, 107, 218), "Stage 2 gap x=-17 must not have low ceiling blocking momentum jump");
        assertFalse(lobby.hasBlock(-18, 107, 218), "Stage 2 gap x=-18 must not have low ceiling blocking momentum jump");

        // Verify Giant Romantic Purple-Gradient "Rafeld" Sky Monument
        assertTrue(rafeldBlocks >= 4000, "Rafeld calligraphic sky monument should contain >= 4000 sculpted blocks, got " + rafeldBlocks);
        assertTrue(rafeldMaterials.contains(Blocks.PURPLE_CONCRETE) && rafeldMaterials.contains(Blocks.AMETHYST_BLOCK),
                "Rafeld monument must showcase royal purple & amethyst gradient blocks");
        assertTrue(rafeldMaterials.contains(Blocks.PEARLESCENT_FROGLIGHT) || rafeldMaterials.contains(Blocks.CHERRY_PLANKS),
                "Rafeld monument must include lilac/pearlescent highlight gradient stops");

        for (LobbyBuilder.Checkpoint cp : LobbyBuilder.CHECKPOINTS) {
            BlockPos p = cp.pos();
            BlockState plate = lobby.get(p.getX(), p.getY(), p.getZ());
            assertTrue(plate.is(Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE) || plate.is(Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE),
                    "Checkpoint #" + cp.index() + " must be a pressure plate at " + p);
            assertTrue(lobby.hasBlock(p.getX(), p.getY() - 1, p.getZ()),
                    "Checkpoint #" + cp.index() + " must have solid block underneath");
            assertFalse(lobby.hasBlock(p.getX(), p.getY() + 1, p.getZ()),
                    "Checkpoint #" + cp.index() + " must have open headroom above");
        }

        BlockPos station = LobbyBuilder.MINECART_STATION;
        assertTrue(railNodes.containsKey(station), "Minecart station rail must exist at " + station);

        Set<BlockPos> visited = new HashSet<>();
        BlockPos prev = null;
        BlockPos cur = station;
        BlockPos reachedActivator = null;

        while (cur != null) {
            assertTrue(visited.add(cur), "Rail loop detected at " + cur);
            BlockState railState = railNodes.get(cur);
            assertNotNull(railState, "Missing rail at " + cur);

            assertTrue(lobby.hasBlock(cur.getX(), cur.getY() - 1, cur.getZ()),
                    "Rail " + cur + " missing floor below");
            assertFalse(lobby.hasBlock(cur.getX(), cur.getY() + 1, cur.getZ()),
                    "Rail " + cur + " obstructed at y+1");
            assertFalse(lobby.hasBlock(cur.getX(), cur.getY() + 2, cur.getZ()),
                    "Rail " + cur + " obstructed at y+2");

            if (railState.getBlock() instanceof PoweredRailBlock) {
                if (!cur.equals(station)) {
                    assertTrue(railState.getValue(PoweredRailBlock.POWERED),
                            "Track Powered/Activator rail at " + cur + " must have POWERED=true");
                    assertTrue(lobby.get(cur.getX(), cur.getY() - 1, cur.getZ()).is(Blocks.REDSTONE_BLOCK),
                            "Track Powered/Activator rail at " + cur + " must sit on REDSTONE_BLOCK");
                }
                if (railState.is(Blocks.ACTIVATOR_RAIL)) {
                    reachedActivator = cur;
                }
            }

            BlockPos[] endpoints = getRailEndpoints(cur, railState);
            BlockPos next = null;
            for (BlockPos ep : endpoints) {
                BlockPos candidate = railNodes.containsKey(ep)
                        ? ep
                        : (railNodes.containsKey(ep.below()) ? ep.below() : null);
                if (candidate == null || candidate.equals(prev)) {
                    continue;
                }
                BlockPos[] reverseEps = getRailEndpoints(candidate, railNodes.get(candidate));
                boolean connectsBack = reverseEps[0].equals(cur) || reverseEps[1].equals(cur)
                        || ((reverseEps[0].below().equals(cur) || reverseEps[1].below().equals(cur))
                        && (endpoints[0].equals(candidate) || endpoints[1].equals(candidate)));
                assertTrue(connectsBack,
                        "Rail shape mismatch between " + cur + " (" + railState + ") and " + candidate + " (" + railNodes.get(candidate) + ")");
                next = candidate;
                break;
            }
            prev = cur;
            cur = next;
        }

        assertNotNull(reachedActivator, "Walk from station must reach Activator Rail cleanly");
        assertTrue(visited.size() >= 40, "Expected at least 40 connected coaster rails, got " + visited.size());
        assertEquals(railNodes.size(), visited.size(),
                "Every placed rail in lobby (" + railNodes.size() + ") must belong to the connected track (visited " + visited.size() + ")");
    }

    private static BlockPos[] getRailEndpoints(BlockPos pos, BlockState state) {
        RailShape shape = (state.getBlock() instanceof PoweredRailBlock)
                ? state.getValue(PoweredRailBlock.SHAPE)
                : state.getValue(RailBlock.SHAPE);
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        return switch (shape) {
            case NORTH_SOUTH -> new BlockPos[]{new BlockPos(x, y, z - 1), new BlockPos(x, y, z + 1)};
            case EAST_WEST -> new BlockPos[]{new BlockPos(x - 1, y, z), new BlockPos(x + 1, y, z)};
            case NORTH_EAST -> new BlockPos[]{new BlockPos(x, y, z - 1), new BlockPos(x + 1, y, z)};
            case NORTH_WEST -> new BlockPos[]{new BlockPos(x, y, z - 1), new BlockPos(x - 1, y, z)};
            case SOUTH_EAST -> new BlockPos[]{new BlockPos(x, y, z + 1), new BlockPos(x + 1, y, z)};
            case SOUTH_WEST -> new BlockPos[]{new BlockPos(x, y, z + 1), new BlockPos(x - 1, y, z)};
            case ASCENDING_EAST -> new BlockPos[]{new BlockPos(x + 1, y + 1, z), new BlockPos(x - 1, y, z)};
            case ASCENDING_WEST -> new BlockPos[]{new BlockPos(x - 1, y + 1, z), new BlockPos(x + 1, y, z)};
            case ASCENDING_NORTH -> new BlockPos[]{new BlockPos(x, y + 1, z - 1), new BlockPos(x, y, z + 1)};
            case ASCENDING_SOUTH -> new BlockPos[]{new BlockPos(x, y + 1, z + 1), new BlockPos(x, y, z - 1)};
        };
    }

    @Test
    void testShotgunBallisticsBoostStackingSupplyRulesAndNewPowerUps() {
        ArenaConfig cfg = new ArenaConfig();
        assertEquals(10, cfg.fireRatePerSecond);
        assertEquals(3, cfg.snowballPelletCount);
        assertEquals(2, cfg.getSnowballCooldownTicks());
        assertEquals(0.03F, cfg.snowballGravity, 1e-6F);
        assertEquals(2.35F, cfg.snowballSpeed, 1e-6F);
        assertEquals(0.72, cfg.fireworkHorizontalSpeed, 1e-6);

        assertEquals(0.28, AirDropEntity.FALL_SPEED, 1e-6);
        assertEquals(10, ArenaGameManager.AIRDROP_BEACON_FIREWORK_COUNT);
        assertEquals(1.8, cfg.airDropMultiplier, 1e-6);
        assertEquals(5, cfg.minAirDropsFirstThreeMinutes);
        assertEquals(480, cfg.overtimeAirDropIntervalTicks);
        assertEquals(600, cfg.getNthSupplyTick(1));
        assertEquals(1400, cfg.getNthSupplyTick(2));
        assertEquals(2400, cfg.getNthSupplyTick(3));
        assertEquals(3600, cfg.getNthSupplyTick(4));
        assertEquals(60, cfg.supplySlowdownThresholdPercent);
        assertEquals(600, cfg.calculateNextSupplyIntervalTicks(600, 100));
        assertEquals(600, cfg.calculateNextSupplyIntervalTicks(600, 65));
        assertEquals(600, cfg.calculateNextSupplyIntervalTicks(600, 61));
        assertEquals(800, cfg.calculateNextSupplyIntervalTicks(600, 60));
        assertEquals(1000, cfg.calculateNextSupplyIntervalTicks(800, 45));
        assertEquals(1200, cfg.calculateNextSupplyIntervalTicks(1000, 20));

        assertEquals(100, cfg.initialMapIntegrityPercent);

        assertEquals(8, PowerUpType.values().length);
        assertEquals(34, PowerUpType.FIREWORK.getWeight());
        for (PowerUpType type : PowerUpType.values()) {
            if (type != PowerUpType.FIREWORK) {
                assertTrue(PowerUpType.FIREWORK.getWeight() > type.getWeight(),
                        "FIREWORK weight must dominate other power-ups: " + type);
            }
        }
        assertEquals("§4TNT", PowerUpType.GIANT_TNT.getDisplayName());
        assertEquals(300, ExplosiveSnowballBuffItem.DURATION_TICKS);
        assertEquals(400, ChargeSnowballItem.DURATION_TICKS);
        assertEquals(40, ChargeSnowballItem.MAX_CHARGE_TICKS);
        assertEquals(5.0F, ChargeSnowballItem.EXTRA_SPREAD_DEGREES, 1e-6F);
        assertEquals(5, ChargeSnowballItem.calculateChargedPelletCount(0));
        assertEquals(11, ChargeSnowballItem.calculateChargedPelletCount(10));
        assertEquals(25, ChargeSnowballItem.calculateChargedPelletCount(20));
        assertEquals(56, ChargeSnowballItem.calculateChargedPelletCount(30));
        assertEquals(125, ChargeSnowballItem.calculateChargedPelletCount(40));
        assertEquals(5, ChargeSnowballItem.calculateChargedPelletCount(-5));
        assertEquals(125, ChargeSnowballItem.calculateChargedPelletCount(80));
        assertEquals(5, ChargeSnowballItem.calculateChargedPelletCount(-1.0));
        assertEquals(125, ChargeSnowballItem.calculateChargedPelletCount(4.0));
        assertEquals(36, SkyLadderItem.STEP_COUNT);
        assertEquals(12, SkyLadderItem.STEPS_PER_TURN);
        assertEquals(3, SkyLadderItem.FOOTPRINT_HALF);
        assertEquals(2, SkyLadderItem.SUPPORT_DEPTH);
        assertEquals(100, SkyLadderItem.resolveFootBlockY(101.0, true, 89));
        assertEquals(100, SkyLadderItem.resolveFootBlockY(100.5, true, 89));
        assertEquals(104, SkyLadderItem.resolveFootBlockY(105.3, false, 89));
        assertEquals(89, SkyLadderItem.resolveFootBlockY(85.0, false, 89));

        // Verify compact 7x7 spiral geometry across all 4 cardinal directions
        int basePy = 105;
        for (Direction startDir : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            Direction right = startDir.getClockWise();
            int px = 10;
            int pz = -8;
            int axisX = px + startDir.getStepX() * 2 + right.getStepX() * 2;
            int axisZ = pz + startDir.getStepZ() * 2 + right.getStepZ() * 2;

            boolean coversPlayerFoot = false;
            for (int[] uv : SkyLadderItem.ENTRY_LANDING_UV) {
                int wx = SkyLadderItem.worldX(axisX, startDir, uv[0], uv[1]);
                int wz = SkyLadderItem.worldZ(axisZ, startDir, uv[0], uv[1]);
                assertTrue(Math.abs(wx - axisX) <= SkyLadderItem.FOOTPRINT_HALF);
                assertTrue(Math.abs(wz - axisZ) <= SkyLadderItem.FOOTPRINT_HALF);
                if (wx == px && wz == pz) {
                    coversPlayerFoot = true;
                }
            }
            assertTrue(coversPlayerFoot, "Entry platform must sit directly under player feet for " + startDir);

            boolean step0InFront = false;
            for (int step = 0; step < SkyLadderItem.STEP_COUNT; step++) {
                SkyLadderItem.SpiralStepLayout layout = SkyLadderItem.computeSpiralStepLayout(basePy, step);
                assertEquals(basePy + step, layout.stepY());
                assertEquals((step / 3) % 4, layout.legIndex());
                assertEquals(2, layout.stairOffsetsUV().length);
                assertEquals(step % 3 == 2 ? 4 : 0, layout.landingOffsetsUV().length);

                // Next revolution bottom support block sits 12 - SUPPORT_DEPTH blocks above -> 9 blocks headroom over stair top (stepY + 1)
                int nextTurnLowestY = basePy + step + SkyLadderItem.STEPS_PER_TURN - SkyLadderItem.SUPPORT_DEPTH;
                int stairTopSurfaceY = layout.stepY() + 1;
                assertTrue(nextTurnLowestY - stairTopSurfaceY >= 9, "Headroom between spiral turns must be >= 9 blocks");

                for (int[] uv : layout.stairOffsetsUV()) {
                    int wx = SkyLadderItem.worldX(axisX, startDir, uv[0], uv[1]);
                    int wz = SkyLadderItem.worldZ(axisZ, startDir, uv[0], uv[1]);
                    assertTrue(Math.abs(wx - axisX) <= SkyLadderItem.FOOTPRINT_HALF, "Spiral stair exceeded 7x7 bounds");
                    assertTrue(Math.abs(wz - axisZ) <= SkyLadderItem.FOOTPRINT_HALF, "Spiral stair exceeded 7x7 bounds");
                    if (step == 0 && wx == px + startDir.getStepX() && wz == pz + startDir.getStepZ()) {
                        step0InFront = true;
                    }
                }
                for (int[] uv : layout.landingOffsetsUV()) {
                    int wx = SkyLadderItem.worldX(axisX, startDir, uv[0], uv[1]);
                    int wz = SkyLadderItem.worldZ(axisZ, startDir, uv[0], uv[1]);
                    assertTrue(Math.abs(wx - axisX) <= SkyLadderItem.FOOTPRINT_HALF, "Corner landing exceeded 7x7 bounds");
                    assertTrue(Math.abs(wz - axisZ) <= SkyLadderItem.FOOTPRINT_HALF, "Corner landing exceeded 7x7 bounds");
                }
            }
            assertTrue(step0InFront, "Step 0 must begin 1 block directly in front of player for " + startDir);
        }

        assertEquals(400, ArenaElytraItem.DURATION_TICKS);

        assertEquals(5, cfg.calculateInitialAirDropCount(1));
        assertEquals(5, cfg.calculateInitialAirDropCount(2));
        assertEquals(6, cfg.calculateInitialAirDropCount(3));
        assertEquals(8, cfg.calculateInitialAirDropCount(4));
        assertEquals(9, cfg.calculateInitialAirDropCount(5));
        assertEquals(11, cfg.calculateInitialAirDropCount(6));

        Random rng = new Random(42L);
        for (int i = 0; i < 1000; i++) {
            PowerUpType pick1 = PowerUpType.rollRandomExcluding(rng, PowerUpType.FIREWORK);
            assertNotEquals(PowerUpType.FIREWORK, pick1);
            PowerUpType pick2 = PowerUpType.rollRandomExcluding(rng, PowerUpType.FIREWORK, PowerUpType.SKY_TOTEM);
            assertNotEquals(PowerUpType.FIREWORK, pick2);
            assertNotEquals(PowerUpType.SKY_TOTEM, pick2);
        }

        // Stack Charge Avalanche / Explosive / Elytra durations, tick down, and verify Sabotage attribution
        ArenaPlayerState state = new ArenaPlayerState();
        state.addExplosiveTicks(300);
        state.addChargeVolleyTicks(400);
        state.addChargeVolleyTicks(400);
        assertEquals(800, state.getChargeVolleyTicks());
        assertEquals(800, state.getChargeVolleyMaxTicks());
        assertTrue(state.isExplosiveActive());
        assertTrue(state.isChargeVolleyActive());

        state.addElytraTicks(400);
        assertTrue(state.isElytraActive());
        for (int i = 0; i < 399; i++) {
            state.tick();
            assertFalse(state.consumeElytraJustEnded());
        }
        state.tick();
        assertFalse(state.isElytraActive());
        assertTrue(state.consumeElytraJustEnded());
        assertFalse(state.isExplosiveActive());
        assertEquals(400, state.getChargeVolleyTicks());

        // Verify Sabotage Attribution window (100 ticks = 5s)
        UUID attackerId = UUID.randomUUID();
        state.recordSabotage(attackerId, "BrickBreaker", "爆破雪球", 1200);
        assertTrue(state.hasRecentSaboteur(1280, 100));
        assertFalse(state.hasRecentSaboteur(1320, 100));
        assertEquals("BrickBreaker", state.getLastSaboteurName());
        assertEquals("爆破雪球", state.getLastSabotageMethod());
        state.incrementEliminations();
        assertEquals(1, state.getEliminations());

        // Countdown anchor tolerance: allow natural resting settle, snap back horizontal/jump motion without fighting rotation
        Vec3 countdownAnchor = new Vec3(0.5, 130.0, 0.5);
        assertFalse(ArenaGameManager.exceedsCountdownAnchorTolerance(0.5, 130.0, 0.5, countdownAnchor));
        assertFalse(ArenaGameManager.exceedsCountdownAnchorTolerance(0.5, 129.95, 0.5, countdownAnchor));
        assertTrue(ArenaGameManager.exceedsCountdownAnchorTolerance(0.75, 130.0, 0.5, countdownAnchor));
        assertTrue(ArenaGameManager.exceedsCountdownAnchorTolerance(0.5, 130.42, 0.5, countdownAnchor));

        // Coyote Jump state machine: grace window after floor collapse, zero double-jump, cooldown & server check
        CoyoteJumpLogic coyote = new CoyoteJumpLogic();
        assertFalse(coyote.tick(true, true, 0.0, false, false));
        // Lose floor while sprinting/falling -> arms 5-tick grace window
        assertFalse(coyote.tick(true, false, -0.0784, false, false));
        assertEquals(CoyoteJumpLogic.COYOTE_WINDOW_TICKS - 1, coyote.getCoyoteTicksRemaining());
        assertFalse(coyote.tick(true, false, -0.15, false, false));
        // Press Space on tick 3 in air -> fires once and locks cooldown
        assertTrue(coyote.tick(true, false, -0.22, true, false));
        assertEquals(0, coyote.getCoyoteTicksRemaining());
        assertEquals(CoyoteJumpLogic.COYOTE_COOLDOWN_TICKS, coyote.getCooldownTicksRemaining());
        // Cannot double-jump while still airborne
        assertFalse(coyote.tick(true, false, 0.33, true, false));

        // Normal grounded jump (vy > MAX_ARM_VY on lift-off) must never arm coyote jump
        coyote.reset();
        assertFalse(coyote.tick(true, true, 0.0, true, false));
        assertFalse(coyote.tick(true, false, 0.3332, false, false));
        assertEquals(0, coyote.getCoyoteTicksRemaining());
        assertFalse(coyote.tick(true, false, -0.04, true, false));

        // Grace window expires cleanly after 5 ticks without pressing jump, and inactive/ineligible states block it
        coyote.reset();
        assertFalse(coyote.tick(true, true, 0.0, false, false));
        for (int i = 0; i < CoyoteJumpLogic.COYOTE_WINDOW_TICKS; i++) {
            assertFalse(coyote.tick(true, false, -0.08 * (i + 1), false, false));
        }
        assertFalse(coyote.tick(true, false, -0.40, true, false));
        assertFalse(coyote.tick(false, false, -0.08, true, false));
        coyote.reset();
        assertFalse(coyote.tick(true, true, 0.0, false, false));
        assertFalse(coyote.tick(true, false, -0.08, true, true));

        // Cooldown prevents instant re-trigger on 1-tick edge graze, then resets after COYOTE_COOLDOWN_TICKS
        coyote.reset();
        assertFalse(coyote.tick(true, true, 0.0, false, false));
        assertTrue(coyote.tick(true, false, -0.0784, true, false));
        assertFalse(coyote.tick(true, true, 0.0, false, false));
        assertFalse(coyote.tick(true, false, -0.0784, true, false));
        for (int i = 0; i < CoyoteJumpLogic.COYOTE_COOLDOWN_TICKS; i++) {
            coyote.tick(true, true, 0.0, false, false);
        }
        assertTrue(coyote.tick(true, false, -0.0784, true, false));

        // Server-side ArenaPlayerState Coyote validation
        ArenaPlayerState coyoteState = new ArenaPlayerState();
        coyoteState.resetForMatch(true);
        coyoteState.updateLastStood(new BlockPos(0, 129, 0), 100);
        assertTrue(coyoteState.canUseCoyoteJump(105, CoyoteJumpLogic.COYOTE_COOLDOWN_TICKS - 2,
                ArenaGameManager.COYOTE_SERVER_AIR_TOLERANCE_TICKS));
        assertFalse(coyoteState.canUseCoyoteJump(120, CoyoteJumpLogic.COYOTE_COOLDOWN_TICKS - 2,
                ArenaGameManager.COYOTE_SERVER_AIR_TOLERANCE_TICKS));
        coyoteState.recordCoyoteJump(105);
        assertFalse(coyoteState.canUseCoyoteJump(108, CoyoteJumpLogic.COYOTE_COOLDOWN_TICKS - 2,
                ArenaGameManager.COYOTE_SERVER_AIR_TOLERANCE_TICKS));

        // Reconnect grace & packet pacing guards (prevent instant victory on transient disconnect)
        assertEquals(300, ArenaGameManager.RECONNECT_GRACE_TICKS);
        assertEquals(6, ArenaGameManager.LOGIN_TELEPORT_DELAY_TICKS);
        assertEquals(4, FastBlockPlacer.MAX_CHUNKS_SYNC_PER_TICK);
        assertEquals(4, FastBlockPlacer.MAX_LIGHT_SYNC_PER_TICK);
        assertFalse(ArenaGameManager.shouldDeclareVictory(1, 1, false));
        assertTrue(ArenaGameManager.shouldDeclareVictory(1, 0, false));
        assertFalse(ArenaGameManager.shouldDeclareVictory(2, 0, false));
        assertFalse(ArenaGameManager.shouldDeclareVictory(1, 0, true));
    }

    @Test
    void testPerformanceStructuresCompiledBlueprintsAndBallistics() {
        // 1. O(1) PackedBlockPool correctness vs reference LongOpenHashSet
        PackedBlockPool pool = new PackedBlockPool(50000);
        LongOpenHashSet ref = new LongOpenHashSet(50000);
        long[] added = new long[50000];
        int n = 0;
        for (int x = -25; x < 25; x++) {
            for (int z = -25; z < 25; z++) {
                for (int y = 100; y < 120; y++) {
                    long k = BlockPos.asLong(x, y, z);
                    added[n++] = k;
                    assertTrue(pool.add(k));
                    ref.add(k);
                }
            }
        }
        assertEquals(50000, pool.size());
        assertFalse(pool.add(added[0]));
        assertFalse(pool.add(added[25000]));

        Random rng = new Random(1337L);
        long[] shuffled = added.clone();
        for (int i = shuffled.length - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            long tmp = shuffled[i];
            shuffled[i] = shuffled[j];
            shuffled[j] = tmp;
        }
        for (int i = 0; i < 10000; i++) {
            assertTrue(pool.remove(shuffled[i]));
            ref.remove(shuffled[i]);
            assertFalse(pool.remove(shuffled[i]));
        }
        assertEquals(40000, pool.size());
        assertEquals(ref.size(), pool.size());
        for (int i = 0; i < 20000; i++) {
            long k = shuffled[i];
            assertEquals(ref.contains(k), pool.contains(k));
        }
        for (int i = 0; i < 1000; i++) {
            long sample = pool.sampleRandom(rng);
            assertTrue(ref.contains(sample));
        }

        // 2. CompiledBlueprint partitioning & cache consistency for all maps + Lobby
        for (ArenaMapType map : ArenaMapType.values()) {
            MapBlueprint bp1 = map.buildBlueprint();
            MapBlueprint bp2 = map.buildBlueprint();
            assertSame(bp1, bp2, "Cached blueprint should be reused across starts: " + map.getId());

            MapBlueprint.CompiledBlueprint cb = bp1.compile();
            assertEquals(bp1.getBlockCount(), cb.blockCount());
            assertEquals(bp1.getBlockCount(), cb.allPositions().length);

            int reconstructedCount = 0;
            for (MapBlueprint.ChunkBucket chunkBucket : cb.chunks()) {
                for (MapBlueprint.SectionBucket sb : chunkBucket.sections()) {
                    assertEquals(sb.localIndices().length, sb.states().length);
                    for (int i = 0; i < sb.localIndices().length; i++) {
                        int local = sb.localIndices()[i] & 0xFFFF;
                        int lx = local & 15;
                        int lz = (local >> 4) & 15;
                        int ly = (local >> 8) & 15;
                        int wx = (chunkBucket.chunkX() << 4) + lx;
                        int wy = (sb.sectionY() << 4) + ly;
                        int wz = (chunkBucket.chunkZ() << 4) + lz;
                        assertTrue(bp1.hasBlock(wx, wy, wz));
                        reconstructedCount++;
                    }
                }
            }
            int partitionedTotal = reconstructedCount
                    + cb.blockEntityPositions().length
                    + cb.attachPositions().length
                    + cb.railPositions().length;
            assertEquals(bp1.getBlockCount(), partitionedTotal,
                    "Every block must belong to exactly one placement pass: " + map.getId());

            // 2b. Ruined map mode (65% integrity) must never mutate cached blueprint and must keep spawns + special structures intact
            int pristineCount = bp1.getBlockCount();
            assertSame(bp1, bp1.createWeatheredCopy(100, new Random(123L)));
            MapBlueprint weathered = bp1.createWeatheredCopy(65, new Random(123L));
            assertEquals(pristineCount, bp1.getBlockCount(), "Weathered copy must not mutate cached blueprint");
            int minExpected = (int) Math.floor(pristineCount * 0.55);
            int maxExpected = (int) Math.ceil(pristineCount * 0.72);
            List<String> weatheredIssues = weathered.validate(minExpected, maxExpected, 12, 160, 16);
            assertTrue(weatheredIssues.isEmpty(),
                    "Weathered copy failed validation for " + map.getId() + ": " + String.join("; ", weatheredIssues));
            assertEquals(bp1.getSpawnPoints().size(), weathered.getSpawnPoints().size());
            for (BlockPos sp : bp1.getSpawnPoints()) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dy = -2; dy <= -1; dy++) {
                            if (bp1.hasBlock(sp.getX() + dx, sp.getY() + dy, sp.getZ() + dz)) {
                                assertTrue(weathered.hasBlock(sp.getX() + dx, sp.getY() + dy, sp.getZ() + dz),
                                        "Protected spawn footing removed on " + map.getId());
                            }
                        }
                    }
                }
            }
            if (map == ArenaMapType.HOURGLASS) {
                MapBlueprint.CompiledBlueprint wCompiled = weathered.compile();
                assertEquals(cb.blockEntityPositions().length, wCompiled.blockEntityPositions().length,
                        "Hourglass command-block core must survive weathering");
                for (long pos : cb.allPositions()) {
                    if (BlockPos.getY(pos) == 166) {
                        assertTrue(weathered.hasBlock(BlockPos.getX(pos), 166, BlockPos.getZ(pos)),
                                "Hourglass Y=166 skylight lid must survive weathering");
                    }
                }
            }
        }

        MapBlueprint lobby1 = LobbyBuilder.build();
        MapBlueprint lobby2 = LobbyBuilder.build();
        assertSame(lobby1, lobby2);
        MapBlueprint.CompiledBlueprint lobbyCompiled = lobby1.compile();
        assertTrue(lobbyCompiled.blockEntityPositions().length >= 3, "Lobby chests must use BlockEntity pass");
        assertTrue(lobbyCompiled.railPositions().length > 0, "Lobby parkour rails must use Rail pass");

        // 3. SnowballBallistics determinism + +5 deg spread verification
        for (int pelletCount : new int[]{3, 5, 125}) {
            double[] runA = new double[pelletCount * 3];
            double[] runB = new double[pelletCount * 3];
            final int[] idx = {0};
            SnowballBallistics.generateVolley(-12.5F, 47.0F, 2.35F, 0.6F, 5.0F,
                    pelletCount, 0.1F, 0.0F, -0.05F, 987654321L,
                    (vx, vy, vz) -> {
                        runA[idx[0]++] = vx;
                        runA[idx[0]++] = vy;
                        runA[idx[0]++] = vz;
                    });
            idx[0] = 0;
            SnowballBallistics.generateVolley(-12.5F, 47.0F, 2.35F, 0.6F, 5.0F,
                    pelletCount, 0.1F, 0.0F, -0.05F, 987654321L,
                    (vx, vy, vz) -> {
                        runB[idx[0]++] = vx;
                        runB[idx[0]++] = vy;
                        runB[idx[0]++] = vz;
                    });
            assertArrayEquals(runA, runB, 0.0);
        }

        double[] sumSinNormal = {0.0};
        double[] sumSinCharged = {0.0};
        SnowballBallistics.generateVolley(0.0F, 0.0F, 2.35F, 0.6F, 0.0F,
                125, 0.0F, 0.0F, 0.0F, 4242L,
                (vx, vy, vz) -> {
                    double mag = Math.sqrt(vx * vx + vy * vy + vz * vz);
                    double sinAngle = Math.sqrt(vx * vx + vy * vy) / Math.max(1e-6, mag);
                    sumSinNormal[0] += sinAngle;
                });
        SnowballBallistics.generateVolley(0.0F, 0.0F, 2.35F, 0.6F, ChargeSnowballItem.EXTRA_SPREAD_DEGREES,
                125, 0.0F, 0.0F, 0.0F, 4242L,
                (vx, vy, vz) -> {
                    double mag = Math.sqrt(vx * vx + vy * vy + vz * vz);
                    double sinAngle = Math.sqrt(vx * vx + vy * vy) / Math.max(1e-6, mag);
                    sumSinCharged[0] += sinAngle;
                });
        assertTrue(sumSinCharged[0] > sumSinNormal[0] * 1.6,
                "Charged +5 deg cone must be strictly wider than normal 0 deg cone");

        // 4. BatchBlockBreaker radial shockwave shell partitioning
        LongArrayList sphereCandidates = new LongArrayList(8000);
        for (int x = -12; x <= 12; x++) {
            for (int y = 98; y <= 122; y++) {
                for (int z = -12; z <= 12; z++) {
                    double dx = x;
                    double dy = y - 110;
                    double dz = z;
                    if (dx * dx + dy * dy + dz * dz <= 144.0) {
                        sphereCandidates.add(BlockPos.asLong(x, y, z));
                    }
                }
            }
        }
        long[] candidateArr = sphereCandidates.toLongArray();
        List<long[]> shells = BatchBlockBreaker.partitionExplosionShells(0.5, 110.5, 0.5, 12.0, candidateArr);
        assertTrue(shells.size() >= 3);
        LongOpenHashSet seenCoords = new LongOpenHashSet(candidateArr.length);
        int totalPartitioned = 0;
        for (long[] shell : shells) {
            assertTrue(shell.length > 0 && shell.length <= BatchBlockBreaker.MAX_SHOCKWAVE_BLOCKS_PER_TICK);
            totalPartitioned += shell.length;
            for (long p : shell) {
                assertTrue(seenCoords.add(p));
            }
        }
        assertEquals(candidateArr.length, totalPartitioned);
        assertEquals(candidateArr.length, seenCoords.size());
    }

    @Test
    void testAllModPacketsCodecExactRoundTripAndBufferIsolation() {
        // 1. Exact round-trip encode -> decode leaving zero trailing bytes for all 7 packets
        SyncPlayerStatePacket syncIn = new SyncPlayerStatePacket(
                2, "冰霜雪球岛", 3, 6, 95, 72, 1,
                180, true, "PlayerOne", 45, false,
                260, 320, true, 300, 400, 400
        );
        FriendlyByteBuf syncBuf = new FriendlyByteBuf(Unpooled.buffer());
        SyncPlayerStatePacket.encode(syncIn, syncBuf);
        SyncPlayerStatePacket syncOut = SyncPlayerStatePacket.decode(syncBuf);
        assertEquals(syncIn, syncOut);
        assertEquals(0, syncBuf.readableBytes());

        ArenaEffectPacket effectIn = new ArenaEffectPacket(
                ArenaEffectPacket.COYOTE_JUMP, 12.5, 118.25, -44.75, 1.8F, 12345);
        FriendlyByteBuf effectBuf = new FriendlyByteBuf(Unpooled.buffer());
        ArenaEffectPacket.encode(effectIn, effectBuf);
        ArenaEffectPacket effectOut = ArenaEffectPacket.decode(effectBuf);
        assertEquals(effectIn, effectOut);
        assertEquals(0, effectBuf.readableBytes());

        LobbyCheckpointPacket checkpointIn = new LobbyCheckpointPacket();
        FriendlyByteBuf checkpointBuf = new FriendlyByteBuf(Unpooled.buffer());
        LobbyCheckpointPacket.encode(checkpointIn, checkpointBuf);
        LobbyCheckpointPacket checkpointOut = LobbyCheckpointPacket.decode(checkpointBuf);
        assertEquals(checkpointIn, checkpointOut);
        assertEquals(0, checkpointBuf.readableBytes());

        FireSnowballPacket fireIn = new FireSnowballPacket(37);
        FriendlyByteBuf fireBuf = new FriendlyByteBuf(Unpooled.buffer());
        FireSnowballPacket.encode(fireIn, fireBuf);
        FireSnowballPacket fireOut = FireSnowballPacket.decode(fireBuf);
        assertEquals(fireIn, fireOut);
        assertEquals(0, fireBuf.readableBytes());

        DetonateTntPacket detonateIn = new DetonateTntPacket();
        FriendlyByteBuf detonateBuf = new FriendlyByteBuf(Unpooled.buffer());
        DetonateTntPacket.encode(detonateIn, detonateBuf);
        DetonateTntPacket detonateOut = DetonateTntPacket.decode(detonateBuf);
        assertEquals(detonateIn, detonateOut);
        assertEquals(0, detonateBuf.readableBytes());

        SnowballVolleyPacket volleyIn = new SnowballVolleyPacket(
                1.25, 125.5, -9.75, -18.5F, 132.25F, 2.35F, 0.02F, 0.6F, 5.0F,
                0.12F, 0.34F, -0.56F, (short) 25, 9876543210123L,
                (byte) (SnowballVolleyPacket.FLAG_EXPLOSIVE | SnowballVolleyPacket.FLAG_CHARGED)
        );
        FriendlyByteBuf volleyBuf = new FriendlyByteBuf(Unpooled.buffer());
        SnowballVolleyPacket.encode(volleyIn, volleyBuf);
        SnowballVolleyPacket volleyOut = SnowballVolleyPacket.decode(volleyBuf);
        assertEquals(volleyIn, volleyOut);
        assertEquals(0, volleyBuf.readableBytes());

        CoyoteJumpPacket coyoteIn = new CoyoteJumpPacket();
        FriendlyByteBuf coyoteBuf = new FriendlyByteBuf(Unpooled.buffer());
        CoyoteJumpPacket.encode(coyoteIn, coyoteBuf);
        CoyoteJumpPacket coyoteOut = CoyoteJumpPacket.decode(coyoteBuf);
        assertEquals(coyoteIn, coyoteOut);
        assertEquals(0, coyoteBuf.readableBytes());

        // 2. Defensive null & >64-char UTF clamping in SyncPlayerStatePacket
        String longCjkName = "超长地图和玩家昵称防越界测试_".repeat(8); // 120 chars
        assertEquals(120, longCjkName.length());
        SyncPlayerStatePacket nullSync = new SyncPlayerStatePacket(
                0, null, 0, 0, 0, 100, 0, 0, false, null, 0, false, 0, 0, false, 300, 400, 400);
        FriendlyByteBuf nullBuf = new FriendlyByteBuf(Unpooled.buffer());
        SyncPlayerStatePacket.encode(nullSync, nullBuf);
        SyncPlayerStatePacket nullDecoded = SyncPlayerStatePacket.decode(nullBuf);
        assertEquals("", nullDecoded.mapName());
        assertEquals("", nullDecoded.victoryWinnerName());
        assertEquals(0, nullBuf.readableBytes());

        SyncPlayerStatePacket longSync = new SyncPlayerStatePacket(
                3, longCjkName, 1, 8, 240, 18, 0, 40, false, longCjkName, 100, false, 20, 10, true, 300, 400, 400);
        FriendlyByteBuf longBuf = new FriendlyByteBuf(Unpooled.buffer());
        SyncPlayerStatePacket.encode(longSync, longBuf);
        SyncPlayerStatePacket longDecoded = SyncPlayerStatePacket.decode(longBuf);
        assertEquals(64, longDecoded.mapName().length());
        assertEquals(64, longDecoded.victoryWinnerName().length());
        assertEquals(0, longBuf.readableBytes());

        // 3. Reproduce Forge 1.20.2-48.1.0 LocalChannel + DiscardedPayload shared-buffer corruption vs per-player encoding
        FriendlyByteBuf sharedBuf = new FriendlyByteBuf(Unpooled.buffer());
        sharedBuf.writeVarInt(5);
        SnowballVolleyPacket.encode(volleyIn, sharedBuf);
        int expectedLen = sharedBuf.readableBytes();
        DiscardedPayload sharedPayload = new DiscardedPayload(new ResourceLocation("snowballarena", "main"), sharedBuf);

        // Host LocalChannel reads directly from payload.data(), advancing readerIndex in place
        assertEquals(5, sharedPayload.data().readVarInt());
        assertEquals(volleyIn, SnowballVolleyPacket.decode(sharedPayload.data()));

        // Subsequent remote PacketEncoder write via DiscardedPayload.write -> data.slice() sees 0 bytes left!
        FriendlyByteBuf corruptedWireOut = new FriendlyByteBuf(Unpooled.buffer());
        sharedPayload.write(corruptedWireOut);
        assertEquals(0, corruptedWireOut.readableBytes());

        // Fresh per-player buffers prevent readerIndex interference between Host LocalChannel and remote peers
        FriendlyByteBuf hostBuf = new FriendlyByteBuf(Unpooled.buffer());
        hostBuf.writeVarInt(5);
        SnowballVolleyPacket.encode(volleyIn, hostBuf);
        DiscardedPayload hostPayload = new DiscardedPayload(new ResourceLocation("snowballarena", "main"), hostBuf);

        FriendlyByteBuf remoteBuf = new FriendlyByteBuf(Unpooled.buffer());
        remoteBuf.writeVarInt(5);
        SnowballVolleyPacket.encode(volleyIn, remoteBuf);
        DiscardedPayload remotePayload = new DiscardedPayload(new ResourceLocation("snowballarena", "main"), remoteBuf);

        assertEquals(5, hostPayload.data().readVarInt());
        assertEquals(volleyIn, SnowballVolleyPacket.decode(hostPayload.data()));

        FriendlyByteBuf wireOut2 = new FriendlyByteBuf(Unpooled.buffer());
        remotePayload.write(wireOut2);
        assertEquals(expectedLen, wireOut2.readableBytes());
        assertEquals(5, wireOut2.readVarInt());
        assertEquals(volleyIn, SnowballVolleyPacket.decode(wireOut2));
        assertEquals(0, wireOut2.readableBytes());

        // 4. ClientArenaState apply -> reset cleanly restores lobby defaults on disconnect
        ClientArenaState.apply(syncIn);
        assertEquals(2, ClientArenaState.getPhaseOrdinal());
        assertEquals(180, ClientArenaState.getExplosiveRemainingTicks());
        assertTrue(ClientArenaState.isHasTotem());
        assertTrue(ClientArenaState.hasFlyingTnt());

        ClientArenaState.reset();
        assertEquals(0, ClientArenaState.getPhaseOrdinal());
        assertEquals("", ClientArenaState.getMapName());
        assertEquals("", ClientArenaState.getVictoryWinnerName());
        assertEquals(0, ClientArenaState.getExplosiveRemainingTicks());
        assertEquals(0, ClientArenaState.getChargeVolleyRemainingTicks());
        assertEquals(0, ClientArenaState.getElytraRemainingTicks());
        assertFalse(ClientArenaState.isHasTotem());
        assertFalse(ClientArenaState.hasFlyingTnt());
    }
}
