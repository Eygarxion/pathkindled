package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PlayAnimationPayload(int entityId, ResourceLocation animation) implements CustomPacketPayload {
    public static final Type<PlayAnimationPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "play_animation"));
    public static final StreamCodec<FriendlyByteBuf, PlayAnimationPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeVarInt(payload.entityId);
                buffer.writeResourceLocation(payload.animation);
            },
            buffer -> new PlayAnimationPayload(buffer.readVarInt(), buffer.readResourceLocation()));

    @Override
    public Type<PlayAnimationPayload> type() {
        return TYPE;
    }
}
