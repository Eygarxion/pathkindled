package com.pathkindled.client.item;

import com.pathkindled.Pathkindled;
import com.pathkindled.item.KingsCrown;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddAttributeTooltipsEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class CrownTooltip {
    private CrownTooltip() {}

    @SubscribeEvent
    public static void onTooltip(AddAttributeTooltipsEvent event) {
        if (KingsCrown.is(event.getStack())) {
            event.addTooltipLines(
                    Component.empty(),
                    Component.translatable("tooltip.pathkindled.crown.will").withStyle(ChatFormatting.GOLD),
                    Component.translatable(
                                    "tooltip.pathkindled.crown.will.text",
                                    percent(KingsCrown.WILL_BELOW),
                                    percent(KingsCrown.WILL_BARRIER),
                                    KingsCrown.WILL_SECONDS,
                                    KingsCrown.WILL_REST)
                            .withStyle(ChatFormatting.GRAY),
                    Component.translatable("tooltip.pathkindled.crown.legacy").withStyle(ChatFormatting.GOLD),
                    Component.translatable("tooltip.pathkindled.crown.legacy.text")
                            .withStyle(ChatFormatting.GRAY));
        }
    }

    private static int percent(double share) {
        return (int) Math.round(share * 100.0);
    }
}
