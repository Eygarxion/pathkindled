package com.pathkindled.summon;

import com.pathkindled.combat.Targeting;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Helper extends Called {
    public enum Kind {
        SPIRIT_WOLF(0.8F, 1.1F, 0.36, 16, 2.0, 1.0, 1.0, 2.0, 16),
        SPIRIT_BEAR(1.9F, 2.3F, 0.31, 28, 6.0, 1.0, 1.0, 3.2, 42),
        BONE_ARCHER(0.6F, 1.95F, 0.29, 32, 2.0, 1.0, 1.0, 0.0, 26),
        GHOUL(0.7F, 1.7F, 0.33, 18, 2.0, 1.0, 1.0, 2.0, 20),
        GRAVE_GUARD(0.8F, 2.1F, 0.27, 40, 12.0, 1.0, 1.6, 2.4, 28);
        public final float width, height;
        final double speed;
        final int pace;
        final double armor;
        final double damage, health;
        final double reach;
        public final int rise;

        Kind(
                float width,
                float height,
                double speed,
                int pace,
                double armor,
                double damage,
                double health,
                double reach,
                int rise) {
            this.width = width;
            this.height = height;
            this.speed = speed;
            this.pace = pace;
            this.armor = armor;
            this.damage = damage;
            this.health = health;
            this.reach = reach;
            this.rise = rise;
        }

        public boolean isSpirit() {
            return this == SPIRIT_WOLF || this == SPIRIT_BEAR;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Act {
        BITE(5),
        SNAP(5),
        HOWL(0),
        SWIPE_RIGHT(9),
        SWIPE_LEFT(9),
        SLAM(13),
        LOOSE(0),
        CLAW_RIGHT(5),
        CLAW_LEFT(5),
        SMASH(10),
        SHOVE(9),
        TAUNT(0);

        public final int hit;

        Act(int hit) {
            this.hit = hit;
        }

        public String clip() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final int DRAW = 14;
    private static final byte ACT_EVENT = 100;
    public static BiConsumer<Helper, Act> heard = (helper, act) -> {};

    private static final EntityDataAccessor<Boolean> AIMING =
            SynchedEntityData.defineId(Helper.class, EntityDataSerializers.BOOLEAN);
    private static final double LEASH = 26.0;
    private static final int HOWLS = 14;
    private static final double SLIPS = 1.4;

    private final Kind kind;
    private String ability = "";
    private long until;
    private Fight fight;
    private LivingEntity ordered;
    private long orderEnds;
    private int stuck;
    private int howls;
    private Act act;
    private int actAt;
    private int aimed;
    private float going, goingBefore, stride, strideBefore;

    public Helper(EntityType<? extends Helper> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
    }

    public static AttributeSupplier.Builder attributes(Kind kind) {
        return Mob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, kind.speed)
                .add(Attributes.ARMOR, kind.armor)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind == Kind.SPIRIT_BEAR || kind == Kind.GRAVE_GUARD ? 0.8 : 0.2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AIMING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        fight = new Fight();
        goalSelector.addGoal(1, fight);
        goalSelector.addGoal(2, new Follow());
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    public boolean stands() {
        return risen(0.0F) >= kind.rise;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || !stands();
    }

    void belongTo(Player owner, String ability, long until) {
        belongTo(owner);
        this.ability = ability;
        this.until = until;
    }

    public Kind kind() {
        return kind;
    }

    public String ability() {
        return ability;
    }

    public long until() {
        return until;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isAlliedTo(target) && super.canAttack(target);
    }

    @Override
    public void setTarget(LivingEntity target) {
        super.setTarget(target == null || !isAlliedTo(target) ? target : null);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            goingBefore = going;
            strideBefore = stride;
            double x = getX() - xo, z = getZ() - zo, way = Math.sqrt(x * x + z * z);
            float front = yBodyRot * Mth.DEG_TO_RAD;
            going = Mth.lerp(
                    0.4F,
                    going,
                    way > 1.5 ? 0.0F : (float) (-Mth.sin(front) * x + Mth.cos(front) * z < 0.0 ? -way : way));
            stride += going;
            aimed = isAiming() ? aimed + 1 : 0;
            if (act != null && tickCount - actAt > 60) {
                act = null;
            }
        }
    }

    private double call;
    private int callUntil;

    public void call(LivingEntity target, double share, int ticks) {
        ordered = target;
        orderEnds = level().getGameTime() + ticks;
        setTarget(target);
        call = share;
        callUntil = tickCount + ticks;
    }

    double answersCall() {
        double share = tickCount <= callUntil ? call : 0.0;
        call = 0.0;
        return share;
    }

    private void show(Act act) {
        this.act = act;
        actAt = tickCount;
        level().broadcastEntityEvent(this, (byte) (ACT_EVENT + act.ordinal()));
    }

    @Override
    public void handleEntityEvent(byte event) {
        int index = event - ACT_EVENT;
        if (index < 0 || index >= Act.values().length) {
            super.handleEntityEvent(event);
            return;
        }
        act = Act.values()[index];
        actAt = tickCount;
        heard.accept(this, act);
    }

    public Act act() {
        return act;
    }

    public float actAge(float partial) {
        return tickCount - actAt + partial;
    }

    public float aimed(float partial) {
        return aimed == 0 ? 0.0F : aimed + partial;
    }

    public float going(float partial) {
        return Mth.lerp(partial, goingBefore, going);
    }

    public float stride(float partial) {
        return Mth.lerp(partial, strideBefore, stride);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.4);
    }

    @Override
    protected void customServerAiStep() {
        Player owner = owner();
        if (owner == null) {
            discard();
            return;
        }
        if (tickCount % 5 == 0) {
            setTarget(choose(owner));
        }
        if (kind == Kind.GRAVE_GUARD && tickCount % 40 == 0) {
            taunt(owner);
        }
        super.customServerAiStep();
    }

    void order(LivingEntity target, int ticks) {
        ordered = target;
        orderEnds = level().getGameTime() + ticks;
        setTarget(target);
        if (kind == Kind.SPIRIT_WOLF && stands()) {
            howls = HOWLS;
            show(Act.HOWL);
            Fx.HUNTING_HOWL.on((ServerLevel) level(), this, 1.0, 34, 1);
        }
    }

    private boolean fits(Player owner, LivingEntity target) {
        return target != null
                && target.isAlive()
                && target.level() == level()
                && Targeting.isEnemy(owner, target)
                && canAttack(target)
                && target.distanceToSqr(owner) < LEASH * LEASH
                && !(target instanceof Player player && (player.isCreative() || !owner.canHarmPlayer(player)));
    }

    private LivingEntity choose(Player owner) {
        if (ordered != null) {
            if (level().getGameTime() < orderEnds && fits(owner, ordered)) {
                return ordered;
            }
            ordered = null;
        }
        LivingEntity hunted = Summons.hunted(owner), hunter = owner.getLastHurtByMob();
        if (fits(owner, hunted)) {
            return hunted;
        }
        if (hunter != null && owner.tickCount - owner.getLastHurtByMobTimestamp() < 160 && fits(owner, hunter)) {
            return hunter;
        }
        LivingEntity mine = getLastHurtByMob();
        if (mine != null && tickCount - getLastHurtByMobTimestamp() < 160 && fits(owner, mine)) {
            return mine;
        }
        if (getTarget() != null && fits(owner, getTarget())) {
            return getTarget();
        }
        if (!kind.isSpirit()) {
            return level()
                    .getEntitiesOfClass(
                            Mob.class,
                            owner.getBoundingBox().inflate(10.0),
                            mob -> mob instanceof Enemy
                                    && !mob.isInvisible()
                                    && fits(owner, mob)
                                    && getSensing().hasLineOfSight(mob))
                    .stream()
                    .min(Comparator.comparingDouble(this::distanceToSqr))
                    .orElse(null);
        }
        return null;
    }

    private void taunt(Player owner) {
        List<Mob> drawn = level().getEntitiesOfClass(
                        Mob.class, getBoundingBox().inflate(7.0), mob -> mob.getTarget() == owner && fits(owner, mob));
        drawn.forEach(mob -> mob.setTarget(this));
        if (!drawn.isEmpty() && !fight.busy()) {
            show(Act.TAUNT);
        }
    }

    void strike(LivingEntity victim) {
        Player owner = owner();
        if (owner != null && (fits(owner, victim) || victim == getTarget()) && !isAlliedTo(victim)) {
            Summons.strike(this, owner, victim);
        }
    }

    private Act blow(int number) {
        return switch (kind) {
            case SPIRIT_WOLF -> number % 2 == 0 ? Act.BITE : Act.SNAP;
            case SPIRIT_BEAR -> number % 3 == 2 ? Act.SLAM : number % 3 == 0 ? Act.SWIPE_RIGHT : Act.SWIPE_LEFT;
            case GHOUL -> number % 2 == 0 ? Act.CLAW_RIGHT : Act.CLAW_LEFT;
            default -> number % 2 == 0 ? Act.SMASH : Act.SHOVE;
        };
    }

    private boolean reaches(LivingEntity target, double farther) {
        double out = kind.reach - 0.6 + farther;
        return getBoundingBox().inflate(out, 0.6 + farther * 0.5, out).intersects(target.getBoundingBox());
    }

    private void land(LivingEntity target) {
        if (target.level() != level() || !reaches(target, SLIPS)) {
            return;
        }
        if (target.isAlive() && getSensing().hasLineOfSight(target)) {
            strike(target);
        }
        if (kind == Kind.SPIRIT_BEAR) {
            level().getEntitiesOfClass(
                            LivingEntity.class, target.getBoundingBox().inflate(2.5), near -> near != target)
                    .forEach(near -> {
                        if (owner() != null && fits(owner(), near)) {
                            strike(near);
                        }
                    });
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide()) {
            Summons.fell(this, source.getEntity() instanceof LivingEntity killer ? killer : null);
        }
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= 12 && !level().isClientSide() && !isRemoved()) {
            remove(RemovalReason.KILLED);
        }
    }

    public boolean isAiming() {
        return entityData.get(AIMING);
    }

    public Flavor flavor() {
        return kind.isSpirit() ? Flavor.SPIRIT : Flavor.BONE;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (kind) {
            case SPIRIT_WOLF -> SoundEvents.WOLF_PANT;
            case SPIRIT_BEAR -> SoundEvents.POLAR_BEAR_AMBIENT;
            case GHOUL -> SoundEvents.HUSK_AMBIENT;
            default -> SoundEvents.SKELETON_AMBIENT;
        };
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return switch (kind) {
            case SPIRIT_WOLF -> SoundEvents.WOLF_HURT;
            case SPIRIT_BEAR -> SoundEvents.POLAR_BEAR_HURT;
            case GHOUL -> SoundEvents.HUSK_HURT;
            default -> SoundEvents.SKELETON_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return kind.isSpirit() ? SoundEvents.ALLAY_DEATH : SoundEvents.SKELETON_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos at, BlockState block) {
        if (kind == Kind.SPIRIT_BEAR || kind == Kind.GRAVE_GUARD) {
            super.playStepSound(at, block);
        }
    }

    private final class Fight extends Goal {
        private int rest, path, blows, left, drawn;
        private LivingEntity struck;

        Fight() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        boolean busy() {
            return struck != null;
        }

        @Override
        public boolean canUse() {
            return struck != null || getTarget() != null && getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            path = 0;
        }

        @Override
        public void stop() {
            struck = null;
            drawn = 0;
            entityData.set(AIMING, false);
            getNavigation().stop();
        }

        @Override
        public void tick() {
            rest--;
            path--;
            if (struck != null) {
                meet();
                return;
            }
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            getLookControl().setLookAt(target, 40.0F, 40.0F);
            if (howls > 0) {
                howls--;
                getNavigation().stop();
                return;
            }
            boolean sees = getSensing().hasLineOfSight(target);
            if (kind == Kind.BONE_ARCHER) {
                shootAt(target, sees);
            } else if (!reaches(target, 0.0)) {
                go(target);
            } else {
                getNavigation().stop();
                if (rest <= 0 && sees) {
                    Act next = blow(blows++);
                    rest = kind.pace;
                    struck = target;
                    left = next.hit;
                    show(next);
                }
            }
        }

        private void meet() {
            getLookControl().setLookAt(struck, 60.0F, 40.0F);
            getNavigation().stop();
            if (left == 3 && onGround() && (kind == Kind.SPIRIT_WOLF || kind == Kind.GHOUL)) {
                Vec3 way = struck.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                double gap = way.length() - (getBbWidth() + struck.getBbWidth()) / 2.0;
                if (gap > 0.2) {
                    way = way.normalize().scale(Math.min(0.5, gap * 0.4));
                    setDeltaMovement(getDeltaMovement().add(way.x, kind == Kind.SPIRIT_WOLF ? 0.24 : 0.1, way.z));
                }
            }
            if (--left <= 0) {
                LivingEntity victim = struck;
                struck = null;
                land(victim);
            }
        }

        private void shootAt(LivingEntity target, boolean sees) {
            double distance = distanceTo(target);
            boolean inReach = sees && distance < 15.0;
            if (!inReach) {
                go(target);
            } else if (distance < 4.5 && path <= 0) {
                path = 10;
                Vec3 away = position()
                        .subtract(target.position())
                        .multiply(1.0, 0.0, 1.0)
                        .normalize()
                        .scale(5.0)
                        .add(position());
                getNavigation().moveTo(away.x, away.y, away.z, 1.1);
            } else if (distance >= 4.5) {
                getNavigation().stop();
            }
            boolean aims = inReach && rest < DRAW;
            drawn = aims ? drawn + 1 : 0;
            entityData.set(AIMING, aims);
            Player owner = owner();
            if (drawn > DRAW && rest <= 0 && owner != null) {
                rest = kind.pace;
                drawn = 0;
                entityData.set(AIMING, false);
                show(Act.LOOSE);
                Summons.shoot(Helper.this, owner, target);
            }
        }

        private void go(LivingEntity target) {
            if (path <= 0) {
                path = 7;
                getNavigation().moveTo(target, 1.15);
            }
        }
    }

    private final class Follow extends Goal {
        private int path;

        Follow() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return owner() != null && getTarget() == null && distanceToSqr(owner()) > 36.0;
        }

        @Override
        public boolean canContinueToUse() {
            return owner() != null && getTarget() == null && distanceToSqr(owner()) > 9.0;
        }

        @Override
        public void start() {
            path = 0;
            stuck = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            Player owner = owner();
            getLookControl().setLookAt(owner, 20.0F, 20.0F);
            if (--path <= 0) {
                path = 5;
                double far = distanceToSqr(owner);
                boolean moving = getNavigation().moveTo(owner, far > 144.0 ? 1.35 : far > 56.0 ? 1.0 : 0.65);
                stuck = moving && getDeltaMovement().horizontalDistanceSqr() > 1.0E-4 ? 0 : stuck + 1;
                if (stuck > 8 && Summons.comeTo(Helper.this, owner)) {
                    stuck = 0;
                }
            }
        }
    }
}
