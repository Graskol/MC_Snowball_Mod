package com.snowballarena.map;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Pure in-memory blueprint storing non-air blocks and validated spawn positions.
 * Lazily compiles into chunk/section buckets for direct LevelChunkSection placement.
 */
public class MapBlueprint {
    public record SectionBucket(int sectionY, short[] localIndices, BlockState[] states) {
    }

    public record ChunkBucket(int chunkX, int chunkZ, SectionBucket[] sections) {
    }

    public record CompiledBlueprint(
            ChunkBucket[] chunks,
            long[] allPositions,
            long[] blockEntityPositions,
            BlockState[] blockEntityStates,
            long[] attachPositions,
            BlockState[] attachStates,
            long[] railPositions,
            BlockState[] railStates,
            int[] bounds,
            int maxY,
            int blockCount
    ) {
    }

    private static final int[] EMPTY_BOUNDS = {0, 0, 0, 0, 0, 0};

    private final String id;
    private final String displayName;
    private final Long2ObjectOpenHashMap<BlockState> blocks = new Long2ObjectOpenHashMap<>(16384);
    private final List<BlockPos> spawnPoints = new ArrayList<>();
    private transient volatile CompiledBlueprint compiled;

    public MapBlueprint(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void set(int x, int y, int z, BlockState state) {
        long key = BlockPos.asLong(x, y, z);
        if (state == null || state.isAir()) {
            blocks.remove(key);
        } else {
            blocks.put(key, state);
        }
        this.compiled = null;
    }

    public void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    public void setIfEmpty(int x, int y, int z, BlockState state) {
        long key = BlockPos.asLong(x, y, z);
        if (!blocks.containsKey(key) && state != null && !state.isAir()) {
            blocks.put(key, state);
        }
    }

    public void clear(int x, int y, int z) {
        blocks.remove(BlockPos.asLong(x, y, z));
        this.compiled = null;
    }

    public BlockState get(int x, int y, int z) {
        BlockState state = blocks.get(BlockPos.asLong(x, y, z));
        return state != null ? state : Blocks.AIR.defaultBlockState();
    }

    public boolean hasBlock(int x, int y, int z) {
        return blocks.containsKey(BlockPos.asLong(x, y, z));
    }

    public void fillBox(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
        int minX = Math.min(x1, x2);
        int maxX = Math.max(x1, x2);
        int minY = Math.min(y1, y2);
        int maxY = Math.max(y1, y2);
        int minZ = Math.min(z1, z2);
        int maxZ = Math.max(z1, z2);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    set(x, y, z, state);
                }
            }
        }
    }

    public void fillBox(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        fillBox(x1, y1, z1, x2, y2, z2, block.defaultBlockState());
    }

    public void clearBox(int x1, int y1, int z1, int x2, int y2, int z2) {
        int minX = Math.min(x1, x2);
        int maxX = Math.max(x1, x2);
        int minY = Math.min(y1, y2);
        int maxY = Math.max(y1, y2);
        int minZ = Math.min(z1, z2);
        int maxZ = Math.max(z1, z2);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    clear(x, y, z);
                }
            }
        }
    }

    public void fillCylinder(int cx, int y1, int y2, int cz, double radius, BlockState state) {
        int rCeil = (int) Math.ceil(radius);
        double rSq = radius * radius;
        int minY = Math.min(y1, y2);
        int maxY = Math.max(y1, y2);
        for (int dx = -rCeil; dx <= rCeil; dx++) {
            for (int dz = -rCeil; dz <= rCeil; dz++) {
                if (dx * dx + dz * dz <= rSq) {
                    for (int y = minY; y <= maxY; y++) {
                        set(cx + dx, y, cz + dz, state);
                    }
                }
            }
        }
    }

    public void fillRing(int cx, int y1, int y2, int cz, double innerRadius, double outerRadius, BlockState state) {
        int rCeil = (int) Math.ceil(outerRadius);
        double inSq = innerRadius * innerRadius;
        double outSq = outerRadius * outerRadius;
        int minY = Math.min(y1, y2);
        int maxY = Math.max(y1, y2);
        for (int dx = -rCeil; dx <= rCeil; dx++) {
            for (int dz = -rCeil; dz <= rCeil; dz++) {
                double d2 = dx * dx + dz * dz;
                if (d2 >= inSq && d2 <= outSq) {
                    for (int y = minY; y <= maxY; y++) {
                        set(cx + dx, y, cz + dz, state);
                    }
                }
            }
        }
    }

    public void fillEllipsoid(double cx, double cy, double cz, double rx, double ry, double rz, BlockState state) {
        int minX = (int) Math.floor(cx - rx);
        int maxX = (int) Math.ceil(cx + rx);
        int minY = (int) Math.floor(cy - ry);
        int maxY = (int) Math.ceil(cy + ry);
        int minZ = (int) Math.floor(cz - rz);
        int maxZ = (int) Math.ceil(cz + rz);
        for (int x = minX; x <= maxX; x++) {
            double nx = (x - cx) / rx;
            for (int y = minY; y <= maxY; y++) {
                double ny = (y - cy) / ry;
                for (int z = minZ; z <= maxZ; z++) {
                    double nz = (z - cz) / rz;
                    if (nx * nx + ny * ny + nz * nz <= 1.0) {
                        set(x, y, z, state);
                    }
                }
            }
        }
    }

    public void carveEllipsoid(double cx, double cy, double cz, double rx, double ry, double rz) {
        int minX = (int) Math.floor(cx - rx);
        int maxX = (int) Math.ceil(cx + rx);
        int minY = (int) Math.floor(cy - ry);
        int maxY = (int) Math.ceil(cy + ry);
        int minZ = (int) Math.floor(cz - rz);
        int maxZ = (int) Math.ceil(cz + rz);
        for (int x = minX; x <= maxX; x++) {
            double nx = (x - cx) / rx;
            for (int y = minY; y <= maxY; y++) {
                double ny = (y - cy) / ry;
                for (int z = minZ; z <= maxZ; z++) {
                    double nz = (z - cz) / rz;
                    if (nx * nx + ny * ny + nz * nz <= 1.0) {
                        clear(x, y, z);
                    }
                }
            }
        }
    }

    public void addSpawn(int x, int feetY, int z) {
        spawnPoints.add(new BlockPos(x, feetY, z));
    }

    public void addSafeSpawn(int x, int feetY, int z, BlockState supportBlock) {
        if (!hasBlock(x, feetY - 1, z)) {
            set(x, feetY - 1, z, supportBlock);
        }
        clear(x, feetY, z);
        clear(x, feetY + 1, z);
        spawnPoints.add(new BlockPos(x, feetY, z));
    }

    public List<BlockPos> getSpawnPoints() {
        return Collections.unmodifiableList(spawnPoints);
    }

    public Long2ObjectOpenHashMap<BlockState> getBlocks() {
        return blocks;
    }

    public int getBlockCount() {
        return blocks.size();
    }

    /**
     * Produces a non-mutating sky-ruins weathered copy with large organic craters while protecting
     * all spawn foundations, BlockEntities, rails, and Color Hourglass's sealed Y=166 skylight lid.
     */
    public MapBlueprint createWeatheredCopy(int targetIntegrityPercent, Random random) {
        if (targetIntegrityPercent >= 100 || blocks.isEmpty()) {
            return this;
        }
        int pct = Math.max(35, Math.min(99, targetIntegrityPercent));

        MapBlueprint copy = new MapBlueprint(this.id, this.displayName);
        copy.blocks.putAll(this.blocks);
        copy.spawnPoints.addAll(this.spawnPoints);

        LongOpenHashSet protectedPos = new LongOpenHashSet(Math.max(256, this.spawnPoints.size() * 24));
        for (BlockPos sp : this.spawnPoints) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dy = -2; dy <= -1; dy++) {
                        protectedPos.add(BlockPos.asLong(sp.getX() + dx, sp.getY() + dy, sp.getZ() + dz));
                    }
                }
            }
        }
        boolean hourglassSeal = "hourglass".equals(this.id);
        LongArrayList removable = new LongArrayList(this.blocks.size());
        for (Long2ObjectMap.Entry<BlockState> entry : this.blocks.long2ObjectEntrySet()) {
            long pos = entry.getLongKey();
            BlockState state = entry.getValue();
            if (state.hasBlockEntity()
                    || state.getBlock() instanceof BaseRailBlock
                    || (hourglassSeal && BlockPos.getY(pos) == 166)) {
                protectedPos.add(pos);
            }
            if (!protectedPos.contains(pos)) {
                removable.add(pos);
            }
        }

        if (removable.isEmpty()) {
            return copy;
        }

        long[] removableKeys = removable.toLongArray();
        int remLen = removableKeys.length;
        int targetRemove = Math.min(remLen, (int) Math.round(this.blocks.size() * (1.0 - pct / 100.0)));
        int removed = 0;
        int attempts = 0;

        while (removed < targetRemove && attempts < 2500 && remLen > 0) {
            attempts++;
            int pickIdx = random.nextInt(remLen);
            long centerKey = removableKeys[pickIdx];
            if (!copy.blocks.containsKey(centerKey)) {
                removableKeys[pickIdx] = removableKeys[--remLen];
                continue;
            }
            int cx = BlockPos.getX(centerKey);
            int cy = BlockPos.getY(centerKey);
            int cz = BlockPos.getZ(centerKey);

            double baseR = 3.2 + random.nextDouble() * 2.6;
            double rx = baseR * (0.85 + random.nextDouble() * 0.35);
            double ry = baseR * (0.75 + random.nextDouble() * 0.35);
            double rz = baseR * (0.85 + random.nextDouble() * 0.35);

            int minX = (int) Math.floor(cx - rx - 0.5);
            int maxX = (int) Math.ceil(cx + rx + 0.5);
            int minY = (int) Math.floor(cy - ry - 0.5);
            int maxY = (int) Math.ceil(cy + ry + 0.5);
            int minZ = (int) Math.floor(cz - rz - 0.5);
            int maxZ = (int) Math.ceil(cz + rz + 0.5);

            for (int x = minX; x <= maxX && removed < targetRemove; x++) {
                double nx = (x - cx) / rx;
                double nx2 = nx * nx;
                if (nx2 > 1.2) {
                    continue;
                }
                for (int y = minY; y <= maxY && removed < targetRemove; y++) {
                    double ny = (y - cy) / ry;
                    double ny2 = ny * ny;
                    if (nx2 + ny2 > 1.2) {
                        continue;
                    }
                    for (int z = minZ; z <= maxZ && removed < targetRemove; z++) {
                        double nz = (z - cz) / rz;
                        double noise = 0.14 * Math.sin(x * 1.1 + y * 0.9 + z * 1.3);
                        if (nx2 + ny2 + nz * nz <= 1.0 + noise) {
                            long k = BlockPos.asLong(x, y, z);
                            if (!protectedPos.contains(k) && copy.blocks.remove(k) != null) {
                                removed++;
                            }
                        }
                    }
                }
            }
        }
        return copy;
    }

    public synchronized CompiledBlueprint compile() {
        CompiledBlueprint cached = this.compiled;
        if (cached != null) {
            return cached;
        }
        int total = blocks.size();
        if (total == 0) {
            CompiledBlueprint empty = new CompiledBlueprint(
                    new ChunkBucket[0],
                    new long[0],
                    new long[0], new BlockState[0],
                    new long[0], new BlockState[0],
                    new long[0], new BlockState[0],
                    EMPTY_BOUNDS.clone(),
                    0,
                    0
            );
            this.compiled = empty;
            return empty;
        }

        long[] allPositions = new long[total];
        LongArrayList blockEntityPos = new LongArrayList();
        List<BlockState> blockEntityStates = new ArrayList<>();
        LongArrayList attachPos = new LongArrayList();
        List<BlockState> attachStates = new ArrayList<>();
        LongArrayList railPos = new LongArrayList();
        List<BlockState> railStates = new ArrayList<>();

        final class SecAcc {
            final int secY;
            final ShortArrayList indices = new ShortArrayList(256);
            final List<BlockState> states = new ArrayList<>(256);

            SecAcc(int secY) {
                this.secY = secY;
            }
        }
        final class ChunkAcc {
            final int cx;
            final int cz;
            final Long2ObjectOpenHashMap<SecAcc> sections = new Long2ObjectOpenHashMap<>(8);

            ChunkAcc(int cx, int cz) {
                this.cx = cx;
                this.cz = cz;
            }
        }

        Long2ObjectOpenHashMap<ChunkAcc> chunkMap = new Long2ObjectOpenHashMap<>(128);
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        int idx = 0;

        for (Long2ObjectMap.Entry<BlockState> entry : blocks.long2ObjectEntrySet()) {
            long pos = entry.getLongKey();
            BlockState state = entry.getValue();
            allPositions[idx++] = pos;

            int x = BlockPos.getX(pos);
            int y = BlockPos.getY(pos);
            int z = BlockPos.getZ(pos);
            if (x < minX) minX = x;
            if (y < minY) minY = y;
            if (z < minZ) minZ = z;
            if (x > maxX) maxX = x;
            if (y > maxY) maxY = y;
            if (z > maxZ) maxZ = z;

            Block b = state.getBlock();
            if (b instanceof BaseRailBlock) {
                railPos.add(pos);
                railStates.add(state);
            } else if (state.hasBlockEntity()) {
                blockEntityPos.add(pos);
                blockEntityStates.add(state);
            } else if (isDeferredAttachment(b)) {
                attachPos.add(pos);
                attachStates.add(state);
            } else {
                int cx = x >> 4;
                int cz = z >> 4;
                int sy = y >> 4;
                long cKey = ChunkPos.asLong(cx, cz);
                ChunkAcc cAcc = chunkMap.get(cKey);
                if (cAcc == null) {
                    cAcc = new ChunkAcc(cx, cz);
                    chunkMap.put(cKey, cAcc);
                }
                SecAcc sAcc = cAcc.sections.get(sy);
                if (sAcc == null) {
                    sAcc = new SecAcc(sy);
                    cAcc.sections.put(sy, sAcc);
                }
                short local = (short) (((y & 15) << 8) | ((z & 15) << 4) | (x & 15));
                sAcc.indices.add(local);
                sAcc.states.add(state);
            }
        }

        ChunkBucket[] chunkBuckets = new ChunkBucket[chunkMap.size()];
        int cIdx = 0;
        for (ChunkAcc cAcc : chunkMap.values()) {
            SectionBucket[] secBuckets = new SectionBucket[cAcc.sections.size()];
            int sIdx = 0;
            for (SecAcc sAcc : cAcc.sections.values()) {
                secBuckets[sIdx++] = new SectionBucket(
                        sAcc.secY,
                        sAcc.indices.toShortArray(),
                        sAcc.states.toArray(new BlockState[0])
                );
            }
            chunkBuckets[cIdx++] = new ChunkBucket(cAcc.cx, cAcc.cz, secBuckets);
        }

        CompiledBlueprint built = new CompiledBlueprint(
                chunkBuckets,
                allPositions,
                blockEntityPos.toLongArray(), blockEntityStates.toArray(new BlockState[0]),
                attachPos.toLongArray(), attachStates.toArray(new BlockState[0]),
                railPos.toLongArray(), railStates.toArray(new BlockState[0]),
                new int[]{minX, minY, minZ, maxX, maxY, maxZ},
                maxY,
                total
        );
        this.compiled = built;
        return built;
    }

    private static boolean isDeferredAttachment(Block b) {
        return b instanceof ButtonBlock
                || b instanceof BasePressurePlateBlock
                || b instanceof LadderBlock
                || b instanceof LanternBlock
                || b instanceof TorchBlock;
    }

    public int[] getBounds() {
        return compile().bounds().clone();
    }

    public int getMinY() {
        return compile().bounds()[1];
    }

    public int getMaxY() {
        return compile().maxY();
    }

    public int getHeight() {
        if (blocks.isEmpty()) {
            return 0;
        }
        int[] b = compile().bounds();
        return b[4] - b[1] + 1;
    }

    public List<String> validate(int minBlocks, int maxBlocks, int minHeight, int maxHeight, int minSpawns) {
        List<String> issues = new ArrayList<>();
        int count = getBlockCount();
        if (count < minBlocks || count > maxBlocks) {
            issues.add("Block count " + count + " out of range [" + minBlocks + ", " + maxBlocks + "]");
        }
        int h = getHeight();
        if (h < minHeight || h > maxHeight) {
            issues.add("Height " + h + " out of range [" + minHeight + ", " + maxHeight + "]");
        }
        int fallingCount = 0;
        int fluidCount = 0;
        for (BlockState state : blocks.values()) {
            if (state.getBlock() instanceof FallingBlock) {
                fallingCount++;
            }
            if (state.getBlock() instanceof LiquidBlock) {
                fluidCount++;
            }
        }
        if (fallingCount > 0) {
            issues.add("Contains " + fallingCount + " falling/gravity blocks");
        }
        if (fluidCount > 0) {
            issues.add("Contains " + fluidCount + " fluid blocks");
        }
        if (spawnPoints.size() < minSpawns) {
            issues.add("Only " + spawnPoints.size() + " spawn points (< " + minSpawns + ")");
        }
        for (BlockPos sp : spawnPoints) {
            if (!hasBlock(sp.getX(), sp.getY() - 1, sp.getZ())) {
                issues.add("Spawn " + sp + " has no floor block underneath");
            }
            if (hasBlock(sp.getX(), sp.getY(), sp.getZ()) || hasBlock(sp.getX(), sp.getY() + 1, sp.getZ())) {
                issues.add("Spawn " + sp + " is obstructed");
            }
        }
        return issues;
    }
}
