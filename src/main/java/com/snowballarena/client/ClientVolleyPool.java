package com.snowballarena.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.snowballarena.game.SnowballBallistics;
import com.snowballarena.network.SnowballVolleyPacket;
import com.snowballarena.registry.ModItems;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

/**
 * Client-side deterministic visual twin of ServerVolleyPool.
 * Renders up to thousands of airborne snowballs from primitive arrays via batched ItemRenderer calls
 * with zero per-pellet entity overhead.
 */
public final class ClientVolleyPool {
    private static final int MAX_PELLETS = 4096;
    private static final int MAX_TRAIL_PARTICLES_PER_TICK = 32;

    private static final double[] prevX = new double[MAX_PELLETS];
    private static final double[] prevY = new double[MAX_PELLETS];
    private static final double[] prevZ = new double[MAX_PELLETS];
    private static final double[] x = new double[MAX_PELLETS];
    private static final double[] y = new double[MAX_PELLETS];
    private static final double[] z = new double[MAX_PELLETS];
    private static final double[] vx = new double[MAX_PELLETS];
    private static final double[] vy = new double[MAX_PELLETS];
    private static final double[] vz = new double[MAX_PELLETS];
    private static final float[] gravity = new float[MAX_PELLETS];
    private static final int[] age = new int[MAX_PELLETS];
    private static final byte[] flags = new byte[MAX_PELLETS];

    private static int count = 0;
    private static ResourceKey<Level> activeDim = null;

    private static ItemStack normalStack;
    private static ItemStack explosiveStack;
    private static ItemStack chargedStack;

    private ClientVolleyPool() {
    }

    public static void clear() {
        count = 0;
        activeDim = null;
    }

    private static void ensureStacks() {
        if (normalStack == null) {
            normalStack = new ItemStack(Items.SNOWBALL);
            explosiveStack = new ItemStack(ModItems.EXPLOSIVE_SNOWBALL_BUFF.get());
            chargedStack = new ItemStack(ModItems.CHARGE_SNOWBALL.get());
        }
    }

    public static void spawnVolley(SnowballVolleyPacket pkt) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        if (activeDim == null || !activeDim.equals(level.dimension())) {
            count = 0;
            activeDim = level.dimension();
        }

        double ox = pkt.originX();
        double oy = pkt.originY();
        double oz = pkt.originZ();
        float g = pkt.gravity();
        byte f = pkt.flags();

        SnowballBallistics.generateVolley(
                pkt.pitch(), pkt.yaw(),
                pkt.speed(), pkt.inaccuracy(), pkt.extraSpread(),
                pkt.pelletCount(),
                pkt.inheritVx(), pkt.inheritVy(), pkt.inheritVz(),
                pkt.seed(),
                (pvx, pvy, pvz) -> {
                    if (count >= MAX_PELLETS) {
                        return;
                    }
                    int idx = count++;
                    prevX[idx] = ox;
                    prevY[idx] = oy;
                    prevZ[idx] = oz;
                    x[idx] = ox;
                    y[idx] = oy;
                    z[idx] = oz;
                    vx[idx] = pvx;
                    vy[idx] = pvy;
                    vz[idx] = pvz;
                    gravity[idx] = g;
                    age[idx] = 0;
                    flags[idx] = f;
                }
        );
    }

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || !level.dimension().equals(activeDim) || ClientArenaState.getPhaseOrdinal() != 2) {
            count = 0;
            return;
        }
        int trailBudget = MAX_TRAIL_PARTICLES_PER_TICK;
        int i = 0;
        while (i < count) {
            double cx = x[i];
            double cy = y[i];
            double cz = z[i];
            prevX[i] = cx;
            prevY[i] = cy;
            prevZ[i] = cz;

            double nx = cx + vx[i];
            double ny = cy + vy[i];
            double nz = cz + vz[i];

            BlockHitResult hit = level.clip(new ClipContext(
                    new Vec3(cx, cy, cz),
                    new Vec3(nx, ny, nz),
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    null
            ));
            if (hit.getType() == HitResult.Type.BLOCK) {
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

            byte f = flags[i];
            if (trailBudget > 0 && age[i] % 2 == 0) {
                if ((f & SnowballVolleyPacket.FLAG_CHARGED) != 0) {
                    level.addParticle(ParticleTypes.SNOWFLAKE, nx, ny, nz, 0.0, 0.01, 0.0);
                    trailBudget--;
                } else if ((f & SnowballVolleyPacket.FLAG_EXPLOSIVE) != 0) {
                    level.addParticle(ParticleTypes.FLAME, nx, ny, nz, 0.0, 0.0, 0.0);
                    trailBudget--;
                }
            }

            if (age[i] > SnowballBallistics.MAX_LIFETIME_TICKS || ny < -64.0 || ny > 320.0) {
                removeAt(i);
                continue;
            }
            i++;
        }
    }

    public static void render(RenderLevelStageEvent event) {
        if (count == 0 || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }

        ensureStacks();
        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        Vector3f camLook = camera.getLookVector();
        float partialTick = event.getPartialTick();
        PoseStack poseStack = event.getPoseStack();
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        ItemRenderer itemRenderer = mc.getItemRenderer();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();

        var camOrientation = dispatcher.cameraOrientation();
        var flipY = Axis.YP.rotationDegrees(180.0F);

        for (int i = 0; i < count; i++) {
            double rx = Mth.lerp(partialTick, prevX[i], x[i]) - camPos.x;
            double ry = Mth.lerp(partialTick, prevY[i], y[i]) - camPos.y;
            double rz = Mth.lerp(partialTick, prevZ[i], z[i]) - camPos.z;

            double distSq = rx * rx + ry * ry + rz * rz;
            if (distSq > 16384.0 || (age[i] < 2 && distSq < 12.25)) {
                continue;
            }
            double forwardDot = rx * camLook.x() + ry * camLook.y() + rz * camLook.z();
            if (forwardDot < -1.5) {
                continue;
            }

            byte f = flags[i];
            ItemStack stack = ((f & SnowballVolleyPacket.FLAG_EXPLOSIVE) != 0)
                    ? explosiveStack
                    : (((f & SnowballVolleyPacket.FLAG_CHARGED) != 0) ? chargedStack : normalStack);

            poseStack.pushPose();
            poseStack.translate(rx, ry, rz);
            poseStack.scale(1.15F, 1.15F, 1.15F);
            poseStack.mulPose(camOrientation);
            poseStack.mulPose(flipY);
            itemRenderer.renderStatic(
                    stack,
                    ItemDisplayContext.GROUND,
                    LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,
                    poseStack,
                    bufferSource,
                    level,
                    0
            );
            poseStack.popPose();
        }
        bufferSource.endLastBatch();
    }

    private static void removeAt(int idx) {
        int last = --count;
        if (idx < last) {
            prevX[idx] = prevX[last];
            prevY[idx] = prevY[last];
            prevZ[idx] = prevZ[last];
            x[idx] = x[last];
            y[idx] = y[last];
            z[idx] = z[last];
            vx[idx] = vx[last];
            vy[idx] = vy[last];
            vz[idx] = vz[last];
            gravity[idx] = gravity[last];
            age[idx] = age[last];
            flags[idx] = flags[last];
        }
    }
}
