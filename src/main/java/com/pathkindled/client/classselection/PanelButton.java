package com.pathkindled.client.classselection;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

final class PanelButton extends AbstractButton {
    private final float unit;
    private final boolean primary;
    private final float textScale;
    private final Runnable action;
    private float hover;
    private float press;

    PanelButton(
            float unit,
            Component label,
            boolean primary,
            float textScale,
            int x,
            int y,
            int width,
            int height,
            Runnable action) {
        super(x, y, width, height, label);
        this.unit = unit;
        this.primary = primary;
        this.textScale = textScale;
        this.action = action;
    }

    void animate(float step) {
        hover += ((visible && active && isHoveredOrFocused() ? 1.0F : 0.0F) - hover) * step;
        press += (0.0F - press) * step;
    }

    @Override
    public void onPress() {
        press = 1.0F;
        action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY() + Math.round(press * unit);
        int width = getWidth();
        int height = getHeight();
        int top = UiDraw.mix(primary ? 0x17B3A2 : 0x26375C, primary ? 0x35E4CF : 0x35497A, hover);
        int bottom = UiDraw.mix(primary ? 0x0C6F69 : 0x162240, primary ? 0x129C90 : 0x1F2E55, hover);
        int border = UiDraw.mix(primary ? UiDraw.TURQUOISE : 0x6F86B8, primary ? 0xC8FFF6 : 0xA9BCE6, hover);
        float opacity = active ? 1.0F : 0.55F;

        UiDraw.halo(graphics, x, y, width, height, border, 0.4F * hover, Math.max(2, Math.round(2 * unit)));
        graphics.fill(x + 1, y, x + width - 1, y + 1, UiDraw.argb(top, opacity));
        graphics.fillGradient(
                x, y + 1, x + width, y + height - 1, UiDraw.argb(top, opacity), UiDraw.argb(bottom, opacity));
        graphics.fill(x + 1, y + height - 1, x + width - 1, y + height, UiDraw.argb(bottom, opacity));
        UiDraw.roundedOutline(graphics, x, y, width, height, UiDraw.argb(border, opacity));
        graphics.fill(
                x + 2,
                y + 1,
                x + width - 2,
                y + 2,
                UiDraw.argb(UiDraw.WHITE, (0.28F + 0.2F * hover) * (1.0F - press) * opacity));
        graphics.fill(x + 2, y + height - 2, x + width - 2, y + height - 1, UiDraw.argb(0x000000, 0.25F * opacity));

        UiDraw.centeredText(
                graphics,
                Minecraft.getInstance().font,
                getMessage(),
                x + width / 2.0F,
                y + (height - 8.0F * textScale) / 2.0F,
                textScale,
                UiDraw.WHITE,
                opacity);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
