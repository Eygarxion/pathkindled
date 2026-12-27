package com.pathkindled.client.race;

import com.pathkindled.Pathkindled;
import com.pathkindled.race.Diet;
import com.pathkindled.race.Eating;
import com.pathkindled.race.Foods;
import com.pathkindled.race.Race;
import com.pathkindled.race.Races;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
final class FoodLines {
    private FoodLines() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Player player = event.getEntity();
        if (player == null || !Foods.isFood(event.getItemStack())) {
            return;
        }
        Race race = Races.of(player).orElse(null);
        if (race == null || race.diet == Diet.OMNIVORE) {
            return;
        }
        boolean may = Eating.may(player, event.getItemStack());
        event.getToolTip()
                .add(Component.translatable("food.pathkindled."
                                + Foods.kind(event.getItemStack(), player.level())
                                        .name()
                                        .toLowerCase(Locale.ROOT))
                        .withStyle(may ? ChatFormatting.DARK_GREEN : ChatFormatting.RED));
        if (!may) {
            event.getToolTip()
                    .add(Component.translatable("food.pathkindled.refused").withStyle(ChatFormatting.RED));
        }
    }
}
