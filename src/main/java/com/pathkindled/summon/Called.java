package com.pathkindled.summon;

import com.pathkindled.combat.Targeting;
import com.pathkindled.kit.Fx;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.PlayerTeam;

public abstract class Called extends PathfinderMob implements OwnableEntity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(Called.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Long> BEGINS =
            SynchedEntityData.defineId(Called.class, EntityDataSerializers.LONG);
    public static Predicate<UUID> looksThrough = owner -> false;

    private Player owner;

    protected Called(EntityType<? extends Called> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty()).define(BEGINS, 0L);
    }

    @Override
    public void tick() {
        Fx.by(getOwner(), () -> super.tick());
    }

    void belongTo(Player owner) {
        this.owner = owner;
        entityData.set(OWNER, Optional.of(owner.getUUID()));
    }

    @Override
    public UUID getOwnerUUID() {
        return entityData.get(OWNER).orElse(null);
    }

    @Override
    public Player getOwner() {
        return owner != null ? owner : getOwnerUUID() == null ? null : level().getPlayerByUUID(getOwnerUUID());
    }

    Player owner() {
        Player who = getOwner();
        return who != null && !who.isRemoved() && who.isAlive() && who.level() == level() ? who : null;
    }

    @Override
    public PlayerTeam getTeam() {
        Player who = getOwner();
        return who != null ? who.getTeam() : super.getTeam();
    }

    public boolean isOwnedBy(Entity entity) {
        return entity instanceof Player && entity.getUUID().equals(getOwnerUUID());
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return isOwnedBy(other)
                || other instanceof Called called
                        && called.getOwnerUUID() != null
                        && called.getOwnerUUID().equals(getOwnerUUID())
                || super.isAlliedTo(other);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity from = source.getEntity();
        return !(from != null && isAlliedTo(from))
                && !(from instanceof Player attacker && !Targeting.mayFight(attacker, getOwner()))
                && super.hurt(source, amount);
    }

    public void riseAt(long time) {
        entityData.set(BEGINS, time);
    }

    public float risen(float partial) {
        return level().getGameTime() - entityData.get(BEGINS) + partial;
    }

    @Override
    public boolean isPickable() {
        return super.isPickable()
                && !(level().isClientSide() && getOwnerUUID() != null && looksThrough.test(getOwnerUUID()));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    @Override
    public boolean isSunBurnTick() {
        return false;
    }

    @Override
    public boolean saveAsPassenger(CompoundTag tag) {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
        if (!isOwnedBy(other)) {
            super.doPush(other);
        }
    }
}
