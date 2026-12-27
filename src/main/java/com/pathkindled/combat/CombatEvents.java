package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.kit.KitEvents;
import com.pathkindled.summon.Summons;
import com.pathkindled.ultimate.UltimateWeapons;
import java.util.UUID;
import java.util.function.ToIntFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

public final class CombatEvents {
    public static final TagKey<DamageType> ABILITY_DAMAGE =
            TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "ability"));
    public static final TagKey<DamageType> BASIC_MAGIC =
            TagKey.create(Registries.DAMAGE_TYPE, Pathkindled.id("basic_magic"));
    public static final TagKey<DamageType> CAN_BE_CRITICAL =
            TagKey.create(Registries.DAMAGE_TYPE, Pathkindled.id("can_be_critical"));
    public static final int STREAK_WINDOW_TICKS = 60;
    public static final float CRITICAL_MULTIPLIER = 1.5F;
    private static ToIntFunction<Player> comboWindowBonus = player -> 0;

    private static int dispatching;
    private static UUID criticalAttacker;
    private static long criticalTime;
    private static UUID rolledCriticalAttacker;
    private static int rolledCriticalTick;

    private CombatEvents() {}

    public static void setComboWindowBonus(ToIntFunction<Player> bonus) {
        comboWindowBonus = bonus;
    }

    public static int combo(Player player) {
        long[] row = player.getData(CharacterAttachments.HIT_STREAK);
        return row[0] > 0 && player.tickCount - row[1] <= STREAK_WINDOW_TICKS + comboWindowBonus.applyAsInt(player)
                ? (int) row[0]
                : 0;
    }

    public static DamageKind kindOf(DamageSource source, Player attacker) {
        if (dispatching > 0) {
            return DamageKind.SECONDARY;
        }
        if (source.is(ABILITY_DAMAGE)) {
            return DamageKind.ABILITY;
        }
        if (source.getDirectEntity() == attacker) {
            return DamageKind.DIRECT;
        }
        return source.is(DamageTypeTags.IS_PROJECTILE) ? DamageKind.PROJECTILE : DamageKind.SECONDARY;
    }

    public static boolean isBehind(LivingEntity target, Player attacker) {
        Vec3 facing = Vec3.directionFromRotation(0.0F, target.getYRot());
        Vec3 toAttacker = new Vec3(attacker.getX() - target.getX(), 0.0, attacker.getZ() - target.getZ());
        return toAttacker.lengthSqr() > 1.0E-4 && facing.dot(toAttacker.normalize()) < -0.5;
    }

    public static boolean isBefore(LivingEntity one, LivingEntity other, double degrees) {
        Vec3 to = new Vec3(other.getX() - one.getX(), 0.0, other.getZ() - one.getZ());
        return to.lengthSqr() < 0.25
                || Vec3.directionFromRotation(0.0F, one.getYRot()).dot(to.normalize())
                        >= Math.cos(Math.toRadians(degrees / 2.0));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCritical(CriticalHitEvent event) {
        if (event.isCriticalHit() && !event.getEntity().level().isClientSide()) {
            criticalAttacker = event.getEntity().getUUID();
            criticalTime = event.getEntity().level().getGameTime();
        }
    }

    @SubscribeEvent
    public static void beforeDamage(LivingIncomingDamageEvent event) {
        CombatHit hit = hitOf(event.getEntity(), event.getSource(), event.getAmount(), false);
        if (hit == null) {
            return;
        }
        Summons.hunt(hit.attacker(), event.getEntity());
        rolledCriticalAttacker = null;
        dispatching++;
        try {
            if (hit.kind() == DamageKind.DIRECT && hit.weapon().getItem() instanceof WeaponItem weapon) {
                weapon.family().modifyDirectHit(hit);
            }
            UltimateWeapons.beforeHit(hit);
            CombatModifiers.forOwned(hit.attacker(), (modifier, rank) -> modifier.modifyDamage(hit, rank));
        } finally {
            dispatching--;
        }
        hit.multiplyDamage(1.0F + hit.bonus() + (float) KitEvents.empowered(hit.attacker()));
        if (AbilityProjectile.isFlying(event.getSource())) {
            hit.multiplyDamage(
                    1.0F + PathkindledAttributes.value(hit.attacker(), PathkindledAttributes.PROJECTILE_DAMAGE));
        }
        if (canBeCritical(event.getSource(), hit.kind())) {
            Player attacker = hit.attacker();
            float criticalDamage = PathkindledAttributes.value(attacker, PathkindledAttributes.CRITICAL_DAMAGE);
            if (hit.critical()) {
                // vanilla has already multiplied a falling strike by 1.5
                hit.multiplyDamage((CRITICAL_MULTIPLIER + criticalDamage) / CRITICAL_MULTIPLIER);
            } else if (attacker.getRandom().nextFloat()
                    < PathkindledAttributes.value(attacker, PathkindledAttributes.CRITICAL_CHANCE)
                            + hit.criticalChance()) {
                hit.setCritical();
                hit.multiplyDamage(CRITICAL_MULTIPLIER + criticalDamage);
                rolledCriticalAttacker = attacker.getUUID();
                rolledCriticalTick = attacker.tickCount;
            }
        }
        event.setAmount(hit.damage());
    }

    @SubscribeEvent
    public static void afterDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0.0F) {
            return;
        }
        CombatHit hit = hitOf(event.getEntity(), event.getSource(), event.getNewDamage(), true);
        if (hit == null) {
            return;
        }
        if (hit.kind() == DamageKind.DIRECT) {
            long[] streak = hit.attacker().getData(CharacterAttachments.HIT_STREAK);
            streak[0] = hit.streak();
            streak[1] = hit.attacker().tickCount;
        }
        KitEvents.spendEmpower(hit.attacker());
        hit.attacker().getData(CharacterAttachments.KIT).struck(hit.target(), hit.basic(), hit.attacker().tickCount);
        dispatching++;
        try {
            UltimateWeapons.afterHit(hit);
            CombatModifiers.forOwned(hit.attacker(), (modifier, rank) -> modifier.afterHit(hit, rank));
        } finally {
            dispatching--;
        }
    }

    private static boolean canBeCritical(DamageSource source, DamageKind kind) {
        return kind == DamageKind.DIRECT || kind == DamageKind.PROJECTILE || source.is(CAN_BE_CRITICAL);
    }

    private static CombatHit hitOf(LivingEntity target, DamageSource source, float damage, boolean afterwards) {
        if (target.level().isClientSide() || !(source.getEntity() instanceof Player attacker) || attacker == target) {
            return null;
        }
        DamageKind kind = kindOf(source, attacker);
        if (kind == DamageKind.SECONDARY) {
            return null;
        }
        boolean direct = kind == DamageKind.DIRECT;
        boolean critical = direct
                        && attacker.getUUID().equals(criticalAttacker)
                        && criticalTime == attacker.level().getGameTime()
                || canBeCritical(source, kind)
                        && (afterwards
                                && attacker.getUUID().equals(rolledCriticalAttacker)
                                && rolledCriticalTick == attacker.tickCount);
        int streak = 0;
        if (direct) {
            long[] row = attacker.getData(CharacterAttachments.HIT_STREAK);
            int now = attacker.tickCount;
            boolean alive = row[0] > 0 && now - row[1] <= STREAK_WINDOW_TICKS + comboWindowBonus.applyAsInt(attacker);
            streak = !alive ? 1 : row[1] == now ? (int) row[0] : (int) row[0] + 1;
        }
        return new CombatHit(
                        attacker,
                        target,
                        kind,
                        attacker.getMainHandItem(),
                        critical,
                        isBehind(target, attacker),
                        streak,
                        direct || kind == DamageKind.PROJECTILE || source.is(BASIC_MAGIC),
                        damage)
                .by(source.getDirectEntity());
    }
}
