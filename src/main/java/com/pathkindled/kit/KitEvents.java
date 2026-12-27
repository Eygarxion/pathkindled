package com.pathkindled.kit;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.AbilityProjectile;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.Powers;
import com.pathkindled.combat.Shields;
import com.pathkindled.combat.Targeting;
import com.pathkindled.item.RelicPowers;
import com.pathkindled.progression.Support;
import com.pathkindled.skill.AbilitySlot;
import com.pathkindled.start.Deed;
import com.pathkindled.start.Deeds;
import com.pathkindled.summon.Helper;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class KitEvents {
    private static final double FRIENDS = 12.0, PREY = 48.0;
    public static final double BURN_STRONGER = 0.40, BURN_LONGER = 1.0;
    public static final double BARRIER_KEPT = 0.40, BARRIER_KEPT_MOST = 0.08;
    public static final int SURGE_MANA = 100, SURGE_TICKS = 200;
    public static final String SURGE = "power_surge";
    private static final ResourceLocation PYROMANCER = Pathkindled.id("mage/pyromancer"),
            INNER_SHIELD = Pathkindled.id("healer/inner_shield"),
            POWER_SURGE = Pathkindled.id("mage/power_surge");
    public static final String STRUCK = "pathkindled_struck";

    // above zero while a passive acts, so its effects do not set off another one
    private static int acting;

    private KitEvents() {}

    private static Optional<ClassKit> kit(Player player) {
        return player.getExistingData(CharacterAttachments.CHARACTER)
                .flatMap(data -> data.characterClass())
                .flatMap(ClassKit::of);
    }

    private static void run(Player player, Passive.Trigger trigger, LivingEntity other, float amount) {
        run(player, trigger, other, amount, null);
    }

    private static void run(Player player, Passive.Trigger trigger, LivingEntity other, float amount, Helper helper) {
        if (acting > 0 || player.level().isClientSide()) {
            return;
        }
        acting++;
        try {
            Fx.by(player, () -> {
                kit(player).ifPresent(kit -> kit.trigger(trigger, player, other, amount, helper));
                SetKit.kit().trigger(trigger, player, other, amount, helper);
            });
        } finally {
            acting--;
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) {
            return;
        }
        double exposed = Dots.exposed(victim);
        if (exposed > 0.0 && event.getSource().getEntity() instanceof LivingEntity) {
            event.setAmount((float) (event.getAmount() * (1.0 + exposed)));
        }
        if (!(victim instanceof Player player)
                || event.getSource().is(Powers.TRUE_DAMAGE)
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || attacker == player) {
            return;
        }
        KitState state = player.getData(CharacterAttachments.KIT);
        state.lingering = event.getSource().is(Burdens.LINGERING);
        double less = state.guard(player.tickCount);
        if (acting == 0) {
            acting++;
            try {
                less += kit(player)
                                .map(kit -> kit.hurt(player, attacker, event.getAmount()))
                                .orElse(0.0)
                        + SetKit.kit().hurt(player, attacker, event.getAmount());
            } finally {
                acting--;
            }
        }
        state.lastHurt = player.tickCount;
        if (less > 0.0) {
            event.setAmount((float) (event.getAmount() * (1.0 - Math.min(KitState.MOST_GUARD, less))));
        }
        if (acting == 0) {
            if (Targeting.isEnemy(player, attacker)) {
                run(player, Passive.Trigger.FRIEND_HURT, attacker, event.getAmount());
            }
            for (Player friend : Burdens.friends(player, FRIENDS)) {
                if (Targeting.isEnemy(friend, attacker)) {
                    run(friend, Passive.Trigger.FRIEND_HURT, attacker, event.getAmount());
                }
            }
        }
    }

    public static double empowered(Player attacker) {
        return attacker.getExistingData(CharacterAttachments.KIT)
                .map(state -> state.empower(attacker.tickCount))
                .orElse(0.0);
    }

    public static void spendEmpower(Player attacker) {
        attacker.getExistingData(CharacterAttachments.KIT).ifPresent(state -> state.spendEmpower(attacker));
    }

    @SubscribeEvent
    public static void onShot(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide()
                && !event.loadedFromDisk()
                && (event.getEntity() instanceof AbstractArrow || event.getEntity() instanceof AbilityProjectile)
                && ((Projectile) event.getEntity()).getOwner() instanceof Player shooter) {
            shooter.getExistingData(CharacterAttachments.KIT).ifPresent(state -> state.breatheOut(shooter));
            if (isShot(event.getEntity())) {
                shooter.getData(CharacterAttachments.KIT).loosed = (AbstractArrow) event.getEntity();
                run(shooter, Passive.Trigger.SHOT, null, 0.0F);
            }
        }
    }

    private static boolean isShot(Entity entity) {
        return entity instanceof AbstractArrow && !(entity instanceof ThrownTrident);
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (event.getRayTraceResult().getType() == HitResult.Type.BLOCK
                && isShot(event.getProjectile())
                && !event.getProjectile().getTags().contains(STRUCK)
                && event.getProjectile().getOwner() instanceof Player shooter
                && shooter.level() == event.getProjectile().level()) {
            run(shooter, Passive.Trigger.MISS, null, 0.0F);
        }
    }

    public static void onParry(Player player, LivingEntity attacker) {
        run(player, Passive.Trigger.PARRY, attacker, 0.0F);
    }

    public static void onHelperHit(Player owner, Helper helper, LivingEntity victim, float amount, boolean critical) {
        run(owner, Passive.Trigger.HELPER_HIT, victim, amount, helper);
        if (critical) {
            run(owner, Passive.Trigger.HELPER_CRITICAL, victim, amount, helper);
        }
    }

    public static void onHelperKilled(Player owner, Helper helper, LivingEntity killer) {
        run(owner, Passive.Trigger.HELPER_FALLS, killer, 0.0F, helper);
    }

    public static void onHoldEnded(Player holder, LivingEntity target) {
        run(holder, Passive.Trigger.HOLD_ENDS, target, 0.0F);
    }

    public static void onBarrierLeft(Player player, float left) {
        if (Burdens.has(player, INNER_SHIELD)) {
            Healing.heal(player, (float) Math.min(left * BARRIER_KEPT, player.getMaxHealth() * BARRIER_KEPT_MOST));
            Vfx.puff((ServerLevel) player.level(), player, Flavor.HOLY, 8);
        }
    }

    public static void onSpent(Player player, float mana) {
        if (!player.level().isClientSide() && Burdens.has(player, POWER_SURGE)) {
            KitState state = player.getData(CharacterAttachments.KIT);
            state.spent += mana;
            if (state.spent >= SURGE_MANA) {
                state.spent %= SURGE_MANA;
                state.gather(SURGE, player.tickCount, SURGE_TICKS, 1);
                Vfx.puff((ServerLevel) player.level(), player, Flavor.STORM, 12);
            }
        }
    }

    static double burnsHotter(Player owner) {
        return Burdens.has(owner, PYROMANCER) ? 1.0 + BURN_STRONGER : 1.0;
    }

    static int burnsLonger(Player owner) {
        return Burdens.has(owner, PYROMANCER) ? (int) (BURN_LONGER * 20.0) : 0;
    }

    public static void onCast(Player player, AbilitySlot slot) {
        RelicPowers.onCast(player, slot);
        Deeds.done(player, Deed.ABILITY_USED);
        player.getData(CharacterAttachments.KIT).lastCast = player.tickCount;
        run(player, Passive.Trigger.CAST, null, 0.0F);
    }

    public static void onHealed(Player healer, Player healed, float amount) {
        Support.given(healer, healed, amount);
        run(healer, Passive.Trigger.HEAL, healed, amount);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof Player killer && killer != event.getEntity()) {
            run(
                    killer,
                    Passive.Trigger.KILL,
                    event.getEntity(),
                    event.getEntity().getMaxHealth());
        }
        if (!event.getEntity().level().isClientSide()) {
            Set<Player> witnesses =
                    new LinkedHashSet<>(event.getEntity().level().players());
            if (event.getSource().getEntity() instanceof Player killer) {
                witnesses.add(killer);
            }
            for (Player near : witnesses) {
                if (near != event.getEntity() && near.isAlive() && near.distanceTo(event.getEntity()) <= PREY) {
                    run(
                            near,
                            Passive.Trigger.DEATH,
                            event.getEntity(),
                            event.getEntity().getMaxHealth());
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onBlock(LivingShieldBlockEvent event) {
        if (Shields.stopped(event) && event.getEntity() instanceof Player player) {
            run(
                    player,
                    Passive.Trigger.BLOCK,
                    event.getDamageSource().getEntity() instanceof LivingEntity attacker ? attacker : null,
                    event.getBlockedDamage());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide()) {
            event.getEntity().getData(CharacterAttachments.KIT).tick(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        event.getEntity().getExistingData(CharacterAttachments.KIT).ifPresent(state -> state.clear(event.getEntity()));
    }
}
