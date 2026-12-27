package com.pathkindled.kit;

import com.pathkindled.Pathkindled;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.Barriers;
import com.pathkindled.combat.CombatEvents;
import com.pathkindled.combat.CombatHit;
import com.pathkindled.combat.CombatMarks;
import com.pathkindled.combat.Controls;
import com.pathkindled.combat.DamageKind;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.Powers;
import com.pathkindled.combat.Targeting;
import com.pathkindled.resource.Resources;
import com.pathkindled.skill.Abilities;
import com.pathkindled.skill.AbilitySlot;
import com.pathkindled.skill.SkillFacts;
import com.pathkindled.skill.SkillFacts.Unit;
import com.pathkindled.summon.Called;
import com.pathkindled.summon.Helper;
import com.pathkindled.summon.Summons;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.Tags;

public final class Passive {
    public static final TagKey<Item> METAL = TagKey.create(Registries.ITEM, Pathkindled.id("metal_armor"));

    public enum Trigger {
        BASIC,
        ABILITY,
        ANY_HIT,
        HURT,
        KILL,
        CAST,
        BLOCK,
        HEAL,
        PARRY,
        FRIEND_HURT,
        DEATH,
        HELPER_HIT,
        HELPER_CRITICAL,
        HELPER_FALLS,
        SHOT,
        MISS,
        HOLD_ENDS;

        boolean isHit() {
            return this == BASIC || this == ABILITY || this == ANY_HIT;
        }
    }

    public record Moment(
            Player player, KitState state, CombatHit hit, LivingEntity other, float amount, Helper helper) {
        public int now() {
            return player.tickCount;
        }

        public ServerLevel level() {
            return (ServerLevel) player.level();
        }
    }

    public interface Deed {
        void does(ClassKit kit, Moment moment);
    }

    private record Scaled(Kind kind, ToDoubleFunction<Moment> share) {}

    public record Condition(String name, double number, Predicate<Moment> test) {}

    public record Effect(Kind kind, KitAttributes attribute, double amount, double seconds, double extra) {}

    public enum Kind {
        DAMAGE("bonus_damage", Unit.PERCENT, true),
        CRITICAL("critical_chance", Unit.PERCENT, true),
        LESS("damage_taken", Unit.PERCENT, true),
        BUFF(null, Unit.PERCENT, true),
        STACK(null, Unit.PERCENT, true),
        GUARD("damage_taken", Unit.PERCENT, true),
        EMPOWER("next_hit", Unit.PERCENT, true),
        MANA("mana_gain", Unit.NUMBER, false),
        MEND("self_heal", Unit.PERCENT, false),
        LEECH("leech", Unit.PERCENT, false),
        BARRIER("barrier", Unit.PERCENT, false),
        SLOW("slow", Unit.PERCENT, false),
        ROOT("root", Unit.SECONDS, false),
        STUN("stun", Unit.SECONDS, false),
        WEAKEN("enemy_damage", Unit.PERCENT, true),
        SUNDER("enemy_armor", Unit.PERCENT, true),
        EXPOSE("damage_taken_by_enemy", Unit.PERCENT, true),
        BLEED("bleeding", Unit.SECONDS, false),
        POISON("poison_stacks", Unit.NUMBER, false),
        MARK("mark", Unit.SECONDS, false),
        BURN("burn", null, false),
        DECAY("decay", null, false),
        SPLASH("splash", Unit.PERCENT, false),
        PUSH("push", Unit.BLOCKS, false),
        COOLDOWN("cooldown_cut", Unit.SECONDS, false),
        REFLECT("reflect", Unit.PERCENT, false),
        CLEANSE(null, null, false),
        WOUND("enemy_healing", Unit.PERCENT, true);

        final String label;
        final Unit unit;
        final boolean signed;

        Kind(String label, Unit unit, boolean signed) {
            this.label = label;
            this.unit = unit;
            this.signed = signed;
        }

