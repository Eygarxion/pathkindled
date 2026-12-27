package com.pathkindled.network;

import com.mojang.logging.LogUtils;
import com.pathkindled.character.ClassSelection;
import com.pathkindled.client.classselection.ClassSelectionClient;
import com.pathkindled.client.classselection.RaceSelectionClient;
import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.combat.AbilityVisuals;
import com.pathkindled.client.combat.RushRunner;
import com.pathkindled.client.combat.VfxRenderer;
import com.pathkindled.client.fx.FxEngine;
import com.pathkindled.client.hud.ClientResources;
import com.pathkindled.client.skill.AbilitySlotsHud;
import com.pathkindled.client.skill.ClientSkills;
import com.pathkindled.combat.CastingItem;
import com.pathkindled.combat.WeaponAbilities;
import com.pathkindled.item.ResetItem;
import com.pathkindled.progression.CharacterStats;
import com.pathkindled.race.RacePowers;
import com.pathkindled.race.Races;
import com.pathkindled.skill.Abilities;
import com.pathkindled.skill.AbilitySlot;
import com.pathkindled.skill.SkillRules;
import com.pathkindled.skill.Skills;
import com.pathkindled.start.FirstSteps;
import com.pathkindled.ultimate.UltimateWeapons;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;

public final class PathkindledNetwork {
    private static final String PROTOCOL_VERSION = "11";
    private static final Logger LOGGER = LogUtils.getLogger();

