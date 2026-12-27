package com.pathkindled.kit;

import com.pathkindled.skill.SkillFacts.Unit;

public enum Param {
    DAMAGE("damage"),
    EXTRA("extra_damage"),
    PER_SECOND("damage_per_second"),
    RANGE("range", Unit.BLOCKS),
    RADIUS("radius", Unit.BLOCKS),
    DISTANCE("distance", Unit.BLOCKS),
    ARC("arc", Unit.DEGREES),
    COUNT("projectiles", Unit.NUMBER),
    WAVES("waves", Unit.NUMBER),
    STRIKES("strikes", Unit.NUMBER),
    TARGETS("targets", Unit.NUMBER),
    BOUNCES("bounces", Unit.NUMBER),
    PIERCE("pierce", Unit.NUMBER),
    DURATION("duration", Unit.SECONDS),
    SLOW_TIME,
    SLOW("slow", Unit.PERCENT, SLOW_TIME, false, false),
    ROOT("root", Unit.SECONDS),
    STUN("stun", Unit.SECONDS),
    WEAKEN_TIME,
    WEAKEN("enemy_damage", Unit.PERCENT, WEAKEN_TIME, true, true),
    SUNDER_TIME,
    SUNDER("enemy_armor", Unit.PERCENT, SUNDER_TIME, true, true),
    EXPOSE_TIME,
    EXPOSE("damage_taken_by_enemy", Unit.PERCENT, EXPOSE_TIME, true, false),
    BLEED("bleeding", Unit.SECONDS),
    POISON("poison_stacks", Unit.NUMBER),
    BURN_TIME,
    BURN("burn", BURN_TIME),
    DECAY_TIME,
    DECAY("decay", DECAY_TIME),
    PUSH("push", Unit.BLOCKS),
    EXECUTE("low_health_damage", Unit.PERCENT, null, true, false),
    SPLASH("splash", Unit.PERCENT),
    BARRIER_TIME,
    BARRIER("barrier", Unit.PERCENT, BARRIER_TIME, false, false),
    GUARD_TIME,
    GUARD("damage_taken", Unit.PERCENT, GUARD_TIME, true, true),
    HASTE_TIME,
    HASTE("attack_speed", Unit.PERCENT, HASTE_TIME, true, false),
    SPEED_TIME,
    SPEED("movement_speed", Unit.PERCENT, SPEED_TIME, true, false),
    MIGHT_TIME,
    MIGHT("attack_damage", Unit.PERCENT, MIGHT_TIME, true, false),
    FOCUS_TIME,
    FOCUS("spell_power", Unit.PERCENT, FOCUS_TIME, true, false),
    EMPOWER_TIME,
    EMPOWER("next_hit", Unit.PERCENT, EMPOWER_TIME, true, false),
    AFTER_SHOT_TIME,
    AFTER_SHOT("speed_after_shot", Unit.PERCENT, AFTER_SHOT_TIME, true, false),
    MEND("self_heal", Unit.PERCENT),
    LEECH("leech", Unit.PERCENT),
    MANA_BACK("mana_gain", Unit.NUMBER),
    HEAL("heal"),
    HEAL_PER_SECOND("heal_per_second"),
    WARD_TIME,
    WARD("ward", WARD_TIME),
    SHELTER_TIME,
    SHELTER("ally_damage_taken", Unit.PERCENT, SHELTER_TIME, true, true),
    BLESS("healing_received", Unit.PERCENT, null, true, false),
    HEALTH("summon_health", Unit.PERCENT),
    LIFE("summon_time", Unit.SECONDS),
    SUMMONS("summons", Unit.NUMBER),
    VIGOR("angel_health", Unit.SPELL);

    final String label;
    final Unit unit;
    final Param time;
    final boolean signed;
    final boolean negative;

    Param() {
        this(null, Unit.SECONDS, null, false, false);
    }

    Param(String label) {
        this(label, null, null, false, false);
    }

    Param(String label, Param time) {
        this(label, null, time, false, false);
    }

    Param(String label, Unit unit) {
        this(label, unit, null, false, false);
    }

    Param(String label, Unit unit, Param time, boolean signed, boolean negative) {
        this.label = label;
        this.unit = unit;
        this.time = time;
        this.signed = signed;
        this.negative = negative;
    }

    Unit unit(Unit power) {
        return unit != null ? unit : this == HEAL || this == HEAL_PER_SECOND || this == WARD ? Unit.HEALING : power;
    }

    public boolean isDamage() {
        return unit == null;
    }
}
