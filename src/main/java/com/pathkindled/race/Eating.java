package com.pathkindled.race;

import java.util.Locale;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class Eating {
    private Eating() {}

    public static boolean may(Player player, ItemStack food) {
        return Races.of(player)
                .map(race -> race.diet == Diet.OMNIVORE || race.diet.eats(Foods.kind(food, player.level())))
                .orElse(true);
    }

    private static void refuse(Player player) {
        if (!player.level().isClientSide()) {
            Races.of(player)
                    .ifPresent(race -> RaceTraits.tell(
                            player,
                            "message.pathkindled.not_for_" + race.diet.name().toLowerCase(Locale.ROOT)));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (Foods.isFood(event.getItemStack())
                && event.getEntity()
                        .canEat(event.getItemStack()
                                .getFoodProperties(event.getEntity())
                                .canAlwaysEat())
                && !may(event.getEntity(), event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            refuse(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onStart(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player player
                && Foods.isFood(event.getItem())
                && !may(player, event.getItem())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockState state = level.getBlockState(event.getPos());
        ItemStack dish = new ItemStack(state.getBlock());
        if (dish.isEmpty()
                || !(state.getBlock() instanceof CakeBlock
                        || state.getBlock() instanceof CandleCakeBlock
                        || dish.is(Tags.Items.FOODS_EDIBLE_WHEN_PLACED))
                || player.isSecondaryUseActive()
                || event.getHand() != InteractionHand.MAIN_HAND && event.getHand() != InteractionHand.OFF_HAND
                || may(player, dish)) {
            return;
        }
        event.setUseBlock(TriState.FALSE);
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            refuse(player);
        }
    }

    @SubscribeEvent
    public static void onTags(TagsUpdatedEvent event) {
        Foods.forget();
    }

    @SubscribeEvent
    public static void onData(OnDatapackSyncEvent event) {
        Foods.forget();
    }
}
