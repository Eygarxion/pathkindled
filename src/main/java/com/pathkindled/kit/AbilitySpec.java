package com.pathkindled.kit;

import com.pathkindled.combat.Casts;
import com.pathkindled.skill.Owned;
import com.pathkindled.skill.SkillFacts;
import com.pathkindled.skill.SkillFacts.Unit;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;

public final class AbilitySpec {
    public enum Aim {
        NONE,
        ENEMY,
        PLAYER
    }

    final String node;
    final Flavor flavor;
    final float mana;
    final int cooldownTicks;
    private Unit power;
    final Map<Param, Double> base = new EnumMap<>(Param.class);
    final Map<String, Map<Param, Double>> upgrades = new LinkedHashMap<>();
    String animation;
    int windup = Casts.WINDUP_TICKS;
    Aim aim = Aim.NONE;
    Predicate<Player> instead = player -> false;
    Consumer<Cast> action = cast -> {};
    Consumer<Cast> start = cast -> {};

    AbilitySpec(String node, Flavor flavor, float mana, double cooldownSeconds) {
        this.node = node;
        this.flavor = flavor;
        this.power = flavor.power();
        this.mana = mana;
        this.cooldownTicks = (int) Math.round(cooldownSeconds * 20.0);
    }

    public AbilitySpec with(Param param, double value) {
        base.put(param, value);
        return this;
    }

    public AbilitySpec with(Param param, double value, double seconds) {
        base.put(param, value);
        base.put(param.time, seconds);
        return this;
    }

    public AbilitySpec up(String upgrade, Param param, double amount) {
        upgrades.computeIfAbsent(upgrade, key -> new EnumMap<>(Param.class)).put(param, amount);
        return this;
    }

    public AbilitySpec up(String upgrade, Param param, double amount, double seconds) {
        return up(upgrade, param, amount).up(upgrade, param.time, seconds);
    }

    public AbilitySpec shot() {
        this.power = Unit.RANGED;
        return this;
    }

    public AbilitySpec gesture(String animation, int windup) {
        this.animation = animation;
        this.windup = windup;
        return this;
    }

    public AbilitySpec windup(int ticks) {
        this.windup = ticks;
        return this;
    }

    public String animation() {
        return animation;
    }

    public AbilitySpec aimed(Aim aim) {
        this.aim = aim;
        return this;
    }

    public AbilitySpec onStart(Consumer<Cast> start) {
        this.start = start;
        return this;
    }

    public AbilitySpec does(Consumer<Cast> action) {
        this.action = action;
        return this;
    }

    public String node() {
        return node;
    }

    public Map<Param, Double> base() {
        return base;
    }

    public Aim aim() {
        return aim;
    }

    public Unit power() {
        return power;
    }

    public AbilitySpec instead(Predicate<Player> instead) {
        this.instead = instead;
        return this;
    }

    public int windup() {
        return windup;
    }

    public float mana() {
        return mana;
    }

    public Flavor flavor() {
        return flavor;
    }

    public Map<String, Map<Param, Double>> upgrades() {
        return upgrades;
    }

    public double value(Param param, Owned owned) {
        double value = base.getOrDefault(param, 0.0);
        for (Map.Entry<String, Map<Param, Double>> upgrade : upgrades.entrySet()) {
            Double amount = upgrade.getValue().get(param);
            if (amount != null && owned.has(upgrade.getKey())) {
                value += amount;
            }
        }
        return value;
    }

    void describe(SkillFacts.Sheet sheet, Owned owned) {
        for (Param param : Param.values()) {
            double value = value(param, owned);
            if (param.label != null && value != 0.0) {
                fact(sheet, param, value, value, seconds(param, owned), seconds(param, owned));
            }
        }
    }

    void describe(String upgrade, SkillFacts.Sheet sheet, Owned owned) {
        Owned without = owned.without(upgrade), with = owned.with(upgrade);
        List<Param> touched = upgrades.get(upgrade).keySet().stream().toList();
        for (Param param : Param.values()) {
            if (param.label != null
                    && (touched.contains(param) || param.time != null && touched.contains(param.time))) {
                double before = value(param, without), after = value(param, with);
                fact(
                        sheet,
                        param,
                        before == 0.0 ? after : before,
                        after,
                        before == 0.0 ? seconds(param, with) : seconds(param, without),
                        seconds(param, with));
            }
        }
    }

    private double seconds(Param param, Owned owned) {
        return param.time == null ? 0.0 : value(param.time, owned);
    }

    private void fact(
            SkillFacts.Sheet sheet,
            Param param,
            double before,
            double after,
            double secondsBefore,
            double secondsAfter) {
        Unit unit = param.unit(power);
        double scale = (unit == Unit.PERCENT || unit.isPower() ? 100.0 : 1.0) * (param.negative ? -1.0 : 1.0);
        sheet.fact(
                param.isDamage(),
                param.label,
                unit,
                param.signed,
                before * scale,
                after * scale,
                secondsBefore,
                secondsAfter);
    }
}
