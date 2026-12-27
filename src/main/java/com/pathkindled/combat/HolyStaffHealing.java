package com.pathkindled.combat;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.Vfx;
import com.pathkindled.resource.Resources;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class HolyStaffHealing {
    public static final int TICKS = 50;
    public static final double RANGE = 16.0;
    private static final double LEASH = 19.0;
    public static final float MANA = 20.0F;
    public static final double SHARE = 2.0;
    public static final int COOLDOWN = 60;

    private HolyStaffHealing() {}

    static int ticks(ItemStack stack) {
        return isDawn(stack) ? 30 : TICKS;
    }

    private static boolean isDawn(ItemStack stack) {
        return stack.getItem() instanceof PathkindledWeapon weapon && weapon.ultimate() != null;
    }

    private static WeaponAbility ability(ItemStack stack) {
        return ((PathkindledWeapon) stack.getItem()).ability();
    }

    private static Player choose(Player healer) {
        return healer.isShiftKeyDown()
                ? healer
                : (Player) Targeting.inSight(healer, (float) RANGE, Healing::canReceive)
                        .orElse(null);
    }

    private static boolean pays(Player healer) {
        return Resources.maximum(healer) > 0.0F;
    }

    static InteractionResultHolder<ItemStack> begin(Level level, Player healer, InteractionHand hand) {
        ItemStack stack = healer.getItemInHand(hand);
        Player target = choose(healer);
        if (target == null && isDawn(stack)) {
            target = healer;
        }
        if (target == null || !level.isClientSide() && !WeaponAbilities.isReady(healer, ability(stack))) {
            say(healer, target == null ? "heal.no_target" : null);
            return InteractionResultHolder.fail(stack);
        }
        // same checks as on the server, or the client keeps holding the staff for nothing
        if (target.getHealth() >= target.getMaxHealth() && !isDawn(stack)) {
            say(healer, "heal.full");
            return InteractionResultHolder.fail(stack);
        }
        if (pays(healer)
                && !(level.isClientSide()
                        ? WeaponReadiness.clientMana.getAsDouble() >= MANA
                        : Resources.canAfford(healer, MANA))) {
            say(healer, "no_mana");
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide()) {
            healer.getData(CharacterAttachments.KIT).healing = target;
            Vfx.animate(healer, "mending_light");
            Player chosen = target;
            int ticks = ticks(stack);
            Fx.by(healer, () -> Fx.MENDING_LIGHT.between((ServerLevel) level, healer, chosen, 1.0, ticks + 4, ticks));
        }
        healer.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    private static boolean holds(Player healer, Player target) {
        return target != null
                && !target.isRemoved()
                && Healing.canReceive(target)
                && target.level() == healer.level()
                && target.distanceToSqr(healer) <= LEASH * LEASH
                && !Controls.isStunned(healer)
                && (target == healer
                        || Targeting.isVisible(healer, healer.getEyePosition(), target.getEyePosition())
                        || Targeting.isVisible(
                                healer,
                                healer.getEyePosition(),
                                target.position().add(0.0, 0.8, 0.0)));
    }

    static void keep(Player healer, int left) {
        Player target = healer.getData(CharacterAttachments.KIT).healing;
        if (!holds(healer, target)) {
            say(healer, "heal.lost");
            cancel(healer);
            healer.stopUsingItem();
        }
    }

    static void cancel(Player healer) {
        var state = healer.getData(CharacterAttachments.KIT);
        if (state.healing != null) {
            state.healing = null;
            Vfx.animate(healer, "stop_mending_light");
        }
    }

    static void finish(Player healer, ItemStack stack) {
        Player target = healer.getData(CharacterAttachments.KIT).healing;
        boolean good = holds(healer, target) && (!pays(healer) || Resources.canAfford(healer, MANA));
        cancel(healer);
        if (!good) {
            say(healer, "heal.lost");
            return;
        }
        if (isDawn(stack)) {
            UltimateArts.dawn(healer, target, stack);
        } else if (Healing.heal(healer, target, SHARE) <= 0.0F) {
            say(healer, "heal.full");
            return;
        }
        if (pays(healer)) {
            Resources.consume(healer, MANA);
        }
        WeaponAbilities.start(
                healer,
                ability(stack),
                isDawn(stack) ? ability(stack).baseParameters(healer, stack).cooldownTicks : COOLDOWN);
        stack.hurtAndBreak(1, healer, LivingEntity.getSlotForHand(healer.getUsedItemHand()));
        if (!isDawn(stack)) {
            Fx.by(healer, () -> Fx.MENDED.on((ServerLevel) healer.level(), target, 1.0, 26));
        }
    }

    static void watch(Player healer) {
        healer.getExistingData(CharacterAttachments.KIT)
                .filter(state -> state.healing != null)
                .ifPresent(state -> {
                    if (!healer.isUsingItem() || !(healer.getUseItem().getItem() instanceof CastingItem)) {
                        cancel(healer);
                    }
                });
    }

    private static void say(Player healer, String what) {
        if (what != null && !healer.level().isClientSide()) {
            healer.displayClientMessage(Component.translatable("message.pathkindled." + what), true);
        }
    }
}
