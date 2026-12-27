package com.pathkindled.resource;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public final class ResourceState {
    public static final Codec<ResourceState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.FLOAT.optionalFieldOf("amount", 0.0F).forGetter(state -> state.amount),
                    Codec.STRING.optionalFieldOf("class", "").forGetter(state -> state.owner),
                    Codec.BOOL.optionalFieldOf("start_empty", false).forGetter(state -> state.startEmpty))
            .apply(instance, ResourceState::new));

    float amount;
    String owner;
    boolean startEmpty;

    float sentRate = Float.NaN;
    float sentMaximum = Float.NaN;
    int ticksSinceSync;

    public ResourceState() {
        this(0.0F, "", false);
    }

    private ResourceState(float amount, String owner, boolean startEmpty) {
        this.startEmpty = startEmpty;
        this.amount = Float.isFinite(amount) ? Math.max(0.0F, amount) : 0.0F;
        this.owner = owner;
    }
}
