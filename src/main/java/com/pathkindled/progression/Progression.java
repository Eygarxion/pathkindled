package com.pathkindled.progression;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterData;
import com.pathkindled.config.Balance;
import com.pathkindled.race.RaceTraits;
import com.pathkindled.resource.Resources;
import com.pathkindled.skill.Skills;
import com.pathkindled.start.Deeds;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class Progression {
    public static final ResourceLocation HEALTH_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "character_level_health");

    public static final TagKey<EntityType<?>> REWARDED_ELSEWHERE =
            TagKey.create(Registries.ENTITY_TYPE, Pathkindled.id("rewarded_elsewhere"));

    private static final String SPAWNER_TAG = "pathkindled_from_spawner";

    private Progression() {}

    public static int grantExperience(Player player, long amount) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        if (amount <= 0
                || data.protectedRecord()
                || data.characterClass().isEmpty()
                || data.level() >= Leveling.MAX_LEVEL) {
            return 0;
        }
        Leveling.Progress progress = Leveling.addExperience(data.level(), data.experience(), amount);
        applyProgress(player, data, progress.level(), progress.experience());
        return progress.level() - data.level();
    }

    public static boolean setLevel(Player player, int level) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        if (data.protectedRecord()) {
            return false;
        }
        applyProgress(player, data, Math.max(1, Math.min(Leveling.MAX_LEVEL, level)), 0L);
        return true;
    }

    private static void applyProgress(Player player, CharacterData data, int level, long experience) {
        float healthBefore = player.getMaxHealth();
        float resourceBefore = Resources.maximum(player);
        player.setData(CharacterAttachments.CHARACTER, data.withProgress(level, experience));
        if (level != data.level()) {
            Deeds.leveled(player);
            refreshHealth(player);
            Skills.refresh(player);
            if (level > data.level()) {
                player.heal(Math.max(0.0F, player.getMaxHealth() - healthBefore));
                Resources.restore(player, Resources.maximum(player) - resourceBefore);
            }
        }
    }

    public static void refreshHealth(Player player) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        double bonus = data.protectedRecord() ? 0.0 : Leveling.healthBonus(data.characterClass(), data.level());
        AttributeModifier current = maxHealth.getModifier(HEALTH_MODIFIER);
        if (bonus <= 0.0) {
            if (current != null) {
                maxHealth.removeModifier(HEALTH_MODIFIER);
            }
        } else if (current == null
                || current.amount() != bonus
                || current.operation() != AttributeModifier.Operation.ADD_VALUE) {
            maxHealth.addOrReplacePermanentModifier(
                    new AttributeModifier(HEALTH_MODIFIER, bonus, AttributeModifier.Operation.ADD_VALUE));
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    public static boolean isHostile(LivingEntity entity) {
        return entity instanceof Enemy
                && !(entity instanceof Player)
                && !Balance.killXpExcluded.contains(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    public static long killReward(LivingEntity victim) {
        if (!isHostile(victim)) {
            return 0L;
        }
        Integer fixed = Balance.killXpOverrides.get(BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()));
        double reward = fixed != null
                ? fixed
                : Math.min(
                        Balance.killXpMax,
                        Balance.killXpBase
                                + Math.floor(
                                        victim.getAttributeBaseValue(Attributes.MAX_HEALTH) * Balance.killXpPerHealth));
        if (victim.getPersistentData().getBoolean(SPAWNER_TAG)) {
            reward *= Balance.spawnerXpMultiplier;
        }
        return Double.isFinite(reward) ? Math.max(0L, (long) Math.floor(reward)) : 0L;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) {
            return;
        }
        Entity attacker = event.getSource().getEntity();
        Entity credited = attacker instanceof Player ? attacker : victim.getKillCredit();
        if (!(credited instanceof Player killer)
                || killer == victim
                || victim.getType().is(REWARDED_ELSEWHERE)) {
            return;
        }
        long reward = killReward(victim);
        List<? extends Player> sharers =
                killer instanceof ServerPlayer player ? Shares.of(player, victim) : List.of(killer);
        long part = Math.round(reward * Shares.each(sharers.size()));
        sharers.forEach(player -> grantExperience(player, RaceTraits.learned(player, part)));
    }

    @SubscribeEvent
    public static void onSpawn(FinalizeSpawnEvent event) {
        if (event.getSpawnType() == MobSpawnType.SPAWNER || event.getSpawnType() == MobSpawnType.TRIAL_SPAWNER) {
            event.getEntity().getPersistentData().putBoolean(SPAWNER_TAG, true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        refreshHealth(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        refreshHealth(player);
        if (!event.isEndConquered()) {
            player.setHealth(player.getMaxHealth());
        }
    }
}
