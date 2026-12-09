package com.snowballarena.game;

/**
 * Runtime tunable match configuration (adjustable via /sb config).
 */
public final class ArenaConfig {
    /** Throws per second (default 10/sec -> 2 ticks cooldown). */
    public int fireRatePerSecond = 10;

    /** Number of snowballs fired per volley in a shotgun spread. */
    public int snowballPelletCount = 3;

    /** Snowball launch speed so players can still reach opposite ends with ballistic skill. */
    public float snowballSpeed = 2.35F;

    /** Vanilla-like snowball gravity (0.03F) so long throws require aiming arc mastery. */
    public float snowballGravity = 0.03F;

    /** Snowball inaccuracy (base spread for center shot). */
    public float snowballInaccuracy = 0.6F;

    /** Duration (ticks) of smooth upward firework rocket thrust. */
    public int fireworkThrustTicks = 22;

    /** Upward velocity target during firework rocket thrust. */
    public double fireworkThrustVy = 1.25;

    /** Horizontal thrust speed along the player's facing direction when using Mystery Firework. */
    public double fireworkHorizontalSpeed = 0.72;

    /** Whether solo start runs in practice mode (respawn on fall instead of instant win). */
    public boolean allowSoloPractice = true;

    /** Initial 3-minute air-drop multiplier per player (parkour-first balance). */
    public double airDropMultiplier = 1.8;

    /** Minimum scheduled air-drops during the first 3 minutes. */
    public int minAirDropsFirstThreeMinutes = 5;

    /** Overtime periodic air-drop interval after 3 minutes (480 ticks = 24s). */
    public int overtimeAirDropIntervalTicks = 480;

    /** First silent item grant delay (600 ticks = 30s -> 1 random item). */
    public int initialSupplyDelayTicks = 600;

    /** Added interval after each grant (+200 ticks = +10s) once remaining map blocks reach <= supplySlowdownThresholdPercent. */
    public int supplyIntervalIncrementTicks = 200;

    /** Remaining map percentage threshold at or below which periodic supply interval starts slowing down. */
    public int supplySlowdownThresholdPercent = 60;

    /** Initial map block integrity percentage (35..100; default 100 = full pristine map). */
    public int initialMapIntegrityPercent = 100;

    public int getSnowballCooldownTicks() {
        int rate = Math.max(1, Math.min(20, fireRatePerSecond));
        return Math.max(1, 20 / rate);
    }

    public int calculateInitialAirDropCount(int playerCount) {
        if (playerCount <= 0) {
            return 0;
        }
        return Math.max(minAirDropsFirstThreeMinutes, (int) Math.ceil(playerCount * airDropMultiplier));
    }

    /**
     * Computes the next periodic supply interval (ticks) after a grant occurs at the given remaining map percent.
     * Stays steady at 30s while remainingBlocksPercent > supplySlowdownThresholdPercent (60%),
     * and slows down by +supplyIntervalIncrementTicks (+10s) per grant once <= 60%.
     */
    public int calculateNextSupplyIntervalTicks(int currentIntervalTicks, int remainingBlocksPercent) {
        if (remainingBlocksPercent <= supplySlowdownThresholdPercent) {
            return currentIntervalTicks + supplyIntervalIncrementTicks;
        }
        return currentIntervalTicks;
    }

    /**
     * Computes matchTick of the n-th periodic item grant when below threshold (1-indexed: 1->600, 2->1400, 3->2400, 4->3600).
     */
    public int getNthSupplyTick(int grantIndex) {
        if (grantIndex <= 0) {
            return initialSupplyDelayTicks;
        }
        int total = 0;
        int interval = initialSupplyDelayTicks;
        for (int i = 0; i < grantIndex; i++) {
            total += interval;
            interval += supplyIntervalIncrementTicks;
        }
        return total;
    }
}
