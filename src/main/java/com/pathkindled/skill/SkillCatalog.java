package com.pathkindled.skill;

import com.pathkindled.character.CharacterClass;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

public record SkillCatalog(Map<CharacterClass, SkillTree> trees, List<String> diagnostics) {
    public static final int MAX_SKILLS_PER_TREE = 256;
    public static final SkillCatalog EMPTY = new SkillCatalog(Map.of(), List.of());

    public SkillCatalog {
        trees = trees.isEmpty() ? Map.of() : Collections.unmodifiableMap(new EnumMap<>(trees));
        diagnostics = List.copyOf(diagnostics);
    }

    public SkillTree tree(CharacterClass characterClass) {
        SkillTree tree = trees.get(characterClass);
        return tree != null ? tree : SkillTree.empty(characterClass);
    }

    public Optional<CharacterClass> classOf(ResourceLocation skillId) {
        for (SkillTree tree : trees.values()) {
            if (tree.skills().containsKey(skillId)) {
                return Optional.of(tree.characterClass());
            }
        }
        return Optional.empty();
    }
}
