package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.kit.Fx;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class SpectralDagger extends AbilityProjectile {
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(
            Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "blade_volley"));
    private static final EntityDataAccessor<Byte> LOOK =
            SynchedEntityData.defineId(SpectralDagger.class, EntityDataSerializers.BYTE);
    private static final double RICOCHET_RANGE = 8.0;

    private float damage;
    private int pierce;
    private int ricochets;
    private int lifetimeTicks = 14;
    private float followUpFactor = 1.0F;
    private ResourceKey<DamageType> damageType = DAMAGE_TYPE;
    private Consumer<LivingEntity> onHurt = target -> {};
    private Set<UUID> alreadyHit = new HashSet<>();
    private final Set<UUID> touched = new HashSet<>();

    public SpectralDagger(EntityType<? extends SpectralDagger> type, Level level) {
        super(type, level);
    }

    public SpectralDagger(LivingEntity owner, AbilityParameters parameters, Set<UUID> alreadyHit) {
        super(PathkindledEntities.SPECTRAL_DAGGER.get(), owner);
        this.damage = parameters.damage;
        this.pierce = parameters.pierce;
        this.ricochets = parameters.ricochets;
        this.alreadyHit = alreadyHit;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LOOK, (byte) 0);
    }

    public SpectralDagger configure(
            int look, int lifetimeTicks, float followUpFactor, ResourceKey<DamageType> damageType) {
        entityData.set(LOOK, (byte) look);
        this.lifetimeTicks = lifetimeTicks;
        this.followUpFactor = followUpFactor;
        this.damageType = damageType;
        return this;
    }

    public SpectralDagger onHurt(Consumer<LivingEntity> effect) {
        this.onHurt = effect;
        return this;
    }

    public int look() {
        return entityData.get(LOOK);
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount > lifetimeTicks) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !touched.contains(target.getUUID());
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        Entity target = result.getEntity();
        Entity owner = getOwner();
        touched.add(target.getUUID());
        DamageSource source = new DamageSource(
                level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(damageType),
                this,
                owner);
        if (alreadyHit.add(target.getUUID()) && target.hurt(source, damage)) {
            if (target instanceof LivingEntity living) {
                onHurt.accept(living);
            }
            struck(level);
        }
        if (pierce > 0 || ricochets > 0) {
            damage *= followUpFactor;
        }
        if (pierce > 0) {
            pierce--;
            flyOn();
        } else if (ricochets > 0 && turnToward(nextTarget(level, target))) {
            ricochets--;
            flyOn();
        } else {
            discard();
        }
    }

    private void struck(ServerLevel level) {
        Vec3 way = getDeltaMovement().lengthSqr() < 1.0E-6
                ? new Vec3(0.0, 1.0, 0.0)
                : getDeltaMovement().normalize();
        Fx.BLADE_STRIKE.line(level, position(), position().add(way), 1.0, 8, look());
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level() instanceof ServerLevel level) {
            struck(level);
            discard();
        }
    }

    private LivingEntity nextTarget(ServerLevel level, Entity from) {
        if (!(getOwner() instanceof Player owner)) {
            return null;
        }
        return level
                .getEntitiesOfClass(
                        LivingEntity.class,
                        from.getBoundingBox().inflate(RICOCHET_RANGE),
                        entity -> Targeting.isEnemy(owner, entity)
                                && !alreadyHit.contains(entity.getUUID())
                                && !touched.contains(entity.getUUID()))
                .stream()
                .min(Comparator.comparingDouble(from::distanceToSqr))
                .orElse(null);
    }

    private boolean turnToward(LivingEntity target) {
        if (target == null) {
            return false;
        }
        Vec3 direction = target.getEyePosition().subtract(position()).normalize();
        setDeltaMovement(direction.scale(getDeltaMovement().length()));
        tickCount = 0;
        hasImpulse = true;
        return true;
    }
}
