package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ResourceSyncPayload(float amount, float maximum, float perSecond) implements CustomPacketPayload {
    public static final Type<ResourceSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "resource_sync"));

    public static final StreamCodec<ByteBuf, ResourceSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT,
            ResourceSyncPayload::amount,
            ByteBufCodecs.FLOAT,
            ResourceSyncPayload::maximum,
            ByteBufCodecs.FLOAT,
            ResourceSyncPayload::perSecond,
            ResourceSyncPayload::new);

    @Override
    public Type<ResourceSyncPayload> type() {
        return TYPE;
    }
}
