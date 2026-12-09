package com.snowballarena.world;

import com.snowballarena.map.MapBlueprint;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * High-throughput chunk-section block engine:
 * - Pass 1 writes ~99% structural blocks directly into LevelChunkSection palettes and broadcasts
 *   whole ClientboundLevelChunkWithLightPackets per modified chunk (20x-100x faster than setBlock loops).
 * - Pass 2 uses FAST_FLAGS / UPDATE_ALL only for the small tail of BlockEntities, attachments, and rails.
 * - Sweeps skip empty sections (section.hasOnlyAir()) to avoid scanning millions of air blocks.
 */
public final class FastBlockPlacer {
    public static final int FAST_FLAGS =
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private static final EnumSet<Heightmap.Types> FULL_HEIGHTMAPS = EnumSet.of(
            Heightmap.Types.MOTION_BLOCKING,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Heightmap.Types.OCEAN_FLOOR,
            Heightmap.Types.WORLD_SURFACE
    );

    public static final int MAX_CHUNKS_SYNC_PER_TICK = 4;
    public static final int MAX_LIGHT_SYNC_PER_TICK = 4;

    private record ChunkSyncKey(ResourceKey<Level> dimension, ChunkPos chunkPos) {
    }

    private static final LinkedHashSet<ChunkSyncKey> PENDING_CHUNK_SYNC = new LinkedHashSet<>();
    private static final LinkedHashMap<ChunkSyncKey, Integer> PENDING_LIGHT_SYNC = new LinkedHashMap<>();

    private FastBlockPlacer() {
    }

    public static void tickDelayedLightSync(MinecraftServer server) {
        if (!PENDING_CHUNK_SYNC.isEmpty()) {
            int sentChunks = 0;
            Iterator<ChunkSyncKey> chunkIt = PENDING_CHUNK_SYNC.iterator();
            while (chunkIt.hasNext() && sentChunks < MAX_CHUNKS_SYNC_PER_TICK) {
                ChunkSyncKey key = chunkIt.next();
                chunkIt.remove();
                ServerLevel level = server.getLevel(key.dimension());
                if (level == null) {
                    continue;
                }
                List<ServerPlayer> watching = level.getChunkSource().chunkMap.getPlayers(key.chunkPos(), false);
                if (!watching.isEmpty()) {
                    long chunkLong = key.chunkPos().toLong();
                    LevelChunk chunk = level.getChunk(key.chunkPos().x, key.chunkPos().z);
                    boolean sentAny = false;
                    for (ServerPlayer player : watching) {
                        if (player.hasDisconnected() || player.connection.chunkSender.isPending(chunkLong)) {
                            continue;
                        }
                        player.connection.send(new ClientboundLevelChunkWithLightPacket(
                                chunk, level.getChunkSource().getLightEngine(), null, null));
                        sentAny = true;
                    }
                    if (sentAny) {
                        sentChunks++;
                    }
                }
            }
        }
        if (!PENDING_LIGHT_SYNC.isEmpty()) {
            int sentLight = 0;
            Iterator<Map.Entry<ChunkSyncKey, Integer>> lightIt = PENDING_LIGHT_SYNC.entrySet().iterator();
            while (lightIt.hasNext()) {
                Map.Entry<ChunkSyncKey, Integer> entry = lightIt.next();
                int left = entry.getValue() - 1;
                if (left > 0) {
                    entry.setValue(left);
                } else if (sentLight < MAX_LIGHT_SYNC_PER_TICK) {
                    lightIt.remove();
                    ChunkSyncKey key = entry.getKey();
                    ServerLevel level = server.getLevel(key.dimension());
                    if (level != null) {
                        List<ServerPlayer> watching = level.getChunkSource().chunkMap.getPlayers(key.chunkPos(), false);
                        if (!watching.isEmpty()) {
                            long chunkLong = key.chunkPos().toLong();
                            boolean sentAny = false;
                            for (ServerPlayer player : watching) {
                                if (player.hasDisconnected() || player.connection.chunkSender.isPending(chunkLong)) {
                                    continue;
                                }
                                player.connection.send(new ClientboundLightUpdatePacket(
                                        key.chunkPos(), level.getChunkSource().getLightEngine(), null, null));
                                sentAny = true;
                            }
                            if (sentAny) {
                                sentLight++;
                            }
                        }
                    }
                }
            }
        }
    }

    public static void clearPendingLightSync() {
        PENDING_CHUNK_SYNC.clear();
        PENDING_LIGHT_SYNC.clear();
    }

