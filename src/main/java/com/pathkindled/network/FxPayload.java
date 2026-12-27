package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import com.pathkindled.kit.Fx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record FxPayload(
        Fx what, Vec3 at, Vec3 to, float yaw, float size, int ticks, int amount, int entity, int target, int author)
        implements CustomPacketPayload {
    public static final Type<FxPayload> TYPE = new Type<>(Pathkindled.id("fx"));
    public static final StreamCodec<FriendlyByteBuf, FxPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeEnum(payload.what);
                buffer.writeVec3(payload.at);
                buffer.writeVec3(payload.to);
                buffer.writeFloat(payload.yaw);
                buffer.writeFloat(payload.size);
                buffer.writeVarInt(payload.ticks);
                buffer.writeVarInt(payload.amount);
                buffer.writeVarInt(payload.entity);
                buffer.writeVarInt(payload.target);
                buffer.writeVarInt(payload.author);
            },
            buffer -> new FxPayload(
                    buffer.readEnum(Fx.class),
                    buffer.readVec3(),
                    buffer.readVec3(),
                    buffer.readFloat(),
                    buffer.readFloat(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt()));

    @Override
    public Type<FxPayload> type() {
        return TYPE;
    }
}
