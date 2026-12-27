package com.pathkindled.combat;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.item.PathkindledItems;
import com.pathkindled.kit.Fx;
import com.pathkindled.network.WeaponCooldownPayload;
import com.pathkindled.race.BloodPrice;
import com.pathkindled.start.Deed;
import com.pathkindled.start.Deeds;
import com.pathkindled.ultimate.Ultimate;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class WeaponAbilities {
    public enum Result {
        ACTIVATED,
        NOT_A_WEAPON,
        ON_COOLDOWN,
        NOT_ENOUGH_RESOURCE,
        FAILED
    }

    private WeaponAbilities() {}

    public static Result tryUse(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof PathkindledWeapon weapon) || !player.isAlive() || player.isSpectator()) {
            return Result.NOT_A_WEAPON;
        }
        WeaponAbility ability = weapon.ability();
        long now = player.level().getGameTime();
        Map<ResourceLocation, Long> readyAt = player.getData(CharacterAttachments.WEAPON_COOLDOWNS);
        if (now < readyAt.getOrDefault(ability.id(), 0L)) {
            return Result.ON_COOLDOWN;
        }
        AbilityParameters parameters = ability.baseParameters(player, stack);
        CombatModifiers.modifyAbility(player, ability, parameters);
        float cost = BloodPrice.cost(player, parameters.resourceCost);
        if (cost > 0.0F && !BloodPrice.canPay(player, cost)) {
            return Result.NOT_ENOUGH_RESOURCE;
        }
        if (!Fx.by(player, () -> ability.perform(player, stack, parameters))) {
            return Result.FAILED;
        }
        if (cost > 0.0F) {
            BloodPrice.pay(player, cost);
        }
        int cooldown = Math.max(0, parameters.cooldownTicks);
        readyAt.put(ability.id(), now + cooldown);
        showCooldown(player, ability, cooldown);
        Deeds.done(player, Deed.WEAPON_ABILITY_USED);
        if (ability.swings()) {
            player.swing(hand, true);
        }
        return Result.ACTIVATED;
    }

    public static boolean asked(Player player, boolean byKey) {
        if (SwordRiposte.useBehindShield(player)) {
            return true;
        }
        if (player.isUsingItem()) {
            return false;
        }
        if (Ranged.useSpecial(player)) {
            return true;
        }
        return byKey && heldAbility(player);
    }

    private static boolean heldAbility(Player player) {
        ItemStack held = player.getMainHandItem();
        player.getData(CharacterAttachments.KIT).abilityKey = player.tickCount;
        if (held.getItem() instanceof CastingItem casting) {
            return casting.useAbility(player, InteractionHand.MAIN_HAND);
        }
        if (held.getItem() instanceof WeaponItem) {
            return tryUse(player, InteractionHand.MAIN_HAND) == Result.ACTIVATED;
        }
        return !(held.getItem() instanceof PathkindledWeapon)
                && player.getOffhandItem().getItem() instanceof WeaponItem
                && tryUse(player, InteractionHand.OFF_HAND) == Result.ACTIVATED;
    }

    public static boolean isReady(Player player, WeaponAbility ability) {
        return remainingCooldown(player, ability) == 0;
    }

    public static void start(Player player, WeaponAbility ability, int ticks) {
        Deeds.done(player, Deed.WEAPON_ABILITY_USED);
        player.getData(CharacterAttachments.WEAPON_COOLDOWNS)
                .put(ability.id(), player.level().getGameTime() + ticks);
        showCooldown(player, ability, ticks);
    }

    public static void hasten(Player player, WeaponAbility ability, int ticks) {
        int left = remainingCooldown(player, ability);
        if (left > 0) {
            PathkindledItems.weapons()
                    .filter(weapon -> weapon.ability() == ability)
                    .forEach(weapon -> player.getCooldowns().removeCooldown((Item) weapon));
            start(player, ability, Math.max(0, left - ticks));
        }
    }

    public static int remainingCooldown(Player player, WeaponAbility ability) {
        long readyAt = player.getData(CharacterAttachments.WEAPON_COOLDOWNS).getOrDefault(ability.id(), 0L);
        return (int) Math.max(0L, readyAt - player.level().getGameTime());
    }

    private static void showCooldown(Player player, WeaponAbility ability, int ticks) {
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            PacketDistributor.sendToPlayer(serverPlayer, new WeaponCooldownPayload(ability.id(), ticks, ticks));
        }
        if (ticks <= 0) {
            return;
        }
        PathkindledItems.weapons().forEach(weapon -> {
            // an item cooldown blocks every use, but a bow must still shoot and a shield still block
            if (weapon.ability() == ability
                    && (weapon.family().style() == WeaponFamily.Style.MELEE
                            || weapon.family().style() == WeaponFamily.Style.CASTING)) {
                player.getCooldowns().addCooldown((Item) weapon, ticks);
            }
        });
    }

    // Item cooldowns are lost whenever the player entity is recreated.
    private static void restoreDisplay(Player player) {
        for (WeaponFamily family : WeaponFamily.values()) {
            showCooldown(player, family.ability(), remainingCooldown(player, family.ability()));
        }
        for (Ultimate ultimate : Ultimate.values()) {
            showCooldown(player, ultimate.ability(), remainingCooldown(player, ultimate.ability()));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        restoreDisplay(event.getEntity());
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        restoreDisplay(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        restoreDisplay(event.getEntity());
    }
}
