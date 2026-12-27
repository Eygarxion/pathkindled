package com.pathkindled.summon;

import com.pathkindled.combat.Barriers;
import com.pathkindled.combat.PathkindledEntities;
import com.pathkindled.combat.Targeting;
import com.pathkindled.kit.Cast;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.Param;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;

public final class GuardianAngel extends Called {
    public static final float WIDTH = 0.9F, HEIGHT = 2.7F;
    private static final double WINGS = 3.0;
    private static final int RENEWS = 5;
    private static final double AWAY = 1.55, ABOVE = 0.4;
    private static final float[] PLACES = {40.0F, -40.0F, 65.0F, -65.0F, 95.0F, -95.0F};
    private static final double LOST = 9.0;

    private Cast cast;
    private List<Player> kept = List.of();
    private long leaves;
    private float faces;
    private float place = PLACES[0];

    public GuardianAngel(EntityType<? extends GuardianAngel> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public static GuardianAngel call(Cast cast, List<Player> kept) {
        Player owner = cast.player;
        cast.level
                .getEntitiesOfClass(
                        GuardianAngel.class, owner.getBoundingBox().inflate(64.0), old -> old.isOwnedBy(owner))
                .forEach(GuardianAngel::go);
        GuardianAngel angel = PathkindledEntities.GUARDIAN_ANGEL.get().create(cast.level);
        angel.belongTo(owner);
        angel.riseAt(cast.level.getGameTime());
        angel.cast = cast;
        angel.kept = List.copyOf(kept);
        angel.leaves = cast.level.getGameTime() + cast.ticks(Param.SHELTER_TIME);
        angel.faces = owner.getYRot();
        angel.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(1.0, cast.amount(Param.VIGOR)));
        angel.setHealth(angel.getMaxHealth());
        angel.choose(owner);
        Vec3 at = angel.goal(owner);
        angel.moveTo(at.x, at.y, at.z, angel.faces, 0.0F);
        angel.turn();
        cast.level.addFreshEntity(angel);
        angel.shelter();
        return angel;
    }

    @Override
    protected void customServerAiStep() {
        Player owner = owner();
        if (owner == null || level().getGameTime() >= leaves) {
            go();
            return;
        }
        faces = Mth.rotLerp(0.12F, faces, owner.getYRot());
        if (tickCount % 10 == 0) {
            choose(owner);
            standInTheWay();
        }
        if (tickCount % RENEWS == 0) {
            shelter();
        }
        Vec3 goal = goal(owner), way = goal.subtract(position());
        if (way.lengthSqr() > LOST * LOST) {
            moveTo(goal.x, goal.y, goal.z, faces, 0.0F);
        } else {
            setPos(position().add(way.scale(0.28)));
        }
        turn();
    }

    private Vec3 goal(Player owner) {
        return spot(owner, place);
    }

    private Vec3 spot(Player owner, float turned) {
        return owner.position()
                .add(Vec3.directionFromRotation(0.0F, faces + 180.0F + turned).scale(AWAY))
                .add(0.0, ABOVE, 0.0);
    }

    private void choose(Player owner) {
        if (!fits(owner, place)) {
            for (float other : PLACES) {
                if (fits(owner, other)) {
                    place = other;
                    return;
                }
            }
        }
    }

    private boolean fits(Player owner, float turned) {
        Vec3 at = spot(owner, turned);
        return level().noBlockCollision(this, getDimensions(getPose()).makeBoundingBox(at))
                && Targeting.isVisible(owner, owner.getEyePosition(), at.add(0.0, HEIGHT / 2.0, 0.0));
    }

    private void turn() {
        setYRot(faces);
        setYHeadRot(faces);
        setYBodyRot(faces);
    }

    private void shelter() {
        for (Player ally : kept) {
            if (ally.isAlive() && ally.level() == level()) {
                cast.shelter(ally, RENEWS + 1);
            }
        }
    }

    private void standInTheWay() {
        level().getEntitiesOfClass(
                        Mob.class,
                        getBoundingBox().inflate(12.0),
                        mob -> mob instanceof Enemy
                                && mob.getTarget() instanceof Player hunted
                                && kept.contains(hunted)
                                && mob.distanceToSqr(this) < mob.distanceToSqr(hunted)
                                && mob.canAttack(this))
                .forEach(mob -> mob.setTarget(this));
    }

    private void go() {
        if (!isRemoved()) {
            Fx.ANGEL_LEAVES.at((ServerLevel) level(), position(), yBodyRot, 1.0, 26);
            discard();
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            Fx.ANGEL_FALLS.at(level, position(), yBodyRot, 1.0, 34);
            kept.forEach(ally -> Barriers.end(ally, cast));
        }
    }

    @Override
    protected void tickDeath() {
        if (!level().isClientSide() && !isRemoved()) {
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void heal(float amount) {}

    // deprecated for callers only, overriding it is fine
    @Override
    @SuppressWarnings("deprecation")
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean canDrownInFluidType(FluidType fluid) {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(WINGS, 1.5, WINGS);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_CLUSTER_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }
}
