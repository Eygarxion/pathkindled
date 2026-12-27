package com.pathkindled.assassin;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.AbilityParameters;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.Casts;
import com.pathkindled.combat.Dashes;
import com.pathkindled.combat.Modifiers;
import com.pathkindled.combat.Rushes;
import com.pathkindled.combat.SpectralDagger;
import com.pathkindled.combat.Targeting;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.Vfx;
import com.pathkindled.network.AbilityVisualPayload;
import com.pathkindled.skill.Abilities;
import com.pathkindled.skill.Owned;
import com.pathkindled.skill.Skills;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AssassinAbilities {
    public static final float SHADOW_STEP_RANGE = 8.0F;
    public static final int SHADOW_STEP_BONUS_TICKS = 40;
    public static final int SHADOW_RETURN_TICKS = 60;
    public static final int PHANTOM_CUTS_TICKS = 60;
    public static final float FAN_DAMAGE_SHARE = 0.6F;
    public static final float FAN_RANGE = 10.0F;
    private static final int FAN_LIFETIME_TICKS = 6;
    public static final int SMOKE_TICKS = 80;
    public static final float SMOKE_RADIUS = 4.0F;
    public static final int COATING_TICKS = 160;
    public static final int CUTS = 10;
    static final float CUT_INTERVAL_TICKS = 4.4F;
    private static final int CUTS_LEAD_TICKS = 6;
    public static final float CUT_DAMAGE_SHARE = 0.5F;
    public static final float CUTS_RANGE = 10.0F;
    public static final int LOTUS_WAVES = 3;
    private static final int LOTUS_WAVE_INTERVAL_TICKS = 10;
    private static final int LOTUS_LEAD_TICKS = 6;
    private static final double LOTUS_DAGGER_SPEED = 2.0;
    public static final float LOTUS_RADIUS = 7.0F;
    public static final float LOTUS_DAMAGE_SHARE = 1.0F;

    public static final float DART_DAMAGE_SHARE = 0.7F;
    public static final float DART_RANGE = 12.0F;
    private static final int DART_LIFETIME_TICKS = 7;
    public static final double DART_SPLASH_RADIUS = 3.0;
    public static final int CLOUD_INTERVAL_TICKS = 20;
    public static final float CLOUD_WEAKNESS = 0.20F;
    public static final float WALTZ_DAMAGE_SHARE = 0.8F;
    public static final int WALTZ_SPEED_TICKS = 80;
    public static final double WALTZ_SPEED = 0.20;
    public static final double WALTZ_REACH = 1.5;
    private static final double WALTZ_PACE = 2.0, WALTZ_GAP = 1.15;
    public static final int WALTZ_LANDS = 3, WALTZ_TURNS = 14;
    public static final double WALTZ_BEGINS = 120.0;

    public static final ResourceKey<DamageType> DART_DAMAGE = damageType("venom_dart");
    public static final ResourceKey<DamageType> CLOUD_DAMAGE = damageType("plague_cloud");
    public static final ResourceKey<DamageType> WALTZ_DAMAGE = damageType("blade_waltz");
    public static final ResourceKey<DamageType> FAN_DAMAGE = damageType("fan_of_blades");
    public static final ResourceKey<DamageType> CUTS_DAMAGE = damageType("thousand_cuts");
    public static final ResourceKey<DamageType> LOTUS_DAMAGE = damageType("death_lotus");

    private static final ResourceLocation STEALTH_SPEED = Pathkindled.id("stealth_speed");
    private static final ResourceLocation WALTZ_SPEED_ID = Pathkindled.id("blade_waltz");
    static final ResourceLocation PHANTOM_CUTS_SPEED = Pathkindled.id("phantom_cuts");

    private AssassinAbilities() {}

    public static int cutTick(int cut) {
        return CUTS_LEAD_TICKS + Math.round((cut - 1) * CUT_INTERVAL_TICKS);
    }

    private static ResourceKey<DamageType> damageType(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, Pathkindled.id(name));
    }

    public record Numbers(float mana, int cooldownTicks) {}

    public static Numbers numbers(ResourceLocation skill) {
        return switch (skill.getPath()) {
            case "assassin/shadow_step" -> new Numbers(30, 160);
            case "assassin/fan_of_blades" -> new Numbers(35, 140);
            case "assassin/smoke_bomb" -> new Numbers(40, 360);
            case "assassin/venomous_weapons" -> new Numbers(35, 320);
            case "assassin/venom_dart" -> new Numbers(25, 120);
            case "assassin/blade_waltz" -> new Numbers(35, 280);
            case "assassin/plague_cloud" -> new Numbers(90, 1800);
            case "assassin/thousand_cuts" -> new Numbers(90, 1800);
            case "assassin/death_lotus" -> new Numbers(100, 2000);
            default -> null;
        };
    }

    private interface Action {
        boolean run(Player player, AssassinState state);
    }

    static void register() {
        register("shadow_step", AssassinAbilities::shadowStep, AssassinAbilities::shadowReturn);
        register("fan_of_blades", AssassinAbilities::fanOfBlades, null);
        register("smoke_bomb", AssassinAbilities::smokeBomb, null);
        register("venomous_weapons", AssassinAbilities::venomousWeapons, null);
        register("venom_dart", AssassinAbilities::venomDart, null);
        register("blade_waltz", AssassinAbilities::bladeWaltz, null);
        register("plague_cloud", AssassinAbilities::plagueCloud, null);
        register("thousand_cuts", AssassinAbilities::thousandCuts, null);
        register("death_lotus", AssassinAbilities::deathLotus, null);
    }

    private static void register(String name, Action action, Action again) {
        ResourceLocation skill = Assassin.id(name);
        Numbers numbers = numbers(skill);
        Abilities.register(skill, new Abilities.Executor() {
            @Override
            public float resourceCost(Player player) {
                return numbers.mana();
            }

            @Override
            public int cooldownTicks(Player player) {
                return numbers.cooldownTicks();
            }

            @Override
            public boolean execute(Player player) {
                return action.run(player, player.getData(CharacterAttachments.ASSASSIN));
            }

            @Override
            public boolean reactivate(Player player) {
                return again != null && again.run(player, player.getData(CharacterAttachments.ASSASSIN));
            }
        });
    }

    public static Vec3 handPosition(Player player, boolean right) {
        Vec3 look = player.getLookAngle();
        double yaw = Math.toRadians(player.getYRot());
        Vec3 toRight = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
        return player.getEyePosition()
                .add(toRight.scale(right ? 0.35 : -0.35))
                .add(0.0, -0.3, 0.0)
                .add(look.scale(0.3));
    }

    static boolean owns(Player player, String skill) {
        return Skills.rank(player, Assassin.id(skill)) > 0;
    }

    static float weaponDamage(Player player) {
        return (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private static boolean shadowStep(Player player, AssassinState state) {
        Optional<LivingEntity> found = Targeting.enemyInSight(player, SHADOW_STEP_RANGE);
        if (found.isEmpty()) {
            return false;
        }
        LivingEntity target = found.get();
        Optional<Vec3> place = Dashes.placeBehind(player, target);
        if (place.isEmpty()) {
            return false;
        }
        Vec3 origin = player.position();
        float facing = player.getYRot();
        state.stepOrigin = origin;
        state.stepDimension = player.level().dimension();
        moveTo(player, place.get(), target.getEyePosition());
        int now = player.tickCount;
        state.start("step_bonus", now, SHADOW_STEP_BONUS_TICKS);
        state.start("shadow_return", now, SHADOW_RETURN_TICKS);
        if (owns(player, "phantom_cuts")) {
            state.start("phantom_cuts", now, PHANTOM_CUTS_TICKS);
            Modifiers.set(player, Attributes.ATTACK_SPEED, PHANTOM_CUTS_SPEED, AssassinNumbers.PHANTOM_CUTS_SPEED);
        }
        if (player.level() instanceof ServerLevel level) {
            Fx.SHADOW_STEP.from(level, player, origin, facing, 1.0, 16);
            Fx.SHADOW_ARRIVE.on(level, player, 1.0, 9);
        }
        Vfx.animate(player, "shadow_step");
        return true;
    }

    private static boolean shadowReturn(Player player, AssassinState state) {
        if (!owns(player, "shadow_return")
                || !state.active("shadow_return", player.tickCount)
                || state.stepOrigin == null
                || state.stepDimension != player.level().dimension()
                || !Dashes.isFree(player, state.stepOrigin)) {
            return false;
        }
        Vec3 from = player.position();
        float facing = player.getYRot();
        moveTo(player, state.stepOrigin, state.stepOrigin.add(player.getLookAngle()));
        state.end("shadow_return");
        if (player.level() instanceof ServerLevel level) {
            Fx.SHADOW_STEP.from(level, player, from, facing, 1.0, 16);
            Fx.SHADOW_ARRIVE.on(level, player, 1.0, 9);
        }
        Vfx.animate(player, "shadow_step");
        return true;
    }

    private static void moveTo(Player player, Vec3 position, Vec3 lookAt) {
        Vec3 direction = lookAt.subtract(position.add(0.0, player.getEyeHeight(), 0.0));
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float pitch = (float) -Math.toDegrees(
                Math.atan2(direction.y, Math.sqrt(direction.x * direction.x + direction.z * direction.z)));
        Dashes.leaveSaddle(player);
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            serverPlayer.teleportTo(serverPlayer.serverLevel(), position.x, position.y, position.z, yaw, pitch);
        }
        if (player.position().distanceToSqr(position) > 1.0E-4) {
            player.moveTo(position.x, position.y, position.z, yaw, pitch);
        }
        Dashes.hold(player);
        player.resetFallDistance();
    }

    private static boolean fanOfBlades(Player player, AssassinState state) {
        Vfx.animate(player, "fan_of_blades");
        if (player.level() instanceof ServerLevel level) {
            Fx.FAN_SPREAD.on(
                    level, player, 1.0, Casts.WINDUP_TICKS, AssassinNumbers.fanBlades(AssassinNumbers.of(player)));
        }
        Casts.schedule(player, Casts.WINDUP_TICKS, AssassinAbilities::releaseFan);
        return true;
    }

    private static void releaseFan(Player player) {
        Owned owned = AssassinNumbers.of(player);
        int blades = AssassinNumbers.fanBlades(owned);
        float arc = AssassinNumbers.fanArc(owned);
        AbilityParameters parameters = new AbilityParameters();
        parameters.damage = weaponDamage(player) * FAN_DAMAGE_SHARE;
        boolean piercing = owns(player, "piercing_tip");
        boolean ricochet = owns(player, "ricochet_edge");
        Set<UUID> alreadyHit = new HashSet<>();
        for (int index = 0; index < blades; index++) {
            parameters.pierce = piercing ? 1 : 0;
            parameters.ricochets = ricochet && index == blades / 2 ? 1 : 0;
            SpectralDagger blade = new SpectralDagger(player, parameters, alreadyHit)
                    .configure(
                            1,
                            FAN_LIFETIME_TICKS,
                            piercing ? AssassinNumbers.PIERCE_SHARE : AssassinNumbers.RICOCHET_SHARE,
                            FAN_DAMAGE);
            blade.shootFromRotation(
                    player,
                    player.getXRot(),
                    player.getYRot() + (index - (blades - 1) / 2.0F) * arc / (blades - 1),
                    0.0F,
                    1.6F,
                    0.0F);
            blade.setPos(handPosition(player, false));
            player.level().addFreshEntity(blade);
        }
        if (player.level() instanceof ServerLevel level) {
            Fx.FAN_LOOSE.on(level, player, 1.0, 8);
        }
    }

    private static boolean smokeBomb(Player player, AssassinState state) {
        Vfx.animate(player, "smoke_bomb");
        if (player.level() instanceof ServerLevel level) {
            Fx.SMOKE_CAPSULE.on(level, player, 1.0, Casts.WINDUP_TICKS);
        }
        Casts.schedule(player, Casts.WINDUP_TICKS, AssassinAbilities::releaseSmoke);
        return true;
    }

    private static void releaseSmoke(Player player) {
        AssassinState state = player.getData(CharacterAttachments.ASSASSIN);
        Owned owned = AssassinNumbers.of(player);
        float radius = AssassinNumbers.smokeRadius(owned);
        enterStealth(player, state, AssassinNumbers.smokeTicks(owned), AssassinNumbers.SMOKE_SPEED);
        for (Mob mob : player.level()
                .getEntitiesOfClass(
                        Mob.class, player.getBoundingBox().inflate(radius), mob -> mob.getTarget() == player)) {
            mob.setTarget(null);
        }
        if (player.level() instanceof ServerLevel level) {
            Fx.SMOKE_CLOUD.at(level, player.position(), player.getYRot(), radius, 76);
        }
    }

    static void enterStealth(Player player, AssassinState state, int ticks, double speed) {
        if (state.remaining("stealth", player.tickCount) >= ticks) {
            return;
        }
        state.start("stealth", player.tickCount, ticks);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks, 0, false, false, true));
        // invisibility alone would still show armor and held items
        AssassinEffects.visual(player, AbilityVisualPayload.HIDE, ticks);
        if (player.level() instanceof ServerLevel level) {
            Fx.HIDDEN.on(level, player, 1.0, ticks);
        }
        Modifiers.set(player, Attributes.MOVEMENT_SPEED, STEALTH_SPEED, speed);
    }

    static void leaveStealth(Player player, AssassinState state) {
        if (state.active("stealth", player.tickCount)) {
            state.end("stealth");
            player.removeEffect(MobEffects.INVISIBILITY);
            AssassinEffects.visual(player, AbilityVisualPayload.HIDE, 0);
        }
        Modifiers.remove(player, Attributes.MOVEMENT_SPEED, STEALTH_SPEED);
    }

    private static boolean venomousWeapons(Player player, AssassinState state) {
        state.start("coating", player.tickCount, AssassinNumbers.coatingTicks(AssassinNumbers.of(player)));
        state.coatingFresh = true;
        AssassinEffects.visual(
                player, AbilityVisualPayload.COAT, AssassinNumbers.coatingTicks(AssassinNumbers.of(player)));
        if (player.level() instanceof ServerLevel level) {
            Fx.VENOM_COAT.on(level, player, 1.0, AssassinNumbers.coatingTicks(AssassinNumbers.of(player)));
        }
        Vfx.animate(player, "venomous_weapons");
        return true;
    }

    private static boolean thousandCuts(Player player, AssassinState state) {
        Optional<LivingEntity> target = Targeting.enemyInSight(player, CUTS_RANGE);
        if (target.isEmpty()) {
            return false;
        }
        state.cutsTarget = target.get().getUUID();
        state.cutsDone = 0;
        state.cutsDamage = weaponDamage(player);
        state.cutsStart = player.tickCount;
        state.nextCutTick = player.tickCount + cutTick(1);
        if (player.level() instanceof ServerLevel level) {
            Fx.THOUSAND_CUTS.between(level, player, target.get(), 1.0, cutTick(CUTS) + 14, 0);
        }
        Vfx.animate(player, "thousand_cuts");
        return true;
    }

    private static void continueCuts(Player player, AssassinState state, ServerLevel level) {
        if (state.cutsTarget == null || player.tickCount < state.nextCutTick) {
            return;
        }
        if (!(level.getEntity(state.cutsTarget) instanceof LivingEntity target)
                || !target.isAlive()
                || target.distanceToSqr(player) > (CUTS_RANGE + 2.0) * (CUTS_RANGE + 2.0)) {
            state.cutsTarget = null;
            Fx.CUTS_LOST.on(level, player, 1.0, 1);
            Vfx.animate(player, "stop_thousand_cuts");
            return;
        }
        int cut = ++state.cutsDone;
        float damage = state.cutsDamage * CUT_DAMAGE_SHARE;
        boolean last = cut == CUTS;
        float bonus = AssassinNumbers.cutBonus(AssassinNumbers.of(player), cut);
        Afflictions.hurt(level, target, CUTS_DAMAGE, player, damage * (1.0F + bonus));
        Fx.CUT.on(level, target, 1.0, last ? 30 : 11, facing(player, target), cut - 1);
        if (last && owns(player, "lingering_trail")) {
            Afflictions.applyBleed(target, player);
        }
        state.nextCutTick = state.cutsStart + cutTick(cut + 1);
        if (last) {
            state.cutsTarget = null;
        }
    }

    private static boolean deathLotus(Player player, AssassinState state) {
        state.wavesDone = 0;
        state.lotusDamage = weaponDamage(player);
        state.nextWaveTick = player.tickCount + LOTUS_LEAD_TICKS;
        if (player.level() instanceof ServerLevel level) {
            Fx.LOTUS_BLOOM.on(
                    level, player, AssassinNumbers.lotusRadius(AssassinNumbers.of(player)), LOTUS_LEAD_TICKS + 64);
        }
        Vfx.animate(player, "death_lotus");
        return true;
    }

    private static void continueLotus(Player player, AssassinState state, ServerLevel level) {
        if (state.wavesDone >= LOTUS_WAVES || player.tickCount < state.nextWaveTick) {
            return;
        }
        int wave = ++state.wavesDone;
        state.nextWaveTick = player.tickCount + LOTUS_WAVE_INTERVAL_TICKS;
        Owned owned = AssassinNumbers.of(player);
        float radius = AssassinNumbers.lotusRadius(owned);
        float damage = state.lotusDamage * LOTUS_DAMAGE_SHARE;
        List<LivingEntity> targets = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(radius),
                entity -> Targeting.isEnemy(player, entity) && entity.distanceToSqr(player) <= radius * radius);
        for (LivingEntity target : targets) {
            boolean near =
                    target.distanceToSqr(player) <= AssassinNumbers.RING_DISTANCE * AssassinNumbers.RING_DISTANCE;
            float dealt = damage * AssassinNumbers.lotusFactor(owned, near);
            int flight = Math.clamp((int) Math.ceil(target.distanceTo(player) / LOTUS_DAGGER_SPEED), 1, 4);
            Fx.LOTUS_DAGGER.between(level, player, target, 1.0, flight, wave - 1);
            Casts.schedule(player, flight, thrower -> {
                if (target.isAlive() && target.level() == level && Targeting.isEnemy(thrower, target)) {
                    Afflictions.hurt(level, target, LOTUS_DAMAGE, thrower, dealt);
                    Fx.LOTUS_HIT.on(level, target, 1.0, 9, facing(thrower, target), wave);
                }
            });
        }
    }

    private static float facing(Player from, LivingEntity to) {
        return (float) Math.toDegrees(Math.atan2(from.getX() - to.getX(), to.getZ() - from.getZ()));
    }

    private static boolean venomDart(Player player, AssassinState state) {
        Vfx.animate(player, "venom_dart");
        if (player.level() instanceof ServerLevel level) {
            Fx.KUNAI_READY.on(level, player, 1.0, Casts.WINDUP_TICKS);
        }
        Casts.schedule(player, Casts.WINDUP_TICKS, AssassinAbilities::releaseDart);
        return true;
    }

    private static void releaseDart(Player player) {
        Owned owned = AssassinNumbers.of(player);
        AbilityParameters parameters = new AbilityParameters();
        parameters.damage = weaponDamage(player) * DART_DAMAGE_SHARE;
        int stacks = AssassinNumbers.dartStacks(owned);
        int splash = AssassinNumbers.dartSplashStacks(owned);
        SpectralDagger dart = new SpectralDagger(player, parameters, new HashSet<>())
                .configure(2, DART_LIFETIME_TICKS, 1.0F, DART_DAMAGE)
                .onHurt(target -> {
                    Afflictions.applyPoison(target, player, stacks, 0.0F);
                    if (splash > 0) {
                        Targeting.nearest(player, target, DART_SPLASH_RADIUS, 8)
                                .forEach(other -> Afflictions.applyPoison(other, player, splash, 0.0F));
                    }
                    if (target.level() instanceof ServerLevel level) {
                        Fx.KUNAI_HIT.on(
                                level, target, splash > 0 ? DART_SPLASH_RADIUS : 0.4, 22, facing(player, target));
                    }
                });
        dart.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.7F, 0.0F);
        dart.setPos(handPosition(player, false));
        player.level().addFreshEntity(dart);
    }

    private static boolean bladeWaltz(Player player, AssassinState state) {
        Vec3 from = Dashes.start(player), ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
        double free = waltzRoom(player, from, ahead, AssassinNumbers.waltzDistance(AssassinNumbers.of(player)));
        if (free < 1.0 || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        double way = waltzWay(player, level, from, ahead, free);
        Waltz waltz = new Waltz(
                level,
                weaponDamage(player) * WALTZ_DAMAGE_SHARE,
                AssassinNumbers.waltzBleedTicks(AssassinNumbers.of(player)) > 0,
                new HashSet<>());
        Vec3 end = from.add(ahead.scale(way));
        Dashes.onFoot(player, dancer -> {
            if (way < 0.5) {
                waltzTurns(dancer, waltz);
                return;
            }
            Vfx.animate(dancer, "blade_waltz");
            Fx.WALTZ_DASH.from(level, dancer, from, dancer.getYRot(), way, Mth.ceil(way / WALTZ_PACE) + 10);
            Rushes.run(
                    dancer,
                    ahead,
                    way,
                    WALTZ_PACE,
                    (a, b, tick) -> {
                        for (LivingEntity passed : nearWaltz(dancer, level, a, b)) {
                            if (distanceToPath(passed.position(), end, end) > WALTZ_REACH + passed.getBbWidth() / 2.0) {
                                waltz.cut(dancer, passed);
                            }
                        }
                    },
                    there -> waltzTurns(dancer, waltz));
        });
        state.start("blade_waltz", player.tickCount, WALTZ_SPEED_TICKS);
        Modifiers.set(player, Attributes.ATTACK_SPEED, WALTZ_SPEED_ID, WALTZ_SPEED);
        return true;
    }

    private record Waltz(ServerLevel level, float damage, boolean bleeds, Set<LivingEntity> found) {
        void cut(Player dancer, LivingEntity target) {
            if (target.isAlive() && found.add(target)) {
                Afflictions.hurt(level, target, WALTZ_DAMAGE, dancer, damage);
                if (bleeds) {
                    Afflictions.applyBleed(target, dancer);
                }
                Fx.WALTZ_HIT.on(level, target, 1.0, 11, facing(dancer, target));
            }
        }
    }

    private static double waltzRoom(Player player, Vec3 from, Vec3 ahead, double distance) {
        double height = from.y, free = 0.0;
        for (double done = 0.25; done <= distance + 1.0E-6; done += 0.25) {
            Vec3 next = new Vec3(from.x + ahead.x * done, height, from.z + ahead.z * done);
            if (!Dashes.isFree(player, next)) {
                height += 0.6;
                if (!Dashes.isFree(player, new Vec3(next.x, height, next.z))) {
                    break;
                }
            }
            free = done;
        }
        return free;
    }

    private static double waltzWay(Player player, ServerLevel level, Vec3 from, Vec3 ahead, double free) {
        double way = -1.0;
        for (LivingEntity enemy : nearWaltz(player, level, from, from.add(ahead.scale(free)))) {
            double along = enemy.position().subtract(from).dot(ahead);
            if (along > 0.5) {
                way = Math.max(way, Mth.clamp(along - enemy.getBbWidth() / 2.0 - WALTZ_GAP, 0.0, free));
            }
        }
        return way < 0.0 ? free : way;
    }

    private static List<LivingEntity> nearWaltz(Player dancer, ServerLevel level, Vec3 from, Vec3 to) {
        return level.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(from, to).expandTowards(0.0, dancer.getBbHeight(), 0.0).inflate(WALTZ_REACH, 1.0, WALTZ_REACH),
                entity -> Targeting.isEnemy(dancer, entity)
                        && distanceToPath(entity.position(), from, to) <= WALTZ_REACH + entity.getBbWidth() / 2.0);
    }

    private static void waltzTurns(Player player, Waltz waltz) {
        boolean both = player.getOffhandItem().getAttributeModifiers().modifiers().stream()
                .anyMatch(entry -> entry.attribute().value() == Attributes.ATTACK_DAMAGE.value());
        Vfx.animate(player, "waltz_turn");
        Fx.BLADE_WALTZ.on(waltz.level, player, WALTZ_REACH + 0.4, WALTZ_LANDS + WALTZ_TURNS + 7, both ? 2 : 1);
        for (int tick = 1; tick <= WALTZ_TURNS; tick++) {
            double turned = 360.0 * tick / WALTZ_TURNS;
            Casts.schedule(player, WALTZ_LANDS + tick, dancer -> {
                for (LivingEntity target : nearWaltz(dancer, waltz.level, dancer.position(), dancer.position())) {
                    if (comesPast(dancer, target, turned) || both && comesPast(dancer, target, turned - 180.0)) {
                        waltz.cut(dancer, target);
                    }
                }
            });
        }
    }

    private static boolean comesPast(Player dancer, LivingEntity target, double turned) {
        double left = dancer.getYRot() - facing(dancer, target);
        double course = (dancer.getMainArm() == HumanoidArm.LEFT ? -left : left) + WALTZ_BEGINS;
        return Mth.positiveModulo(turned - course, 360.0) < 360.0 / WALTZ_TURNS;
    }

    private static double distanceToPath(Vec3 point, Vec3 from, Vec3 to) {
        double dx = to.x - from.x, dz = to.z - from.z;
        double along = Math.max(
                0.0,
                Math.min(
                        1.0,
                        ((point.x - from.x) * dx + (point.z - from.z) * dz) / Math.max(1.0E-6, dx * dx + dz * dz)));
        return Math.hypot(from.x + along * dx - point.x, from.z + along * dz - point.z);
    }

    private static boolean plagueCloud(Player player, AssassinState state) {
        state.cloudCenter = player.position();
        state.cloudUntil = player.tickCount + AssassinNumbers.cloudTicks(AssassinNumbers.of(player));
        state.nextCloudTick = player.tickCount + CLOUD_INTERVAL_TICKS;
        state.cloudDamage = weaponDamage(player);
        if (player.level() instanceof ServerLevel level) {
            Owned owned = AssassinNumbers.of(player);
            Fx.PLAGUE_CLOUD.from(
                    level,
                    player,
                    state.cloudCenter,
                    player.getYRot(),
                    AssassinNumbers.cloudRadius(owned),
                    AssassinNumbers.cloudTicks(owned) + 30);
        }
        Vfx.animate(player, "plague_cloud");
        return true;
    }

    private static void continueCloud(Player player, AssassinState state, ServerLevel level) {
        if (state.cloudCenter == null) {
            return;
        }
        Vec3 center = state.cloudCenter;
        Owned owned = AssassinNumbers.of(player);
        float radius = AssassinNumbers.cloudRadius(owned);
        if (player.tickCount >= state.nextCloudTick) {
            state.nextCloudTick += CLOUD_INTERVAL_TICKS;
            AABB area = new AABB(center, center).inflate(radius, 2.5, radius);
            for (LivingEntity target : level.getEntitiesOfClass(
                    LivingEntity.class,
                    area,
                    entity -> Targeting.isEnemy(player, entity)
                            && entity.position().subtract(center).horizontalDistanceSqr() <= radius * radius)) {
                Afflictions.applyPoison(target, player, 1, 0.0F);
                Afflictions.applyWeakness(target, CLOUD_INTERVAL_TICKS + 5, CLOUD_WEAKNESS);
                Afflictions.hurt(
                        level, target, CLOUD_DAMAGE, player, state.cloudDamage * AssassinNumbers.cloudShare(owned));
            }
        }
        if (player.tickCount >= state.cloudUntil) {
            state.cloudCenter = null;
        }
    }

    public static void tick(Player player, AssassinState state) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!player.isAlive()) {
            if (state.cutsTarget != null || state.cloudCenter != null || state.wavesDone < LOTUS_WAVES) {
                AssassinEffects.visual(player, AbilityVisualPayload.CLEAR, 0);
            }
            state.cutsTarget = null;
            state.wavesDone = LOTUS_WAVES;
            state.cloudCenter = null;
        }
        continueCloud(player, state, level);
        continueCuts(player, state, level);
        continueLotus(player, state, level);
        int now = player.tickCount;
        if (state.active("coating", now) && (!player.isAlive() || !owns(player, "venomous_weapons"))) {
            state.end("coating");
            AssassinEffects.visual(player, AbilityVisualPayload.COAT, 0);
        }
        if (!state.active("stealth", now)) {
            Modifiers.remove(player, Attributes.MOVEMENT_SPEED, STEALTH_SPEED);
        }
        if (!state.active("blade_waltz", now)) {
            Modifiers.remove(player, Attributes.ATTACK_SPEED, WALTZ_SPEED_ID);
        }
        if (!state.active("phantom_cuts", now)) {
            Modifiers.remove(player, Attributes.ATTACK_SPEED, PHANTOM_CUTS_SPEED);
        }
    }

    public static int hiddenLeft(Player player) {
        return player.getExistingData(CharacterAttachments.ASSASSIN)
                .map(state -> state.remaining("stealth", player.tickCount))
                .orElse(0);
    }

    public static int coatingLeft(Player player) {
        return player.getExistingData(CharacterAttachments.ASSASSIN)
                .map(state -> state.remaining("coating", player.tickCount))
                .orElse(0);
    }

    static void clearEffects(Player player, AssassinState state) {
        AssassinEffects.visual(player, AbilityVisualPayload.CLEAR, 0);
        leaveStealth(player, state);
        Modifiers.remove(player, Attributes.ATTACK_SPEED, WALTZ_SPEED_ID);
        Modifiers.remove(player, Attributes.ATTACK_SPEED, PHANTOM_CUTS_SPEED);
    }
}
