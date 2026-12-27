package com.pathkindled.start;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.config.Balance;
import io.netty.buffer.ByteBuf;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public record FirstSteps(boolean begun, Set<Deed> done, Set<Hint> told, Optional<Hint> hint) {
    public static final FirstSteps NONE = new FirstSteps(false, Set.of(), Set.of(), Optional.empty());
    public static final Codec<FirstSteps> CODEC = RecordCodecBuilder.create(steps -> steps.group(
                    Codec.BOOL.optionalFieldOf("begun", false).forGetter(FirstSteps::begun),
                    names(Deed.values()).optionalFieldOf("done", Set.of()).forGetter(FirstSteps::done),
                    names(Hint.values()).optionalFieldOf("told", Set.of()).forGetter(FirstSteps::told))
            .apply(steps, (begun, done, told) -> new FirstSteps(begun, done, told, Optional.empty())));
    public static final StreamCodec<ByteBuf, FirstSteps> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(
            index -> index <= 0 || index > Hint.values().length
                    ? NONE
                    : new FirstSteps(true, Set.of(), Set.of(), Optional.of(Hint.values()[index - 1])),
            steps -> steps.hint.map(hint -> hint.ordinal() + 1).orElse(0));
    private static final int QUIET_SECONDS = 4;

    // names written by another version are skipped
    private static <E extends Enum<E> & StringRepresentable> Codec<Set<E>> names(E[] all) {
        return Codec.STRING
                .listOf()
                .xmap(
                        list -> {
                            Set<E> set = new LinkedHashSet<>();
                            for (E one : all) {
                                if (list.contains(one.getSerializedName())) {
                                    set.add(one);
                                }
                            }
                            return set;
                        },
                        set -> set.stream()
                                .map(StringRepresentable::getSerializedName)
                                .toList());
    }

    public static FirstSteps of(ServerPlayer player) {
        return player.getData(CharacterAttachments.FIRST_STEPS);
    }

    private FirstSteps with(Optional<Hint> next) {
        return new FirstSteps(begun, done, told, next);
    }

    private static <E extends Enum<E>> Set<E> and(Set<E> set, E one) {
        EnumSet<E> more = EnumSet.of(one);
        more.addAll(set);
        return more;
    }

    public static void begin(ServerPlayer player) {
        FirstSteps steps = of(player);
        if (!steps.begun) {
            player.setData(
                    CharacterAttachments.FIRST_STEPS, new FirstSteps(true, steps.done, steps.told, Optional.empty()));
            clock(player)[0] = -QUIET_SECONDS;
            if (Balance.starterKit) {
                StarterKit.give(player);
            }
        }
        Deeds.recall(player);
    }

    static void done(ServerPlayer player, Deed deed) {
        FirstSteps steps = of(player);
        if (!steps.done.contains(deed)) {
            player.setData(
                    CharacterAttachments.FIRST_STEPS,
                    new FirstSteps(steps.begun, and(steps.done, deed), steps.told, steps.hint));
        }
    }

    private static int[] clock(ServerPlayer player) {
        return player.getData(CharacterAttachments.HINT_CLOCK);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && !(player instanceof FakePlayer)
                && player.getData(CharacterAttachments.CHARACTER)
                        .characterClass()
                        .isPresent()) {
            FirstSteps steps = of(player);
            if (!steps.begun) {
                player.setData(
                        CharacterAttachments.FIRST_STEPS,
                        new FirstSteps(true, steps.done, EnumSet.allOf(Hint.class), Optional.empty()));
            }
            Deeds.recall(player);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.tickCount % 20 == 7
                && player.hasData(CharacterAttachments.FIRST_STEPS)) {
            second(player);
        }
    }

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getCrafting().getItem() instanceof PathkindledWeapon weapon && weapon.ultimate() != null) {
            Deeds.done(event.getEntity(), Deed.ULTIMATE_WEAPON_MADE);
        }
    }

    static void second(ServerPlayer player) {
        FirstSteps steps = of(player);
        if (!steps.begun || steps.told.size() == Hint.values().length || !player.isAlive() || player.isSpectator()) {
            return;
        }
        int[] clock = clock(player);
        if (steps.hint.isPresent()) {
            Hint hint = steps.hint.get();
            boolean did = hint.until != null && steps.done.contains(hint.until);
            if (did || ++clock[0] >= hint.seconds) {
                clock[0] = -QUIET_SECONDS;
                player.setData(
                        CharacterAttachments.FIRST_STEPS,
                        new FirstSteps(true, steps.done, and(steps.told, hint), Optional.empty()));
            }
            return;
        }
        if (++clock[0] < 0) {
            return;
        }
        for (Hint hint : Hint.values()) {
            if (!steps.told.contains(hint)
                    && !(hint.until != null && steps.done.contains(hint.until))
                    && hint.fits(player)) {
                clock[0] = 0;
                player.setData(CharacterAttachments.FIRST_STEPS, steps.with(Optional.of(hint)));
                return;
            }
        }
    }
}
