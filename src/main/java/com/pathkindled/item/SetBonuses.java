package com.pathkindled.item;

import com.pathkindled.Pathkindled;
import com.pathkindled.item.ArmorSet.Amount;
import com.pathkindled.item.ArmorSet.Gift;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.KitAttributes;
import com.pathkindled.kit.Passive;
import com.pathkindled.kit.Passive.Kind;
import com.pathkindled.kit.Passive.Trigger;
import com.pathkindled.kit.SetKit;
import com.pathkindled.start.Deed;
import com.pathkindled.start.Deeds;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class SetBonuses {
    public static final int SMALL = 2, FULL = 4;
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final Map<ArmorSet, Amount> TWO = new EnumMap<>(ArmorSet.class);

    public static Supplier<Player> wearer = () -> null;

    private SetBonuses() {}

    public static void register() {
        two(ArmorSet.NIGHTSTALKER, Gift.SPEED, 0.03);
        two(ArmorSet.SHADOWWEAVE, Gift.CRITICAL, 0.03);
        two(ArmorSet.ECLIPSE, Gift.FURY, 0.12);
        two(ArmorSet.VANGUARD, Gift.HEALTH, 0.03);
        two(ArmorSet.BULWARK, Gift.FOOTING, 0.15);
        two(ArmorSet.AEGIS, Gift.HEALTH, 0.06);
        two(ArmorSet.WILDHIDE, Gift.HASTE, 0.03);
        two(ArmorSet.BONEBREAKER, Gift.DAMAGE, 0.04);
        two(ArmorSet.BLOODFORGED, Gift.DAMAGE, 0.06);
        two(ArmorSet.TRAILWARDEN, Gift.SPEED, 0.03);
        two(ArmorSet.FALCONER, Gift.CRITICAL, 0.03);
        two(ArmorSet.GALEWING, Gift.SHOT, 0.06);
        two(ArmorSet.APPRENTICE, Gift.MANA, 15.0);
        two(ArmorSet.RUNEWEAVER, Gift.SPELL, 0.04);
        two(ArmorSet.ARCHMAGE, Gift.SPELL, 0.07);
        two(ArmorSet.ACOLYTE, Gift.HEAL, 0.04);
        two(ArmorSet.LIGHTBEARER, Gift.FLOW, 0.06);
        two(ArmorSet.SERAPH, Gift.HEAL, 0.08);
        two(ArmorSet.SPIRITCALLER, Gift.SPELL, 0.03);
        two(ArmorSet.GRAVEKEEPER, Gift.HEALTH, 0.04);
        two(ArmorSet.LICHLORD, Gift.SPELL, 0.07);

        four(ArmorSet.NIGHTSTALKER, Trigger.KILL).buff(KitAttributes.MOVEMENT_SPEED, 0.15, 3);
        four(ArmorSet.SHADOWWEAVE, Trigger.BASIC).behind().then(Kind.DAMAGE, 0.10);
        four(ArmorSet.ECLIPSE, Trigger.ANY_HIT).targetBelow(0.35).then(Kind.DAMAGE, 0.15);
        four(ArmorSet.VANGUARD, Trigger.HURT).cooldown(12).then(Kind.BARRIER, 0.06, 4);
        four(ArmorSet.BULWARK, Trigger.HURT).selfBelow(0.50).then(Kind.LESS, 0.10);
        four(ArmorSet.AEGIS, Trigger.HURT).selfBelow(0.40).cooldown(30).then(Kind.BARRIER, 0.18, 6);
        four(ArmorSet.WILDHIDE, Trigger.KILL).cooldown(2).then(Kind.MEND, 0.04);
        four(ArmorSet.BONEBREAKER, Trigger.BASIC).every(4).then(Kind.SUNDER, 0.18, 4);
        four(ArmorSet.BLOODFORGED, Trigger.ANY_HIT).selfBelow(0.50).then(Kind.DAMAGE, 0.15);
        four(ArmorSet.TRAILWARDEN, Trigger.BASIC).farther(10).then(Kind.DAMAGE, 0.08);
        four(ArmorSet.FALCONER, Trigger.BASIC).critical().cooldown(1).then(Kind.MANA, 4);
        four(ArmorSet.GALEWING, Trigger.CAST)
                .buff(KitAttributes.MOVEMENT_SPEED, 0.15, 4)
                .buff(KitAttributes.ATTACK_SPEED, 0.12, 4);
        four(ArmorSet.APPRENTICE, Trigger.CAST).then(Kind.MANA, 4);
        four(ArmorSet.RUNEWEAVER, Trigger.CAST).cooldown(6).then(Kind.BARRIER, 0.06, 5);
        four(ArmorSet.ARCHMAGE, Trigger.ABILITY).then(Kind.DAMAGE, 0.12);
        four(ArmorSet.ACOLYTE, Trigger.HEAL).cooldown(2).then(Kind.MANA, 4);
        four(ArmorSet.LIGHTBEARER, Trigger.HEAL).then(Kind.GUARD, 0.08, 4);
        four(ArmorSet.SERAPH, Trigger.HURT).selfBelow(0.30).cooldown(60).then(Kind.MEND, 0.20);
        four(ArmorSet.SPIRITCALLER, Trigger.KILL).cooldown(1).then(Kind.MANA, 8);
        four(ArmorSet.GRAVEKEEPER, Trigger.BASIC)
                .every(3)
                .then(Kind.DECAY, 0.15, 4)
                .of(Flavor.BONE);
        four(ArmorSet.LICHLORD, Trigger.ABILITY).then(Kind.WEAKEN, 0.12, 4);
        RelicPowers.register();
        SetKit.register((player, id) -> {
            Boolean relic = RelicPowers.wears(player, id);
            return relic == null ? wearsAll(player, id) : relic;
        });
    }

    private static void two(ArmorSet set, Gift gift, double amount) {
        TWO.put(set, gift.of(amount));
    }

    private static Passive four(ArmorSet set, Trigger trigger) {
        return SetKit.passive(set.id, trigger);
    }

    public static int worn(Player player, ArmorSet set) {
        int count = 0;
        for (EquipmentSlot slot : SLOTS) {
            count += player.getItemBySlot(slot).getItem() instanceof SetArmorItem piece && piece.set() == set ? 1 : 0;
        }
        return count == FULL - 1 && KingsCrown.isWorn(player) ? FULL : count;
    }

    private static boolean wearsAll(Player player, String set) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SetArmorItem piece
                && piece.set().id.equals(set)
                && worn(player, piece.set()) >= FULL;
    }

    public static Amount two(ArmorSet set) {
        return TWO.get(set);
    }

    public static void refresh(Player player) {
        for (ArmorSet set : ArmorSet.values()) {
            Amount amount = TWO.get(set);
            AttributeInstance attribute = player.getAttribute(amount.gift().attribute);
            var id = Pathkindled.id("set/" + set.id);
            int pieces = worn(player, set);
            boolean has = attribute.hasModifier(id), should = pieces >= SMALL;
            if (pieces >= FULL) {
                Deeds.done(player, Deed.FULL_SET_WORN);
            }
            if (should && !has) {
                attribute.addTransientModifier(new AttributeModifier(id, amount.total(), amount.gift().operation));
            } else if (!should && has) {
                attribute.removeModifier(id);
                if (amount.gift() == Gift.HEALTH && player.getHealth() > player.getMaxHealth()) {
                    player.setHealth(player.getMaxHealth());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onEquipment(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            refresh(player);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide() && event.getEntity().tickCount % 20 == 1) {
            refresh(event.getEntity());
        }
    }

    static void describe(ArmorSet set, List<Component> tooltip) {
        Player player = wearer.get();
        int worn = player == null ? 0 : worn(player, set);
        tooltip.add(Component.translatable(
                        "tooltip.pathkindled.set.header", Component.translatable("set.pathkindled." + set.id), worn)
                .withStyle(ChatFormatting.GOLD));
        Amount two = TWO.get(set);
        tooltip.add(Component.translatable(
                        "tooltip.pathkindled.set.two",
                        two.gift()
                                .attribute
                                .value()
                                .toComponent(
                                        new AttributeModifier(
                                                Pathkindled.id("shown"), two.total(), two.gift().operation),
                                        TooltipFlag.NORMAL))
                .withStyle(worn >= SMALL ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable(
                        "tooltip.pathkindled.set.four",
                        Component.translatable(
                                "set.pathkindled." + set.id + ".four", Paragraph.arguments(numbers(set))))
                .withStyle(worn >= FULL ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
    }

    public static List<String> numbers(ArmorSet set) {
        return numbers(SetKit.kit().passives().get(set.id));
    }

    static List<String> numbers(Passive passive) {
        List<String> numbers = new ArrayList<>();
        for (Passive.Effect effect : passive.effects()) {
            boolean plain = effect.kind() == Kind.MANA || effect.kind() == Kind.POISON;
            numbers.add(plain ? number(effect.amount()) : number(effect.amount() * 100.0) + "%");
            if (effect.seconds() > 0.0
                    && (numbers.size() < 2 || passive.effects().size() == 1)) {
                numbers.add(number(effect.seconds()));
            }
        }
        passive.conditions().stream()
                .map(Passive.Condition::number)
                .filter(threshold -> !threshold.isNaN())
                .forEach(threshold ->
                        numbers.add(threshold < 1.0 ? number(threshold * 100.0) + "%" : number(threshold)));
        if (passive.every() > 1) {
            numbers.add(number(passive.every()));
        }
        if (passive.cooldownTicks() > 0) {
            numbers.add(number(passive.cooldownTicks() / 20.0));
        }
        return numbers;
    }

    static String number(double value) {
        return ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(Math.round(value * 100.0) / 100.0);
    }
}
