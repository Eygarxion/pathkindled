package com.pathkindled.combat;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.ClassSelection;
import com.pathkindled.summon.Called;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Targeting {
    private Targeting() {}

    public static boolean isEnemy(Player player, LivingEntity entity) {
        return entity != player
                && entity.isAlive()
                && entity.isPickable()
                && !entity.isSpectator()
                && !(entity instanceof ArmorStand)
                && !(entity instanceof TamableAnimal pet && pet.isTame())
                && !isOwn(player, entity)
                && !player.isAlliedTo(entity)
                && !(entity instanceof Player other && !mayFight(player, other))
                && !(entity instanceof Called called && !mayFight(player, called.getOwner()));
    }

    private static boolean isOwn(Player player, LivingEntity entity) {
        return entity instanceof OwnableEntity own && player.getUUID().equals(own.getOwnerUUID())
                || entity.hasIndirectPassenger(player)
                || player.getExistingData(CharacterAttachments.KIT)
                        .filter(state -> state.hasJustLeft(entity, player.tickCount))
                        .isPresent();
    }

    public static boolean mayFight(Player player, Player other) {
        return other == null
                || other.canHarmPlayer(player)
                        && !player.isAlliedTo(other)
                        && !ClassSelection.isAwaitingSelection(other);
    }

    public static Optional<LivingEntity> enemyInSight(Player player, float range) {
        return inSight(player, range, entity -> isEnemy(player, entity));
    }

    public static Optional<LivingEntity> inSight(Player player, float range, Predicate<LivingEntity> fits) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        AABB search = player.getBoundingBox()
                .expandTowards(player.getLookAngle().scale(range))
                .inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player,
                eye,
                end,
                search,
                entity -> entity instanceof LivingEntity living && fits.test(living),
                range * range);
        if (hit == null) {
            return Optional.empty();
        }
        Vec3 point = hit.getLocation();
        HitResult wall = player.level()
                .clip(new ClipContext(eye, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return wall.getType() == HitResult.Type.BLOCK
                        && wall.getLocation().distanceToSqr(eye) < point.distanceToSqr(eye) - 0.01
                ? Optional.empty()
                : Optional.of((LivingEntity) hit.getEntity());
    }

    public static List<LivingEntity> enemiesAround(Player player, Vec3 center, double radius) {
        return player
                .level()
                .getEntitiesOfClass(
                        LivingEntity.class,
                        AABB.ofSize(center, radius * 2.0, radius * 2.0, radius * 2.0),
                        entity -> isEnemy(player, entity)
                                && entity.getBoundingBox().distanceToSqr(center) <= radius * radius)
                .stream()
                .sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(center)))
                .toList();
    }

    public static List<LivingEntity> enemiesInCone(Player player, double range, double degrees) {
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
        double limit = Math.cos(Math.toRadians(degrees / 2.0));
        return enemiesAround(player, player.position().add(0.0, player.getBbHeight() / 2.0, 0.0), range).stream()
                .filter(entity -> {
                    Vec3 to = new Vec3(entity.getX() - player.getX(), 0.0, entity.getZ() - player.getZ());
                    return to.lengthSqr() < 0.25 || look.dot(to.normalize()) >= limit;
                })
                .toList();
    }

    public static List<LivingEntity> alongLine(Player player, Vec3 from, Vec3 to, double halfWidth) {
        return enemiesAround(player, from.add(to).scale(0.5), from.distanceTo(to) / 2.0 + halfWidth + 1.0).stream()
                .filter(enemy ->
                        enemy.getBoundingBox().inflate(halfWidth).clip(from, to).isPresent()
                                || enemy.getBoundingBox().inflate(halfWidth).contains(from))
                .sorted(Comparator.comparingDouble(enemy -> enemy.distanceToSqr(from)))
                .toList();
    }

    public static List<LivingEntity> nearest(Player player, LivingEntity around, double range, int count) {
        return player
                .level()
                .getEntitiesOfClass(
                        LivingEntity.class,
                        around.getBoundingBox().inflate(range),
                        entity -> entity != around && isEnemy(player, entity))
                .stream()
                .sorted(Comparator.comparingDouble(around::distanceToSqr))
                .limit(count)
                .toList();
    }

    public static boolean isVisible(LivingEntity viewer, Vec3 from, Vec3 to) {
        return viewer.level()
                        .clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer))
                        .getType()
                == HitResult.Type.MISS;
    }
}
