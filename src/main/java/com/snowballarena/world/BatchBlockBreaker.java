package com.snowballarena.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ObjIntConsumer;

/**
 * High-throughput coalesced block destroyer & multi-tick explosion shockwave scheduler:
 * - Writes AIR directly to LevelChunkSections + updates Heightmaps without per-block setBlock overhead.
 * - Batches all breaks inside the same 16x16x16 section within a tick into a single
 *   ClientboundSectionBlocksUpdatePacket and caps light checks.
 * - Splits large Giant TNT blasts into concentric radial shockwave shells capped at
 *   MAX_SHOCKWAVE_BLOCKS_PER_TICK so TPS never spikes even on 3.5x scale detonations.
 */
public final class BatchBlockBreaker {
    public static final int MAX_SHOCKWAVE_BLOCKS_PER_TICK = 900;
    private static final int MAX_LIGHT_CHECKS_PER_TICK = 64;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private static final class DirtySectionData {
        final ShortOpenHashSet positions = new ShortOpenHashSet(64);
        boolean wasEmptyCaptured = false;
        boolean wasEmpty = false;
        final LongArrayList priorityLightChecks = new LongArrayList(8);
    }

    private static final class PendingShell {
        final ServerLevel level;
        @Nullable
        final UUID ownerUuid;
        final long[] coords;

        PendingShell(ServerLevel level, @Nullable UUID ownerUuid, long[] coords) {
            this.level = level;
            this.ownerUuid = ownerUuid;
            this.coords = coords;
        }
    }

    private final Map<ResourceKey<Level>, Long2ObjectOpenHashMap<DirtySectionData>> dirtyByDim = new HashMap<>();
    private final Deque<PendingShell> pendingShells = new ArrayDeque<>();
    private final BlockPos.MutableBlockPos scratchPos = new BlockPos.MutableBlockPos();

    public void clear() {
        dirtyByDim.clear();
        pendingShells.clear();
    }

