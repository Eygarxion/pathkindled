package com.pathkindled.skill;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterData;
import com.pathkindled.combat.Controls;
import com.pathkindled.combat.Powers;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitEvents;
import com.pathkindled.network.AbilityCooldownPayload;
import com.pathkindled.race.BloodPrice;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class Abilities {
    public interface Executor {
        float resourceCost(Player player);

        int cooldownTicks(Player player);

        boolean execute(Player player);

        default boolean reactivate(Player player) {
            return false;
        }

        default boolean instead(Player player) {
            return false;
        }
    }

    public enum Result {
        ACTIVATED,
        EMPTY_SLOT,
        NOT_IMPLEMENTED,
        ON_COOLDOWN,
        NOT_ENOUGH_RESOURCE,
        FAILED
    }

    private static final Map<ResourceLocation, Executor> EXECUTORS = new ConcurrentHashMap<>();

    public static float cost(Player player, ResourceLocation skill) {
        Executor executor = EXECUTORS.get(skill);
        return executor == null ? 0.0F : BloodPrice.cost(player, executor.resourceCost(player));
    }

    public static int cooldown(Player player, ResourceLocation skill) {
        Executor executor = EXECUTORS.get(skill);
        return executor == null ? 0 : Powers.cooldown(player, executor.cooldownTicks(player));
    }

    private Abilities() {}

    public static void register(ResourceLocation skill, Executor executor) {
        EXECUTORS.put(skill, executor);
    }

    public static void unregister(ResourceLocation skill) {
        EXECUTORS.remove(skill);
    }

    public static Optional<ResourceLocation> equipped(Player player, AbilitySlot slot) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        return Optional.ofNullable(data.skills().slots().get(slot))
                .filter(id -> data.skills().rank(id) > 0);
    }

    public static Result activate(Player player, AbilitySlot slot) {
        Optional<ResourceLocation> skill = equipped(player, slot);
        if (skill.isEmpty()) {
            return Result.EMPTY_SLOT;
        }
        Executor executor = EXECUTORS.get(skill.get());
        if (executor == null) {
            return Result.NOT_IMPLEMENTED;
        }
        if (!player.isAlive() || player.isSpectator() || Controls.isStunned(player)) {
            return Result.FAILED;
        }
        return Fx.by(player, () -> use(player, slot, executor));
    }

    private static Result use(Player player, AbilitySlot slot, Executor executor) {
        if (executor.instead(player)) {
            return Result.ACTIVATED;
        }
        long[] readyAt = player.getData(CharacterAttachments.ABILITY_COOLDOWNS);
        long gameTime = player.level().getGameTime();
        if (gameTime < readyAt[slot.ordinal()]) {
            return executor.reactivate(player) ? Result.ACTIVATED : Result.ON_COOLDOWN;
        }
        float cost = BloodPrice.cost(player, executor.resourceCost(player));
        if (!BloodPrice.canPay(player, cost)) {
            return Result.NOT_ENOUGH_RESOURCE;
        }
        if (!executor.execute(player)) {
            return Result.FAILED;
        }
        BloodPrice.pay(player, cost);
        int cooldown = Powers.cooldown(player, executor.cooldownTicks(player));
        readyAt[slot.ordinal()] = gameTime + cooldown;
        sendCooldown(player, slot, cooldown, cooldown);
        KitEvents.onCast(player, slot);
        return Result.ACTIVATED;
    }

    public static void reduceCooldown(Player player, AbilitySlot slot, int ticks) {
        long[] readyAt = player.getData(CharacterAttachments.ABILITY_COOLDOWNS);
        long gameTime = player.level().getGameTime();
        if (readyAt[slot.ordinal()] > gameTime) {
            readyAt[slot.ordinal()] = Math.max(gameTime, readyAt[slot.ordinal()] - ticks);
            sendCooldown(player, slot, (int) (readyAt[slot.ordinal()] - gameTime), 0);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        sendCooldowns(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        sendCooldowns(event.getEntity());
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sendCooldowns(event.getEntity());
    }

    private static void sendCooldowns(Player player) {
        long gameTime = player.level().getGameTime();
        for (AbilitySlot slot : AbilitySlot.values()) {
            sendCooldown(player, slot, (int) Math.max(0L, readyAt(player, slot) - gameTime), 0);
        }
    }

    private static void sendCooldown(Player player, AbilitySlot slot, int remaining, int total) {
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            PacketDistributor.sendToPlayer(serverPlayer, new AbilityCooldownPayload(slot.ordinal(), remaining, total));
        }
    }

    public static long readyAt(Player player, AbilitySlot slot) {
        return player.getData(CharacterAttachments.ABILITY_COOLDOWNS)[slot.ordinal()];
    }
}
