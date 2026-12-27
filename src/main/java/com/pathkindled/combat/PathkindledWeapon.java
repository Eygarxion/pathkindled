package com.pathkindled.combat;

import com.pathkindled.item.Suits;
import com.pathkindled.ultimate.LostWeapon;
import com.pathkindled.ultimate.Ultimate;
import com.pathkindled.ultimate.UltimateBond;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.extensions.IItemExtension;

public interface PathkindledWeapon extends IItemExtension {
    WeaponFamily family();

    Tier tier();

    default Ultimate ultimate() {
        return null;
    }

    default WeaponAbility ability() {
        return ultimate() == null ? family().ability() : ultimate().ability();
    }

    default float power() {
        return ultimate() == null ? family().power(tier()) : ultimate().power();
    }

    default float power(ItemStack stack) {
        return ultimate() == null ? power() : (float) (power() * ultimate().raised(stack));
    }

    static Component named(PathkindledWeapon weapon, Component name) {
        return weapon.ultimate() == null
                ? name
                : name.copy().withColor(weapon.ultimate().color());
    }

    static Item.Properties ultimate(Item.Properties properties) {
        return properties
                .fireResistant()
                .rarity(Rarity.EPIC)
                .component(DataComponents.UNBREAKABLE, new Unbreakable(false));
    }

    default boolean abilityOnAttack() {
        return family().style() == WeaponFamily.Style.BOW || family().style() == WeaponFamily.Style.CROSSBOW;
    }

    // losing durability or loading an arrow must not make the hand dip
    @Override
    default boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || !before.is(after.getItem());
    }

    @Override
    default boolean hasCustomEntity(ItemStack stack) {
        return UltimateBond.owner(stack).isPresent();
    }

    @Override
    default Entity createEntity(Level level, Entity thrown, ItemStack stack) {
        return LostWeapon.of(level, thrown, stack);
    }

    default void describe(ItemStack stack, List<Component> tooltip, Object... numbers) {
        (family() == WeaponFamily.SHIELD ? Suits.SHIELD : Suits.WEAPON).describe(family().suits(), tooltip);
        String ability = ability().id().toLanguageKey("ability");
        String how = abilityOnAttack()
                ? "attack_ability"
                : family().style() == WeaponFamily.Style.SHIELD ? "block_ability" : "ability";
        tooltip.add(Component.translatable(
                        "tooltip.pathkindled.weapon." + how,
                        Component.translatable(ability),
                        WeaponKeys.ability(abilityOnAttack()))
                .withStyle(ChatFormatting.AQUA));
        if (ability() instanceof SwordRiposte) {
            tooltip.add(Component.translatable("tooltip.pathkindled.weapon.behind_shield", WeaponKeys.attack.get())
                    .withStyle(ChatFormatting.DARK_AQUA));
        }
        tooltip.add(Component.translatable(ability + ".description").withStyle(ChatFormatting.GRAY));
        if (ultimate() != null) {
            tooltip.add(
                    Component.translatable("ultimate.pathkindled." + ultimate().id() + ".tale")
                            .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            tooltip.add(Component.translatable("tooltip.pathkindled.ultimate")
                    .withColor(ultimate().color()));
            tooltip.add(UltimateBond.owner(stack)
                    .map(owner -> Component.translatable("tooltip.pathkindled.ultimate.owner", owner.name())
                            .withStyle(ChatFormatting.GOLD))
                    .orElseGet(() -> Component.translatable("tooltip.pathkindled.ultimate.binds")
                            .withStyle(ChatFormatting.GOLD)));
            tooltip.add(
                    Component.translatable("tooltip.pathkindled.ultimate.melts").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        Object[] told = Arrays.copyOf(numbers, numbers.length + 1);
        told[numbers.length] =
                (family().style() == WeaponFamily.Style.SHIELD ? WeaponKeys.use : WeaponKeys.attack).get();
        tooltip.add(Component.translatable("tooltip.pathkindled.weapon." + family().id(), told)
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
