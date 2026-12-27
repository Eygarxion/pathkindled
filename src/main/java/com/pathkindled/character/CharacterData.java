package com.pathkindled.character;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.pathkindled.progression.Leveling;
import com.pathkindled.skill.SkillLedger;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.slf4j.Logger;

public record CharacterData(
        Optional<CharacterClass> characterClass,
        int level,
        long experience,
        SkillLedger skills,
        boolean protectedRecord,
        Optional<Tag> preservedSave) {
    // Raise this when saved fields change and upgrade older layouts in fromSaved. Newer ones are kept untouched.
    public static final int SCHEMA_VERSION = 4;

    public static final CharacterData UNSELECTED = new CharacterData(Optional.empty(), 1, 0L, false, Optional.empty());

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String VERSION_KEY = "schema_version";
    private static final String CLASS_KEY = "class";
    private static final String LEVEL_KEY = "level";
    private static final String EXPERIENCE_KEY = "experience";
    private static final String SKILLS_KEY = "skills";

    public static final Codec<CharacterData> CODEC =
            Codec.PASSTHROUGH.xmap(CharacterData::fromSaved, CharacterData::toSaved);

    public static final StreamCodec<ByteBuf, CharacterData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(CharacterClass.STREAM_CODEC),
            CharacterData::characterClass,
            ByteBufCodecs.VAR_INT,
            CharacterData::level,
            ByteBufCodecs.VAR_LONG,
            CharacterData::experience,
            StreamCodec.of(
                    (buffer, ledger) -> ledger.write(new FriendlyByteBuf(buffer), System.currentTimeMillis()),
                    buffer -> SkillLedger.read(new FriendlyByteBuf(buffer), System.currentTimeMillis())),
            CharacterData::skills,
            ByteBufCodecs.BOOL,
            CharacterData::protectedRecord,
            (characterClass, level, experience, skills, protectedRecord) -> new CharacterData(
                    characterClass,
                    validLevel(level) ? level : 1,
                    Math.max(0L, experience),
                    skills,
                    protectedRecord,
                    Optional.empty()));

    public CharacterData(
            Optional<CharacterClass> characterClass,
            int level,
            long experience,
            boolean protectedRecord,
            Optional<Tag> preservedSave) {
        this(characterClass, level, experience, SkillLedger.EMPTY, protectedRecord, preservedSave);
    }

    public CharacterData {
        if (preservedSave.isPresent() && !protectedRecord) {
            throw new IllegalArgumentException("Only protected records can keep the original save");
        }
        if (!validLevel(level) || experience < 0) {
            throw new IllegalArgumentException(
                    "Invalid character progress: level " + level + ", experience " + experience);
        }
    }

    private static boolean validLevel(int level) {
        return level >= 1 && level <= Leveling.MAX_LEVEL;
    }

    private static CharacterData fromSaved(Dynamic<?> saved) {
        Optional<? extends Dynamic<?>> versionField = saved.get(VERSION_KEY).result();
        Optional<? extends Dynamic<?>> classField = saved.get(CLASS_KEY).result();
        Optional<Number> version =
                versionField.flatMap(field -> field.asNumber().result());
        Optional<String> classId = classField.flatMap(field -> field.asString().result());
        Optional<CharacterClass> characterClass = classId.flatMap(CharacterClass::byId);

        boolean versionUnderstood = versionField.isEmpty()
                || version.filter(value -> value.doubleValue() >= 1
                                && value.doubleValue() <= SCHEMA_VERSION
                                && value.doubleValue() == value.intValue())
                        .isPresent();
        boolean classUnderstood = classField.isEmpty() || characterClass.isPresent();

        Optional<Long> savedLevel = wholeNumber(saved, LEVEL_KEY);
        Optional<Long> savedExperience = wholeNumber(saved, EXPERIENCE_KEY);
        boolean firstSchema = versionField.isEmpty()
                || version.filter(value -> value.intValue() == 1).isPresent();
        boolean progressUnderstood = firstSchema
                || (saved.get(LEVEL_KEY).result().isEmpty()
                                || savedLevel
                                        .filter(value -> value >= 1 && value <= Leveling.MAX_LEVEL)
                                        .isPresent())
                        && (saved.get(EXPERIENCE_KEY).result().isEmpty()
                                || savedExperience.filter(value -> value >= 0).isPresent());
        int level =
                firstSchema || !progressUnderstood ? 1 : savedLevel.orElse(1L).intValue();
        long experience = firstSchema || !progressUnderstood ? 0L : savedExperience.orElse(0L);

        Optional<SkillLedger> skills = saved.get(SKILLS_KEY)
                .result()
                .map(field ->
                        SkillLedger.fromSaved(field.convert(NbtOps.INSTANCE).getValue()))
                .orElse(Optional.of(SkillLedger.EMPTY))
                .filter(ledger -> ledger.isEmpty() || (characterClass.isPresent() && !firstSchema));
        if (saved.asMapOpt().result().isPresent()
                && versionUnderstood
                && classUnderstood
                && progressUnderstood
                && skills.isPresent()) {
            return new CharacterData(characterClass, level, experience, skills.get(), false, Optional.empty());
        }

        Tag original = saved.convert(NbtOps.INSTANCE).getValue().copy();
        LOGGER.warn("Could not read this character record, it is kept as it is: {}", original);
        return new CharacterData(characterClass, level, experience, true, Optional.of(original));
    }

    private static Optional<Long> wholeNumber(Dynamic<?> saved, String key) {
        return saved.get(key)
                .result()
                .flatMap(field -> field.asNumber().result())
                .filter(value ->
                        value.doubleValue() == Math.rint(value.doubleValue()) && Math.abs(value.doubleValue()) < 9.0e18)
                .map(Number::longValue);
    }

    private Dynamic<?> toSaved() {
        Tag saved = preservedSave.map(Tag::copy).orElseGet(() -> {
            CompoundTag tag = new CompoundTag();
            tag.putInt(VERSION_KEY, SCHEMA_VERSION);
            characterClass.ifPresent(selected -> tag.putString(CLASS_KEY, selected.id()));
            tag.putInt(LEVEL_KEY, level);
            tag.putLong(EXPERIENCE_KEY, experience);
            if (!skills.isEmpty()) {
                tag.put(SKILLS_KEY, skills.toSaved());
            }
            return tag;
        });
        return new Dynamic<>(NbtOps.INSTANCE, saved);
    }

    public CharacterData withClass(Optional<CharacterClass> newClass) {
        requireEditable();
        return new CharacterData(
                newClass,
                level,
                experience,
                newClass.equals(characterClass) ? skills : SkillLedger.EMPTY,
                false,
                Optional.empty());
    }

    public CharacterData withProgress(int newLevel, long newExperience) {
        requireEditable();
        return new CharacterData(characterClass, newLevel, newExperience, skills, false, Optional.empty());
    }

    public CharacterData withSkills(SkillLedger newSkills) {
        requireEditable();
        return new CharacterData(characterClass, level, experience, newSkills, false, Optional.empty());
    }

    private void requireEditable() {
        if (protectedRecord) {
            throw new IllegalStateException("A protected character record cannot be modified");
        }
    }

    public Component classDisplayName() {
        return characterClass
                .map(CharacterClass::displayName)
                .orElse(protectedRecord ? CharacterClass.UNREADABLE_NAME : CharacterClass.UNSELECTED_NAME);
    }
}
