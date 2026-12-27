package com.pathkindled.ultimate;

import java.util.Locale;
import net.minecraft.network.chat.Component;

public enum Boon {
    POWER,
    HASTE,
    CRIT,
    CRIT_POWER,
    BACKSTAB,
    OPENER,
    EXECUTE,
    GIANT,
    CROWD,
    LEECH,
    BURN,
    DECAY,
    POISON(Unit.NONE),
    BLEED(Unit.NONE),
    FROST,
    WEAKEN,
    SUNDER,
    EXPOSE,
    CHAIN,
    ECHO,
    STUN(Unit.COUNT),
    KILL_HEAL,
    KILL_SHIELD,
    KILL_HASTE,
    KILL_FURY,
    KILL_RESET(Unit.COUNT),
    KILL_MANA(Unit.COUNT),
    KILL_BLAST,
    GUARD,
    HEALTH(Unit.COUNT),
    ARMOR(Unit.COUNT),
    STRIDE,
    STEADY,
    THORNS,
    ART_POWER,
    ART_COOLDOWN,
    ART_REACH,
    ART_COUNT(Unit.COUNT),
    ART_HEAL,
    ART_SHIELD,
    WONDER(Unit.NONE);

    public enum Unit {
        SHARE,
        COUNT,
        NONE
    }

    private final Unit unit;

    Boon() {
        this(Unit.SHARE);
    }

    Boon(Unit unit) {
        this.unit = unit;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component text(double value) {
        return Component.translatable("boon.pathkindled." + id(), number(value));
    }

    private String number(double value) {
        double shown = unit == Unit.SHARE ? value * 100.0 : value;
        return Math.abs(shown - Math.rint(shown)) < 0.01
                ? String.valueOf(Math.round(shown))
                : String.format(Locale.ROOT, "%.1f", shown);
    }
}
