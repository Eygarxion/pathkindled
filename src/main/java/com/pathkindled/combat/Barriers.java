package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.kit.KitEvents;
import it.unimi.dsi.fastutil.floats.FloatConsumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public final class Barriers {
    private static final ResourceLocation LIMIT = Pathkindled.id("barrier");

    public static final class State {
        float granted;
        Object giver;
        float other;
        int until;
        FloatConsumer over;
    }

    private Barriers() {}

    public static boolean grant(LivingEntity target, float amount, int ticks) {
        return grant(target, amount, ticks, null);
    }

    public static boolean grant(LivingEntity target, float amount, int ticks, Object giver) {
        return grant(target, amount, ticks, giver, null);
    }

    public static boolean grant(LivingEntity target, float amount, int ticks, Object giver, FloatConsumer over) {
        if (!target.isAlive() || !(amount > 0.0F) || ticks <= 0 || amount < left(target)) {
            return false;
        }
        State state = target.getData(CharacterAttachments.BARRIER);
        end(target, state);
        state.granted = amount;
        state.giver = giver;
        state.over = over;
        state.other = target.getAbsorptionAmount();
        state.until = target.tickCount + ticks;
        Modifiers.set(target, Attributes.MAX_ABSORPTION, LIMIT, amount, AttributeModifier.Operation.ADD_VALUE);
        target.setAbsorptionAmount(state.other + amount);
        return true;
    }

    public static float left(LivingEntity target) {
        return target.getExistingData(CharacterAttachments.BARRIER)
                .filter(state -> state.granted > 0.0F)
                .map(state -> Math.max(0.0F, Math.min(state.granted, target.getAbsorptionAmount() - state.other)))
                .orElse(0.0F);
    }

    public static void end(LivingEntity target, Object giver) {
        target.getExistingData(CharacterAttachments.BARRIER)
                .filter(state -> state.giver == giver)
                .ifPresent(state -> end(target, state));
    }

    private static void end(LivingEntity target, State state) {
        if (state.granted > 0.0F) {
            float rest = target.getAbsorptionAmount() - left(target);
            state.granted = 0.0F;
            state.giver = null;
            state.over = null;
            Modifiers.remove(target, Attributes.MAX_ABSORPTION, LIMIT);
            target.setAbsorptionAmount(Math.max(0.0F, rest));
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof LivingEntity target && !target.level().isClientSide()) {
            target.getExistingData(CharacterAttachments.BARRIER)
                    .filter(state -> state.granted > 0.0F)
                    .ifPresent(state -> {
                        float left = left(target);
                        boolean time = target.tickCount >= state.until;
                        if (time || left <= 0.0F) {
                            FloatConsumer over = state.over;
                            end(target, state);
                            if (target.isAlive()) {
                                if (time && left > 0.0F && target instanceof Player player) {
                                    KitEvents.onBarrierLeft(player, left);
                                }
                                if (over != null) {
                                    over.accept(left);
                                }
                            }
                        }
                    });
        }
    }
}
