package com.snowballarena.game;

import net.minecraft.core.BlockPos;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Tracks a single player's active match status, power-up timers,
 * dynamic duration bar maxima, sabotage attribution, and match telemetry.
 */
public class ArenaPlayerState {
    private boolean alive = true;
    private int blocksBroken = 0;
    private int explosiveTicks = 0;
    private int explosiveMaxTicks = 300;
    private int fireworkTicks = 0;
    private int chargeVolleyTicks = 0;
    private int chargeVolleyMaxTicks = 400;
    private int elytraTicks = 0;
    private int elytraMaxTicks = 400;
    private boolean elytraJustEnded = false;
    private int eliminationOrder = -1;
    private int eliminatedTick = -1;

    // Sabotage / Under-foot trap attribution & match telemetry
    @Nullable
    private BlockPos lastStoodPos = null;
    private int lastStoodTick = -1000;
    private int lastCoyoteJumpTick = -100;
    @Nullable
    private UUID lastSaboteurUuid = null;
    @Nullable
    private String lastSaboteurName = null;
    private String lastSabotageMethod = "";
    private int lastSabotageTick = -1000;
    private int eliminations = 0;
    private long lastHitFeedbackTick = -100L;
    private long lastAvalancheCalloutTick = -200L;

    private double fireworkStartY = 0.0;
    private double fireworkPeakY = 0.0;
    private boolean trackingFireworkFlight = false;
    private double maxFireworkClimb = 0.0;
    private double tntStartY = 0.0;
    private double tntPeakY = 0.0;
    private boolean trackingSelfTntFlight = false;
    private double maxAltitudeY = 100.0;
    private int totemSaves = 0;
    private int nextBrokenMilestone = 100;
    private boolean dippedNearVoid = false;

    public void resetForMatch(boolean alive) {
        this.alive = alive;
        this.blocksBroken = 0;
        this.explosiveTicks = 0;
        this.explosiveMaxTicks = 300;
        this.fireworkTicks = 0;
        this.chargeVolleyTicks = 0;
        this.chargeVolleyMaxTicks = 400;
        this.elytraTicks = 0;
        this.elytraMaxTicks = 400;
        this.elytraJustEnded = false;
        this.eliminationOrder = -1;
        this.eliminatedTick = -1;

        this.lastStoodPos = null;
        this.lastStoodTick = -1000;
        this.lastCoyoteJumpTick = -100;
        this.lastSaboteurUuid = null;
        this.lastSaboteurName = null;
        this.lastSabotageMethod = "";
        this.lastSabotageTick = -1000;
        this.eliminations = 0;
        this.lastHitFeedbackTick = -100L;
        this.lastAvalancheCalloutTick = -200L;

        this.fireworkStartY = 0.0;
        this.fireworkPeakY = 0.0;
        this.trackingFireworkFlight = false;
        this.maxFireworkClimb = 0.0;
        this.tntStartY = 0.0;
        this.tntPeakY = 0.0;
        this.trackingSelfTntFlight = false;
        this.maxAltitudeY = 100.0;
        this.totemSaves = 0;
        this.nextBrokenMilestone = 100;
        this.dippedNearVoid = false;
    }

    public boolean isAlive() {
        return alive;
    }

    public void markEliminated(int order, int matchTick) {
        this.alive = false;
        this.eliminationOrder = order;
        this.eliminatedTick = matchTick;
        this.explosiveTicks = 0;
        this.fireworkTicks = 0;
        this.chargeVolleyTicks = 0;
        this.chargeVolleyMaxTicks = 400;
        this.elytraTicks = 0;
        this.elytraJustEnded = false;
        this.trackingFireworkFlight = false;
        this.trackingSelfTntFlight = false;
    }

    public int getEliminationOrder() {
        return eliminationOrder;
    }

    public int getEliminatedTick() {
        return eliminatedTick;
    }

    public void addBlocksBroken(int delta) {
        this.blocksBroken += delta;
    }

    public int getBlocksBroken() {
        return blocksBroken;
    }

    public int getExplosiveTicks() {
        return explosiveTicks;
    }

    public int getExplosiveMaxTicks() {
        return explosiveMaxTicks;
    }

    public void addExplosiveTicks(int ticks) {
        this.explosiveTicks += ticks;
        this.explosiveMaxTicks = Math.max(this.explosiveTicks, this.explosiveMaxTicks);
    }

    public boolean isExplosiveActive() {
        return explosiveTicks > 0;
    }

    public int getFireworkTicks() {
        return fireworkTicks;
    }

    public void startFireworkThrust(int ticks) {
        this.fireworkTicks = Math.max(this.fireworkTicks, ticks);
    }

    public int getChargeVolleyTicks() {
        return chargeVolleyTicks;
    }

    public int getChargeVolleyMaxTicks() {
        return chargeVolleyMaxTicks;
    }

    public void addChargeVolleyTicks(int ticks) {
        this.chargeVolleyTicks += ticks;
        this.chargeVolleyMaxTicks = Math.max(this.chargeVolleyTicks, this.chargeVolleyMaxTicks);
    }

    public boolean isChargeVolleyActive() {
        return chargeVolleyTicks > 0;
    }

    public int getElytraTicks() {
        return elytraTicks;
    }

    public int getElytraMaxTicks() {
        return elytraMaxTicks;
    }

    public void addElytraTicks(int ticks) {
        this.elytraTicks += ticks;
        this.elytraMaxTicks = Math.max(this.elytraTicks, this.elytraMaxTicks);
    }