        boolean beforeHit() {
            return this == DAMAGE || this == CRITICAL || this == LESS;
        }

        boolean lowers() {
            return this == LESS || this == GUARD || this == WEAKEN || this == SUNDER || this == WOUND;
        }
    }

    final String node;
    final String name;
    final Trigger trigger;
    final List<Condition> conditions = new ArrayList<>();
    final List<Effect> effects = new ArrayList<>();
    private final List<Scaled> scaled = new ArrayList<>();
    private final List<Deed> deeds = new ArrayList<>();
    private final List<Consumer<SkillFacts.Sheet>> facts = new ArrayList<>();
    private Deed whenOver;
    boolean quiet;
    private String called;
    private boolean each;
    int perUse;
    int every = 1;
    int cooldownTicks;
    int perTargetTicks;
    Flavor flavor;

    Passive(String node, String name, Trigger trigger) {
        this.node = node;
        this.name = name;
        this.trigger = trigger;
    }

    public Passive every(int count) {
        every = count;
        return this;
    }

    public Passive cooldown(double seconds) {
        cooldownTicks = (int) Math.round(seconds * 20.0);
        return this;
    }

    public Passive perTarget(double seconds) {
        perTargetTicks = (int) Math.round(seconds * 20.0);
        return this;
    }

    public Passive perUse(int most) {
        perUse = most;
        return this;
    }

    public Passive called(String label) {
        called = label;
        return this;
    }

    public Passive quiet() {
        quiet = true;
        return this;
    }

    public Passive each() {
        each = true;
        return this;
    }

    private Passive when(String name, double number, Predicate<Moment> test) {
        conditions.add(new Condition(name, number, test));
        return this;
    }

    public Passive critical() {
        return when("critical", Double.NaN, moment -> moment.hit().critical());
    }

    public Passive behind() {
        return when("behind", Double.NaN, moment -> CombatEvents.isBehind(moment.other(), moment.player()));
    }

    public Passive targetBelow(double share) {
        return when(
                "target_below",
                share,
                moment -> moment.other().getHealth() < moment.other().getMaxHealth() * share);
    }

    public Passive targetAbove(double share) {
        return when(
                "target_above",
                share,
                moment -> moment.other().getHealth() > moment.other().getMaxHealth() * share);
    }

    public Passive selfBelow(double share) {
        return when(
                "self_below",
                share,
                moment -> moment.player().getHealth() < moment.player().getMaxHealth() * share);
    }

    public Passive selfAbove(double share) {
        return when(
                "self_above",
                share,
                moment -> moment.player().getHealth() > moment.player().getMaxHealth() * share);
    }

    public Passive farther(double blocks) {
        return when("farther", blocks, moment -> moment.other().distanceTo(moment.player()) > blocks);
    }

    public Passive nearer(double blocks) {
        return when("nearer", blocks, moment -> moment.other().distanceTo(moment.player()) <= blocks);
    }

    public Passive hindered() {
        return when("hindered", Double.NaN, moment -> Controls.isHindered(moment.other()));
    }

    public Passive burning() {
        return when("burning", Double.NaN, moment -> Dots.has(moment.other(), Dots.Kind.BURN));
    }

    public Passive decaying() {
        return when("decaying", Double.NaN, moment -> Dots.has(moment.other(), Dots.Kind.DECAY));
    }

    public Passive bleeding() {
        return when("bleeding", Double.NaN, moment -> Afflictions.isBleeding(moment.other()));
    }

    public Passive weakened() {
        return when("weakened", Double.NaN, moment -> Afflictions.weakness(moment.other()) > 0.0F);
    }

    public Passive sundered() {
        return when("sundered", Double.NaN, moment -> Dots.isSundered(moment.other()));
    }

    public Passive marked() {
        return when("marked", Double.NaN, moment -> CombatMarks.isMarked(moment.other(), moment.player()));
    }

