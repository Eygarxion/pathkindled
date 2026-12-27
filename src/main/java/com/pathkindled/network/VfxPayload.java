package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Vfx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record VfxPayload(Vfx.Shape shape, Flavor flavor, Vec3 at, Vec3 to, float yaw, float size, int ticks, int entity)
        implements CustomPacketPayload {
    public static final Type<VfxPayload> TYPE = new Type<>(Pathkindled.id("vfx"));
    public static final StreamCodec<FriendlyByteBuf, VfxPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeEnum(payload.shape);
                buffer.writeEnum(payload.flavor);
                buffer.writeVec3(payload.at);
                buffer.writeVec3(payload.to);
                buffer.writeFloat(payload.yaw);
                buffer.writeFloat(payload.size);
                buffer.writeVarInt(payload.ticks);
                buffer.writeVarInt(payload.entity);
            },
            buffer -> new VfxPayload(
                    buffer.readEnum(Vfx.Shape.class),
                    buffer.readEnum(Flavor.class),
                    buffer.readVec3(),
                    buffer.readVec3(),
                    buffer.readFloat(),
                    buffer.readFloat(),
                    buffer.readVarInt(),
                    buffer.readVarInt()));

    @Override
    public Type<VfxPayload> type() {
        return TYPE;
    }
}
