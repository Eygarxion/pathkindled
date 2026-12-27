package com.pathkindled.client.weapon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.motion.MotionPlayer;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.combat.WarBowItem;
import com.pathkindled.combat.WarCrossbowItem;
import com.pathkindled.combat.WeaponFamily;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class HandPlacement {
    private static final float BOW_SHAFT = 2.7F, BOLT_SHAFT = 2.3F;

    private static final int SWAP = 8;

    private static float aim, aimBefore, load, loadBefore;
    private static Item held = Items.AIR;
    private static int slot, swap;

    private HandPlacement() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        aimBefore = aim;
        loadBefore = load;
        if (player == null) {
            aim = load = 0.0F;
            return;
        }
        ItemStack stack = player.getMainHandItem();
        int selected = player.getInventory().selected;
        if (!stack.is(held) || slot != selected || player.isHandsBusy()) {
            comesUp();
        } else {
            swap = Math.max(0, swap - 1);
        }
        held = stack.getItem();
        slot = selected;
        boolean uses = player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND;
        boolean ability = WeaponMoments.abilityDraw(player) >= 0.0F;
        boolean bow = stack.getItem() instanceof WarBowItem || ability,
                crossbow = stack.getItem() instanceof WarCrossbowItem && !ability;
        boolean aims = ability
                || bow && uses
                || crossbow && !uses && CrossbowItem.isCharged(stack)
                || (bow || crossbow) && WeaponMoments.justLoosed(player, stack);
        aim = Mth.approach(aim, aims ? 1.0F : 0.0F, aims ? 0.30F : 0.16F);
        load = Mth.approach(load, crossbow && uses ? 1.0F : 0.0F, 0.2F);
    }

    public static void comesUp() {
        swap = SWAP;
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        ItemStack stack = event.getItemStack();
        MotionPlayer playing = AbilityAnimations.playing(player);
        boolean called = playing != null && playing.wantsBow(), bow = stack.getItem() instanceof WarBowItem || called;
        if (!bow && !(stack.getItem() instanceof WarCrossbowItem)) {
            return;
        }
        event.setCanceled(true);
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        try {
            place(pose, player, stack, bow, right ? 1.0F : -1.0F, event);
            if (called) {
                SpiritBow.draw(pose, event.getMultiBufferSource(), player, playing);
                return;
            }
            minecraft.gameRenderer.itemInHandRenderer.renderItem(
                    player,
                    stack,
                    right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                    !right,
                    pose,
                    event.getMultiBufferSource(),
                    event.getPackedLight());
        } finally {
            pose.popPose();
        }
    }

    private static float smooth(float share) {
        return share * share * (3.0F - 2.0F * share);
    }

    private static void place(
            PoseStack pose, LocalPlayer player, ItemStack stack, boolean bow, float side, RenderHandEvent event) {
        float partial = event.getPartialTick(), swing = event.getSwingProgress(), age = player.tickCount + partial;
        float aiming = smooth(Mth.lerp(partial, aimBefore, aim)),
                loading = smooth(Mth.lerp(partial, loadBefore, load)),
                resting = Math.max(0.0F, 1.0F - aiming - loading);
        float kick = WeaponMoments.kick(player, stack, partial);
        boolean strong = !(stack.getItem() instanceof PathkindledWeapon one)
                || one.family() == WeaponFamily.LONG_BOW
                || one.family() == WeaponFamily.HEAVY_CROSSBOW;
        float root = Mth.sqrt(swing), wide = Mth.sin(root * Mth.PI);
        pose.translate(
                side * wide * -0.4F * resting,
                Mth.sin(root * Mth.TWO_PI) * 0.2F * resting,
                Mth.sin(swing * Mth.PI) * -0.2F * resting);
        float x, y, z, pitch, yaw, roll;
        if (bow) {
            float drawn = Math.max(0.0F, WeaponMoments.abilityDraw(player)),
                    shiver = drawn >= 0.98F ? Mth.sin(age * 1.3F) * 0.0022F : 0.0F;
            if (player.isUsingItem() && stack.getItem() instanceof WarBowItem weapon) {
                int ticks = player.getTicksUsingItem();
                drawn = Mth.lerp(partial, weapon.drawn(player, Math.max(0, ticks - 1)), weapon.drawn(player, ticks));
                shiver = drawn >= 1.0F ? Mth.sin(age * 1.3F) * 0.0022F : 0.0F;
            }
            boolean flat = WeaponMoments.holdsBreath(player);
            x = Mth.lerp(aiming, 0.60F, 0.27F);
            y = Mth.lerp(aiming, strong ? -0.40F : -0.36F, -0.23F) + shiver;
            z = Mth.lerp(aiming, -0.72F, -0.62F - 0.12F * drawn - 0.05F * kick);
            pitch = Mth.lerp(aiming, 4.0F, 0.0F) + kick * 1.5F;
            yaw = Mth.lerp(aiming, 6.0F, 0.0F);
            roll = Mth.lerp(aiming, -4.0F, flat ? 82.0F : -13.0F) + kick * 7.0F;
        } else {
            float turning = player.isUsingItem()
                    ? Mth.sin((player.getTicksUsingItem() + partial) * (strong ? 0.75F : 1.1F)) * loading
                    : 0.0F;
            x = 0.62F * resting + 0.30F * aiming + 0.36F * loading;
            y = -0.44F * resting - 0.27F * aiming - 0.40F * loading + turning * 0.006F;
            z = -0.74F * resting + (-0.66F + 0.09F * kick) * aiming - 0.74F * loading;
            pitch = 2.0F * resting + kick * 6.0F * aiming - 34.0F * loading + turning * 1.2F;
            yaw = 8.0F * resting + 14.0F * loading;
            roll = -3.0F * resting + 10.0F * loading + turning * (strong ? 1.6F : 2.4F);
        }
        pose.translate(side * x, y - (swap > 0 ? 0.6F * event.getEquipProgress() : 0.0F), z);
        pose.mulPose(Axis.YP.rotationDegrees(side * (45.0F + Mth.sin(swing * swing * Mth.PI) * -20.0F) * resting));
        pose.mulPose(Axis.ZP.rotationDegrees(side * wide * -20.0F * resting));
        pose.mulPose(Axis.XP.rotationDegrees(wide * -80.0F * resting));
        pose.mulPose(Axis.YP.rotationDegrees(side * -45.0F * resting));
        pose.mulPose(Axis.YP.rotationDegrees(side * yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.ZP.rotationDegrees(side * roll));
        float scale = scale(bow, strong);
        pose.translate(0.0F, -(bow ? BOW_SHAFT : BOLT_SHAFT) * scale / 16.0F, 0.0F);
        pose.scale(scale, scale, scale);
    }

    private static float scale(boolean bow, boolean strong) {
        if (bow) {
            return strong ? 0.50F : 0.56F;
        }
        return strong ? 0.54F : 0.58F;
    }
}
