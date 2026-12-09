package com.snowballarena.network;

import com.snowballarena.item.InfiniteSnowballItem;
import com.snowballarena.registry.ModItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Sent from client on rapid fire (chargeTicks=0) or when releasing a charged right-click hold
 * while Charge Avalanche buff is active (chargeTicks in 0..40).
 */
public record FireSnowballPacket(int chargeTicks) {
    public FireSnowballPacket() {
        this(0);
    }

    public static void encode(FireSnowballPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.chargeTicks);
    }

    public static FireSnowballPacket decode(FriendlyByteBuf buf) {
        return new FireSnowballPacket(buf.readVarInt());
    }

    public static void handle(FireSnowballPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender != null) {
            ItemStack main = sender.getMainHandItem();
            ItemStack off = sender.getOffhandItem();
            if (main.is(ModItems.INFINITE_SNOWBALL.get()) || off.is(ModItems.INFINITE_SNOWBALL.get())) {
                InfiniteSnowballItem.tryFireVolley(sender.level(), sender, msg.chargeTicks());
            }
        }
        ctx.setPacketHandled(true);
    }
}
