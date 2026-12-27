package com.pathkindled.item;

import com.pathkindled.Pathkindled;
import com.pathkindled.combat.PathkindledAttributes;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public class SetArmorItem extends ArmorItem {
    private final ArmorSet set;
    private ItemAttributeModifiers modifiers;

    public SetArmorItem(ArmorSet set, Type type) {
        super(set.material, type, properties(set, type));
        this.set = set;
    }

    private static Properties properties(ArmorSet set, Type type) {
        Properties properties = new Properties().durability(type.getDurability(set.durability));
        return set.fireResistant ? properties.fireResistant() : properties;
    }

    public ArmorSet set() {
        return set;
    }

    // One id per set and piece, so swapping a piece never stacks or leaves a bonus behind.
    public static ResourceLocation modifierId(ArmorSet set, Type type, String bonus) {
        return ResourceLocation.fromNamespaceAndPath(
                Pathkindled.MOD_ID, "armor/" + set.id + "_" + ArmorSet.PIECES[ArmorSet.piece(type)] + "/" + bonus);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        if (modifiers == null) {
            EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(getType().getSlot());
            ItemAttributeModifiers built = super.getDefaultAttributeModifiers();
            for (ArmorSet.Amount gift : set.gifts(getType())) {
                built = add(
                        built,
                        gift.gift().attribute,
                        gift.gift().name().toLowerCase(Locale.ROOT),
                        gift.total(),
                        gift.gift().operation,
                        slot);
            }
            if (set.gifts().isEmpty()) {
                built = add(
                        built,
                        Attributes.MOVEMENT_SPEED,
                        "movement_speed",
                        set.movement(getType()),
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE,
                        slot);
                built = add(
                        built,
                        Attributes.ATTACK_SPEED,
                        "attack_speed",
                        set.attackSpeed(getType()),
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE,
                        slot);
                built = add(
                        built,
                        PathkindledAttributes.CRITICAL_DAMAGE,
                        "critical_damage",
                        set.criticalDamage(getType()),
                        AttributeModifier.Operation.ADD_VALUE,
                        slot);
            }
            modifiers = built;
        }
        return modifiers;
    }

    private ItemAttributeModifiers add(
            ItemAttributeModifiers to,
            Holder<Attribute> attribute,
            String bonus,
            double amount,
            AttributeModifier.Operation operation,
            EquipmentSlotGroup slot) {
        return to.withModifierAdded(
                attribute, new AttributeModifier(modifierId(set, getType(), bonus), amount, operation), slot);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Suits.ARMOR.describe(List.of(set.suits()), tooltip);
        SetBonuses.describe(set, tooltip);
    }

    @Override
    public ResourceLocation getArmorTexture(
            ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        return set.texture();
    }
}
