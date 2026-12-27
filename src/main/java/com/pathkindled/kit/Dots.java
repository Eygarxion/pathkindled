package com.pathkindled.kit;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.Modifiers;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public final class Dots {
    public enum Kind {
        BURN("burn"),
        DECAY("decay");

        final ResourceKey<DamageType> type;

        Kind(String id) {
            type = ResourceKey.create(Registries.DAMAGE_TYPE, Pathkindled.id(id));
        }
    }

    private record Running(Player owner, float damage, int until, int next) {}

    public static final class State {
        private final Map<Kind, Running> running = new EnumMap<>(Kind.class);
        int exposedUntil;
        double exposed;
        int sunderedUntil;
        double sundered;
    }

    private Dots() {}

    public static void apply(LivingEntity target, Kind kind, Player owner, float damagePerSecond, int ticks) {
        if (!target.isAlive() || !(damagePerSecond > 0.0F) || ticks <= 0) {
            return;
        }
        if (kind == Kind.BURN) {
            damagePerSecond *= (float) KitEvents.burnsHotter(owner);
            ticks += KitEvents.burnsLonger(owner);
        }
        State state = target.getData(CharacterAttachments.DOTS);
        Running old = state.running.get(kind);
        boolean runs = old != null && old.until() > target.tickCount;
        state.running.put(
                kind,
                new Running(
                        owner,
                        runs ? Math.max(old.damage(), damagePerSecond) : damagePerSecond,
                        target.tickCount + ticks,
                        runs ? old.next() : target.tickCount + 20));
    }

    public static boolean has(LivingEntity target, Kind kind) {
        return target.getExistingData(CharacterAttachments.DOTS)
                .map(state -> state.running.get(kind))
                .filter(dot -> dot.until() > target.tickCount)
                .isPresent();
    }

    public static boolean isFrom(LivingEntity target, Kind kind, Player owner) {
        return has(target, kind)
                && target.getData(CharacterAttachments.DOTS).running.get(kind).owner() == owner;
    }

    public static int left(LivingEntity target, Kind kind) {
        return has(target, kind)
                ? target.getData(CharacterAttachments.DOTS).running.get(kind).until() - target.tickCount
                : 0;
    }

    public static float take(LivingEntity target, Kind kind) {
        if (!has(target, kind)) {
            return 0.0F;
        }
        Running dot = target.getData(CharacterAttachments.DOTS).running.remove(kind);
        return dot.next() > dot.until() ? 0.0F : dot.damage() * (1 + (dot.until() - dot.next()) / 20);
    }

    public static int exposedFor(LivingEntity target) {
        return target.getExistingData(CharacterAttachments.DOTS)
                .map(state -> Math.max(0, state.exposedUntil - target.tickCount))
                .orElse(0);
    }

    public static float strength(LivingEntity target, Kind kind) {
        return target.getExistingData(CharacterAttachments.DOTS)
                .map(state -> state.running.get(kind))
                .filter(dot -> dot.until() > target.tickCount)
                .map(Running::damage)
                .orElse(0.0F);
    }

    public static void expose(LivingEntity target, double share, int ticks) {
        State state = target.getData(CharacterAttachments.DOTS);
        state.exposed = Math.max(exposed(target), share);
        state.exposedUntil = Math.max(state.exposedUntil, target.tickCount + ticks);
    }

    public static double exposed(LivingEntity target) {
        return target.getExistingData(CharacterAttachments.DOTS)
                .filter(state -> state.exposedUntil > target.tickCount)
                .map(state -> state.exposed)
                .orElse(0.0);
    }

    public static void sunder(LivingEntity target, double share, int ticks) {
        State state = target.getData(CharacterAttachments.DOTS);
        state.sundered = Math.max(state.sunderedUntil > target.tickCount ? state.sundered : 0.0, share);
        state.sunderedUntil = Math.max(state.sunderedUntil, target.tickCount + ticks);
        Modifiers.set(target, Attributes.ARMOR, SUNDER, -state.sundered);
    }

    public static boolean isSundered(LivingEntity target) {
        return target.getExistingData(CharacterAttachments.DOTS)
                .filter(state -> state.sunderedUntil > target.tickCount)
                .isPresent();
    }

    private static final ResourceLocation SUNDER = Pathkindled.id("sunder");

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity target) || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        State state = target.getExistingData(CharacterAttachments.DOTS).orElse(null);
        if (state != null) {
            tick(level, target, state);
        }
    }

    public static void tick(ServerLevel level, LivingEntity target, State state) {
        int now = target.tickCount;
        if (state.sundered > 0.0 && state.sunderedUntil <= now) {
            state.sundered = 0.0;
            Modifiers.remove(target, Attributes.ARMOR, SUNDER);
        }
        for (Kind kind : Kind.values()) {
            Running dot = state.running.get(kind);
            if (dot == null || now < dot.next()) {
                continue;
            }
            if (dot.next() > dot.until() || !target.isAlive()) {
                state.running.remove(kind);
                continue;
            }
            state.running.put(kind, new Running(dot.owner(), dot.damage(), dot.until(), dot.next() + 20));
            Afflictions.hurt(level, target, kind.type, dot.owner().isRemoved() ? null : dot.owner(), dot.damage());
            Vfx.puff(level, target, kind == Kind.BURN ? Flavor.FIRE : Flavor.DARK, 3);
        }
    }
}
