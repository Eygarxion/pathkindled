package com.pathkindled.start;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.combat.WeaponFamily;
import com.pathkindled.item.PathkindledItems;
import com.pathkindled.race.Diet;
import com.pathkindled.race.Races;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tiers;

public final class StarterKit {
    private static final ResourceLocation QUEST_BOOK =
            ResourceLocation.fromNamespaceAndPath("undying_crown", "quest_book");
    private static final int MEALS = 8, ARROWS = 32;

    private StarterKit() {}

    static void give(ServerPlayer player) {
        player.getData(CharacterAttachments.CHARACTER).characterClass().ifPresent(who -> of(
                        who, Races.of(player).map(race -> race.diet).orElse(Diet.OMNIVORE))
                .forEach(stack -> {
                    if (!player.getInventory().add(stack)) {
                        player.drop(stack, false);
                    }
                }));
    }

    static List<ItemStack> of(CharacterClass who, Diet diet) {
        List<ItemStack> kit = new ArrayList<>();
        switch (who) {
            case WARRIOR -> kit.addAll(List.of(weapon(WeaponFamily.ARMING_SWORD), weapon(WeaponFamily.SHIELD)));
            case BARBARIAN -> kit.add(weapon(WeaponFamily.BATTLE_AXE));
            case ARCHER -> kit.addAll(List.of(weapon(WeaponFamily.SHORT_BOW), new ItemStack(Items.ARROW, ARROWS)));
            case MAGE -> kit.add(weapon(WeaponFamily.SPELL_STAFF));
            case ASSASSIN -> kit.addAll(List.of(weapon(WeaponFamily.DAGGER), weapon(WeaponFamily.DAGGER)));
            case HEALER -> kit.add(weapon(WeaponFamily.HOLY_STAFF));
            case SUMMONER -> kit.add(weapon(WeaponFamily.MAGIC_SKULL));
        }
        kit.add(new ItemStack(diet == Diet.CARNIVORE ? Items.COOKED_BEEF : Items.BREAD, MEALS));
        BuiltInRegistries.ITEM.getOptional(QUEST_BOOK).ifPresent(book -> kit.add(new ItemStack(book)));
        return kit;
    }

    private static ItemStack weapon(WeaponFamily family) {
        return new ItemStack(PathkindledItems.weapon(family, Tiers.WOOD));
    }
}
