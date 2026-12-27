package com.pathkindled.client.classselection;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.pathkindled.Pathkindled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class RaceStage {
    private static final ResourceLocation BACKGROUND = picture("background"),
            AURORA = picture("aurora"),
            STONES_SHEET = picture("stones"),
            REACH = picture("reach"),
            FIRE = picture("fire");
    private static final int[][] STONES = {
        {285, 426, 156, 176, 617, 0},
        {355, 406, 149, 177, 466, 0},
        {423, 400, 146, 172, 0, 188},
        {488, 394, 147, 169, 449, 188},
        {563, 393, 150, 166, 598, 188},
        {617, 389, 149, 170, 298, 188},
        {861, 373, 153, 179, 155, 0},
        {924, 387, 150, 175, 775, 0},
        {997, 374, 154, 179, 310, 0},
        {1064, 400, 153, 186, 0, 0},
        {1131, 422, 148, 172, 148, 188},
        {1195, 447, 151, 162, 750, 188}
    };
    private static final int STONES_WIDE = 1024, STONES_HIGH = 384;
    private static final int REACH_WIDE = 836, REACH_HIGH = 470;
    private static final int AURORA_WIDE = 836, AURORA_HIGH = 200, AURORA_ROUND = 8;
    private static final float AURORA_PACE = 3.4F;
    private static final int[][] FIRES = {{228, 505}, {1238, 505}};
    private static final int FIRE_WIDE = 176, FIRE_HIGH = 212, FIRE_FRAMES = 8;
    private static final float FIRE_PACE = 9.0F;
    private static final int[][] LANTERNS = {{222, 272}, {341, 231}, {435, 213}};
    private static final int LEAVES = 13;
    private static final int[] LEAF_COLORS = {0xE8622A, 0xF08A34, 0xC8421E, 0xE8B048};

    private final float[] glow = new float[RaceVisuals.count()];

    private static ResourceLocation picture(String name) {
        return Pathkindled.id("textures/gui/race_selection/" + name + ".png");
    }

    void prepare(Minecraft minecraft) {
        for (ResourceLocation one : new ResourceLocation[] {BACKGROUND, AURORA, STONES_SHEET, REACH, FIRE}) {
            minecraft.getTextureManager().getTexture(one).setFilter(true, false);
        }
    }

    void advance(float seconds, int chosen) {
        for (int index = 0; index < glow.length; index++) {
            float goal = index == chosen ? 1.0F : 0.0F;
            glow[index] += (goal - glow[index]) * Math.min(1.0F, seconds * (goal > glow[index] ? 6.0F : 2.6F));
        }
    }

    void render(
            GuiGraphics graphics,
            RaceSelectionLayout layout,
            int width,
            int height,
            float seconds,
            float sinceChosen,
            boolean still) {
        graphics.blit(
                BACKGROUND,
                0,
                0,
                width,
                height,
                layout.backgroundU(),
                layout.backgroundV(),
                layout.backgroundRegionWidth(),
                layout.backgroundRegionHeight(),
                RaceSelectionLayout.BACKGROUND_WIDTH,
                RaceSelectionLayout.BACKGROUND_HEIGHT);
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        float moment = still ? 0.0F : seconds / AURORA_PACE;
        int now = Mth.floor(moment) % AURORA_ROUND;
        float next = moment - Mth.floor(moment), breath = still ? 1.0F : 0.94F + 0.10F * Mth.sin(seconds * 0.37F);
        aurora(graphics, layout, now, (1.0F - next) * breath);
        aurora(graphics, layout, (now + 1) % AURORA_ROUND, next * breath);
        for (int index = 0; index < glow.length; index++) {
            if (glow[index] > 0.01F) {
                float flare = still
                        ? 1.0F
                        : 1.0F
                                + 0.55F * (index == strongest() ? (float) Math.exp(-sinceChosen * 3.2F) : 0.0F)
                                + 0.09F * Mth.sin(seconds * 2.1F + index);
                stone(graphics, layout, index, glow[index] * flare);
            }
        }
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        if (!still) {
            fires(graphics, layout, seconds);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            lanterns(graphics, layout, seconds);
            embers(graphics, layout, seconds);
            leaves(graphics, layout, seconds);
        }
    }

    private int strongest() {
        int best = 0;
        for (int index = 1; index < glow.length; index++) {
            best = glow[index] > glow[best] ? index : best;
        }
        return best;
    }

    private static void piece(
            GuiGraphics graphics,
            RaceSelectionLayout layout,
            ResourceLocation sheet,
            float x,
            float y,
            float wide,
            float high,
            float u,
            float v,
            int cutWide,
            int cutHigh,
            int sheetWide,
            int sheetHigh) {
        float scale = layout.backgroundScale();
        graphics.pose().pushPose();
        graphics.pose().translate(layout.screenX(x), layout.screenY(y), 0.0F);
        graphics.pose().scale(wide * scale / cutWide, high * scale / cutHigh, 1.0F);
        graphics.blit(sheet, 0, 0, cutWide, cutHigh, u, v, cutWide, cutHigh, sheetWide, sheetHigh);
        graphics.pose().popPose();
    }

    private static void aurora(GuiGraphics graphics, RaceSelectionLayout layout, int moment, float share) {
        graphics.setColor(share, share, share, 1.0F);
        piece(
                graphics,
                layout,
                AURORA,
                0.0F,
                0.0F,
                AURORA_WIDE * 2,
                AURORA_HIGH * 2,
                0.0F,
                moment * AURORA_HIGH,
                AURORA_WIDE,
                AURORA_HIGH,
                AURORA_WIDE,
                AURORA_HIGH * AURORA_ROUND);
    }

    private static void stone(GuiGraphics graphics, RaceSelectionLayout layout, int index, float share) {
        int[] at = STONES[index];
        for (float left = share; left > 0.01F; left -= 1.0F) {
            float now = Math.min(1.0F, left);
            graphics.setColor(now, now, now, 1.0F);
            piece(
                    graphics,
                    layout,
                    REACH,
                    0.0F,
                    0.0F,
                    REACH_WIDE * 2,
                    REACH_HIGH * 2,
                    index % 2 * REACH_WIDE,
                    index / 2 * REACH_HIGH,
                    REACH_WIDE,
                    REACH_HIGH,
                    REACH_WIDE * 2,
                    REACH_HIGH * 6);
            piece(
                    graphics,
                    layout,
                    STONES_SHEET,
                    at[0],
                    at[1],
                    at[2],
                    at[3],
                    at[4],
                    at[5],
                    at[2],
                    at[3],
                    STONES_WIDE,
                    STONES_HIGH);
        }
    }

    private static void fires(GuiGraphics graphics, RaceSelectionLayout layout, float seconds) {
        for (int fire = 0; fire < FIRES.length; fire++) {
            float moment = seconds * FIRE_PACE + fire * 3.7F;
            int now = Mth.floor(moment) % FIRE_FRAMES;
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            piece(
                    graphics,
                    layout,
                    FIRE,
                    FIRES[fire][0],
                    FIRES[fire][1],
                    FIRE_WIDE,
                    FIRE_HIGH,
                    now * FIRE_WIDE,
                    fire * FIRE_HIGH,
                    FIRE_WIDE,
                    FIRE_HIGH,
                    FIRE_WIDE * FIRE_FRAMES,
                    FIRE_HIGH * FIRES.length);
            graphics.setColor(1.0F, 1.0F, 1.0F, moment - Mth.floor(moment));
            piece(
                    graphics,
                    layout,
                    FIRE,
                    FIRES[fire][0],
                    FIRES[fire][1],
                    FIRE_WIDE,
                    FIRE_HIGH,
                    (now + 1) % FIRE_FRAMES * FIRE_WIDE,
                    fire * FIRE_HIGH,
                    FIRE_WIDE,
                    FIRE_HIGH,
                    FIRE_WIDE * FIRE_FRAMES,
                    FIRE_HIGH * FIRES.length);
        }
    }

    private static void light(GuiGraphics graphics, float x, float y, float size, int rgb, float alpha) {
        if (alpha < 0.02F) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(size, size, 1.0F);
        int halo = UiDraw.argb(rgb, alpha * 0.3F);
        graphics.fill(-1, 0, 2, 1, halo);
        graphics.fill(0, -1, 1, 2, halo);
        graphics.fill(0, 0, 1, 1, UiDraw.argb(rgb, alpha));
        graphics.pose().popPose();
    }

    private static void lanterns(GuiGraphics graphics, RaceSelectionLayout layout, float seconds) {
        for (int index = 0; index < LANTERNS.length; index++) {
            float flicker =
                    0.5F + 0.3F * Mth.sin(seconds * 5.3F + index * 2.0F) + 0.2F * Mth.sin(seconds * 13.1F + index);
            float x = layout.screenX(LANTERNS[index][0]), y = layout.screenY(LANTERNS[index][1]);
            for (int ring = 1; ring <= 4; ring++) {
                light(graphics, x, y, layout.motePixel() * 5.0F * ring, 0xFFC060, 0.10F * flicker / ring);
            }
        }
    }

    private static float chance(int number, int salt) {
        return ClassScene.chance(number, salt);
    }

    private static void embers(GuiGraphics graphics, RaceSelectionLayout layout, float seconds) {
        for (int fire = 0; fire < FIRES.length; fire++) {
            for (int index = 0; index < 9; index++) {
                float round = seconds / (3.2F + 1.6F * chance(index, 40 + fire)) + chance(index, 41 + fire);
                int lap = Mth.floor(round);
                float own = round - lap, sway = Mth.sin(own * 6.0F + index) * 9.0F;
                float
                        x =
                                FIRES[fire][0]
                                        + 85.0F
                                        + (chance(index + 11 * lap, 42) - 0.5F) * 34.0F
                                        + sway
                                        + 40.0F * own * own,
                        y = FIRES[fire][1] + 80.0F - 190.0F * own;
                light(
                        graphics,
                        layout.screenX(x),
                        layout.screenY(y),
                        layout.motePixel() * (index % 3 == 0 ? 1.6F : 1.0F),
                        index % 2 == 0 ? 0xFFB050 : 0xFF7A28,
                        (1.0F - own) * Math.min(1.0F, own * 8.0F) * 0.95F);
            }
        }
    }

    private static void leaves(GuiGraphics graphics, RaceSelectionLayout layout, float seconds) {
        for (int index = 0; index < LEAVES; index++) {
            float round = seconds / (9.0F + 5.0F * chance(index, 50)) + chance(index, 51);
            int lap = Mth.floor(round);
            float own = round - lap,
                    x =
                            40.0F
                                    + 420.0F * chance(index + 17 * lap, 52)
                                    + 190.0F * own
                                    + 26.0F * Mth.sin(own * 9.0F + index * 2.0F),
                    y = 150.0F + 540.0F * own;
            float turned = Mth.cos(seconds * (2.0F + 1.5F * chance(index, 53)) + index);
            int color = LEAF_COLORS[index % LEAF_COLORS.length],
                    shade = UiDraw.mix(color, 0x401808, 0.35F * (0.5F + 0.5F * turned));
            float alpha = Math.min(1.0F, Math.min(own * 9.0F, (1.0F - own) * 6.0F));
            graphics.pose().pushPose();
            graphics.pose().translate(layout.screenX(x), layout.screenY(y), 0.0F);
            graphics.pose()
                    .scale(
                            layout.motePixel() * 2.0F * Math.max(0.35F, Math.abs(turned)),
                            layout.motePixel() * 2.0F,
                            1.0F);
            graphics.fill(-1, 0, 1, 1, UiDraw.argb(shade, alpha));
            graphics.fill(0, -1, 1, 0, UiDraw.argb(shade, alpha * 0.8F));
            graphics.pose().popPose();
        }
    }
}
