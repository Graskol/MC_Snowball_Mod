package com.snowballarena.network;

import com.snowballarena.client.ClientEffectHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

public record ArenaEffectPacket(
        byte effectType,
        double x,
        double y,
        double z,
        float scale,
        int extraData
) {
    public static final byte SNOWBALL_SHATTER = 0;
    public static final byte GIANT_TNT_BLAST = 1;
    public static final byte FIREWORK_THRUST = 2;
    public static final byte TOTEM_SAVE = 3;
    public static final byte AIRDROP_LAND = 4;
    public static final byte COYOTE_JUMP = 5;

    public static void encode(ArenaEffectPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.effectType);
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeFloat(msg.scale);
        buf.writeVarInt(msg.extraData);
    }

    public static ArenaEffectPacket decode(FriendlyByteBuf buf) {
        return new ArenaEffectPacket(
                buf.readByte(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readFloat(),
                buf.readVarInt()
        );
    }

    public static void handle(ArenaEffectPacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientEffectHandler.handle(msg));
        ctx.setPacketHandled(true);
    }
}
