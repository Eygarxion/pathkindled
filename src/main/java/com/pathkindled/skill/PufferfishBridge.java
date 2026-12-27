package com.pathkindled.skill;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterData;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.puffish.skillsmod.api.Category;
import net.puffish.skillsmod.api.Skill;
import net.puffish.skillsmod.api.SkillsAPI;

// The ledger decides. Pufferfish only holds a copy of it to apply the rewards, and whatever is changed over
// there is put back.
public final class PufferfishBridge {
    public static final ResourceLocation POINTS_SOURCE =
            ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "level");
    private static boolean syncing;

    private PufferfishBridge() {}

    public static void register() {
        SkillsAPI.registerSkillUnlockEvent(PufferfishBridge::onChangedElsewhere);
        SkillsAPI.registerSkillLockEvent(PufferfishBridge::onChangedElsewhere);
    }

    private static void onChangedElsewhere(ServerPlayer player, ResourceLocation categoryId, String skillId) {
        if (!syncing
                && Skills.catalog().trees().values().stream()
                        .anyMatch(tree -> tree.mirrorCategory().equals(categoryId))) {
            Skills.refresh(player);
        }
    }

    static boolean isBound(SkillTree tree, SkillDefinition skill) {
        Optional<Category> category = SkillsAPI.getCategory(tree.mirrorCategory());
        if (category.isEmpty()) {
            return false;
        }
        for (int rank = 1; rank <= skill.maxRank(); rank++) {
            if (category.get().getSkill(skill.mirrorId(rank)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    static void sync(ServerPlayer player, CharacterData data, SkillCatalog catalog) {
        if (syncing || data.protectedRecord()) {
            return;
        }
        syncing = true;
        try {
            for (SkillTree tree : catalog.trees().values()) {
                Optional<Category> found = SkillsAPI.getCategory(tree.mirrorCategory());
                if (found.isEmpty()) {
                    continue;
                }
                Category category = found.get();
                boolean own = data.characterClass()
                        .filter(tree.characterClass()::equals)
                        .isPresent();
                Set<String> wanted = new HashSet<>();
                if (own) {
                    for (SkillDefinition skill : tree.skills().values()) {
                        for (int rank = 1; rank <= Math.min(data.skills().rank(skill.id()), skill.maxRank()); rank++) {
                            wanted.add(skill.mirrorId(rank));
                        }
                    }
                }
                List<Skill> skills = category.streamSkills().toList();
                for (Skill skill : skills) {
                    boolean unlocked = skill.getState(player) == Skill.State.UNLOCKED;
                    boolean want = wanted.contains(skill.getId());
                    if (want && !unlocked) {
                        skill.unlock(player);
                    } else if (!want && unlocked) {
                        skill.lock(player);
                    }
                }
                if (!own) {
                    if (category.isUnlocked(player)) {
                        category.lock(player);
                    }
                    continue;
                }
                if (!category.isUnlocked(player)) {
                    category.unlock(player);
                }
                int available = Math.max(0, SkillRules.available(data.skills(), data.level()));
                for (ResourceLocation source :
                        category.streamPointsSources(player).toList()) {
                    if (!source.equals(POINTS_SOURCE) && category.getPoints(player, source) != 0) {
                        category.setPointsSilently(player, source, 0);
                    }
                }
                if (category.getPoints(player, POINTS_SOURCE) != available) {
                    category.setPointsSilently(player, POINTS_SOURCE, available);
                }
            }
        } finally {
            syncing = false;
        }
    }
}
