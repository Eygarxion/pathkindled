package com.pathkindled.race;

import com.mojang.logging.LogUtils;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.item.RaceStone;
import com.pathkindled.resource.Resources;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.slf4j.Logger;

public final class Races {
    public enum Result {
        ACCEPTED,
        UNKNOWN_RACE,
        ALREADY_SELECTED,
        NO_STONE,
        SAME_RACE
    }

    private static final Logger LOGGER = LogUtils.getLogger();

    private Races() {}

    public static Optional<Race> of(Entity entity) {
        return entity instanceof Player player
                ? player.getExistingData(CharacterAttachments.RACE).flatMap(RaceData::race)
                : Optional.empty();
    }

    public static boolean is(Entity entity, Race race) {
        return of(entity).filter(own -> own == race).isPresent();
    }

    public static RaceState state(Player player) {
        return player.getData(CharacterAttachments.RACE_STATE);
    }

    public static Result trySelect(Player player, String id) {
        if (!player.getData(CharacterAttachments.RACE).isOpen()) {
            return Result.ALREADY_SELECTED;
        }
        return Race.byId(id)
                .map(race -> {
                    set(player, race);
                    return Result.ACCEPTED;
                })
                .orElse(Result.UNKNOWN_RACE);
    }

    public static Result tryChange(Player player, String id, InteractionHand hand) {
        ItemStack stone = player.getItemInHand(hand);
        if (!(stone.getItem() instanceof RaceStone)) {
            return Result.NO_STONE;
        }
        Optional<Race> wanted = Race.byId(id);
        if (wanted.isEmpty()) {
            return Result.UNKNOWN_RACE;
        }
        if (is(player, wanted.get())) {
            return Result.SAME_RACE;
        }
        stone.consume(1, player);
        set(player, wanted.get());
        return Result.ACCEPTED;
    }

    public static void set(Player player, Race race) {
        RaceTraits.leave(player);
        player.setData(CharacterAttachments.RACE, RaceData.of(race));
        player.removeData(CharacterAttachments.RACE_STATE);
        apply(player);
        if (player.level().isClientSide()) {
            return;
        }
        Resources.set(player, Resources.current(player));
        LOGGER.info("{} selected the race '{}'", player.getGameProfile().getName(), race.id());
    }

    public static void clear(Player player) {
        RaceTraits.leave(player);
        player.setData(CharacterAttachments.RACE, RaceData.NONE);
        player.removeData(CharacterAttachments.RACE_STATE);
        apply(player);
    }

    public static void apply(Player player) {
        Optional<Race> race = of(player);
        for (int index = 0; index < Race.MOST_GIFTS; index++) {
            var id = Race.modifier(index);
            for (Race any : Race.values()) {
                if (index < any.gifts.size()) {
                    AttributeInstance changed =
                            player.getAttribute(any.gifts.get(index).attribute());
                    if (changed != null) {
                        changed.removeModifier(id);
                    }
                }
            }
        }
        race.ifPresent(own -> {
            for (int index = 0; index < own.gifts.size(); index++) {
                Race.Gift gift = own.gifts.get(index);
                AttributeInstance changed = player.getAttribute(gift.attribute());
                if (changed != null) {
                    changed.addOrReplacePermanentModifier(
                            new AttributeModifier(Race.modifier(index), gift.amount(), gift.operation()));
                }
            }
        });
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        player.refreshDimensions();
    }

    public static boolean isOpen(Player player) {
        return player.getExistingData(CharacterAttachments.RACE)
                .map(RaceData::isOpen)
                .orElse(false);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.setData(CharacterAttachments.RACE, player.getData(CharacterAttachments.RACE));
            apply(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        apply(event.getEntity());
    }

    public static double scale(LivingEntity entity) {
        return entity.getAttributes().hasAttribute(Attributes.SCALE) ? entity.getScale() : 1.0;
    }
}
