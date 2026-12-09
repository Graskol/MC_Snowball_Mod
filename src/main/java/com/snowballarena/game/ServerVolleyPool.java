package com.snowballarena.game;

import com.snowballarena.network.ModNetwork;
import com.snowballarena.network.SnowballVolleyPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.UUID;

/**
 * Server-side virtual snowball projectile pool backed by flat primitive parallel arrays.
 * Eliminates vanilla Entity allocations, entity-vs-entity AABB trees, and AddEntity/Sync packet storms
 * while keeping exact voxel block raycast hits.
 */
public final class ServerVolleyPool {
    public static final int MAX_PELLETS = 4096;

    private final double[] x = new double[MAX_PELLETS];
    private final double[] y = new double[MAX_PELLETS];
    private final double[] z = new double[MAX_PELLETS];
    private final double[] vx = new double[MAX_PELLETS];
    private final double[] vy = new double[MAX_PELLETS];
    private final double[] vz = new double[MAX_PELLETS];
    private final float[] gravity = new float[MAX_PELLETS];
    private final int[] age = new int[MAX_PELLETS];
    private final byte[] flags = new byte[MAX_PELLETS];
    private final UUID[] ownerUuid = new UUID[MAX_PELLETS];
    private final ServerLevel[] levelRef = new ServerLevel[MAX_PELLETS];

    private int count = 0;

    public void clear() {
        if (count > 0) {
            Arrays.fill(ownerUuid, 0, count, null);
            Arrays.fill(levelRef, 0, count, null);
            count = 0;
        }
    }

    public int getActiveCount() {
        return count;
    }

    public void spawnVolley(
            ServerLevel level,
            ServerPlayer shooter,
            double originX,
            double originY,
            double originZ,
            float pitch,
            float yaw,
            float speed,
            float gravityVal,
            float inaccuracy,
            float extraSpread,
            float inheritVx,
            float inheritVy,
            float inheritVz,
            int pellets,
            long seed,
            boolean explosive,
            boolean charged
    ) {
        byte packedFlags = (byte) ((explosive ? SnowballVolleyPacket.FLAG_EXPLOSIVE : 0)
                | (charged ? SnowballVolleyPacket.FLAG_CHARGED : 0));
        UUID shooterId = shooter.getUUID();

        SnowballBallistics.generateVolley(
                pitch, yaw, speed, inaccuracy, extraSpread, pellets,
                inheritVx, inheritVy, inheritVz, seed,
                (pvx, pvy, pvz) -> {
                    if (count >= MAX_PELLETS) {
                        return;
                    }
                    int idx = count++;
                    x[idx] = originX;
                    y[idx] = originY;
                    z[idx] = originZ;
                    vx[idx] = pvx;
                    vy[idx] = pvy;
                    vz[idx] = pvz;
                    gravity[idx] = gravityVal;
                    age[idx] = 0;
                    flags[idx] = packedFlags;
                    ownerUuid[idx] = shooterId;
                    levelRef[idx] = level;
                }
        );

        ModNetwork.sendToDimension(level, new SnowballVolleyPacket(
                originX, originY, originZ,
                pitch, yaw,
                speed, gravityVal, inaccuracy, extraSpread,
                inheritVx, inheritVy, inheritVz,
                (short) pellets, seed, packedFlags
        ));
    }

    public void tick(ArenaGameManager manager) {
        int i = 0;
        while (i < count) {
            ServerLevel lvl = levelRef[i];
            if (lvl == null) {
                removeAt(i);
                continue;
            }
            double cx = x[i];
            double cy = y[i];
            double cz = z[i];
            double nx = cx + vx[i];
            double ny = cy + vy[i];
            double nz = cz + vz[i];

            BlockHitResult hit = lvl.clip(new ClipContext(
                    new Vec3(cx, cy, cz),
                    new Vec3(nx, ny, nz),
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    null
            ));
            if (hit.getType() == HitResult.Type.BLOCK) {
                ServerPlayer owner = manager.getOnlinePlayer(ownerUuid[i]);
                boolean exp = (flags[i] & SnowballVolleyPacket.FLAG_EXPLOSIVE) != 0;
                manager.handleSnowballHitBlock(lvl, owner, hit.getBlockPos(), hit.getDirection(), exp);
                removeAt(i);
                continue;
            }

            x[i] = nx;
            y[i] = ny;
            z[i] = nz;
            vx[i] *= SnowballBallistics.DRAG;
            vy[i] = vy[i] * SnowballBallistics.DRAG - gravity[i];
            vz[i] *= SnowballBallistics.DRAG;
            age[i]++;

            if (age[i] > SnowballBallistics.MAX_LIFETIME_TICKS || ny < -64.0 || ny > 320.0) {
                removeAt(i);
                continue;
            }
            i++;
        }
    }

    private void removeAt(int idx) {
        int last = --count;
        if (idx < last) {
            x[idx] = x[last];
            y[idx] = y[last];
            z[idx] = z[last];
            vx[idx] = vx[last];
            vy[idx] = vy[last];
            vz[idx] = vz[last];
            gravity[idx] = gravity[last];
            age[idx] = age[last];
            flags[idx] = flags[last];
            ownerUuid[idx] = ownerUuid[last];
            levelRef[idx] = levelRef[last];
        }
        ownerUuid[last] = null;
        levelRef[last] = null;
    }
}
