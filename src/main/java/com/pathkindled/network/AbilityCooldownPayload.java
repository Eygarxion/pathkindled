package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record AbilityCooldownPayload(int slot, int remainingTicks, int total) implements CustomPacketPayload {
    public static final Type<AbilityCooldownPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "ability_cooldown"));
    public static final StreamCodec<FriendlyByteBuf, AbilityCooldownPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeVarInt(payload.slot);
                buffer.writeVarInt(payload.remainingTicks);
                buffer.writeVarInt(payload.total);
            },
            buffer -> new AbilityCooldownPayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt()));

    @Override
    public Type<AbilityCooldownPayload> type() {
        return TYPE;
    }
}
