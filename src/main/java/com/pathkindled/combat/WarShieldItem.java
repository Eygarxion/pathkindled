package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.ultimate.Ultimate;
import com.pathkindled.ultimate.UltimateTier;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class WarShieldItem extends ShieldItem implements PathkindledWeapon {
    private final Tier tier;
    private final Ultimate ultimate;

    public WarShieldItem(Tier tier, Properties properties) {
        this(tier, properties, null);
    }

    public WarShieldItem(Ultimate ultimate) {
        this(UltimateTier.INSTANCE, PathkindledWeapon.ultimate(new Properties()), ultimate);
    }

    private WarShieldItem(Tier tier, Properties properties, Ultimate ultimate) {
        super(properties
                .durability(250 + Math.round(tier.getUses() * 0.6F))
                .attributes(ItemAttributeModifiers.builder()
                        .add(
                                Attributes.ARMOR,
                                new AttributeModifier(
                                        Pathkindled.id("shield_armor"),
                                        1.0 + tier.getAttackDamageBonus() * 0.5,
                                        AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.HAND)
                        .build()));
        this.tier = tier;
        this.ultimate = ultimate;
    }

    @Override
    public Ultimate ultimate() {
        return ultimate;
    }

    @Override
    public Component getName(ItemStack stack) {
        return PathkindledWeapon.named(this, super.getName(stack));
    }

    @Override
    public WeaponFamily family() {
        return WeaponFamily.SHIELD;
    }

    @Override
    public Tier tier() {
        return tier;
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return getDescriptionId();
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return tier.getEnchantmentValue();
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return tier.getRepairIngredient().test(repair);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        describe(stack, tooltip);
    }
}
