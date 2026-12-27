package com.pathkindled.classes;

import static com.pathkindled.kit.Param.*;
import static com.pathkindled.kit.Passive.Trigger;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.combat.CombatMarks;
import com.pathkindled.combat.Powers;
import com.pathkindled.combat.Targeting;
import com.pathkindled.combat.Zones;
import com.pathkindled.kit.AbilitySpec.Aim;
import com.pathkindled.kit.Cast;
import com.pathkindled.kit.ClassKit;
import com.pathkindled.kit.Dots;
import com.pathkindled.kit.Echo;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitAttributes;
import com.pathkindled.kit.KitBolt;
import com.pathkindled.kit.KitBolt.Look;
import com.pathkindled.kit.KitEvents;
import com.pathkindled.kit.Passive;
import com.pathkindled.kit.Passive.Kind;
import com.pathkindled.kit.Vfx;
import com.pathkindled.kit.Vfx.Shape;
import com.pathkindled.resource.Resources;
import com.pathkindled.skill.SkillFacts;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class Archer {
    public static final double BREATH_SLOW = 0.12;
    private static final int RAIN_FALL = 7;

    private Archer() {}

    public static ClassKit create() {
        ClassKit kit = new ClassKit(CharacterClass.ARCHER, Flavor.HUNT);
        sharpshooter(kit);
        hunter(kit);
        windArcher(kit);
        return kit;
    }

    private static void sharpshooter(ClassKit kit) {
        kit.ability("piercing_shot", Flavor.HUNT, 25, 7)
                .with(DAMAGE, 1.2)
                .with(PIERCE, 2)
                .up("run_through", PIERCE, 3)
                .up("bodkin_point", SUNDER, 0.20, 5)
                .up("merciful_end", EXECUTE, 0.30)
                .gesture("piercing_shot", 6)
                .does(cast -> {
                    cast.bolt(Look.BODKIN)
                            .size(1.2)
                            .life(16)
                            .onHit((bolt, victim) -> {
                                if (cast.hit(victim)) {
                                    Vec3 way = bolt.getDeltaMovement().normalize(), at = bolt.position();
                                    Fx.PIERCING_HIT.line(cast.level, at, at.add(way), 1.0, 8);
                                }
                            })
                            .shoot(cast.player, 3.0, 0.0);
                    Fx.PIERCING_SHOT.line(cast.level, hand(cast), hand(cast).add(cast.player.getLookAngle()), 1.0, 9);
                });
        kit.ability("hold_breath", Flavor.HUNT, 30, 15)
                .with(EMPOWER, 0.45, 6)
                .up("absolute_calm", EMPOWER, 0.15)
                .up("new_position", AFTER_SHOT, 0.20, 3)
                .windup(1)
                .does(cast -> {
                    cast.self();
                    cast.player
                            .getData(CharacterAttachments.KIT)
                            .holdBreath(
                                    cast.player,
                                    BREATH_SLOW,
                                    cast.ticks(EMPOWER_TIME),
                                    cast.get(AFTER_SHOT),
                                    cast.ticks(AFTER_SHOT_TIME));
                    Fx.HOLD_BREATH.on(cast.level, cast.player, 1.0, cast.ticks(EMPOWER_TIME));
                });
        kit.ability("deadeye", Flavor.HUNT, 95, 95)
                .with(DAMAGE, 3.0)
                .with(RANGE, 40)
                .up("heartseeker", EXECUTE, 0.40)
                .up("ricochet", BOUNCES, 2)
                .up("patient_hunter", MANA_BACK, 35)
                .aimed(Aim.ENEMY)
                .gesture("deadeye", 40)
                .onStart(cast -> {
                    Fx.DEADEYE_AIM.on(cast.level, cast.target, 1.0, 45);
                    Fx.DEADEYE_DRAWN.between(cast.level, cast.player, cast.target, 1.0, 40, 0);
                })
                .does(cast -> {
                    LivingEntity target = cast.target;
                    Vec3 chest = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0),
                            from = cast.player.getEyePosition().add(0.0, -0.2, 0.0);
                    if (!target.isAlive()
                            || target.level() != cast.player.level()
                            || !Targeting.isVisible(cast.player, from, chest)) {
                        cast.sound(SoundEvents.DISPENSER_FAIL, 0.7, 1.0);
                        return;
                    }
                    cast.line(Shape.BEAM, from.add(cast.player.getLookAngle()), chest, 0.42, 14);
                    cast.line(Shape.TRAIL, from.add(0.0, -0.8, 0.0), chest.add(0.0, -0.9, 0.0), 0.25, 18);
                    Fx.DEADEYE_HIT.from(cast.level, target, from, cast.player.getYRot(), 1.0, 30);
                    cast.hit(target);
                    cast.self();
                    Vec3 last = chest;
                    for (LivingEntity next : Targeting.nearest(cast.player, target, 9.0, cast.count(BOUNCES))) {
                        Vec3 to = next.position().add(0.0, next.getBbHeight() * 0.6, 0.0);
                        cast.line(Shape.BEAM, last, to, 0.25, 12);
                        Fx.DEADEYE_HIT.on(cast.level, next, 0.6, 12);
                        cast.hit(next, DAMAGE, 0.5);
                        last = to;
                    }
                });
        kit.passive("long_shot", Trigger.BASIC).farther(12).then(Kind.DAMAGE, 0.15);
        kit.passive("steady_breath", Trigger.BASIC).unhurtFor(4).then(Kind.CRITICAL, 0.08);
        kit.passive("weak_spot", Trigger.BASIC)
                .sharper(moment -> SPOT * moment.state().inRow(SPOTTED, moment.other(), moment.now(), SPOT_TICKS))
                .does((made, moment) -> {
                    if (moment.hit().critical()) {
                        moment.state().endRow(SPOTTED);
                    } else {
                        moment.state().addToRow(SPOTTED, moment.other(), moment.now(), SPOT_TICKS, SPOTS);
                    }
                })
                .tells(sheet -> sheet.bonus("critical_chance", SPOT)
                        .bonus("at_most", SPOT * SPOTS)
                        .seconds("combo_window", SPOT_TICKS));
        kit.passive("flawless", Trigger.BASIC)
                .arrow()
                .does((made, moment) -> {
                    moment.hit().missile().addTag(KitEvents.STRUCK);
                    if (moment.state().gather(UNBROKEN, moment.now(), UNBROKEN_TICKS, UNBROKEN_FROM) >= UNBROKEN_FROM
                            && moment.state().tryUse(UNBROKEN, moment.now(), 20)) {
                        Resources.restore(moment.player(), UNBROKEN_MANA);
                    }
                })
                .tells(sheet -> sheet.value("mana_gain", SkillFacts.Unit.NUMBER, UNBROKEN_MANA)
                        .cooldown(20));
        kit.passive("flawless", Trigger.MISS)
                .does((made, moment) -> moment.state().letGo(UNBROKEN, moment.now()));
        kit.passive("opening_shot", Trigger.BASIC).targetAbove(0.80).then(Kind.DAMAGE, 0.15);
        kit.passive("reposition", Trigger.CAST).buff(KitAttributes.DRAWING_SPEED, 0.50, 3);
        kit.passive("rapid_judgment", Trigger.BASIC).critical().cooldown(2).then(Kind.COOLDOWN, 1);
        kit.passive("last_arrow", Trigger.ANY_HIT)
                .fallsBelow(0.35)
                .perTarget(12)
                .then(Kind.ROOT, 0.75)
                .onto("last_arrow", 3);
        kit.passive("last_arrow", Trigger.BASIC)
                .arrow()
                .under("last_arrow")
                .then(Kind.DAMAGE, 0.20)
                .tells(sheet -> sheet.value("duration", SkillFacts.Unit.SECONDS, 3));
    }

    private static void hunter(ClassKit kit) {
        kit.ability("snare_trap", Flavor.HUNT, 25, 9)
                .with(DAMAGE, 0.9)
                .with(RADIUS, 2.5)
                .with(ROOT, 1.5)
                .with(LIFE, 20)
                .up("iron_jaws", ROOT, 0.5)
                .up("serrated_jaws", BLEED, 5)
                .gesture("snare_trap", 9)
                .does(cast -> {
                    Vec3 here = cast.player.position(),
                            ahead = here.add(cast.forward().scale(0.7)),
                            at =
                                    cast.ground(
                                            Targeting.isVisible(
                                                            cast.player,
                                                            here.add(0.0, 0.6, 0.0),
                                                            ahead.add(0.0, 0.6, 0.0))
                                                    ? ahead
                                                    : here);
                    Fx.TRAP_SET.at(cast.level, at, cast.player.getYRot(), 1.0, cast.ticks(LIFE));
                    waitForPrey(cast, at, cast.ticks(LIFE) / 2);
                });
        kit.ability("hunters_mark", Flavor.HUNT, 25, 14)
                .shot()
                .with(DAMAGE, 0.6)
                .with(RANGE, 32)
                .with(EXPOSE, 0.12, 8)
                .with(TARGETS, 1)
                .up("marked_for_death", EXPOSE, 0.05)
                .up("nowhere_to_run", SLOW, 0.25, 4)
                .up("whole_herd", TARGETS, 2)
                .aimed(Aim.ENEMY)
                .gesture("hunters_mark", 5)
                .does(cast -> cast.bolt(Look.MARK_ARROW)
                        .size(1.0)
                        .life(30)
                        .homing(cast.target)
                        .onHit((bolt, victim) -> {
                            if (cast.hurtOnly(victim, DAMAGE)) {
                                mark(cast, victim);
                                Targeting.nearest(cast.player, victim, 7.0, cast.count(TARGETS) - 1)
                                        .forEach(near -> mark(cast, near));
                            }
                        })
                        .shoot(cast.player, 2.4, 0.0));
        kit.ability("arrow_rain", Flavor.HUNT, 95, 90)
                .with(PER_SECOND, 0.75)
                .with(RANGE, 28)
                .with(RADIUS, 5)
                .with(DURATION, 5)
                .with(SLOW, 0.30, 1.5)
                .up("darkened_sky", RADIUS, 1.5)
                .up("endless_quiver", DURATION, 2)
                .up("broadheads", BLEED, 4)
                .gesture("arrow_rain", 8)
                .onStart(cast -> Fx.RAIN_DRAWN.on(cast.level, cast.player, 1.0, 10))
                .does(cast -> {
                    Vec3 at = cast.spot(cast.get(RANGE)), hand = hand(cast);
                    Fx.ARROW_RAIN_SHOT.line(
                            cast.level,
                            hand,
                            hand.add(cast.forward().scale(0.35)).add(0.0, 1.0, 0.0),
                            1.0,
                            14);
                    Fx.ARROW_RAIN.at(cast.level, at, 0.0F, cast.get(RADIUS), cast.ticks(DURATION) + RAIN_FALL + 30);
                    cast.later(
                            RAIN_FALL,
                            () -> Zones.open(
                                    "arrow_rain",
                                    cast.player,
                                    at,
                                    cast.ticks(DURATION),
                                    20,
                                    (level, owner, center) ->
                                            cast.around(center).forEach(enemy -> cast.hit(enemy, PER_SECOND, 1.0))));
                });
        kit.passive("cornered_prey", Trigger.ANY_HIT).hindered().then(Kind.DAMAGE, 0.12);
        kit.passive("barbed_arrows", Trigger.BASIC).every(3).then(Kind.BLEED, 4);
        kit.passive("crippling_shot", Trigger.BASIC).critical().then(Kind.SLOW, 0.30, 3);
        kit.passive("tracker", Trigger.BASIC).marked().then(Kind.DAMAGE, 0.12);
        kit.passive("quarry", Trigger.BASIC).targetAbove(0.90).then(Kind.MARK, 8);
        kit.passive("trophy", Trigger.DEATH)
                .marked()
                .cooldown(1)
                .then(Kind.MANA, 18)
                .does((made, moment) -> Fx.SOUL_WISP.between(
                        moment.level(), moment.other(), moment.player(), 1.0, 14, Flavor.HUNT.ordinal()));
        kit.passive("apex_hunter", Trigger.ABILITY)
                .marked()
                .then(Kind.DAMAGE, 0.15)
                .does(Archer::renewMark)
                .tells(sheet -> sheet.value("renewals", SkillFacts.Unit.NUMBER, RENEWALS));
        kit.passive("master_trapper", Trigger.ABILITY).then(Kind.SLOW, 0.25, 3);
    }

    private static void mark(Cast cast, LivingEntity target) {
        CombatMarks.mark(target, cast.player, cast.ticks(EXPOSE_TIME));
        cast.afflict(target);
        Fx.HUNTERS_MARK.on(cast.level, target, 1.0, cast.ticks(EXPOSE_TIME));
    }

    private static void waitForPrey(Cast cast, Vec3 at, int looks) {
        if (cast.around(at, 1.5).isEmpty()) {
            if (looks > 0) {
                cast.later(2, () -> waitForPrey(cast, at, looks - 1));
            }
            return;
        }
        Fx.TRAP_SNAP.at(cast.level, at, cast.player.getYRot(), cast.get(RADIUS), 26);
        cast.around(at).forEach(cast::hit);
    }

    private static void windArcher(ClassKit kit) {
        kit.ability("gale_arrows", Flavor.WIND, 25, 7)
                .with(DAMAGE, 0.55)
                .with(COUNT, 3)
                .with(RANGE, 22)
                .up("full_quiver", COUNT, 2)
                .up("buffeting_wind", PUSH, 1.5)
                .gesture("gale_arrows", 6)
                .does(cast -> {
                    int count = cast.count(COUNT);
                    List<LivingEntity> prey = Targeting.enemiesInCone(cast.player, cast.get(RANGE), 80).stream()
                            .filter(cast.player::hasLineOfSight)
                            .toList();
                    for (int index = 0; index < count; index++) {
                        var arrow = cast.bolt(Look.GALE).size(1.0).life(34);
                        if (!prey.isEmpty()) {
                            arrow.homing(prey.get(index % prey.size()));
                        }
                        arrow.shoot(cast.player, 1.1, (index - (count - 1) / 2.0) * 13.0);
                    }
                    Fx.GALE_ARROWS.line(cast.level, hand(cast), hand(cast).add(cast.player.getLookAngle()), 1.0, 12);
                });
        kit.ability("windstep", Flavor.WIND, 30, 12)
                .with(DISTANCE, 8)
                .with(SPEED, 0.20, 4)
                .up("far_wind", DISTANCE, 3)
                .up("gathered_breath", EMPOWER, 0.35, 5)
                .up("parting_air", GUARD, 0.20, 3)
                .gesture("windstep", 1)
                .does(cast -> {
                    Vec3 from = cast.player.position(), to = cast.dash(cast.forward(), cast.get(DISTANCE));
                    Fx.WINDSTEP.line(cast.level, from, to, 1.0, 22);
                    cast.self();
                });
        kit.ability("tempest", Flavor.WIND, 95, 90)
                .with(PER_SECOND, 0.9)
                .with(RADIUS, 3)
                .with(DURATION, 5)
                .up("great_tempest", RADIUS, 1)
                .up("biting_wind", SLOW, 0.40, 2)
                .up("lasting_storm", DURATION, 2)
                .gesture("tempest", 8)
                .onStart(cast -> Fx.WIND_DRAWN.on(cast.level, cast.player, 1.0, 10))
                .does(cast -> {
                    blow(cast, cast.player.position().add(cast.forward().scale(2.5)), cast.forward(), 0);
                });
        kit.passive("tailwind", Trigger.BASIC).stack(KitAttributes.MOVEMENT_SPEED, 0.03, 5, 4);
        kit.passive("whistling_arrow", Trigger.BASIC)
                .arrow()
                .does(Archer::whistles)
                .tells(sheet -> sheet.value("pierce", SkillFacts.Unit.NUMBER, WHISTLE_PIERCES)
                        .share("pierce_damage", WHISTLE_SHARE)
                        .value("range", SkillFacts.Unit.BLOCKS, WHISTLE_REACH));
        kit.passive("whistling_arrow", Trigger.SHOT).does((made, moment) -> {
            if (moment.state().gathered(WHISTLE, moment.now()) >= WHISTLE_AFTER) {
                moment.state().letGo(WHISTLE, moment.now());
                moment.state().loosed.addTag(WHISTLE);
                Vfx.puff(moment.level(), moment.player(), Flavor.WIND, 8);
            }
        });
        kit.passive("featherlight", Trigger.BASIC).airborne().then(Kind.DAMAGE, 0.18);
        kit.passive("second_gust", Trigger.CAST).opens(GUST, GUST_SECONDS);
        kit.passive("second_gust", Trigger.SHOT)
                .during(GUST)
                .does((made, moment) -> {
                    moment.state().end(GUST);
                    Echo.later(moment, GUST_LATER, () -> new KitBolt(moment.player(), Look.SWIFT_ARROW, Flavor.WIND)
                            .size(0.9)
                            .life(40)
                            .onHit((bolt, victim) ->
                                    Echo.hurt(moment, victim, GUST_SHARE * Powers.shot(moment.player())))
                            .shoot(moment.player(), 2.4, 0.0));
                })
                .tells(sheet -> sheet.power("second_arrow", SkillFacts.Unit.RANGED, owned -> GUST_SHARE)
                        .value("bonus_window", SkillFacts.Unit.SECONDS, GUST_SECONDS));
        kit.passive("wind_wall", Trigger.HURT).cooldown(8).then(Kind.LESS, 0.25).then(Kind.PUSH, 2);
        kit.passive("slipstream", Trigger.KILL).cooldown(1).then(Kind.COOLDOWN, 1.5);
        kit.passive("eye_of_the_storm", Trigger.ABILITY).selfAbove(0.70).then(Kind.DAMAGE, 0.15);
        kit.passive("skirmisher", Trigger.BASIC).walked(5).then(Kind.DAMAGE, 0.15);
    }

    private static void blow(Cast cast, Vec3 at, Vec3 forward, int step) {
        Vec3 ahead = at.add(forward.scale(0.9));
        boolean wall = !Targeting.isVisible(cast.player, at.add(0.0, 1.0, 0.0), ahead.add(0.0, 1.0, 0.0));
        Vec3 next = wall ? at : cast.ground(ahead);
        Fx.TEMPEST.line(cast.level, at, next, cast.get(RADIUS), 13, step);
        for (LivingEntity enemy : cast.around(at.add(0.0, 0.5, 0.0))) {
            if (cast.hit(enemy, PER_SECOND, 0.5)) {
                Cast.push(enemy, at, -0.8);
            }
        }
        if ((step + 1) * 10 < cast.ticks(DURATION)) {
            cast.later(10, () -> blow(cast, next, forward, step + 1));
        } else {
            cast.later(10, () -> Fx.TEMPEST_BREAKS.at(cast.level, next, cast.player.getYRot(), cast.get(RADIUS), 30));
        }
    }

    private static Vec3 hand(Cast cast) {
        return cast.player
                .getEyePosition()
                .add(0.0, -0.25, 0.0)
                .add(cast.player.getLookAngle().scale(0.7));
    }

    private static final double SPOT = 0.05;
    private static final int SPOTS = 5, SPOT_TICKS = 100;
    private static final int UNBROKEN_FROM = 3, UNBROKEN_TICKS = 200, UNBROKEN_MANA = 2;
    private static final int RENEWALS = 3;
    private static final int WHISTLE_AFTER = 4, WHISTLE_TICKS = 120, WHISTLE_PIERCES = 3;
    private static final double WHISTLE_SHARE = 0.55, WHISTLE_REACH = 12.0;
    private static final double GUST_SECONDS = 4.0, GUST_SHARE = 0.45;
    private static final int GUST_LATER = 5;
    private static final String SPOTTED = "weak_spot",
            UNBROKEN = "flawless",
            WHISTLE = "pathkindled_whistles",
            GUST = "second_gust";

    private static void whistles(ClassKit kit, Passive.Moment moment) {
        Entity arrow = moment.hit().missile();
        if (!arrow.getTags().contains(WHISTLE)) {
            moment.state().gather(WHISTLE, moment.now(), WHISTLE_TICKS, WHISTLE_AFTER);
            return;
        }
        arrow.removeTag(WHISTLE);
        Vec3 way = arrow.getDeltaMovement().lengthSqr() > 1.0E-4
                ? arrow.getDeltaMovement().normalize()
                : moment.other().position().subtract(moment.player().position()).normalize();
        Vec3 from = moment.other().position().add(0.0, moment.other().getBbHeight() * 0.6, 0.0);
        LivingEntity last = moment.other();
        for (LivingEntity next :
                Targeting.alongLine(moment.player(), from, from.add(way.scale(WHISTLE_REACH)), 0.5).stream()
                        .filter(enemy ->
                                enemy != moment.other() && moment.other().hasLineOfSight(enemy))
                        .limit(WHISTLE_PIERCES)
                        .toList()) {
            Echo.hurt(moment, next, moment.amount() * WHISTLE_SHARE);
            Fx.WHISTLING_ARROW.between(moment.level(), last, next, 1.0, 12, 0);
            last = next;
        }
    }

    private static void renewMark(ClassKit kit, Passive.Moment moment) {
        LivingEntity prey = moment.other();
        if (!prey.isAlive() || !moment.state().tryUse("apex_hunter/" + prey.getUUID(), moment.now(), 20)) {
            return;
        }
        int ticks = CombatMarks.renew(prey, moment.player(), RENEWALS);
        if (ticks > 0) {
            if (Dots.exposed(prey) > 0.0) {
                Dots.expose(prey, Dots.exposed(prey), ticks);
            }
            Fx.HUNTERS_MARK.on(moment.level(), prey, 1.0, ticks);
        }
    }
}
