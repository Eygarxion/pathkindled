package com.pathkindled.character;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

// Ids are saved and sent over the network, never change them.
public enum CharacterClass {
    WARRIOR("warrior", 0x8FB4FF),
    BARBARIAN("barbarian", 0xF0803C),
    ARCHER("archer", 0x3FE0A5),
    MAGE("mage", 0x55C8FF),
    ASSASSIN("assassin", 0xA98CFF),
    HEALER("healer", 0xFFE08A),
    SUMMONER("summoner", 0xD68CFF);

    private static final Map<String, CharacterClass> BY_ID =
            Arrays.stream(values()).collect(Collectors.toUnmodifiableMap(CharacterClass::id, Function.identity()));

    public static final StreamCodec<ByteBuf, CharacterClass> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(
            id -> byId(id).orElseThrow(() -> new DecoderException("Unknown character class: " + id)),
            CharacterClass::id);

    public static final Component UNSELECTED_NAME = Component.translatable("class.pathkindled.unselected");

    public static final Component UNREADABLE_NAME = Component.translatable("class.pathkindled.unreadable");

    private final String id;
    private final int accent;
    private final Component displayName;

    CharacterClass(String id, int accent) {
        this.id = id;
        this.accent = accent;
        this.displayName = Component.translatable("class.pathkindled." + id);
    }

    public static Optional<CharacterClass> byId(String id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public String id() {
        return id;
    }

    public int accent() {
        return accent;
    }

    public Component displayName() {
        return displayName;
    }
}
