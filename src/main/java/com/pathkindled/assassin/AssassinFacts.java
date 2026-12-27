package com.pathkindled.assassin;

import static com.pathkindled.skill.SkillFacts.Unit.BLOCKS;
import static com.pathkindled.skill.SkillFacts.Unit.DEGREES;
import static com.pathkindled.skill.SkillFacts.Unit.NUMBER;
import static com.pathkindled.skill.SkillFacts.Unit.SECONDS;

import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.CombatEvents;
import com.pathkindled.skill.SkillFacts;

final class AssassinFacts {
    private AssassinFacts() {}

    static void describe(String node, SkillFacts.Sheet sheet) {
        switch (node) {
            case "ambush" ->
                sheet.bonus("bonus_damage", AssassinNumbers.AMBUSH_BONUS)
                        .seconds("per_target", AssassinNumbers.AMBUSH_TICKS);
            case "exposed_target" -> sheet.bonus("critical_chance", AssassinNumbers.EXPOSED_CRITICAL);
            case "vanishing_trail" ->
                sheet.bonus("movement_speed", AssassinNumbers.TRAIL_SPEED)
                        .seconds("duration", AssassinNumbers.TRAIL_TICKS);
            case "shadow_step" ->
                sheet.bonus("bonus_damage", Assassin.STEP_BONUS)
                        .value("range", BLOCKS, AssassinAbilities.SHADOW_STEP_RANGE)
                        .seconds("bonus_window", AssassinAbilities.SHADOW_STEP_BONUS_TICKS);
            case "silent_arrival" -> sheet.bonus("critical_chance", AssassinNumbers.STEP_CRITICAL);
            case "shadow_return" -> sheet.seconds("use_window", AssassinAbilities.SHADOW_RETURN_TICKS);
            case "executioner" -> sheet.raisesBonus("bonus_damage", owned -> AssassinNumbers.stepBonus(owned, true));
            case "smoke_bomb" ->
                sheet.value("stealth", SECONDS, owned -> AssassinNumbers.smokeTicks(owned) / 20.0)
                        .bonus("movement_speed", AssassinNumbers.SMOKE_SPEED)
                        .value("radius", BLOCKS, AssassinNumbers::smokeRadius);
            case "dense_smoke" -> sheet.changes("radius", BLOCKS, AssassinNumbers::smokeRadius);
            case "long_night" -> sheet.changes("stealth", SECONDS, owned -> AssassinNumbers.smokeTicks(owned) / 20.0);
            case "thousand_cuts" ->
                sheet.damage("damage_per_cut", owned -> AssassinAbilities.CUT_DAMAGE_SHARE)
                        .value("cuts", NUMBER, AssassinAbilities.CUTS)
                        .value("range", BLOCKS, AssassinAbilities.CUTS_RANGE)
                        .value(
                                "duration",
                                SECONDS,
                                AssassinAbilities.CUTS * AssassinAbilities.CUT_INTERVAL_TICKS / 20.0);
            case "keen_echo" ->
                sheet.raisesDamage("last_cut", owned -> AssassinNumbers.cutShare(owned, AssassinAbilities.CUTS));
            case "single_target" -> sheet.bonus("bonus_damage", AssassinNumbers.SINGLE_TARGET_BONUS);
            case "lingering_trail" -> sheet.seconds("bleeding", Afflictions.BLEED_TICKS);
            case "silent_death" -> sheet.bonus("bonus_damage", AssassinNumbers.SILENT_DEATH_BONUS);
            case "venomous_shadow" -> sheet.value("poison_stacks", NUMBER, AssassinNumbers.VENOMOUS_SHADOW_STACKS);
            case "phantom_cuts" ->
                sheet.bonus("attack_speed", AssassinNumbers.PHANTOM_CUTS_SPEED)
                        .seconds("duration", AssassinAbilities.PHANTOM_CUTS_TICKS);
            case "night_hunter" ->
                sheet.bonus("bonus_damage", AssassinNumbers.NIGHT_HUNTER_BONUS)
                        .seconds("bonus_window", AssassinNumbers.NIGHT_HUNTER_TICKS)
                        .cooldown(AssassinNumbers.NIGHT_HUNTER_COOLDOWN);
            case "vanish" ->
                sheet.seconds("stealth", AssassinNumbers.VANISH_TICKS).cooldown(AssassinNumbers.VANISH_COOLDOWN);
            case "venom_tip", "venomous_rhythm" -> sheet.value("poison_stacks", NUMBER, 1);
            case "bleeding_cut" ->
                sheet.seconds("bleeding", Afflictions.BLEED_TICKS)
                        .seconds("per_target", AssassinNumbers.BLEEDING_CUT_TICKS);
            case "venom_harvest" ->
                sheet.value("mana_gain", NUMBER, AssassinNumbers.VENOM_HARVEST_MANA)
                        .cooldown(AssassinNumbers.VENOM_HARVEST_COOLDOWN);
            case "venom_dart" ->
                sheet.damage("damage", owned -> AssassinAbilities.DART_DAMAGE_SHARE)
                        .value("poison_stacks", NUMBER, AssassinNumbers::dartStacks)
                        .value("range", BLOCKS, AssassinAbilities.DART_RANGE);
            case "twin_fangs" -> sheet.changes("poison_stacks", NUMBER, AssassinNumbers::dartStacks);
            case "creeping_toxin" ->
                sheet.value("poison_stacks", NUMBER, 1).value("radius", BLOCKS, AssassinAbilities.DART_SPLASH_RADIUS);
            case "venomous_weapons" ->
                sheet.value("poison_per_hit", NUMBER, 1)
                        .value("duration", SECONDS, owned -> AssassinNumbers.coatingTicks(owned) / 20.0);
            case "lasting_mixture" ->
                sheet.changes("duration", SECONDS, owned -> AssassinNumbers.coatingTicks(owned) / 20.0);
            case "double_dose" -> sheet.changes("poison_stacks", NUMBER, AssassinNumbers::coatingFirstStacks);
            case "searing_essence" -> sheet.bonus("poison_damage", AssassinNumbers.SEARING_BONUS);
            case "plague_cloud" ->
                sheet.damage("damage_per_second", AssassinNumbers::cloudShare)
                        .value("poison_per_second", NUMBER, 1)
                        .bonus("enemy_damage", -AssassinAbilities.CLOUD_WEAKNESS)
                        .value("radius", BLOCKS, AssassinNumbers::cloudRadius)
                        .value("duration", SECONDS, owned -> AssassinNumbers.cloudTicks(owned) / 20.0);
            case "thick_miasma" -> sheet.changes("radius", BLOCKS, AssassinNumbers::cloudRadius);
            case "virulence" -> sheet.raisesDamage("damage_per_second", AssassinNumbers::cloudShare);
            case "lingering_plague" ->
                sheet.changes("duration", SECONDS, owned -> AssassinNumbers.cloudTicks(owned) / 20.0);
            case "blood_dance" ->
                sheet.value("mana_gain", NUMBER, AssassinNumbers.BLOOD_DANCE_MANA)
                        .cooldown(AssassinNumbers.BLOOD_DANCE_COOLDOWN);
            case "epidemic" ->
                sheet.value("poison_stacks", NUMBER, AssassinNumbers.EPIDEMIC_STACKS)
                        .value("range", BLOCKS, AssassinNumbers.EPIDEMIC_RANGE);
            case "distillation" -> sheet.bonus("bleed_damage", AssassinNumbers.DISTILLATION_BONUS);
            case "chain_epidemic" -> sheet.changes("targets", NUMBER, AssassinNumbers::epidemicTargets);
            case "third_strike" -> sheet.bonus("bonus_damage", Assassin.THIRD_STRIKE_BONUS);
            case "deadly_rhythm" ->
                sheet.bonus("speed_per_hit", AssassinNumbers.RHYTHM_SPEED)
                        .bonus("at_most", AssassinNumbers.RHYTHM_SPEED * Assassin.RHYTHM_MAX_STACKS);
            case "flow" ->
                sheet.value("mana_gain", NUMBER, AssassinNumbers.FLOW_MANA).cooldown(AssassinNumbers.FLOW_COOLDOWN);
            case "unbroken_chain" ->
                sheet.changes(
                        "combo_window",
                        SECONDS,
                        owned -> (CombatEvents.STREAK_WINDOW_TICKS + AssassinNumbers.comboBonusTicks(owned)) / 20.0);
            case "fan_of_blades" ->
                sheet.damage("damage", owned -> AssassinAbilities.FAN_DAMAGE_SHARE)
                        .value("blades", NUMBER, AssassinNumbers::fanBlades)
                        .value("range", BLOCKS, AssassinAbilities.FAN_RANGE)
                        .value("arc", DEGREES, AssassinNumbers::fanArc);
            case "wide_fan" ->
                sheet.changes("blades", NUMBER, AssassinNumbers::fanBlades)
                        .changes("arc", DEGREES, AssassinNumbers::fanArc);
            case "ricochet_edge" -> sheet.share("second_target", AssassinNumbers.RICOCHET_SHARE);
            case "piercing_tip" -> sheet.share("second_target", AssassinNumbers.PIERCE_SHARE);
            case "blade_waltz" ->
                sheet.damage("damage", owned -> AssassinAbilities.WALTZ_DAMAGE_SHARE)
                        .value("distance", BLOCKS, AssassinNumbers::waltzDistance)
                        .bonus("attack_speed", AssassinAbilities.WALTZ_SPEED)
                        .seconds("speed_duration", AssassinAbilities.WALTZ_SPEED_TICKS);
            case "long_stride" -> sheet.changes("distance", BLOCKS, AssassinNumbers::waltzDistance);
            case "razor_wake" -> sheet.seconds("bleeding", Afflictions.BLEED_TICKS);
            case "death_lotus" ->
                sheet.damage("damage_per_wave", owned -> AssassinAbilities.LOTUS_DAMAGE_SHARE)
                        .value("waves", NUMBER, AssassinAbilities.LOTUS_WAVES)
                        .value("radius", BLOCKS, AssassinNumbers::lotusRadius);
            case "wide_petals" -> sheet.changes("radius", BLOCKS, AssassinNumbers::lotusRadius);
            case "inner_ring", "outer_ring" -> sheet.bonus("bonus_damage", AssassinNumbers.RING_FACTOR - 1.0F);
            case "cross_cut" ->
                sheet.share("second_target", Assassin.CROSS_CUT_SHARE)
                        .value("range", BLOCKS, AssassinNumbers.CROSS_CUT_RANGE);
            case "shadow_dance" ->
                sheet.seconds("cooldown_cut", AssassinNumbers.SHADOW_DANCE_TICKS)
                        .cooldown(AssassinNumbers.SHADOW_DANCE_COOLDOWN);
            case "tempest" -> sheet.raisesBonus("bonus_damage", owned -> AssassinNumbers.thirdStrikeBonus(owned, true));
            case "steel_ring" -> sheet.changes("targets", NUMBER, AssassinNumbers::crossCutTargets);
            default -> {}
        }
    }
}
