package com.pathkindled.classes;

import static com.pathkindled.kit.Param.*;
import static com.pathkindled.kit.Passive.Trigger;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.Targeting;
import com.pathkindled.combat.Zones;
import com.pathkindled.kit.AbilitySpec.Aim;
import com.pathkindled.kit.Burdens;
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
import com.pathkindled.skill.SkillFacts;
import com.pathkindled.summon.GuardianAngel;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Healer {
    static final double JUMP = 0.5;
    static final double HAMMER_SPLASH = 0.4, HAMMER_REACH = 2.5;
    static final int HAMMER_TICKS = 14, HAMMER_AGAIN = 9;
    static final int RAY_CALL = 6, RAY_FALLS = 4;

    private static final int HALLOWS = 5;

    private Healer() {}

    public static ClassKit create() {
        ClassKit kit = new ClassKit(CharacterClass.HEALER, Flavor.HOLY);
        holyLight(kit);
        protector(kit);
        judgment(kit);
        return kit;
    }

    private static List<Player> players(Cast cast, Vec3 center) {
        return Healing.playersIn(cast.level, center, cast.get(RADIUS));
    }

    private static void holyLight(ClassKit kit) {
        kit.ability("healing_touch", Flavor.HOLY, 30, 5)
                .with(HEAL, 1.5)
                .with(RANGE, 20)
                .up("warm_hands", HEAL, 0.35)
                .up("renewal", HEAL_PER_SECOND, 0.20)
                .up("renewal", DURATION, 4)
                .aimed(Aim.PLAYER)
                .gesture("healing_touch", 5)
                .onStart(cast -> Fx.HEAL_SPARK.between(cast.level, cast.player, cast.target, 1.0, 7, 5))
                .does(cast -> {
                    Player ally = (Player) cast.target;
                    Fx.HEAL_BLOOM.on(cast.level, ally, 1.0, 26);
                    cast.help(ally);
                    renew(cast, ally, 1);
                });
        kit.ability("circle_of_light", Flavor.HOLY, 45, 14)
                .with(HEAL, 1.0)
                .with(RADIUS, 6)
                .up("wide_light", RADIUS, 2)
                .up("bright_light", HEAL, 0.30)
                .up("gentle_light", SHELTER, 0.10, 4)
                .gesture("circle_of_light", 10)
                .onStart(cast -> Fx.LIGHT_GATHERS.on(cast.level, cast.player, 1.0, 12))
                .does(cast -> {
                    Vec3 at = cast.player.position();
                    Fx.CIRCLE_OF_LIGHT.at(cast.level, at, cast.player.getYRot(), cast.get(RADIUS), 34);
                    players(cast, cast.middle()).forEach(ally -> {
                        int reached = (int) Math.round(
                                Math.min(1.0, ally.position().subtract(at).horizontalDistance() / cast.get(RADIUS))
                                        * 7.0);
                        Fx.CIRCLE_TOUCH.on(cast.level, ally, 1.0, 20 + reached, reached);
                        cast.help(ally);
                    });
                });
        kit.ability("miracle", Flavor.HOLY, 120, 100)
                .with(HEAL_PER_SECOND, 0.55)
                .with(RADIUS, 7)
                .with(DURATION, 8)
                .up("sacred_ground", RADIUS, 2)
                .up("lasting_miracle", DURATION, 3)
                .up("embrace_of_light", WARD, 1.0, 6)
                .gesture("miracle", 10)
                .onStart(cast -> Fx.MIRACLE_CALL.on(cast.level, cast.player, 1.0, 14))
                .does(cast -> {
                    Fx.MIRACLE.at(
                            cast.level,
                            cast.player.position(),
                            cast.player.getYRot(),
                            cast.get(RADIUS),
                            cast.ticks(DURATION) + 16);
                    players(cast, cast.middle()).forEach(cast::help);
                    Zones.open(
                            "miracle",
                            cast.player,
                            cast.middle(),
                            cast.ticks(DURATION),
                            20,
                            (level, owner, center) -> players(cast, center).forEach(ally -> {
                                Fx.MIRACLE_BLOOM.on(level, ally, 1.0, 18);
                                Healing.heal(owner, ally, cast.get(HEAL_PER_SECOND));
                            }));
                });
        kit.passive("kindness", Trigger.HEAL).buff(KitAttributes.HEALING_POWER, 0.08, 5);
        kit.passive("wellspring", Trigger.HEAL).cooldown(2).then(Kind.MANA, 5);
        kit.passive("serenity", Trigger.CAST).buff(KitAttributes.MANA_REGENERATION, 0.30, 4);
        kit.passive("shared_warmth", Trigger.HEAL).cooldown(1).then(Kind.MEND, 0.02);
        kit.passive("light_steps", Trigger.HEAL)
                .buff(KitAttributes.MOVEMENT_SPEED, STEPS, STEPS_SECONDS)
                .does((made, moment) -> {
                    Player healed = (Player) moment.other();
                    healed.getData(CharacterAttachments.KIT)
                            .buff(
                                    healed,
                                    made.id("light_steps").withSuffix("/" + KitAttributes.MOVEMENT_SPEED.label),
                                    KitAttributes.MOVEMENT_SPEED.attribute,
                                    STEPS,
                                    (int) (STEPS_SECONDS * 20.0));
                });
        kit.passive("radiant_strike", Trigger.BASIC)
                .every(4)
                .does(Healer::throwLight)
                .tells(sheet ->
                        sheet.share("heal_share", LIGHT_HEALS).value("radius", SkillFacts.Unit.BLOCKS, LIGHT_REACH));
        kit.passive("saint", Trigger.HEAL).healedBelow(0.40).cooldown(5).then(Kind.COOLDOWN, 2.5);
        kit.passive("second_dawn", Trigger.HURT).selfBelow(0.30).cooldown(45).then(Kind.MEND, 0.20);
    }

    private static void renew(Cast cast, Player ally, int second) {
        if (second * 20 <= cast.ticks(DURATION)) {
            cast.later(20, () -> {
                if (ally.isAlive() && ally.level() == cast.player.level()) {
                    Fx.RENEWAL.on(cast.level, ally, 1.0, 16);
                    Healing.heal(cast.player, ally, cast.get(HEAL_PER_SECOND));
                    renew(cast, ally, second + 1);
                }
            });
        }
    }

    private static void protector(ClassKit kit) {
        kit.ability("holy_ward", Flavor.HOLY, 30, 7)
                .with(WARD, 1.4, 8)
                .with(RANGE, 20)
                .up("thick_ward", WARD, 0.35)
                .up("lasting_ward", WARD_TIME, 4)
                .aimed(Aim.PLAYER)
                .gesture("holy_ward", 5)
                .onStart(cast -> Fx.WARD_WEAVE.between(cast.level, cast.player, cast.target, 1.0, 9, 5))
                .does(cast -> {
                    Player ally = (Player) cast.target;
                    cast.help(ally);
                    Fx.HOLY_WARD.on(cast.level, ally, 1.0, cast.ticks(WARD_TIME));
                });
        kit.ability("sanctuary", Flavor.HOLY, 45, 18)
                .with(BLESS, 0.25)
                .with(RADIUS, 5)
                .with(DURATION, 6)
                .up("open_gates", RADIUS, 1.5)
                .up("steadfast_walls", DURATION, 3)
                .up("holy_soil", SLOW, 0.30, 1.5)
                .gesture("sanctuary", 6)
                .does(cast -> {
                    Fx.SANCTUARY.at(
                            cast.level,
                            cast.player.position(),
                            cast.player.getYRot(),
                            cast.get(RADIUS),
                            cast.ticks(DURATION),
                            cast.has(SLOW) ? 1 : 0);
                    Zones.open(
                            "sanctuary",
                            cast.player,
                            cast.middle(),
                            cast.ticks(DURATION),
                            HALLOWS,
                            (level, owner, center) -> {
                                players(cast, center).forEach(ally -> ally.getData(CharacterAttachments.KIT)
                                        .bless(cast.get(BLESS), ally.tickCount, HALLOWS + 1));
                                cast.around(center).stream()
                                        .filter(enemy -> cast.has(SLOW))
                                        .forEach(cast::afflict);
                            });
                });
        kit.ability("guardian_angel", Flavor.HOLY, 120, 110)
                .with(WARD, 2.4, 10)
                .with(SHELTER, 0.25, 6)
                .with(RADIUS, 10)
                .with(VIGOR, 6.0)
                .up("silver_wings", WARD, 0.70)
                .up("long_vigil", SHELTER_TIME, 4)
                .up("healing_wings", HEAL, 1.0)
                .gesture("guardian_angel", 10)
                .onStart(cast -> Fx.ANGEL_CALLED.on(cast.level, cast.player, 1.0, 30))
                .does(cast -> {
                    List<Player> kept = players(cast, cast.middle());
                    kept.forEach(cast::healAndWard);
                    GuardianAngel angel = GuardianAngel.call(cast, kept);
                    kept.forEach(
                            ally -> Fx.ANGEL_WINGS.between(cast.level, ally, angel, 1.0, cast.ticks(SHELTER_TIME), 0));
                });
        kit.passive("calm_presence", Trigger.HURT).then(Kind.LESS, 0.05);
        kit.passive("answered_prayer", Trigger.HURT).cooldown(12).then(Kind.BARRIER, 0.10, 5);
        kit.special("inner_shield", sheet -> sheet.share("barrier_kept", KitEvents.BARRIER_KEPT)
                .share("kept_most", KitEvents.BARRIER_KEPT_MOST));
        kit.passive("patience", Trigger.HEAL).then(Kind.GUARD, 0.08, 4);
        kit.passive("shaming_light", Trigger.HURT).cooldown(4).then(Kind.WEAKEN, 0.15, 3);
        kit.passive("purity", Trigger.CAST).cooldown(10).then(Kind.CLEANSE, 1);
        kit.passive("martyr", Trigger.HURT)
                .selfBelow(0.50)
                .alone(Burdens.MARTYR_REACH)
                .then(Kind.LESS, 0.08);
        kit.special("martyr", sheet -> sheet.share("shared_damage", Burdens.MARTYR_SHARE)
                .share("spared", Burdens.MARTYR_SPARED));
        kit.special("shield_of_faith", sheet -> sheet.share("barrier_share", Burdens.FAITH_SHARE)
                .bonus("own_barrier", Burdens.FAITH_ALONE));
    }

    private static void judgment(ClassKit kit) {
        kit.ability("smite", Flavor.HOLY, 22, 5)
                .with(DAMAGE, 1.4)
                .with(RANGE, 18)
                .up("spreading_light", RADIUS, 2.5)
                .up("rebuke", WEAKEN, 0.15, 4)
                .up("grace", MEND, 0.04)
                .aimed(Aim.ENEMY)
                .gesture("smite", 5)
                .onStart(cast -> Fx.SMITE_CALL.on(cast.level, cast.player, 1.0, 7))
                .does(cast -> {
                    LivingEntity enemy = cast.target;
                    Vec3 at = enemy.position();
                    Fx.SMITE.on(cast.level, enemy, cast.get(RADIUS), 18, cast.player.getYRot());
                    if (cast.hit(enemy, DAMAGE, 1.0, cast.player.position())) {
                        cast.self();
                    }
                    if (cast.has(RADIUS)) {
                        cast.around(at.add(0.0, 0.5, 0.0)).stream()
                                .filter(near -> near != enemy)
                                .forEach(cast::hit);
                    }
                });
        kit.ability("hammer_of_justice", Flavor.HOLY, 35, 13)
                .with(DAMAGE, 1.0)
                .with(RANGE, 20)
                .with(STUN, 1.0)
                .with(SPLASH, HAMMER_SPLASH)
                .up("heavy_verdict", STUN, 0.5)
                .up("rolling_justice", BOUNCES, 2)
                .aimed(Aim.ENEMY)
                .gesture("hammer_of_justice", HAMMER_TICKS)
                .onStart(cast -> Fx.HAMMER_FORMS.between(
                        cast.level, cast.player, cast.target, 1.0, HAMMER_TICKS + 2, HAMMER_TICKS))
                .does(cast -> strike(cast, cast.target, 0, new HashSet<>(), new HashSet<>()));
        kit.ability("day_of_judgment", Flavor.HOLY, 120, 95)
                .with(DAMAGE, 1.0)
                .with(STRIKES, 8)
                .with(RADIUS, 8)
                .with(HEAL, 0.15)
                .up("seven_seals", STRIKES, 3)
                .up("mercy_and_wrath", HEAL, 0.15)
                .up("bared_sins", EXPOSE, 0.12, 5)
                .gesture("day_of_judgment", RAY_CALL)
                .onStart(cast -> Fx.JUDGMENT_CALL.on(
                        cast.level, cast.player, cast.get(RADIUS), RAY_CALL + RAY_FALLS + 8 * cast.count(STRIKES) + 8))
                .does(cast -> ray(cast, 0, null));
        kit.passive("zeal", Trigger.BASIC)
                .does((made, moment) -> Vfx.puff(
                        moment.level(),
                        moment.player(),
                        Flavor.HOLY,
                        moment.state().gather(ZEAL, moment.now(), ZEAL_TICKS, ZEALS)))
                .tells(sheet -> sheet.bonus("zeal", ZEAL_SHARE)
                        .bonus("at_most", ZEAL_SHARE * ZEALS)
                        .seconds("duration", ZEAL_TICKS));
        kit.prepares(cast -> {
            double zeal =
                    ZEAL_SHARE * cast.player.getData(CharacterAttachments.KIT).letGo(ZEAL, cast.player.tickCount);
            cast.strengthen(zeal, zeal);
        });
        kit.passive("searing_light", Trigger.BASIC).critical().then(Kind.BURN, 0.15, 3);
        kit.passive("righteous_fire", Trigger.FRIEND_HURT).buff(KitAttributes.SPELL_POWER, 0.10, 4);
        kit.passive("no_excuses", Trigger.ANY_HIT)
                .weakened()
                .then(Kind.DAMAGE, 0.06)
                .does((made, moment) -> Afflictions.prolongWeakness(moment.other(), PROLONGS, PROLONGS_MOST))
                .tells(sheet -> sheet.seconds("prolongs", PROLONGS).seconds("prolongs_most", PROLONGS_MOST));
        kit.passive("stern_words", Trigger.BASIC).every(4).then(Kind.WEAKEN, 0.10, 4);
        kit.passive("battle_prayer", Trigger.ABILITY).cooldown(1).then(Kind.MEND, 0.02);
        kit.passive("final_sentence", Trigger.ABILITY)
                .targetBelow(0.40)
                .perTarget(4)
                .does((made, moment) -> Echo.later(moment, SENTENCE_TICKS, () -> {
                    if (moment.other().isAlive()
                            && moment.other().level() == moment.player().level()) {
                        Echo.hurt(moment, moment.other(), moment.amount() * SENTENCE);
                        Fx.SMITE.on(
                                moment.level(),
                                moment.other(),
                                1.2,
                                18,
                                moment.player().getYRot());
                    }
                }))
                .tells(sheet -> sheet.share("second_light", SENTENCE).seconds("falls_after", SENTENCE_TICKS));
        kit.passive("inquisitor", Trigger.ABILITY).onto("accused", 6);
        kit.passive("inquisitor", Trigger.BASIC)
                .under("accused")
                .then(Kind.DAMAGE, 0.18)
                .tells(sheet -> sheet.value("duration", SkillFacts.Unit.SECONDS, 6));
    }

    private static void strike(Cast cast, LivingEntity victim, int jumps, Set<UUID> struck, Set<UUID> splashed) {
        struck.add(victim.getUUID());
        double share = Math.pow(JUMP, jumps);
        Vec3 at = victim.position();
        Fx.HAMMER_STRIKE.at(
                cast.level, at, cast.player.getYRot(), HAMMER_REACH, 44, (int) Math.ceil(victim.getBbHeight() * 10.0F));
        cast.hit(victim, DAMAGE, share);
        for (LivingEntity near : cast.around(at.add(0.0, 0.5, 0.0), HAMMER_REACH)) {
            if (near != victim && !struck.contains(near.getUUID()) && splashed.add(near.getUUID())) {
                cast.splash(near, share);
            }
        }
        if (jumps < cast.count(BOUNCES)) {
            Targeting.nearest(cast.player, victim, 7.0, 12).stream()
                    .filter(next -> !struck.contains(next.getUUID()))
                    .findFirst()
                    .ifPresent(next -> {
                        Fx.HAMMER_FORMS.between(cast.level, cast.player, next, 0.8, HAMMER_AGAIN + 2, HAMMER_AGAIN);
                        cast.later(HAMMER_AGAIN, () -> {
                            if (next.isAlive() && next.level() == cast.level) {
                                strike(cast, next, jumps + 1, struck, splashed);
                            }
                        });
                    });
        }
    }

    private static void ray(Cast cast, int index, Vec3 before) {
        List<LivingEntity> enemies = Targeting.enemiesAround(cast.player, cast.player.position(), cast.get(RADIUS));
        double turn = index * 2.4, out = cast.get(RADIUS) * (0.35 + 0.08 * (index % 7));
        LivingEntity enemy =
                enemies.isEmpty() ? null : enemies.get(cast.player.getRandom().nextInt(enemies.size()));
        Vec3 goal = enemy != null
                ? enemy.position()
                : cast.ground(cast.player.position().add(Math.cos(turn) * out, 0.5, Math.sin(turn) * out));
        int way = index == 0 ? RAY_FALLS : 8;
        boolean last = index + 1 >= cast.count(STRIKES);
        Fx.JUDGMENT_RAY.hunting(
                cast.level,
                cast.player,
                before == null ? goal : before,
                goal,
                enemy,
                last ? 1.0 : 0.0,
                way + (last ? 40 : 4),
                index);
        cast.later(way, () -> {
            boolean there = enemy != null && enemy.isAlive() && enemy.level() == cast.level;
            Vec3 at = there ? enemy.position() : goal;
            if (there && cast.hit(enemy)) {
                Fx.JUDGMENT_HIT.on(cast.level, enemy, 1.0, 14);
            }
            players(cast, cast.middle()).forEach(ally -> Healing.heal(cast.player, ally, cast.get(HEAL)));
            if (!last) {
                ray(cast, index + 1, at);
            }
        });
    }

    private static final double STEPS = 0.10, STEPS_SECONDS = 3.0;
    private static final double LIGHT_HEALS = 0.03, LIGHT_REACH = 8.0;
    private static final double ZEAL_SHARE = 0.04;
    private static final int ZEALS = 5, ZEAL_TICKS = 160;
    private static final String ZEAL = "zeal";
    private static final int PROLONGS = 20, PROLONGS_MOST = 120;
    private static final double SENTENCE = 0.35;
    private static final int SENTENCE_TICKS = 30;

    private static void throwLight(ClassKit kit, Passive.Moment moment) {
        Player healer = moment.player(), neediest = healer;
        for (Player friend : Burdens.friends(healer, LIGHT_REACH)) {
            if (friend.getHealth() / friend.getMaxHealth() < neediest.getHealth() / neediest.getMaxHealth()) {
                neediest = friend;
            }
        }
        if (neediest.getHealth() < neediest.getMaxHealth()) {
            Echo.heal(healer, neediest, neediest.getMaxHealth() * LIGHT_HEALS);
            Fx.RADIANT_STRIKE.between(moment.level(), moment.other(), neediest, 1.0, 14, 0);
        }
    }
}
