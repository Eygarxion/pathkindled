package com.pathkindled.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public record ClassLoot(What what, int grade, Optional<Brand> brand) implements LootItemFunction {
    public enum What implements StringRepresentable {
        WEAPON("weapon"),
        ARMOR("armor"),
        ACCESSORY("accessory");

        private final String id;

        What(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    private static final List<Tiers> GRADES = List.of(Tiers.IRON, Tiers.DIAMOND, Tiers.NETHERITE);
    public static final MapCodec<ClassLoot> CODEC = RecordCodecBuilder.mapCodec(loot -> loot.group(
                    StringRepresentable.fromEnum(What::values).fieldOf("what").forGetter(ClassLoot::what),
                    Codec.intRange(1, 3).optionalFieldOf("grade", 1).forGetter(ClassLoot::grade),
                    Brand.CODEC.optionalFieldOf("brand").forGetter(ClassLoot::brand))
            .apply(loot, ClassLoot::new));

    private static final DeferredRegister<LootItemFunctionType<?>> TYPES =
            DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, Pathkindled.MOD_ID);
    private static final Supplier<LootItemFunctionType<ClassLoot>> TYPE =
            TYPES.register("class_gear", () -> new LootItemFunctionType<>(CODEC));

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }

    @Override
    public LootItemFunctionType<ClassLoot> getType() {
        return TYPE.get();
    }

    @Override
    public ItemStack apply(ItemStack given, LootContext context) {
        Optional<CharacterClass> finder = context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof Player player
                ? player.getExistingData(CharacterAttachments.CHARACTER).flatMap(data -> data.characterClass())
                : Optional.empty();
        RandomSource random = context.getRandom();
        return make(
                finder.orElseGet(() -> CharacterClass.values()[random.nextInt(CharacterClass.values().length)]),
                random);
    }

    ItemStack make(CharacterClass who, RandomSource random) {
        return switch (what) {
            case WEAPON -> {
                ItemStack weapon = Brand.weaponFor(who, GRADES.get(grade - 1), random);
                yield brand.map(mark -> mark.put(weapon)).orElse(weapon);
            }
            case ARMOR -> {
                ArmorSet set = List.of(ArmorSet.values()).stream()
                        .filter(one -> one.suits() == who && one.tier == grade)
                        .findFirst()
                        .orElseThrow();
                yield new ItemStack(
                        PathkindledItems.ARMOR.get(set).get(random.nextInt(4)).get());
            }
            case ACCESSORY ->
                new ItemStack(PathkindledItems.ACCESSORIES.stream()
                        .map(holder -> holder.get())
                        .filter(one -> one.theme.suits() == who && one.strong == (grade > 1))
                        .skip(random.nextInt(2))
                        .findFirst()
                        .orElseThrow());
        };
    }
}
