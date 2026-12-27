package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record AbilityVisualPayload(String kind, int entityId, int value) implements CustomPacketPayload {
    public static final String COAT = "coat", HIDE = "hide", CLEAR = "clear";
    public static final Type<AbilityVisualPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "ability_visual"));
    public static final StreamCodec<FriendlyByteBuf, AbilityVisualPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeUtf(payload.kind, 16);
                buffer.writeVarInt(payload.entityId);
                buffer.writeVarInt(payload.value);
            },
            buffer -> new AbilityVisualPayload(buffer.readUtf(16), buffer.readVarInt(), buffer.readVarInt()));

    @Override
    public Type<AbilityVisualPayload> type() {
        return TYPE;
    }
}
