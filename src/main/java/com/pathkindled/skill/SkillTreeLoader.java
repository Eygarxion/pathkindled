package com.pathkindled.skill;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.progression.Leveling;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class SkillTreeLoader {
    public static final String DEVELOPMENT_NAMESPACE = "pathkindled_dev";
    private static final Set<String> TREE_KEYS = Set.of("class", "puffish_category", "skills", "schema", "regions");
    private static final Set<String> SKILL_KEYS = Set.of(
            "id",
            "type",
            "title",
            "description",
            "icon",
            "x",
            "y",
            "cost",
            "min_level",
            "required_spent",
            "requires",
            "exclusive_group",
            "max_rank",
            "rewards",
            "slot",
            "upgrade_of",
            "root",
            "links");
    private static final int MAX_COORDINATE = 4096;

    private SkillTreeLoader() {}

    public static SkillCatalog load(Map<ResourceLocation, JsonElement> files) {
        List<String> diagnostics = new ArrayList<>();
        Map<CharacterClass, ResourceLocation> chosenFile = new EnumMap<>(CharacterClass.class);
        Map<CharacterClass, JsonObject> chosenRoot = new EnumMap<>(CharacterClass.class);
        // sorted, so the result does not depend on the file order of a pack
        for (Map.Entry<ResourceLocation, JsonElement> file : new TreeMap<>(files).entrySet()) {
            ResourceLocation fileId = file.getKey();
            if (!file.getValue().isJsonObject()) {
                diagnostics.add(fileId + ": the file is not a JSON object");
                continue;
            }
            JsonObject root = file.getValue().getAsJsonObject();
            unknownKeys(root, TREE_KEYS)
                    .ifPresent(keys -> diagnostics.add(fileId + ": unknown keys " + keys + " are ignored"));
            Optional<CharacterClass> characterClass = string(root, "class").flatMap(CharacterClass::byId);
            if (characterClass.isEmpty()) {
                diagnostics.add(fileId + ": 'class' must be one of the seven class ids; the file is skipped");
                continue;
            }
            ResourceLocation previous = chosenFile.get(characterClass.get());
            boolean development = fileId.getNamespace().equals(DEVELOPMENT_NAMESPACE);
            if (previous != null && (development || !previous.getNamespace().equals(DEVELOPMENT_NAMESPACE))) {
                diagnostics.add(fileId + ": " + characterClass.get().id() + " already has the tree " + previous
                        + "; this file is skipped");
                continue;
            }
            chosenFile.put(characterClass.get(), fileId);
            chosenRoot.put(characterClass.get(), root);
        }

        Map<CharacterClass, SkillTree> trees = new EnumMap<>(CharacterClass.class);
        Set<ResourceLocation> usedIds = new HashSet<>();
        for (CharacterClass characterClass : chosenFile.keySet()) {
            ResourceLocation fileId = chosenFile.get(characterClass);
            JsonObject root = chosenRoot.get(characterClass);
            ResourceLocation mirror = root.has("puffish_category")
                    ? string(root, "puffish_category")
                            .map(ResourceLocation::tryParse)
                            .orElse(null)
                    : ResourceLocation.fromNamespaceAndPath(fileId.getNamespace(), characterClass.id());
            if (mirror == null) {
                diagnostics.add(fileId + ": 'puffish_category' is not a valid id; the file is skipped");
                continue;
            }
            if (!(root.get("skills") instanceof JsonArray entries)) {
                diagnostics.add(fileId + ": 'skills' must be an array; the file is skipped");
                continue;
            }
            Map<ResourceLocation, SkillDefinition> skills = new LinkedHashMap<>();
            for (int index = 0; index < entries.size(); index++) {
                String where = fileId + ": skill #" + (index + 1);
                Optional<SkillDefinition> skill =
                        parseSkill(entries.get(index), fileId.getNamespace(), where, diagnostics);
                if (skill.isEmpty()) {
                    continue;
                }
                if (!usedIds.add(skill.get().id())) {
                    diagnostics.add(
                            where + ": duplicate id " + skill.get().id() + "; the later definition is rejected");
                } else if (skills.size() >= SkillCatalog.MAX_SKILLS_PER_TREE) {
                    diagnostics.add(
                            where + ": the tree is full (" + SkillCatalog.MAX_SKILLS_PER_TREE + " skills); rejected");
                } else {
                    skills.put(skill.get().id(), skill.get());
                }
            }
            removeBroken(fileId, skills, diagnostics);
            connect(fileId, skills, diagnostics);
            List<String> problems = new ArrayList<>();
            int schema = integer(root, "schema", 0, 0, 1_000_000, problems);
            List<SkillTree.Region> regions = regions(root, problems);
            problems.forEach(problem -> diagnostics.add(fileId + ": " + problem));
            trees.put(characterClass, new SkillTree(characterClass, mirror, skills, schema, regions));
        }
        return new SkillCatalog(trees, diagnostics);
    }

    private static Optional<SkillDefinition> parseSkill(
            JsonElement element, String defaultNamespace, String where, List<String> diagnostics) {
        if (!element.isJsonObject()) {
            diagnostics.add(where + ": not a JSON object; rejected");
            return Optional.empty();
        }
        JsonObject json = element.getAsJsonObject();
        List<String> problems = new ArrayList<>();
        ResourceLocation id = id(json, "id", defaultNamespace).orElse(null);
        if (id == null) {
            problems.add("'id' is missing or not a valid id");
        }
        unknownKeys(json, SKILL_KEYS).ifPresent(keys -> problems.add("unknown keys " + keys));
        Optional<SkillType> type = string(json, "type").flatMap(SkillType::byId);
        if (type.isEmpty()) {
            problems.add("'type' must be active, ultimate, passive, attribute, upgrade or specialization");
        }
        String title = string(json, "title")
                .filter(key -> !key.isBlank() && key.length() <= 128)
                .orElse(null);
        String description = string(json, "description")
                .filter(key -> !key.isBlank() && key.length() <= 128)
                .orElse(null);
        if (title == null || description == null) {
            problems.add("'title' and 'description' must be translation keys");
        }
        ResourceLocation icon = id(json, "icon", defaultNamespace)
                .filter(SkillTreeLoader::isTexturePath)
                .orElse(null);
        if (icon == null) {
            problems.add("'icon' must be a texture id such as pathkindled:textures/gui/skills/icons/blade.png");
        }
        int x = integer(json, "x", Integer.MIN_VALUE, -MAX_COORDINATE, MAX_COORDINATE, problems);
        int y = integer(json, "y", Integer.MIN_VALUE, -MAX_COORDINATE, MAX_COORDINATE, problems);
        int maxPoints = Leveling.skillPointsEarned(Leveling.MAX_LEVEL);
        int cost = integer(json, "cost", 1, 1, maxPoints, problems);
        int minLevel = integer(json, "min_level", 1, 1, Leveling.MAX_LEVEL, problems);
        int requiredSpent = integer(json, "required_spent", 0, 0, maxPoints, problems);
        int maxRank = integer(json, "max_rank", 1, 1, SkillDefinition.MAX_RANK_LIMIT, problems);
        Optional<String> group = string(json, "exclusive_group").filter(name -> !name.isBlank() && name.length() <= 64);
        if (json.has("exclusive_group") && group.isEmpty()) {
            problems.add("'exclusive_group' must be a short name");
        }
        Optional<AbilitySlot> slot = string(json, "slot").flatMap(AbilitySlot::byId);
        if (json.has("slot") && slot.isEmpty()) {
            problems.add("'slot' must be primary, secondary or ultimate");
        }
        Optional<ResourceLocation> upgradeOf = id(json, "upgrade_of", defaultNamespace);
        if (json.has("upgrade_of") && upgradeOf.isEmpty()) {
            problems.add("'upgrade_of' is not a valid id");
        }
        boolean requireAll = true;
        List<ResourceLocation> requires = List.of();
        if (json.has("requires")) {
            JsonObject requirement =
                    json.get("requires").isJsonObject() ? json.getAsJsonObject("requires") : new JsonObject();
            boolean all = requirement.has("all");
            if (requirement.size() != 1
                    || !(all || requirement.has("any"))
                    || !(requirement.get(all ? "all" : "any") instanceof JsonArray list)
                    || list.isEmpty()) {
                problems.add("'requires' must be {\"all\": [ids]} or {\"any\": [ids]}");
            } else {
                requireAll = all;
                requires = ids(list, defaultNamespace, "'requires' holds an invalid or repeated id", problems);
            }
        }
        boolean start = json.has("root")
                && json.get("root").isJsonPrimitive()
                && json.get("root").getAsBoolean();
        List<ResourceLocation> links = List.of();
        if (json.has("links")) {
            if (json.get("links") instanceof JsonArray list) {
                links = ids(list, defaultNamespace, "'links' holds an invalid or repeated id", problems);
            } else {
                problems.add("'links' must be an array of ids");
            }
        }
        if (json.has("rewards") && !validRewards(json.get("rewards"))) {
            problems.add("'rewards' must be an array of {\"type\": id, \"data\": ...} objects");
        }
        if (type.isPresent()) {
            slotProblem(type.get(), slot.orElse(null)).ifPresent(problems::add);
            if (type.get() == SkillType.ULTIMATE) {
                slot = Optional.of(AbilitySlot.ULTIMATE);
            }
            if ((type.get() == SkillType.UPGRADE) != upgradeOf.isPresent()) {
                problems.add("'upgrade_of' belongs to upgrade skills, and every upgrade skill needs it");
            }
        }
        if (requiredSpent + cost > maxPoints) {
            problems.add("required_spent + cost is more than the " + maxPoints + " points a character can earn");
        }
        if (id != null && (requires.contains(id) || upgradeOf.filter(id::equals).isPresent())) {
            problems.add("the skill requires itself");
        }
        if (id != null && links.contains(id)) {
            problems.add("the skill is linked to itself");
        }
        if (!problems.isEmpty()) {
            diagnostics.add(
                    where + (id != null ? " (" + id + ")" : "") + ": " + String.join("; ", problems) + "; rejected");
            return Optional.empty();
        }
        return Optional.of(new SkillDefinition(
                id,
                type.get(),
                title,
                description,
                icon,
                x,
                y,
                cost,
                minLevel,
                requiredSpent,
                requireAll,
                requires,
                group,
                maxRank,
                slot,
                upgradeOf,
                start,
                links,
                attributeBonus(json.get("rewards"))));
    }

    private static void connect(
            ResourceLocation fileId, Map<ResourceLocation, SkillDefinition> skills, List<String> diagnostics) {
        List<ResourceLocation> roots = skills.values().stream()
                .filter(SkillDefinition::root)
                .map(SkillDefinition::id)
                .toList();
        if (roots.isEmpty()) {
            skills.values().stream()
                    .filter(skill -> !skill.links().isEmpty())
                    .findFirst()
                    .ifPresent(skill ->
                            diagnostics.add(fileId + ": " + skill.id() + " has links but the tree has no root"));
            return;
        }
        if (roots.size() > 1) {
            diagnostics.add(fileId + ": the tree has " + roots.size() + " roots " + roots + "; a linked tree has one");
        }
        Map<ResourceLocation, Set<ResourceLocation>> neighbors = new HashMap<>();
        for (SkillDefinition skill : skills.values()) {
            for (ResourceLocation link : skill.links()) {
                if (skills.containsKey(link)) {
                    neighbors
                            .computeIfAbsent(skill.id(), key -> new LinkedHashSet<>())
                            .add(link);
                    neighbors
                            .computeIfAbsent(link, key -> new LinkedHashSet<>())
                            .add(skill.id());
                } else {
                    diagnostics.add(fileId + ": " + skill.id() + ": link to missing skill " + link);
                }
            }
        }
        skills.replaceAll((id, skill) -> skill.withLinks(List.copyOf(neighbors.getOrDefault(id, Set.of()))));
        Set<ResourceLocation> reached = SkillRules.reachable(skills, skills.keySet());
        for (ResourceLocation id : List.copyOf(skills.keySet())) {
            if (!reached.contains(id)) {
                diagnostics.add(fileId + ": " + id + ": no path of links leads to it from the root; rejected");
                skills.remove(id);
            }
        }
    }

    private static List<SkillTree.Region> regions(JsonObject root, List<String> problems) {
        List<SkillTree.Region> regions = new ArrayList<>();
        if (!root.has("regions")) {
            return regions;
        }
        if (!(root.get("regions") instanceof JsonArray list)) {
            problems.add("'regions' must be an array");
            return regions;
        }
        for (JsonElement entry : list) {
            if (!entry.isJsonObject()
                    || string(entry.getAsJsonObject(), "title").isEmpty()) {
                problems.add("a region needs 'title', 'left', 'right' and 'color'");
                continue;
            }
            JsonObject region = entry.getAsJsonObject();
            regions.add(new SkillTree.Region(
                    string(region, "title").get(),
                    integer(region, "left", Integer.MIN_VALUE, -MAX_COORDINATE, MAX_COORDINATE, problems),
                    integer(region, "right", Integer.MIN_VALUE, -MAX_COORDINATE, MAX_COORDINATE, problems),
                    integer(region, "color", Integer.MIN_VALUE, 0, 0xFFFFFF, problems)));
        }
        return regions;
    }

    private static void removeBroken(
            ResourceLocation fileId, Map<ResourceLocation, SkillDefinition> skills, List<String> diagnostics) {
        boolean changed = true;
        while (changed) {
            changed = false;
            Map<String, Integer> groupSizes = new HashMap<>();
            Map<String, ResourceLocation> mirrorIds = new HashMap<>();
            skills.values().forEach(skill -> skill.exclusiveGroup()
                    .ifPresent(group -> groupSizes.merge(group, 1, Integer::sum)));
            for (SkillDefinition skill : List.copyOf(skills.values())) {
                String problem = problemOf(skill, skills, groupSizes);
                for (int rank = 1; problem == null && rank <= skill.maxRank(); rank++) {
                    ResourceLocation other = mirrorIds.putIfAbsent(skill.mirrorId(rank), skill.id());
                    if (other != null) {
                        problem = "its Pufferfish mirror id '" + skill.mirrorId(rank) + "' collides with " + other;
                    }
                }
                if (problem != null) {
                    diagnostics.add(fileId + ": " + skill.id() + ": " + problem + "; rejected");
                    skills.remove(skill.id());
                    changed = true;
                }
            }
        }
    }

    private static String problemOf(
            SkillDefinition skill, Map<ResourceLocation, SkillDefinition> skills, Map<String, Integer> groupSizes) {
        for (ResourceLocation required : skill.requires()) {
            if (!skills.containsKey(required)) {
                return "missing prerequisite " + required;
            }
        }
        if (skill.upgradeOf().isPresent()) {
            SkillDefinition target = skills.get(skill.upgradeOf().get());
            if (target == null) {
                return "missing upgrade target " + skill.upgradeOf().get();
            }
            if (target.type() != SkillType.ACTIVE && target.type() != SkillType.ULTIMATE) {
                return "upgrade target " + target.id() + " is not an active or ultimate skill";
            }
        }
        if (onCycle(skill.id(), skill.id(), skills, new HashSet<>())) {
            return "circular dependency";
        }
        if (skill.exclusiveGroup().isPresent()) {
            String group = skill.exclusiveGroup().get();
            if (groupSizes.getOrDefault(group, 0) < 2) {
                return "broken exclusion group '" + group + "': it has no other member";
            }
            if (needsGroup(skill, group, skills, new HashSet<>())) {
                return "incompatible requirements: it depends on a skill of its own exclusion group '" + group + "'";
            }
        }
        if (skill.requireAll()) {
            Set<String> groups = new HashSet<>();
            for (ResourceLocation required : skill.requires()) {
                Optional<String> group = skills.get(required).exclusiveGroup();
                if (group.isPresent() && !groups.add(group.get())) {
                    return "incompatible requirements: it needs two skills of the exclusion group '" + group.get()
                            + "'";
                }
            }
        }
        return null;
    }

    private static boolean onCycle(
            ResourceLocation start,
            ResourceLocation current,
            Map<ResourceLocation, SkillDefinition> skills,
            Set<ResourceLocation> visited) {
        SkillDefinition skill = skills.get(current);
        if (skill == null || !visited.add(current)) {
            return false;
        }
        List<ResourceLocation> next = new ArrayList<>(skill.requires());
        skill.upgradeOf().ifPresent(next::add);
        for (ResourceLocation dependency : next) {
            if (dependency.equals(start) || onCycle(start, dependency, skills, visited)) {
                return true;
            }
        }
        return false;
    }

    private static boolean needsGroup(
            SkillDefinition skill,
            String group,
            Map<ResourceLocation, SkillDefinition> skills,
            Set<ResourceLocation> visited) {
        if (!visited.add(skill.id())) {
            return false;
        }
        List<ResourceLocation> mandatory = new ArrayList<>();
        skill.upgradeOf().ifPresent(mandatory::add);
        if (skill.requireAll()) {
            mandatory.addAll(skill.requires());
        }
        for (ResourceLocation required : mandatory) {
            SkillDefinition other = skills.get(required);
            if (other != null
                    && (other.exclusiveGroup().filter(group::equals).isPresent()
                            || needsGroup(other, group, skills, visited))) {
                return true;
            }
        }
        if (!skill.requireAll() && !skill.requires().isEmpty()) {
            for (ResourceLocation option : skill.requires()) {
                SkillDefinition other = skills.get(option);
                if (other == null
                        || !(other.exclusiveGroup().filter(group::equals).isPresent()
                                || needsGroup(other, group, skills, new HashSet<>(visited)))) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    private static Optional<SkillDefinition.AttributeBonus> attributeBonus(JsonElement rewards) {
        if (rewards instanceof JsonArray list) {
            for (JsonElement reward : list) {
                if (reward.getAsJsonObject().get("data") instanceof JsonObject data
                        && data.get("value") instanceof JsonPrimitive value
                        && value.isNumber()) {
                    ResourceLocation attribute = string(data, "attribute")
                            .map(ResourceLocation::tryParse)
                            .orElse(null);
                    Optional<String> operation = string(data, "operation");
                    if (attribute != null && operation.isPresent()) {
                        return Optional.of(
                                new SkillDefinition.AttributeBonus(attribute, value.getAsDouble(), operation.get()));
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static boolean validRewards(JsonElement element) {
        if (!(element instanceof JsonArray rewards)) {
            return false;
        }
        for (JsonElement reward : rewards) {
            if (!reward.isJsonObject()
                    || string(reward.getAsJsonObject(), "type")
                            .map(ResourceLocation::tryParse)
                            .isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static List<ResourceLocation> ids(
            JsonArray list, String defaultNamespace, String problem, List<String> problems) {
        List<ResourceLocation> ids = new ArrayList<>();
        for (JsonElement entry : list) {
            Optional<ResourceLocation> id =
                    entry.isJsonPrimitive() ? parseId(entry.getAsString(), defaultNamespace) : Optional.empty();
            if (id.isEmpty() || ids.contains(id.get())) {
                problems.add(problem);
            } else {
                ids.add(id.get());
            }
        }
        return ids;
    }

    private static Optional<String> slotProblem(SkillType type, @Nullable AbilitySlot slot) {
        return switch (type) {
            case ACTIVE ->
                slot == null || slot == AbilitySlot.ULTIMATE
                        ? Optional.of("an active skill needs 'slot': primary or secondary")
                        : Optional.empty();
            case ULTIMATE ->
                slot != null && slot != AbilitySlot.ULTIMATE
                        ? Optional.of("an ultimate skill can only use the ultimate slot")
                        : Optional.empty();
            default -> slot != null ? Optional.of("only active and ultimate skills have a slot") : Optional.empty();
        };
    }

    private static boolean isTexturePath(ResourceLocation id) {
        return id.getPath().startsWith("textures/") && id.getPath().endsWith(".png");
    }

    private static Optional<String> unknownKeys(JsonObject json, Set<String> known) {
        List<String> unknown = json.keySet().stream()
                .filter(key -> !known.contains(key))
                .sorted()
                .toList();
        return unknown.isEmpty() ? Optional.empty() : Optional.of(unknown.toString());
    }

    private static Optional<String> string(JsonObject json, String key) {
        JsonElement value = json.get(key);
        return value != null
                        && value.isJsonPrimitive()
                        && value.getAsJsonPrimitive().isString()
                ? Optional.of(value.getAsString())
                : Optional.empty();
    }

    private static Optional<ResourceLocation> id(JsonObject json, String key, String defaultNamespace) {
        return string(json, key).flatMap(text -> parseId(text, defaultNamespace));
    }

    private static Optional<ResourceLocation> parseId(String text, String defaultNamespace) {
        return Optional.ofNullable(
                text.indexOf(':') >= 0
                        ? ResourceLocation.tryParse(text)
                        : ResourceLocation.tryBuild(defaultNamespace, text));
    }

    private static int integer(
            JsonObject json, String key, int fallback, int minimum, int maximum, List<String> problems) {
        JsonElement value = json.get(key);
        if (value == null && fallback != Integer.MIN_VALUE) {
            return fallback;
        }
        if (value != null
                && value.isJsonPrimitive()
                && value.getAsJsonPrimitive().isNumber()) {
            double number = value.getAsDouble();
            if (number == Math.rint(number) && number >= minimum && number <= maximum) {
                return (int) number;
            }
        }
        problems.add("'" + key + "' must be a whole number from " + minimum + " to " + maximum);
        return minimum;
    }
}
