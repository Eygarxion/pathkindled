package com.pathkindled.skill;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record SkillDefinition(
        ResourceLocation id,
        SkillType type,
        String titleKey,
        String descriptionKey,
        ResourceLocation icon,
        int x,
        int y,
        int cost,
        int minLevel,
        int requiredSpent,
        boolean requireAll,
        List<ResourceLocation> requires,
        Optional<String> exclusiveGroup,
        int maxRank,
        Optional<AbilitySlot> slot,
        Optional<ResourceLocation> upgradeOf,
        boolean root,
        List<ResourceLocation> links,
        Optional<AttributeBonus> bonus) {
    public record AttributeBonus(ResourceLocation attribute, double value, String operation) {}

    public static final int MAX_RANK_LIMIT = 10;
    private static final int MAX_TEXT = 128;

    public SkillDefinition {
        requires = List.copyOf(requires);
        links = List.copyOf(links);
    }

    SkillDefinition withLinks(List<ResourceLocation> neighbors) {
        return new SkillDefinition(
                id,
                type,
                titleKey,
                descriptionKey,
                icon,
                x,
                y,
                cost,
                minLevel,
                requiredSpent,
                requireAll,
                requires,
                exclusiveGroup,
                maxRank,
                slot,
                upgradeOf,
                root,
                neighbors,
                bonus);
    }

    public String mirrorId(int rank) {
        String base = (id.getNamespace().equals("pathkindled") ? "" : id.getNamespace() + "_") + id.getPath();
        return base.replaceAll("[^a-z0-9]", "_") + "_r" + rank;
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(id);
        buffer.writeEnum(type);
        buffer.writeUtf(titleKey, MAX_TEXT);
        buffer.writeUtf(descriptionKey, MAX_TEXT);
        buffer.writeResourceLocation(icon);
        buffer.writeVarInt(x);
        buffer.writeVarInt(y);
        buffer.writeVarInt(cost);
        buffer.writeVarInt(minLevel);
        buffer.writeVarInt(requiredSpent);
        buffer.writeBoolean(requireAll);
        buffer.writeCollection(requires, FriendlyByteBuf::writeResourceLocation);
        buffer.writeOptional(exclusiveGroup, (target, group) -> target.writeUtf(group, MAX_TEXT));
        buffer.writeVarInt(maxRank);
        buffer.writeOptional(slot, FriendlyByteBuf::writeEnum);
        buffer.writeOptional(upgradeOf, FriendlyByteBuf::writeResourceLocation);
        buffer.writeBoolean(root);
        buffer.writeCollection(links, FriendlyByteBuf::writeResourceLocation);
        buffer.writeOptional(bonus, (target, reward) -> {
            target.writeResourceLocation(reward.attribute());
            target.writeDouble(reward.value());
            target.writeUtf(reward.operation(), MAX_TEXT);
        });
    }

    public static SkillDefinition read(FriendlyByteBuf buffer) {
        return new SkillDefinition(
                buffer.readResourceLocation(),
                buffer.readEnum(SkillType.class),
                buffer.readUtf(MAX_TEXT),
                buffer.readUtf(MAX_TEXT),
                buffer.readResourceLocation(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readBoolean(),
                buffer.readCollection(ArrayList::new, FriendlyByteBuf::readResourceLocation),
                buffer.readOptional(source -> source.readUtf(MAX_TEXT)),
                buffer.readVarInt(),
                buffer.readOptional(source -> source.readEnum(AbilitySlot.class)),
                buffer.readOptional(FriendlyByteBuf::readResourceLocation),
                buffer.readBoolean(),
                buffer.readCollection(ArrayList::new, FriendlyByteBuf::readResourceLocation),
                buffer.readOptional(source -> new AttributeBonus(
                        source.readResourceLocation(), source.readDouble(), source.readUtf(MAX_TEXT))));
    }
}
