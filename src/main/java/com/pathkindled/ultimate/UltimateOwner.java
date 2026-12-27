package com.pathkindled.ultimate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

public record UltimateOwner(UUID id, String name) {
    static final Codec<UltimateOwner> CODEC = RecordCodecBuilder.create(row -> row.group(
                    UUIDUtil.CODEC.fieldOf("id").forGetter(UltimateOwner::id),
                    Codec.STRING.fieldOf("name").forGetter(UltimateOwner::name))
            .apply(row, UltimateOwner::new));
    static final StreamCodec<RegistryFriendlyByteBuf, UltimateOwner> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            UltimateOwner::id,
            ByteBufCodecs.stringUtf8(64),
            UltimateOwner::name,
            UltimateOwner::new);

    static UltimateOwner of(Player player) {
        return new UltimateOwner(player.getUUID(), player.getGameProfile().getName());
    }

    // The id of a player changes with the account he starts the game from, his name does not.
    boolean is(Player player) {
        return id.equals(player.getUUID())
                || name.equals(player.getGameProfile().getName());
    }
}
