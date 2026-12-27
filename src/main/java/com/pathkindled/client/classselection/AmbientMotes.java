package com.pathkindled.client.classselection;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

final class AmbientMotes {
    private static final int COUNT = 26;
    private static final int AMBER = 0xFFB65C;

    private static final float TOP = 0.20F;
    private static final float BOTTOM = 0.78F;

    private final float[] x = new float[COUNT];
    private final float[] y = new float[COUNT];
    private final float[] riseSpeed = new float[COUNT];
    private final float[] swayPhase = new float[COUNT];
    private final float[] twinklePhase = new float[COUNT];
    private final boolean[] amber = new boolean[COUNT];
    private final boolean[] large = new boolean[COUNT];
    private float time;

    AmbientMotes() {
        RandomSource random = RandomSource.create(0x50415448L);
        for (int index = 0; index < COUNT; index++) {
            x[index] = random.nextFloat();
            y[index] = Mth.lerp(random.nextFloat(), TOP, BOTTOM);
            riseSpeed[index] = Mth.lerp(random.nextFloat(), 0.006F, 0.018F);
            swayPhase[index] = random.nextFloat() * Mth.TWO_PI;
            twinklePhase[index] = random.nextFloat() * Mth.TWO_PI;
            amber[index] = random.nextFloat() < 0.6F;
            large[index] = random.nextFloat() < 0.3F;
        }
    }

    void advance(float seconds) {
        time += seconds;
        for (int index = 0; index < COUNT; index++) {
            y[index] -= riseSpeed[index] * seconds;
            if (y[index] < TOP) {
                y[index] += BOTTOM - TOP;
            }
        }
    }

    void render(GuiGraphics graphics, int width, int height, float pixelSize, int quietLeft) {
        for (int index = 0; index < COUNT; index++) {
            float moteX = (x[index] + 0.012F * Mth.sin(time * 0.5F + swayPhase[index])) * width;
            float moteY = y[index] * height;

            float band = (y[index] - TOP) / (BOTTOM - TOP);
            float edgeFade = Mth.clamp(Math.min(band, 1.0F - band) * 6.0F, 0.0F, 1.0F);
            float textFade = Mth.clamp((quietLeft - moteX) / (0.05F * width), 0.0F, 1.0F);
            float twinkle = 0.55F + 0.45F * Mth.sin(time * 1.3F + twinklePhase[index]);
            float alpha = edgeFade * textFade * twinkle * (large[index] ? 0.75F : 0.6F);
            if (alpha < 0.02F) {
                continue;
            }

            int rgb = amber[index] ? AMBER : UiDraw.TURQUOISE;
            float size = large[index] ? pixelSize * 2.0F : pixelSize;
            graphics.pose().pushPose();
            graphics.pose().translate(moteX, moteY, 0.0F);
            graphics.pose().scale(size, size, 1.0F);
            int halo = UiDraw.argb(rgb, alpha * 0.3F);
            graphics.fill(-1, 0, 2, 1, halo);
            graphics.fill(0, -1, 1, 2, halo);
            graphics.fill(0, 0, 1, 1, UiDraw.argb(rgb, alpha));
            graphics.pose().popPose();
        }
    }
}
