package com.pathkindled.classes;

import static com.pathkindled.kit.Param.*;
import static com.pathkindled.kit.Passive.Trigger;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.combat.Dashes;
import com.pathkindled.combat.Rushes;
import com.pathkindled.kit.Cast;
import com.pathkindled.kit.ClassKit;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitAttributes;
import com.pathkindled.kit.Passive.Kind;
import com.pathkindled.kit.Vfx;
import com.pathkindled.kit.Vfx.Shape;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Barbarian {
    static final double OATH_PRICE = 0.12;

    private Barbarian() {}

    public static ClassKit create() {
        ClassKit kit = new ClassKit(CharacterClass.BARBARIAN, Flavor.BLOOD);
        savage(kit);
        bloodrager(kit);
        devastator(kit);
        return kit;
    }

    private static void savage(ClassKit kit) {
        kit.ability("frenzy", Flavor.BLOOD, 25, 8)
                .with(DAMAGE, 0.45)
                .with(STRIKES, 4)
                .with(RANGE, 3.4)
                .with(ARC, 100)
                .up("endless_claws", STRIKES, 1)
                .up("ragged_cuts", BLEED, 3)
                .gesture("frenzy", 4)
                .does(cast -> claw(cast, 0));
        kit.ability("predators_rush", Flavor.BLOOD, 35, 15)
                .with(DAMAGE, 0.7)
                .with(DISTANCE, 8)
                .with(HASTE, 0.20, 4)
                .up("hot_pursuit", HASTE, 0.10)
                .up("on_the_hunt", SPEED, 0.20, 4)
                .up("long_charge", DISTANCE, 3)
                .gesture("predators_rush", 3)
                .onStart(cast -> Dashes.leaveSaddle(cast.player))
                .does(Barbarian::rush);
        kit.ability("rampage", Flavor.BLOOD, 90, 95)
                .with(DAMAGE, 0.8)
                .with(RADIUS, 5)
                .with(HASTE, 0.35, 10)
                .with(MIGHT, 0.15, 10)
                .up("unending_rage", HASTE_TIME, 3)
                .up("unending_rage", MIGHT_TIME, 3)
                .up("red_haze", MIGHT, 0.10)
                .up("numb_to_pain", GUARD, 0.15, 10)
                .gesture("rampage", 4)
                .onStart(cast -> Fx.RAGE_GATHERS.on(cast.level, cast.player, 1.0, 6))
                .does(cast -> {
                    Vec3 at = cast.player.position();
                    cast.self();
                    cast.show(Shape.SPIKES, at, cast.get(RADIUS) * 0.7, 14);
                    cast.show(Shape.BURST, at.add(0.0, 1.4, 0.0), 2.2, 9);
                    Fx.RAMPAGE.on(cast.level, cast.player, 1.0, cast.ticks(HASTE_TIME));
                    cast.around(cast.middle()).forEach(cast::hit);
                });
        kit.passive("rising_fury", Trigger.BASIC).stack(KitAttributes.ATTACK_SPEED, 0.03, 6, 3);
        kit.passive("third_claw", Trigger.BASIC).every(3).then(Kind.DAMAGE, 0.20);
        kit.passive("scent_of_prey", Trigger.KILL).buff(KitAttributes.MOVEMENT_SPEED, 0.20, 3);
        kit.passive("adrenaline", Trigger.CAST).buff(KitAttributes.ATTACK_SPEED, 0.10, 3);
        kit.passive("raw_wounds", Trigger.BASIC).bleeding().then(Kind.DAMAGE, 0.12);
        kit.passive("unstoppable", Trigger.HURT).cooldown(12).then(Kind.CLEANSE, 1);
        kit.passive("blood_rush", Trigger.BASIC).every(5).then(Kind.COOLDOWN, 1);
        kit.passive("throat_biter", Trigger.ANY_HIT).targetBelow(0.35).then(Kind.DAMAGE, 0.22);
    }

    private static void rush(Cast cast) {
        Set<LivingEntity> struck = new HashSet<>();
        cast.player
                .getData(CharacterAttachments.KIT)
                .buff(cast.player, Pathkindled.id("rush_step"), Attributes.STEP_HEIGHT, 0.75, 24);
        cast.self();
        Fx.PREDATORS_RUSH.on(cast.level, cast.player, 1.0, (int) Math.ceil(cast.get(DISTANCE) / Rushes.SPEED));
        Rushes.run(
                cast.player,
                cast.forward(),
                cast.get(DISTANCE),
                (from, to, tick) -> {
                    cast.alongLine(from.add(0.0, 0.8, 0.0), to.add(0.0, 0.8, 0.0), 1.1).stream()
                            .filter(struck::add)
                            .forEach(cast::hit);
                    if (tick % 4 == 0) {
                        Fx.RUSH_STEP.at(cast.level, to, cast.player.getYRot(), 1.0, 18, tick / 4);
                    }
                },
                end -> {
                    Vfx.animate(cast.player, "predators_stop");
                    cast.later(
                            2,
                            () -> Fx.RUSH_STOP.at(cast.level, cast.player.position(), cast.player.getYRot(), 1.0, 26));
                });
    }

    private static float away(Player from, LivingEntity victim) {
        return (float) Math.toDegrees(Math.atan2(from.getX() - victim.getX(), victim.getZ() - from.getZ()));
    }

    private static void claw(Cast cast, int index) {
        Fx.FRENZY_CLAW.on(cast.level, cast.player, cast.get(RANGE), 11, index);
        for (LivingEntity enemy : cast.inFront()) {
            if (cast.hit(enemy)) {
                Fx.FRENZY_HIT.on(cast.level, enemy, 1.0, 10, cast.player.getYRot(), index);
            }
        }
        if (index + 1 < cast.count(STRIKES)) {
            if (index == 3) {
                Vfx.animate(cast.player, "frenzy_fifth");
            }
            cast.later(4, () -> claw(cast, index + 1));
        }
    }

    private static void bloodrager(ClassKit kit) {
        kit.ability("blood_cleave", Flavor.BLOOD, 22, 8)
                .with(DAMAGE, 1.0)
                .with(RANGE, 3.6)
                .with(ARC, 130)
                .with(LEECH, 0.05)
                .up("deeper_draught", LEECH, 0.03)
                .up("cull_the_weak", EXECUTE, 0.30)
                .up("gushing_wounds", BLEED, 4)
                .gesture("blood_cleave", 7)
                .onStart(cast -> Fx.BLOOD_CLEAVE.on(cast.level, cast.player, cast.get(RANGE), 30))
                .does(cast -> {
                    for (LivingEntity enemy : cast.inFront()) {
                        if (cast.hit(enemy)) {
                            Fx.BLOOD_HIT.between(cast.level, enemy, cast.player, 1.0, 20, 0);
                        }
                    }
                });
        kit.ability("blood_oath", Flavor.BLOOD, 20, 20)
                .with(MIGHT, 0.25, 8)
                .up("heavier_price", MIGHT, 0.10)
                .up("blood_ward", BARRIER, 0.15, 8)
                .gesture("blood_oath", 5)
                .does(cast -> {
                    // a price and not damage: it cannot kill and nothing reacts to it
                    cast.player.setHealth(Math.max(1.0F, (float) (cast.player.getHealth() * (1.0 - OATH_PRICE))));
                    cast.self();
                    Fx.BLOOD_OATH.on(cast.level, cast.player, 1.0, cast.ticks(MIGHT_TIME));
                });
        kit.special("blood_oath", sheet -> sheet.share("health_cost", OATH_PRICE));
        kit.ability("crimson_harvest", Flavor.BLOOD, 95, 100)
                .with(DAMAGE, 1.6)
                .with(RADIUS, 6)
                .with(PUSH, 2.5)
                .with(MEND, 0.10)
                .up("red_horizon", RADIUS, 1.5)
                .up("feast", MEND, 0.06)
                .up("crimson_tide", BLEED, 8)
                .gesture("crimson_harvest", 8)
                .onStart(cast -> Fx.CRIMSON_HARVEST.on(cast.level, cast.player, cast.get(RADIUS), 64))
                .does(cast -> {
                    double missing = 1.0 - cast.player.getHealth() / cast.player.getMaxHealth();
                    boolean struck = false;
                    for (LivingEntity enemy : cast.around(cast.middle())) {
                        if (cast.hit(enemy, DAMAGE, 1.0 + missing)) {
                            Fx.HARVEST_HIT.on(cast.level, enemy, 1.0, 24, away(cast.player, enemy));
                            struck = true;
                        }
                    }
                    if (struck) {
                        cast.self();
                    }
                });
        kit.passive("pain_to_power", Trigger.HURT).blow().stack(KitAttributes.ATTACK_DAMAGE, 0.04, 4, 5);
        kit.passive("thick_blood", Trigger.HURT).selfBelow(0.35).then(Kind.LESS, 0.12);
        kit.passive("thirst", Trigger.BASIC).critical().cooldown(1).then(Kind.LEECH, 0.08);
        kit.passive("red_mist", Trigger.BASIC).critical().perTarget(4).then(Kind.BLEED, 4);
        kit.passive("boiling_blood", Trigger.HURT).cooldown(1).then(Kind.MANA, 4);
        kit.passive("last_stand", Trigger.HURT)
                .selfBelow(0.25)
                .cooldown(60)
                .buff(KitAttributes.ATTACK_DAMAGE, 0.25, 6)
                .then(Kind.GUARD, 0.20, 6);
        kit.passive("death_wish", Trigger.ANY_HIT)
                .more(moment -> Math.min(
                        WISH_MOST,
                        WISH
                                / WISH_STEP
                                * (1.0
                                        - moment.player().getHealth()
                                                / moment.player().getMaxHealth())))
                .tells(sheet -> sheet.bonus("bonus_per_missing", WISH).bonus("at_most", WISH_MOST));
        kit.passive("blood_feast", Trigger.KILL).cooldown(2).then(Kind.MEND, 0.05);
    }

    private static void devastator(ClassKit kit) {
        kit.ability("skull_crusher", Flavor.EARTH, 30, 9)
                .with(DAMAGE, 1.2)
                .with(RANGE, 3.4)
                .with(ARC, 60)
                .with(SUNDER, 0.25, 5)
                .up("lasting_dent", SUNDER_TIME, 3)
                .up("ringing_skull", STUN, 0.75)
                .gesture("skull_crusher", 7)
                .does(cast -> {
                    Fx.SKULL_CRUSHER.at(
                            cast.level,
                            cast.ground(
                                    cast.player.position().add(cast.forward().scale(1.9))),
                            cast.player.getYRot(),
                            1.0,
                            26);
                    for (LivingEntity enemy : cast.inFront()) {
                        if (cast.hit(enemy)) {
                            Fx.SKULL_HIT.on(cast.level, enemy, 1.0, 24, cast.player.getYRot());
                        }
                    }
                });
        kit.ability("ground_rupture", Flavor.EARTH, 40, 16)
                .with(DAMAGE, 0.9)
                .with(RANGE, 9)
                .with(SLOW, 0.40, 2)
                .up("long_rupture", RANGE, 4)
                .up("jaws_of_earth", ROOT, 1.0)
                .gesture("ground_rupture", 7)
                .does(cast -> {
                    Vec3 from = cast.player.position(), forward = cast.forward();
                    Fx.GROUND_RUPTURE.line(cast.level, from, from.add(forward.scale(cast.get(RANGE))), 1.0, 40);
                    Set<LivingEntity> struck = new HashSet<>();
                    int parts = (int) Math.ceil(cast.get(RANGE) / 3.0);
                    for (int part = 0; part < parts; part++) {
                        double near = part * 3.0, far = Math.min(cast.get(RANGE), near + 3.0);
                        Runnable open = () -> cast
                                .alongLine(
                                        from.add(forward.scale(near)).add(0.0, 0.6, 0.0),
                                        from.add(forward.scale(far)).add(0.0, 0.6, 0.0),
                                        1.1)
                                .stream()
                                .filter(struck::add)
                                .forEach(cast::hit);
                        if (part == 0) {
                            open.run();
                        } else {
                            cast.later(part * 2, open);
                        }
                    }
                });
        kit.ability("cataclysm", Flavor.EARTH, 100, 100)
                .with(DAMAGE, 1.9)
                .with(RADIUS, 7)
                .with(STUN, 1.0)
                .with(WAVES, 1)
                .up("crater", RADIUS, 2)
                .up("broken_world", EXPOSE, 0.15, 6)
                .up("second_impact", WAVES, 1)
                .gesture("cataclysm", 9)
                .onStart(cast -> {
                    Vec3 forward = cast.forward();
                    Dashes.leap(cast.player, new Vec3(forward.x * 0.35, 1.05, forward.z * 0.35));
                    Fx.CATACLYSM.on(cast.level, cast.player, cast.get(RADIUS), 80);
                })
                .does(cast -> crash(cast, 40));
        kit.passive("heavy_hand", Trigger.BASIC)
                .melee()
                .paused(1.5)
                .then(Kind.DAMAGE, 0.25)
                .then(Kind.PUSH, 0.8);
        kit.passive("crumbling_plates", Trigger.BASIC).every(3).then(Kind.SUNDER, 0.15, 4);
        kit.passive("shockwave", Trigger.BASIC)
                .critical()
                .cooldown(1)
                .splash(0.40, 3)
                .of(Flavor.EARTH);
        kit.passive("momentum", Trigger.ABILITY).then(Kind.DAMAGE, 0.08);
        kit.passive("rooted_stance", Trigger.HURT).buff(KitAttributes.KNOCKBACK_RESISTANCE, 0.60, 3);
        kit.passive("demolisher", Trigger.ANY_HIT).sundered().then(Kind.DAMAGE, 0.12);
        kit.passive("rubble_skin", Trigger.CAST).then(Kind.BARRIER, 0.05, 4);
        kit.passive("titan", Trigger.HURT).selfAbove(0.80).then(Kind.LESS, 0.15);
        kit.passive("crushing_end", Trigger.ABILITY).hindered().then(Kind.DAMAGE, 0.20);
    }

    private static void crash(Cast cast, int patience) {
        if (!cast.player.onGround() && patience > 0) {
            if (cast.player.getDeltaMovement().y < 0.0) {
                cast.player.setDeltaMovement(cast.player.getDeltaMovement().multiply(1.0, 1.4, 1.0));
                cast.player.hurtMarked = true;
            }
            cast.player.fallDistance = 0.0F;
            cast.later(1, () -> crash(cast, patience - 1));
            return;
        }
        cast.player.fallDistance = 0.0F;
        shake(cast, cast.player.position(), 0);
    }

    private static void shake(Cast cast, Vec3 at, int index) {
        double strength = index == 0 ? 1.0 : 0.5;
        if (index == 0) {
            Fx.CATACLYSM_LAND.on(cast.level, cast.player, cast.get(RADIUS), 110);
        } else {
            Fx.CATACLYSM_LAND.at(cast.level, at, cast.player.getYRot(), cast.get(RADIUS), 60, index);
        }
        cast.around(at).forEach(enemy -> cast.hit(enemy, DAMAGE, strength));
        if (index + 1 < cast.count(WAVES)) {
            cast.later(16, () -> shake(cast, at, index + 1));
        }
    }

    private static final double WISH = 0.01, WISH_STEP = 0.03, WISH_MOST = 0.25;
}
