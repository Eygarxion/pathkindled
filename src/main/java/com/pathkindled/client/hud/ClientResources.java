package com.pathkindled.client.hud;

import net.minecraft.Util;

public final class ClientResources {
    private static float amount;
    private static float maximum;
    private static float perSecond;
    private static long receivedMillis;

    private ClientResources() {}

    public static void onSync(float newAmount, float newMaximum, float newPerSecond) {
        amount = newAmount;
        maximum = newMaximum;
        perSecond = newPerSecond;
        receivedMillis = Util.getMillis();
    }

    public static float maximum() {
        return maximum;
    }

    public static float current() {
        float elapsed = (Util.getMillis() - receivedMillis) / 1000.0F;
        return Math.max(0.0F, Math.min(maximum, amount + perSecond * elapsed));
    }
}
