package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SkillRequestPayload(Action action, Optional<ResourceLocation> skill, int value)
        implements CustomPacketPayload {
    public enum Action {
        PURCHASE,
        REFUND,
        ASSIGN,
        ACTIVATE,
        CONFIRM_ECHO,
        CONFIRM_EMBER,
        STATS
    }

    public static final Type<SkillRequestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "skill_request"));
    public static final StreamCodec<FriendlyByteBuf, SkillRequestPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeEnum(payload.action);
                buffer.writeOptional(payload.skill, FriendlyByteBuf::writeResourceLocation);
                buffer.writeVarInt(payload.value);
            },
            buffer -> new SkillRequestPayload(
                    buffer.readEnum(Action.class),
                    buffer.readOptional(FriendlyByteBuf::readResourceLocation),
                    buffer.readVarInt()));

    @Override
    public Type<SkillRequestPayload> type() {
        return TYPE;
    }
}
