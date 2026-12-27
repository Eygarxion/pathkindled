package com.pathkindled.skill;

import com.pathkindled.character.CharacterClass;
import com.pathkindled.progression.Leveling;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

public final class SkillRules {
    public static final long REFUND_WINDOW_MILLIS = 180_000L;

    public enum Result {
        OK,
        PROTECTED_RECORD,
        NO_CLASS,
        UNKNOWN_SKILL,
        WRONG_CLASS,
        UNAVAILABLE,
        STALE_REQUEST,
        MAX_RANK,
        LEVEL_TOO_LOW,
        NOT_ENOUGH_POINTS,
        MISSING_PREREQUISITE,
        NOT_ENOUGH_INVESTED,
        EXCLUDED,
        NOT_OWNED,
        NOT_REFUNDABLE,
        HAS_DEPENDENTS,
        WRONG_SLOT,
        NOTHING_TO_RESET,
        ITEM_MISSING,
        IN_COMBAT,
        NOT_CONNECTED,
        BREAKS_PATH;

        public String translationKey() {
            return "skill.pathkindled.result." + name().toLowerCase(Locale.ROOT);
        }
    }

    public enum NodeState {
        LOCKED,
        AVAILABLE,
        PURCHASED,
        REFUNDABLE,
        EXCLUDED,
        MAXED
    }

    public record Outcome(Result result, SkillLedger ledger) {
        public boolean ok() {
            return result == Result.OK;
        }
    }

    private SkillRules() {}

    public static int available(SkillLedger ledger, int level) {
        return Leveling.skillPointsEarned(level) - ledger.spent();
    }

    public static Result checkPurchase(
            SkillCatalog catalog, CharacterClass characterClass, SkillLedger ledger, int level, ResourceLocation id) {
        SkillDefinition skill = catalog.tree(characterClass).skills().get(id);
        if (skill == null) {
            return catalog.classOf(id).isPresent() ? Result.WRONG_CLASS : Result.UNKNOWN_SKILL;
        }
        int rank = ledger.rank(id);
        if (rank >= skill.maxRank()) {
            return Result.MAX_RANK;
        }
        if (skill.exclusiveGroup().isPresent()
                && excludedBy(catalog.tree(characterClass), ledger, skill).isPresent()) {
            return Result.EXCLUDED;
        }
        if (level < skill.minLevel()) {
            return Result.LEVEL_TOO_LOW;
        }
        if (rank == 0) {
            if (!prerequisitesMet(skill, ledger)) {
                return Result.MISSING_PREREQUISITE;
            }
            if (!connected(catalog.tree(characterClass), ledger, skill)) {
                return Result.NOT_CONNECTED;
            }
            if (ledger.spent() < skill.requiredSpent()) {
                return Result.NOT_ENOUGH_INVESTED;
            }
        }
        return available(ledger, level) < skill.cost() ? Result.NOT_ENOUGH_POINTS : Result.OK;
    }

    public static Outcome purchase(
            SkillCatalog catalog,
            CharacterClass characterClass,
            SkillLedger ledger,
            int level,
            ResourceLocation id,
            int expectedRank,
            long now) {
        Result check = checkPurchase(catalog, characterClass, ledger, level, id);
        if (check == Result.OK && expectedRank != ledger.rank(id) + 1) {
            check = Result.STALE_REQUEST;
        }
        if (check != Result.OK) {
            return new Outcome(check, ledger);
        }
        SkillTree tree = catalog.tree(characterClass);
        SkillDefinition skill = tree.skills().get(id);
        SkillLedger bought = ledger.withPurchase(id, skill.cost(), now + REFUND_WINDOW_MILLIS)
                .withTreeSchema(tree.schema());
        if (skill.slot().isPresent() && !bought.slots().containsKey(skill.slot().get())) {
            bought = bought.withSlot(skill.slot().get(), Optional.of(id));
        }
        return new Outcome(Result.OK, bought);
    }

    public static Result checkRefund(
            SkillCatalog catalog, CharacterClass characterClass, SkillLedger ledger, ResourceLocation id, long now) {
        if (ledger.rank(id) == 0) {
            return Result.NOT_OWNED;
        }
        if (ledger.pendingRanks(id) == 0 || windowClosed(ledger, now)) {
            return Result.NOT_REFUNDABLE;
        }
        SkillTree tree = catalog.tree(characterClass);
        if (!tree.skills().containsKey(id)) {
            return Result.UNAVAILABLE;
        }
        SkillLedger after = ledger.withRefund(id, ledger.refundDeadline());
        for (ResourceLocation ownedId : after.paid().keySet()) {
            SkillDefinition owned = tree.skills().get(ownedId);
            if (owned == null) {
                continue;
            }
            boolean stillValid =
                    prerequisitesMet(owned, after) && after.spent() - after.paidFor(ownedId) >= owned.requiredSpent();
            if (!stillValid) {
                return Result.HAS_DEPENDENTS;
            }
        }
        if (tree.linked()) {
            // ids without a definition must not block a refund
            Set<ResourceLocation> owned = new HashSet<>(after.paid().keySet());
            owned.retainAll(tree.skills().keySet());
            if (!reachable(tree.skills(), owned).containsAll(owned)) {
                return Result.BREAKS_PATH;
            }
        }
        return Result.OK;
    }

