package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record UltimateNodePayload(boolean offHand, int node) implements CustomPacketPayload {
    public static final Type<UltimateNodePayload> TYPE = new Type<>(Pathkindled.id("ultimate_node"));
    public static final StreamCodec<ByteBuf, UltimateNodePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            UltimateNodePayload::offHand,
            ByteBufCodecs.VAR_INT,
            UltimateNodePayload::node,
            UltimateNodePayload::new);

    @Override
    public Type<UltimateNodePayload> type() {
        return TYPE;
    }
}
