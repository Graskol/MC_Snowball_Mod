package com.snowballarena.network;

import com.snowballarena.client.ClientArenaState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

public record SyncPlayerStatePacket(
        int phaseOrdinal,
        String mapName,
        int alivePlayers,
        int totalPlayers,
        int elapsedSeconds,
        int remainingBlocksPercent,
        int countdownSeconds,
        int explosiveRemainingTicks,
        boolean hasTotem,
        String victoryWinnerName,
        int victoryTicksLeft,
        boolean soloPractice,
        int chargeVolleyRemainingTicks,
        int elytraRemainingTicks,
        boolean hasFlyingTnt,
        int explosiveMaxTicks,
        int chargeVolleyMaxTicks,
        int elytraMaxTicks
) {
    private static String clampUtf(String s, int maxLen) {
        if (s == null) {
            return "";
        }
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }

    public static void encode(SyncPlayerStatePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.phaseOrdinal);
        buf.writeUtf(clampUtf(msg.mapName, 64), 64);
        buf.writeVarInt(msg.alivePlayers);
        buf.writeVarInt(msg.totalPlayers);
        buf.writeVarInt(msg.elapsedSeconds);
        buf.writeVarInt(msg.remainingBlocksPercent);
        buf.writeVarInt(msg.countdownSeconds);
        buf.writeVarInt(msg.explosiveRemainingTicks);
        buf.writeBoolean(msg.hasTotem);
        buf.writeUtf(clampUtf(msg.victoryWinnerName, 64), 64);
        buf.writeVarInt(msg.victoryTicksLeft);
        buf.writeBoolean(msg.soloPractice);
        buf.writeVarInt(msg.chargeVolleyRemainingTicks);
        buf.writeVarInt(msg.elytraRemainingTicks);
        buf.writeBoolean(msg.hasFlyingTnt);
        buf.writeVarInt(msg.explosiveMaxTicks);
        buf.writeVarInt(msg.chargeVolleyMaxTicks);
        buf.writeVarInt(msg.elytraMaxTicks);
    }

    public static SyncPlayerStatePacket decode(FriendlyByteBuf buf) {
        return new SyncPlayerStatePacket(
                buf.readVarInt(),
                buf.readUtf(64),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readUtf(64),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt()
        );
    }

    public static void handle(SyncPlayerStatePacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientArenaState.apply(msg));
        ctx.setPacketHandled(true);
    }
}
