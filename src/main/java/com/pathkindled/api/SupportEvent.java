package com.pathkindled.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;

public final class SupportEvent extends Event {
    private final ServerPlayer supporter;
    private final LivingEntity receiver;
    private final float amount;

    public SupportEvent(ServerPlayer supporter, LivingEntity receiver, float amount) {
        this.supporter = supporter;
        this.receiver = receiver;
        this.amount = amount;
    }

    public ServerPlayer supporter() {
        return supporter;
    }

    public LivingEntity receiver() {
        return receiver;
    }

    public float amount() {
        return amount;
    }
}
