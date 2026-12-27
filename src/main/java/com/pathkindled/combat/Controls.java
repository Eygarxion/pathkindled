package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.kit.KitEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public final class Controls {
    public static final int FORGET_TICKS = 200;
    private static final ResourceLocation SLOW = Pathkindled.id("control_slow"), HOLD = Pathkindled.id("control_hold");

    public static final class State {
        int slowUntil;
        double slow;
        int rootUntil;
        int stunUntil;
        int hardControls;
        int lastHardEnd;
        Player holder;
        boolean held;
    }

    private Controls() {}

    private static State state(LivingEntity target) {
        return target.getData(CharacterAttachments.CONTROLS);
    }

    public static void slow(LivingEntity target, double share, int ticks) {
        if (!target.isAlive() || share <= 0.0 || ticks <= 0) {
            return;
        }
        State state = state(target);
        double wanted = Math.min(0.9, target.getType().is(Tags.EntityTypes.BOSSES) ? share / 2.0 : share);
        boolean running = target.tickCount < state.slowUntil;
        if (running && wanted < state.slow) {
            return;
        }
        state.slowUntil = running && wanted == state.slow
                ? Math.max(state.slowUntil, target.tickCount + ticks)
                : target.tickCount + ticks;
        state.slow = wanted;
        Modifiers.set(target, Attributes.MOVEMENT_SPEED, SLOW, -wanted);
    }

    public static int root(LivingEntity target, int ticks, Player by) {
        return heldBy(target, root(target, ticks), by);
    }

    public static int stun(LivingEntity target, int ticks, Player by) {
        return heldBy(target, stun(target, ticks), by);
    }

    private static int heldBy(LivingEntity target, int ticks, Player by) {
        if (ticks > 0) {
            state(target).holder = by;
        }
        return ticks;
    }

    public static int root(LivingEntity target, int ticks) {
        int held = hardControl(target, ticks);
        if (held > 0) {
            state(target).rootUntil = Math.max(state(target).rootUntil, target.tickCount + held);
        }
        return held;
    }

    public static int stun(LivingEntity target, int ticks) {
        int held = hardControl(target, ticks);
        if (held > 0) {
            state(target).stunUntil = Math.max(state(target).stunUntil, target.tickCount + held);
            if (target instanceof Player player) {
                Casts.cancel(player);
            }
        }
        return held;
    }

    private static int hardControl(LivingEntity target, int ticks) {
        if (!target.isAlive() || target.getType().is(Tags.EntityTypes.BOSSES)) {
            return 0;
        }
        State state = state(target);
        if (target.tickCount - state.lastHardEnd >= FORGET_TICKS) {
            state.hardControls = 0;
        }
        int held = state.hardControls >= 3 ? 0 : ticks >> state.hardControls;
        if (held <= 0) {
            return 0;
        }
        state.hardControls++;
        state.lastHardEnd = Math.max(state.lastHardEnd, target.tickCount + held);
        state.held = true;
        state.holder = null;
        Modifiers.set(target, Attributes.MOVEMENT_SPEED, HOLD, -1.0);
        Modifiers.set(target, Attributes.JUMP_STRENGTH, HOLD, -1.0);
        return held;
    }

    public static boolean isStunned(LivingEntity target) {
        return target.getExistingData(CharacterAttachments.CONTROLS)
                .filter(state -> target.tickCount < state.stunUntil)
                .isPresent();
    }

    public static boolean isRooted(LivingEntity target) {
        return target.getExistingData(CharacterAttachments.CONTROLS)
                .filter(state -> target.tickCount < state.rootUntil)
                .isPresent();
    }

    public static boolean isSlowed(LivingEntity target) {
        return target.getExistingData(CharacterAttachments.CONTROLS)
                .filter(state -> target.tickCount < state.slowUntil)
                .isPresent();
    }

    public static boolean isHindered(LivingEntity target) {
        return isSlowed(target) || isRooted(target) || isStunned(target);
    }

    public static void clear(LivingEntity target) {
        target.getExistingData(CharacterAttachments.CONTROLS).ifPresent(state -> {
            state.slowUntil = state.rootUntil = state.stunUntil = 0;
            tick(target, state);
        });
    }

    static void tick(LivingEntity target, State state) {
        if (state.slow > 0.0 && target.tickCount >= state.slowUntil) {
            state.slow = 0.0;
            Modifiers.remove(target, Attributes.MOVEMENT_SPEED, SLOW);
        }
        if (target.tickCount >= state.rootUntil && target.tickCount >= state.stunUntil) {
            Modifiers.remove(target, Attributes.MOVEMENT_SPEED, HOLD);
            Modifiers.remove(target, Attributes.JUMP_STRENGTH, HOLD);
            Player holder = state.holder;
            boolean over = state.held;
            state.held = false;
            state.holder = null;
            if (over && holder != null && !holder.isRemoved() && target.isAlive()) {
                KitEvents.onHoldEnded(holder, target);
            }
        } else if (target instanceof Mob mob) {
            mob.getNavigation().stop();
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof LivingEntity target && !target.level().isClientSide()) {
            target.getExistingData(CharacterAttachments.CONTROLS).ifPresent(state -> tick(target, state));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide() && isStunned(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!event.getEntity().level().isClientSide()
                && event.getSource().getDirectEntity() instanceof LivingEntity attacker
                && isStunned(attacker)) {
            event.setCanceled(true);
        }
    }
}