    public Passive barrierUp() {
        return when(
                "barrier_up",
                Double.NaN,
                moment ->
                        Barriers.left(moment.player()) > 0.0F || moment.state().active("second_wind", moment.now()));
    }

    public Passive inFront(double degrees) {
        return when("in_front", degrees, moment -> CombatEvents.isBefore(moment.player(), moment.other(), degrees));
    }

    public Passive blow() {
        return when("blow", Double.NaN, moment -> !moment.state().lingering);
    }

    public Passive heavy(double share) {
        return when("heavy", share, moment -> moment.amount() >= moment.player().getMaxHealth() * share);
    }

    public Passive healedBelow(double share) {
        return when(
                "healed_below",
                share,
                moment -> moment.other().getHealth() - moment.amount()
                        < moment.other().getMaxHealth() * share);
    }

    public Passive fallsBelow(double share) {
        return when(
                "falls_below",
                share,
                moment -> moment.other().getHealth() < moment.other().getMaxHealth() * share
                        && moment.other().getHealth() + moment.amount()
                                >= moment.other().getMaxHealth() * share);
    }

    public Passive duel(double blocks) {
        return when(
                "duel",
                blocks,
                moment ->
                        Targeting.enemiesAround(moment.player(), moment.player().position(), blocks)
                                        .size()
                                == 1);
    }

    public Passive alone(double blocks) {
        return when("alone", blocks, moment -> Burdens.friends(moment.player(), blocks)
                .isEmpty());
    }

    public Passive paused(double seconds) {
        return when("paused", seconds, moment -> moment.state().sinceBasic(moment.now()) >= seconds * 20.0);
    }

    public Passive walked(double blocks) {
        return when("walked", blocks, moment -> moment.state().walked() >= blocks);
    }

    public Passive several(int most) {
        return when(
                "several",
                Double.NaN,
                moment -> moment.state().struckNow(moment.now()) >= 2
                        && moment.state().struckNow(moment.now()) <= most + 1);
    }

    public Passive slowed() {
        return when("slowed", Double.NaN, moment -> Controls.isSlowed(moment.other()));
    }

    public Passive burningByYou() {
        return when("own_burn", Double.NaN, moment -> Dots.isFrom(moment.other(), Dots.Kind.BURN, moment.player()));
    }

    public Passive cursedByYou() {
        return when(
                "own_curse",
                Double.NaN,
                moment -> Dots.isFrom(moment.other(), Dots.Kind.DECAY, moment.player())
                        || Afflictions.isWeakenedBy(moment.other(), moment.player()));
    }

    public Passive conducts() {
        return when(
                "conducts", Double.NaN, moment -> moment.other().isInWaterRainOrBubble() || metal(moment.other()) >= 2);
    }

    private static long metal(LivingEntity one) {
        long pieces = 0;
        for (ItemStack piece : one.getArmorSlots()) {
            pieces += piece.is(METAL) ? 1 : 0;
        }
        return pieces;
    }

    public Passive arrow() {
        return when("arrow", Double.NaN, moment -> moment.hit().missile() instanceof AbstractArrow);
    }

    public Passive melee() {
        return when("melee", Double.NaN, moment -> moment.hit().kind() == DamageKind.DIRECT);
    }

    public Passive during(String what) {
        return when("during", Double.NaN, moment -> moment.state().active(what, moment.now()));
    }

    public Passive under(String what) {
        return when("under", Double.NaN, moment -> moment.state()
                .active(what + "/" + moment.other().getUUID(), moment.now()));
    }

    public Passive with(String kinds, Predicate<Helper> fits) {
        return when("with_" + kinds, Double.NaN, moment -> Summons.of(moment.player()).stream()
                .anyMatch(fits));
    }

    public Passive without(String kinds, Predicate<Helper> fits) {
        return when("without_" + kinds, Double.NaN, moment -> Summons.of(moment.player()).stream()
                .noneMatch(fits));
    }

