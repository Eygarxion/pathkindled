package com.pathkindled.kit;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.Powers;
import com.pathkindled.combat.Targeting;
import com.pathkindled.skill.Skills;
import com.pathkindled.summon.Helper;
import com.pathkindled.summon.Summons;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

public final class Burdens {
    public static final TagKey<DamageType> LINGERING =
            TagKey.create(Registries.DAMAGE_TYPE, Pathkindled.id("lingering"));

    public static final ResourceLocation SHIELD_OF_FAITH = Pathkindled.id("healer/shield_of_faith");
    private static final ResourceLocation MARTYR = Pathkindled.id("healer/martyr"),
            LIFE_BOND = Pathkindled.id("summoner/life_bond"),
            BONE_WALL = Pathkindled.id("summoner/bone_wall");
    public static final double FAITH_SHARE = 0.40, FAITH_ALONE = 0.15, NEAR = 16.0;
    public static final double MARTYR_SHARE = 0.20, MARTYR_SPARED = 0.20, MARTYR_REACH = 8.0, MARTYR_LEAST = 0.30;
    public static final double BOND_SHARE = 0.20, BOND_REACH = 12.0, BOND_LEAST = 0.10;
    public static final int RIBS = 3, RIB_TICKS = 200;
    public static final double RIB_TAKES = 0.08, RIB_IGNORES = 0.01;
    public static final double WALL_REACH = 10.0;
    public static final int WALL_REST = 160;

    private static int passing;

    private Burdens() {}

    public static boolean has(Player player, ResourceLocation node) {
        return Skills.rank(player, node) > 0;
    }

    public static List<Player> friends(Player player, double blocks) {
        return player.level()
                .getEntitiesOfClass(
                        Player.class,
                        player.getBoundingBox().inflate(blocks),
                        other -> other != player
                                && Healing.canReceive(other)
                                && other.distanceTo(player) <= blocks
                                && !Targeting.mayFight(player, other));
    }

    static double ownBarrier(Player player) {
        return has(player, SHIELD_OF_FAITH) && friends(player, NEAR).isEmpty() ? 1.0 + FAITH_ALONE : 1.0;
    }

    public static void ribs(Player player) {
        KitState state = player.getData(CharacterAttachments.KIT);
        state.ribs = RIBS;
        state.ribsUntil = player.tickCount + RIB_TICKS;
        showRibs(player, state);
    }

    public static int ribsOf(Player player) {
        return player.getExistingData(CharacterAttachments.KIT)
                .filter(state -> state.ribsUntil > player.tickCount)
                .map(state -> state.ribs)
                .orElse(0);
    }

    private static void showRibs(Player player, KitState state) {
        Fx.RIBCAGE.on(
                (ServerLevel) player.level(), player, 1.0, Math.max(1, state.ribsUntil - player.tickCount), state.ribs);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent.Pre event) {
        if (passing > 0
                || !(event.getEntity() instanceof Player player)
                || !(player.level() instanceof ServerLevel level)
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || attacker == player
                || event.getSource().is(LINGERING)
                || event.getSource().is(Powers.TRUE_DAMAGE)) {
            return;
        }
        float damage = event.getNewDamage();
        if (!(damage > 0.0F)) {
            return;
        }
        passing++;
        try {
            damage = toMartyr(level, player, damage);
            damage = toHelper(level, player, damage);
            damage = toRib(level, player, damage);
        } finally {
            passing--;
        }
        event.setNewDamage(damage);
    }

    private static float toMartyr(ServerLevel level, Player player, float damage) {
        if (has(player, MARTYR)) {
            return damage;
        }
        Player martyr = friends(player, MARTYR_REACH).stream()
                .filter(friend -> has(friend, MARTYR) && friend.getHealth() > friend.getMaxHealth() * MARTYR_LEAST)
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
        if (martyr == null) {
            return damage;
        }
        double room = martyr.getHealth() + martyr.getAbsorptionAmount() - martyr.getMaxHealth() * MARTYR_LEAST;
        double taken = Math.min(damage * MARTYR_SHARE, room / (1.0 - MARTYR_SPARED));
        Afflictions.hurt(level, martyr, Powers.TRUE_STRIKE, null, (float) (taken * (1.0 - MARTYR_SPARED)));
        Fx.SOUL_WISP.between(level, player, martyr, 1.0, 12, Flavor.HOLY.ordinal());
        return (float) (damage - taken);
    }

    private static float toHelper(ServerLevel level, Player player, float damage) {
        if (!has(player, LIFE_BOND)) {
            return damage;
        }
        Helper helper = Summons.of(player).stream()
                .filter(one -> one.stands()
                        && one.distanceTo(player) <= BOND_REACH
                        && one.getHealth() > one.getMaxHealth() * BOND_LEAST)
                .max(Comparator.comparingDouble(LivingEntity::getHealth))
                .orElse(null);
        if (helper == null) {
            return damage;
        }
        float taken = (float) Math.min(damage * BOND_SHARE, helper.getHealth() - helper.getMaxHealth() * BOND_LEAST);
        Afflictions.hurt(level, helper, Powers.TRUE_STRIKE, null, taken);
        Vfx.puff(level, helper, helper.flavor(), 4);
        return damage - taken;
    }

    private static float toRib(ServerLevel level, Player player, float damage) {
        if (ribsOf(player) <= 0 || damage < player.getMaxHealth() * RIB_IGNORES) {
            return damage;
        }
        KitState state = player.getData(CharacterAttachments.KIT);
        state.ribs--;
        Fx.RIB_BREAKS.on(level, player, 1.0, 16, state.ribs);
        showRibs(player, state);
        return Math.max(0.0F, damage - (float) (player.getMaxHealth() * RIB_TAKES));
    }

    @SubscribeEvent
    public static void onMissile(ProjectileImpactEvent event) {
        Projectile missile = event.getProjectile();
        if (!(event.getRayTraceResult() instanceof EntityHitResult result)
                || !(result.getEntity() instanceof Player player)
                || !(player.level() instanceof ServerLevel level)
                || missile.getOwner() == player
                || !has(player, BONE_WALL)
                || missile.getOwner() instanceof Player other && !Targeting.mayFight(player, other)
                || Summons.of(player).stream()
                        .noneMatch(helper -> !helper.kind().isSpirit() && helper.distanceTo(player) <= WALL_REACH)
                || !player.getData(CharacterAttachments.KIT).tryUse("bone_wall", player.tickCount, WALL_REST)) {
            return;
        }
        event.setCanceled(true);
        Fx.BONE_WALL.at(
                level,
                player.position(),
                (float) Math.toDegrees(Math.atan2(-missile.getDeltaMovement().x, missile.getDeltaMovement().z)),
                1.0,
                24);
        missile.discard();
    }
}
