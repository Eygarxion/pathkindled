package com.pathkindled.client.weapon;

import com.pathkindled.Pathkindled;
import com.pathkindled.combat.CastingItem;
import com.pathkindled.combat.Ranged;
import com.pathkindled.combat.SwordRiposte;
import com.pathkindled.combat.WarBowItem;
import com.pathkindled.combat.WarCrossbowItem;
import com.pathkindled.combat.WeaponFamily;
import com.pathkindled.item.PathkindledItems;
import com.pathkindled.item.SetBonuses;
import com.pathkindled.network.BasicCastPayload;
import com.pathkindled.network.WeaponSpecialPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class WeaponClient {
    private static int nextBolt;

    private WeaponClient() {}

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        SetBonuses.wearer = () -> Minecraft.getInstance().player;
        event.enqueueWork(() -> PathkindledItems.weapons().forEach(weapon -> {
            Item item = (Item) weapon;
            if (weapon instanceof WarBowItem bow) {
                ItemProperties.register(
                        item,
                        Pathkindled.id("pull"),
                        (stack, level, holder, seed) -> holder == null
                                ? 0.0F
                                : holder.getUseItem() == stack
                                        ? bow.drawn(
                                                holder,
                                                stack.getUseDuration(holder) - holder.getUseItemRemainingTicks())
                                        : holder.getMainHandItem() == stack
                                                ? Math.max(0.0F, WeaponMoments.abilityDraw(holder))
                                                : 0.0F);
                ItemProperties.register(
                        item,
                        Pathkindled.id("pulling"),
                        (stack, level, holder, seed) -> holder != null
                                        && (holder.isUsingItem() && holder.getUseItem() == stack
                                                || holder.getMainHandItem() == stack
                                                        && WeaponMoments.abilityDraw(holder) > 0.02F)
                                ? 1.0F
                                : 0.0F);
                released(item);
            } else if (weapon instanceof WarCrossbowItem crossbow) {
                ItemProperties.register(
                        item,
                        Pathkindled.id("pull"),
                        (stack, level, holder, seed) -> holder == null || holder.getUseItem() != stack
                                ? 0.0F
                                : Math.min(
                                        1.0F,
                                        (stack.getUseDuration(holder) - holder.getUseItemRemainingTicks())
                                                / crossbow.loading(stack, holder)));
                ItemProperties.register(
                        item,
                        Pathkindled.id("loaded"),
                        (stack, level, holder, seed) -> CrossbowItem.isCharged(stack) ? 1.0F : 0.0F);
                pulling(item);
                released(item);
            } else if (weapon.family().style() == WeaponFamily.Style.CASTING) {
                ItemProperties.register(
                        item,
                        Pathkindled.id("casting"),
                        (stack, level, holder, seed) ->
                                WeaponMoments.justCast(holder, stack) || holder != null && holder.getUseItem() == stack
                                        ? 1.0F
                                        : 0.0F);
            } else if (weapon.family() == WeaponFamily.SHIELD) {
                ItemProperties.register(
                        item,
                        Pathkindled.id("blocking"),
                        (stack, level, holder, seed) ->
                                holder != null && holder.isUsingItem() && holder.getUseItem() == stack ? 1.0F : 0.0F);
            }
        }));
    }

    private static void pulling(Item item) {
        ItemProperties.register(
                item,
                Pathkindled.id("pulling"),
                (stack, level, holder, seed) ->
                        holder != null && holder.isUsingItem() && holder.getUseItem() == stack ? 1.0F : 0.0F);
    }

    private static void released(Item item) {
        ItemProperties.register(
                item,
                Pathkindled.id("released"),
                (stack, level, holder, seed) -> WeaponMoments.justLoosed(holder, stack) ? 1.0F : 0.0F);
    }

    private static boolean casts(Minecraft minecraft) {
        return minecraft.player != null && minecraft.player.getMainHandItem().getItem() instanceof CastingItem;
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!event.isAttack() || minecraft.player == null) {
            return;
        }
        if (casts(minecraft)) {
            event.setCanceled(true);
            event.setSwingHand(false);
            ask(minecraft);
        } else if (!(minecraft.hitResult instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK)
                && Ranged.canUseSpecial(minecraft.player)) {
            event.setCanceled(true);
            event.setSwingHand(false);
            PacketDistributor.sendToServer(new WeaponSpecialPayload(false));
        }
    }

    // The game drops left clicks while a shield is raised.
    @SubscribeEvent
    public static void onTickStart(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null || !SwordRiposte.isBehindShield(minecraft.player)) {
            return;
        }
        boolean clicked = false;
        while (minecraft.options.keyAttack.consumeClick()) {
            clicked = true;
        }
        if (clicked) {
            PacketDistributor.sendToServer(new WeaponSpecialPayload(false));
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (casts(minecraft) && minecraft.screen == null && minecraft.options.keyAttack.isDown()) {
            ask(minecraft);
        }
    }

    private static void ask(Minecraft minecraft) {
        int now = minecraft.player.tickCount;
        if (minecraft.player.isUsingItem() || now < nextBolt && nextBolt - now < 200) {
            return;
        }
        nextBolt = now + CastingItem.pace(minecraft.player);
        PacketDistributor.sendToServer(new BasicCastPayload());
    }
}
