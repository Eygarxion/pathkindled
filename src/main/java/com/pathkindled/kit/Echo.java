package com.pathkindled.kit;

import com.pathkindled.Pathkindled;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.Casts;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.Targeting;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Echo {
    public static final ResourceKey<DamageType> TYPE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Pathkindled.id("echo"));

    private Echo() {}

    public static void hurt(Passive.Moment moment, LivingEntity target, double amount) {
        if (target.isAlive() && amount > 0.0) {
            Afflictions.hurt(moment.level(), target, TYPE, moment.player(), (float) amount);
        }
    }

    public static void strike(Player player, LivingEntity target, double amount) {
        if (target.isAlive() && amount > 0.0 && player.level() instanceof ServerLevel level) {
            Afflictions.hurt(level, target, TYPE, player, (float) amount);
        }
    }

    public static List<LivingEntity> hurtAround(Passive.Moment moment, Vec3 center, double radius, double amount) {
        List<LivingEntity> struck = Targeting.enemiesAround(moment.player(), center, radius);
        struck.forEach(enemy -> hurt(moment, enemy, amount));
        return struck;
    }

    public static void heal(Player healer, Player target, double amount) {
        float gained = Healing.heal(target, (float) amount);
        if (gained > 0.0F) {
            KitEvents.onHealed(healer, target, gained);
        }
    }

    public static void later(Passive.Moment moment, int ticks, Runnable what) {
        Casts.schedule(moment.player(), ticks, player -> what.run());
    }
}
