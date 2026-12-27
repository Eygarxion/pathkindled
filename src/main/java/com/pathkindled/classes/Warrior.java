package com.pathkindled.classes;

import static com.pathkindled.kit.Param.*;
import static com.pathkindled.kit.Passive.Trigger;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.combat.Controls;
import com.pathkindled.combat.Dashes;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.Targeting;
import com.pathkindled.combat.Zones;
import com.pathkindled.kit.AbilitySpec.Aim;
import com.pathkindled.kit.Cast;
import com.pathkindled.kit.ClassKit;
import com.pathkindled.kit.Echo;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitAttributes;
import com.pathkindled.kit.KitEvents;
import com.pathkindled.kit.Passive;
import com.pathkindled.kit.Passive.Kind;
import com.pathkindled.kit.Vfx;
import com.pathkindled.kit.Vfx.Shape;
import com.pathkindled.skill.SkillFacts;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class Warrior {
    static final float RIPOSTE_BLOCK = 0.5F;

    private Warrior() {}

    public static ClassKit create() {
        ClassKit kit = new ClassKit(CharacterClass.WARRIOR, Flavor.STEEL);
        guardian(kit);
        duelist(kit);
        warmaster(kit);
        return kit;
    }

    private static void guardian(ClassKit kit) {
        kit.ability("shield_bash", Flavor.STEEL, 25, 9)
                .with(DAMAGE, 0.8)
                .with(RANGE, 3.5)
                .with(ARC, 100)
                .with(STUN, 1.0)
                .with(PUSH, 2.0)
                .up("concussion", STUN, 0.5)
                .up("bulwark", BARRIER, 0.08, 5)
                .gesture("shield_bash", 4)
                .does(cast -> {
                    Vec3 at = cast.player.position();
                    Fx.SHOULDER_BASH.line(cast.level, at, at.add(cast.forward().scale(cast.get(RANGE))), 1.0, 11);
                    for (LivingEntity enemy : cast.inFront()) {
                        if (cast.hit(enemy)) {
                            Fx.SHOULDER_HIT.on(cast.level, enemy, 1.0, 9, cast.player.getYRot());
                        }
                    }
                    cast.self();
                });
        kit.ability("iron_stance", Flavor.STEEL, 35, 18)
                .with(GUARD, 0.30, 5)
                .with(RADIUS, 6)
                .up("unyielding", GUARD_TIME, 2)
                .up("intimidation", WEAKEN, 0.15, 5)
                .gesture("iron_stance", 3)
                .does(cast -> {
                    cast.self();
                    Fx.IRON_STANCE.on(cast.level, cast.player, cast.get(RADIUS), cast.ticks(GUARD_TIME));
                    for (LivingEntity enemy : cast.around(cast.middle())) {
                        cast.afflict(enemy);
                        if (enemy instanceof Mob mob) {
                            mob.setTarget(cast.player);
                        }
                    }
                });
        kit.ability("last_bastion", Flavor.STEEL, 90, 90)
                .with(SHELTER, 0.30, 1.5)
                .with(BARRIER, 0.25, 10)
                .with(RADIUS, 6)
                .with(DURATION, 8)
                .up("wide_walls", RADIUS, 2)
                .up("deep_foundation", DURATION, 3)
                .up("heavy_air", SLOW, 0.3, 1.5)
                .gesture("last_bastion", 10)
                .onStart(cast -> Fx.BASTION_CALLED.on(cast.level, cast.player, cast.get(RADIUS), 14))
                .does(cast -> {
                    Vec3 center = cast.player.position();
                    cast.self();
                    cast.show(Shape.DOME, center, cast.get(RADIUS), cast.ticks(DURATION));
                    cast.show(Shape.CIRCLE, center, cast.get(RADIUS), cast.ticks(DURATION));
                    cast.show(Shape.RING, center, cast.get(RADIUS) + 1.0, 14);
                    Fx.LAST_BASTION.at(
                            cast.level, center, cast.player.getYRot(), cast.get(RADIUS), cast.ticks(DURATION) + 30);
                    Zones.open("last_bastion", cast.player, center, cast.ticks(DURATION), 10, (level, owner, at) -> {
                        Healing.playersIn(level, at, cast.get(RADIUS)).forEach(cast::help);
                        cast.around(at).forEach(cast::afflict);
                    });
                });
        kit.passive("firm_footing", Trigger.HURT).inFront(120).then(Kind.LESS, 0.08);
        kit.passive("retaliation", Trigger.HURT).nearer(5).cooldown(1).then(Kind.REFLECT, 0.20);
        kit.passive("second_wind", Trigger.HURT)
                .selfBelow(0.30)
                .cooldown(45)
                .then(Kind.GUARD, 0.20, BREATH_SECONDS)
                .buff(KitAttributes.KNOCKBACK_RESISTANCE, 1.0, BREATH_SECONDS)
                .opens(SECOND_WIND, BREATH_SECONDS)
                .does((made, moment) -> Vfx.on(
                        moment.level(), Shape.AURA, Flavor.STEEL, moment.player(), 1.0, (int) (BREATH_SECONDS * 20)))
                .tells(sheet -> sheet.share("breath", BREATH).share("kept_most", BREATH * BREATHS));
        kit.passive("second_wind", Trigger.ANY_HIT).during(SECOND_WIND).does(Warrior::breathe);
        kit.passive("second_wind", Trigger.BLOCK).during(SECOND_WIND).does(Warrior::breathe);
        kit.passive("blocking_rhythm", Trigger.BLOCK).cooldown(1).then(Kind.MANA, 6);
        kit.passive("heavy_shield", Trigger.BLOCK).then(Kind.SLOW, 0.30, 2);
        kit.passive("hold_the_line", Trigger.HURT).surrounded(3).then(Kind.LESS, 0.12);
        kit.passive("battle_ready", Trigger.CAST).then(Kind.GUARD, 0.10, 3);
        kit.passive("living_fortress", Trigger.HURT).barrierUp().then(Kind.LESS, 0.15);
        kit.passive("avenger", Trigger.BLOCK).cooldown(3).then(Kind.EMPOWER, 0.50, 5);
    }

    private static void duelist(ClassKit kit) {
        kit.ability("lunge", Flavor.STEEL, 25, 8)
                .with(DAMAGE, 1.1)
                .with(RANGE, 7)
                .up("deep_thrust", BLEED, 4)
                .up("keen_point", SUNDER, 0.30, 5)
                .up("long_reach", RANGE, 3)
                .aimed(Aim.ENEMY)
                .gesture("lunge", 3)
                .does(cast -> {
                    Vec3 from = cast.player.position();
                    Vec3 way = cast.target.position().subtract(from);
                    double gap = Math.max(
                            0.0,
                            Math.hypot(way.x, way.z)
                                    - (cast.target.getBbWidth() + cast.player.getBbWidth()) / 2.0
                                    - 0.4);
                    Vec3 to = cast.dash(new Vec3(way.x, 0.0, way.z).normalize(), Math.min(gap, cast.get(RANGE)));
                    Fx.LUNGE.line(cast.level, from, to, 1.0, 13);
                    if (cast.player.distanceTo(cast.target) < 4.5 && cast.hit(cast.target)) {
                        Fx.LUNGE_HIT.on(cast.level, cast.target, 1.0, 10, cast.player.getYRot());
                    }
                });
        kit.ability("riposte", Flavor.STEEL, 30, 14)
                .with(DAMAGE, 1.5)
                .with(DURATION, 2)
                .up("patient_blade", DURATION, 1)
                .up("stunning_answer", STUN, 1.0)
                .gesture("riposte", 1)
                .does(cast -> {
                    cast.player
                            .getData(CharacterAttachments.KIT)
                            .start("riposte", cast.player.tickCount, cast.ticks(DURATION));
                    cast.showOn(Shape.AURA, cast.player, 0.8, cast.ticks(DURATION));
                    Fx.RIPOSTE.on(cast.level, cast.player, 1.0, cast.ticks(DURATION));
                    cast.later(cast.ticks(DURATION), () -> Vfx.animate(cast.player, "stop_riposte"));
                });
        kit.ability("final_verdict", Flavor.STEEL, 90, 90)
                .with(DAMAGE, 0.5)
                .with(EXTRA, 2.0)
                .with(STRIKES, 5)
                .with(RANGE, 10)
                .up("relentless", STRIKES, 2)
                .up("executioner", EXECUTE, 0.40)
                .up("victors_breath", MEND, 0.15)
                .aimed(Aim.ENEMY)
                .gesture("final_verdict", 6)
                .onStart(cast -> {
                    Dashes.leaveSaddle(cast.player);
                    int falls = 6 + 6 * cast.count(STRIKES);
                    Fx.VERDICT_SPOKEN.on(cast.level, cast.target, 1.0, falls + 6, cast.player.getYRot(), falls);
                })
                .does(cast -> {
                    Controls.slow(cast.target, 0.9, 6 * cast.count(STRIKES) + 14);
                    strike(cast, 0);
                });
        kit.passive("first_blood", Trigger.ANY_HIT)
                .more(moment -> moment.state().foe(moment.now()) == moment.other() ? OPPONENT : 0.0)
                .does(Warrior::chooseOpponent)
                .tells(sheet -> sheet.bonus("bonus_damage", OPPONENT).seconds("duration", OPPONENT_TICKS));
        kit.passive("opening", Trigger.BASIC).afterHurt(3).then(Kind.DAMAGE, 0.15);
        kit.passive("measured_strike", Trigger.BASIC).every(4).then(Kind.CRITICAL, 0.25);
        kit.passive("footwork", Trigger.PARRY)
                .cooldown(2)
                .then(Kind.MANA, 10)
                .buff(KitAttributes.MOVEMENT_SPEED, 0.15, 2);
        kit.passive("calm_focus", Trigger.BASIC).duel(8).then(Kind.CRITICAL, 0.08);
        kit.passive("open_vein", Trigger.BASIC)
                .critical()
                .perTarget(4)
                .then(Kind.BLEED, 2)
                .then(Kind.WOUND, 0.25, 4);
        kit.passive("finishing_form", Trigger.ANY_HIT)
                .more(moment -> FORM * moment.state().inRow("finishing_form", moment.other(), moment.now(), FORM_TICKS))
                .does((made, moment) ->
                        moment.state().addToRow("finishing_form", moment.other(), moment.now(), FORM_TICKS, FORMS))
                .tells(sheet -> sheet.bonus("bonus_damage", FORM)
                        .bonus("at_most", FORM * FORMS)
                        .seconds("combo_window", FORM_TICKS));
        kit.passive("perfect_timing", Trigger.PARRY).cooldown(5).then(Kind.COOLDOWN, 3);
    }

    private static void strike(Cast cast, int index) {
        LivingEntity target = cast.target;
        if (!target.isAlive()
                || target.level() != cast.player.level()
                || target.distanceTo(cast.player) > cast.get(RANGE) + 4.0) {
            Fx.VERDICT_FADES.on((ServerLevel) target.level(), target, 1.0, 12, cast.player.getYRot());
            return;
        }
        Vec3 way = target.position().subtract(cast.player.position());
        if (way.horizontalDistance() > 2.6) {
            Vec3 from = cast.player.position();
            Vec3 to = cast.dash(new Vec3(way.x, 0.0, way.z).normalize(), way.horizontalDistance() - 1.8);
            Fx.LUNGE.line(cast.level, from, to, 0.6, 10);
        }
        if (index < cast.count(STRIKES)) {
            cast.hit(target);
            Fx.VERDICT_CUT.on(cast.level, target, 1.0, 11, cast.player.getYRot(), index);
            cast.later(6, () -> strike(cast, index + 1));
            if (index + 1 == cast.count(STRIKES)) {
                Vfx.animate(cast.player, "final_blow");
            }
            return;
        }
        cast.hit(target, EXTRA, 1.0);
        Fx.VERDICT_BLOW.on(cast.level, target, 1.0, 38, cast.player.getYRot());
        cast.self();
    }

    private static void warmaster(ClassKit kit) {
        kit.ability("sweeping_cleave", Flavor.STEEL, 25, 7)
                .with(DAMAGE, 0.9)
                .with(RANGE, 4)
                .with(ARC, 170)
                .up("great_swing", RANGE, 1)
                .up("exposed_flank", EXPOSE, 0.10, 4)
                .gesture("sweeping_cleave", 5)
                .onStart(cast -> Fx.SWEEPING_CLEAVE.on(cast.level, cast.player, cast.get(RANGE), 16))
                .does(cast -> cast.inFront().forEach(cast::hit));
        kit.ability("earthshaker", Flavor.EARTH, 40, 16)
                .with(DAMAGE, 1.0)
                .with(DISTANCE, 6)
                .with(RADIUS, 4)
                .with(SLOW, 0.35, 3)
                .up("aftershock", RADIUS, 1)
                .up("groundbreaker", STUN, 0.75)
                .up("long_leap", DISTANCE, 3)
                .gesture("earthshaker", 6)
                .onStart(cast -> {
                    double speed = cast.get(DISTANCE) / 9.0;
                    Vec3 forward = cast.forward();
                    Dashes.leap(cast.player, new Vec3(forward.x * speed, 0.55, forward.z * speed));
                    Fx.EARTHSHAKER.on(cast.level, cast.player, cast.get(RADIUS), 60);
                })
                .does(cast -> land(cast, 24));
        kit.ability("warlords_onslaught", Flavor.EARTH, 95, 95)
                .with(DAMAGE, 0.8)
                .with(WAVES, 4)
                .with(RADIUS, 6)
                .with(PUSH, 0.8)
                .with(MIGHT, 0.15, 10)
                .up("endless_onslaught", WAVES, 1)
                .up("bloodlust", MIGHT, 0.10)
                .up("shattered_plates", SUNDER, 0.30, 6)
                .gesture("warlords_onslaught", 6)
                .onStart(cast -> {
                    Vec3 ahead = cast.forward(),
                            at = cast.player.position().add(ahead.scale(1.9)).add(ahead.z * 2.3, 0.0, -ahead.x * 2.3);
                    Fx.BANNER_PLANTED.at(
                            cast.level,
                            cast.ground(at.add(0.0, 0.5, 0.0)),
                            cast.player.getYRot(),
                            1.0,
                            6 + 10 * cast.count(WAVES) + 40);
                })
                .does(cast -> {
                    cast.self();
                    Fx.ONSLAUGHT.on(cast.level, cast.player, 1.0, 12);
                    wave(cast, 0);
                });
        kit.passive("rolling_assault", Trigger.BASIC)
                .every(3)
                .melee()
                .does(Warrior::rollOn)
                .tells(sheet -> sheet.share("splash", ROLL)
                        .value("arc", SkillFacts.Unit.DEGREES, ROLL_ARC)
                        .value("push", SkillFacts.Unit.BLOCKS, ROLL_PUSH));
        kit.passive("battle_tempo", Trigger.BASIC)
                .melee()
                .stack(KitAttributes.ATTACK_SPEED, 0.02, 7, 5)
                .each();
        kit.passive("crushing_weight", Trigger.BASIC).every(4).then(Kind.SLOW, 0.30, 2);
        kit.passive("press_the_attack", Trigger.BASIC).afterCast(3).then(Kind.DAMAGE, 0.12);
        kit.passive("spoils_of_war", Trigger.ANY_HIT)
                .several(3)
                .cooldown(2)
                .then(Kind.MANA, 2)
                .tells(sheet -> sheet.value("at_most", SkillFacts.Unit.NUMBER, 6));
        kit.passive("in_the_thick", Trigger.ABILITY).surrounded(2).then(Kind.DAMAGE, 0.12);
        kit.passive("conqueror", Trigger.KILL).stack(KitAttributes.ATTACK_DAMAGE, 0.05, 4, 10);
        kit.passive("armorbreaker", Trigger.BASIC).critical().then(Kind.SUNDER, 0.25, 5);
    }

    private static void land(Cast cast, int patience) {
        if (!cast.player.onGround() && patience > 0) {
            cast.later(1, () -> land(cast, patience - 1));
        } else {
            slam(cast);
        }
    }

    private static void slam(Cast cast) {
        Vec3 at = cast.player.position();
        cast.player.fallDistance = 0.0F;
        Fx.EARTHSHAKER_LAND.on(cast.level, cast.player, cast.get(RADIUS), 16);
        cast.around(at).forEach(cast::hit);
    }

    private static void wave(Cast cast, int index) {
        Vec3 at = cast.player.position();
        boolean last = index + 1 >= cast.count(WAVES);
        Fx.ONSLAUGHT_WAVE.at(
                cast.level, at, cast.player.getYRot(), cast.get(RADIUS), last ? 48 : 18, index + (last ? 8 : 0));
        cast.around(at).forEach(cast::hit);
        if (index + 1 < cast.count(WAVES)) {
            Vfx.animate(cast.player, index % 2 == 0 ? "onslaught_left" : "onslaught_right");
            cast.later(10, () -> wave(cast, index + 1));
        }
    }

    private static final double BREATH = 0.015, BREATH_SECONDS = 6.0;
    private static final int BREATHS = 6;
    private static final String SECOND_WIND = "second_wind", BREATHED = "second_wind/breath";
    private static final double OPPONENT = 0.08;
    private static final int OPPONENT_TICKS = 160;
    private static final double FORM = 0.04;
    private static final int FORMS = 6, FORM_TICKS = 80;
    private static final double ROLL = 0.40, ROLL_ARC = 140.0, ROLL_BEYOND = 0.5, ROLL_PUSH = 0.4;

    private static void breathe(ClassKit kit, Passive.Moment moment) {
        int now = moment.now();
        if (moment.state().gathered(BREATHED, now) < BREATHS && moment.state().tryUse(BREATHED, now, 1)) {
            moment.state().gather(BREATHED, now, (int) (BREATH_SECONDS * 20.0), BREATHS);
            Healing.heal(moment.player(), (float) (moment.player().getMaxHealth() * BREATH));
            Vfx.puff(moment.level(), moment.player(), Flavor.HOLY, 3);
        }
    }

    private static void chooseOpponent(ClassKit kit, Passive.Moment moment) {
        LivingEntity foe = moment.state().foe(moment.now());
        if (foe == moment.other()
                || foe == null && moment.hit().basic() && moment.other().isAlive()) {
            moment.state().chooses(moment.other(), moment.now() + OPPONENT_TICKS);
            if (foe == null) {
                Vfx.puff(moment.level(), moment.other(), Flavor.BLOOD, 10);
            }
        }
    }

    private static void rollOn(ClassKit kit, Passive.Moment moment) {
        if (!moment.state().tryUse("rolling_assault", moment.now(), 1)) {
            return;
        }
        Player player = moment.player();
        double
                reach =
                        Math.max(
                                        player.entityInteractionRange(),
                                        player.distanceTo(moment.other())
                                                - moment.other().getBbWidth() / 2.0)
                                + ROLL_BEYOND,
                amount = moment.amount() * ROLL;
        Echo.later(moment, 1, () -> {
            Set<UUID> struck = moment.state().struckLast();
            Targeting.enemiesInCone(player, reach, ROLL_ARC).stream()
                    .filter(enemy -> !struck.contains(enemy.getUUID()) && player.hasLineOfSight(enemy))
                    .forEach(enemy -> {
                        Echo.hurt(moment, enemy, amount);
                        Cast.push(enemy, player.position(), ROLL_PUSH);
                        Fx.ROLLING_ASSAULT.between(moment.level(), player, enemy, 1.0, 12, 0);
                    });
        });
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || player.level().isClientSide()
                || !(event.getSource().getDirectEntity() instanceof LivingEntity attacker)
                || attacker == player) {
            return;
        }
        var state = player.getExistingData(CharacterAttachments.KIT).orElse(null);
        if (state == null || !state.active("riposte", player.tickCount) || attacker.distanceTo(player) > 6.0F) {
            return;
        }
        state.end("riposte");
        KitEvents.onParry(player, attacker);
        event.setAmount(event.getAmount() * RIPOSTE_BLOCK);
        ClassKit.of(CharacterClass.WARRIOR).ifPresent(kit -> {
            Cast answer = kit.cast("riposte", player, attacker);
            Vfx.animate(player, "riposte_strike");
            answer.hit(attacker);
            Vfx.play(answer.level, Shape.ARC, Flavor.STEEL, attacker.position(), player.getYRot(), 2.4, 7);
            answer.show(Shape.BURST, attacker.position().add(0.0, attacker.getBbHeight() * 0.6, 0.0), 1.1, 8);
            Fx.RIPOSTE_HIT.on(answer.level, attacker, 1.0, 11, player.getYRot());
        });
    }
}
