package com.pathkindled.character;

import com.mojang.serialization.Codec;
import com.pathkindled.Pathkindled;
import com.pathkindled.assassin.AssassinState;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.Barriers;
import com.pathkindled.combat.Casts;
import com.pathkindled.combat.CombatMarks;
import com.pathkindled.combat.Controls;
import com.pathkindled.kit.Dots;
import com.pathkindled.kit.KitState;
import com.pathkindled.progression.Progression;
import com.pathkindled.race.RaceData;
import com.pathkindled.race.RaceState;
import com.pathkindled.resource.ResourceState;
import com.pathkindled.skill.AbilitySlot;
import com.pathkindled.skill.Skills;
import com.pathkindled.start.FirstSteps;
import com.pathkindled.summon.Summons;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class CharacterAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Pathkindled.MOD_ID);

    public static final Supplier<AttachmentType<CharacterData>> CHARACTER =
            ATTACHMENT_TYPES.register("character", () -> AttachmentType.builder(() -> CharacterData.UNSELECTED)
                    .serialize(CharacterData.CODEC)
                    .copyOnDeath()
                    .sync((holder, recipient) -> holder == recipient, CharacterData.STREAM_CODEC)
                    .build());

    public static final Supplier<AttachmentType<RaceData>> RACE =
            ATTACHMENT_TYPES.register("race", () -> AttachmentType.builder(() -> RaceData.NONE)
                    .serialize(RaceData.CODEC)
                    .copyOnDeath()
                    .sync(RaceData.STREAM_CODEC)
                    .build());

    public static final Supplier<AttachmentType<RaceState>> RACE_STATE = ATTACHMENT_TYPES.register(
            "race_state", () -> AttachmentType.builder(RaceState::new).build());

    public static final Supplier<AttachmentType<ResourceState>> RESOURCE =
            ATTACHMENT_TYPES.register("resource", () -> AttachmentType.builder(ResourceState::new)
                    .serialize(ResourceState.CODEC)
                    .build());

    // Saved, or dying would skip a 90 second cooldown.
    public static final Supplier<AttachmentType<long[]>> ABILITY_COOLDOWNS = ATTACHMENT_TYPES.register(
            "ability_cooldowns", () -> AttachmentType.builder(() -> new long[AbilitySlot.values().length])
                    .serialize(Codec.LONG
                            .listOf()
                            .xmap(
                                    list -> {
                                        long[] readyAt = new long[AbilitySlot.values().length];
                                        for (int index = 0; index < Math.min(readyAt.length, list.size()); index++) {
                                            readyAt[index] = list.get(index);
                                        }
                                        return readyAt;
                                    },
                                    readyAt -> Arrays.stream(readyAt).boxed().toList()))
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<Map<ResourceLocation, Long>>> WEAPON_COOLDOWNS =
            ATTACHMENT_TYPES.register(
                    "weapon_cooldowns", () -> AttachmentType.<Map<ResourceLocation, Long>>builder(() -> new HashMap<>())
                            .serialize(Codec.unboundedMap(ResourceLocation.CODEC, Codec.LONG)
                                    .xmap(HashMap::new, map -> map))
                            .copyOnDeath()
                            .build());

    public static final Supplier<AttachmentType<long[]>> HIT_STREAK = ATTACHMENT_TYPES.register(
            "hit_streak", () -> AttachmentType.builder(() -> new long[2]).build());

    public static final Supplier<AttachmentType<Map<UUID, CombatMarks.Mark>>> COMBAT_MARKS = ATTACHMENT_TYPES.register(
            "combat_marks", () -> AttachmentType.<Map<UUID, CombatMarks.Mark>>builder(() -> new HashMap<>())
                    .build());

    public static final Supplier<AttachmentType<Afflictions.State>> AFFLICTIONS = ATTACHMENT_TYPES.register(
            "afflictions", () -> AttachmentType.builder(Afflictions.State::new).build());

    public static final Supplier<AttachmentType<Controls.State>> CONTROLS = ATTACHMENT_TYPES.register(
            "controls", () -> AttachmentType.builder(Controls.State::new).build());

    public static final Supplier<AttachmentType<Barriers.State>> BARRIER = ATTACHMENT_TYPES.register(
            "barrier", () -> AttachmentType.builder(Barriers.State::new).build());

    public static final Supplier<AttachmentType<Dots.State>> DOTS = ATTACHMENT_TYPES.register(
            "dots", () -> AttachmentType.builder(Dots.State::new).build());

    public static final Supplier<AttachmentType<KitState>> KIT = ATTACHMENT_TYPES.register(
            "kit", () -> AttachmentType.builder(KitState::new).build());

    public static final Supplier<AttachmentType<Summons.Companion>> COMPANION =
            ATTACHMENT_TYPES.register("companion", () -> AttachmentType.builder(() -> Summons.Companion.NONE)
                    .serialize(Summons.Companion.CODEC)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<List<Casts.Pending>>> PENDING_CASTS = ATTACHMENT_TYPES.register(
            "pending_casts", () -> AttachmentType.<List<Casts.Pending>>builder(() -> new ArrayList<>())
                    .build());

    public static final Supplier<AttachmentType<AssassinState>> ASSASSIN = ATTACHMENT_TYPES.register(
            "assassin", () -> AttachmentType.builder(AssassinState::new).build());

    public static final Supplier<AttachmentType<FirstSteps>> FIRST_STEPS =
            ATTACHMENT_TYPES.register("first_steps", () -> AttachmentType.builder(() -> FirstSteps.NONE)
                    .serialize(FirstSteps.CODEC)
                    .copyOnDeath()
                    .sync((holder, recipient) -> holder == recipient, FirstSteps.STREAM_CODEC)
                    .build());

    public static final Supplier<AttachmentType<int[]>> HINT_CLOCK = ATTACHMENT_TYPES.register(
            "hint_clock", () -> AttachmentType.builder(() -> new int[1]).build());

    private CharacterAttachments() {}

    public static void register(IEventBus modBus) {
        ATTACHMENT_TYPES.register(modBus);
    }

    public static boolean trySetClass(Player player, Optional<CharacterClass> newClass) {
        CharacterData data = player.getData(CHARACTER);
        if (data.protectedRecord()) {
            return false;
        }
        player.setData(CHARACTER, data.withClass(newClass));
        Progression.refreshHealth(player);
        Skills.refresh(player);
        return true;
    }
}
