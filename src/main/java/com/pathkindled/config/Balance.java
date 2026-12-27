package com.pathkindled.config;

import com.pathkindled.character.CharacterClass;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class Balance {
    public static volatile double xpBase = 100.0;
    public static volatile double xpLinear = 20.0;
    public static volatile double xpQuadratic = 2.0;
    public static volatile double killXpBase = 5.0;
    public static volatile double killXpPerHealth = 0.5;
    public static volatile int killXpMax = 250;
    public static volatile double spawnerXpMultiplier = 0.5;
    public static volatile double ultimateXpMultiplier = 1.0;
    public static volatile double sharedXpBonus = 0.35;
    public static volatile boolean starterKit = true;
    private static final List<String> DEFAULT_KILL_XP_OVERRIDES = List.of(
            "minecraft:ender_dragon=2000",
            "minecraft:wither=1500",
            "minecraft:warden=1200",
            "minecraft:elder_guardian=400");
    private static final List<String> DEFAULT_KILL_XP_EXCLUDED = List.of("dummmmmmy:target_dummy");
    public static volatile Map<ResourceLocation, Integer> killXpOverrides = parseOverrides(DEFAULT_KILL_XP_OVERRIDES);
    public static volatile Set<ResourceLocation> killXpExcluded = parseIds(DEFAULT_KILL_XP_EXCLUDED);
    private static final Map<CharacterClass, Double> HEALTH_PER_LEVEL = new EnumMap<>(CharacterClass.class);

    private static final Map<CharacterClass, Double> MANA_BASE = new EnumMap<>(CharacterClass.class);
    private static final Map<CharacterClass, Double> MANA_PER_LEVEL = new EnumMap<>(CharacterClass.class);
    public static volatile double manaRegenPerSecond = 2.5;

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.DoubleValue XP_BASE,
            XP_LINEAR,
            XP_QUADRATIC,
            KILL_XP_BASE,
            KILL_XP_PER_HEALTH,
            SPAWNER_XP,
            ULTIMATE_XP,
            SHARED_XP,
            MANA_REGEN;
    private static final ModConfigSpec.BooleanValue STARTER_KIT;
    private static final ModConfigSpec.IntValue KILL_XP_MAX;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> KILL_XP_OVERRIDES, KILL_XP_EXCLUDED;
    private static final Map<CharacterClass, ModConfigSpec.DoubleValue> HEALTH_ENTRIES =
            new EnumMap<>(CharacterClass.class);
    private static final Map<CharacterClass, ModConfigSpec.DoubleValue> MANA_BASE_ENTRIES =
            new EnumMap<>(CharacterClass.class);
    private static final Map<CharacterClass, ModConfigSpec.DoubleValue> MANA_GROWTH_ENTRIES =
            new EnumMap<>(CharacterClass.class);

    static {
        defaults(CharacterClass.WARRIOR, 4.0, 80.0, 2.0);
        defaults(CharacterClass.BARBARIAN, 3.0, 100.0, 1.0);
        defaults(CharacterClass.ARCHER, 2.0, 100.0, 2.0);
        defaults(CharacterClass.MAGE, 1.5, 150.0, 5.0);
        defaults(CharacterClass.ASSASSIN, 2.0, 100.0, 1.0);
        defaults(CharacterClass.HEALER, 2.0, 130.0, 4.0);
        defaults(CharacterClass.SUMMONER, 1.5, 130.0, 4.0);

        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Character levels. Experience for the next level = round(base + linear*(level-1) +"
                        + " quadratic*(level-1)^2).")
                .push("progression");
        XP_BASE = builder.defineInRange("xpBase", xpBase, 1.0, 1.0e6);
        XP_LINEAR = builder.defineInRange("xpLinear", xpLinear, 0.0, 1.0e6);
        XP_QUADRATIC = builder.defineInRange("xpQuadratic", xpQuadratic, 0.0, 1.0e6);
        builder.comment("Experience for a hostile kill = killXpBase + floor(base max health * killXpPerHealth), at most"
                + " killXpMax.");
        KILL_XP_BASE = builder.defineInRange("killXpBase", killXpBase, 0.0, 1.0e6);
        KILL_XP_PER_HEALTH = builder.defineInRange("killXpPerHealth", killXpPerHealth, 0.0, 1000.0);
        KILL_XP_MAX = builder.defineInRange("killXpMax", killXpMax, 1, 1_000_000);
        SPAWNER_XP = builder.comment("Multiplier for creatures that came from a spawner.")
                .defineInRange("spawnerXpMultiplier", spawnerXpMultiplier, 0.0, 1.0);
        ULTIMATE_XP = builder.comment(
                        "Multiplier for the experience of ultimate weapons. At 1 the last level takes about thirty"
                                + " hours of fighting.")
                .defineInRange("ultimateXpMultiplier", ultimateXpMultiplier, 0.0, 1000.0);
        SHARED_XP = builder.comment(
                        "A kill is shared by everyone who took part. Each player after the first adds this share to"
                                + " the total: with 0.35 two players get 67.5 % each, three get 57 %.")
                .defineInRange("sharedXpBonus", sharedXpBonus, 0.0, 1.0);
        STARTER_KIT = builder.comment(
                        "A new character starts with a wooden weapon of their class, food their race can eat, and the"
                                + " quest book.")
                .define("starterKit", starterKit);
        KILL_XP_OVERRIDES = builder.comment("Fixed rewards as entity id=experience; not limited by killXpMax.")
                .defineListAllowEmpty(
                        "killXpOverrides",
                        DEFAULT_KILL_XP_OVERRIDES,
                        () -> "minecraft:zombie=20",
                        entry -> entry instanceof String text && parseOverride(text) != null);
        KILL_XP_EXCLUDED = builder.comment("Entities that never give experience.")
                .defineListAllowEmpty(
                        "killXpExcluded",
                        DEFAULT_KILL_XP_EXCLUDED,
                        () -> "minecraft:vex",
                        entry -> entry instanceof String text && ResourceLocation.tryParse(text) != null);
        builder.comment("Maximum health gained per level after the first.").push("healthPerLevel");
        for (CharacterClass characterClass : CharacterClass.values()) {
            HEALTH_ENTRIES.put(
                    characterClass,
                    builder.defineInRange(characterClass.id(), HEALTH_PER_LEVEL.get(characterClass), 0.0, 100.0));
        }
        builder.pop(2);

        builder.comment("Mana, the resource of every class. Maximum = base + (level - 1) * perLevel.")
                .push("mana");
        builder.push("base");
        for (CharacterClass characterClass : CharacterClass.values()) {
            MANA_BASE_ENTRIES.put(
                    characterClass,
                    builder.defineInRange(characterClass.id(), MANA_BASE.get(characterClass), 1.0, 100000.0));
        }
        builder.pop().push("perLevel");
        for (CharacterClass characterClass : CharacterClass.values()) {
            MANA_GROWTH_ENTRIES.put(
                    characterClass,
                    builder.defineInRange(characterClass.id(), MANA_PER_LEVEL.get(characterClass), 0.0, 10000.0));
        }
        builder.pop();
        MANA_REGEN = builder.comment("Mana per second without bonuses, the same amount for every class.")
                .defineInRange("naturalRegenPerSecond", manaRegenPerSecond, 0.0, 1000.0);
        builder.pop();
        SPEC = builder.build();
    }

    private Balance() {}

    private static void defaults(
            CharacterClass characterClass, double healthPerLevel, double manaBase, double manaPerLevel) {
        HEALTH_PER_LEVEL.put(characterClass, healthPerLevel);
        MANA_BASE.put(characterClass, manaBase);
        MANA_PER_LEVEL.put(characterClass, manaPerLevel);
    }

    public static double healthPerLevel(CharacterClass characterClass) {
        return HEALTH_PER_LEVEL.get(characterClass);
    }

    public static double manaBase(CharacterClass characterClass) {
        return MANA_BASE.get(characterClass);
    }

    public static double manaPerLevel(CharacterClass characterClass) {
        return MANA_PER_LEVEL.get(characterClass);
    }

    public static void refresh() {
        xpBase = XP_BASE.get();
        xpLinear = XP_LINEAR.get();
        xpQuadratic = XP_QUADRATIC.get();
        killXpBase = KILL_XP_BASE.get();
        killXpPerHealth = KILL_XP_PER_HEALTH.get();
        killXpMax = KILL_XP_MAX.get();
        spawnerXpMultiplier = SPAWNER_XP.get();
        ultimateXpMultiplier = ULTIMATE_XP.get();
        sharedXpBonus = SHARED_XP.get();
        starterKit = STARTER_KIT.get();
        killXpOverrides = parseOverrides(KILL_XP_OVERRIDES.get());
        killXpExcluded = parseIds(KILL_XP_EXCLUDED.get());
        for (CharacterClass characterClass : CharacterClass.values()) {
            HEALTH_PER_LEVEL.put(
                    characterClass, HEALTH_ENTRIES.get(characterClass).get());
            MANA_BASE.put(characterClass, MANA_BASE_ENTRIES.get(characterClass).get());
            MANA_PER_LEVEL.put(
                    characterClass, MANA_GROWTH_ENTRIES.get(characterClass).get());
        }
        manaRegenPerSecond = MANA_REGEN.get();
    }

    private static Map<ResourceLocation, Integer> parseOverrides(List<? extends String> entries) {
        Map<ResourceLocation, Integer> overrides = new HashMap<>();
        for (String entry : entries) {
            Map.Entry<ResourceLocation, Integer> parsed = parseOverride(entry);
            if (parsed != null) {
                overrides.put(parsed.getKey(), parsed.getValue());
            }
        }
        return Map.copyOf(overrides);
    }

    private static Set<ResourceLocation> parseIds(List<? extends String> entries) {
        return entries.stream()
                .map(ResourceLocation::tryParse)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static Map.Entry<ResourceLocation, Integer> parseOverride(String entry) {
        int split = entry.lastIndexOf('=');
        if (split <= 0) {
            return null;
        }
        ResourceLocation id =
                ResourceLocation.tryParse(entry.substring(0, split).trim());
        try {
            int reward = Integer.parseInt(entry.substring(split + 1).trim());
            return id == null || reward < 0 ? null : Map.entry(id, reward);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
