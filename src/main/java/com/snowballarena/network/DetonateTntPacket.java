package com.snowballarena.network;

import com.snowballarena.game.ArenaGameManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Sent from client on right-click press to remotely detonate the player's in-flight TNT mid-air.
 */
public record DetonateTntPacket() {
    public static void encode(DetonateTntPacket msg, FriendlyByteBuf buf) {
    }

    public static DetonateTntPacket decode(FriendlyByteBuf buf) {
        return new DetonateTntPacket();
    }

    public static void handle(DetonateTntPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender != null) {
            ArenaGameManager.get(sender.server).tryRemoteDetonateTnt(sender);
        }
        ctx.setPacketHandled(true);
    }
}
