package com.pathkindled.ultimate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.pathkindled.Pathkindled;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public record UltimateData(long experience, int taken) {
    public static final UltimateData NEW = new UltimateData(0L, 0);
    private static final long[] COSTS = {2200, 3250, 4300, 4900, 6000, 7000, 7600, 8700, 9750, 11300};
    public static final int MAX_LEVEL = COSTS.length;

    private static final Codec<UltimateData> CODEC = RecordCodecBuilder.create(row -> row.group(
                    Codec.LONG.fieldOf("experience").forGetter(UltimateData::experience),
                    Codec.INT.fieldOf("taken").forGetter(UltimateData::taken))
            .apply(row, UltimateData::of));
    private static final StreamCodec<RegistryFriendlyByteBuf, UltimateData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG,
            UltimateData::experience,
            ByteBufCodecs.VAR_INT,
            UltimateData::taken,
            UltimateData::of);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Pathkindled.MOD_ID);
    public static final Supplier<DataComponentType<UltimateData>> TYPE = COMPONENTS.registerComponentType(
            "ultimate", builder -> builder.persistent(CODEC).networkSynchronized(STREAM_CODEC));

    public static final Supplier<DataComponentType<UltimateOwner>> OWNER =
            COMPONENTS.registerComponentType("ultimate_owner", builder -> builder.persistent(UltimateOwner.CODEC)
                    .networkSynchronized(UltimateOwner.STREAM_CODEC));

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }

    private static UltimateData of(long experience, int taken) {
        UltimateData read = new UltimateData(Math.clamp(experience, 0L, total(MAX_LEVEL)), taken);
        return UltimateTree.isSound(taken, read.level()) ? read : new UltimateData(read.experience, 0);
    }

    public static UltimateData get(ItemStack stack) {
        return stack.getOrDefault(TYPE.get(), NEW);
    }

    public static long total(int level) {
        long sum = 0L;
        for (int index = 0; index < Math.min(level, COSTS.length); index++) {
            sum += COSTS[index];
        }
        return sum;
    }

    public int level() {
        int level = 0;
        while (level < MAX_LEVEL && experience >= total(level + 1)) {
            level++;
        }
        return level;
    }

    public int points() {
        return level() - Integer.bitCount(taken);
    }

    public boolean has(int node) {
        return UltimateTree.has(taken, node);
    }

    public UltimateData fed(long amount) {
        return new UltimateData(Math.min(total(MAX_LEVEL), experience + Math.max(0L, amount)), taken);
    }

    public UltimateData with(int nodes) {
        return new UltimateData(experience, nodes);
    }
}
