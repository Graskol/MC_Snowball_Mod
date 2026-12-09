package com.snowballarena.network;

import com.snowballarena.game.ArenaGameManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Sent from client when player presses the Lobby Parkour Checkpoint key (default: R).
 */
public record LobbyCheckpointPacket() {
    public static void encode(LobbyCheckpointPacket msg, FriendlyByteBuf buf) {
    }

    public static LobbyCheckpointPacket decode(FriendlyByteBuf buf) {
        return new LobbyCheckpointPacket();
    }

    public static void handle(LobbyCheckpointPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender != null) {
            ArenaGameManager.get(sender.server).teleportToLobbyCheckpoint(sender);
        }
        ctx.setPacketHandled(true);
    }
}