    public boolean isElytraActive() {
        return elytraTicks > 0;
    }

    public boolean consumeElytraJustEnded() {
        boolean res = this.elytraJustEnded;
        this.elytraJustEnded = false;
        return res;
    }

    // --- Sabotage Attribution Helpers ---

    public void updateLastStood(BlockPos pos, int matchTick) {
        this.lastStoodPos = pos.immutable();
        this.lastStoodTick = matchTick;
    }

    @Nullable
    public BlockPos getLastStoodPos() {
        return lastStoodPos;
    }

    public int getLastStoodTick() {
        return lastStoodTick;
    }

    public boolean canUseCoyoteJump(int matchTick, int cooldownTicks, int maxAirTicks) {
        return alive
                && (matchTick - lastCoyoteJumpTick) >= cooldownTicks
                && lastStoodTick >= 0
                && (matchTick - lastStoodTick) <= maxAirTicks;
    }

    public void recordCoyoteJump(int matchTick) {
        this.lastCoyoteJumpTick = matchTick;
    }

    public void recordSabotage(UUID attackerUuid, String attackerName, String method, int matchTick) {
        this.lastSaboteurUuid = attackerUuid;
        this.lastSaboteurName = attackerName;
        this.lastSabotageMethod = method != null ? method : "";
        this.lastSabotageTick = matchTick;
    }

    public boolean hasRecentSaboteur(int matchTick, int windowTicks) {
        return lastSaboteurUuid != null
                && lastSaboteurName != null
                && lastSabotageTick >= 0
                && (matchTick - lastSabotageTick) <= windowTicks;
    }

    @Nullable
    public UUID getLastSaboteurUuid() {
        return lastSaboteurUuid;
    }

    @Nullable
    public String getLastSaboteurName() {
        return lastSaboteurName;
    }

    public String getLastSabotageMethod() {
        return lastSabotageMethod;
    }

    public void incrementEliminations() {
        this.eliminations++;
    }

    public int getEliminations() {
        return eliminations;
    }

    public boolean canSendHitFeedback(long serverTick, long cooldownTicks) {
        if (serverTick - lastHitFeedbackTick >= cooldownTicks) {
            lastHitFeedbackTick = serverTick;
            return true;
        }
        return false;
    }

    public boolean canSendAvalancheCallout(long serverTick, long cooldownTicks) {
        if (serverTick - lastAvalancheCalloutTick >= cooldownTicks) {
            lastAvalancheCalloutTick = serverTick;
            return true;
        }
        return false;
    }

    // --- Match Telemetry Getters & Helpers ---

    public void beginFireworkLaunch(double startY) {
        if (!trackingFireworkFlight) {
            trackingFireworkFlight = true;
            fireworkStartY = startY;
            fireworkPeakY = startY;
        }
    }

    public void updateFireworkPeak(double curY) {
        if (trackingFireworkFlight && curY > fireworkPeakY) {
            fireworkPeakY = curY;
        }
    }

    public boolean isTrackingFireworkFlight() {
        return trackingFireworkFlight;
    }

    public double finishFireworkLaunch() {
        trackingFireworkFlight = false;
        double climb = Math.max(0.0, fireworkPeakY - fireworkStartY);
        if (climb > maxFireworkClimb) {
            maxFireworkClimb = climb;
        }
        return climb;
    }

    public double getMaxFireworkClimb() {
        return maxFireworkClimb;
    }

    public void beginSelfTntLaunch(double startY) {
        trackingSelfTntFlight = true;
        tntStartY = startY;
        tntPeakY = startY;
    }

    public boolean isTrackingSelfTntFlight() {
        return trackingSelfTntFlight;
    }

    public void updateSelfTntPeak(double curY) {
        if (trackingSelfTntFlight && curY > tntPeakY) {
            tntPeakY = curY;
        }
    }

    public double finishSelfTntLaunch() {
        trackingSelfTntFlight = false;
        return Math.max(0.0, tntPeakY - tntStartY);
    }

    public void recordAltitude(double y) {
        if (y > maxAltitudeY) {
            maxAltitudeY = y;
        }
    }

    public double getMaxAltitudeY() {
        return maxAltitudeY;
    }

    public int incrementTotemSaves() {
        return ++totemSaves;
    }

    public int getTotemSaves() {
        return totemSaves;
    }

    public int getNextBrokenMilestone() {
        return nextBrokenMilestone;
    }

    public void advanceBrokenMilestone() {
        if (nextBrokenMilestone == 100) nextBrokenMilestone = 300;
        else if (nextBrokenMilestone == 300) nextBrokenMilestone = 600;
        else nextBrokenMilestone += 400;
    }

    public boolean isDippedNearVoid() {
        return dippedNearVoid;
    }

    public void setDippedNearVoid(boolean dipped) {
        this.dippedNearVoid = dipped;
    }

    /**
     * Advances active power-up timers by 1 tick.
     */
    public void tick() {
        if (explosiveTicks > 0) {
            explosiveTicks--;
            if (explosiveTicks == 0) explosiveMaxTicks = 300;
        }
        if (fireworkTicks > 0) {
            fireworkTicks--;
        }
        if (chargeVolleyTicks > 0) {
            chargeVolleyTicks--;
            if (chargeVolleyTicks == 0) chargeVolleyMaxTicks = 400;
        }
        if (elytraTicks > 0) {
            elytraTicks--;
            if (elytraTicks == 0) {
                elytraJustEnded = true;
                elytraMaxTicks = 400;
            }
        }
    }
}