    private PathkindledNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToServer(
                SelectClassPayload.TYPE, SelectClassPayload.STREAM_CODEC, PathkindledNetwork::onSelectClass);
        registrar.playToClient(
                ClassSelectionRejectedPayload.TYPE,
                ClassSelectionRejectedPayload.STREAM_CODEC,
                (payload, context) -> ClassSelectionClient.onRejected(payload.reason()));
        registrar.playToServer(
                SelectRacePayload.TYPE, SelectRacePayload.STREAM_CODEC, PathkindledNetwork::onSelectRace);
        registrar.playToClient(
                RaceAnswerPayload.TYPE,
                RaceAnswerPayload.STREAM_CODEC,
                (payload, context) -> RaceSelectionClient.onAnswer(payload.result()));
        registrar.playToServer(
                RacePowerPayload.TYPE,
                RacePowerPayload.STREAM_CODEC,
                (payload, context) -> RacePowers.activate(context.player()));
        registrar.playToClient(
                ResourceSyncPayload.TYPE,
                ResourceSyncPayload.STREAM_CODEC,
                (payload, context) -> ClientResources.onSync(payload.amount(), payload.maximum(), payload.perSecond()));
        registrar.playToServer(
                SkillRequestPayload.TYPE, SkillRequestPayload.STREAM_CODEC, PathkindledNetwork::onSkillRequest);
        registrar.playToClient(
                SkillTreesPayload.TYPE,
                SkillTreesPayload.STREAM_CODEC,
                (payload, context) -> ClientSkills.onTrees(payload.trees()));
        registrar.playToClient(
                AbilityVisualPayload.TYPE,
                AbilityVisualPayload.STREAM_CODEC,
                (payload, context) -> AbilityVisuals.receive(payload));
        registrar.playToClient(
                PlayAnimationPayload.TYPE,
                PlayAnimationPayload.STREAM_CODEC,
                (payload, context) -> AbilityAnimations.play(payload.entityId(), payload.animation()));
        registrar.playToClient(
                AbilityCooldownPayload.TYPE,
                AbilityCooldownPayload.STREAM_CODEC,
                (payload, context) ->
                        AbilitySlotsHud.onCooldown(payload.slot(), payload.remainingTicks(), payload.total()));
        registrar.playToClient(
                WeaponCooldownPayload.TYPE,
                WeaponCooldownPayload.STREAM_CODEC,
                (payload, context) ->
                        AbilitySlotsHud.onWeaponCooldown(payload.ability(), payload.remainingTicks(), payload.total()));
        registrar.playToClient(
                CharacterStatsPayload.TYPE,
                CharacterStatsPayload.STREAM_CODEC,
                (payload, context) -> ClientSkills.onStats(payload.rows()));
        registrar.playToServer(
                BasicCastPayload.TYPE,
                BasicCastPayload.STREAM_CODEC,
                (payload, context) -> CastingItem.castBolt(context.player()));
        registrar.playToServer(
                WeaponSpecialPayload.TYPE,
                WeaponSpecialPayload.STREAM_CODEC,
                (payload, context) -> WeaponAbilities.asked(context.player(), payload.byKey()));
        registrar.playToServer(
                UltimateNodePayload.TYPE,
                UltimateNodePayload.STREAM_CODEC,
                (payload, context) -> UltimateWeapons.choose(
                        context.player(),
                        payload.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND,
                        payload.node()));
        registrar.playToClient(
                VfxPayload.TYPE, VfxPayload.STREAM_CODEC, (payload, context) -> VfxRenderer.receive(payload));
        registrar.playToClient(FxPayload.TYPE, FxPayload.STREAM_CODEC, (payload, context) -> FxEngine.receive(payload));
        registrar.playToClient(
                RushPayload.TYPE, RushPayload.STREAM_CODEC, (payload, context) -> RushRunner.receive(payload));
        registrar.playToClient(
                SkillResultPayload.TYPE,
                SkillResultPayload.STREAM_CODEC,
                (payload, context) -> ClientSkills.onRefused(payload.result()));
    }

    // The payload only names a skill. Costs and requirements come from the server's own data.
    private static void onSkillRequest(SkillRequestPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            handleSkillRequest(player, payload);
        }
    }

    public static Optional<SkillRules.Result> handleSkillRequest(ServerPlayer player, SkillRequestPayload payload) {
        SkillRules.Result result =
                switch (payload.action()) {
                    case PURCHASE ->
                        payload.skill()
                                .map(skill -> Skills.tryPurchase(player, skill, payload.value()))
                                .orElse(SkillRules.Result.UNKNOWN_SKILL);
                    case REFUND ->
                        payload.skill()
                                .map(skill -> Skills.tryRefund(player, skill, payload.value()))
                                .orElse(SkillRules.Result.UNKNOWN_SKILL);
                    case ASSIGN ->
                        AbilitySlot.byIndex(payload.value())
                                .map(slot -> Skills.tryAssign(player, slot, payload.skill()))
                                .orElse(SkillRules.Result.WRONG_SLOT);
                    case CONFIRM_ECHO -> Skills.confirmReset(player, ResetItem.Kind.ECHO, hand(payload));
                    case CONFIRM_EMBER -> Skills.confirmReset(player, ResetItem.Kind.EMBER, hand(payload));
                    case ACTIVATE -> {
                        AbilitySlot.byIndex(payload.value()).ifPresent(slot -> Abilities.activate(player, slot));
                        yield null;
                    }
                    case STATS -> {
                        if (player.connection != null) {
                            PacketDistributor.sendToPlayer(
                                    player, new CharacterStatsPayload(CharacterStats.of(player)));
                        }
                        yield null;
                    }
                };
        if (result == null) {
            return Optional.empty();
        }
        if (result != SkillRules.Result.OK) {
            LOGGER.debug(
                    "Refused {} from {}: {}",
                    payload.action(),
                    player.getGameProfile().getName(),
                    result);
            if (player.connection != null) {
                PacketDistributor.sendToPlayer(player, new SkillResultPayload(result));
            }
        }
        return Optional.of(result);
    }

    private static InteractionHand hand(SkillRequestPayload payload) {
        return payload.value() == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    private static void onSelectRace(SelectRacePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Races.Result result = payload.change()
                    ? Races.tryChange(player, payload.raceId(), payload.hand())
                    : Races.trySelect(player, payload.raceId());
            if (result == Races.Result.ACCEPTED) {
                RacePowers.showRest(player);
                PacketDistributor.sendToPlayer(player, new CharacterStatsPayload(CharacterStats.of(player)));
            } else {
                LOGGER.warn(
                        "Rejected race selection '{}' from {}: {}",
                        payload.raceId(),
                        player.getGameProfile().getName(),
                        result);
            }
            PacketDistributor.sendToPlayer(player, new RaceAnswerPayload(result));
        }
    }

    private static void onSelectClass(SelectClassPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        ClassSelection.Result result = ClassSelection.trySelect(player, payload.classId());
        String name = player.getGameProfile().getName();
        if (result == ClassSelection.Result.ACCEPTED) {
            LOGGER.info("{} selected the class '{}'", name, payload.classId());
            FirstSteps.begin(player);
        } else {
            LOGGER.warn("Rejected class selection '{}' from {}: {}", payload.classId(), name, result);
            PacketDistributor.sendToPlayer(player, new ClassSelectionRejectedPayload(result));
        }
    }
}
