package com.pathkindled.start;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterData;
import com.pathkindled.progression.Leveling;
import com.pathkindled.race.RacePowers;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Deeds {
    private static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
            DeferredRegister.create(Registries.TRIGGER_TYPE, Pathkindled.MOD_ID);
    private static final Supplier<DeedTrigger> DEED = TRIGGERS.register("deed", DeedTrigger::new);
    private static final Supplier<LevelTrigger> LEVEL = TRIGGERS.register("level", LevelTrigger::new);

    private Deeds() {}

    public static void register(IEventBus modBus) {
        TRIGGERS.register(modBus);
    }

    public static void done(Player who, Deed deed) {
        if (who instanceof ServerPlayer player && !(player instanceof FakePlayer) && player.connection != null) {
            DEED.get().trigger(player, deed);
            FirstSteps.done(player, deed);
        }
    }

    public static void leveled(Player who) {
        if (who instanceof ServerPlayer player && !(player instanceof FakePlayer) && player.connection != null) {
            LEVEL.get()
                    .trigger(
                            player,
                            player.getData(CharacterAttachments.CHARACTER).level());
        }
    }

    static void recall(ServerPlayer player) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        if (data.characterClass().isPresent()) {
            done(player, Deed.CHOSEN);
            leveled(player);
            // The other races do not use their power, it works by itself.
            if (RacePowers.of(player).isEmpty()) {
                done(player, Deed.RACE_POWER_USED);
            }
            if (!data.skills().paid().isEmpty()) {
                done(player, Deed.POINT_SPENT);
            }
            FirstSteps.of(player).done().forEach(deed -> DEED.get().trigger(player, deed));
        }
    }

    private static final class DeedTrigger extends SimpleCriterionTrigger<DeedTrigger.Instance> {
        record Instance(Optional<ContextAwarePredicate> player, Deed deed) implements SimpleInstance {
            static final Codec<Instance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                            EntityPredicate.ADVANCEMENT_CODEC
                                    .optionalFieldOf("player")
                                    .forGetter(Instance::player),
                            StringRepresentable.fromEnum(Deed::values)
                                    .fieldOf("deed")
                                    .forGetter(Instance::deed))
                    .apply(instance, Instance::new));
        }

        @Override
        public Codec<Instance> codec() {
            return Instance.CODEC;
        }

        void trigger(ServerPlayer player, Deed deed) {
            trigger(player, instance -> instance.deed() == deed);
        }
    }

    private static final class LevelTrigger extends SimpleCriterionTrigger<LevelTrigger.Instance> {
        record Instance(Optional<ContextAwarePredicate> player, int level) implements SimpleInstance {
            static final Codec<Instance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                            EntityPredicate.ADVANCEMENT_CODEC
                                    .optionalFieldOf("player")
                                    .forGetter(Instance::player),
                            Codec.intRange(1, Leveling.MAX_LEVEL)
                                    .fieldOf("level")
                                    .forGetter(Instance::level))
                    .apply(instance, Instance::new));
        }

        @Override
        public Codec<Instance> codec() {
            return Instance.CODEC;
        }

        void trigger(ServerPlayer player, int level) {
            trigger(player, instance -> level >= instance.level());
        }
    }
}
