package com.pathkindled.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.pathkindled.Pathkindled;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

// Letters of the two fonts that tools/visual/keys.py draws.
public final class KeyIcons {
    private static final ResourceLocation LARGE = Pathkindled.id("keys"), SMALL = Pathkindled.id("keys_small");
    private static final String PRINTED = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789ÜÖÄĞİÇŞÉÈÀÙÑÅØß,.;'\"-=/\\[]`<*?";
    private static final int SPECIAL = 0xE000, MOUSE = 0xE200, MOUSE_BUTTONS = 5;
    private static final int WHITE = 0xFFFFFF, DIM = 0x7D89A6;
    private static final int LARGE_HEIGHT = 13, LARGE_RISE = 3;

    private KeyIcons() {}

    public static Component of(KeyMapping mapping) {
        return icon(mapping, SMALL, WHITE);
    }

    public static Component mouse(int button) {
        return letter(MOUSE + button, SMALL, WHITE);
    }

    // The bottom edge of the key stands at y.
    public static void draw(
            GuiGraphics graphics, Font font, KeyMapping mapping, float middle, int y, int room, boolean lit) {
        Component icon = icon(mapping, LARGE, lit ? WHITE : DIM);
        int wide = font.width(icon) - 1;
        float scale = Math.min(1.0F, room / (float) wide);
        graphics.pose().pushPose();
        graphics.pose()
                .translate(middle - wide * scale / 2.0F, y - LARGE_HEIGHT * scale + (mapping.isDown() ? 1 : 0), 200.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, icon, 0, LARGE_RISE, 0xFFFFFFFF, false);
        graphics.pose().popPose();
    }

    private static MutableComponent icon(KeyMapping mapping, ResourceLocation font, int color) {
        MutableComponent key = mapping.isUnbound() ? letter('?', font, color) : icon(mapping.getKey(), font, color);
        int held =
                switch (mapping.getKeyModifier()) {
                    case CONTROL -> GLFW.GLFW_KEY_LEFT_CONTROL;
                    case SHIFT -> GLFW.GLFW_KEY_LEFT_SHIFT;
                    case ALT -> GLFW.GLFW_KEY_LEFT_ALT;
                    case NONE -> 0;
                };
        return held == 0 ? key : letter(SPECIAL + held, font, color).append(key);
    }

    private static MutableComponent icon(InputConstants.Key key, ResourceLocation font, int color) {
        String name = key.getDisplayName().getString().toUpperCase(Locale.ROOT);
        if (key.getType() == InputConstants.Type.MOUSE) {
            return key.getValue() < MOUSE_BUTTONS ? letter(MOUSE + key.getValue(), font, color) : named(name);
        }
        if (name.length() == 1) {
            return PRINTED.contains(name) ? letter(name.charAt(0), font, color) : named(name);
        }
        return key.getType() == InputConstants.Type.KEYSYM && isDrawn(key.getValue())
                ? letter(SPECIAL + key.getValue(), font, color)
                : named(name);
    }

    private static boolean isDrawn(int key) {
        return key == GLFW.GLFW_KEY_SPACE
                || key >= GLFW.GLFW_KEY_ESCAPE && key <= GLFW.GLFW_KEY_END
                || key >= GLFW.GLFW_KEY_CAPS_LOCK && key <= GLFW.GLFW_KEY_PAUSE
                || key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F12
                || key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_ADD
                || key >= GLFW.GLFW_KEY_LEFT_SHIFT && key <= GLFW.GLFW_KEY_MENU;
    }

    private static MutableComponent letter(int sign, ResourceLocation font, int color) {
        return Component.literal(String.valueOf((char) sign))
                .withStyle(style ->
                        style.withFont(font).withColor(color).withBold(false).withItalic(false));
    }

    private static MutableComponent named(String name) {
        return Component.literal("[" + name + "]");
    }
}