    public Passive helperIs(String kinds, Predicate<Helper> fits) {
        return when("helper_" + kinds, Double.NaN, moment -> fits.test(moment.helper()));
    }

    public Passive ordinary() {
        return when(
                "ordinary",
                Double.NaN,
                moment -> !(moment.other() instanceof Player)
                        && !(moment.other() instanceof Called)
                        && !moment.other().getType().is(Tags.EntityTypes.BOSSES));
    }

    public Passive afterCast(double seconds) {
        return when("after_cast", seconds, moment -> moment.now() - moment.state().lastCast <= seconds * 20.0);
    }

    public Passive unhurtFor(double seconds) {
        return when("unhurt_for", seconds, moment -> moment.now() - moment.state().lastHurt > seconds * 20.0);
    }

    public Passive afterHurt(double seconds) {
        return when("after_hurt", seconds, moment -> moment.now() - moment.state().lastHurt <= seconds * 20.0);
    }

    public Passive surrounded(int enemies) {
        return when(
                "surrounded",
                enemies,
                moment ->
                        Targeting.enemiesAround(moment.player(), moment.player().position(), 5.0)
                                        .size()
                                >= enemies);
    }

    public Passive airborne() {
        return when("airborne", Double.NaN, moment -> !moment.player().onGround());
    }

    public Passive manaAbove(double share) {
        return when(
                "mana_above",
                share,
                moment -> Resources.current(moment.player()) > Resources.maximum(moment.player()) * share);
    }

    public Passive helpers(int count) {
        return when("helpers", count, moment -> Summons.of(moment.player()).size() >= count);
    }

    private Passive then(Kind kind, KitAttributes attribute, double amount, double seconds, double extra) {
        effects.add(new Effect(kind, attribute, amount, seconds, extra));
        return this;
    }

    public Passive then(Kind kind, double amount) {
        return then(kind, null, amount, 0.0, 0.0);
    }

    public Passive then(Kind kind, double amount, double seconds) {
        return then(kind, null, amount, seconds, 0.0);
    }

    public Passive buff(KitAttributes attribute, double share, double seconds) {
        return then(Kind.BUFF, attribute, share, seconds, 0.0);
    }

    public Passive stack(KitAttributes attribute, double share, int most, double seconds) {
        return then(Kind.STACK, attribute, share, seconds, most);
    }

    public Passive more(ToDoubleFunction<Moment> share) {
        scaled.add(new Scaled(Kind.DAMAGE, share));
        return this;
    }

    public Passive sharper(ToDoubleFunction<Moment> share) {
        scaled.add(new Scaled(Kind.CRITICAL, share));
        return this;
    }

    public Passive does(Deed deed) {
        deeds.add(deed);
        return this;
    }

    public Passive tells(Consumer<SkillFacts.Sheet> lines) {
        facts.add(lines);
        return this;
    }

    public Passive whenOver(Deed deed) {
        whenOver = deed;
        return this;
    }

    public Passive onto(String what, double seconds) {
        return does((kit, moment) -> moment.state()
                .start(what + "/" + moment.other().getUUID(), moment.now(), (int) Math.round(seconds * 20.0)));
    }

    public Passive opens(String what, double seconds) {
        return does((kit, moment) -> moment.state().start(what, moment.now(), (int) Math.round(seconds * 20.0)));
    }

    public Passive splash(double share, double radius) {
        return then(Kind.SPLASH, null, share, 0.0, radius);
    }

    public Passive of(Flavor flavor) {
        this.flavor = flavor;
        return this;
    }

    public String node() {
        return node;
    }

    public String name() {
        return name;
    }

    public boolean isQuiet() {
        return quiet;
    }

    public Flavor flavor() {
        return flavor;
    }

    public Trigger trigger() {
        return trigger;
    }

    public List<Condition> conditions() {
        return conditions;
    }

    public List<Effect> effects() {
        return effects;
    }

    public int every() {
        return every;
    }

    public int cooldownTicks() {
        return cooldownTicks;
    }

