package com.pathkindled.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.item.ArmorSet.Amount;
import com.pathkindled.item.ArmorSet.Gift;
import com.pathkindled.start.Deed;
import com.pathkindled.start.Deeds;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

// Curios keys bonuses by slot, so two equal rings both count.
public final class Accessory extends Item implements ICurioItem {
    public enum Form {
        RING,
        NECKLACE;

        public String slot() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Theme {
        WARRIOR(
                List.of(Gift.ARMOR.of(1.0), Gift.DAMAGE.of(0.02)),
                        List.of(Gift.ARMOR.of(2.0), Gift.DAMAGE.of(0.04), Gift.HEALTH.of(0.04)),
                List.of(Gift.HEALTH.of(0.04), Gift.FOOTING.of(0.05)),
                        List.of(Gift.HEALTH.of(0.08), Gift.FOOTING.of(0.10), Gift.WARD.of(3.0))),
        BARBARIAN(
                List.of(Gift.DAMAGE.of(0.03), Gift.HASTE.of(0.02)),
                List.of(Gift.DAMAGE.of(0.05), Gift.HASTE.of(0.04), Gift.FURY.of(0.06)),
                List.of(Gift.DAMAGE.of(0.02), Gift.HEALTH.of(0.03)),
                List.of(Gift.DAMAGE.of(0.04), Gift.HEALTH.of(0.06), Gift.SPEED.of(0.03))),
        ARCHER(
                List.of(Gift.SHOT.of(0.03), Gift.DRAW.of(0.03)),
                List.of(Gift.SHOT.of(0.05), Gift.DRAW.of(0.05), Gift.CRITICAL.of(0.02)),
                List.of(Gift.SHOT.of(0.02), Gift.SPEED.of(0.02)),
                List.of(Gift.SHOT.of(0.04), Gift.SPEED.of(0.04), Gift.FURY.of(0.06))),
        MAGE(
                List.of(Gift.SPELL.of(0.03), Gift.MANA.of(6.0)),
                List.of(Gift.SPELL.of(0.05), Gift.MANA.of(12.0), Gift.FLOW.of(0.05)),
                List.of(Gift.MANA.of(10.0), Gift.FLOW.of(0.04)),
                List.of(Gift.MANA.of(20.0), Gift.FLOW.of(0.08), Gift.REST.of(0.03))),
        ASSASSIN(
                List.of(Gift.CRITICAL.of(0.02), Gift.FURY.of(0.04)),
                List.of(Gift.CRITICAL.of(0.03), Gift.FURY.of(0.08), Gift.HASTE.of(0.03)),
                List.of(Gift.FURY.of(0.03), Gift.SPEED.of(0.02)),
                List.of(Gift.FURY.of(0.06), Gift.SPEED.of(0.04), Gift.DAMAGE.of(0.04))),
        HEALER(
                List.of(Gift.HEAL.of(0.04), Gift.MANA.of(5.0)),
                List.of(Gift.HEAL.of(0.07), Gift.MANA.of(12.0), Gift.SPELL.of(0.03)),
                List.of(Gift.HEAL.of(0.03), Gift.FLOW.of(0.04)),
                List.of(Gift.HEAL.of(0.06), Gift.FLOW.of(0.08), Gift.HEALTH.of(0.04))),
        SUMMONER(
                List.of(Gift.HELPERS.of(0.04), Gift.SPELL.of(0.02)),
                List.of(Gift.HELPERS.of(0.07), Gift.SPELL.of(0.04), Gift.MANA.of(10.0)),
                List.of(Gift.HELPERS.of(0.03), Gift.HEALTH.of(0.03)),
                List.of(Gift.HELPERS.of(0.06), Gift.HEALTH.of(0.06), Gift.FLOW.of(0.06)));
        private final List<Amount> ring, strongRing, necklace, strongNecklace;

        Theme(List<Amount> ring, List<Amount> strongRing, List<Amount> necklace, List<Amount> strongNecklace) {
            this.ring = ring;
            this.strongRing = strongRing;
            this.necklace = necklace;
            this.strongNecklace = strongNecklace;
        }

        public List<Amount> gives(Form form, boolean strong) {
            if (form == Form.RING) {
                return strong ? strongRing : ring;
            }
            return strong ? strongNecklace : necklace;
        }

        public CharacterClass suits() {
            return CharacterClass.valueOf(name());
        }
    }

    public final Theme theme;
    public final Form form;
    public final boolean strong;

    Accessory(Theme theme, Form form, boolean strong) {
        super(new Item.Properties().stacksTo(1).rarity(strong ? Rarity.RARE : Rarity.COMMON));
        this.theme = theme;
        this.form = form;
        this.strong = strong;
    }

    public static String id(Theme theme, Form form, boolean strong) {
        return (strong ? "strong_" : "") + theme.name().toLowerCase(Locale.ROOT) + "_" + form.slot();
    }

    public List<Amount> gives() {
        return theme.gives(form, strong);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Suits.ACCESSORY.describe(List.of(theme.suits()), tooltip);
    }

    @Override
    public Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(
            SlotContext slot, ResourceLocation id, ItemStack stack) {
        Multimap<Holder<Attribute>, AttributeModifier> out = LinkedHashMultimap.create();
        gives().forEach(amount ->
                out.put(amount.gift().attribute, new AttributeModifier(id, amount.total(), amount.gift().operation)));
        return out;
    }

    @Override
    public boolean canEquip(SlotContext slot, ItemStack stack) {
        return slot.identifier().equals(form.slot());
    }

    @Override
    public void onEquip(SlotContext slot, ItemStack before, ItemStack stack) {
        if (slot.entity() instanceof Player player) {
            Deeds.done(player, Deed.ACCESSORY_WORN);
        }
    }

    @Override
    public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
        return true;
    }

    @Override
    public ICurio.SoundInfo getEquipSound(SlotContext slot, ItemStack stack) {
        return new ICurio.SoundInfo(
                strong ? SoundEvents.ARMOR_EQUIP_GOLD.value() : SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.0F, 1.2F);
    }
}