    /**
     * Breaks one block immediately inside its LevelChunkSection and records it for end-of-tick section packet batching.
     */
    @Nullable
    public BlockState breakImmediate(ServerLevel level, int x, int y, int z, @Nullable PackedBlockPool aliveBlocks) {
        int secIdx = level.getSectionIndex(y);
        if (secIdx < 0 || secIdx >= level.getSectionsCount()) {
            return null;
        }
        LevelChunk chunk = level.getChunk(x >> 4, z >> 4);
        LevelChunkSection section = chunk.getSection(secIdx);
        long packed = BlockPos.asLong(x, y, z);

        if (section.hasOnlyAir()) {
            if (aliveBlocks != null) {
                aliveBlocks.remove(packed);
            }
            return null;
        }

        int lx = x & 15;
        int ly = y & 15;
        int lz = z & 15;
        BlockState prev = section.getBlockState(lx, ly, lz);
        if (prev.isAir()) {
            if (aliveBlocks != null) {
                aliveBlocks.remove(packed);
            }
            return null;
        }

        long secKey = SectionPos.asLong(x >> 4, y >> 4, z >> 4);
        Long2ObjectOpenHashMap<DirtySectionData> secMap = dirtyByDim.computeIfAbsent(
                level.dimension(), d -> new Long2ObjectOpenHashMap<>(32));
        DirtySectionData dirty = secMap.get(secKey);
        if (dirty == null) {
            dirty = new DirtySectionData();
            dirty.wasEmptyCaptured = true;
            dirty.wasEmpty = section.hasOnlyAir();
            secMap.put(secKey, dirty);
        } else if (!dirty.wasEmptyCaptured) {
            dirty.wasEmptyCaptured = true;
            dirty.wasEmpty = section.hasOnlyAir();
        }

        section.setBlockState(lx, ly, lz, AIR, true);
        if (prev.hasBlockEntity()) {
            scratchPos.set(x, y, z);
            chunk.removeBlockEntity(scratchPos);
        }

        chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.MOTION_BLOCKING).update(lx, y, lz, AIR);
        chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES).update(lx, y, lz, AIR);
        chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR).update(lx, y, lz, AIR);
        chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE).update(lx, y, lz, AIR);

        if (aliveBlocks != null) {
            aliveBlocks.remove(packed);
        }

        // SectionPos.sectionRelativePos packs (x << 8) | (z << 4) | y
        short rel = (short) ((lx << 8) | (lz << 4) | ly);
        dirty.positions.add(rel);
        if (prev.getLightEmission() > 0 && dirty.priorityLightChecks.size() < 16) {
            dirty.priorityLightChecks.add(packed);
        }

        return prev;
    }

    /**
     * Pure static partitioner splitting spherical blast coordinates into concentric shells
     * bounded cleanly by MAX_SHOCKWAVE_BLOCKS_PER_TICK.
     */
    public static List<long[]> partitionExplosionShells(double cx, double cy, double cz, double radius,
                                                        long[] candidatePositions) {
        List<long[]> result = new ArrayList<>();
        if (candidatePositions == null || candidatePositions.length == 0) {
            return result;
        }
        double r0Sq = (radius * 0.55) * (radius * 0.55);
        double r1Sq = (radius * 0.82) * (radius * 0.82);

        LongArrayList ring0 = new LongArrayList(Math.min(candidatePositions.length, 1024));
        LongArrayList ring1 = new LongArrayList(Math.min(candidatePositions.length, 2048));
        LongArrayList ring2 = new LongArrayList(Math.min(candidatePositions.length, 4096));

        for (long packed : candidatePositions) {
            double dx = (BlockPos.getX(packed) + 0.5) - cx;
            double dy = (BlockPos.getY(packed) + 0.5) - cy;
            double dz = (BlockPos.getZ(packed) + 0.5) - cz;
            double dSq = dx * dx + dy * dy + dz * dz;
            if (dSq <= r0Sq) {
                ring0.add(packed);
            } else if (dSq <= r1Sq) {
                ring1.add(packed);
            } else {
                ring2.add(packed);
            }
        }

        appendChunkedRing(ring0, result);
        appendChunkedRing(ring1, result);
        appendChunkedRing(ring2, result);
        return result;
    }

    private static void appendChunkedRing(LongArrayList ring, List<long[]> out) {
        int n = ring.size();
        for (int start = 0; start < n; start += MAX_SHOCKWAVE_BLOCKS_PER_TICK) {
            int end = Math.min(n, start + MAX_SHOCKWAVE_BLOCKS_PER_TICK);
            long[] chunk = new long[end - start];
            for (int i = start; i < end; i++) {
                chunk[i - start] = ring.getLong(i);
            }
            out.add(chunk);
        }
    }

    /**
     * Collects non-air blocks inside a jittered sphere (skipping empty ChunkSections),
     * breaks shell 0 immediately, and enqueues outer shells for subsequent ticks.
     */
    public int scheduleSphereBlast(ServerLevel level, double cx, double cy, double cz, double radius,
                                   @Nullable UUID ownerUuid, @Nullable PackedBlockPool aliveBlocks) {
        int rCeil = (int) Math.ceil(radius + 0.5);
        int centerX = (int) Math.floor(cx);
        int centerY = (int) Math.floor(cy);
        int centerZ = (int) Math.floor(cz);

        int minX = centerX - rCeil;
        int maxX = centerX + rCeil;
        int minY = centerY - rCeil;
        int maxY = centerY + rCeil;
        int minZ = centerZ - rCeil;
        int maxZ = centerZ + rCeil;

        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;
        int secCount = level.getSectionsCount();
        int minSecIdx = Math.max(0, level.getSectionIndex(minY));
        int maxSecIdx = Math.min(secCount - 1, level.getSectionIndex(maxY));

        LongArrayList candidates = new LongArrayList(2048);

        for (int chX = minChunkX; chX <= maxChunkX; chX++) {
            int cMinX = chX << 4;
            int lx0 = Math.max(0, minX - cMinX);
            int lx1 = Math.min(15, maxX - cMinX);
            for (int chZ = minChunkZ; chZ <= maxChunkZ; chZ++) {
                int cMinZ = chZ << 4;
                int lz0 = Math.max(0, minZ - cMinZ);
                int lz1 = Math.min(15, maxZ - cMinZ);
                LevelChunk chunk = level.getChunk(chX, chZ);

                for (int secIdx = minSecIdx; secIdx <= maxSecIdx; secIdx++) {
                    LevelChunkSection section = chunk.getSection(secIdx);
                    if (section.hasOnlyAir()) {
                        continue;
                    }
                    int secMinY = level.getSectionYFromSectionIndex(secIdx) << 4;
                    int ly0 = Math.max(0, minY - secMinY);
                    int ly1 = Math.min(15, maxY - secMinY);

                    for (int lx = lx0; lx <= lx1; lx++) {
                        int wx = cMinX + lx;
                        int dx = wx - centerX;
                        for (int lz = lz0; lz <= lz1; lz++) {
                            int wz = cMinZ + lz;
                            int dz = wz - centerZ;
                            int hSq = dx * dx + dz * dz;
                            for (int ly = ly0; ly <= ly1; ly++) {
                                if (section.getBlockState(lx, ly, lz).isAir()) {
                                    continue;
                                }
                                int wy = secMinY + ly;
                                int dy = wy - centerY;
                                double dist = Math.sqrt(hSq + dy * dy);
                                double jitter = 0.45 * Math.sin(wx * 1.7 + wz * 2.3 + wy * 1.1);
                                if (dist <= radius + jitter) {
                                    candidates.add(BlockPos.asLong(wx, wy, wz));
                                }
                            }
                        }
                    }
                }
            }
        }

        if (candidates.isEmpty()) {
            return 0;
        }

        List<long[]> shells = partitionExplosionShells(cx, cy, cz, radius, candidates.toLongArray());
        int immediateBroken = breakShellArray(level, shells.get(0), aliveBlocks);
        for (int i = 1; i < shells.size(); i++) {
            pendingShells.addLast(new PendingShell(level, ownerUuid, shells.get(i)));
        }
        return immediateBroken;
    }

    private int breakShellArray(ServerLevel level, long[] coords, @Nullable PackedBlockPool aliveBlocks) {
        int broken = 0;
        for (long packed : coords) {
            if (breakImmediate(level, BlockPos.getX(packed), BlockPos.getY(packed), BlockPos.getZ(packed), aliveBlocks) != null) {
                broken++;
            }
        }
        return broken;
    }

    /**
     * Advances at most 1 queued shockwave shell per tick.
     */
    public void tick(@Nullable PackedBlockPool aliveBlocks, @Nullable ObjIntConsumer<UUID> onBlocksBroken) {
        if (pendingShells.isEmpty()) {
            return;
        }
        PendingShell shell = pendingShells.pollFirst();
        if (shell == null) {
            return;
        }
        int broken = breakShellArray(shell.level, shell.coords, aliveBlocks);
        if (broken > 0 && shell.ownerUuid != null && onBlocksBroken != null) {
            onBlocksBroken.accept(shell.ownerUuid, broken);
        }
    }

    /**
     * Coalesces all broken blocks inside each 16x16x16 section into a single ClientboundSectionBlocksUpdatePacket
     * and schedules capped light checks per tick.
     */
    public void flushDirtySections(MinecraftServer server) {
        if (dirtyByDim.isEmpty()) {
            return;
        }
        int lightBudget = MAX_LIGHT_CHECKS_PER_TICK;

        for (Map.Entry<ResourceKey<Level>, Long2ObjectOpenHashMap<DirtySectionData>> dimEntry : dirtyByDim.entrySet()) {
            ServerLevel level = server.getLevel(dimEntry.getKey());
            if (level == null) {
                continue;
            }
            ThreadedLevelLightEngine lightEngine = level.getChunkSource().getLightEngine();
            int secCount = level.getSectionsCount();

            for (Long2ObjectMap.Entry<DirtySectionData> secEntry : dimEntry.getValue().long2ObjectEntrySet()) {
                DirtySectionData data = secEntry.getValue();
                if (data.positions.isEmpty()) {
                    continue;
                }
                SectionPos secPos = SectionPos.of(secEntry.getLongKey());
                LevelChunk chunk = level.getChunk(secPos.x(), secPos.z());
                int secIdx = level.getSectionIndexFromSectionY(secPos.y());
                if (secIdx < 0 || secIdx >= secCount) {
                    continue;
                }
                LevelChunkSection section = chunk.getSection(secIdx);
                chunk.setUnsaved(true);

                List<ServerPlayer> watching = level.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false);
                if (!watching.isEmpty()) {
                    long chunkLong = chunk.getPos().toLong();
                    ClientboundSectionBlocksUpdatePacket pkt =
                            new ClientboundSectionBlocksUpdatePacket(secPos, data.positions, section);
                    for (ServerPlayer player : watching) {
                        if (!player.hasDisconnected() && !player.connection.chunkSender.isPending(chunkLong)) {
                            player.connection.send(pkt);
                        }
                    }
                }

                boolean isNowEmpty = section.hasOnlyAir();
                if (data.wasEmptyCaptured && data.wasEmpty != isNowEmpty) {
                    lightEngine.updateSectionStatus(secPos, isNowEmpty);
                }

                for (int i = 0; i < data.priorityLightChecks.size() && lightBudget > 0; i++) {
                    long p = data.priorityLightChecks.getLong(i);
                    scratchPos.set(BlockPos.getX(p), BlockPos.getY(p), BlockPos.getZ(p));
                    lightEngine.checkBlock(scratchPos);
                    lightBudget--;
                }
                if (lightBudget > 0 && !data.positions.isEmpty()) {
                    var it = data.positions.iterator();
                    int step = Math.max(1, data.positions.size() / 4);
                    int seen = 0;
                    int baseX = secPos.minBlockX();
                    int baseY = secPos.minBlockY();
                    int baseZ = secPos.minBlockZ();
                    while (it.hasNext() && lightBudget > 0) {
                        short rel = it.nextShort();
                        if (seen % step == 0) {
                            scratchPos.set(
                                    baseX + SectionPos.sectionRelativeX(rel),
                                    baseY + SectionPos.sectionRelativeY(rel),
                                    baseZ + SectionPos.sectionRelativeZ(rel)
                            );
                            lightEngine.checkBlock(scratchPos);
                            lightBudget--;
                        }
                        seen++;
                    }
                }
            }
            lightEngine.tryScheduleUpdate();
        }
        dirtyByDim.clear();
    }
}
