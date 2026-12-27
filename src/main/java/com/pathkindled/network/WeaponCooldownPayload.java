package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record WeaponCooldownPayload(ResourceLocation ability, int remainingTicks, int total)
        implements CustomPacketPayload {
    public static final Type<WeaponCooldownPayload> TYPE = new Type<>(Pathkindled.id("weapon_cooldown"));
    public static final StreamCodec<FriendlyByteBuf, WeaponCooldownPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeResourceLocation(payload.ability);
                buffer.writeVarInt(payload.remainingTicks);
                buffer.writeVarInt(payload.total);
            },
            buffer ->
                    new WeaponCooldownPayload(buffer.readResourceLocation(), buffer.readVarInt(), buffer.readVarInt()));

    @Override
    public Type<WeaponCooldownPayload> type() {
        return TYPE;
    }
}