    public int perTargetTicks() {
        return perTargetTicks;
    }

    boolean hasBefore() {
        return !scaled.isEmpty()
                || effects.stream().anyMatch(effect -> effect.kind().beforeHit());
    }

    boolean hasAfter() {
        return !deeds.isEmpty()
                || effects.stream().anyMatch(effect -> !effect.kind().beforeHit());
    }

    private String key() {
        return "passive/" + name;
    }

    public boolean passes(Moment moment) {
        KitState state = moment.state();
        int now = moment.now();
        if (every > 1 && state.count(key(), now, 60) % every != 0) {
            return false;
        }
        for (Condition condition : conditions) {
            if (!condition.test().test(moment)) {
                return false;
            }
        }
        String use = key() + "/used";
        if (cooldownTicks > 0 && !state.active(use, now) && !state.tryUse(key(), now, cooldownTicks)) {
            return false;
        }
        if (cooldownTicks > 0) {
            state.start(use, now, 1);
        }
        if (perTargetTicks > 0 && !state.tryUse(key() + "/" + moment.other().getUUID(), now, perTargetTicks)) {
            return false;
        }
        return perUse == 0 || state.onceMore(key(), perUse);
    }

    void before(CombatHit hit, Moment moment) {
        for (Scaled one : scaled) {
            float share = (float) one.share().applyAsDouble(moment);
            if (one.kind() == Kind.CRITICAL) {
                hit.addCriticalChance(share);
            } else {
                hit.addBonus(share);
            }
        }
        for (Effect effect : effects) {
            switch (effect.kind()) {
                case DAMAGE -> hit.addBonus((float) effect.amount());
                case CRITICAL -> hit.addCriticalChance((float) effect.amount());
                default -> {}
            }
        }
    }

    double less() {
        return effects.stream()
                .filter(effect -> effect.kind() == Kind.LESS)
                .mapToDouble(Effect::amount)
                .sum();
    }

    void after(ClassKit kit, Moment moment) {
        Player player = moment.player();
        LivingEntity other = moment.other();
        KitState state = moment.state();
        Flavor made = flavor != null ? flavor : kit.flavor;
        for (Effect effect : effects) {
            double amount = effect.amount();
            int ticks = (int) Math.round(effect.seconds() * 20.0);
            boolean alive = other != null && other.isAlive();
            switch (effect.kind()) {
                case DAMAGE, CRITICAL, LESS -> {}
                case BUFF ->
                    state.buff(
                            player,
                            kit.id(node).withSuffix("/" + effect.attribute().label),
                            effect.attribute().attribute,
                            amount,
                            ticks);
                case STACK -> {
                    var id = kit.id(node).withSuffix("/" + effect.attribute().label);
                    int height = state.hasBuff(id)
                            ? Math.min(
                                    (int) effect.extra(),
                                    each
                                            ? state.countEach(key() + "/height", moment.now(), ticks)
                                            : state.count(key() + "/height", moment.now(), ticks))
                            : 1;
                    if (!state.hasBuff(id)) {
                        state.resetCount(key() + "/height", moment.now());
                    }
                    state.buff(player, id, effect.attribute().attribute, amount * height, ticks);
                }
                case GUARD -> state.guard(key(), amount, moment.now() + ticks);
                case EMPOWER -> state.empower(key(), amount, moment.now() + ticks);
                case MANA -> Resources.restore(player, (float) amount);
                case MEND -> Healing.heal(player, (float) (player.getMaxHealth() * amount));
                case LEECH -> Healing.heal(player, (float) (moment.amount() * amount));
                case BARRIER ->
                    Barriers.grant(
                            player,
                            (float) (player.getMaxHealth() * amount),
                            ticks,
                            null,
                            whenOver == null ? null : left -> whenOver.does(kit, moment));
                case CLEANSE -> Controls.clear(player);
                case COOLDOWN -> {
                    for (AbilitySlot slot : AbilitySlot.values()) {
                        Abilities.reduceCooldown(player, slot, (int) Math.round(amount * 20.0));
                    }
                }
                case SPLASH -> {
                    if (other != null && player.level() instanceof ServerLevel level) {
                        Fx shown = Fx.of(node);
                        Targeting.nearest(player, other, effect.extra(), 6).forEach(near -> {
                            Afflictions.hurt(level, near, Echo.TYPE, player, (float) (moment.amount() * amount));
                            if (shown != null) {
                                shown.between(level, other, near, 1.0, 12, 0);
                            }
                        });
                    }
                }
                case REFLECT -> {
                    if (alive && player.level() instanceof ServerLevel level) {
                        Afflictions.hurt(level, other, Echo.TYPE, player, (float) (moment.amount() * amount));
                        Vfx.puff(level, other, made, 6);
                    }
                }
                default -> {
                    if (alive) {
                        afflict(effect, player, other, made, ticks);
                    }
                }
            }
        }
        deeds.forEach(deed -> deed.does(kit, moment));
    }

