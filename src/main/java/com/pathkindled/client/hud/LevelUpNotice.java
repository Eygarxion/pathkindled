package com.pathkindled.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.character.CharacterData;
import com.pathkindled.client.ClientSettings;
import com.pathkindled.config.Balance;
import com.pathkindled.progression.Leveling;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class LevelUpNotice {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "textures/gui/hud.png");
    private static final long ENTER_MILLIS = 250L, HOLD_MILLIS = 3600L, EXIT_MILLIS = 450L;
    private static final int PANEL_U = 82, PANEL_V = 80, PANEL_SIZE = 24, PANEL_BORDER = 5;

    private static int knownLevel;
    private static Component title = Component.empty();
    private static Component gains = Component.empty();
    private static Component skillPoints = Component.empty();
    private static int fromLevel;
    private static long shownAtMillis = Long.MIN_VALUE / 2;

    private LevelUpNotice() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Optional<CharacterData> data = minecraft.player == null
                ? Optional.empty()
                : minecraft.player.getExistingData(CharacterAttachments.CHARACTER);
        if (data.isEmpty()) {
            knownLevel = 0;
            return;
        }
        int level = data.get().level();
        if (knownLevel > 0 && level > knownLevel && data.get().characterClass().isPresent()) {
            boolean showing = Util.getMillis() - shownAtMillis < ENTER_MILLIS + HOLD_MILLIS;
            show(
                    showing ? fromLevel : knownLevel,
                    level,
                    data.get().characterClass().get());
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0F, 0.6F));
        }
        knownLevel = level;
    }

    static void show(int oldLevel, int newLevel, CharacterClass characterClass) {
        fromLevel = oldLevel;
        title = Component.translatable("hud.pathkindled.level_up", newLevel);
        float health = (float) (Balance.healthPerLevel(characterClass) * (newLevel - oldLevel));
        float resource =
                Leveling.maximumMana(characterClass, newLevel) - Leveling.maximumMana(characterClass, oldLevel);
        gains = Component.translatable(
                "hud.pathkindled.level_up.gains",
                Hud.number(health),
                Hud.number(resource),
                Component.translatable("resource.pathkindled.mana"));
        int points = Leveling.skillPointsEarned(newLevel) - Leveling.skillPointsEarned(oldLevel);
        skillPoints = points > 0
                ? Component.translatable("hud.pathkindled.level_up.skill_points", points)
                : Component.empty();
        shownAtMillis = Util.getMillis();
    }

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        long age = Util.getMillis() - shownAtMillis;
        Minecraft minecraft = Minecraft.getInstance();
        if (age < 0 || age > ENTER_MILLIS + HOLD_MILLIS + EXIT_MILLIS || minecraft.options.hideGui) {
            return;
        }
        float enter = Mth.clamp(age / (float) ENTER_MILLIS, 0.0F, 1.0F);
        float exit = Mth.clamp((age - ENTER_MILLIS - HOLD_MILLIS) / (float) EXIT_MILLIS, 0.0F, 1.0F);
        float alpha = enter * (1.0F - exit);
        if (alpha < 0.03F) {
            return;
        }
        Font font = minecraft.font;
        boolean withPoints = !skillPoints.getString().isEmpty();
        int width = Math.max(120, Math.max(font.width(gains), font.width(skillPoints)) + 24);
        int height = withPoints ? 46 : 35;
        int x = (graphics.guiWidth() - width) / 2;
        float slide =
                ClientSettings.reducedMotion() ? 0.0F : (1.0F - enter) * (1.0F - enter) * -8.0F + exit * exit * -6.0F;
        int y = Math.round(graphics.guiHeight() * 0.2F + slide);

        RenderSystem.enableBlend();
        graphics.setColor(1.0F, 1.0F, 1.0F, alpha);
        nineSlice(graphics, x, y, width, height);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        int text = ((int) (alpha * 255.0F) << 24);
        graphics.pose().pushPose();
        graphics.pose().translate(graphics.guiWidth() / 2.0F, y + 6.0F, 0.0F);
        graphics.pose().scale(1.5F, 1.5F, 1.0F);
        graphics.drawString(font, title, -font.width(title) / 2, 0, text | 0x86F2E4, true);
        graphics.pose().popPose();
        graphics.drawCenteredString(font, gains, graphics.guiWidth() / 2, y + 22, text | 0xFFFFFF);
        if (withPoints) {
            graphics.drawCenteredString(font, skillPoints, graphics.guiWidth() / 2, y + 33, text | 0xFFB65C);
        }
    }

    static void nineSlice(GuiGraphics graphics, int x, int y, int width, int height) {
        int b = PANEL_BORDER, inner = PANEL_SIZE - 2 * b;
        int[] xs = {x, x + b, x + width - b},
                widths = {b, width - 2 * b, b},
                us = {PANEL_U, PANEL_U + b, PANEL_U + PANEL_SIZE - b},
                uw = {b, inner, b};
        int[] ys = {y, y + b, y + height - b},
                heights = {b, height - 2 * b, b},
                vs = {PANEL_V, PANEL_V + b, PANEL_V + PANEL_SIZE - b},
                vh = {b, inner, b};
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                graphics.blit(
                        TEXTURE,
                        xs[column],
                        ys[row],
                        widths[column],
                        heights[row],
                        us[column],
                        vs[row],
                        uw[column],
                        vh[row],
                        128,
                        128);
            }
        }
    }
}
