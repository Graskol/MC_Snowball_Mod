package com.snowballarena.game;

import java.util.Random;

/**
 * Pure deterministic ballistic kernel shared between server collision simulation
 * and client batch rendering. Given identical inputs + seed, both sides reconstruct
 * bit-identical pellet velocities and paths without spawning vanilla Entity instances.
 */
public final class SnowballBallistics {
    public static final double DRAG = 0.99;
    public static final int MAX_LIFETIME_TICKS = 80;
    public static final double GOLDEN_ANGLE = 2.399963229728653;

    @FunctionalInterface
    public interface PelletConsumer {
        void accept(double vx, double vy, double vz);
    }

    private SnowballBallistics() {
    }

    public static void generateVolley(
            float basePitch,
            float baseYaw,
            float speed,
            float inaccuracy,
            float extraSpread,
            int pellets,
            float inheritVx,
            float inheritVy,
            float inheritVz,
            long seed,
            PelletConsumer consumer
    ) {
        if (pellets <= 0) {
            return;
        }
        Random rng = new Random(seed);

        for (int i = 0; i < pellets; i++) {
            double pitchDeg = basePitch;
            double yawDeg = baseYaw;
            double speedScale = 1.0;
            double pelletInacc = inaccuracy;

            if (i > 0) {
                if (pellets > 6) {
                    // Golden-angle phyllotaxis disk so up to 125 pellets fill the widened cone uniformly
                    double radius = Math.sqrt(i / (double) (pellets - 1)) * (5.0 + extraSpread);
                    double theta = i * GOLDEN_ANGLE + (rng.nextDouble() - 0.5) * 0.22;
                    yawDeg += Math.cos(theta) * radius;
                    pitchDeg += Math.sin(theta) * radius * 0.85;
                    speedScale = 0.90 + rng.nextFloat() * 0.16;
                    pelletInacc = inaccuracy + 0.6;
                } else {
                    double angle = (Math.PI * 2.0 * (i - 1)) / Math.max(1, pellets - 1)
                            + (rng.nextDouble() - 0.5) * 0.45;
                    double ringSpread = 3.2 + extraSpread + rng.nextFloat() * 1.8;
                    yawDeg += Math.cos(angle) * ringSpread;
                    pitchDeg += Math.sin(angle) * ringSpread * 0.85;
                    speedScale = 0.94 + rng.nextFloat() * 0.10;
                    pelletInacc = inaccuracy + 0.9;
                }
            }

            double yawRad = Math.toRadians(yawDeg);
            double pitchRad = Math.toRadians(pitchDeg);
            double dx = -Math.sin(yawRad) * Math.cos(pitchRad);
            double dy = -Math.sin(pitchRad);
            double dz = Math.cos(yawRad) * Math.cos(pitchRad);

            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len > 1.0e-6) {
                dx /= len;
                dy /= len;
                dz /= len;
            }

            double jitterScale = 0.0075 * pelletInacc;
            dx += rng.nextGaussian() * jitterScale;
            dy += rng.nextGaussian() * jitterScale;
            dz += rng.nextGaussian() * jitterScale;

            double v = speed * speedScale;
            consumer.accept(dx * v + inheritVx, dy * v + inheritVy, dz * v + inheritVz);
        }
    }
}
