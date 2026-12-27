package com.pathkindled.race;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.pathkindled.Pathkindled;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class GoldInChests extends LootModifier {
    public static final MapCodec<GoldInChests> CODEC =
            RecordCodecBuilder.mapCodec(all -> codecStart(all).apply(all, GoldInChests::new));
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Pathkindled.MOD_ID);
    private static final Supplier<MapCodec<GoldInChests>> TYPE = TYPES.register("gold_in_chests", () -> CODEC);

    private GoldInChests(LootItemCondition[] conditions) {
        super(conditions);
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (context.getQueriedLootTableId().getPath().startsWith("chests/")
                && Races.is(context.getParamOrNull(LootContextParams.THIS_ENTITY), Race.GOBLIN)) {
            if (context.getRandom().nextFloat() < 0.40F) {
                loot.add(
                        new ItemStack(Items.GOLD_NUGGET, 2 + context.getRandom().nextInt(6)));
            }
            if (context.getRandom().nextFloat() < 0.15F) {
                loot.add(new ItemStack(Items.GOLD_INGOT, 1 + context.getRandom().nextInt(2)));
            }
        }
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return TYPE.get();
    }
}
