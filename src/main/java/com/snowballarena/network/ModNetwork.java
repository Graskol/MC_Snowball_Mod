package com.snowballarena.network;

import com.snowballarena.SnowballArenaMod;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class ModNetwork {
    private static final int PROTOCOL_VERSION = 5;

    public static final SimpleChannel CHANNEL = ChannelBuilder
            .named(new ResourceLocation(SnowballArenaMod.MODID, "main"))
            .networkProtocolVersion(PROTOCOL_VERSION)
            .acceptedVersions(Channel.VersionTest.exact(PROTOCOL_VERSION))
            .simpleChannel();

    private static boolean registered = false;

    private ModNetwork() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;

        CHANNEL.messageBuilder(SyncPlayerStatePacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncPlayerStatePacket::encode)
                .decoder(SyncPlayerStatePacket::decode)
                .consumerMainThread(SyncPlayerStatePacket::handle)
                .add();

        CHANNEL.messageBuilder(ArenaEffectPacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ArenaEffectPacket::encode)
                .decoder(ArenaEffectPacket::decode)
                .consumerMainThread(ArenaEffectPacket::handle)
                .add();

        CHANNEL.messageBuilder(LobbyCheckpointPacket.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder(LobbyCheckpointPacket::encode)
                .decoder(LobbyCheckpointPacket::decode)
                .consumerMainThread(LobbyCheckpointPacket::handle)
                .add();

        CHANNEL.messageBuilder(FireSnowballPacket.class, 3, NetworkDirection.PLAY_TO_SERVER)
                .encoder(FireSnowballPacket::encode)
                .decoder(FireSnowballPacket::decode)
                .consumerMainThread(FireSnowballPacket::handle)
                .add();

        CHANNEL.messageBuilder(DetonateTntPacket.class, 4, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DetonateTntPacket::encode)
                .decoder(DetonateTntPacket::decode)
                .consumerMainThread(DetonateTntPacket::handle)
                .add();

        CHANNEL.messageBuilder(SnowballVolleyPacket.class, 5, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SnowballVolleyPacket::encode)
                .decoder(SnowballVolleyPacket::decode)
                .consumerMainThread(SnowballVolleyPacket::handle)
                .add();

        CHANNEL.messageBuilder(CoyoteJumpPacket.class, 6, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CoyoteJumpPacket::encode)
                .decoder(CoyoteJumpPacket::decode)
                .consumerMainThread(CoyoteJumpPacket::handle)
                .add();
    }

    public static void sendToServer(Object msg) {
        CHANNEL.send(msg, PacketDistributor.SERVER.noArg());
    }

    public static void sendToPlayer(ServerPlayer player, Object msg) {
        if (player == null || player.hasDisconnected() || player.connection == null) {
            return;
        }
        CHANNEL.send(msg, PacketDistributor.PLAYER.with(player));
    }

    public static void sendToDimension(ServerLevel level, Object msg) {
        if (level == null) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            sendToPlayer(player, msg);
        }
    }

    public static void sendToDimension(ResourceKey<Level> dimension, Object msg) {
        if (dimension == null) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            sendToDimension(server.getLevel(dimension), msg);
        }
    }

    public static void sendToAll(Object msg) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendToPlayer(player, msg);
        }
    }
}
