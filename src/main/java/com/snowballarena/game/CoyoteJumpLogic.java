package com.snowballarena.game;

/**
 * Pure deterministic Coyote Jump ("土狼跳") state machine.
 * Grants a short grace window to execute one grounded-strength jump right after
 * footing vanishes underneath or behind a player, without enabling double-jumping.
 */
public final class CoyoteJumpLogic {
    public static final int COYOTE_WINDOW_TICKS = 5;
    public static final int COYOTE_COOLDOWN_TICKS = 10;
    public static final double MAX_ARM_VY = 0.08;
    public static final double MIN_TRIGGER_VY = -0.50;

    private boolean wasOnGround = false;
    private int coyoteTicksRemaining = 0;
    private int cooldownTicksRemaining = 0;

    public void reset() {
        wasOnGround = false;
        coyoteTicksRemaining = 0;
        cooldownTicksRemaining = 0;
    }

    public int getCoyoteTicksRemaining() {
        return coyoteTicksRemaining;
    }

    public int getCooldownTicksRemaining() {
        return cooldownTicksRemaining;
    }

    /**
     * Advances the Coyote Jump timer for one client tick.
     *
     * @return {@code true} on the single tick when a coyote jump should fire.
     */
    public boolean tick(boolean active, boolean onGround, double vy, boolean jumpPressed, boolean ineligibleAirState) {
        if (cooldownTicksRemaining > 0) {
            cooldownTicksRemaining--;
        }
        if (!active) {
            wasOnGround = onGround;
            coyoteTicksRemaining = 0;
            return false;
        }
        if (onGround) {
            wasOnGround = true;
            coyoteTicksRemaining = 0;
            return false;
        }
        if (wasOnGround) {
            wasOnGround = false;
            coyoteTicksRemaining = (!ineligibleAirState && vy <= MAX_ARM_VY) ? COYOTE_WINDOW_TICKS : 0;
        }
        if (ineligibleAirState || coyoteTicksRemaining <= 0) {
            coyoteTicksRemaining = 0;
            return false;
        }
        if (jumpPressed && cooldownTicksRemaining <= 0 && vy <= MAX_ARM_VY && vy >= MIN_TRIGGER_VY) {
            coyoteTicksRemaining = 0;
            cooldownTicksRemaining = COYOTE_COOLDOWN_TICKS;
            return true;
        }
        coyoteTicksRemaining--;
        return false;
    }
}
