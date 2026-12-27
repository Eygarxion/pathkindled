package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import com.pathkindled.race.Races;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RaceAnswerPayload(Races.Result result) implements CustomPacketPayload {
    public static final Type<RaceAnswerPayload> TYPE = new Type<>(Pathkindled.id("race_answer"));
    public static final StreamCodec<FriendlyByteBuf, RaceAnswerPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeEnum(payload.result),
            buffer -> new RaceAnswerPayload(buffer.readEnum(Races.Result.class)));

    @Override
    public Type<RaceAnswerPayload> type() {
        return TYPE;
    }
}
