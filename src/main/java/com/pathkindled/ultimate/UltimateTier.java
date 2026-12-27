package com.pathkindled.ultimate;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

public enum UltimateTier implements Tier {
    INSTANCE;

    @Override
    public int getUses() {
        return Tiers.NETHERITE.getUses();
    }

    @Override
    public float getSpeed() {
        return Tiers.NETHERITE.getSpeed();
    }

    @Override
    public float getAttackDamageBonus() {
        return Ultimate.TIER_BONUS;
    }

    @Override
    public TagKey<Block> getIncorrectBlocksForDrops() {
        return BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
    }

    @Override
    public int getEnchantmentValue() {
        return 22;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.EMPTY;
    }
}
