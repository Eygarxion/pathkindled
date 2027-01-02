package com.pathkindled.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class CombatHit {
    private final Player attacker;
    private final LivingEntity target;
    private final DamageKind kind;
    private final ItemStack weapon;
    private boolean critical;
    private float bonus;
    private float criticalChance;
    private final boolean backAttack;
    private final int streak;
    private final boolean basic;
    private float damage;
    private Entity missile;

    CombatHit(
            Player attacker,
            LivingEntity target,
            DamageKind kind,
            ItemStack weapon,
            boolean critical,
            boolean backAttack,
            int streak,
            boolean basic,
            float damage) {
        this.attacker = attacker;
        this.target = target;
        this.kind = kind;
        this.weapon = weapon;
        this.critical = critical;
        this.backAttack = backAttack;
        this.streak = streak;
        this.basic = basic;
        this.damage = damage;
    }

    public static CombatHit criticalExample(Player attacker, LivingEntity target, float damage, Entity missile) {
        return new CombatHit(
                        attacker,
                        target,
                        missile == attacker ? DamageKind.DIRECT : DamageKind.PROJECTILE,
                        attacker.getMainHandItem(),
                        true,
                        false,
                        1,
                        true,
                        damage)
                .by(missile);
    }

    public Player attacker() {
        return attacker;
    }

    public LivingEntity target() {
        return target;
    }

    public DamageKind kind() {
        return kind;
    }

    public boolean basic() {
        return basic;
    }

    public Entity missile() {
        return missile;
    }

    CombatHit by(Entity missile) {
        this.missile = missile;
        return this;
    }

    public ItemStack weapon() {
        return weapon;
    }

    public boolean critical() {
        return critical;
    }

    public boolean backAttack() {
        return backAttack;
    }

    public int streak() {
        return streak;
    }

    public boolean everyThird() {
        return streak > 0 && streak % 3 == 0;
    }

    public float damage() {
        return damage;
    }

    public void addBonus(float fraction) {
        bonus += fraction;
    }

    float bonus() {
        return bonus;
    }

    public void addCriticalChance(float fraction) {
        criticalChance += fraction;
    }

    float criticalChance() {
        return criticalChance;
    }

    void setCritical() {
        critical = true;
    }

    // Above the largest number there is, a creature ends up with no health to speak of, neither dead nor alive.
    public void multiplyDamage(float factor) {
        damage = (float) Math.min((double) damage * factor, Float.MAX_VALUE);
    }
}
