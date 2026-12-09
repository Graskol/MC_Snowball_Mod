package com.snowballarena.network;

import com.snowballarena.game.ArenaGameManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Sent from client when a player triggers a local Coyote Jump right after floor collapse.
 */
public record CoyoteJumpPacket() {
    public static void encode(CoyoteJumpPacket msg, FriendlyByteBuf buf) {
    }

    public static CoyoteJumpPacket decode(FriendlyByteBuf buf) {
        return new CoyoteJumpPacket();
    }

    public static void handle(CoyoteJumpPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender != null) {
            ArenaGameManager.get(sender.server).handleCoyoteJump(sender);
        }
        ctx.setPacketHandled(true);
    }
}
