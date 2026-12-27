package com.pathkindled.progression;

import com.pathkindled.character.CharacterClass;
import com.pathkindled.config.Balance;
import java.util.Optional;

public final class Leveling {
    public static final int MAX_LEVEL = 60;

    private static final int[] SKILL_POINT_LEVELS = {
        1, 3, 5, 7, 9, 10, 12, 14, 16, 18, 19, 20, 22, 24, 26, 28, 30, 32, 34, 36, 38, 40, 42, 44, 46, 48, 50, 52, 54,
        56, 58, 60
    };

    public record Progress(int level, long experience) {}

    private Leveling() {}

    public static long experienceForNextLevel(int level) {
        if (level >= MAX_LEVEL) {
            return 0L;
        }
        double step = Math.max(1, level) - 1.0;
        return Math.max(1L, Math.round(Balance.xpBase + Balance.xpLinear * step + Balance.xpQuadratic * step * step));
    }

    public static Progress addExperience(int level, long experience, long amount) {
        int newLevel = Math.min(Math.max(level, 1), MAX_LEVEL);
        long pool = Math.max(0L, experience);
        long gain = Math.max(0L, amount);
        pool = Long.MAX_VALUE - pool < gain ? Long.MAX_VALUE : pool + gain;
        while (newLevel < MAX_LEVEL && pool >= experienceForNextLevel(newLevel)) {
            pool -= experienceForNextLevel(newLevel);
            newLevel++;
        }
        return new Progress(newLevel, newLevel >= MAX_LEVEL ? 0L : pool);
    }

    public static int nextSkillPointLevel(int level) {
        for (int milestone : SKILL_POINT_LEVELS) {
            if (milestone > level) {
                return milestone;
            }
        }
        return 0;
    }

    public static int skillPointsEarned(int level) {
        int points = 0;
        for (int milestone : SKILL_POINT_LEVELS) {
            if (milestone <= level) {
                points++;
            }
        }
        return points;
    }

    public static double healthBonus(Optional<CharacterClass> characterClass, int level) {
        return characterClass
                .map(selected -> Balance.healthPerLevel(selected) * (level - 1))
                .orElse(0.0);
    }

    public static float maximumMana(CharacterClass characterClass, int level) {
        return (float) (Balance.manaBase(characterClass) + (level - 1) * Balance.manaPerLevel(characterClass));
    }
}
