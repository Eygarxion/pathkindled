package com.pathkindled.client.skill;

import com.pathkindled.item.ResetItem;
import com.pathkindled.network.SkillRequestPayload;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ResetConfirmation {
    private ResetConfirmation() {}

    public static void open(ResetItem.Kind kind, InteractionHand hand) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen != null) {
            return;
        }
        String key = "screen.pathkindled.reset." + (kind == ResetItem.Kind.ECHO ? "echo" : "ember");
        minecraft.setScreen(new ConfirmScreen(
                confirmed -> {
                    minecraft.setScreen(null);
                    if (confirmed) {
                        PacketDistributor.sendToServer(new SkillRequestPayload(
                                kind == ResetItem.Kind.ECHO
                                        ? SkillRequestPayload.Action.CONFIRM_ECHO
                                        : SkillRequestPayload.Action.CONFIRM_EMBER,
                                Optional.empty(),
                                hand == InteractionHand.OFF_HAND ? 1 : 0));
                    }
                },
                Component.translatable(key + ".title"),
                Component.translatable(key + ".message"),
                Component.translatable("screen.pathkindled.reset.confirm"),
                Component.translatable("screen.pathkindled.reset.cancel")));
    }
}