    private static void afflict(Effect effect, Player player, LivingEntity target, Flavor made, int ticks) {
        double amount = effect.amount();
        switch (effect.kind()) {
            case SLOW -> Controls.slow(target, amount, ticks);
            case ROOT -> Controls.root(target, (int) Math.round(amount * 20.0), player);
            case STUN -> Controls.stun(target, (int) Math.round(amount * 20.0), player);
            case WEAKEN -> Afflictions.applyWeakness(target, ticks, (float) amount, player);
            case WOUND -> Afflictions.wound(target, ticks, (float) amount);
            case SUNDER -> Dots.sunder(target, amount, ticks);
            case EXPOSE -> Dots.expose(target, amount, ticks);
            case BLEED -> Afflictions.applyBleed(target, player, (int) Math.round(amount * 20.0));
            case POISON -> Afflictions.applyPoison(target, player, (int) amount, 0.0F);
            case MARK -> CombatMarks.mark(target, player, (int) Math.round(amount * 20.0));
            case BURN -> Dots.apply(target, Dots.Kind.BURN, player, (float) (amount * power(player, made)), ticks);
            case DECAY -> Dots.apply(target, Dots.Kind.DECAY, player, (float) (amount * power(player, made)), ticks);
            case PUSH -> Cast.push(target, player.position(), amount);
            default -> throw new IllegalStateException(effect.kind() + " has no target");
        }
    }

    private static float power(Player player, Flavor flavor) {
        return flavor.power() == Unit.SPELL ? Powers.spell(player) : Powers.attack(player);
    }

    void describe(SkillFacts.Sheet sheet, Flavor classFlavor) {
        if (quiet) {
            return;
        }
        Flavor made = flavor != null ? flavor : classFlavor;
        for (Effect effect : effects) {
            Kind kind = effect.kind();
            String label = effect.attribute() != null ? effect.attribute().label : called != null ? called : kind.label;
            if (label == null) {
                continue;
            }
            Unit unit = kind.unit != null ? kind.unit : made.power();
            double shown = effect.amount()
                    * (kind.unit == null || unit == Unit.PERCENT ? 100.0 : 1.0)
                    * (kind.lowers() ? -1.0 : 1.0);
            sheet.fact(false, label, unit, kind.signed, shown, shown, effect.seconds(), effect.seconds());
            if (kind == Kind.STACK) {
                sheet.fact(false, "at_most", unit, true, shown * effect.extra(), shown * effect.extra(), 0.0, 0.0);
            }
            if (kind == Kind.SPLASH) {
                sheet.value("radius", Unit.BLOCKS, effect.extra());
            }
        }
        facts.forEach(lines -> lines.accept(sheet));
        if (cooldownTicks > 0) {
            sheet.cooldown(cooldownTicks);
        }
        if (perTargetTicks > 0) {
            sheet.seconds("per_target", perTargetTicks);
        }
    }
}
