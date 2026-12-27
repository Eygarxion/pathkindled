package com.pathkindled.client.classselection;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

abstract class SelectionSlot extends AbstractButton {
    private static final int LABEL_RGB = 0xD8E2F5;
    private static final int FRAME_RGB = 0x4A5F8A;

    final int accent;
    final ResourceLocation icon;
    private float hover;
    private float glow;

    SelectionSlot(int x, int y, int size, Component name, int accent, ResourceLocation icon, boolean selected) {
        super(x, y, size, size, name);
        this.accent = accent;
        this.icon = icon;
        this.glow = selected ? 1.0F : 0.0F;
    }

    void animate(float step, boolean selected) {
        hover += ((isHoveredOrFocused() && active ? 1.0F : 0.0F) - hover) * step;
        glow += ((selected ? 1.0F : 0.0F) - glow) * step;
    }

    void draw(GuiGraphics graphics, SelectionLayout layout, float seconds, float iconShare, float labelY, float scale) {
        float unit = layout.unit();
        float emphasis = Math.max(glow, hover * 0.7F), pulse = 0.85F + 0.15F * Mth.sin(seconds * 2.2F);
        int size = getWidth(), x = getX(), y = getY() - Math.round(hover * (1.0F - glow) * unit);
        UiDraw.halo(
                graphics,
                x,
                y,
                size,
                size,
                accent,
                0.6F * glow * pulse + 0.25F * hover,
                Math.max(2, Math.round(3.0F * unit)));
        int fill = UiDraw.mix(UiDraw.NAVY, accent, 0.08F + 0.14F * emphasis);
        UiDraw.roundedRect(graphics, x, y, size, size, UiDraw.argb(fill, 0.84F));
        graphics.fillGradient(
                x + 1,
                y + 1,
                x + size - 1,
                y + size / 2,
                UiDraw.argb(UiDraw.WHITE, 0.10F),
                UiDraw.argb(UiDraw.WHITE, 0.0F));
        graphics.fill(x + 2, y + 1, x + size - 2, y + 2, UiDraw.argb(UiDraw.WHITE, 0.10F + 0.12F * emphasis));
        int frame = UiDraw.mix(FRAME_RGB, accent, emphasis);
        UiDraw.roundedOutline(graphics, x, y, size, size, UiDraw.argb(frame, 0.6F + 0.4F * emphasis));
        if (glow > 0.03F) {
            UiDraw.roundedOutline(graphics, x + 1, y + 1, size - 2, size - 2, UiDraw.argb(accent, 0.85F * glow));
        }
        UiDraw.icon(
                graphics,
                icon,
                x + size / 2.0F,
                y + size / 2.0F,
                layout.texelSize(size * iconShare, ClassVisuals.ICON_SIZE),
                0.78F + 0.22F * emphasis,
                active ? 1.0F : 0.6F);
        UiDraw.centeredText(
                graphics,
                Minecraft.getInstance().font,
                getMessage(),
                x + size / 2.0F,
                labelY,
                scale,
                UiDraw.mix(LABEL_RGB, UiDraw.WHITE, emphasis),
                layout.compactLabels() ? Math.max(glow, hover) : 1.0F);
    }

    @Override
    public void playDownSound(SoundManager handler) {}

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
