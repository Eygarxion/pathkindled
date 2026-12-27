package com.pathkindled.assassin;

import com.pathkindled.combat.Afflictions;
import com.pathkindled.skill.Owned;
import net.minecraft.world.entity.player.Player;

public final class AssassinNumbers {
    public static final float PIERCE_SHARE = 0.6F;
    public static final float RICOCHET_SHARE = 0.5F;
    public static final double SMOKE_SPEED = 0.25;
    public static final float STEP_CRITICAL = 0.10F;
    public static final float EXECUTIONER_BONUS = 0.25F;
    public static final float SEARING_BONUS = 0.20F;
    public static final float KEEN_ECHO_BONUS = 0.40F;
    public static final float SINGLE_TARGET_BONUS = 0.15F;
    public static final float RING_FACTOR = 1.2F;
    public static final double RING_DISTANCE = 3.0;

    public static final float AMBUSH_BONUS = 0.20F;
    public static final int AMBUSH_TICKS = 100;
    public static final float EXPOSED_CRITICAL = 0.05F;
    public static final double TRAIL_SPEED = 0.15;
    public static final int TRAIL_TICKS = 40;
    public static final float SILENT_DEATH_BONUS = 0.15F;
    public static final int VENOMOUS_SHADOW_STACKS = 2;
    public static final double PHANTOM_CUTS_SPEED = 0.15;
    public static final float NIGHT_HUNTER_BONUS = 0.30F;
    public static final int NIGHT_HUNTER_TICKS = 60;
    public static final int NIGHT_HUNTER_COOLDOWN = 120;
    public static final int VANISH_TICKS = 40;
    public static final int VANISH_COOLDOWN = 240;
    public static final int BLEEDING_CUT_TICKS = 80;
    public static final float VENOM_HARVEST_MANA = 8.0F;
    public static final int VENOM_HARVEST_COOLDOWN = 40;
    public static final float BLOOD_DANCE_MANA = 2.0F;
    public static final int BLOOD_DANCE_COOLDOWN = 20;
    public static final int EPIDEMIC_STACKS = 2;
    public static final double EPIDEMIC_RANGE = 4.0;
    public static final float DISTILLATION_BONUS = 0.40F;
    public static final double RHYTHM_SPEED = 0.02;
    public static final float FLOW_MANA = 5.0F;
    public static final int FLOW_COOLDOWN = 40;
    public static final double CROSS_CUT_RANGE = 3.0;
    public static final int SHADOW_DANCE_TICKS = 20;
    public static final int SHADOW_DANCE_COOLDOWN = 40;

    private AssassinNumbers() {}

    public static Owned of(Player player) {
        return node -> AssassinAbilities.owns(player, node);
    }

    public static float stepBonus(Owned owned, boolean lowTarget) {
        return Assassin.STEP_BONUS + (lowTarget && owned.has("executioner") ? EXECUTIONER_BONUS : 0.0F);
    }

    public static int fanBlades(Owned owned) {
        return owned.has("wide_fan") ? 7 : 5;
    }

    public static float fanArc(Owned owned) {
        return owned.has("wide_fan") ? 80.0F : 60.0F;
    }

    public static float smokeRadius(Owned owned) {
        return AssassinAbilities.SMOKE_RADIUS + (owned.has("dense_smoke") ? 1.0F : 0.0F);
    }

    public static int smokeTicks(Owned owned) {
        return AssassinAbilities.SMOKE_TICKS + (owned.has("long_night") ? 20 : 0);
    }

    public static int dartStacks(Owned owned) {
        return owned.has("twin_fangs") ? 3 : 2;
    }

    public static int dartSplashStacks(Owned owned) {
        return owned.has("creeping_toxin") ? 1 : 0;
    }

    public static float cloudRadius(Owned owned) {
        return owned.has("thick_miasma") ? 6.5F : 5.0F;
    }

    public static float cloudShare(Owned owned) {
        return owned.has("virulence") ? 0.55F : 0.35F;
    }

    public static int cloudTicks(Owned owned) {
        return owned.has("lingering_plague") ? 220 : 160;
    }

    public static float waltzDistance(Owned owned) {
        return owned.has("long_stride") ? 9.0F : 6.0F;
    }

    public static int waltzBleedTicks(Owned owned) {
        return owned.has("razor_wake") ? Afflictions.BLEED_TICKS : 0;
    }

    public static int coatingTicks(Owned owned) {
        return AssassinAbilities.COATING_TICKS + (owned.has("lasting_mixture") ? 40 : 0);
    }

    public static int coatingFirstStacks(Owned owned) {
        return owned.has("double_dose") ? 2 : 1;
    }

    public static float coatingPoisonBonus(Owned owned) {
        return owned.has("searing_essence") ? SEARING_BONUS : 0.0F;
    }

    public static float cutBonus(Owned owned, int cut) {
        float bonus = 0.0F;
        if (cut == AssassinAbilities.CUTS && owned.has("keen_echo")) {
            bonus += KEEN_ECHO_BONUS;
        }
        if (cut > AssassinAbilities.CUTS - 5 && owned.has("single_target")) {
            bonus += SINGLE_TARGET_BONUS;
        }
        return bonus;
    }

    public static double cutShare(Owned owned, int cut) {
        return AssassinAbilities.CUT_DAMAGE_SHARE * (1.0 + cutBonus(owned, cut));
    }

    public static float lotusRadius(Owned owned) {
        return AssassinAbilities.LOTUS_RADIUS + (owned.has("wide_petals") ? 1.0F : 0.0F);
    }

    public static float lotusFactor(Owned owned, boolean near) {
        return near && owned.has("inner_ring") || !near && owned.has("outer_ring") ? RING_FACTOR : 1.0F;
    }

    public static float thirdStrikeBonus(Owned owned, boolean fullRhythm) {
        return fullRhythm && owned.has("tempest") ? Assassin.TEMPEST_BONUS : Assassin.THIRD_STRIKE_BONUS;
    }

    public static int crossCutTargets(Owned owned) {
        return owned.has("steel_ring") ? 3 : 1;
    }

    public static int epidemicTargets(Owned owned) {
        return owned.has("chain_epidemic") ? 3 : 1;
    }

    public static int comboBonusTicks(Owned owned) {
        return owned.has("unbroken_chain") ? 20 : 0;
    }
}
