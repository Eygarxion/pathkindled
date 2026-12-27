package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

public final class Ranged {
    static final float ABILITY_BASE = 5.0F;

    private Ranged() {}

    static ItemAttributeModifiers attributes(WeaponFamily family, Tier tier) {
        float slow = family == WeaponFamily.LONG_BOW || family == WeaponFamily.HEAVY_CROSSBOW ? 1.0F : 0.0F;
        return ItemAttributeModifiers.builder()
                .add(
                        PathkindledAttributes.RANGED_POWER,
                        new AttributeModifier(
                                Pathkindled.id("ranged_power"),
                                ABILITY_BASE + slow + tier.getAttackDamageBonus(),
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    static float fullDraw(LivingEntity shooter, WeaponFamily family) {
        float haste = shooter instanceof Player
                ? (float) (shooter.getAttributeValue(Attributes.ATTACK_SPEED)
                        / Math.max(0.1, shooter.getAttributeBaseValue(Attributes.ATTACK_SPEED)))
                : 1.0F;
        if (shooter instanceof Player player) {
            haste *= 1.0F + PathkindledAttributes.value(player, PathkindledAttributes.DRAW_SPEED);
        }
        return 20.0F / family.attacksPerSecond() / Math.max(0.25F, haste);
    }

    @SubscribeEvent
    public static void onDraw(LivingEntityUseItemEvent.Tick event) {
        if (event.getEntity() instanceof Player player
                && event.getItem().getItem() instanceof ProjectileWeaponItem
                && !(event.getItem().getItem() instanceof PathkindledWeapon)) {
            double faster = PathkindledAttributes.value(player, PathkindledAttributes.DRAW_SPEED);
            int drawn = event.getItem().getUseDuration(player) - event.getDuration();
            if (faster > 0.0
                    && drawn > 0
                    && Math.floor((drawn + 1) * faster / (1.0 + faster))
                            > Math.floor(drawn * faster / (1.0 + faster))) {
                event.setDuration(event.getDuration() - 1);
            }
        }
    }

    static AbstractArrow strengthen(AbstractArrow arrow, float base) {
        arrow.setBaseDamage(base * (arrow.getOwner() instanceof Player player ? Powers.raised(player) : 1.0));
        return arrow;
    }

    // Both hands are needed, and Better Combat hides a two-handed weapon in the off hand from the game.
    private static PathkindledWeapon special(Player player) {
        return player.getMainHandItem().getItem() instanceof PathkindledWeapon weapon && weapon.abilityOnAttack()
                ? weapon
                : null;
    }

    public static boolean canUseSpecial(Player player) {
        PathkindledWeapon weapon = special(player);
        return weapon != null
                && !player.isUsingItem()
                && !player.isSpectator()
                && !player.getProjectile(player.getMainHandItem()).isEmpty()
                && WeaponReadiness.isReady(weapon.ability().id());
    }

    public static boolean useSpecial(Player player) {
        if (special(player) == null || player.isUsingItem()) {
            return false;
        }
        ItemStack stack = player.getMainHandItem(), ammo = player.getProjectile(stack);
        if (ammo.isEmpty()
                || WeaponAbilities.tryUse(player, InteractionHand.MAIN_HAND) != WeaponAbilities.Result.ACTIVATED) {
            return false;
        }
        if (!player.hasInfiniteMaterials()) {
            ammo.shrink(1);
        }
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        return true;
    }

    // Same problem as in AbilityProjectile: a target standing against the archer would be skipped.
    static void beginOutside(LivingEntity shooter, Projectile arrow) {
        Vec3 start = arrow.position(), way = arrow.getDeltaMovement().normalize();
        double back = 0.0;
        for (LivingEntity near : shooter.level()
                .getEntitiesOfClass(
                        LivingEntity.class,
                        AABB.ofSize(start, 0.8, 0.8, 0.8),
                        one -> one != shooter && one.isPickable())) {
            AABB body = near.getBoundingBox().inflate(AbilityProjectile.WIDER);
            if (body.contains(start) && body.getCenter().subtract(start).dot(way) > 0.0) {
                back = Math.max(
                        back,
                        Math.min(
                                        Math.min(
                                                out(start.x - body.minX, body.maxX - start.x, way.x),
                                                out(start.y - body.minY, body.maxY - start.y, way.y)),
                                        out(start.z - body.minZ, body.maxZ - start.z, way.z))
                                + 0.02);
            }
        }
        if (back > 0.0) {
            HitResult wall = shooter.level()
                    .clip(new ClipContext(
                            start,
                            start.subtract(way.scale(back)),
                            ClipContext.Block.COLLIDER,
                            ClipContext.Fluid.NONE,
                            shooter));
            if (wall.getType() != HitResult.Type.MISS) {
                back = Math.max(0.0, wall.getLocation().distanceTo(start) - 0.02);
            }
            arrow.setPos(start.subtract(way.scale(back)));
        }
    }

    private static double out(double before, double behind, double way) {
        return Math.abs(way) < Mth.EPSILON ? Double.MAX_VALUE : (way > 0.0 ? before : behind) / Math.abs(way);
    }

    static Component damageLine(PathkindledWeapon weapon, ItemStack stack) {
        return Component.translatable(
                        "tooltip.pathkindled.weapon.arrow_damage",
                        ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(weapon.power(stack)))
                .withStyle(ChatFormatting.DARK_GREEN);
    }
}
