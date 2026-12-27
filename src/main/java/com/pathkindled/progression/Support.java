package com.pathkindled.progression;

import com.pathkindled.api.SupportEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;

public final class Support {
    private Support() {}

    public static void given(Entity giver, LivingEntity receiver, float amount) {
        if (giver instanceof ServerPlayer supporter && supporter != receiver && amount > 0.0F) {
            Shares.helped(supporter, receiver);
            NeoForge.EVENT_BUS.post(new SupportEvent(supporter, receiver, amount));
        }
    }
}