    public static Outcome refund(
            SkillCatalog catalog,
            CharacterClass characterClass,
            SkillLedger ledger,
            ResourceLocation id,
            int expectedRank,
            long now) {
        Result check = checkRefund(catalog, characterClass, ledger, id, now);
        if (check == Result.OK && expectedRank != ledger.rank(id) - 1) {
            check = Result.STALE_REQUEST;
        }
        if (check != Result.OK) {
            return new Outcome(check, ledger);
        }
        return new Outcome(
                Result.OK,
                sanitizeSlots(catalog.tree(characterClass), ledger.withRefund(id, now + REFUND_WINDOW_MILLIS)));
    }

    // A deadline further away than one window means the clock went back, treat it as expired.
    public static boolean windowClosed(SkillLedger ledger, long now) {
        long deadline = ledger.refundDeadline();
        return deadline != 0L && (now >= deadline || deadline - now > REFUND_WINDOW_MILLIS);
    }

    public static Outcome assign(
            SkillTree tree, SkillLedger ledger, AbilitySlot slot, Optional<ResourceLocation> skill) {
        if (skill.isEmpty()) {
            return new Outcome(Result.OK, ledger.withSlot(slot, Optional.empty()));
        }
        SkillDefinition definition = tree.skills().get(skill.get());
        if (definition == null) {
            return new Outcome(Result.UNKNOWN_SKILL, ledger);
        }
        if (ledger.rank(definition.id()) == 0) {
            return new Outcome(Result.NOT_OWNED, ledger);
        }
        if (!definition.slot().equals(Optional.of(slot))) {
            return new Outcome(Result.WRONG_SLOT, ledger);
        }
        return new Outcome(Result.OK, ledger.withSlot(slot, skill));
    }

    public static SkillLedger sanitizeSlots(SkillTree tree, SkillLedger ledger) {
        SkillLedger result = ledger;
        for (var entry : ledger.slots().entrySet()) {
            SkillDefinition definition = tree.skills().get(entry.getValue());
            if (definition == null
                    || ledger.rank(entry.getValue()) == 0
                    || !definition.slot().equals(Optional.of(entry.getKey()))) {
                result = result.withSlot(entry.getKey(), Optional.empty());
            }
        }
        return result;
    }

    public static NodeState nodeState(
            SkillCatalog catalog,
            CharacterClass characterClass,
            SkillLedger ledger,
            int level,
            ResourceLocation id,
            long now) {
        SkillDefinition skill = catalog.tree(characterClass).skills().get(id);
        int rank = ledger.rank(id);
        if (rank > 0) {
            if (ledger.pendingRanks(id) > 0 && !windowClosed(ledger, now)) {
                return NodeState.REFUNDABLE;
            }
            return skill != null && skill.maxRank() > 1 && rank >= skill.maxRank()
                    ? NodeState.MAXED
                    : NodeState.PURCHASED;
        }
        Result check = checkPurchase(catalog, characterClass, ledger, level, id);
        if (check == Result.EXCLUDED) {
            return NodeState.EXCLUDED;
        }
        return check == Result.OK ? NodeState.AVAILABLE : NodeState.LOCKED;
    }

    public static boolean connected(SkillTree tree, SkillLedger ledger, SkillDefinition skill) {
        return !tree.linked() || skill.root() || skill.links().stream().anyMatch(link -> ledger.rank(link) > 0);
    }

    static Set<ResourceLocation> reachable(
            Map<ResourceLocation, SkillDefinition> skills, Set<ResourceLocation> within) {
        Set<ResourceLocation> reached = new HashSet<>();
        Deque<SkillDefinition> open = new ArrayDeque<>();
        for (SkillDefinition skill : skills.values()) {
            if (skill.root() && within.contains(skill.id()) && reached.add(skill.id())) {
                open.add(skill);
            }
        }
        while (!open.isEmpty()) {
            for (ResourceLocation link : open.poll().links()) {
                if (within.contains(link) && skills.containsKey(link) && reached.add(link)) {
                    open.add(skills.get(link));
                }
            }
        }
        return reached;
    }

    public static Optional<SkillDefinition> excludedBy(SkillTree tree, SkillLedger ledger, SkillDefinition skill) {
        if (skill.exclusiveGroup().isEmpty()) {
            return Optional.empty();
        }
        for (SkillDefinition other : tree.skills().values()) {
            if (!other.id().equals(skill.id())
                    && other.exclusiveGroup().equals(skill.exclusiveGroup())
                    && ledger.rank(other.id()) > 0) {
                return Optional.of(other);
            }
        }
        return Optional.empty();
    }

    public static boolean prerequisitesMet(SkillDefinition skill, SkillLedger ledger) {
        if (skill.upgradeOf().isPresent() && ledger.rank(skill.upgradeOf().get()) == 0) {
            return false;
        }
        if (skill.requires().isEmpty()) {
            return true;
        }
        for (ResourceLocation required : skill.requires()) {
            boolean owned = ledger.rank(required) > 0;
            if (owned != skill.requireAll()) {
                return owned;
            }
        }
        return skill.requireAll();
    }
}
