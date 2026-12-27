package com.pathkindled.client.item;

import com.pathkindled.Pathkindled;
import com.pathkindled.item.Brand;
import com.pathkindled.item.Brands;
import com.pathkindled.item.Paragraph;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class BrandTooltip {
    private BrandTooltip() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Brand brand = Brand.of(event.getItemStack());
        if (brand == null) {
            return;
        }
        MutableComponent name =
                Component.translatable("brand.pathkindled." + brand.kind().getSerializedName());
        if (brand.great()) {
            name = Component.translatable("brand.pathkindled.great", name);
        }
        List<Component> lines = event.getToolTip(), told = new ArrayList<>();
        told.add(name.withColor(brand.kind().color));
        told.addAll(Paragraph.of(Component.translatable(
                "brand.pathkindled." + brand.kind().getSerializedName() + ".text",
                Paragraph.arguments(Brands.numbers(brand)))));
        told.add(Component.empty());
        lines.addAll(Math.min(2, lines.size()), told);
    }
}
