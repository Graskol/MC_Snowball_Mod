package com.snowballarena.client;

import com.snowballarena.network.ArenaEffectPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lightweight client-side particle effect spawner driven by compact ArenaEffectPackets.
 */
public final class ClientEffectHandler {
    private ClientEffectHandler() {
    }

    public static void handle(ArenaEffectPacket pkt) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        RandomSource rng = level.random;
        double x = pkt.x();
        double y = pkt.y();
        double z = pkt.z();

        switch (pkt.effectType()) {
            case ArenaEffectPacket.SNOWBALL_SHATTER -> {
                BlockState state = Block.stateById(pkt.extraData());
                if (!state.isAir()) {
                    BlockParticleOption opt = new BlockParticleOption(ParticleTypes.BLOCK, state);
                    int count = pkt.scale() > 1.0F ? 14 : 6;
                    for (int i = 0; i < count; i++) {
                        level.addParticle(opt,
                                x + (rng.nextDouble() - 0.5) * 0.6,
                                y + (rng.nextDouble() - 0.5) * 0.6,
                                z + (rng.nextDouble() - 0.5) * 0.6,
                                (rng.nextDouble() - 0.5) * 0.25,
                                rng.nextDouble() * 0.2,
                                (rng.nextDouble() - 0.5) * 0.25);
                    }
                }
                if (pkt.scale() > 1.0F) {
                    level.addParticle(ParticleTypes.EXPLOSION, x, y, z, 0, 0, 0);
                    for (int i = 0; i < 8; i++) {
                        level.addParticle(ParticleTypes.FLAME,
                                x + (rng.nextDouble() - 0.5) * 1.6,
                                y + (rng.nextDouble() - 0.5) * 1.6,
                                z + (rng.nextDouble() - 0.5) * 1.6,
                                (rng.nextDouble() - 0.5) * 0.18,
                                rng.nextDouble() * 0.15,
                                (rng.nextDouble() - 0.5) * 0.18);
                    }
                }
            }
            case ArenaEffectPacket.GIANT_TNT_BLAST -> {
                level.addParticle(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 0, 0, 0);
                float scale = Math.max(1.0F, pkt.scale());
                int ringPoints = (int) (24 * scale);
                for (int i = 0; i < ringPoints; i++) {
                    double ang = (Math.PI * 2.0 * i) / ringPoints;
                    double speed = 0.28 * scale;
                    level.addParticle(ParticleTypes.FLAME,
                            x, y + 0.3, z,
                            Math.cos(ang) * speed, 0.12 + rng.nextDouble() * 0.2, Math.sin(ang) * speed);
                    level.addParticle(ParticleTypes.LARGE_SMOKE,
                            x, y + 0.5, z,
                            Math.cos(ang) * speed * 0.7, 0.18 + rng.nextDouble() * 0.25, Math.sin(ang) * speed * 0.7);
                }
            }
            case ArenaEffectPacket.FIREWORK_THRUST -> {
                for (int i = 0; i < 10; i++) {
                    level.addParticle(ParticleTypes.FIREWORK,
                            x + (rng.nextDouble() - 0.5) * 0.4,
                            y,
                            z + (rng.nextDouble() - 0.5) * 0.4,
                            (rng.nextDouble() - 0.5) * 0.12, -0.25 - rng.nextDouble() * 0.15, (rng.nextDouble() - 0.5) * 0.12);
                }
                level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, -0.1, 0);
            }
            case ArenaEffectPacket.TOTEM_SAVE -> {
                for (int i = 0; i < 45; i++) {
                    level.addParticle(ParticleTypes.TOTEM_OF_UNDYING,
                            x + (rng.nextDouble() - 0.5) * 1.4,
                            y + rng.nextDouble() * 1.8,
                            z + (rng.nextDouble() - 0.5) * 1.4,
                            (rng.nextDouble() - 0.5) * 0.45,
                            rng.nextDouble() * 0.45,
                            (rng.nextDouble() - 0.5) * 0.45);
                }
            }
            case ArenaEffectPacket.AIRDROP_LAND -> {
                for (int i = 0; i < 20; i++) {
                    double ang = (Math.PI * 2.0 * i) / 20.0;
                    level.addParticle(ParticleTypes.END_ROD,
                            x + Math.cos(ang) * 0.7, y + 0.3, z + Math.sin(ang) * 0.7,
                            Math.cos(ang) * 0.12, 0.05, Math.sin(ang) * 0.12);
                }
            }
            case ArenaEffectPacket.COYOTE_JUMP -> {
                for (int i = 0; i < 10; i++) {
                    double ang = (Math.PI * 2.0 * i) / 10.0;
                    double px = x + Math.cos(ang) * 0.35;
                    double pz = z + Math.sin(ang) * 0.35;
                    level.addParticle((i & 1) == 0 ? ParticleTypes.SNOWFLAKE : ParticleTypes.CLOUD,
                            px, y, pz,
                            Math.cos(ang) * 0.11, 0.03, Math.sin(ang) * 0.11);
                }
            }
            default -> {
            }
        }
    }
}
