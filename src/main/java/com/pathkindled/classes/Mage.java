package com.pathkindled.classes;

import static com.pathkindled.kit.Param.*;
import static com.pathkindled.kit.Passive.Trigger;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.combat.Controls;
import com.pathkindled.combat.Powers;
import com.pathkindled.combat.Targeting;
import com.pathkindled.combat.Zones;
import com.pathkindled.kit.AbilitySpec.Aim;
import com.pathkindled.kit.Cast;
import com.pathkindled.kit.ClassKit;
import com.pathkindled.kit.Echo;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitAttributes;
import com.pathkindled.kit.KitBolt.Look;
import com.pathkindled.kit.KitEvents;
import com.pathkindled.kit.Passive;
import com.pathkindled.kit.Passive.Kind;
import com.pathkindled.kit.Vfx;
import com.pathkindled.skill.SkillFacts;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class Mage {
    static final double JUMP_LOSS = 0.85;
    static final int METEOR_CALL = 20, METEOR_FALL = 18;

    private Mage() {}

    public static ClassKit create() {
        ClassKit kit = new ClassKit(CharacterClass.MAGE, Flavor.FIRE);
        fire(kit);
        frost(kit);
        lightning(kit);
        return kit;
    }

    private static void fire(ClassKit kit) {
        kit.ability("fireball", Flavor.FIRE, 25, 6)
                .with(DAMAGE, 1.1)
                .with(RADIUS, 2.5)
                .with(BURN, 0.15, 4)
                .up("bigger_blast", RADIUS, 1)
                .up("white_heat", BURN, 0.10)
                .up("slow_burn", BURN_TIME, 3)
                .gesture("fireball", 7)
                .onStart(cast -> Fx.FIREBALL_FORM.on(cast.level, cast.player, 1.0, 7))
                .does(cast -> cast.bolt(Look.FIREBALL)
                        .size(0.8)
                        .life(36)
                        .onHit((bolt, victim) -> {})
                        .onEnd((bolt, where) -> {
                            Fx.FIREBALL_BURST.at(cast.level, where, cast.player.getYRot(), cast.get(RADIUS), 48);
                            cast.around(where).forEach(enemy -> cast.hit(enemy, DAMAGE, 1.0, bolt.cameFrom(enemy)));
                        })
                        .shoot(cast.player, 1.5, 0.0));
        kit.ability("flame_wave", Flavor.FIRE, 40, 15)
                .with(DAMAGE, 0.9)
                .with(RADIUS, 4.5)
                .with(PUSH, 2.0)
                .with(BURN, 0.12, 3)
                .up("wildfire", RADIUS, 1.5)
                .up("cloak_of_embers", BARRIER, 0.12, 5)
                .gesture("flame_wave", 4)
                .does(cast -> {
                    Fx.FLAME_WAVE.at(cast.level, cast.player.position(), cast.player.getYRot(), cast.get(RADIUS), 30);
                    cast.around(cast.middle()).forEach(cast::hit);
                    cast.self();
                });
        kit.ability("meteor", Flavor.FIRE, 110, 90)
                .with(DAMAGE, 2.4)
                .with(RANGE, 30)
                .with(RADIUS, 5)
                .with(BURN, 0.20, 5)
                .up("falling_star", RADIUS, 1.5)
                .up("stunning_impact", STUN, 1.0)
                .up("scorched_earth", PER_SECOND, 0.35)
                .up("scorched_earth", DURATION, 5)
                .gesture("meteor", METEOR_CALL)
                .onStart(cast -> Fx.METEOR_CALL.on(cast.level, cast.player, 1.0, METEOR_CALL + 6))
                .does(cast -> {
                    Vec3 at = cast.spot(cast.get(RANGE)),
                            sky = at.add(cast.forward().scale(-7.0)).add(0.0, 22.0, 0.0);
                    Fx.METEOR_FALL.line(cast.level, at, sky, cast.get(RADIUS), METEOR_FALL + 2);
                    cast.later(METEOR_FALL, () -> {
                        Fx.METEOR_IMPACT.at(cast.level, at, cast.player.getYRot(), cast.get(RADIUS), 100);
                        cast.around(at).forEach(cast::hit);
                        if (cast.has(DURATION)) {
                            Fx.SCORCHED_EARTH.at(
                                    cast.level, at, cast.player.getYRot(), cast.get(RADIUS), cast.ticks(DURATION));
                            Zones.open(
                                    "scorched_earth",
                                    cast.player,
                                    at,
                                    cast.ticks(DURATION),
                                    20,
                                    (level, owner, center) ->
                                            cast.around(center).forEach(enemy -> cast.hit(enemy, PER_SECOND, 1.0)));
                        }
                    });
                });
        kit.passive("kindling", Trigger.BASIC).every(3).then(Kind.BURN, 0.12, 3);
        kit.passive("fan_the_flames", Trigger.ANY_HIT).burning().then(Kind.DAMAGE, 0.10);
        kit.passive("inner_fire", Trigger.CAST).buff(KitAttributes.SPELL_POWER, 0.08, 5);
        kit.passive("embers", Trigger.ABILITY)
                .burningByYou()
                .perUse(3)
                .then(Kind.MANA, 3)
                .tells(sheet -> sheet.value("at_most", SkillFacts.Unit.NUMBER, 9));
        kit.passive("embers", Trigger.BASIC)
                .burningByYou()
                .cooldown(0.5)
                .then(Kind.MANA, 1)
                .called("mana_per_bolt");
        kit.passive("searing_glare", Trigger.ANY_HIT).critical().then(Kind.BURN, 0.15, 4);
        kit.passive("fire_shield", Trigger.HURT).nearer(5).cooldown(2).then(Kind.BURN, 0.12, 3);
        kit.special("pyromancer", sheet -> sheet.bonus("burn_stronger", KitEvents.BURN_STRONGER)
                .value("burn_longer", SkillFacts.Unit.SECONDS, KitEvents.BURN_LONGER));
        kit.passive("phoenix", Trigger.HURT)
                .selfBelow(0.25)
                .cooldown(90)
                .then(Kind.MEND, 0.20)
                .then(Kind.PUSH, 3);
    }

    private static void frost(ClassKit kit) {
        kit.ability("frost_lance", Flavor.FROST, 24, 6)
                .with(DAMAGE, 1.2)
                .with(SLOW, 0.35, 3)
                .up("glacial_edge", PIERCE, 3)
                .up("pinned", ROOT, 1.0)
                .gesture("frost_lance", 7)
                .onStart(cast -> Fx.FROST_LANCE_FORM.on(cast.level, cast.player, 1.0, 7))
                .does(cast -> cast.bolt(Look.FROST_LANCE)
                        .size(1.1)
                        .life(18)
                        .onEnd((bolt, where) -> Fx.FROST_LANCE_BREAK.line(
                                cast.level,
                                where,
                                where.add(bolt.getDeltaMovement().normalize()),
                                1.0,
                                15))
                        .shoot(cast.player, 2.3, 0.0));
        kit.ability("frost_nova", Flavor.FROST, 40, 18)
                .with(DAMAGE, 0.5)
                .with(RADIUS, 5)
                .with(ROOT, 1.5)
                .up("wide_winter", RADIUS, 1.5)
                .up("long_frost", ROOT, 0.5)
                .up("brittle", EXPOSE, 0.12, 4)
                .gesture("frost_nova", 6)
                .does(cast -> {
                    Fx.FROST_NOVA.at(cast.level, cast.player.position(), cast.player.getYRot(), cast.get(RADIUS), 36);
                    for (LivingEntity enemy : cast.around(cast.middle())) {
                        if (cast.hit(enemy)) {
                            Fx.FROST_HOLD.on(cast.level, enemy, 1.0, cast.ticks(ROOT));
                        }
                    }
                });
        kit.ability("blizzard", Flavor.FROST, 115, 95)
                .with(PER_SECOND, 0.65)
                .with(RANGE, 28)
                .with(RADIUS, 5.5)
                .with(DURATION, 7)
                .with(SLOW, 0.50, 1.5)
                .up("whiteout", RADIUS, 1.5)
                .up("endless_winter", DURATION, 3)
                .up("frozen_hands", WEAKEN, 0.20, 2)
                .gesture("blizzard", 10)
                .onStart(cast -> Fx.FROST_GATHERS.on(cast.level, cast.player, 1.0, 13))
                .does(cast -> {
                    Vec3 at = cast.spot(cast.get(RANGE));
                    Fx.BLIZZARD.at(cast.level, at, cast.player.getYRot(), cast.get(RADIUS), cast.ticks(DURATION) + 34);
                    Zones.open(
                            "blizzard",
                            cast.player,
                            at,
                            cast.ticks(DURATION),
                            20,
                            (level, owner, center) ->
                                    cast.around(center).forEach(enemy -> cast.hit(enemy, PER_SECOND, 1.0)));
                });
        kit.passive("chill", Trigger.BASIC).then(Kind.SLOW, 0.15, 2);
        kit.passive("shatter", Trigger.ANY_HIT).hindered().then(Kind.CRITICAL, 0.12);
        kit.passive("ice_barrier", Trigger.HURT)
                .selfBelow(0.50)
                .cooldown(30)
                .then(Kind.BARRIER, 0.14, 6)
                .whenOver(Mage::iceBreaks)
                .tells(sheet -> sheet.power("burst_damage", SkillFacts.Unit.SPELL, owned -> ICE_BURST)
                        .value("radius", SkillFacts.Unit.BLOCKS, ICE_RADIUS)
                        .share("slow", ICE_SLOW));
        kit.passive("cold_focus", Trigger.BASIC).manaAbove(0.70).then(Kind.DAMAGE, 0.12);
        kit.passive("numbing_cold", Trigger.ABILITY).slowed().perTarget(8).then(Kind.ROOT, 0.5);
        kit.passive("frozen_armor", Trigger.HURT).cooldown(1).then(Kind.SLOW, 0.30, 2);
        kit.passive("deep_freeze", Trigger.HOLD_ENDS)
                .perTarget(4)
                .then(Kind.SLOW, 0.30, 2)
                .does((made, moment) -> {
                    Echo.hurt(moment, moment.other(), HOLD_BREAKS * Powers.spell(moment.player()));
                    Fx.ICE_BREAKS.on(moment.level(), moment.other(), 1.0, 16);
                })
                .tells(sheet -> sheet.power("damage", SkillFacts.Unit.SPELL, owned -> HOLD_BREAKS));
        kit.passive("winters_grace", Trigger.CAST).then(Kind.MANA, 8);
    }

    private static void lightning(ClassKit kit) {
        kit.ability("chain_lightning", Flavor.STORM, 28, 7)
                .with(DAMAGE, 1.0)
                .with(RANGE, 18)
                .with(BOUNCES, 3)
                .up("long_chain", BOUNCES, 2)
                .up("paralyzing_shock", STUN, 0.5)
                .aimed(Aim.ENEMY)
                .gesture("chain_lightning", 5)
                .does(cast -> {
                    jump(
                            cast,
                            cast.target,
                            cast.player
                                    .getEyePosition()
                                    .add(cast.player.getLookAngle().scale(0.7))
                                    .add(0.0, -0.3, 0.0),
                            0,
                            new HashSet<>());
                });
        kit.ability("lightning_step", Flavor.STORM, 35, 14)
                .with(DAMAGE, 0.7)
                .with(DISTANCE, 9)
                .with(RADIUS, 3)
                .up("far_flash", DISTANCE, 4)
                .up("charged_arrival", FOCUS, 0.15, 5)
                .gesture("lightning_step", 1)
                .does(cast -> {
                    Vec3 from = cast.player.position();
                    Set<LivingEntity> near = new HashSet<>(cast.around(from.add(0.0, 0.9, 0.0)));
                    Vec3 to = cast.dash(cast.forward(), cast.get(DISTANCE));
                    near.addAll(cast.around(to.add(0.0, 0.9, 0.0)));
                    Fx.LIGHTNING_STEP.line(cast.level, from, to, cast.get(RADIUS), 27);
                    near.forEach(cast::hit);
                    cast.self();
                });
        kit.ability("wrath_of_the_sky", Flavor.STORM, 115, 95)
                .with(DAMAGE, 1.0)
                .with(STRIKES, 10)
                .with(RADIUS, 10)
                .up("unbroken_storm", STRIKES, 4)
                .up("final_flash", EXECUTE, 0.40)
                .up("thick_air", SLOW, 0.30, 2)
                .gesture("wrath_of_the_sky", 10)
                .onStart(cast -> Fx.WRATH_CALL.on(cast.level, cast.player, 1.0, 10 + 8 * cast.count(STRIKES) + 16))
                .does(cast -> thunder(cast, 0));
        kit.passive("static_charge", Trigger.BASIC)
                .does((made, moment) -> Vfx.puff(
                        moment.level(),
                        moment.player(),
                        Flavor.STORM,
                        moment.state().gather(CHARGE, moment.now(), CHARGE_TICKS, CHARGES)));
        kit.passive("static_charge", Trigger.ABILITY).does(Mage::letGo).tells(sheet -> sheet.power(
                        "charge_damage", SkillFacts.Unit.SPELL, owned -> CHARGE_DAMAGE)
                .value("charges", SkillFacts.Unit.NUMBER, CHARGES)
                .value("radius", SkillFacts.Unit.BLOCKS, CHARGE_LEAP)
                .seconds("duration", CHARGE_TICKS));
        kit.passive("overload", Trigger.ANY_HIT).critical().cooldown(1).then(Kind.MANA, 5);
        kit.passive("quick_mind", Trigger.CAST).then(Kind.COOLDOWN, 0.8);
        kit.passive("conductor", Trigger.ABILITY).conducts().then(Kind.DAMAGE, 0.12);
        kit.passive("building_charge", Trigger.BASIC).stack(KitAttributes.CRITICAL_CHANCE, 0.02, 5, 5);
        kit.passive("grounding", Trigger.HURT).cooldown(15).then(Kind.STUN, 0.5);
        kit.passive("light_feet", Trigger.HURT)
                .blow()
                .heavy(0.08)
                .cooldown(6)
                .buff(KitAttributes.MOVEMENT_SPEED, 0.25, 2);
        kit.passive("stormcaller", Trigger.ANY_HIT).then(Kind.CRITICAL, 0.08);
        kit.prepares(cast -> cast.strengthen(
                cast.player.getData(CharacterAttachments.KIT).letGo(KitEvents.SURGE, cast.player.tickCount)
                        * SURGE_DAMAGE,
                0.0));
        kit.special("power_surge", sheet -> sheet.value("mana_spent", SkillFacts.Unit.NUMBER, KitEvents.SURGE_MANA)
                .bonus("next_ability", SURGE_DAMAGE)
                .seconds("bonus_window", KitEvents.SURGE_TICKS));
    }

    private static void jump(Cast cast, LivingEntity target, Vec3 from, int jumps, Set<LivingEntity> struck) {
        if (!target.isAlive()) {
            return;
        }
        Vec3 to = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0);
        Fx.CHAIN_ARC.line(cast.level, from, to, 1.0, 10, jumps);
        cast.hit(target, DAMAGE, Math.pow(JUMP_LOSS, jumps), from);
        struck.add(target);
        if (jumps < cast.count(BOUNCES)) {
            Targeting.nearest(cast.player, target, 7.0, 12).stream()
                    .filter(next -> !struck.contains(next))
                    .findFirst()
                    .ifPresent(next -> cast.later(2, () -> jump(cast, next, to, jumps + 1, struck)));
        }
    }

    private static void thunder(Cast cast, int index) {
        List<LivingEntity> enemies = Targeting.enemiesAround(cast.player, cast.player.position(), cast.get(RADIUS));
        if (!enemies.isEmpty()) {
            LivingEntity enemy = enemies.get(cast.player.getRandom().nextInt(enemies.size()));
            Vec3 at = enemy.position();
            Vec3 above = cast.player.position().subtract(at).scale(0.35);
            Fx.WRATH_BOLT.line(
                    cast.level,
                    at,
                    at.add(above.x, 10.5 + cast.player.getY() - at.y, above.z),
                    1.0,
                    44,
                    index + (index + 1 >= cast.count(STRIKES) ? 64 : 0));
            cast.hit(enemy);
        }
        if (index + 1 < cast.count(STRIKES)) {
            cast.later(8, () -> thunder(cast, index + 1));
        }
    }

    private static final int CHARGES = 5, CHARGE_TICKS = 120;
    private static final double CHARGE_DAMAGE = 0.15, CHARGE_LEAP = 5.0;
    private static final String CHARGE = "static_charge";
    private static final double ICE_BURST = 0.40, ICE_RADIUS = 4.0, ICE_SLOW = 0.50;
    private static final int ICE_SLOW_TICKS = 40;
    private static final double HOLD_BREAKS = 0.60;
    private static final double SURGE_DAMAGE = 0.30;

    private static void letGo(ClassKit kit, Passive.Moment moment) {
        int charges = moment.state().letGo(CHARGE, moment.now());
        if (charges == 0) {
            return;
        }
        double each = CHARGE_DAMAGE * Powers.spell(moment.player());
        List<LivingEntity> near = Targeting.nearest(moment.player(), moment.other(), CHARGE_LEAP, charges);
        near.forEach(enemy -> {
            Echo.hurt(moment, enemy, each);
            Fx.STATIC_CHARGE.between(moment.level(), moment.other(), enemy, 1.0, 11, 0);
        });
        Echo.hurt(moment, moment.other(), each * 0.5 * (charges - near.size()));
        Vfx.puff(moment.level(), moment.other(), Flavor.STORM, 4 + charges * 2);
    }

    private static void iceBreaks(ClassKit kit, Passive.Moment moment) {
        Vec3 middle = moment.player().position().add(0.0, moment.player().getBbHeight() * 0.5, 0.0);
        Echo.hurtAround(moment, middle, ICE_RADIUS, ICE_BURST * Powers.spell(moment.player()))
                .forEach(enemy -> Controls.slow(enemy, ICE_SLOW, ICE_SLOW_TICKS));
        Fx.ICE_BREAKS.on(moment.level(), moment.player(), ICE_RADIUS, 20);
    }
}
