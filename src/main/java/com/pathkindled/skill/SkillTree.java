package com.pathkindled.skill;

import com.pathkindled.character.CharacterClass;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record SkillTree(
        CharacterClass characterClass,
        ResourceLocation mirrorCategory,
        Map<ResourceLocation, SkillDefinition> skills,
        int schema,
        List<Region> regions) {
    public record Region(String titleKey, int left, int right, int color) {}

    public SkillTree(
            CharacterClass characterClass,
            ResourceLocation mirrorCategory,
            Map<ResourceLocation, SkillDefinition> skills) {
        this(characterClass, mirrorCategory, skills, 0, List.of());
    }

    public SkillTree {
        regions = List.copyOf(regions);
        skills = Collections.unmodifiableMap(new LinkedHashMap<>(skills));
    }

    public static SkillTree empty(CharacterClass characterClass) {
        return new SkillTree(
                characterClass, ResourceLocation.fromNamespaceAndPath("pathkindled", characterClass.id()), Map.of());
    }

    public boolean linked() {
        return skills.values().stream().anyMatch(SkillDefinition::root);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeUtf(characterClass.id(), 32);
        buffer.writeResourceLocation(mirrorCategory);
        buffer.writeCollection(skills.values(), (target, skill) -> skill.write(target));
        buffer.writeVarInt(schema);
        buffer.writeCollection(regions, (target, region) -> {
            target.writeUtf(region.titleKey, 128);
            target.writeVarInt(region.left);
            target.writeVarInt(region.right);
            target.writeInt(region.color);
        });
    }

    public static SkillTree read(FriendlyByteBuf buffer) {
        CharacterClass characterClass = CharacterClass.byId(buffer.readUtf(32))
                .orElseThrow(
                        () -> new io.netty.handler.codec.DecoderException("Unknown character class in a skill tree"));
        ResourceLocation mirror = buffer.readResourceLocation();
        Map<ResourceLocation, SkillDefinition> skills = new LinkedHashMap<>();
        int count = buffer.readVarInt();
        if (count < 0 || count > SkillCatalog.MAX_SKILLS_PER_TREE) {
            throw new io.netty.handler.codec.DecoderException("Skill tree of " + count + " skills");
        }
        for (int index = 0; index < count; index++) {
            SkillDefinition skill = SkillDefinition.read(buffer);
            skills.put(skill.id(), skill);
        }
        int schema = buffer.readVarInt();
        List<Region> regions = buffer.readCollection(
                ArrayList::new,
                source -> new Region(source.readUtf(128), source.readVarInt(), source.readVarInt(), source.readInt()));
        return new SkillTree(characterClass, mirror, skills, schema, regions);
    }
}
