package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.assassin.AssassinAbilities;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.Vfx;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class BladeVolley implements WeaponAbility {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "blade_volley");
    public static final int COOLDOWN_TICKS = 120;
    public static final int PROJECTILES = 3;
    public static final float DAMAGE_SHARE = 0.7F;
    public static final float SPREAD_DEGREES = 8.0F;
    public static final float SPEED = 1.6F;
    private static final int MAX_PROJECTILES = 9;

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public AbilityParameters baseParameters(Player player, ItemStack weapon) {
        AbilityParameters parameters = new AbilityParameters();
        parameters.cooldownTicks = COOLDOWN_TICKS;
        parameters.projectiles = PROJECTILES;
        parameters.damage = ((WeaponItem) weapon.getItem()).attackDamage() * DAMAGE_SHARE;
        return parameters;
    }

    @Override
    public boolean perform(Player player, ItemStack weapon, AbilityParameters parameters) {
        int count = Math.min(MAX_PROJECTILES, parameters.projectiles);
        if (count < 1) {
            return false;
        }
        Vfx.animate(player, "blade_volley");
        if (player.level() instanceof ServerLevel level) {
            Fx.VOLLEY_DRAW.on(level, player, 1.0, Casts.WINDUP_TICKS + 5, count);
        }
        Casts.schedule(player, Casts.WINDUP_TICKS, thrower -> {
            Set<UUID> alreadyHit = new HashSet<>();
            for (int index = 0; index < count; index++) {
                float yawOffset = (index - (count - 1) / 2.0F) * SPREAD_DEGREES;
                SpectralDagger dagger = new SpectralDagger(thrower, parameters, alreadyHit);
                dagger.shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot() + yawOffset, 0.0F, SPEED, 0.0F);
                dagger.setPos(AssassinAbilities.handPosition(thrower, true));
                thrower.level().addFreshEntity(dagger);
            }
        });
        return true;
    }
}