    private static void syncChunkAndQueueRelight(ServerLevel level, LevelChunk chunk, ThreadedLevelLightEngine lightEngine) {
        ChunkSyncKey key = new ChunkSyncKey(level.dimension(), chunk.getPos());
        if (!level.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false).isEmpty()) {
            PENDING_CHUNK_SYNC.add(key);
        }
        PENDING_LIGHT_SYNC.put(key, 4);
    }

    /**
     * Places all blocks from blueprint into level and returns an O(1) PackedBlockPool of alive positions.
     */
    public static PackedBlockPool applyBlueprint(ServerLevel level, MapBlueprint blueprint) {
        MapBlueprint.CompiledBlueprint compiled = blueprint.compile();
        PackedBlockPool aliveBlocks = new PackedBlockPool(compiled.blockCount() + 1024);
        aliveBlocks.addAllUnique(compiled.allPositions());

        int[] bounds = compiled.bounds();
        int minChunkX = bounds[0] >> 4;
        int maxChunkX = bounds[3] >> 4;
        int minChunkZ = bounds[2] >> 4;
        int maxChunkZ = bounds[5] >> 4;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                level.getChunk(cx, cz);
            }
        }

        ThreadedLevelLightEngine lightEngine = level.getChunkSource().getLightEngine();
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        int secCount = level.getSectionsCount();
        int[] colTopY = new int[256];

        // Pass 1: Direct LevelChunkSection placement for all structural blocks
        for (MapBlueprint.ChunkBucket cb : compiled.chunks()) {
            LevelChunk chunk = level.getChunk(cb.chunkX(), cb.chunkZ());
            Arrays.fill(colTopY, Integer.MIN_VALUE);
            int baseWorldX = cb.chunkX() << 4;
            int baseWorldZ = cb.chunkZ() << 4;

            for (MapBlueprint.SectionBucket sb : cb.sections()) {
                int secIdx = level.getSectionIndexFromSectionY(sb.sectionY());
                if (secIdx < 0 || secIdx >= secCount) {
                    continue;
                }
                LevelChunkSection section = chunk.getSection(secIdx);
                boolean wasEmpty = section.hasOnlyAir();
                short[] indices = sb.localIndices();
                BlockState[] states = sb.states();
                int secWorldY = sb.sectionY() << 4;

                section.acquire();
                try {
                    for (int i = 0; i < indices.length; i++) {
                        int local = indices[i] & 0xFFFF;
                        int lx = local & 15;
                        int lz = (local >> 4) & 15;
                        int ly = (local >> 8) & 15;
                        int wy = secWorldY + ly;
                        BlockState prev = section.setBlockState(lx, ly, lz, states[i], false);
                        if (prev.hasBlockEntity()) {
                            mutable.set(baseWorldX + lx, wy, baseWorldZ + lz);
                            chunk.removeBlockEntity(mutable);
                        }
                        int col = (lz << 4) | lx;
                        if (wy > colTopY[col]) {
                            colTopY[col] = wy;
                        }
                    }
                } finally {
                    section.release();
                }

                boolean isNowEmpty = section.hasOnlyAir();
                if (wasEmpty != isNowEmpty) {
                    lightEngine.updateSectionStatus(SectionPos.of(cb.chunkX(), sb.sectionY(), cb.chunkZ()), isNowEmpty);
                }
            }

            Heightmap.primeHeightmaps(chunk, FULL_HEIGHTMAPS);
            chunk.initializeLightSources();
            lightEngine.propagateLightSources(chunk.getPos());
            for (int col = 0; col < 256; col++) {
                if (colTopY[col] != Integer.MIN_VALUE) {
                    mutable.set(baseWorldX + (col & 15), colTopY[col], baseWorldZ + ((col >> 4) & 15));
                    lightEngine.checkBlock(mutable);
                }
            }
            chunk.setUnsaved(true);
            syncChunkAndQueueRelight(level, chunk, lightEngine);
        }
        lightEngine.tryScheduleUpdate();

        // Pass 2a: BlockEntities (Chests, Command Blocks) placed via setBlock so tile state registers cleanly
        long[] bePos = compiled.blockEntityPositions();
        BlockState[] beStates = compiled.blockEntityStates();
        for (int i = 0; i < bePos.length; i++) {
            long packed = bePos[i];
            mutable.set(BlockPos.getX(packed), BlockPos.getY(packed), BlockPos.getZ(packed));
            level.setBlock(mutable, beStates[i], FAST_FLAGS);
        }

        // Pass 2b: Non-rail attachments (plates, ladders, lanterns, buttons, torches)
        long[] attPos = compiled.attachPositions();
        BlockState[] attStates = compiled.attachStates();
        for (int i = 0; i < attPos.length; i++) {
            long packed = attPos[i];
            mutable.set(BlockPos.getX(packed), BlockPos.getY(packed), BlockPos.getZ(packed));
            level.setBlock(mutable, attStates[i], FAST_FLAGS);
        }

        // Pass 2c: Rails placed with UPDATE_ALL then pinned to exact blueprint RailShape & POWERED
        long[] railPos = compiled.railPositions();
        BlockState[] railStates = compiled.railStates();
        for (int i = 0; i < railPos.length; i++) {
            long packed = railPos[i];
            mutable.set(BlockPos.getX(packed), BlockPos.getY(packed), BlockPos.getZ(packed));
            level.setBlock(mutable, railStates[i], Block.UPDATE_ALL);
        }
        for (int i = 0; i < railPos.length; i++) {
            long packed = railPos[i];
            mutable.set(BlockPos.getX(packed), BlockPos.getY(packed), BlockPos.getZ(packed));
            level.setBlock(mutable, railStates[i], FAST_FLAGS);
        }

        return aliveBlocks;
    }

    /**
     * Clears every tracked block back to AIR directly inside LevelChunkSections and syncs affected chunks once.
     */
    public static void clearTracked(ServerLevel level, PackedBlockPool trackedBlocks) {
        if (trackedBlocks == null || trackedBlocks.isEmpty()) {
            return;
        }
        LongArrayList raw = trackedBlocks.rawList();
        Long2ObjectOpenHashMap<LongArrayList> byChunk = new Long2ObjectOpenHashMap<>(128);
        for (int i = 0; i < raw.size(); i++) {
            long packed = raw.getLong(i);
            long chunkKey = ChunkPos.asLong(BlockPos.getX(packed) >> 4, BlockPos.getZ(packed) >> 4);
            LongArrayList list = byChunk.get(chunkKey);
            if (list == null) {
                list = new LongArrayList(512);
                byChunk.put(chunkKey, list);
            }
            list.add(packed);
        }

        ThreadedLevelLightEngine lightEngine = level.getChunkSource().getLightEngine();
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        int secCount = level.getSectionsCount();
        boolean[] touchedSec = new boolean[secCount];
        boolean[] wasEmpty = new boolean[secCount];
        int[] colTopY = new int[256];

        for (Long2ObjectMap.Entry<LongArrayList> entry : byChunk.long2ObjectEntrySet()) {
            long cKey = entry.getLongKey();
            int cx = ChunkPos.getX(cKey);
            int cz = ChunkPos.getZ(cKey);
            LevelChunk chunk = level.getChunk(cx, cz);
            LongArrayList positions = entry.getValue();

            Arrays.fill(touchedSec, false);
            Arrays.fill(colTopY, Integer.MIN_VALUE);
            boolean modified = false;

            for (int i = 0; i < positions.size(); i++) {
                long packed = positions.getLong(i);
                int x = BlockPos.getX(packed);
                int y = BlockPos.getY(packed);
                int z = BlockPos.getZ(packed);
                int secIdx = level.getSectionIndex(y);
                if (secIdx < 0 || secIdx >= secCount) {
                    continue;
                }
                LevelChunkSection section = chunk.getSection(secIdx);
                if (!touchedSec[secIdx]) {
                    touchedSec[secIdx] = true;
                    wasEmpty[secIdx] = section.hasOnlyAir();
                }
                if (section.hasOnlyAir()) {
                    continue;
                }
                int lx = x & 15;
                int ly = y & 15;
                int lz = z & 15;
                if (!section.getBlockState(lx, ly, lz).isAir()) {
                    BlockState prev = section.setBlockState(lx, ly, lz, air, true);
                    if (prev.hasBlockEntity()) {
                        mutable.set(x, y, z);
                        chunk.removeBlockEntity(mutable);
                    }
                    int col = (lz << 4) | lx;
                    if (y > colTopY[col]) {
                        colTopY[col] = y;
                    }
                    modified = true;
                }
            }

            if (modified) {
                for (int secIdx = 0; secIdx < secCount; secIdx++) {
                    if (touchedSec[secIdx]) {
                        boolean isNowEmpty = chunk.getSection(secIdx).hasOnlyAir();
                        if (wasEmpty[secIdx] != isNowEmpty) {
                            int secY = level.getSectionYFromSectionIndex(secIdx);
                            lightEngine.updateSectionStatus(SectionPos.of(cx, secY, cz), isNowEmpty);
                        }
                    }
                }
                Heightmap.primeHeightmaps(chunk, FULL_HEIGHTMAPS);
                chunk.initializeLightSources();
                int baseX = cx << 4;
                int baseZ = cz << 4;
                for (int col = 0; col < 256; col++) {
                    if (colTopY[col] != Integer.MIN_VALUE) {
                        mutable.set(baseX + (col & 15), colTopY[col], baseZ + ((col >> 4) & 15));
                        lightEngine.checkBlock(mutable);
                    }
                }
                chunk.setUnsaved(true);
                syncChunkAndQueueRelight(level, chunk, lightEngine);
            }
        }
        lightEngine.tryScheduleUpdate();
        trackedBlocks.clear();
    }

    /**
     * Sweeps a bounding region while skipping all empty sections via section.hasOnlyAir().
     */
    public static void clearNonAirInBounds(ServerLevel level, int minX, int minY, int minZ,
                                           int maxX, int maxY, int maxZ) {
        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;
        int secCount = level.getSectionsCount();
        int minSecIdx = Math.max(0, level.getSectionIndex(minY));
        int maxSecIdx = Math.min(secCount - 1, level.getSectionIndex(maxY));

        ThreadedLevelLightEngine lightEngine = level.getChunkSource().getLightEngine();
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        int[] colTopY = new int[256];

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            int chunkMinX = cx << 4;
            int localMinX = Math.max(0, minX - chunkMinX);
            int localMaxX = Math.min(15, maxX - chunkMinX);
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                int chunkMinZ = cz << 4;
                int localMinZ = Math.max(0, minZ - chunkMinZ);
                int localMaxZ = Math.min(15, maxZ - chunkMinZ);

                LevelChunk chunk = level.getChunk(cx, cz);
                boolean chunkDirty = false;
                Arrays.fill(colTopY, Integer.MIN_VALUE);

                for (int secIdx = minSecIdx; secIdx <= maxSecIdx; secIdx++) {
                    LevelChunkSection section = chunk.getSection(secIdx);
                    if (section.hasOnlyAir()) {
                        continue;
                    }
                    int secY = level.getSectionYFromSectionIndex(secIdx);
                    int secMinY = secY << 4;
                    int localMinY = Math.max(0, minY - secMinY);
                    int localMaxY = Math.min(15, maxY - secMinY);

                    boolean secModified = false;
                    section.acquire();
                    try {
                        for (int lx = localMinX; lx <= localMaxX; lx++) {
                            int wx = chunkMinX + lx;
                            for (int lz = localMinZ; lz <= localMaxZ; lz++) {
                                int wz = chunkMinZ + lz;
                                int col = (lz << 4) | lx;
                                for (int ly = localMinY; ly <= localMaxY; ly++) {
                                    if (!section.getBlockState(lx, ly, lz).isAir()) {
                                        BlockState prev = section.setBlockState(lx, ly, lz, air, false);
                                        int wy = secMinY + ly;
                                        if (prev.hasBlockEntity()) {
                                            mutable.set(wx, wy, wz);
                                            chunk.removeBlockEntity(mutable);
                                        }
                                        if (wy > colTopY[col]) {
                                            colTopY[col] = wy;
                                        }
                                        secModified = true;
                                        chunkDirty = true;
                                    }
                                }
                            }
                        }
                    } finally {
                        section.release();
                    }
                    if (secModified && section.hasOnlyAir()) {
                        lightEngine.updateSectionStatus(SectionPos.of(cx, secY, cz), true);
                    }
                }

                if (chunkDirty) {
                    Heightmap.primeHeightmaps(chunk, FULL_HEIGHTMAPS);
                    chunk.initializeLightSources();
                    for (int col = 0; col < 256; col++) {
                        if (colTopY[col] != Integer.MIN_VALUE) {
                            mutable.set(chunkMinX + (col & 15), colTopY[col], chunkMinZ + ((col >> 4) & 15));
                            lightEngine.checkBlock(mutable);
                        }
                    }
                    chunk.setUnsaved(true);
                    syncChunkAndQueueRelight(level, chunk, lightEngine);
                }
            }
        }
        lightEngine.tryScheduleUpdate();
    }

    /**
     * Breaks a single block cleanly with zero drops and updates aliveBlocks tracking.
     */
    public static BlockState breakBlock(ServerLevel level, BlockPos pos, @Nullable PackedBlockPool aliveBlocks) {
        BlockState existing = level.getBlockState(pos);
        if (existing.isAir()) {
            if (aliveBlocks != null) {
                aliveBlocks.remove(pos.asLong());
            }
            return null;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), FAST_FLAGS);
        if (aliveBlocks != null) {
            aliveBlocks.remove(pos.asLong());
        }
        return existing;
    }

    /**
     * Places a single block dynamically during a match and tracks it in aliveBlocks for end-of-match cleanup.
     */
    public static boolean placeTrackedBlock(ServerLevel level, BlockPos pos, BlockState state, @Nullable PackedBlockPool aliveBlocks) {
        if (state == null || state.isAir()) {
            return false;
        }
        boolean ok = level.setBlock(pos, state, FAST_FLAGS);
        if (aliveBlocks != null) {
            aliveBlocks.add(pos.asLong());
        }
        return ok;
    }
}
