package com.pathkindled.item;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.combat.PathkindledAttributes;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public enum ArmorSet {
    NIGHTSTALKER(
            "nightstalker",
            7,
            15,
            false,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Ingredient.of(Items.LEATHER),
            new int[] {1, 2, 2, 1},
            new double[] {0.005, 0.010, 0.005, 0.010},
            new double[] {0.01, 0.01, 0.01, 0.01},
            new double[] {0.01, 0.02, 0.01, 0.01}),
    SHADOWWEAVE(
            "shadowweave",
            20,
            14,
            false,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Ingredient.of(Items.PHANTOM_MEMBRANE),
            new int[] {2, 5, 3, 2},
            new double[] {0.01, 0.02, 0.01, 0.02},
            new double[] {0.02, 0.03, 0.02, 0.01},
            new double[] {0.02, 0.04, 0.02, 0.02}),
    ECLIPSE(
            "eclipse",
            33,
            15,
            true,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Ingredient.of(Items.NETHERITE_INGOT),
            new int[] {3, 6, 5, 2},
            new double[] {0.02, 0.03, 0.02, 0.03},
            new double[] {0.02, 0.04, 0.03, 0.03},
            new double[] {0.03, 0.05, 0.04, 0.03}),
    VANGUARD(
            "vanguard",
            15,
            10,
            1,
            SoundEvents.ARMOR_EQUIP_IRON,
            () -> Items.IRON_INGOT,
            new int[] {2, 5, 4, 2},
            0.0F,
            Gift.HEALTH.of(0.03),
            Gift.DAMAGE.of(0.02)),
    BULWARK(
            "bulwark",
            28,
            10,
            2,
            SoundEvents.ARMOR_EQUIP_IRON,
            () -> Items.IRON_INGOT,
            new int[] {3, 7, 5, 3},
            1.0F,
            Gift.HEALTH.of(0.06),
            Gift.DAMAGE.of(0.04),
            Gift.FOOTING.of(0.10)),
    AEGIS(
            "aegis",
            38,
            14,
            3,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Items.NETHERITE_INGOT,
            new int[] {3, 8, 6, 3},
            2.0F,
            Gift.HEALTH.of(0.10),
            Gift.DAMAGE.of(0.07),
            Gift.FOOTING.of(0.20)),
    WILDHIDE(
            "wildhide",
            10,
            12,
            1,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Items.LEATHER,
            new int[] {2, 3, 3, 1},
            0.0F,
            Gift.DAMAGE.of(0.03)),
    BONEBREAKER(
            "bonebreaker",
            24,
            12,
            2,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Items.BONE_BLOCK,
            new int[] {3, 5, 4, 2},
            0.0F,
            Gift.DAMAGE.of(0.06),
            Gift.HASTE.of(0.04)),
    BLOODFORGED(
            "bloodforged",
            36,
            14,
            3,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Items.NETHERITE_INGOT,
            new int[] {3, 7, 5, 3},
            1.0F,
            Gift.DAMAGE.of(0.10),
            Gift.HASTE.of(0.06)),
    TRAILWARDEN(
            "trailwarden",
            9,
            15,
            1,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Items.LEATHER,
            new int[] {1, 3, 2, 1},
            0.0F,
            Gift.SHOT.of(0.03),
            Gift.SPEED.of(0.02)),
    FALCONER(
            "falconer",
            21,
            15,
            2,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Items.LEATHER,
            new int[] {2, 5, 4, 2},
            0.0F,
            Gift.SHOT.of(0.06),
            Gift.SPEED.of(0.04),
            Gift.CRITICAL.of(0.02)),
    GALEWING(
            "galewing",
            34,
            16,
            3,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Items.NETHERITE_INGOT,
            new int[] {3, 6, 5, 2},
            0.0F,
            Gift.SHOT.of(0.10),
            Gift.SPEED.of(0.07),
            Gift.CRITICAL.of(0.04)),
    APPRENTICE(
            "apprentice",
            7,
            18,
            1,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Items.BLUE_WOOL,
            new int[] {1, 2, 1, 1},
            0.0F,
            Gift.SPELL.of(0.04),
            Gift.MANA.of(15.0),
            Gift.WARD.of(1.0)),
    RUNEWEAVER(
            "runeweaver",
            18,
            20,
            2,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Items.AMETHYST_SHARD,
            new int[] {2, 4, 3, 1},
            0.0F,
            Gift.SPELL.of(0.08),
            Gift.MANA.of(30.0),
            Gift.WARD.of(3.0)),
    ARCHMAGE(
            "archmage",
            32,
            22,
            3,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Items.NETHERITE_INGOT,
            new int[] {2, 6, 4, 2},
            0.0F,
            Gift.SPELL.of(0.14),
            Gift.MANA.of(50.0),
            Gift.WARD.of(5.0)),
    ACOLYTE(
            "acolyte",
            8,
            18,
            1,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Items.WHITE_WOOL,
            new int[] {1, 3, 2, 1},
            0.0F,
            Gift.HEAL.of(0.04),
            Gift.SPELL.of(0.02),
            Gift.FLOW.of(0.03)),
    LIGHTBEARER(
            "lightbearer",
            20,
            20,
            2,
            SoundEvents.ARMOR_EQUIP_CHAIN,
            () -> Items.GOLD_INGOT,
            new int[] {2, 5, 3, 2},
            0.0F,
            Gift.HEAL.of(0.08),
            Gift.SPELL.of(0.05),
            Gift.FLOW.of(0.06)),
    SERAPH(
            "seraph",
            34,
            22,
            3,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Items.NETHERITE_INGOT,
            new int[] {3, 6, 5, 2},
            0.0F,
            Gift.HEAL.of(0.14),
            Gift.SPELL.of(0.08),
            Gift.FLOW.of(0.10)),
    SPIRITCALLER(
            "spiritcaller",
            8,
            17,
            1,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Items.GREEN_WOOL,
            new int[] {1, 3, 1, 1},
            0.0F,
            Gift.SPELL.of(0.03),
            Gift.HELPERS.of(0.24),
            Gift.HEALTH.of(0.02),
            Gift.MANA.of(10.0)),
    GRAVEKEEPER(
            "gravekeeper",
            19,
            19,
            2,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Items.BONE,
            new int[] {2, 4, 3, 2},
            0.0F,
            Gift.SPELL.of(0.06),
            Gift.HELPERS.of(0.29),
            Gift.HEALTH.of(0.04),
            Gift.MANA.of(25.0)),
    LICHLORD(
            "lichlord",
            33,
            21,
            3,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Items.NETHERITE_INGOT,
            new int[] {3, 6, 4, 2},
            0.0F,
            Gift.SPELL.of(0.11),
            Gift.HELPERS.of(0.33),
            Gift.HEALTH.of(0.07),
            Gift.MANA.of(45.0));

    public enum Gift {
        HEALTH(Attributes.MAX_HEALTH, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
        DAMAGE(Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
        HASTE(Attributes.ATTACK_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
        SHOT(PathkindledAttributes.PROJECTILE_DAMAGE, AttributeModifier.Operation.ADD_VALUE),
        SPEED(Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
        FOOTING(Attributes.KNOCKBACK_RESISTANCE, AttributeModifier.Operation.ADD_VALUE),
        CRITICAL(PathkindledAttributes.CRITICAL_CHANCE, AttributeModifier.Operation.ADD_VALUE),
        FURY(PathkindledAttributes.CRITICAL_DAMAGE, AttributeModifier.Operation.ADD_VALUE),
        SPELL(PathkindledAttributes.SPELL_POWER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
        HEAL(PathkindledAttributes.HEALING_POWER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
        MANA(PathkindledAttributes.MAX_RESOURCE, AttributeModifier.Operation.ADD_VALUE),
        FLOW(PathkindledAttributes.RESOURCE_REGENERATION, AttributeModifier.Operation.ADD_VALUE),
        WARD(PathkindledAttributes.MAGIC_RESISTANCE, AttributeModifier.Operation.ADD_VALUE),
        ARMOR(Attributes.ARMOR, AttributeModifier.Operation.ADD_VALUE),
        DRAW(PathkindledAttributes.DRAW_SPEED, AttributeModifier.Operation.ADD_VALUE),
        HELPERS(PathkindledAttributes.HELPER_POWER, AttributeModifier.Operation.ADD_VALUE),
        REST(PathkindledAttributes.COOLDOWN_REDUCTION, AttributeModifier.Operation.ADD_VALUE);

        public final Holder<Attribute> attribute;
        public final AttributeModifier.Operation operation;

        Gift(Holder<Attribute> attribute, AttributeModifier.Operation operation) {
            this.attribute = attribute;
            this.operation = operation;
        }

        public Amount of(double total) {
            return new Amount(this, total);
        }
    }

    public record Amount(Gift gift, double total) {}

    private static final List<CharacterClass> CLASSES = List.of(
            CharacterClass.ASSASSIN,
            CharacterClass.WARRIOR,
            CharacterClass.BARBARIAN,
            CharacterClass.ARCHER,
            CharacterClass.MAGE,
            CharacterClass.HEALER,
            CharacterClass.SUMMONER);
    private static final double[] SHARES = {0.20, 0.35, 0.25, 0.20};
    public static final ArmorItem.Type[] TYPES = {
        ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS
    };
    public static final String[] PIECES = {"hood", "tunic", "leggings", "boots"};
    public final String id;
    public final int durability;
    public final boolean fireResistant;
    public final Holder<ArmorMaterial> material;
    private final double[] movement;
    private final double[] attackSpeed;
    private final double[] criticalDamage;

    private final List<Amount> gifts;
    public final int tier;

    ArmorSet(
            String id,
            int durability,
            int enchantability,
            int tier,
            Holder<SoundEvent> sound,
            Supplier<ItemLike> repair,
            int[] armor,
            float toughness,
            Amount... gifts) {
        this.id = id;
        this.durability = durability;
        this.fireResistant = tier == 3;
        this.tier = tier;
        this.movement = this.attackSpeed = this.criticalDamage = new double[4];
        this.gifts = List.of(gifts);
        this.material = register(id, armor, enchantability, sound, () -> Ingredient.of(repair.get()), toughness);
    }

    ArmorSet(
            String id,
            int durability,
            int enchantability,
            boolean fireResistant,
            Holder<SoundEvent> sound,
            Supplier<Ingredient> repair,
            int[] armor,
            double[] movement,
            double[] attackSpeed,
            double[] criticalDamage) {
        this.id = id;
        this.durability = durability;
        this.fireResistant = fireResistant;
        this.movement = movement;
        this.attackSpeed = attackSpeed;
        this.criticalDamage = criticalDamage;
        this.gifts = List.of();
        this.tier = ordinal() + 1;
        this.material = register(id, armor, enchantability, sound, repair, 0.0F);
    }

    public CharacterClass suits() {
        return CLASSES.get(ordinal() / 3);
    }

    private static Holder<ArmorMaterial> register(
            String id,
            int[] armor,
            int enchantability,
            Holder<SoundEvent> sound,
            Supplier<Ingredient> repair,
            float toughness) {
        return materials().register(id, () -> {
            Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
            for (int piece = 0; piece < 4; piece++) {
                defense.put(TYPES[piece], armor[piece]);
            }
            defense.put(ArmorItem.Type.BODY, armor[1]);
            return new ArmorMaterial(
                    defense,
                    enchantability,
                    sound,
                    repair,
                    List.of(new ArmorMaterial.Layer(texture(id))),
                    toughness,
                    0.0F);
        });
    }

    // enum constants are created before the static fields of the enum, so the register sits in a holder class
    private static DeferredRegister<ArmorMaterial> materials() {
        return Registers.MATERIALS;
    }

    private static final class Registers {
        static final DeferredRegister<ArmorMaterial> MATERIALS =
                DeferredRegister.create(Registries.ARMOR_MATERIAL, Pathkindled.MOD_ID);
    }

    public ResourceLocation texture() {
        return ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "textures/models/armor/" + id + ".png");
    }

    private static ResourceLocation texture(String id) {
        return ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, id);
    }

    public static int piece(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 0;
            case CHESTPLATE, BODY -> 1;
            case LEGGINGS -> 2;
            case BOOTS -> 3;
        };
    }

    public List<Amount> gifts(ArmorItem.Type type) {
        return gifts.stream()
                .map(gift -> new Amount(gift.gift(), gift.total() * SHARES[piece(type)]))
                .toList();
    }

    public List<Amount> gifts() {
        return gifts;
    }

    public double movement(ArmorItem.Type type) {
        return movement[piece(type)];
    }

    public double attackSpeed(ArmorItem.Type type) {
        return attackSpeed[piece(type)];
    }

    public double criticalDamage(ArmorItem.Type type) {
        return criticalDamage[piece(type)];
    }

    public static void register(IEventBus modBus) {
        Registers.MATERIALS.register(modBus);
    }
}
