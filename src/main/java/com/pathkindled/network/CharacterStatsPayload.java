package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import com.pathkindled.progression.CharacterStats;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record CharacterStatsPayload(List<CharacterStats.Row> rows) implements CustomPacketPayload {
    public static final Type<CharacterStatsPayload> TYPE = new Type<>(Pathkindled.id("character_stats"));
    public static final StreamCodec<FriendlyByteBuf, CharacterStatsPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeCollection(payload.rows, (target, row) -> {
                target.writeUtf(row.key(), 32);
                target.writeEnum(row.unit());
                target.writeDouble(row.value());
                target.writeDouble(row.maximum());
            }),
            buffer -> new CharacterStatsPayload(buffer.readCollection(
                    size -> new ArrayList<>(Math.min(size, 32)),
                    source -> new CharacterStats.Row(
                            source.readUtf(32),
                            source.readEnum(CharacterStats.Unit.class),
                            source.readDouble(),
                            source.readDouble()))));

    @Override
    public Type<CharacterStatsPayload> type() {
        return TYPE;
    }
}
