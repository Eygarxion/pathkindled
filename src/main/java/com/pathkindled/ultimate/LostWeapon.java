package com.pathkindled.ultimate;

import com.pathkindled.combat.PathkindledEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// An ultimate weapon on the ground. It is no item to the game, so no hopper, mob or magnet can take it.
public final class LostWeapon extends Entity {
    private static final EntityDataAccessor<ItemStack> WEAPON =
            SynchedEntityData.defineId(LostWeapon.class, EntityDataSerializers.ITEM_STACK);
    private static final int WAIT = 30;
    private int wait = WAIT;
    private @Nullable ItemEntity thrown;

    public LostWeapon(EntityType<? extends LostWeapon> type, Level level) {
        super(type, level);
    }

    public static LostWeapon of(Level level, Entity thrown, ItemStack stack) {
        LostWeapon weapon = new LostWeapon(PathkindledEntities.LOST_WEAPON.get(), level);
        weapon.entityData.set(WEAPON, stack.copy());
        weapon.setPos(thrown.position());
        weapon.setDeltaMovement(thrown.getDeltaMovement());
        weapon.setGlowingTag(true);
        weapon.thrown = thrown instanceof ItemEntity item ? item : null;
        return weapon;
    }

    public ItemStack weapon() {
        return entityData.get(WEAPON);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WEAPON, ItemStack.EMPTY);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ItemStack.parse(registryAccess(), tag.getCompound("Weapon")).ifPresent(stack -> entityData.set(WEAPON, stack));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (!weapon().isEmpty()) {
            tag.put("Weapon", weapon().save(registryAccess()));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (weapon().isEmpty() || onlyForShow())) {
            discard();
            return;
        }
        wait = Math.max(0, wait - 1);
        if (isInWater() || isInLava()) {
            Vec3 way = getDeltaMovement();
            setDeltaMovement(way.x * 0.95, way.y < 0.06 ? way.y + 0.005 : way.y, way.z * 0.95);
        } else {
            applyGravity();
        }
        if (!level().isClientSide()
                && !level().noCollision(this, getBoundingBox().deflate(1.0E-7))) {
            moveTowardsClosestSpace(getX(), (getBoundingBox().minY + getBoundingBox().maxY) / 2.0, getZ());
        }
        move(MoverType.SELF, getDeltaMovement());
        BlockPos below = getBlockPosBelowThatAffectsMyMovement();
        double slows = onGround() ? level().getBlockState(below).getFriction(level(), below, this) * 0.98 : 0.98;
        setDeltaMovement(getDeltaMovement().multiply(slows, 0.98, slows));
    }

    // Whoever is given an item by a command also sees a copy of it fly to him. The game ages that copy to its last
    // tick,
    // but only after it was thrown.
    private boolean onlyForShow() {
        boolean show = thrown != null && thrown.getAge() > 0;
        thrown = null;
        return show;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04;
    }

    @Override
    public void playerTouch(Player player) {
        if (wait == 0
                && player instanceof ServerPlayer
                && UltimateBond.owner(weapon())
                        .filter(owner -> owner.is(player))
                        .isPresent()
                && player.getInventory().add(weapon().copy())) {
            player.take(this, 1);
            discard();
        }
    }

    @Override
    protected void onBelowWorld() {
        if (level() instanceof ServerLevel server && !weapon().isEmpty()) {
            UltimateBond.sendHome(server.getServer(), weapon().copy());
        }
        super.onBelowWorld();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public Component getName() {
        return hasCustomName() ? getCustomName() : weapon().getHoverName();
    }

    // The color of the outline.
    @Override
    public int getTeamColor() {
        Ultimate kind = UltimateWeapons.of(weapon());
        return kind == null ? super.getTeamColor() : kind.color();
    }
}
