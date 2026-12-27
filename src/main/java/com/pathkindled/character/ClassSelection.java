package com.pathkindled.character;

import com.mojang.logging.LogUtils;
import com.pathkindled.race.Races;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.slf4j.Logger;

public final class ClassSelection {
    public enum Result {
        ACCEPTED,
        UNKNOWN_CLASS,
        ALREADY_SELECTED,
        PROTECTED_RECORD
    }

    private static final Logger LOGGER = LogUtils.getLogger();

    private ClassSelection() {}

    public static Result trySelect(Player player, String classId) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        if (data.protectedRecord()) {
            return Result.PROTECTED_RECORD;
        }
        if (data.characterClass().isPresent()) {
            return Result.ALREADY_SELECTED;
        }
        return CharacterClass.byId(classId)
                .filter(characterClass -> CharacterAttachments.trySetClass(player, Optional.of(characterClass)))
                .map(characterClass -> Result.ACCEPTED)
                .orElse(Result.UNKNOWN_CLASS);
    }

    public static boolean isAwaitingSelection(Entity entity) {
        if (!(entity instanceof Player player)
                || player instanceof FakePlayer
                || player.level().isClientSide()) {
            return false;
        }
        return Races.isOpen(player)
                || player.getExistingData(CharacterAttachments.CHARACTER)
                        .map(data ->
                                !data.protectedRecord() && data.characterClass().isEmpty())
                        .orElse(true);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            CharacterData data = player.getData(CharacterAttachments.CHARACTER);
            if (!data.protectedRecord() && data.characterClass().isEmpty()) {
                LOGGER.info(
                        "{} has no class yet",
                        player.getGameProfile().getName());
            }
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        // the void and /kill still work, so nobody gets stuck
        if (isAwaitingSelection(event.getEntity()) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMobTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && isAwaitingSelection(event.getNewAboutToBeSetTarget())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (isAwaitingSelection(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreakBlock(BlockEvent.BreakEvent event) {
        if (isAwaitingSelection(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isAwaitingSelection(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (isAwaitingSelection(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        if (isAwaitingSelection(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
