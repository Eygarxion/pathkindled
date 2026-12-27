package com.pathkindled.client;

import static net.minecraft.commands.Commands.literal;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterData;
import com.pathkindled.client.classselection.ClassSelectionScreen;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class ClientDebugCommands {
    private ClientDebugCommands() {}

    @SubscribeEvent
    public static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher()
                .register(literal("pathkindledclient")
                        .then(literal("info").executes(context -> {
                            Optional<CharacterData> received =
                                    Minecraft.getInstance().player.getExistingData(CharacterAttachments.CHARACTER);
                            Component className = received.map(CharacterData::classDisplayName)
                                    .orElse(Component.translatable("commands.pathkindledclient.info.not_received"));
                            String key = received.filter(CharacterData::protectedRecord)
                                            .isPresent()
                                    ? "commands.pathkindledclient.info.protected"
                                    : "commands.pathkindledclient.info";
                            context.getSource().sendSuccess(() -> Component.translatable(key, className), false);
                            return 1;
                        }))
                        .then(literal("preview").executes(context -> {
                            Minecraft minecraft = Minecraft.getInstance();
                            minecraft.tell(() ->
                                    minecraft.setScreen(new ClassSelectionScreen(ClassSelectionScreen.Mode.PREVIEW)));
                            return 1;
                        })));
    }
}
