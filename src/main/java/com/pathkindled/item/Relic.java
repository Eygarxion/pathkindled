package com.pathkindled.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.pathkindled.item.ArmorSet.Amount;
import com.pathkindled.item.ArmorSet.Gift;
import com.pathkindled.start.Deed;
import com.pathkindled.start.Deeds;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class Relic extends Item implements ICurioItem {
    public enum Kind {
        EMBERFORGED_BRACERS(
                "forgemaster", "bracelet", 0xFF8A3C, Gift.DAMAGE.of(0.05), Gift.SHOT.of(0.05), Gift.ARMOR.of(2.0)),
        IRONMAWS_COLLAR("ironmaw", "necklace", 0xD8B27A, Gift.HASTE.of(0.05), Gift.DRAW.of(0.05), Gift.HEALTH.of(0.05)),
        WARLORDS_MANTLE(
                "iron_warlord", "back", 0xE0583C, Gift.ARMOR.of(4.0), Gift.HEALTH.of(0.08), Gift.FOOTING.of(0.15)),
        CRACKED_HAND_BELL(
                "bellkeeper", "bracelet", 0x9FD8A0, Gift.REST.of(0.05), Gift.HEALTH.of(0.05), Gift.WARD.of(4.0)),
        RING_OF_THE_DEVOURED(
                "soul_devourer", "ring", 0x74E0C0, Gift.DAMAGE.of(0.04), Gift.SHOT.of(0.04), Gift.SPELL.of(0.04)),
        SHROUD_OF_THE_UNDYING(
                "undying_lord", "back", 0xB8F0C8, Gift.HEALTH.of(0.12), Gift.HEAL.of(0.06), Gift.WARD.of(5.0)),
        THORNMOTHERS_BAND(
                "thornmother", "bracelet", 0x8CC850, Gift.HEALTH.of(0.06), Gift.ARMOR.of(1.0), Gift.HEAL.of(0.05)),
        PREDATORS_FANG(
                "ancient_predator",
                "necklace",
                0xE8D8B0,
                Gift.CRITICAL.of(0.04),
                Gift.FURY.of(0.10),
                Gift.SPEED.of(0.04)),
        CROWN_OF_LIVING_WOOD(
                "wild_sovereign", "head", 0x9CDC60, Gift.HEALTH.of(0.10), Gift.HELPERS.of(0.10), Gift.HEAL.of(0.08)),
        PRISM_CORE(
                "arcane_construct", "bracelet", 0xA88CFF, Gift.SPELL.of(0.06), Gift.MANA.of(20.0), Gift.FLOW.of(0.08)),
        RIFTGLASS_RING("riftwalker", "ring", 0xC070FF, Gift.SPEED.of(0.05), Gift.REST.of(0.04), Gift.CRITICAL.of(0.03)),
        CLOAK_OF_FALLING_STARS(
                "astral_lord",
                "back",
                0x8CB8FF,
                Gift.DAMAGE.of(0.08),
                Gift.SHOT.of(0.08),
                Gift.SPELL.of(0.08),
                Gift.REST.of(0.05)),
        IMPERIAL_SIGNET(
                "vaelthar",
                "ring",
                0xFFD060,
                Gift.DAMAGE.of(0.06),
                Gift.SHOT.of(0.06),
                Gift.SPELL.of(0.06),
                Gift.HEAL.of(0.06),
                Gift.HEALTH.of(0.06));

        public final String boss;
        public final String slot;
        public final int color;
        public final List<Amount> gifts;

        Kind(String boss, String slot, int color, Amount... gifts) {
            this.boss = boss;
            this.slot = slot;
            this.color = color;
            this.gifts = List.of(gifts);
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public boolean great() {
            return switch (this) {
                case WARLORDS_MANTLE,
                        SHROUD_OF_THE_UNDYING,
                        CROWN_OF_LIVING_WOOD,
                        CLOAK_OF_FALLING_STARS,
                        IMPERIAL_SIGNET -> true;
                default -> false;
            };
        }

        public boolean seen() {
            return great() && !slot.equals("ring");
        }

        static Kind named(String id) {
            for (Kind kind : values()) {
                if (kind.id().equals(id)) {
                    return kind;
                }
            }
            return null;
        }
    }

    public final Kind kind;

    Relic(Kind kind) {
        super(new Item.Properties().stacksTo(1).fireResistant().rarity(kind.great() ? Rarity.EPIC : Rarity.RARE));
        this.kind = kind;
    }

    public static boolean isWorn(LivingEntity wearer, Kind kind) {
        return CuriosApi.getCuriosInventory(wearer)
                .map(worn -> worn.isEquipped(PathkindledItems.RELICS.get(kind).get()))
                .orElse(false);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(
                        "tooltip.pathkindled.relic", Component.translatable("entity.undying_crown." + kind.boss))
                .withColor(kind.color));
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("relic.pathkindled." + kind.id() + ".power")
                .withStyle(ChatFormatting.GOLD));
        tooltip.addAll(Paragraph.of(Component.translatable(
                "relic.pathkindled." + kind.id() + ".text", Paragraph.arguments(RelicPowers.numbers(kind)))));
    }

    @Override
    public Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(
            SlotContext slot, ResourceLocation id, ItemStack stack) {
        Multimap<Holder<Attribute>, AttributeModifier> out = LinkedHashMultimap.create();
        kind.gifts.forEach(amount ->
                out.put(amount.gift().attribute, new AttributeModifier(id, amount.total(), amount.gift().operation)));
        return out;
    }

    @Override
    public boolean canEquip(SlotContext slot, ItemStack stack) {
        return slot.identifier().equals(kind.slot);
    }

    @Override
    public void onEquip(SlotContext slot, ItemStack before, ItemStack stack) {
        if (slot.entity() instanceof Player player) {
            Deeds.done(player, Deed.RELIC_WORN);
        }
    }

    @Override
    public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
        return true;
    }

    @Override
    public ICurio.SoundInfo getEquipSound(SlotContext slot, ItemStack stack) {
        return new ICurio.SoundInfo(
                kind.great() ? SoundEvents.ARMOR_EQUIP_NETHERITE.value() : SoundEvents.ARMOR_EQUIP_GOLD.value(),
                1.0F,
                0.9F);
    }
}
