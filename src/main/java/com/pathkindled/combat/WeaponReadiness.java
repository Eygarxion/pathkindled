package com.pathkindled.combat;

import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;

public final class WeaponReadiness {
    public static Predicate<ResourceLocation> client = ability -> true;
    public static DoubleSupplier clientMana = () -> Double.MAX_VALUE;

    private WeaponReadiness() {}

    static boolean isReady(ResourceLocation ability) {
        return client.test(ability);
    }
}
