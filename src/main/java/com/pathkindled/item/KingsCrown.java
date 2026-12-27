package com.pathkindled.item;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.Barriers;
import com.pathkindled.combat.PathkindledAttributes;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

public final class KingsCrown {
    public static final ResourceLocation ITEM = ResourceLocation.fromNamespaceAndPath("undying_crown", "undying_crown");

    public static final double WILL_BELOW = 0.25, WILL_BARRIER = 0.30;
    public static final int WILL_SECONDS = 10, WILL_REST = 120;
    private static final ResourceLocation WILL = Pathkindled.id("sovereigns_will");

    private record Gift(Holder<Attribute> attribute, String name, double amount, Operation operation) {}

    private static final List<Gift> GIFTS = List.of(
            new Gift(Attributes.ARMOR, "armor", 3.0, Operation.ADD_VALUE),
            new Gift(Attributes.ARMOR_TOUGHNESS, "toughness", 3.0, Operation.ADD_VALUE),
            new Gift(Attributes.MAX_HEALTH, "health", 0.10, Operation.ADD_MULTIPLIED_TOTAL),
            new Gift(PathkindledAttributes.MAX_RESOURCE_SHARE, "mana", 0.10, Operation.ADD_VALUE),
            new Gift(Attributes.MOVEMENT_SPEED, "speed", 0.05, Operation.ADD_MULTIPLIED_BASE),
            new Gift(PathkindledAttributes.COOLDOWN_REDUCTION, "cooldown", 0.05, Operation.ADD_VALUE));

    private KingsCrown() {}

    public static boolean is(ItemStack stack) {
        return stack.getItemHolder().is(ITEM);
    }

    public static boolean isWorn(Player player) {
        return is(player.getItemBySlot(EquipmentSlot.HEAD));
    }

    // Runs last: if the story mod already gives the crown a bonus of the same kind, ours is dropped.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onModifiers(ItemAttributeModifierEvent event) {
        if (!is(event.getItemStack())) {
            return;
        }
        event.removeIf(entry -> (entry.attribute()
                                .is(Attributes.KNOCKBACK_RESISTANCE.unwrapKey().orElseThrow())
                        || GIFTS.stream().anyMatch(gift -> entry.attribute()
                                .is(gift.attribute().unwrapKey().orElseThrow())))
                && (entry.modifier().id().getNamespace().equals(ITEM.getNamespace())
                        || event.getDefaultModifiers().modifiers().contains(entry)));
        for (Gift gift : GIFTS) {
            event.replaceModifier(
                    gift.attribute(),
                    new AttributeModifier(
                            Pathkindled.id("kings_crown/" + gift.name()), gift.amount(), gift.operation()),
                    EquipmentSlotGroup.HEAD);
        }
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player player)
                || player.level().isClientSide()
                || event.getNewDamage() <= 0.0F
                || !player.isAlive()
                || player.getHealth() >= player.getMaxHealth() * WILL_BELOW
                || !isWorn(player)) {
            return;
        }
        Map<ResourceLocation, Long> readyAt = player.getData(CharacterAttachments.WEAPON_COOLDOWNS);
        long now = player.level().getGameTime();
        if (now >= readyAt.getOrDefault(WILL, 0L)
                && Barriers.grant(player, (float) (player.getMaxHealth() * WILL_BARRIER), WILL_SECONDS * 20)) {
            readyAt.put(WILL, now + WILL_REST * 20L);
        }
    }
}
