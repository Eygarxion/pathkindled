package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

public record SelectRacePayload(String raceId, boolean change, InteractionHand hand) implements CustomPacketPayload {
    public static final Type<SelectRacePayload> TYPE = new Type<>(Pathkindled.id("select_race"));
    public static final StreamCodec<FriendlyByteBuf, SelectRacePayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeUtf(payload.raceId, 32);
                buffer.writeBoolean(payload.change);
                buffer.writeEnum(payload.hand);
            },
            buffer -> new SelectRacePayload(
                    buffer.readUtf(32), buffer.readBoolean(), buffer.readEnum(InteractionHand.class)));

    @Override
    public Type<SelectRacePayload> type() {
        return TYPE;
    }
}
