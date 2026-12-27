package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BasicCastPayload() implements CustomPacketPayload {
    public static final Type<BasicCastPayload> TYPE = new Type<>(Pathkindled.id("basic_cast"));
    public static final StreamCodec<FriendlyByteBuf, BasicCastPayload> STREAM_CODEC =
            StreamCodec.unit(new BasicCastPayload());

    @Override
    public Type<BasicCastPayload> type() {
        return TYPE;
    }
}
