package com.pathkindled.client.classselection;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

final class UiDraw {
    static final int TURQUOISE = 0x5EEAD4;
    static final int CYAN = 0x2DD4BF;
    static final int NAVY = 0x0B1730;
    static final int WHITE = 0xFFFFFF;

    private UiDraw() {}

    static int argb(int rgb, float alpha) {
        return Mth.clamp(Math.round(alpha * 255.0F), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int fromRgb, int toRgb, float progress) {
        float t = Mth.clamp(progress, 0.0F, 1.0F);
        int red = Math.round(Mth.lerp(t, fromRgb >> 16 & 0xFF, toRgb >> 16 & 0xFF));
        int green = Math.round(Mth.lerp(t, fromRgb >> 8 & 0xFF, toRgb >> 8 & 0xFF));
        int blue = Math.round(Mth.lerp(t, fromRgb & 0xFF, toRgb & 0xFF));
        return red << 16 | green << 8 | blue;
    }

    static float easeOut(float progress) {
        float t = 1.0F - Mth.clamp(progress, 0.0F, 1.0F);
        return 1.0F - t * t * t;
    }

    static void centeredText(
            GuiGraphics graphics,
            Font font,
            Component text,
            float centerX,
            float y,
            float scale,
            int rgb,
            float alpha) {
        centeredText(graphics, font, text.getVisualOrderText(), centerX, y, scale, rgb, alpha);
    }

    static void centeredText(
            GuiGraphics graphics,
            Font font,
            FormattedCharSequence text,
            float centerX,
            float y,
            float scale,
            int rgb,
            float alpha) {
        // the font treats an alpha below 4 as opaque
        if (alpha < 0.03F) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(centerX - font.width(text) * scale / 2.0F, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, argb(rgb, alpha), true);
        graphics.pose().popPose();
    }

    static void roundedRect(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x + 1, y, x + width - 1, y + 1, color);
        graphics.fill(x, y + 1, x + width, y + height - 1, color);
        graphics.fill(x + 1, y + height - 1, x + width - 1, y + height, color);
    }

    static void roundedOutline(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x + 1, y, x + width - 1, y + 1, color);
        graphics.fill(x + 1, y + height - 1, x + width - 1, y + height, color);
        graphics.fill(x, y + 1, x + 1, y + height - 1, color);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    static void halo(GuiGraphics graphics, int x, int y, int width, int height, int rgb, float alpha, int layers) {
        for (int layer = 1; layer <= layers; layer++) {
            float layerAlpha = alpha * (layers - layer + 1) / (layers + 1);
            roundedOutline(
                    graphics, x - layer, y - layer, width + 2 * layer, height + 2 * layer, argb(rgb, layerAlpha));
        }
    }

    static void ornamentLine(
            GuiGraphics graphics, int centerX, int y, int halfWidth, int diamondRadius, int rgb, float alpha) {
        int gap = diamondRadius + 3;
        int segments = 6;
        int segmentWidth = Math.max(1, (halfWidth - gap) / segments);
        for (int segment = 0; segment < segments; segment++) {
            int color = argb(rgb, alpha * (segments - segment) / segments);
            int start = gap + segment * segmentWidth;
            graphics.fill(centerX + start, y, centerX + start + segmentWidth, y + 1, color);
            graphics.fill(centerX - start - segmentWidth, y, centerX - start, y + 1, color);
        }
        diamond(graphics, centerX, y, diamondRadius, argb(rgb, alpha));
        if (diamondRadius >= 2) {
            diamond(graphics, centerX, y, diamondRadius - 2, argb(WHITE, alpha * 0.85F));
        }
    }

    static void diamond(GuiGraphics graphics, int centerX, int centerY, int radius, int color) {
        for (int row = -radius; row <= radius; row++) {
            int halfWidth = radius - Math.abs(row);
            graphics.fill(centerX - halfWidth, centerY + row, centerX + halfWidth + 1, centerY + row + 1, color);
        }
    }

    static void icon(
            GuiGraphics graphics,
            ResourceLocation texture,
            float centerX,
            float centerY,
            float texel,
            float brightness,
            float alpha) {
        if (alpha < 0.02F) {
            return;
        }
        float half = ClassVisuals.ICON_SIZE * texel / 2.0F;
        graphics.pose().pushPose();
        graphics.pose().translate(centerX - half, centerY - half, 0.0F);
        graphics.pose().scale(texel, texel, 1.0F);
        RenderSystem.enableBlend();
        graphics.setColor(brightness, brightness, brightness, alpha);
        graphics.blit(
                texture,
                0,
                0,
                0.0F,
                0.0F,
                ClassVisuals.ICON_SIZE,
                ClassVisuals.ICON_SIZE,
                ClassVisuals.ICON_SIZE,
                ClassVisuals.ICON_SIZE);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.pose().popPose();
    }
}
