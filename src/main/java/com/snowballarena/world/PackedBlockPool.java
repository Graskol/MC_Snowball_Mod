package com.snowballarena.world;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;

import java.util.Random;

/**
 * O(1) swap-remove position pool backed by a dense primitive LongArrayList + Long2IntOpenHashMap index.
 * Eliminates the ~400KB full-set array copy previously performed on every random alive-block sample.
 */
public final class PackedBlockPool {
    private final LongArrayList list;
    private final Long2IntOpenHashMap indexMap;

    public PackedBlockPool() {
        this(1024);
    }

    public PackedBlockPool(int initialCapacity) {
        int cap = Math.max(16, initialCapacity);
        this.list = new LongArrayList(cap);
        this.indexMap = new Long2IntOpenHashMap(cap);
        this.indexMap.defaultReturnValue(-1);
    }

    public boolean add(long packed) {
        if (indexMap.containsKey(packed)) {
            return false;
        }
        int idx = list.size();
        list.add(packed);
        indexMap.put(packed, idx);
        return true;
    }

    public void addAllUnique(long[] packedPositions) {
        if (packedPositions == null || packedPositions.length == 0) {
            return;
        }
        list.ensureCapacity(list.size() + packedPositions.length);
        for (long packed : packedPositions) {
            add(packed);
        }
    }

    public boolean remove(long packed) {
        int idx = indexMap.remove(packed);
        if (idx < 0) {
            return false;
        }
        int lastIdx = list.size() - 1;
        long tail = list.removeLong(lastIdx);
        if (idx < lastIdx) {
            list.set(idx, tail);
            indexMap.put(tail, idx);
        }
        return true;
    }

    public boolean contains(long packed) {
        return indexMap.containsKey(packed);
    }

    public int size() {
        return list.size();
    }

    public boolean isEmpty() {
        return list.isEmpty();
    }

    public void clear() {
        list.clear();
        indexMap.clear();
    }

    public long sampleRandom(Random random) {
        if (list.isEmpty()) {
            throw new IllegalStateException("Cannot sample from empty PackedBlockPool");
        }
        return list.getLong(random.nextInt(list.size()));
    }

    /**
     * Direct indexed read-only access to packed coordinates (do not mutate returned list directly).
     */
    public LongArrayList rawList() {
        return list;
    }
}
