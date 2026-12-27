package com.pathkindled.skill;

import com.pathkindled.skill.SkillDefinition.AttributeBonus;
import com.pathkindled.skill.SkillFacts.Fact;
import com.pathkindled.skill.SkillFacts.Unit;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import net.minecraft.network.chat.Component;

// Turkish puts the percent sign first and uses a decimal comma, a language file cannot do that.
public final class SkillWording {
    private enum Case {
        FROM,
        TO,
        OF
    }

    public record Line(Component label, Component value) {}

    private record Total(String row, boolean maximum, boolean percent) {}

    private static final Map<String, Total> TOTALS = Map.of(
            "pathkindled:critical_chance", new Total("critical_chance", false, true),
            "pathkindled:critical_damage", new Total("critical_damage", false, true),
            "pathkindled:max_resource", new Total("mana", true, false),
            "pathkindled:spell_power", new Total("spell_power", false, false),
            "pathkindled:healing_power", new Total("healing_power", false, false),
            "pathkindled:magic_resistance", new Total("magic_resistance", false, false),
            "minecraft:generic.armor", new Total("armor", false, false),
            "minecraft:generic.max_health", new Total("health", true, false));

    private final boolean turkish;

    public SkillWording(String languageCode) {
        turkish = languageCode.startsWith("tr");
    }

    public Line line(Fact fact, ToDoubleFunction<Unit> power) {
        String key = "screen.pathkindled.fact.";
        Component label = Component.translatable(key + fact.label());
        String after = timed(fact.unit(), fact.signed(), fact.value(), fact.seconds());
        if (fact.unit().isPower()) {
            double present = power.applyAsDouble(fact.unit());
            String share = fact.changes()
                    ? timed(Unit.PERCENT, false, fact.before(), 0.0) + " \u2192 " + after(fact)
                    : after(fact);
            String powerKey = key + fact.unit().name().toLowerCase(Locale.ROOT);
            Component value = present <= 0.0 || fact.changes()
                    ? Component.translatable(powerKey, share)
                    : Component.translatable(
                            powerKey + ".with_amount", digits(SkillFacts.round(present * fact.value() / 100.0)), share);
            return new Line(
                    label,
                    fact.seconds() > 0.0
                            ? Component.translatable(
                                    key + "for_seconds", value, seconds(fact.secondsBefore(), fact.seconds()))
                            : value);
        }
        String text = !fact.changes()
                ? after
                : timed(fact.unit(), fact.signed(), fact.before(), fact.secondsBefore()) + " \u2192 " + after;
        String unit = fact.unit().name().toLowerCase(Locale.ROOT);
        return new Line(
                label,
                fact.unit() == Unit.SECONDS || fact.unit() == Unit.BLOCKS
                        ? Component.translatable(
                                key + "unit." + unit + (fact.value() == 1.0 && !fact.changes() ? ".one" : ""), text)
                        : Component.literal(text));
    }

    private String timed(Unit unit, boolean signed, double value, double seconds) {
        return amount(unit, signed, value)
                + (seconds > 0.0 ? " (" + digits(seconds) + (turkish ? " sn.)" : " s)") : "");
    }

    private String seconds(double before, double after) {
        return before != after ? digits(before) + " \u2192 " + digits(after) : digits(after);
    }

    private String after(Fact fact) {
        return amount(Unit.PERCENT, false, fact.value()) + (turkish ? ending(fact.value(), Case.OF) : "");
    }

    public Component attributeSentence(AttributeBonus bonus, Present present, boolean learned) {
        Total total = TOTALS.get(bonus.attribute().toString());
        double now = total == null || !bonus.operation().equals("add_value")
                ? Double.NaN
                : present.of(total.row(), total.maximum());
        if (Double.isNaN(now)) {
            return null;
        }
        double before = learned ? now - bonus.value() : now, after = learned ? now : now + bonus.value();
        Unit unit = total.percent() ? Unit.PERCENT : Unit.NUMBER;
        double scale = total.percent() ? 100.0 : 1.0;
        return Component.translatable(
                "screen.pathkindled.fact.raise." + bonus.attribute().getPath(),
                declined(unit, before * scale, Case.FROM),
                declined(unit, after * scale, Case.TO));
    }

    @FunctionalInterface
    public interface Present {
        double of(String row, boolean maximum);
    }

    private String declined(Unit unit, double value, Case which) {
        double rounded = SkillFacts.round(value);
        return amount(unit, false, rounded) + (turkish ? ending(rounded, which) : "");
    }

    private String amount(Unit unit, boolean signed, double value) {
        String sign = value < 0.0 ? "\u2212" : signed ? "+" : "";
        String number = digits(Math.abs(value));
        return switch (unit) {
            case PERCENT, ATTACK, RANGED, SPELL, HEALING -> turkish ? sign + "%" + number : sign + number + "%";
            case DEGREES -> sign + number + "\u00b0";
            default -> sign + number;
        };
    }

    private String digits(double rounded) {
        String text = rounded == Math.rint(rounded)
                ? Long.toString((long) rounded)
                : BigDecimal.valueOf(rounded).toPlainString();
        return turkish ? text.replace('.', ',') : text;
    }

    private static final String[][] ONES = {
        {"dan", "a", "ı"},
        {"den", "e", "i"},
        {"den", "ye", "si"},
        {"ten", "e", "ü"},
        {"ten", "e", "ü"},
        {"ten", "e", "i"},
        {"dan", "ya", "sı"},
        {"den", "ye", "si"},
        {"den", "e", "i"},
        {"dan", "a", "u"}
    };
    private static final String[][] TENS = {
        null,
        {"dan", "a", "u"},
        {"den", "ye", "si"},
        {"dan", "a", "u"},
        {"tan", "a", "ı"},
        {"den", "ye", "si"},
        {"tan", "a", "ı"},
        {"ten", "e", "i"},
        {"den", "e", "i"},
        {"dan", "a", "ı"}
    };
    private static final String[] HUNDRED = {"den", "e", "ü"}, THOUSAND = {"den", "e", "i"};

    private static String ending(double value, Case which) {
        long number = value == Math.rint(value) ? Math.abs((long) value) : Math.round(Math.abs(value) * 10.0) % 10;
        String[] endings = number % 10 != 0 || number == 0
                ? ONES[(int) (number % 10)]
                : number % 100 != 0 ? TENS[(int) (number / 10 % 10)] : number % 1000 != 0 ? HUNDRED : THOUSAND;
        return "'" + endings[which.ordinal()];
    }
}
