package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitEvents;
import com.pathkindled.kit.KitState;
import com.pathkindled.kit.Vfx;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID)
public final class SwordRiposte implements WeaponAbility {
    public static final ResourceLocation ID = Pathkindled.id("sword_riposte");
    public static final int GUARD_TICKS = 12;
    public static final int ANSWER_TICKS = 30;
    public static final int COOLDOWN_TICKS = 160;
    public static final int THRUST_TICK = 4;
    public static final float ANSWER_SHARE = 2.2F;
    public static final double REACH = 3.5, STEP = 1.5;
    private static final double STEP_PACE = 0.75, ANSWER_ARC = 90.0;
    private static final String GUARD = "sword_guard", ANSWER = "sword_answer";

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public AbilityParameters baseParameters(Player player, ItemStack weapon) {
        AbilityParameters parameters = new AbilityParameters();
        parameters.cooldownTicks = COOLDOWN_TICKS;
        parameters.damage = ANSWER_SHARE * ((WeaponItem) weapon.getItem()).attackDamage();
        return parameters;
    }

    @Override
    public boolean swings() {
        return false;
    }

    @Override
    public boolean perform(Player player, ItemStack weapon, AbilityParameters parameters) {
        KitState state = player.getData(CharacterAttachments.KIT);
        if (state.active(ANSWER, player.tickCount)) {
            return answers(player, state, parameters.damage);
        }
        if (state.active(GUARD, player.tickCount) || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        int cooldown = parameters.cooldownTicks;
        parameters.cooldownTicks = 0;
        state.start(GUARD, player.tickCount, GUARD_TICKS);
        Vfx.animate(player, motion(player, GUARD));
        Fx.SWORD_GUARD.on(level, player, 1.0, GUARD_TICKS);
        Casts.schedule(player, GUARD_TICKS, holder -> rests(holder, cooldown));
        return true;
    }

    private void rests(Player player, int cooldown) {
        int left = player.getData(CharacterAttachments.KIT).remaining(ANSWER, player.tickCount);
        if (left > 0) {
            Casts.schedule(player, left, holder -> rests(holder, cooldown));
        } else if (WeaponAbilities.isReady(player, this)) {
            WeaponAbilities.start(player, this, cooldown);
        }
    }

    private static boolean answers(Player player, KitState state, float damage) {
        LivingEntity target = ahead(player, REACH + STEP).orElse(null);
        if (target == null || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        state.end(ANSWER);
        Vfx.animate(player, motion(player, ANSWER));
        Fx.SWORD_ANSWER.on(level, player, REACH, 14);
        Vec3 way = target.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
        double step = Mth.clamp(way.length() - target.getBbWidth() / 2.0 - 1.6, 0.0, STEP);
        if (step > 0.3 && !player.isPassenger()) {
            Rushes.run(player, way.normalize(), step, STEP_PACE, (from, to, tick) -> {}, end -> {});
        }
        Casts.schedule(player, THRUST_TICK, striker -> {
            if (holdsSword(striker)) {
                ahead(striker, REACH).ifPresent(struck -> {
                    Afflictions.hurt(struck, Flavor.STEEL.source(level, striker, null), damage);
                    Fx.SWORD_ANSWER_HIT.on(level, struck, 1.0, 14, striker.getYRot());
                });
            }
        });
        return true;
    }

    private static Optional<LivingEntity> ahead(Player player, double range) {
        return Targeting.enemyInSight(player, (float) range)
                .or(() -> Targeting.enemiesInCone(player, range, ANSWER_ARC).stream()
                        .filter(player::hasLineOfSight)
                        .findFirst());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || !(player.level() instanceof ServerLevel level)
                || !holdsSword(player)) {
            return;
        }
        KitState state = player.getExistingData(CharacterAttachments.KIT).orElse(null);
        if (state == null || !state.active(GUARD, player.tickCount) || !canBeTurned(player, event.getSource())) {
            return;
        }
        event.setCanceled(true);
        state.end(GUARD);
        state.start(ANSWER, player.tickCount, ANSWER_TICKS);
        Vfx.animate(player, motion(player, "sword_turns"));
        Fx.SWORD_TURNS.between(level, player, event.getSource().getDirectEntity(), 1.0, 12, 0);
        Fx.SWORD_READY.on(level, player, 1.0, ANSWER_TICKS);
        KitEvents.onParry(player, event.getSource().getEntity() instanceof LivingEntity attacker ? attacker : null);
    }

    private static boolean canBeTurned(Player player, DamageSource source) {
        boolean solid = source.getDirectEntity() instanceof LivingEntity being && being != player
                || source.getDirectEntity() instanceof Projectile flying
                        && !(flying instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0);
        return solid
                && !source.is(DamageTypeTags.BYPASSES_SHIELD)
                && !source.is(DamageTypeTags.IS_EXPLOSION)
                && !source.is(DamageTypes.THORNS)
                && !source.is(Powers.MAGICAL)
                && !source.is(Powers.TRUE_DAMAGE)
                && source.getSourcePosition() != null
                && Shields.covers(player, source.getSourcePosition());
    }

    private static boolean holdsSword(Player player) {
        return player.getMainHandItem().getItem() instanceof PathkindledWeapon weapon
                && weapon.family() == WeaponFamily.ARMING_SWORD;
    }

    private static boolean isShieldUp(Player player) {
        return player.isUsingItem() && player.getUseItem().getUseAnimation() == UseAnim.BLOCK;
    }

    private static String motion(Player player, String name) {
        return isShieldUp(player) ? name + "_shield" : name;
    }

    public static boolean isBehindShield(Player player) {
        return holdsSword(player) && isShieldUp(player);
    }

    public static boolean useBehindShield(Player player) {
        return isBehindShield(player)
                && WeaponAbilities.tryUse(player, InteractionHand.MAIN_HAND) == WeaponAbilities.Result.ACTIVATED;
    }
}
