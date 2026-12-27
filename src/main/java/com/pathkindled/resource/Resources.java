package com.pathkindled.resource;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.character.CharacterData;
import com.pathkindled.combat.PathkindledAttributes;
import com.pathkindled.config.Balance;
import com.pathkindled.kit.KitEvents;
import com.pathkindled.network.ResourceSyncPayload;
import com.pathkindled.progression.Leveling;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class Resources {
    private static final int SYNC_INTERVAL_TICKS = 40;

    private Resources() {}

    public static boolean available(Player player) {
        return owner(player).isPresent();
    }

    public static float maximum(Player player) {
        return owner(player)
                .map(owner -> (Leveling.maximumMana(
                                        owner,
                                        player.getData(CharacterAttachments.CHARACTER)
                                                .level())
                                + PathkindledAttributes.value(player, PathkindledAttributes.MAX_RESOURCE))
                        * (1.0F + PathkindledAttributes.value(player, PathkindledAttributes.MAX_RESOURCE_SHARE)))
                .orElse(0.0F);
    }

    public static float current(Player player) {
        return owner(player).map(owner -> state(player, owner).amount).orElse(0.0F);
    }

    public static boolean canAfford(Player player, float cost) {
        return cost >= 0.0F && owner(player).isPresent() && current(player) >= cost;
    }

    public static boolean consume(Player player, float cost) {
        if (!canAfford(player, cost)) {
            return false;
        }
        CharacterClass owner = owner(player).orElseThrow();
        ResourceState state = state(player, owner);
        state.amount -= cost;
        send(player, state);
        KitEvents.onSpent(player, cost);
        return true;
    }

    public static float restore(Player player, float amount) {
        Optional<CharacterClass> owner = owner(player);
        if (owner.isEmpty() || !(amount > 0.0F)) {
            return 0.0F;
        }
        ResourceState state = state(player, owner.get());
        float before = state.amount;
        state.amount = Math.min(maximum(player), before + amount);
        send(player, state);
        return state.amount - before;
    }

    public static void set(Player player, float amount) {
        owner(player).ifPresent(owner -> {
            ResourceState state = state(player, owner);
            state.amount = clamp(amount, maximum(player));
            send(player, state);
        });
    }

    public static void tick(Player player) {
        Optional<CharacterClass> owner = owner(player);
        if (owner.isEmpty()) {
            return;
        }
        ResourceState state = state(player, owner.get());
        float maximum = maximum(player);
        state.amount = clamp(state.amount, maximum);
        float rate = ratePerSecond(player, state, maximum);
        if (rate != 0.0F) {
            state.amount = clamp(state.amount + rate / 20.0F, maximum);
        }
        state.ticksSinceSync++;
        if (rate != state.sentRate
                || maximum != state.sentMaximum
                || rate != 0.0F && state.ticksSinceSync >= SYNC_INTERVAL_TICKS) {
            send(player, state);
        }
    }

    private static float ratePerSecond(Player player, ResourceState state, float maximum) {
        return state.amount >= maximum
                ? 0.0F
                : (float) Balance.manaRegenPerSecond
                        * (1.0F + PathkindledAttributes.value(player, PathkindledAttributes.RESOURCE_REGENERATION));
    }

    // No free refill through a class change.
    public static void startNextClassEmpty(Player player) {
        ResourceState state = player.getData(CharacterAttachments.RESOURCE);
        state.startEmpty = true;
        state.owner = "";
    }

    private static Optional<CharacterClass> owner(Player player) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        return data.protectedRecord() ? Optional.empty() : data.characterClass();
    }

    private static ResourceState state(Player player, CharacterClass owner) {
        ResourceState state = player.getData(CharacterAttachments.RESOURCE);
        if (!state.owner.equals(owner.id())) {
            state.owner = owner.id();
            state.amount = !state.startEmpty ? maximum(player) : 0.0F;
            state.startEmpty = false;
            state.sentRate = Float.NaN;
        }
        return state;
    }

    private static float clamp(float amount, float maximum) {
        return Float.isFinite(amount) ? Math.max(0.0F, Math.min(maximum, amount)) : 0.0F;
    }

    private static void send(Player player, ResourceState state) {
        float maximum = maximum(player);
        float rate = ratePerSecond(player, state, maximum);
        state.sentRate = rate;
        state.sentMaximum = maximum;
        state.ticksSinceSync = 0;
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            PacketDistributor.sendToPlayer(serverPlayer, new ResourceSyncPayload(state.amount, maximum, rate));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide()) {
            tick(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        event.getEntity().getData(CharacterAttachments.RESOURCE).sentRate = Float.NaN;
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        event.getEntity().getData(CharacterAttachments.RESOURCE).sentRate = Float.NaN;
    }
}
