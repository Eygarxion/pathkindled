package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import com.pathkindled.skill.SkillRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SkillResultPayload(SkillRules.Result result) implements CustomPacketPayload {
    public static final Type<SkillResultPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "skill_result"));
    public static final StreamCodec<FriendlyByteBuf, SkillResultPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeEnum(payload.result),
            buffer -> new SkillResultPayload(buffer.readEnum(SkillRules.Result.class)));

    @Override
    public Type<SkillResultPayload> type() {
        return TYPE;
    }
}
