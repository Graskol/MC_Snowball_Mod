package com.snowballarena.client;

import com.snowballarena.network.SyncPlayerStatePacket;

/**
 * Client-side synced snapshot of the active arena match and local player's buffs.
 */
public final class ClientArenaState {
    private static int phaseOrdinal = 0; // 0=LOBBY, 1=COUNTDOWN, 2=RUNNING, 3=CELEBRATING
    private static String mapName = "";
    private static int alivePlayers = 0;
    private static int totalPlayers = 0;
    private static int elapsedSeconds = 0;
    private static int remainingBlocksPercent = 100;
    private static int countdownSeconds = 0;
    private static int explosiveRemainingTicks = 0;
    private static boolean hasTotem = false;
    private static String victoryWinnerName = "";
    private static int victoryTicksLeft = 0;
    private static boolean soloPractice = false;
    private static int chargeVolleyRemainingTicks = 0;
    private static int elytraRemainingTicks = 0;
    private static boolean hasFlyingTnt = false;
    private static int explosiveMaxTicks = 300;
    private static int chargeVolleyMaxTicks = 400;
    private static int elytraMaxTicks = 400;
    private static int clientStateVersion = 0;

    private ClientArenaState() {
    }

    public static void reset() {
        phaseOrdinal = 0;
        mapName = "";
        alivePlayers = 0;
        totalPlayers = 0;
        elapsedSeconds = 0;
        remainingBlocksPercent = 100;
        countdownSeconds = 0;
        explosiveRemainingTicks = 0;
        hasTotem = false;
        victoryWinnerName = "";
        victoryTicksLeft = 0;
        soloPractice = false;
        chargeVolleyRemainingTicks = 0;
        elytraRemainingTicks = 0;
        hasFlyingTnt = false;
        explosiveMaxTicks = 300;
        chargeVolleyMaxTicks = 400;
        elytraMaxTicks = 400;
        clientStateVersion++;
    }

    public static void apply(SyncPlayerStatePacket pkt) {
        phaseOrdinal = pkt.phaseOrdinal();
        mapName = pkt.mapName();
        alivePlayers = pkt.alivePlayers();
        totalPlayers = pkt.totalPlayers();
        elapsedSeconds = pkt.elapsedSeconds();
        remainingBlocksPercent = pkt.remainingBlocksPercent();
        countdownSeconds = pkt.countdownSeconds();
        explosiveRemainingTicks = pkt.explosiveRemainingTicks();
        hasTotem = pkt.hasTotem();
        victoryWinnerName = pkt.victoryWinnerName();
        victoryTicksLeft = pkt.victoryTicksLeft();
        soloPractice = pkt.soloPractice();
        chargeVolleyRemainingTicks = pkt.chargeVolleyRemainingTicks();
        elytraRemainingTicks = pkt.elytraRemainingTicks();
        hasFlyingTnt = pkt.hasFlyingTnt();
        explosiveMaxTicks = Math.max(1, pkt.explosiveMaxTicks());
        chargeVolleyMaxTicks = Math.max(1, pkt.chargeVolleyMaxTicks());
        elytraMaxTicks = Math.max(1, pkt.elytraMaxTicks());
        clientStateVersion++;
    }

    /**
     * Smoothly ticks client-side HUD countdown timers between server sync packets (called once per client tick).
     */
    public static void clientTick() {
        if (phaseOrdinal != 2) {
            return;
        }
        clientStateVersion++;
        if (explosiveRemainingTicks > 0) explosiveRemainingTicks--;
        if (chargeVolleyRemainingTicks > 0) chargeVolleyRemainingTicks--;
        if (elytraRemainingTicks > 0) elytraRemainingTicks--;
    }

    public static int getPhaseOrdinal() {
        return phaseOrdinal;
    }

    public static String getMapName() {
        return mapName;
    }

    public static int getAlivePlayers() {
        return alivePlayers;
    }

    public static int getTotalPlayers() {
        return totalPlayers;
    }

    public static int getElapsedSeconds() {
        return elapsedSeconds;
    }

    public static int getRemainingBlocksPercent() {
        return remainingBlocksPercent;
    }

    public static int getCountdownSeconds() {
        return countdownSeconds;
    }

    public static int getExplosiveRemainingTicks() {
        return explosiveRemainingTicks;
    }

    public static boolean isExplosiveActive() {
        return explosiveRemainingTicks > 0;
    }

    public static boolean isHasTotem() {
        return hasTotem;
    }

    public static String getVictoryWinnerName() {
        return victoryWinnerName;
    }

    public static int getVictoryTicksLeft() {
        return victoryTicksLeft;
    }

    public static boolean isSoloPractice() {
        return soloPractice;
    }

    public static int getChargeVolleyRemainingTicks() {
        return chargeVolleyRemainingTicks;
    }

    public static boolean isChargeVolleyActive() {
        return phaseOrdinal == 2 && chargeVolleyRemainingTicks > 0;
    }

    public static int getElytraRemainingTicks() {
        return elytraRemainingTicks;
    }

    public static boolean hasFlyingTnt() {
        return hasFlyingTnt;
    }

    public static int getExplosiveMaxTicks() {
        return explosiveMaxTicks;
    }

    public static int getChargeVolleyMaxTicks() {
        return chargeVolleyMaxTicks;
    }

    public static int getElytraMaxTicks() {
        return elytraMaxTicks;
    }

    public static int getClientStateVersion() {
        return clientStateVersion;
    }
}
