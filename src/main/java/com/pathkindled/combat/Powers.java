package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class Powers {
    public static final TagKey<DamageType> MAGICAL = TagKey.create(Registries.DAMAGE_TYPE, Pathkindled.id("magical"));
    public static final TagKey<DamageType> TRUE_DAMAGE =
            TagKey.create(Registries.DAMAGE_TYPE, Pathkindled.id("true_damage"));
    public static final ResourceKey<DamageType> ARCANE_BOLT =
            ResourceKey.create(Registries.DAMAGE_TYPE, Pathkindled.id("arcane_bolt"));
    public static final ResourceKey<DamageType> TRUE_STRIKE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Pathkindled.id("true_strike"));
    public static final double HALVING_RESISTANCE = 20.0;

    private Powers() {}

    public static final float PLAIN_BOW = 6.0F;

    public static float attack(Player player) {
        return (float) Math.max(player.getAttributeValue(Attributes.ATTACK_DAMAGE), bow(player));
    }

    public static float shot(Player player) {
        return (float)
                (holdsBow(player)
                        ? bow(player)
                        : Math.min(
                                player.getAttributeValue(Attributes.ATTACK_DAMAGE),
                                Ranged.ABILITY_BASE * raised(player)));
    }

    public static boolean holdsBow(Player player) {
        return player.getMainHandItem().getItem() instanceof ProjectileWeaponItem;
    }

    private static double bow(Player player) {
        double shot = PathkindledAttributes.value(player, PathkindledAttributes.RANGED_POWER);
        return (shot == 0.0 && holdsBow(player) ? PLAIN_BOW : shot) * raised(player);
    }

    static double raised(Player player) {
        AttributeInstance damage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        double factor = 1.0;
        for (var modifier : damage.getModifiers()) {
            if (modifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) {
                factor *= 1.0 + modifier.amount();
            }
        }
        return factor;
    }

    public static float spell(Player player) {
        return PathkindledAttributes.value(player, PathkindledAttributes.SPELL_POWER);
    }

    public static float healing(Player player) {
        return PathkindledAttributes.value(player, PathkindledAttributes.HEALING_POWER);
    }

    public static double magicTaken(double resistance) {
        return HALVING_RESISTANCE / (HALVING_RESISTANCE + Math.max(0.0, resistance));
    }

    public static int cooldown(Player player, int ticks) {
        return Math.max(
                0,
                Math.round(ticks
                        * (1.0F - PathkindledAttributes.value(player, PathkindledAttributes.COOLDOWN_REDUCTION))));
    }

    public static DamageSource source(ServerLevel level, ResourceKey<DamageType> type, Player owner) {
        return source(level, type, null, owner, null);
    }

    public static DamageSource source(
            ServerLevel level, ResourceKey<DamageType> type, Entity direct, Player owner, Vec3 from) {
        return new DamageSource(
                level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type),
                direct,
                owner,
                from);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()
                || !event.getSource().is(MAGICAL)
                || event.getSource().is(TRUE_DAMAGE)) {
            return;
        }
        AttributeInstance resistance = target.getAttribute(PathkindledAttributes.MAGIC_RESISTANCE);
        if (resistance != null && resistance.getValue() > 0.0) {
            event.setAmount((float) (event.getAmount() * magicTaken(resistance.getValue())));
        }
    }
}
