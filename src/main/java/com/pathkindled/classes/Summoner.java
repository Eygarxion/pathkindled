package com.pathkindled.classes;

import static com.pathkindled.kit.Param.*;
import static com.pathkindled.kit.Passive.Trigger;

import com.pathkindled.character.CharacterClass;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.CombatMarks;
import com.pathkindled.combat.Targeting;
import com.pathkindled.combat.Zones;
import com.pathkindled.kit.AbilitySpec.Aim;
import com.pathkindled.kit.Burdens;
import com.pathkindled.kit.Cast;
import com.pathkindled.kit.ClassKit;
import com.pathkindled.kit.Dots;
import com.pathkindled.kit.Echo;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitAttributes;
import com.pathkindled.kit.KitBolt.Look;
import com.pathkindled.kit.KitState;
import com.pathkindled.kit.Passive;
import com.pathkindled.kit.Passive.Kind;
import com.pathkindled.kit.Vfx;
import com.pathkindled.skill.Abilities;
import com.pathkindled.skill.AbilitySlot;
import com.pathkindled.skill.SkillFacts;
import com.pathkindled.summon.Helper;
import com.pathkindled.summon.Summons;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Summoner {
    private static final int RIBS_CLOSE = 4;
    private static final Helper.Kind[] ARMY = {
        Helper.Kind.GHOUL,
        Helper.Kind.BONE_ARCHER,
        Helper.Kind.GRAVE_GUARD,
        Helper.Kind.GHOUL,
        Helper.Kind.BONE_ARCHER,
        Helper.Kind.GHOUL
    };

    private Summoner() {}

    public static ClassKit create() {
        ClassKit kit = new ClassKit(CharacterClass.SUMMONER, Flavor.SPIRIT);
        spiritCalling(kit);
        curse(kit);
        necromancer(kit);
        return kit;
    }

    private static void sendAt(Cast cast) {
        Targeting.enemyInSight(cast.player, 24.0F).ifPresent(enemy -> Summons.hunt(cast.player, enemy));
    }

    private static void spiritCalling(ClassKit kit) {
        kit.ability("call_wolf", Flavor.SPIRIT, 40, 10)
                .with(DAMAGE, 0.21)
                .with(HEALTH, 0.36)
                .up("thick_pelt", HEALTH, 0.12)
                .up("sharp_fangs", DAMAGE, 0.05)
                .instead(Summons::sendAway)
                .gesture("call_wolf", 8)
                .onStart(cast -> Fx.WOLF_CALLED.on(cast.level, cast.player, 1.0, 16))
                .does(cast -> {
                    Summons.callCompanion(cast);
                    sendAt(cast);
                });
        kit.ability("hunting_howl", Flavor.SPIRIT, 30, 14)
                .with(RANGE, 28)
                .with(EXPOSE, 0.12, 6)
                .up("long_hunt", EXPOSE_TIME, 4)
                .up("chill_of_the_wild", SLOW, 0.30, 4)
                .up("one_with_the_pack", FOCUS, 0.10, 6)
                .aimed(Aim.ENEMY)
                .gesture("hunting_howl", 4)
                .onStart(cast -> Fx.HUNTING_HOWL.on(cast.level, cast.player, 1.0, 34))
                .does(cast -> {
                    CombatMarks.mark(cast.target, cast.player, cast.ticks(EXPOSE_TIME));
                    cast.afflict(cast.target);
                    cast.self();
                    Summons.order(cast.player, cast.target, cast.ticks(EXPOSE_TIME));
                    Fx.HUNTED_MARK.on(cast.level, cast.target, 1.0, cast.ticks(EXPOSE_TIME));
                });
        kit.ability("great_bear", Flavor.SPIRIT, 120, 110)
                .with(DAMAGE, 0.52)
                .with(HEALTH, 0.96)
                .with(LIFE, 25)
                .up("ancient_oath", LIFE, 8)
                .up("stone_hide", HEALTH, 0.28)
                .up("mountains_wrath", DAMAGE, 0.12)
                .gesture("great_bear", 8)
                .onStart(cast -> Fx.BEAR_CALLED.on(cast.level, cast.player, 1.0, 50))
                .does(cast -> {
                    Summons.callGroup(cast, List.of(Helper.Kind.SPIRIT_BEAR));
                    sendAt(cast);
                });
        kit.passive("pack_hunter", Trigger.BASIC).helpers(1).then(Kind.DAMAGE, 0.10);
        kit.passive("trailblazer", Trigger.CAST).buff(KitAttributes.MOVEMENT_SPEED, 0.12, 3);
        kit.passive("watchful_pack", Trigger.HURT).helpers(1).then(Kind.LESS, 0.10);
        kit.passive("spirit_feast", Trigger.HELPER_CRITICAL)
                .cooldown(1.5)
                .then(Kind.MANA, 6)
                .does((made, moment) -> Fx.SOUL_WISP.between(
                        moment.level(), moment.helper(), moment.player(), 1.0, 14, Flavor.SPIRIT.ordinal()))
                .tells(sheet ->
                        sheet.share("helper_critical", Summons.FEAST_CHANCE).bonus("helper_bite", Summons.FEAST_BITE));
        kit.passive("spirit_feast", Trigger.KILL)
                .without("animal", ANIMAL)
                .cooldown(1)
                .then(Kind.MANA, 5)
                .quiet();
        kit.passive("echoing_call", Trigger.BASIC).every(4).does(Summoner::call).tells(sheet -> sheet.bonus(
                        "helper_next", CALL)
                .share("spirit_bite", CALL_ALONE));
        kit.passive("life_bond", Trigger.HURT)
                .selfBelow(0.40)
                .without("helper", helper -> true)
                .cooldown(40)
                .then(Kind.MEND, 0.10)
                .quiet();
        kit.special("life_bond", sheet -> sheet.share("helper_bears", Burdens.BOND_SHARE)
                .value("range", SkillFacts.Unit.BLOCKS, Burdens.BOND_REACH));
        kit.special("alpha", sheet -> sheet.bonus("helper_damage", Summons.alphaShare()));
        kit.passive("wild_heart", Trigger.HELPER_HIT)
                .helperIs("animal", ANIMAL)
                .stack(KitAttributes.SPELL_POWER, 0.02, 6, 5);
        kit.passive("wild_heart", Trigger.KILL)
                .without("animal", ANIMAL)
                .buff(KitAttributes.SPELL_POWER, 0.12, 6)
                .quiet();
    }

    private static void curse(ClassKit kit) {
        kit.ability("curse_bolt", Flavor.DARK, 25, 6)
                .with(DAMAGE, 0.8)
                .with(DECAY, 0.18, 5)
                .up("lingering_curse", DECAY_TIME, 3)
                .up("hungry_curse", PIERCE, 2)
                .gesture("curse_bolt", 5)
                .onStart(cast -> Fx.CURSE_GATHERS.on(cast.level, cast.player, 1.0, 9))
                .does(cast -> cast.bolt(Look.SKULL)
                        .size(1.15)
                        .life(34)
                        .onEnd((bolt, where) -> Fx.CURSE_BREAKS.at(cast.level, where, bolt.getYRot(), 1.0, 18))
                        .shoot(cast.player, 1.4, 0.0));
        kit.ability("enfeeble", Flavor.DARK, 35, 15)
                .with(DAMAGE, 0.3)
                .with(RANGE, 22)
                .with(RADIUS, 4)
                .with(WEAKEN, 0.25, 6)
                .with(SLOW, 0.25, 4)
                .up("spreading_dread", RADIUS, 1.5)
                .up("cracked_shell", SUNDER, 0.25, 6)
                .up("grasping_shades", ROOT, 1.0)
                .gesture("enfeeble", 6)
                .does(cast -> {
                    Vec3 at = cast.spot(cast.get(RANGE));
                    Fx.ENFEEBLE.at(cast.level, at, cast.player.getYRot(), cast.get(RADIUS), 42);
                    cast.around(at.add(0.0, 0.5, 0.0)).forEach(enemy -> {
                        if (cast.hit(enemy)) {
                            Fx.ENFEEBLED.on(cast.level, enemy, 1.0, cast.ticks(WEAKEN_TIME));
                        }
                    });
                });
        kit.ability("abyss", Flavor.DARK, 120, 100)
                .with(PER_SECOND, 0.75)
                .with(RANGE, 26)
                .with(RADIUS, 5.5)
                .with(DURATION, 6)
                .with(WEAKEN, 0.20, 2)
                .up("yawning_dark", RADIUS, 1.5)
                .up("endless_night", DURATION, 2)
                .up("rotting_depths", DECAY, 0.25, 4)
                .gesture("abyss", 10)
                .onStart(cast -> Fx.DARK_GATHERS.on(cast.level, cast.player, 1.0, 13))
                .does(cast -> {
                    Vec3 at = cast.spot(cast.get(RANGE));
                    Fx.ABYSS.at(cast.level, at, cast.player.getYRot(), cast.get(RADIUS), cast.ticks(DURATION) + 26);
                    Zones.open(
                            "abyss", cast.player, at, cast.ticks(DURATION), 20, (level, owner, center) -> cast.around(
                                            center.add(0.0, 0.5, 0.0))
                                    .forEach(enemy -> {
                                        if (cast.hit(enemy, PER_SECOND, 1.0)) {
                                            Cast.push(enemy, center, -1.0);
                                            Fx.ABYSS_PULL.from(level, enemy, center, owner.getYRot(), 1.0, 12);
                                        }
                                    }));
                });
        kit.passive("ill_omen", Trigger.BASIC)
                .every(3)
                .then(Kind.DECAY, 0.15, 4)
                .of(Flavor.DARK);
        kit.passive("feeding_rot", Trigger.ANY_HIT).decaying().then(Kind.DAMAGE, 0.10);
        kit.passive("evil_eye", Trigger.ABILITY).then(Kind.WEAKEN, 0.10, 4);
        kit.passive("soul_sip", Trigger.BASIC).cooldown(2).then(Kind.LEECH, 0.06);
        kit.passive("prey_on_weakness", Trigger.ANY_HIT).weakened().then(Kind.DAMAGE, 0.12);
        kit.passive("dark_harvest", Trigger.DEATH)
                .cursedByYou()
                .does(Summoner::curseLeaps)
                .tells(sheet -> sheet.value("range", SkillFacts.Unit.BLOCKS, CURSE_LEAP)
                        .value("leaps", SkillFacts.Unit.NUMBER, CURSE_LEAPS));
        kit.passive("plague_bearer", Trigger.ABILITY)
                .decaying()
                .perTarget(4)
                .does((made, moment) -> {
                    Echo.hurt(moment, moment.other(), Dots.take(moment.other(), Dots.Kind.DECAY) * (1.0 + PLAGUE));
                    Fx.CURSE_BREAKS.at(
                            moment.level(),
                            moment.other().position().add(0.0, moment.other().getBbHeight() * 0.6, 0.0),
                            moment.player().getYRot(),
                            1.0,
                            18);
                })
                .tells(sheet -> sheet.bonus("rest_of_decay", PLAGUE));
        kit.passive("hex", Trigger.BASIC).critical().then(Kind.EXPOSE, 0.10, 5);
    }

    private static void necromancer(ClassKit kit) {
        kit.ability("raise_archer", Flavor.BONE, 40, 10)
                .with(DAMAGE, 0.34)
                .with(HEALTH, 0.36)
                .up("hardened_bones", HEALTH, 0.12)
                .up("grave_chill", SLOW, 0.20, 2)
                .instead(Summons::sendAway)
                .gesture("raise_archer", 8)
                .onStart(cast -> Fx.GRAVE_CALLED.on(cast.level, cast.player, 1.0, 36))
                .does(cast -> {
                    Summons.callCompanion(cast);
                    sendAt(cast);
                });
        kit.ability("bone_spikes", Flavor.BONE, 38, 15)
                .with(DAMAGE, 0.9)
                .with(RANGE, 20)
                .with(RADIUS, 3.5)
                .with(ROOT, 1.0)
                .up("field_of_bones", RADIUS, 1)
                .up("splintered_bones", BLEED, 5)
                .gesture("bone_spikes", 3)
                .does(cast -> {
                    Vec3 at = cast.spot(cast.get(RANGE));
                    Fx.BONE_SPIKES.at(cast.level, at, cast.player.getYRot(), cast.get(RADIUS), 42);
                    cast.later(
                            RIBS_CLOSE, () -> cast.around(at.add(0.0, 0.5, 0.0)).forEach(enemy -> {
                                if (cast.hit(enemy)) {
                                    Fx.BONE_BITE.on(cast.level, enemy, 1.0, 20, cast.player.getYRot());
                                }
                            }));
                });
        kit.ability("army_of_the_dead", Flavor.BONE, 120, 110)
                .with(DAMAGE, 0.18)
                .with(HEALTH, 0.32)
                .with(SUMMONS, 4)
                .with(LIFE, 20)
                .up("open_graves", SUMMONS, 2)
                .up("restless_dead", LIFE, 6)
                .up("iron_coffins", HEALTH, 0.12)
                .gesture("army_of_the_dead", 8)
                .onStart(cast -> Fx.ARMY_CALLED.on(cast.level, cast.player, 1.0, 70))
                .does(cast -> {
                    List<Helper.Kind> kinds = new ArrayList<>();
                    for (int index = 0; index < cast.count(SUMMONS); index++) {
                        kinds.add(ARMY[index % ARMY.length]);
                    }
                    Summons.callGroup(cast, kinds);
                    sendAt(cast);
                });
        kit.passive("cold_presence", Trigger.BASIC).helpers(1).then(Kind.SLOW, 0.15, 2);
        kit.passive("bone_wall", Trigger.HURT)
                .without("servant", SERVANT)
                .then(Kind.LESS, 0.05)
                .quiet();
        kit.special("bone_wall", sheet -> sheet.value("range", SkillFacts.Unit.BLOCKS, Burdens.WALL_REACH)
                .cooldown(Burdens.WALL_REST));
        kit.passive("gravekeepers_due", Trigger.HELPER_FALLS)
                .helperIs("servant", SERVANT)
                .then(Kind.MANA, 6)
                .does(Summoner::due)
                .tells(sheet -> sheet.share("call_sooner", DUE_SHARE)
                        .value("call_sooner_army", SkillFacts.Unit.SECONDS, DUE_TICKS / 20.0));
        kit.passive("gravekeepers_due", Trigger.KILL)
                .without("servant", SERVANT)
                .cooldown(1)
                .then(Kind.MANA, 5)
                .quiet();
        kit.passive("grave_rot", Trigger.HELPER_HIT)
                .helperIs("servant", SERVANT)
                .then(Kind.DECAY, 0.10, 3)
                .of(Flavor.BONE);
        kit.passive("grave_rot", Trigger.BASIC)
                .every(4)
                .without("servant", SERVANT)
                .then(Kind.DECAY, 0.10, 3)
                .of(Flavor.BONE)
                .quiet();
        kit.passive("dark_ritual", Trigger.CAST)
                .buff(KitAttributes.SPELL_POWER, 0.12, 6)
                .does(Summoner::pay)
                .tells(sheet -> sheet.share("helper_pays", RITUAL_SERVANT).share("health_cost", RITUAL_OWN));
        kit.passive("ribcage", Trigger.HURT)
                .selfBelow(0.30)
                .blow()
                .cooldown(45)
                .does((made, moment) -> Burdens.ribs(moment.player()))
                .tells(sheet -> sheet.value("ribs", SkillFacts.Unit.NUMBER, Burdens.RIBS)
                        .share("rib_takes", Burdens.RIB_TAKES)
                        .seconds("duration", Burdens.RIB_TICKS));
        kit.passive("marrow", Trigger.KILL)
                .with("servant", SERVANT)
                .cooldown(1)
                .does((made, moment) -> Summons.of(moment.player()).stream()
                        .filter(helper -> SERVANT.test(helper)
                                && helper.distanceTo(moment.player()) <= MARROW_REACH
                                && helper.getHealth() < helper.getMaxHealth())
                        .forEach(helper -> {
                            helper.heal((float) (helper.getMaxHealth() * MARROW));
                            Fx.SOUL_WISP.between(
                                    moment.level(), moment.other(), helper, 0.8, 14, Flavor.BONE.ordinal());
                        }))
                .tells(sheet ->
                        sheet.share("helper_heal", MARROW).value("range", SkillFacts.Unit.BLOCKS, MARROW_REACH));
        kit.passive("marrow", Trigger.BASIC)
                .critical()
                .without("servant", SERVANT)
                .cooldown(1)
                .then(Kind.MANA, 4)
                .quiet();
        kit.passive("lord_of_the_dead", Trigger.KILL)
                .ordinary()
                .cooldown(8)
                .does((made, moment) -> Summons.raise(moment.player(), moment.other()))
                .tells(sheet -> sheet.seconds("summon_time", Summons.RAISED_TICKS));
        kit.passive("reaper", Trigger.BASIC).decaying().then(Kind.DAMAGE, 0.18);
    }

    private static final Predicate<Helper> ANIMAL = helper -> helper.kind().isSpirit(), SERVANT = ANIMAL.negate();
    private static final double CALL = 0.60, CALL_ALONE = 0.30;
    private static final int CALL_TICKS = 80;
    private static final double CURSE_LEAP = 8.0;
    private static final int CURSE_LEAPS = 4, CURSE_REST = 200, CURSE_LEAST = 60;
    private static final double PLAGUE = 0.25;
    private static final double DUE_SHARE = 0.40;
    private static final int DUE_TICKS = 60, DUE_MOST = 5, DUE_FORGOTTEN = 800;
    private static final double RITUAL_SERVANT = 0.08, RITUAL_OWN = 0.03, RITUAL_LEAST = 0.20;
    private static final double MARROW = 0.12, MARROW_REACH = 16.0;

    private static void call(ClassKit kit, Passive.Moment moment) {
        Helper nearest = Summons.of(moment.player()).stream()
                .filter(Helper::stands)
                .min(Comparator.comparingDouble(helper -> helper.distanceToSqr(moment.other())))
                .orElse(null);
        if (nearest != null) {
            nearest.call(moment.other(), CALL, CALL_TICKS);
            Fx.ECHOING_CALL.between(moment.level(), moment.player(), nearest, 1.0, 12, 0);
        } else {
            Echo.hurt(moment, moment.other(), moment.amount() * CALL_ALONE);
            Fx.HELPER_HITS.on(
                    moment.level(),
                    moment.other(),
                    moment.other().getBbWidth(),
                    12,
                    moment.player().getYRot(),
                    Helper.Kind.SPIRIT_WOLF.ordinal());
        }
    }

    private static void curseLeaps(ClassKit kit, Passive.Moment moment) {
        LivingEntity dead = moment.other();
        KitState state = moment.state();
        LivingEntity next = Targeting.nearest(moment.player(), dead, CURSE_LEAP, 8).stream()
                .filter(dead::hasLineOfSight)
                .findFirst()
                .orElse(null);
        if (next == null || state.gathered("dark_harvest", moment.now()) >= CURSE_LEAPS) {
            return;
        }
        state.gather("dark_harvest", moment.now(), CURSE_REST, CURSE_LEAPS);
        if (Dots.isFrom(dead, Dots.Kind.DECAY, moment.player())) {
            Dots.apply(
                    next,
                    Dots.Kind.DECAY,
                    moment.player(),
                    Dots.strength(dead, Dots.Kind.DECAY),
                    Math.max(CURSE_LEAST, Dots.left(dead, Dots.Kind.DECAY)));
        }
        if (Afflictions.isWeakenedBy(dead, moment.player())) {
            Afflictions.applyWeakness(
                    next,
                    Math.max(CURSE_LEAST, Afflictions.weakFor(dead)),
                    Afflictions.weakness(dead),
                    moment.player());
        }
        if (Dots.exposed(dead) > 0.0) {
            Dots.expose(next, Dots.exposed(dead), Math.max(CURSE_LEAST, Dots.exposedFor(dead)));
        }
        Fx.CURSE_LEAPS.between(moment.level(), dead, next, 1.0, 14, 0);
    }

    private static void due(ClassKit kit, Passive.Moment moment) {
        Player owner = moment.player();
        boolean lasting = moment.helper().until() == 0L;
        for (AbilitySlot slot : AbilitySlot.values()) {
            if (Abilities.equipped(owner, slot)
                    .filter(kit.id(moment.helper().ability())::equals)
                    .isEmpty()) {
                continue;
            }
            if (lasting) {
                long left = Math.max(
                        0L, Abilities.readyAt(owner, slot) - owner.level().getGameTime());
                Abilities.reduceCooldown(owner, slot, (int) Math.round(left * DUE_SHARE));
            } else if (moment.state().gathered("gravekeepers_due", moment.now()) < DUE_MOST) {
                moment.state().gather("gravekeepers_due", moment.now(), DUE_FORGOTTEN, DUE_MOST);
                Abilities.reduceCooldown(owner, slot, DUE_TICKS);
            }
        }
        Fx.SOUL_WISP.between(moment.level(), moment.helper(), owner, 1.0, 16, Flavor.BONE.ordinal());
    }

    private static void pay(ClassKit kit, Passive.Moment moment) {
        Player owner = moment.player();
        List<Helper> servants = Summons.of(owner).stream().filter(SERVANT).toList();
        servants.forEach(servant -> {
            servant.setHealth(Math.max(1.0F, (float) (servant.getHealth() - servant.getMaxHealth() * RITUAL_SERVANT)));
            Fx.SOUL_WISP.between(moment.level(), servant, owner, 0.8, 12, Flavor.DARK.ordinal());
        });
        if (servants.isEmpty()) {
            double least = owner.getMaxHealth() * RITUAL_LEAST;
            if (owner.getHealth() > least) {
                owner.setHealth((float) Math.max(least, owner.getHealth() - owner.getMaxHealth() * RITUAL_OWN));
                Vfx.puff(moment.level(), owner, Flavor.DARK, 6);
            }
        }
    }
}
