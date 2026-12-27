package com.pathkindled.client.equipment;

import com.pathkindled.Pathkindled;
import com.pathkindled.client.ClientSettings;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;

// The game never enables a pack that comes with a mod, so this does it once. After that the player's choice
// counts.
@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class EquipmentPack {
    private static final ResourceLocation PLACE = Pathkindled.id("resourcepacks/vanilla_equipment");
    public static final String ID = "mod/" + PLACE;

    private static boolean given;

    private EquipmentPack() {}

    @SubscribeEvent
    public static void onPacks(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        event.addPackFinders(
                PLACE,
                PackType.CLIENT_RESOURCES,
                Component.translatable("pathkindled.pack.vanilla_equipment"),
                PackSource.BUILT_IN,
                false,
                Pack.Position.BOTTOM);
        List<String> chosen = Minecraft.getInstance().options.resourcePacks;
        if (!ClientSettings.equipmentPackGiven() && !chosen.contains(ID)) {
            chosen.addFirst(ID);
        }
        given = !ClientSettings.equipmentPackGiven();
    }

    // Not earlier: before startup is done the options do not know the keys of the mods and would lose them.
    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (given) {
            given = false;
            Minecraft.getInstance().options.save();
            ClientSettings.setEquipmentPackGiven();
        }
    }
}
