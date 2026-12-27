package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RacePowerPayload() implements CustomPacketPayload {
    public static final Type<RacePowerPayload> TYPE = new Type<>(Pathkindled.id("race_power"));
    public static final StreamCodec<ByteBuf, RacePowerPayload> STREAM_CODEC = StreamCodec.unit(new RacePowerPayload());

    @Override
    public Type<RacePowerPayload> type() {
        return TYPE;
    }
}
