package com.pathkindled.item;

import com.pathkindled.Pathkindled;
import com.pathkindled.combat.CastingItem;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.combat.WarBowItem;
import com.pathkindled.combat.WarCrossbowItem;
import com.pathkindled.combat.WarShieldItem;
import com.pathkindled.combat.WeaponFamily;
import com.pathkindled.combat.WeaponItem;
import com.pathkindled.ultimate.Ultimate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PathkindledItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Pathkindled.MOD_ID);

    public static final DeferredItem<ResetItem> ECHO_OF_RENEWAL = ITEMS.register(
            "echo_of_renewal",
            () -> new ResetItem(
                    ResetItem.Kind.ECHO, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredItem<ResetItem> SOULBINDERS_EMBER = ITEMS.register(
            "soulbinders_ember",
            () -> new ResetItem(
                    ResetItem.Kind.EMBER,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredItem<RaceStone> RACE_CHANGE_STONE = ITEMS.register(
            "race_change_stone",
            () -> new RaceStone(
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final Map<Tiers, DeferredItem<WeaponItem>> DAGGERS = new LinkedHashMap<>();
    public static final DeferredItem<Item> SPECTRAL_DAGGER =
            ITEMS.register("spectral_dagger", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> SMOKE_CASING =
            ITEMS.register("smoke_casing", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> VENOM_DART =
            ITEMS.register("venom_dart", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> FAN_BLADE =
            ITEMS.register("fan_blade", () -> new Item(new Item.Properties().stacksTo(1)));

    static {
        Map<Tiers, String> names = new LinkedHashMap<>();
        names.put(Tiers.WOOD, "wooden");
        names.put(Tiers.STONE, "stone");
        names.put(Tiers.IRON, "iron");
        names.put(Tiers.GOLD, "golden");
        names.put(Tiers.DIAMOND, "diamond");
        names.put(Tiers.NETHERITE, "netherite");
        names.forEach((tier, name) -> DAGGERS.put(
                tier,
                ITEMS.register(
                        name + "_dagger",
                        () -> new WeaponItem(
                                WeaponFamily.DAGGER,
                                tier,
                                tier == Tiers.NETHERITE
                                        ? new Item.Properties().fireResistant()
                                        : new Item.Properties()))));
    }

    private PathkindledItems() {}

    public static final Map<WeaponFamily, Map<Tiers, DeferredItem<? extends Item>>> WEAPONS =
            new EnumMap<>(WeaponFamily.class);

    static {
        WEAPONS.put(WeaponFamily.DAGGER, Collections.unmodifiableMap(DAGGERS));
        for (WeaponFamily family : WeaponFamily.values()) {
            if (family == WeaponFamily.DAGGER) {
                continue;
            }
            Map<Tiers, DeferredItem<? extends Item>> tiers = new LinkedHashMap<>();
            DAGGERS.forEach((tier, dagger) -> tiers.put(
                    tier,
                    ITEMS.register(dagger.getId().getPath().replace("dagger", family.id()), () -> make(family, tier))));
            WEAPONS.put(family, Collections.unmodifiableMap(tiers));
        }
        DAGGERS.values().forEach(dagger -> {
            for (String side : new String[] {"right_gauntlet", "left_gauntlet"}) {
                ITEMS.addAlias(
                        Pathkindled.id(dagger.getId().getPath().replace("dagger", side)),
                        Pathkindled.id(dagger.getId().getPath().replace("dagger", WeaponFamily.GAUNTLET.id())));
            }
        });
    }

    private static Item make(WeaponFamily family, Tiers tier) {
        Item.Properties properties =
                tier == Tiers.NETHERITE ? new Item.Properties().fireResistant() : new Item.Properties();
        return switch (family.style()) {
            case MELEE -> new WeaponItem(family, tier, properties);
            case BOW -> new WarBowItem(family, tier, properties);
            case CROSSBOW -> new WarCrossbowItem(family, tier, properties);
            case CASTING -> new CastingItem(family, tier, properties);
            case SHIELD -> new WarShieldItem(tier, properties);
        };
    }

    public static final Map<Ultimate, DeferredItem<? extends Item>> ULTIMATES = new EnumMap<>(Ultimate.class);

    static {
        for (Ultimate ultimate : Ultimate.values()) {
            ULTIMATES.put(ultimate, ITEMS.register(ultimate.id(), () -> make(ultimate)));
        }
    }

    private static Item make(Ultimate ultimate) {
        return switch (ultimate.family().style()) {
            case MELEE -> new WeaponItem(ultimate);
            case BOW -> new WarBowItem(ultimate);
            case CROSSBOW -> new WarCrossbowItem(ultimate);
            case CASTING -> new CastingItem(ultimate);
            case SHIELD -> new WarShieldItem(ultimate);
        };
    }

    public static Item weapon(WeaponFamily family, Tiers tier) {
        return WEAPONS.get(family).get(tier).get();
    }

    public static Stream<PathkindledWeapon> weapons() {
        return Stream.concat(
                        WEAPONS.values().stream().flatMap(tiers -> tiers.values().stream()),
                        ULTIMATES.values().stream())
                .map(holder -> (PathkindledWeapon) holder.get());
    }

    public static final Map<ArmorSet, List<DeferredItem<SetArmorItem>>> ARMOR = new EnumMap<>(ArmorSet.class);

    static {
        for (ArmorSet set : ArmorSet.values()) {
            List<DeferredItem<SetArmorItem>> pieces = new ArrayList<>();
            for (int piece = 0; piece < 4; piece++) {
                ArmorItem.Type type = ArmorSet.TYPES[piece];
                pieces.add(ITEMS.register(set.id + "_" + ArmorSet.PIECES[piece], () -> new SetArmorItem(set, type)));
            }
            ARMOR.put(set, List.copyOf(pieces));
        }
    }

    public static final List<DeferredItem<Accessory>> ACCESSORIES;

    static {
        List<DeferredItem<Accessory>> all = new ArrayList<>();
        for (Accessory.Theme theme : Accessory.Theme.values()) {
            for (boolean strong : new boolean[] {false, true}) {
                for (Accessory.Form form : Accessory.Form.values()) {
                    all.add(ITEMS.register(
                            Accessory.id(theme, form, strong), () -> new Accessory(theme, form, strong)));
                }
            }
        }
        ACCESSORIES = List.copyOf(all);
    }

    public static final Map<Relic.Kind, DeferredItem<Relic>> RELICS = new EnumMap<>(Relic.Kind.class);

    static {
        for (Relic.Kind kind : Relic.Kind.values()) {
            RELICS.put(kind, ITEMS.register(kind.id(), () -> new Relic(kind)));
        }
    }

    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Pathkindled.MOD_ID);

    static {
        tab("weapons", null, () -> weapon(WeaponFamily.GREATSWORD, Tiers.DIAMOND), output -> WEAPONS.values()
                .forEach(tiers -> tiers.values().forEach(output::accept)));
        tab("ultimates", "weapons", () -> ULTIMATES.get(Ultimate.KINGSLAYER).get(), output -> ULTIMATES
                .values()
                .forEach(output::accept));
        tab("armor", "ultimates", () -> ARMOR.get(ArmorSet.ECLIPSE).get(0).get(), output -> ARMOR.values()
                .forEach(pieces -> pieces.forEach(output::accept)));
        tab("accessories", "armor", () -> ACCESSORIES.get(6).get(), output -> {
            ACCESSORIES.forEach(output::accept);
            RELICS.values().forEach(output::accept);
        });
        tab("common", "accessories", ECHO_OF_RENEWAL::get, output -> {
            output.accept(ECHO_OF_RENEWAL);
            output.accept(SOULBINDERS_EMBER);
            output.accept(RACE_CHANGE_STONE);
        });
    }

    private static void tab(String name, String after, Supplier<Item> icon, Consumer<CreativeModeTab.Output> items) {
        TABS.register(name, () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.pathkindled." + name))
                .icon(() -> new ItemStack(icon.get()))
                .withTabsBefore(after == null ? CreativeModeTabs.SPAWN_EGGS.location() : Pathkindled.id(after))
                .displayItems((parameters, output) -> items.accept(output))
                .build());
    }

    public static void register(IEventBus modBus) {
        ArmorSet.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
    }

    public static DeferredItem<ResetItem> of(ResetItem.Kind kind) {
        return kind == ResetItem.Kind.ECHO ? ECHO_OF_RENEWAL : SOULBINDERS_EMBER;
    }
}
