package com.pathkindled.client.classselection;

import com.mojang.blaze3d.systems.RenderSystem;
import com.pathkindled.Pathkindled;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class SceneEffects {
    static final ResourceLocation WATERFALL = ResourceLocation.fromNamespaceAndPath(
            Pathkindled.MOD_ID, "textures/gui/class_selection/waterfall_flow.png");

    private static final int[] STARS = {
        1654, 13, 431, 18, 345, 19, 1343, 25, 1255, 33, 537, 44, 1628, 55, 1241, 144, 1327, 153
    };

    private static final int WATERFALL_X = 160;
    private static final int WATERFALL_Y = 395;
    private static final int WATERFALL_WIDTH = 185;
    private static final int WATERFALL_HEIGHT = 355;
    private static final int WATERFALL_FRAMES = 12;
    private static final float WATERFALL_FRAMES_PER_SECOND = 9.0F;

    private SceneEffects() {}

    static void render(GuiGraphics graphics, ClassSelectionLayout layout, float seconds) {
        renderWaterfall(graphics, layout, seconds);
        renderStars(graphics, layout, seconds);
    }

    private static void renderWaterfall(GuiGraphics graphics, ClassSelectionLayout layout, float seconds) {
        int x = Math.round(layout.screenX(WATERFALL_X));
        int y = Math.round(layout.screenY(WATERFALL_Y));
        int width = Math.round(WATERFALL_WIDTH * layout.backgroundScale());
        int height = Math.round(WATERFALL_HEIGHT * layout.backgroundScale());
        if (x + width <= 0 || y + height <= 0) {
            return;
        }
        float position = seconds * WATERFALL_FRAMES_PER_SECOND;
        int frame = Mth.floor(position) % WATERFALL_FRAMES;
        float blend = position - Mth.floor(position);
        RenderSystem.enableBlend();
        drawWaterfallFrame(graphics, x, y, width, height, frame, 1.0F - blend);
        drawWaterfallFrame(graphics, x, y, width, height, (frame + 1) % WATERFALL_FRAMES, blend);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawWaterfallFrame(
            GuiGraphics graphics, int x, int y, int width, int height, int frame, float alpha) {
        graphics.setColor(1.0F, 1.0F, 1.0F, alpha);
        graphics.blit(
                WATERFALL,
                x,
                y,
                width,
                height,
                0.0F,
                frame * WATERFALL_HEIGHT,
                WATERFALL_WIDTH,
                WATERFALL_HEIGHT,
                WATERFALL_WIDTH,
                WATERFALL_HEIGHT * WATERFALL_FRAMES);
    }

    private static void renderStars(GuiGraphics graphics, ClassSelectionLayout layout, float seconds) {
        float pixel = layout.motePixel();
        for (int index = 0; index < STARS.length / 2; index++) {
            float x = layout.screenX(STARS[index * 2]);
            float y = layout.screenY(STARS[index * 2 + 1]);
            if (y < 0.0F) {
                continue;
            }
            float glow = 0.5F + 0.5F * Mth.sin(seconds * (0.5F + 0.13F * index) + index * 1.7F);
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0.0F);
            graphics.pose().scale(pixel, pixel, 1.0F);
            int arms = UiDraw.argb(UiDraw.WHITE, 0.22F * glow);
            graphics.fill(-1, 0, 2, 1, arms);
            graphics.fill(0, -1, 1, 2, arms);
            graphics.fill(0, 0, 1, 1, UiDraw.argb(UiDraw.WHITE, 0.55F * glow));
            graphics.pose().popPose();
        }
    }
}
