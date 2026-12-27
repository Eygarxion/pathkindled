package com.pathkindled.client.classselection;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterData;
import com.pathkindled.character.ClassSelection;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class ClassSelectionClient {
    private ClassSelectionClient() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        // no record yet means the server has not answered
        Optional<CharacterData> data = minecraft.player.getExistingData(CharacterAttachments.CHARACTER);
        boolean mustChoose = data.isPresent()
                && !data.get().protectedRecord()
                && data.get().characterClass().isEmpty();

        if (minecraft.screen instanceof ClassSelectionScreen screen && screen.isMandatory()) {
            if (data.isPresent() && data.get().characterClass().isPresent()) {
                screen.onAccepted();
            } else if (!mustChoose) {
                minecraft.setScreen(null);
            }
        } else if (mustChoose
                && !RaceSelectionClient.mustChoose()
                && minecraft.screen == null
                && minecraft.getOverlay() == null) {
            minecraft.setScreen(new ClassSelectionScreen(ClassSelectionScreen.Mode.MANDATORY));
        }
    }

    public static void onRejected(ClassSelection.Result reason) {
        if (Minecraft.getInstance().screen instanceof ClassSelectionScreen screen) {
            screen.onRejected(reason);
        }
    }
}
