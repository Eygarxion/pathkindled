package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import java.lang.reflect.Field;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public final class Afflictions {
    public static final ResourceKey<DamageType> POISON = key("poison");
    public static final ResourceKey<DamageType> BLEED = key("bleed");
    public static final int MAX_POISON_STACKS = 5;
    public static final int POISON_TICKS = 100;
    public static final int BLEED_TICKS = 80;
    public static final float POISON_DAMAGE_PER_STACK = 0.4F;
    public static final float BLEED_DAMAGE = 1.0F;
    private static final int INTERVAL_TICKS = 20;
    private static final Field LAST_HURT = ObfuscationReflectionHelper.findField(LivingEntity.class, "lastHurt");

    public static final class State {
        int poisonStacks;
        int poisonUntil;
        UUID poisonOwner;
        Player poisonSource;
        Player bleedSource;
        float poisonBonus;
        int poisonBonusUntil;
        int bleedUntil;
        UUID bleedOwner;
        int nextTick;
        int weakUntil;
        float weakness;
        UUID weakenedBy;
        int woundedUntil;
        float wound;
    }

    private Afflictions() {}

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(
                Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, name));
    }

    public static void applyPoison(LivingEntity target, Player owner, int stacks, float temporaryBonus) {
        if (stacks <= 0 || !target.isAlive()) {
            return;
        }
        State state = target.getData(CharacterAttachments.AFFLICTIONS);
        if (!isPoisoned(target)) {
            state.poisonStacks = 0;
        }
        state.poisonStacks = Math.min(MAX_POISON_STACKS, state.poisonStacks + stacks);
        state.poisonUntil = target.tickCount + POISON_TICKS;
        boolean sameOwner = owner.getUUID().equals(state.poisonOwner);
        if (!sameOwner || target.tickCount > state.poisonBonusUntil) {
            state.poisonBonus = 0.0F;
            state.poisonBonusUntil = 0;
        }
        if (temporaryBonus > 0.0F) {
            state.poisonBonus = Math.max(state.poisonBonus, temporaryBonus);
            state.poisonBonusUntil = target.tickCount + POISON_TICKS;
        }
        state.poisonOwner = owner.getUUID();
        state.poisonSource = owner;
        schedule(target, state);
    }

    public static void applyBleed(LivingEntity target, Player owner) {
        applyBleed(target, owner, BLEED_TICKS);
    }

    public static void applyBleed(LivingEntity target, Player owner, int ticks) {
        if (!target.isAlive()) {
            return;
        }
        State state = target.getData(CharacterAttachments.AFFLICTIONS);
        state.bleedUntil = Math.max(isBleeding(target) ? state.bleedUntil : 0, target.tickCount + ticks);
        state.bleedOwner = owner.getUUID();
        state.bleedSource = owner;
        schedule(target, state);
    }

    public static void applyWeakness(LivingEntity target, int ticks, float share) {
        State state = target.getData(CharacterAttachments.AFFLICTIONS);
        state.weakness = Math.max(weakness(target), share);
        state.weakUntil = Math.max(state.weakUntil, target.tickCount + ticks);
    }

    public static void applyWeakness(LivingEntity target, int ticks, float share, Player owner) {
        applyWeakness(target, ticks, share);
        target.getData(CharacterAttachments.AFFLICTIONS).weakenedBy = owner.getUUID();
    }

    public static boolean isWeakenedBy(LivingEntity target, Player owner) {
        return weakness(target) > 0.0F
                && owner.getUUID().equals(target.getData(CharacterAttachments.AFFLICTIONS).weakenedBy);
    }

    public static int weakFor(LivingEntity entity) {
        return entity.getExistingData(CharacterAttachments.AFFLICTIONS)
                .map(state -> Math.max(0, state.weakUntil - entity.tickCount))
                .orElse(0);
    }

    public static void prolongWeakness(LivingEntity target, int ticks, int most) {
        if (weakness(target) > 0.0F) {
            State state = target.getData(CharacterAttachments.AFFLICTIONS);
            state.weakUntil = Math.max(state.weakUntil, Math.min(state.weakUntil + ticks, target.tickCount + most));
        }
    }

    public static void wound(LivingEntity target, int ticks, float share) {
        State state = target.getData(CharacterAttachments.AFFLICTIONS);
        state.wound = Math.max(wound(target), share);
        state.woundedUntil = Math.max(state.woundedUntil, target.tickCount + ticks);
    }

    public static float wound(LivingEntity entity) {
        return entity.getExistingData(CharacterAttachments.AFFLICTIONS)
                .filter(state -> entity.tickCount < state.woundedUntil)
                .map(state -> state.wound)
                .orElse(0.0F);
    }

    public static float weakness(LivingEntity entity) {
        return entity.getExistingData(CharacterAttachments.AFFLICTIONS)
                .filter(state -> entity.tickCount <= state.weakUntil)
                .map(state -> state.weakness)
                .orElse(0.0F);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!event.getEntity().level().isClientSide()
                && event.getSource().getEntity() instanceof LivingEntity attacker) {
            float weakness = weakness(attacker);
            if (weakness > 0.0F) {
                event.setAmount(event.getAmount() * (1.0F - weakness));
            }
        }
    }

    private static void schedule(LivingEntity target, State state) {
        if (state.nextTick <= target.tickCount) {
            state.nextTick = target.tickCount + INTERVAL_TICKS;
        }
    }

    public static float poisonBonus(LivingEntity target) {
        return target.getExistingData(CharacterAttachments.AFFLICTIONS)
                .filter(state -> state.poisonStacks > 0
                        && target.tickCount <= state.poisonUntil
                        && target.tickCount <= state.poisonBonusUntil)
                .map(state -> state.poisonBonus)
                .orElse(0.0F);
    }

    public static int poisonStacks(LivingEntity target) {
        return target.getExistingData(CharacterAttachments.AFFLICTIONS)
                .filter(state -> state.poisonStacks > 0 && target.tickCount <= state.poisonUntil)
                .map(state -> state.poisonStacks)
                .orElse(0);
    }

    public static boolean isPoisoned(LivingEntity target) {
        return poisonStacks(target) > 0;
    }

    public static boolean isPoisonedBy(LivingEntity target, Player owner) {
        return isPoisoned(target)
                && owner.getUUID().equals(target.getData(CharacterAttachments.AFFLICTIONS).poisonOwner);
    }

    public static int nextTick(LivingEntity target) {
        return target.getExistingData(CharacterAttachments.AFFLICTIONS)
                .map(state -> state.nextTick)
                .orElse(0);
    }

    public static boolean isBleeding(LivingEntity target) {
        return target.getExistingData(CharacterAttachments.AFFLICTIONS)
                .filter(state -> state.bleedUntil > 0 && target.tickCount <= state.bleedUntil)
                .isPresent();
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity target) || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        State state = target.getExistingData(CharacterAttachments.AFFLICTIONS).orElse(null);
        if (state == null || state.nextTick == 0 || target.tickCount < state.nextTick) {
            return;
        }
        tick(level, target, state);
    }

    public static void tick(ServerLevel level, LivingEntity target, State state) {
        boolean poisoned = isPoisoned(target);
        boolean bleeding = isBleeding(target);
        if (poisoned) {
            Player owner = owner(level, state.poisonOwner, state.poisonSource);
            float bonus = (target.tickCount <= state.poisonBonusUntil ? state.poisonBonus : 0.0F)
                    + (owner == null ? 0.0F : PathkindledAttributes.value(owner, PathkindledAttributes.POISON_DAMAGE));
            hurt(level, target, POISON, owner, state.poisonStacks * POISON_DAMAGE_PER_STACK * (1.0F + bonus));
            level.sendParticles(
                    ParticleTypes.ITEM_SLIME,
                    target.getX(),
                    target.getY(0.5),
                    target.getZ(),
                    2 + state.poisonStacks,
                    0.25,
                    0.3,
                    0.25,
                    0.0);
        }
        if (bleeding && target.isAlive()) {
            Player owner = owner(level, state.bleedOwner, state.bleedSource);
            float bonus =
                    (owner == null ? 0.0F : PathkindledAttributes.value(owner, PathkindledAttributes.BLEED_DAMAGE))
                            + bleedBonus.bonus(target, owner);
            hurt(level, target, BLEED, owner, BLEED_DAMAGE * (1.0F + bonus));
            level.sendParticles(
                    ParticleTypes.DAMAGE_INDICATOR,
                    target.getX(),
                    target.getY(0.5),
                    target.getZ(),
                    2,
                    0.2,
                    0.3,
                    0.2,
                    0.0);
        }
        state.nextTick = (poisoned || bleeding) && target.isAlive() ? target.tickCount + INTERVAL_TICKS : 0;
        if (state.nextTick == 0) {
            state.poisonSource = null;
            state.bleedSource = null;
        }
    }

    private static Player owner(ServerLevel level, UUID id, Player source) {
        Player online = id == null ? null : level.getPlayerByUUID(id);
        return online != null
                ? online
                : source != null && !source.isRemoved() && source.level() == level ? source : null;
    }

    public interface BleedBonus {
        float bonus(LivingEntity target, Player owner);
    }

    private static BleedBonus bleedBonus = (target, owner) -> 0.0F;

    public static void setBleedBonus(BleedBonus bonus) {
        bleedBonus = bonus;
    }

    public static void hurt(
            ServerLevel level, LivingEntity target, ResourceKey<DamageType> type, Player owner, float amount) {
        hurt(target, Powers.source(level, type, owner), amount);
    }

    public static void hurt(LivingEntity target, DamageSource source, float amount) {
        int immunity = target.invulnerableTime;
        try {
            float lastHurt = LAST_HURT.getFloat(target);
            target.invulnerableTime = 0;
            target.hurt(source, amount);
            // give the immunity frames back, or this tick would let the next real hit through early
            target.invulnerableTime = immunity;
            LAST_HURT.setFloat(target, lastHurt);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
