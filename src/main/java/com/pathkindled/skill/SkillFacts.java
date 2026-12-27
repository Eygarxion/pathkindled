package com.pathkindled.skill;

import com.pathkindled.character.CharacterClass;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

public final class SkillFacts {
    public enum Unit {
        NUMBER,
        PERCENT,
        SECONDS,
        BLOCKS,
        DEGREES,
        ATTACK,
        RANGED,
        SPELL,
        HEALING;

        public boolean isPower() {
            return compareTo(ATTACK) >= 0;
        }
    }

    public record Fact(
            String label,
            Unit unit,
            boolean signed,
            double before,
            double value,
            double secondsBefore,
            double seconds) {
        public Fact(String label, Unit unit, boolean signed, double before, double value) {
            this(label, unit, signed, before, value, 0.0, 0.0);
        }

        public boolean changes() {
            return before != value || secondsBefore != seconds;
        }
    }

    @FunctionalInterface
    public interface Source {
        void describe(String node, Sheet sheet);
    }

    public static final class Sheet {
        private final String node;
        private final Owned owned;
        private final List<Fact> damage = new ArrayList<>(), rest = new ArrayList<>();

        private Sheet(String node, Owned owned) {
            this.node = node;
            this.owned = owned;
        }

        private Sheet add(List<Fact> list, String label, Unit unit, boolean signed, double before, double value) {
            list.add(new Fact(label, unit, signed, round(before), round(value)));
            return this;
        }

        public Sheet fact(
                boolean first,
                String label,
                Unit unit,
                boolean signed,
                double before,
                double value,
                double secondsBefore,
                double seconds) {
            (first ? damage : rest)
                    .add(new Fact(
                            label, unit, signed, round(before), round(value), round(secondsBefore), round(seconds)));
            return this;
        }

        public Owned owned() {
            return owned;
        }

        public Sheet damage(String label, ToDoubleFunction<Owned> share) {
            return power(label, Unit.ATTACK, share);
        }

        public Sheet power(String label, Unit power, ToDoubleFunction<Owned> share) {
            double value = share.applyAsDouble(owned) * 100.0;
            return add(damage, label, power, false, value, value);
        }

        public Sheet raisesDamage(String label, ToDoubleFunction<Owned> share) {
            return raisesPower(label, Unit.ATTACK, share);
        }

        public Sheet raisesPower(String label, Unit power, ToDoubleFunction<Owned> share) {
            return add(
                    damage,
                    label,
                    power,
                    false,
                    share.applyAsDouble(owned.without(node)) * 100.0,
                    share.applyAsDouble(owned.with(node)) * 100.0);
        }

        public Sheet bonus(String label, double share) {
            return add(rest, label, Unit.PERCENT, true, share * 100.0, share * 100.0);
        }

        public Sheet raisesBonus(String label, ToDoubleFunction<Owned> share) {
            return add(
                    rest,
                    label,
                    Unit.PERCENT,
                    true,
                    share.applyAsDouble(owned.without(node)) * 100.0,
                    share.applyAsDouble(owned.with(node)) * 100.0);
        }

        public Sheet share(String label, double share) {
            return add(rest, label, Unit.PERCENT, false, share * 100.0, share * 100.0);
        }

        public Sheet value(String label, Unit unit, double value) {
            return add(rest, label, unit, false, value, value);
        }

        public Sheet value(String label, Unit unit, ToDoubleFunction<Owned> value) {
            return value(label, unit, value.applyAsDouble(owned));
        }

        public Sheet changes(String label, Unit unit, ToDoubleFunction<Owned> value) {
            return add(
                    rest,
                    label,
                    unit,
                    false,
                    value.applyAsDouble(owned.without(node)),
                    value.applyAsDouble(owned.with(node)));
        }

        public Sheet seconds(String label, int ticks) {
            return value(label, Unit.SECONDS, ticks / 20.0);
        }

        public Sheet cooldown(int ticks) {
            return seconds("cooldown", ticks);
        }
    }

    private static final Map<CharacterClass, Source> SOURCES = new EnumMap<>(CharacterClass.class);

    private SkillFacts() {}

    public static void register(CharacterClass characterClass, Source source) {
        SOURCES.put(characterClass, source);
    }

    public static List<Fact> of(
            CharacterClass characterClass, String node, Owned owned, double mana, int cooldownTicks) {
        Source source = SOURCES.get(characterClass);
        if (source == null) {
            return List.of();
        }
        Sheet sheet = new Sheet(node, owned);
        source.describe(node, sheet);
        List<Fact> facts = new ArrayList<>(sheet.damage);
        if (mana > 0.0) {
            facts.add(new Fact("mana", Unit.NUMBER, false, round(mana), round(mana)));
        }
        if (cooldownTicks > 0) {
            facts.add(new Fact(
                    "cooldown", Unit.SECONDS, false, round(cooldownTicks / 20.0), round(cooldownTicks / 20.0)));
        }
        facts.addAll(sheet.rest);
        return facts;
    }

    public static double round(double value) {
        return new BigDecimal(value)
                .setScale(4, RoundingMode.HALF_UP)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
