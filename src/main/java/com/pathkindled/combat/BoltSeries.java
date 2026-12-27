package com.pathkindled.combat;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class BoltSeries {
    private static final String SHOT = "pathkindled_series_shot";
    private static final int PAUSE = 20, CLOSED = 10;

    private record Last(UUID shooter, long shot, long met) {}

    private static final Map<LivingEntity, Last> LAST = new WeakHashMap<>();

    private BoltSeries() {}

    static void mark(AbstractArrow bolt) {
        bolt.getPersistentData().putLong(SHOT, bolt.level().getGameTime());
    }

    private static Last blow(LivingEntity victim, DamageSource source) {
        return !victim.level().isClientSide()
                        && source.getDirectEntity() instanceof AbstractArrow bolt
                        && bolt.getPersistentData().contains(SHOT)
                        && source.getEntity() instanceof Player shooter
                ? new Last(
                        shooter.getUUID(),
                        bolt.getPersistentData().getLong(SHOT),
                        victim.level().getGameTime())
                : null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        Last now = blow(victim, event.getSource()), last = now == null ? null : LAST.get(victim);
        if (last == null
                || victim.invulnerableTime <= CLOSED
                || !last.shooter().equals(now.shooter())
                || last.shot() == now.shot()) {
            return;
        }
        if (Math.abs(PAUSE - (now.met() - last.met()) - victim.invulnerableTime) <= 1) {
            victim.invulnerableTime = CLOSED;
        }
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        Last now = blow(event.getEntity(), event.getSource());
        if (now != null) {
            LAST.put(event.getEntity(), now);
        }
    }
}
