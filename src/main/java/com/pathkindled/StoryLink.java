package com.pathkindled;

import com.pathkindled.api.PathkindledApi;
import com.pathkindled.progression.Shares;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;

// Talks to The Undying Crown through inter-mod messages, so this mod compiles and runs without it.
final class StoryLink {
    static final String STORY = "undying_crown";

    private StoryLink() {}

    static void send(InterModEnqueueEvent event) {
        InterModComms.sendTo(STORY, "level_source", () -> (ToIntFunction<ServerPlayer>) PathkindledApi::level);
    }

    @SuppressWarnings("unchecked")
    static void receive(InterModProcessEvent event) {
        event.getIMCStream("parties"::equals)
                .forEach(message -> Shares.know((BiPredicate<ServerPlayer, ServerPlayer>)
                        message.messageSupplier().get()));
    }
}
