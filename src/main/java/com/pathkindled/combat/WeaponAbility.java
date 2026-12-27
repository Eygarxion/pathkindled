package com.pathkindled.combat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface WeaponAbility {
    ResourceLocation id();

    AbilityParameters baseParameters(Player player, ItemStack weapon);

    boolean perform(Player player, ItemStack weapon, AbilityParameters parameters);

    default boolean swings() {
        return true;
    }
}
