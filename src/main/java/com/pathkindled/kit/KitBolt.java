package com.pathkindled.kit;

import com.pathkindled.combat.AbilityProjectile;
import com.pathkindled.combat.PathkindledEntities;
import com.pathkindled.combat.Targeting;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class KitBolt extends AbilityProjectile {
    public enum Look {
        BODKIN,
        MARK_ARROW,
        GALE,
        FIREBALL,
        FROST_LANCE,
        SKULL,
        BONE_ARROW,
        AXE,
        SWIFT_ARROW,
        FAR_ARROW,
        RAPID_BOLT,
        BLAST_BOLT,
        PAGE,
        ARCANE,
        GLYPH,
        WISP,
        DAWN,
        ROCK,
        NIGHT_BLADE,
        MOON_WAVE,
        THORN_ARROW,
        STAR_ARROW,
        SCARAB,
        SIEGE_BALL,
        VERDICT_PAGE
    }

    private static final EntityDataAccessor<Byte> LOOK =
            SynchedEntityData.defineId(KitBolt.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> FLAVOR =
            SynchedEntityData.defineId(KitBolt.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(KitBolt.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<ItemStack> CARRIED =
            SynchedEntityData.defineId(KitBolt.class, EntityDataSerializers.ITEM_STACK);

    private int life = 40;
    private int pierce;
    private double gravity;
    private LivingEntity homing;
    private Predicate<LivingEntity> reaches = entity -> true;
    private BiConsumer<KitBolt, LivingEntity> onHit = (bolt, victim) -> {};
    private BiConsumer<KitBolt, Vec3> onEnd = (bolt, where) -> {};
    private Set<UUID> struck = new HashSet<>();
    private boolean ended;
    private LivingEntity met;

    public KitBolt(EntityType<? extends KitBolt> type, Level level) {
        super(type, level);
    }

    KitBolt(Player owner, Look look, Flavor flavor, Cast cast) {
        this(owner, look, flavor);
        this.pierce = cast.count(Param.PIERCE);
        this.onHit = (bolt, victim) -> cast.hit(victim, Param.DAMAGE, 1.0, bolt.cameFrom(victim));
    }

    public KitBolt(Player owner, Look look, Flavor flavor) {
        super(PathkindledEntities.KIT_BOLT.get(), owner);
        entityData.set(LOOK, (byte) look.ordinal());
        entityData.set(FLAVOR, (byte) flavor.ordinal());
        this.reaches = victim -> Targeting.isEnemy(owner, victim);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LOOK, (byte) 0)
                .define(FLAVOR, (byte) 0)
                .define(SIZE, 1.0F)
                .define(CARRIED, ItemStack.EMPTY);
    }

    public Look look() {
        return Look.values()[entityData.get(LOOK)];
    }

    public Flavor flavor() {
        return Flavor.values()[entityData.get(FLAVOR)];
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public ItemStack carried() {
        return entityData.get(CARRIED);
    }

    public KitBolt carries(ItemStack thing) {
        entityData.set(CARRIED, thing.copyWithCount(1));
        return this;
    }

    public KitBolt size(double size) {
        entityData.set(SIZE, (float) size);
        return this;
    }

    public KitBolt life(int ticks) {
        life = ticks;
        return this;
    }

    public KitBolt pierce(int targets) {
        pierce = targets;
        return this;
    }

    public KitBolt gravity(double gravity) {
        this.gravity = gravity;
        return this;
    }

    public KitBolt homing(LivingEntity target) {
        homing = target;
        return this;
    }

    public KitBolt sharing(Set<UUID> struck) {
        this.struck = struck;
        return this;
    }

    public KitBolt onHit(BiConsumer<KitBolt, LivingEntity> effect) {
        onHit = effect;
        return this;
    }

    public KitBolt onEnd(BiConsumer<KitBolt, Vec3> effect) {
        onEnd = effect;
        return this;
    }

    public KitBolt shoot(Player from, double blocksPerTick, double turn) {
        Vec3 look = Vec3.directionFromRotation(from.getXRot(), (float) (from.getYRot() + turn));
        Vec3 side = Vec3.directionFromRotation(0.0F, from.getYRot() + 90.0F);
        setPos(from.getEyePosition().add(look.scale(0.5)).add(side.scale(0.25)).add(0.0, -0.22, 0.0));
        Vec3 goal = from.getEyePosition().add(look.scale(18.0));
        return launch(goal.subtract(position()).normalize().scale(blocksPerTick));
    }

    public KitBolt launch(Vec3 movement) {
        setDeltaMovement(movement);
        double level = Math.sqrt(movement.x * movement.x + movement.z * movement.z);
        setYRot((float) Math.toDegrees(Math.atan2(movement.x, movement.z)));
        setXRot((float) Math.toDegrees(Math.atan2(movement.y, level)));
        yRotO = getYRot();
        xRotO = getXRot();
        level().addFreshEntity(this);
        return this;
    }

    @Override
    protected double getDefaultGravity() {
        return gravity;
    }

    @Override
    public void tick() {
        if (!level().isClientSide()) {
            if (homing != null && homing.isAlive() && homing.level() == level()) {
                double speed = getDeltaMovement().length();
                Vec3 to = homing.position()
                        .add(0.0, homing.getBbHeight() * 0.6, 0.0)
                        .subtract(position())
                        .normalize();
                setDeltaMovement(getDeltaMovement()
                        .normalize()
                        .scale(0.7)
                        .add(to.scale(0.3))
                        .normalize()
                        .scale(speed));
                hasImpulse = true;
            }
            if (tickCount > life || getOwner() == null || getOwner().isRemoved()) {
                end(position());
                return;
            }
        }
        super.tick();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return target instanceof LivingEntity victim
                && super.canHitEntity(target)
                && reaches.test(victim)
                && !struck.contains(target.getUUID());
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level() instanceof ServerLevel
                && !ended
                && result.getEntity() instanceof LivingEntity victim
                && struck.add(victim.getUUID())) {
            met = victim;
            land(() -> onHit.accept(this, victim));
            if (pierce-- <= 0) {
                end(meets(victim));
            } else {
                flyOn();
            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide()) {
            end(result.getLocation());
        }
    }

    public Vec3 cameFrom(LivingEntity victim) {
        return victim == met ? position().subtract(getDeltaMovement()) : null;
    }

    private Vec3 meets(LivingEntity victim) {
        AABB body = victim.getBoundingBox().inflate(0.1);
        Vec3 from = position(), way = getDeltaMovement();
        return body.contains(from)
                ? from
                : body.clip(from, from.add(way))
                        .orElse(new Vec3(
                                Mth.clamp(from.x, body.minX, body.maxX),
                                Mth.clamp(from.y, body.minY, body.maxY),
                                Mth.clamp(from.z, body.minZ, body.maxZ)));
    }

    private void end(Vec3 where) {
        if (!ended) {
            ended = true;
            land(() -> onEnd.accept(this, where));
            discard();
        }
    }
}
