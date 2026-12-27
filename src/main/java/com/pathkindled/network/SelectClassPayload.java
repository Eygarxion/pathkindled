package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SelectClassPayload(String classId) implements CustomPacketPayload {
    public static final Type<SelectClassPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "select_class"));

    public static final StreamCodec<ByteBuf, SelectClassPayload> STREAM_CODEC =
            ByteBufCodecs.stringUtf8(32).map(SelectClassPayload::new, SelectClassPayload::classId);

    @Override
    public Type<SelectClassPayload> type() {
        return TYPE;
    }
}
