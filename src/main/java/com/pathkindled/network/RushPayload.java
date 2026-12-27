package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record RushPayload(Vec3 direction, double speed, int ticks) implements CustomPacketPayload {
    public static final Type<RushPayload> TYPE = new Type<>(Pathkindled.id("rush"));
    public static final StreamCodec<FriendlyByteBuf, RushPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeVec3(payload.direction);
                buffer.writeDouble(payload.speed);
                buffer.writeVarInt(payload.ticks);
            },
            buffer -> new RushPayload(buffer.readVec3(), buffer.readDouble(), buffer.readVarInt()));

    @Override
    public Type<RushPayload> type() {
        return TYPE;
    }
}
