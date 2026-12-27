package com.pathkindled.combat;

import com.pathkindled.kit.Fx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

public abstract class AbilityProjectile extends ThrowableProjectile {
    private static int landing;
    // the default tracking range follows the body size and is far too short for these
    private static final double SEEN_FROM = 96.0;
    static final double WIDER = 0.301;
    private static final double REACH_OF_HAND = 2.0;

    public final Flight flight = new Flight();
    private boolean begun;

    public static final class Flight {
        private static final int WAKE = 9;

        public Vec3 born, aside;
        public Vec3 shown;
        public double since = -1.0;
        public Vec3 end;
        public final List<Vec3> wake = new ArrayList<>();
    }

    protected AbilityProjectile(EntityType<? extends AbilityProjectile> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    protected AbilityProjectile(EntityType<? extends AbilityProjectile> type, LivingEntity owner) {
        super(type, owner, owner.level());
    }

    @Override
    public void tick() {
        if (level().isClientSide()) {
            if (flight.born == null) {
                flight.born = position();
            }
            flight.wake.addFirst(position());
            if (flight.wake.size() > Flight.WAKE) {
                flight.wake.removeLast();
            }
        } else if (!begun) {
            begun = true;
            Fx.by(getOwner(), this::hitAdjacentTarget);
            if (isRemoved()) {
                return;
            }
        }
        Fx.by(getOwner(), () -> super.tick());
    }

    // A target standing right against the shooter already contains the start point, and the normal hit check only
    // finds boxes that are entered from outside.
    private void hitAdjacentTarget() {
        Vec3 start = position(), way = getDeltaMovement();
        Vec3 eyes = getOwner() instanceof LivingEntity shooter
                        && shooter.getEyePosition().closerThan(start, REACH_OF_HAND)
                ? shooter.getEyePosition()
                : start;
        List<Entity> near =
                new ArrayList<>(level().getEntities(this, new AABB(eyes, start).inflate(WIDER), this::canHitEntity));
        near.sort(Comparator.comparingDouble(
                one -> one.getBoundingBox().getCenter().subtract(eyes).dot(way)));
        for (Entity one : near) {
            AABB body = one.getBoundingBox().inflate(WIDER);
            boolean before = body.getCenter().subtract(eyes).dot(way) > 0.0;
            if (before
                    && canHitEntity(one)
                    && (body.contains(eyes)
                            || body.contains(start)
                            || body.clip(eyes, start).isPresent())) {
                HitResult hit = new EntityHitResult(one, start);
                if (!EventHooks.onProjectileImpact(this, hit)) {
                    hitTargetOrDeflectSelf(hit);
                }
                if (isRemoved()) {
                    return;
                }
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < SEEN_FROM * SEEN_FROM;
    }

    protected static void land(Runnable effect) {
        landing++;
        try {
            effect.run();
        } finally {
            landing--;
        }
    }

    static boolean isFlying(DamageSource source) {
        return landing > 0 || source.getDirectEntity() instanceof Projectile;
    }

    protected final void flyOn() {
        HitResult next = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (next.getType() != HitResult.Type.MISS && !EventHooks.onProjectileImpact(this, next)) {
            hitTargetOrDeflectSelf(next);
        }
    }
}
