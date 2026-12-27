package com.pathkindled.combat;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.skill.SkillLedger;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public final class CombatModifiers {
    private static final Map<ResourceLocation, List<CombatModifier>> BY_SKILL = new ConcurrentHashMap<>();

    private record Worn(Predicate<Player> by, CombatModifier modifier) {}

    private static final List<Worn> WORN = new CopyOnWriteArrayList<>();

    private CombatModifiers() {}

    public static void register(ResourceLocation skill, CombatModifier modifier) {
        BY_SKILL.computeIfAbsent(skill, id -> new CopyOnWriteArrayList<>()).add(modifier);
    }

    public static void registerWorn(Predicate<Player> by, CombatModifier modifier) {
        WORN.add(new Worn(by, modifier));
    }

    public static void unregister(ResourceLocation skill) {
        BY_SKILL.remove(skill);
    }

    static void modifyAbility(Player player, WeaponAbility ability, AbilityParameters parameters) {
        forOwned(player, (modifier, rank) -> modifier.modifyAbility(player, rank, ability, parameters));
    }

    static void forOwned(Player player, BiConsumer<CombatModifier, Integer> call) {
        for (Worn worn : WORN) {
            if (worn.by().test(player)) {
                call.accept(worn.modifier(), 1);
            }
        }
        if (BY_SKILL.isEmpty()) {
            return;
        }
        SkillLedger ledger = player.getData(CharacterAttachments.CHARACTER).skills();
        BY_SKILL.forEach((skill, modifiers) -> {
            int rank = ledger.rank(skill);
            if (rank > 0) {
                modifiers.forEach(modifier -> call.accept(modifier, rank));
            }
        });
    }
}
