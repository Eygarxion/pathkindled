package com.pathkindled.race;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record RaceData(String id) {
    public static final RaceData NONE = new RaceData("");
    public static final Codec<RaceData> CODEC = RecordCodecBuilder.create(
            all -> all.group(Codec.STRING.optionalFieldOf("race", "").forGetter(RaceData::id))
                    .apply(all, RaceData::new));
    public static final StreamCodec<ByteBuf, RaceData> STREAM_CODEC =
            ByteBufCodecs.stringUtf8(64).map(RaceData::new, RaceData::id);

    public static RaceData of(Race race) {
        return new RaceData(race.id());
    }

    public Optional<Race> race() {
        return Race.byId(id);
    }

    public boolean isOpen() {
        return id.isEmpty();
    }
}
