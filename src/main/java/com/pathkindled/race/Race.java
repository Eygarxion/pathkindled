package com.pathkindled.race;

import com.pathkindled.Pathkindled;
import com.pathkindled.combat.PathkindledAttributes;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

public enum Race {
    HUMAN(1.80, Diet.OMNIVORE, 1),
    DWARF(
            1.40,
            Diet.OMNIVORE,
            1,
            new Gift(Attributes.KNOCKBACK_RESISTANCE, 0.15, Operation.ADD_VALUE),
            new Gift(Attributes.MOVEMENT_SPEED, -0.05, Operation.ADD_MULTIPLIED_BASE)),
    FOREST_ELF(
            1.80,
            Diet.HERBIVORE,
            1,
            new Gift(Attributes.MAX_HEALTH, -2.0, Operation.ADD_VALUE),
            new Gift(Attributes.FALL_DAMAGE_MULTIPLIER, -0.25, Operation.ADD_MULTIPLIED_BASE)),
    ORC(1.90, Diet.CARNIVORE, 1, new Gift(PathkindledAttributes.MAX_RESOURCE_SHARE, -0.10, Operation.ADD_VALUE)),
    HIGH_ELF(
            1.90,
            Diet.OMNIVORE,
            1,
            new Gift(PathkindledAttributes.MAX_RESOURCE_SHARE, 0.10, Operation.ADD_VALUE),
            new Gift(PathkindledAttributes.SPELL_POWER, 0.05, Operation.ADD_MULTIPLIED_TOTAL),
            new Gift(Attributes.MAX_HEALTH, -0.08, Operation.ADD_MULTIPLIED_TOTAL)),
    DARK_ELF(1.80, Diet.OMNIVORE, 2),
    GOBLIN(
            1.20,
            Diet.OMNIVORE,
            2,
            new Gift(Attributes.MOVEMENT_SPEED, 0.08, Operation.ADD_MULTIPLIED_BASE),
            new Gift(Attributes.MAX_HEALTH, -6.0, Operation.ADD_VALUE)),
    GNOME(
            1.15,
            Diet.OMNIVORE,
            2,
            new Gift(PathkindledAttributes.COOLDOWN_REDUCTION, 0.05, Operation.ADD_VALUE),
            new Gift(Attributes.BLOCK_INTERACTION_RANGE, -0.5, Operation.ADD_VALUE),
            new Gift(Attributes.ENTITY_INTERACTION_RANGE, -0.3, Operation.ADD_VALUE)),
    HALF_GIANT(
            2.25,
            Diet.OMNIVORE,
            2,
            new Gift(Attributes.MAX_HEALTH, 6.0, Operation.ADD_VALUE),
            new Gift(Attributes.BLOCK_INTERACTION_RANGE, 1.0, Operation.ADD_VALUE),
            new Gift(Attributes.ENTITY_INTERACTION_RANGE, 0.6, Operation.ADD_VALUE),
            new Gift(Attributes.STEP_HEIGHT, 0.45, Operation.ADD_VALUE)),
    TROLL(1.95, Diet.CARNIVORE, 3),
    DEMON(1.85, Diet.CARNIVORE, 3),
    FAIRY(
            1.10,
            Diet.HERBIVORE,
            3,
            new Gift(Attributes.MAX_HEALTH, -10.0, Operation.ADD_VALUE),
            new Gift(PathkindledAttributes.HEALING_POWER, 0.12, Operation.ADD_MULTIPLIED_TOTAL));

    public static final double PLAYER = 1.8;

    record Gift(Holder<Attribute> attribute, double amount, Operation operation) {}

    public final double height;
    public final Diet diet;
    public final int impact;
    final List<Gift> gifts;

    Race(double height, Diet diet, int impact, Gift... gifts) {
        this.height = height;
        this.diet = diet;
        this.impact = impact;
        this.gifts = height == PLAYER
                ? List.of(gifts)
                : Stream.concat(
                                Stream.of(new Gift(
                                        Attributes.SCALE, height / PLAYER - 1.0, Operation.ADD_MULTIPLIED_BASE)),
                                Stream.of(gifts))
                        .toList();
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("race.pathkindled." + id());
    }

    public static Optional<Race> byId(String id) {
        return Stream.of(values()).filter(race -> race.id().equals(id)).findFirst();
    }

    static ResourceLocation modifier(int index) {
        return Pathkindled.id("race/" + index);
    }

    static final int MOST_GIFTS = 8;
}
