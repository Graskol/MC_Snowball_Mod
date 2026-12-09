package com.snowballarena.network;

import com.snowballarena.client.ClientVolleyPool;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/**
 * Broadcasts an entire 5..125 snowball volley in a single compact ~55-byte packet
 * instead of spawning 125 vanilla entities with 375+ entity sync packets.
 */
public record SnowballVolleyPacket(
        double originX,
        double originY,
        double originZ,
        float pitch,
        float yaw,
        float speed,
        float gravity,
        float inaccuracy,
        float extraSpread,
        float inheritVx,
        float inheritVy,
        float inheritVz,
        short pelletCount,
        long seed,
        byte flags
) {
    public static final byte FLAG_EXPLOSIVE = 1;
    public static final byte FLAG_CHARGED = 2;

    public static void encode(SnowballVolleyPacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.originX);
        buf.writeDouble(msg.originY);
        buf.writeDouble(msg.originZ);
        buf.writeFloat(msg.pitch);
        buf.writeFloat(msg.yaw);
        buf.writeFloat(msg.speed);
        buf.writeFloat(msg.gravity);
        buf.writeFloat(msg.inaccuracy);
        buf.writeFloat(msg.extraSpread);
        buf.writeFloat(msg.inheritVx);
        buf.writeFloat(msg.inheritVy);
        buf.writeFloat(msg.inheritVz);
        buf.writeShort(msg.pelletCount);
        buf.writeLong(msg.seed);
        buf.writeByte(msg.flags);
    }

    public static SnowballVolleyPacket decode(FriendlyByteBuf buf) {
        return new SnowballVolleyPacket(
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readShort(),
                buf.readLong(),
                buf.readByte()
        );
    }

    public static void handle(SnowballVolleyPacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientVolleyPool.spawnVolley(msg));
        ctx.setPacketHandled(true);
    }
}
