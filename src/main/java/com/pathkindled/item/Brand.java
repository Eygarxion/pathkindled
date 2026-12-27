package com.pathkindled.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.combat.WeaponFamily;
import com.pathkindled.kit.Flavor;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public record Brand(Kind kind, boolean great, String boss) {
    public enum Kind implements StringRepresentable {
        EMBER(Flavor.FIRE, 0xFF8A3C),
        SOUL(Flavor.SPIRIT, 0x74E0C0),
        VENOM(Flavor.HUNT, 0x9CDC60),
        STAR(Flavor.STORM, 0xB09CFF);

        public final Flavor flavor;
        public final int color;

        Kind(Flavor flavor, int color) {
            this.flavor = flavor;
            this.color = color;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final Codec<Brand> CODEC = RecordCodecBuilder.create(brand -> brand.group(
                    StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(Brand::kind),
                    Codec.BOOL.optionalFieldOf("great", false).forGetter(Brand::great),
                    Codec.STRING.optionalFieldOf("boss", "").forGetter(Brand::boss))
            .apply(brand, Brand::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Brand> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(
                    index -> Kind.values()[Math.floorMod(index, Kind.values().length)], Kind::ordinal),
            Brand::kind,
            ByteBufCodecs.BOOL,
            Brand::great,
            ByteBufCodecs.STRING_UTF8,
            Brand::boss,
            Brand::new);

    private static final DeferredRegister<DataComponentType<?>> TYPES =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Pathkindled.MOD_ID);
    public static final Supplier<DataComponentType<Brand>> TYPE =
            TYPES.register("brand", () -> DataComponentType.<Brand>builder()
                    .persistent(CODEC)
                    .networkSynchronized(STREAM_CODEC)
                    .build());

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }

    public static Brand of(ItemStack stack) {
        return stack.get(TYPE.get());
    }

    public static Brand inHand(Player player) {
        return of(player.getMainHandItem());
    }

    public ItemStack put(ItemStack weapon) {
        weapon.set(TYPE.get(), this);
        if (!boss.isEmpty()) {
            weapon.set(
                    DataComponents.ITEM_NAME,
                    Component.translatable(
                            "brand.pathkindled.of." + boss, weapon.getItem().getName(weapon)));
        }
        weapon.set(DataComponents.RARITY, great ? Rarity.EPIC : Rarity.RARE);
        return weapon;
    }

    public static ItemStack weaponFor(CharacterClass who, Tiers tier, RandomSource random) {
        List<WeaponFamily> families = Stream.of(WeaponFamily.values())
                .filter(family ->
                        family != WeaponFamily.SHIELD && family.suits().contains(who))
                .toList();
        return new ItemStack(PathkindledItems.weapon(families.get(random.nextInt(families.size())), tier));
    }
}
