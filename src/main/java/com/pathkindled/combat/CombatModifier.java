package com.pathkindled.combat;

import net.minecraft.world.entity.player.Player;

public interface CombatModifier {
    default void modifyAbility(Player player, int rank, WeaponAbility ability, AbilityParameters parameters) {}

    default void modifyDamage(CombatHit hit, int rank) {}

    // Damage dealt from here is SECONDARY and is not reported again, so effects cannot trigger each other in a loop.
    default void afterHit(CombatHit hit, int rank) {}
}
