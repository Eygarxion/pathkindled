package com.pathkindled.kit;

import com.pathkindled.combat.PathkindledAttributes;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public enum KitAttributes {
    ATTACK_DAMAGE("attack_damage", Attributes.ATTACK_DAMAGE),
    ATTACK_SPEED("attack_speed", Attributes.ATTACK_SPEED),
    MOVEMENT_SPEED("movement_speed", Attributes.MOVEMENT_SPEED),
    SPELL_POWER("spell_power", PathkindledAttributes.SPELL_POWER),
    HEALING_POWER("healing_power", PathkindledAttributes.HEALING_POWER),
    CRITICAL_CHANCE("critical_chance", PathkindledAttributes.CRITICAL_CHANCE),
    CRITICAL_DAMAGE("critical_damage", PathkindledAttributes.CRITICAL_DAMAGE),
    MANA_REGENERATION("mana_regeneration", PathkindledAttributes.RESOURCE_REGENERATION),
    KNOCKBACK_RESISTANCE("knockback_resistance", Attributes.KNOCKBACK_RESISTANCE),
    DRAWING_SPEED("drawing_speed", PathkindledAttributes.DRAWING_SPEED);

    public final String label;
    public final Holder<Attribute> attribute;

    KitAttributes(String label, Holder<Attribute> attribute) {
        this.label = label;
        this.attribute = attribute;
    }

    static AttributeModifier.Operation operation(Holder<Attribute> attribute) {
        return attribute == PathkindledAttributes.CRITICAL_CHANCE
                        || attribute == PathkindledAttributes.CRITICAL_DAMAGE
                        || attribute == PathkindledAttributes.RESOURCE_REGENERATION
                        || attribute == Attributes.KNOCKBACK_RESISTANCE
                        || attribute == PathkindledAttributes.DRAWING_SPEED
                ? AttributeModifier.Operation.ADD_VALUE
                : AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
    }
}
