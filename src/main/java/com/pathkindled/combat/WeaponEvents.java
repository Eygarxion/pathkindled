package com.pathkindled.combat;

import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitEvents;
import com.pathkindled.kit.Vfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class WeaponEvents {
    public static final int PARRY_WINDOW = 14;
    public static final int PARRY_STUN = 15;

    private WeaponEvents() {}

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity().getMainHandItem().getItem() instanceof CastingItem) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlock(LivingShieldBlockEvent event) {
        if (!Shields.stopped(event)
                || !(event.getEntity() instanceof Player player)
                || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (player.getTicksUsingItem() <= PARRY_WINDOW) {
            KitEvents.onParry(
                    player, event.getDamageSource().getEntity() instanceof LivingEntity attacker ? attacker : null);
        }
        if (player.getUseItem().getItem() instanceof WarShieldItem gate && gate.ultimate() != null) {
            if (player.getTicksUsingItem() <= UltimateArts.GATE_WINDOW
                    && event.getDamageSource().getEntity() instanceof LivingEntity attacker
                    && WeaponAbilities.isReady(player, gate.ability())) {
                UltimateArts.gate(player, player.getUseItem(), attacker, event.getOriginalBlockedDamage());
            }
            return;
        }
        if (!(player.getUseItem().getItem() instanceof WarShieldItem)
                || player.getTicksUsingItem() > PARRY_WINDOW
                || !(event.getDamageSource().getDirectEntity() instanceof LivingEntity attacker)
                || !WeaponAbilities.isReady(player, WeaponFamily.SHIELD.ability())) {
            return;
        }
        WeaponAbilities.start(
                player, WeaponFamily.SHIELD.ability(), ((WeaponArts) WeaponFamily.SHIELD.ability()).cooldownTicks());
        Controls.stun(attacker, PARRY_STUN);
        Vfx.animate(
                player, player.getUsedItemHand() == InteractionHand.MAIN_HAND ? "shield_parry_main" : "shield_parry");
        Fx.PARRY.between(level, player, attacker, 1.0, 14, 0);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide()) {
            HolyStaffHealing.watch(event.getEntity());
        }
    }
}
