package com.pathkindled.race;

import com.pathkindled.Pathkindled;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Pattern;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

// Decides what is meat and what is plant. First match wins: our own diet tags, the common food tags, the
// ingredients of the recipe, the item's name. Unknown food is allowed for everyone.
public final class Foods {
    public enum Kind {
        MEAT,
        PLANT,
        ANY
    }

    public static final TagKey<Item> MEAT = tag("diet/meat"), PLANT = tag("diet/plant"), FREE = tag("diet/any");

    private static final TagKey<Item> MEAT_OF_ORIGINS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("origins", "meat"));

    private static final Pattern MEAT_WORDS = Pattern.compile(
            "(^|[_/])(meats?|beef|steaks?|pork|porkchops?|ham|bacon|mutton|lamb|chicken|poultry|turkey|duck|rabbit|venison|sausages?|patty|patties|ribs?|kebab|jerky|fish|fishes|cod|salmon|tuna|"
                + "trout|shrimps?|prawns?|crab|lobster|squid|clams?|oyster|flesh|liver|heart|wings?|drumsticks?|cutlet|schnitzel|meatballs?|hamburger|bolognese|carbonara|sashimi|sushi|roe|caviar|bone_broth|hot_dog|hotdog|goat|horse|"
                + "bear_meat|frog|snail|escargot|spider_eye|haggis|gyros?|doner|kofta)(?=$|[_/])");
    private static final Pattern PLANT_WORDS = Pattern.compile(
            "(^|[_/])(vegetables?|veggies?|fruits?|berry|berries|bread|toast|baguette|bun|dough|cookies?|cakes?|cupcakes?|muffins?|pies?|pancakes?|waffles?|donuts?|doughnuts?|crepes?|salad|"
                + "potato|potatoes|fries|chips|carrots?|beetroots?|tomato|tomatoes|onions?|cabbage|lettuce|corn|maize|rice|wheat|oats?|oatmeal|porridge|barley|rye|soy|soybeans?|tofu|beans?|peas?|lentils?|pumpkin|squash|zucchini|cucumber|"
                + "eggplant|peppers?|garlic|ginger|spinach|kale|broccoli|celery|radish|turnip|mushrooms?|apples?|pears?|peach|peaches|plums?|cherry|cherries|grapes?|raisins?|oranges?|lemons?|limes?|bananas?|mango|coconut|pineapple|melon|"
                + "watermelon|strawberry|strawberries|blueberry|blueberries|raspberry|kelp|seaweed|nori|nuts?|almonds?|walnuts?|peanuts?|chestnuts?|seeds?|jam|jelly|syrup|pasta|noodles?|spaghetti|pickles?|olives?|crops?|flowers?|"
                + "leaves|roots?|herbs?|tea|cocoa|chocolate|candy|candies|sugar|popcorn|cereal|flour|grains?|kimchi|hummus|falafel|ratatouille|avocado)(?=$|[_/])");
    private static final Pattern
            GIVEN =
                    Pattern.compile(
                            "(^|[_/])(duck|chicken|turkey|goose|quail|goat|horse|frog|turtle)_(?=(eggs?|cheese|milk|butter|yogurt)($|[_/]))"),
            NAMED_AFTER =
                    Pattern.compile(
                            "(^|[_/])(crab_(?=apples?)|oyster_(?=mushrooms?)|horse_(?=radish)|lambs_(?=lettuce))");
    private static final Pattern MEATLESS =
            Pattern.compile("(^|[_/])(vegan|vegetarian|veggie|meatless|plant_based|tofu|seitan)(?=$|[_/])");
    private static final int DEPTH = 5;

    private static final Map<Level, Known> KNOWN = new WeakHashMap<>();

    private static final class Known {
        final Map<Item, Kind> answers = new HashMap<>();
        Map<Item, List<RecipeHolder<?>>> makes;
    }

    private Foods() {}

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, Pathkindled.id(path));
    }

    public static boolean isFood(ItemStack stack) {
        return stack.has(DataComponents.FOOD);
    }

    public static Kind kind(ItemStack stack, Level level) {
        synchronized (KNOWN) {
            Known known = KNOWN.computeIfAbsent(level, key -> new Known());
            Kind answer = known.answers.get(stack.getItem());
            if (answer == null) {
                Kind found = find(stack.getItem(), level, known, new HashSet<>(), 0);
                answer = found == null ? Kind.ANY : found;
                known.answers.put(stack.getItem(), answer);
            }
            return answer;
        }
    }

    public static void forget() {
        synchronized (KNOWN) {
            KNOWN.clear();
        }
    }

    private static Kind find(Item item, Level level, Known known, Set<Item> asked, int depth) {
        Kind kept = known.answers.get(item);
        if (kept != null && kept != Kind.ANY) {
            return kept;
        }
        ItemStack stack = item.getDefaultInstance();
        if (stack.is(MEAT)) {
            return Kind.MEAT;
        }
        if (stack.is(PLANT)) {
            return Kind.PLANT;
        }
        if (stack.is(FREE)) {
            return Kind.ANY;
        }
        Kind tagged = byTags(stack);
        if (tagged != null) {
            return tagged;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        Kind named = byName(id.getPath());
        if (named == Kind.MEAT) {
            return Kind.MEAT;
        }
        if (depth < DEPTH && asked.add(item)) {
            Kind made = byRecipe(item, level, known, asked, depth);
            if (made != null) {
                return made;
            }
            Item dish =
                    BuiltInRegistries.ITEM.getOptional(id.withSuffix("_block")).orElse(null);
            Kind served =
                    dish == null || id.getPath().endsWith("_block") ? null : byRecipe(dish, level, known, asked, depth);
            if (served != null) {
                return served;
            }
        }
        return named != null || !stack.is(MEAT_OF_ORIGINS) ? named : Kind.MEAT;
    }

    private static Kind byTags(ItemStack stack) {
        boolean plant = false;
        for (TagKey<Item> tag : (Iterable<TagKey<Item>>) stack.getTags()::iterator) {
            String space = tag.location().getNamespace(), path = tag.location().getPath();
            if (space.equals("minecraft")) {
                if (path.equals("meat") || path.equals("fishes")) {
                    return Kind.MEAT;
                }
                continue;
            }
            if (path.startsWith("foods/") || path.startsWith("food/")) {
                String word = path.substring(path.indexOf('/') + 1);
                if (byName(word.replace("raw_", "").replace("cooked_", "")) == Kind.MEAT) {
                    return Kind.MEAT;
                }
                plant |= !word.startsWith("soup") && !word.startsWith("pie") && byName(word) == Kind.PLANT;
            } else if (path.startsWith("crops/")
                    || path.startsWith("vegetables")
                    || path.startsWith("fruits")
                    || path.startsWith("berries")
                    || path.startsWith("grain")
                    || path.startsWith("mushrooms")
                    || path.equals("seeds")
                    || path.startsWith("seeds/")) {
                plant = true;
            } else if (path.startsWith("raw_meats")
                    || path.startsWith("cooked_meats")
                    || path.startsWith("raw_fishes")
                    || path.startsWith("cooked_fishes")
                    || path.startsWith("meats")) {
                return Kind.MEAT;
            }
        }
        return plant ? Kind.PLANT : null;
    }

    private static Kind byName(String path) {
        String name = NAMED_AFTER
                .matcher(GIVEN.matcher(path.toLowerCase(Locale.ROOT)).replaceAll("$1"))
                .replaceAll("$1");
        if (MEATLESS.matcher(name).find()) {
            return Kind.PLANT;
        }
        return MEAT_WORDS.matcher(name).find()
                ? Kind.MEAT
                : PLANT_WORDS.matcher(name).find() ? Kind.PLANT : null;
    }

    private static Kind byRecipe(Item item, Level level, Known known, Set<Item> asked, int depth) {
        if (known.makes == null) {
            known.makes = new HashMap<>();
            HolderLookup.Provider lookup = level.registryAccess();
            for (RecipeHolder<?> recipe : level.getRecipeManager().getRecipes()) {
                try {
                    ItemStack result = recipe.value().getResultItem(lookup);
                    if (result != null && !result.isEmpty()) {
                        known.makes
                                .computeIfAbsent(result.getItem(), key -> new ArrayList<>())
                                .add(recipe);
                    }
                } catch (RuntimeException ignored) {
                    // recipes of some mods have no fixed result and throw here
                }
            }
        }
        Kind best = null;
        for (RecipeHolder<?> recipe : known.makes.getOrDefault(item, List.of())) {
            Kind of = null;
            for (Ingredient part : recipe.value().getIngredients()) {
                Kind one = part.isEmpty() ? null : any(part, level, known, asked, depth);
                if (one == Kind.MEAT) {
                    of = Kind.MEAT;
                    break;
                }
                of = one == null || one == Kind.ANY ? of : one;
            }
            if (of == Kind.PLANT) {
                return Kind.PLANT;
            }
            best = of == null ? best : of;
        }
        return best;
    }

    private static Kind any(Ingredient part, Level level, Known known, Set<Item> asked, int depth) {
        Kind all = null;
        for (ItemStack fits : part.getItems()) {
            Kind one = find(fits.getItem(), level, known, asked, depth + 1);
            if (one == Kind.PLANT) {
                return Kind.PLANT;
            }
            all = one == null ? all : one;
        }
        return all;
    }
}
