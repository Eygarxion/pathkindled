package com.pathkindled.kit;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.Barriers;
import com.pathkindled.combat.Casts;
import com.pathkindled.combat.Controls;
import com.pathkindled.combat.Dashes;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.Powers;
import com.pathkindled.combat.Targeting;
import com.pathkindled.progression.Support;
import com.pathkindled.resource.Resources;
import com.pathkindled.skill.Owned;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Cast {
    public static final double LOW_HEALTH = 0.3;

    public final Player player;
    public final ServerLevel level;
    public final AbilitySpec spec;
    public final LivingEntity target;
    private final Owned owned;
    private float power;
    private float healing;
    private final ResourceLocation id;

    Cast(ClassKit kit, AbilitySpec spec, Player player, LivingEntity target) {
        this.player = player;
        this.level = (ServerLevel) player.level();
        this.spec = spec;
        this.target = target;
        this.owned = kit.ownedBy(player);
        this.power = switch (spec.power()) {
            case SPELL -> Powers.spell(player);
            case RANGED -> Powers.shot(player);
            default -> Powers.attack(player);
        };
        this.healing = Powers.healing(player);
        this.id = kit.id(spec.node);
    }

    public void strengthen(double damage, double help) {
        power *= (float) (1.0 + damage);
        healing *= (float) (1.0 + help);
    }

    public double get(Param param) {
        return spec.value(param, owned);
    }

    public boolean has(Param param) {
        return get(param) != 0.0;
    }

    public int count(Param param) {
        return (int) Math.round(get(param));
    }

    public int ticks(Param param) {
        return (int) Math.round(get(param) * 20.0);
    }

    public float amount(Param param) {
        return (float) (get(param) * power);
    }

    public float healAmount(Param param) {
        return (float) (get(param) * healing);
    }

    public boolean hit(LivingEntity victim) {
        return hit(victim, Param.DAMAGE, 1.0);
    }

    public boolean hit(LivingEntity victim, Param damage, double factor) {
        return hit(victim, damage, factor, null);
    }

    public boolean hit(LivingEntity victim, Param damage, double factor, Vec3 from) {
        if (!victim.isAlive() || victim == player) {
            return false;
        }
        float amount = (float) (amount(damage) * factor);
        if (has(Param.EXECUTE) && victim.getHealth() < victim.getMaxHealth() * LOW_HEALTH) {
            amount *= (float) (1.0 + get(Param.EXECUTE));
        }
        float before = victim.getHealth() + victim.getAbsorptionAmount();
        if (amount > 0.0F) {
            Afflictions.hurt(victim, spec.flavor.source(level, player, from), amount);
            float dealt = before - victim.getHealth() - victim.getAbsorptionAmount();
            if (dealt <= 0.0F) {
                return false;
            }
            if (has(Param.LEECH)) {
                Healing.heal(player, (float) (dealt * get(Param.LEECH)));
            }
        }
        afflict(victim);
        return true;
    }

    public boolean hurtOnly(LivingEntity victim, Param damage) {
        if (!victim.isAlive() || victim == player) {
            return false;
        }
        float before = victim.getHealth() + victim.getAbsorptionAmount();
        Afflictions.hurt(level, victim, spec.flavor.damageType(), player, amount(damage));
        return victim.getHealth() + victim.getAbsorptionAmount() < before;
    }

    public void splash(LivingEntity victim, double factor) {
        if (victim.isAlive() && victim != player) {
            Afflictions.hurt(level, victim, spec.flavor.damageType(), player, (float)
                    (amount(Param.DAMAGE) * get(Param.SPLASH) * factor));
        }
    }

    public void afflict(LivingEntity victim) {
        if (!victim.isAlive()) {
            return;
        }
        if (has(Param.SLOW)) {
            Controls.slow(victim, get(Param.SLOW), ticks(Param.SLOW_TIME));
        }
        if (has(Param.ROOT)) {
            Controls.root(victim, ticks(Param.ROOT), player);
        }
        if (has(Param.STUN)) {
            Controls.stun(victim, ticks(Param.STUN), player);
        }
        if (has(Param.WEAKEN)) {
            Afflictions.applyWeakness(victim, ticks(Param.WEAKEN_TIME), (float) get(Param.WEAKEN), player);
        }
        if (has(Param.SUNDER)) {
            Dots.sunder(victim, get(Param.SUNDER), ticks(Param.SUNDER_TIME));
        }
        if (has(Param.EXPOSE)) {
            Dots.expose(victim, get(Param.EXPOSE), ticks(Param.EXPOSE_TIME));
        }
        if (has(Param.BLEED)) {
            Afflictions.applyBleed(victim, player, ticks(Param.BLEED));
        }
        if (has(Param.POISON)) {
            Afflictions.applyPoison(victim, player, count(Param.POISON), 0.0F);
        }
        if (has(Param.BURN)) {
            Dots.apply(victim, Dots.Kind.BURN, player, amount(Param.BURN), ticks(Param.BURN_TIME));
        }
        if (has(Param.DECAY)) {
            Dots.apply(victim, Dots.Kind.DECAY, player, amount(Param.DECAY), ticks(Param.DECAY_TIME));
        }
        if (has(Param.PUSH)) {
            push(victim, player.position(), get(Param.PUSH));
        }
    }

    public static void push(LivingEntity victim, Vec3 from, double blocks) {
        Vec3 away = new Vec3(victim.getX() - from.x, 0.0, victim.getZ() - from.z);
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 0.0) : away.normalize();
        double strength = blocks * 0.36 * (1.0 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        victim.setDeltaMovement(
                victim.getDeltaMovement().add(away.x * strength, strength == 0.0 ? 0.0 : 0.18, away.z * strength));
        victim.hurtMarked = true;
    }

    public void self() {
        KitState state = player.getData(CharacterAttachments.KIT);
        if (has(Param.BARRIER)) {
            Barriers.grant(
                    player,
                    (float) (player.getMaxHealth() * get(Param.BARRIER) * Burdens.ownBarrier(player)),
                    ticks(Param.BARRIER_TIME));
        }
        if (has(Param.GUARD)) {
            state.guard(id.toString(), get(Param.GUARD), player.tickCount + ticks(Param.GUARD_TIME));
        }
        buff(state, Param.HASTE, Param.HASTE_TIME, KitAttributes.ATTACK_SPEED);
        buff(state, Param.SPEED, Param.SPEED_TIME, KitAttributes.MOVEMENT_SPEED);
        buff(state, Param.MIGHT, Param.MIGHT_TIME, KitAttributes.ATTACK_DAMAGE);
        buff(state, Param.FOCUS, Param.FOCUS_TIME, KitAttributes.SPELL_POWER);
        if (has(Param.EMPOWER)) {
            state.empower(id.toString(), get(Param.EMPOWER), player.tickCount + ticks(Param.EMPOWER_TIME));
        }
        if (has(Param.MEND)) {
            Healing.heal(player, (float) (player.getMaxHealth() * get(Param.MEND)));
        }
        if (has(Param.MANA_BACK)) {
            Resources.restore(player, (float) get(Param.MANA_BACK));
        }
    }

    private void buff(KitState state, Param share, Param time, KitAttributes attribute) {
        if (has(share)) {
            state.buff(player, id.withSuffix("/" + attribute.label), attribute.attribute, get(share), ticks(time));
        }
    }

    public void help(Player ally) {
        healAndWard(ally);
        if (has(Param.SHELTER) && Healing.canReceive(ally)) {
            shelter(ally, ticks(Param.SHELTER_TIME));
        }
    }

    public void healAndWard(Player ally) {
        if (has(Param.HEAL)) {
            Healing.heal(player, ally, get(Param.HEAL));
        }
        if (has(Param.WARD) && Healing.canReceive(ally)) {
            float ward = healAmount(Param.WARD);
            if (Barriers.grant(
                    ally,
                    ally == player ? (float) (ward * Burdens.ownBarrier(player)) : ward,
                    ticks(Param.WARD_TIME),
                    this)) {
                Support.given(player, ally, ward);
            }
            if (ally != player && Burdens.has(player, Burdens.SHIELD_OF_FAITH)) {
                Barriers.grant(player, (float) (ward * Burdens.FAITH_SHARE), ticks(Param.WARD_TIME), this);
            }
        }
    }

    public void shelter(Player ally, int ticks) {
        ally.getData(CharacterAttachments.KIT).guard(id.toString(), get(Param.SHELTER), ally.tickCount + ticks);
    }

    public Vec3 middle() {
        return player.position().add(0.0, player.getBbHeight() / 2.0, 0.0);
    }

    public Vec3 aim(double range) {
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(range));
        return level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getLocation();
    }

    public Vec3 spot(double range) {
        return ground(Targeting.enemyInSight(player, (float) range)
                .map(LivingEntity::position)
                .orElseGet(() -> aim(range)));
    }

    public Vec3 ground(Vec3 at) {
        var hit = level.clip(new ClipContext(
                at.add(0.0, 0.5, 0.0),
                at.add(0.0, -6.0, 0.0),
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player));
        return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
    }

    public List<LivingEntity> around(Vec3 center) {
        return around(center, get(Param.RADIUS));
    }

    public List<LivingEntity> around(Vec3 center, double radius) {
        Vec3 eye = center.add(0.0, 0.3, 0.0);
        return Targeting.enemiesAround(player, center, radius).stream()
                .filter(enemy ->
                        Targeting.isVisible(player, eye, enemy.position().add(0.0, enemy.getBbHeight() * 0.6, 0.0)))
                .toList();
    }

    public List<LivingEntity> inFront() {
        return Targeting.enemiesInCone(player, get(Param.RANGE), get(Param.ARC)).stream()
                .filter(player::hasLineOfSight)
                .toList();
    }

    public List<LivingEntity> alongLine(Vec3 from, Vec3 to, double halfWidth) {
        return Targeting.alongLine(player, from, to, halfWidth);
    }

    public void later(int ticks, Runnable what) {
        Casts.schedule(player, ticks, caster -> what.run());
    }

    public Vec3 dash(Vec3 direction, double distance) {
        return Dashes.dash(player, direction, distance);
    }

    public Vec3 forward() {
        return Vec3.directionFromRotation(0.0F, player.getYRot());
    }

    public void show(Vfx.Shape shape, Vec3 at, double size, int ticks) {
        Vfx.play(level, shape, spec.flavor, at, player.getYRot(), size, ticks);
    }

    public void showOn(Vfx.Shape shape, LivingEntity on, double size, int ticks) {
        Vfx.on(level, shape, spec.flavor, on, size, ticks);
    }

    public void line(Vfx.Shape shape, Vec3 from, Vec3 to, double width, int ticks) {
        Vfx.line(level, shape, spec.flavor, from, to, width, ticks);
    }

    public Cast sound(SoundEvent sound, double volume, double pitch) {
        Vfx.sound(player, sound, volume, pitch);
        return this;
    }

    public KitBolt bolt(KitBolt.Look look) {
        return new KitBolt(player, look, spec.flavor, this);
    }
}
