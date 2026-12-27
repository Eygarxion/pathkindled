package com.pathkindled.client.classselection;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.item.RaceStone;
import com.pathkindled.race.RaceData;
import com.pathkindled.race.Races;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class RaceSelectionClient {
    private RaceSelectionClient() {}

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        RaceStone.circle = RaceSelectionClient::change;
    }

    private static Optional<RaceData> data(Minecraft minecraft) {
        return minecraft.player.getExistingData(CharacterAttachments.RACE);
    }

    static boolean mustChoose() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null
                && data(minecraft).filter(RaceData::isOpen).isPresent();
    }

    // Before the class screen, which has to find this one already open.
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        boolean open = mustChoose();
        if (minecraft.screen instanceof RaceSelectionScreen screen && screen.isMandatory()) {
            if (!open && data(minecraft).isPresent()) {
                screen.onAccepted();
            }
        } else if (open
                && (minecraft.screen == null
                        || minecraft.screen instanceof ClassSelectionScreen shown && shown.isMandatory())
                && minecraft.getOverlay() == null) {
            minecraft.setScreen(new RaceSelectionScreen(RaceSelectionScreen.Mode.MANDATORY, InteractionHand.MAIN_HAND));
        }
    }

    private static void change(InteractionHand hand) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen == null && minecraft.player != null && !mustChoose()) {
            minecraft.setScreen(new RaceSelectionScreen(RaceSelectionScreen.Mode.CHANGE, hand));
        }
    }

    public static void onAnswer(Races.Result result) {
        if (Minecraft.getInstance().screen instanceof RaceSelectionScreen screen) {
            screen.onAnswer(result);
        }
    }
}
