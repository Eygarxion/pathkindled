package com.pathkindled.client.skill;

import com.pathkindled.character.CharacterClass;
import com.pathkindled.progression.CharacterStats;
import com.pathkindled.skill.SkillCatalog;
import com.pathkindled.skill.SkillRules;
import com.pathkindled.skill.SkillTree;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

public final class ClientSkills {
    private static SkillCatalog catalog = SkillCatalog.EMPTY;

    private ClientSkills() {}

    public static SkillCatalog catalog() {
        return catalog;
    }

    public static void onTrees(List<SkillTree> trees) {
        Map<CharacterClass, SkillTree> byClass = new EnumMap<>(CharacterClass.class);
        trees.forEach(tree -> byClass.put(tree.characterClass(), tree));
        catalog = new SkillCatalog(byClass, List.of());
    }

    private static List<CharacterStats.Row> stats = List.of();

    static List<CharacterStats.Row> stats() {
        return stats;
    }

    public static void onStats(List<CharacterStats.Row> rows) {
        stats = List.copyOf(rows);
    }

    public static void onRefused(SkillRules.Result result) {
        if (Minecraft.getInstance().screen instanceof SkillTreeScreen screen) {
            screen.showRefusal(result);
        }
    }
}
