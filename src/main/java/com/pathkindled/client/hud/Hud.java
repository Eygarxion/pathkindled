package com.pathkindled.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterData;
import com.pathkindled.client.ClientSettings;
import java.util.Optional;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public final class Hud {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "textures/gui/hud.png");
    private static final int TEXTURE_SIZE = 128;

    static final int BLOCK_WIDTH = 182;
    private static final int BAR_WIDTH = 81;
    static final int ROW_HEIGHT = 9;
    static final int ROW_PITCH = 10;
    static final int SOCKET = 10;
    private static final int FRAME_WIDTH = 81, FRAME_CAP = 12, FILL_TILE = 70;

    private static final int CHAT_MARGIN = 8;

    private static final int FRAME_V = 0, FRAME_MIRRORED_V = 10;
    private static final int FILL_HEALTH = 30,
            FILL_POISON = 37,
            FILL_WITHER = 44,
            FILL_FROZEN = 51,
            FILL_TRAIL = 58,
            FILL_MANA = 65,
            FILL_ARMOR = 72,
            FILL_HUNGER = 86,
            FILL_HUNGER_EFFECT = 93;
    private static final int STRIP_ABSORPTION = 100, STRIP_ARMOR = 103;
    private static final int ICON_U = 100, ICON_HEART = 30, ICON_MANA = 38, ICON_ARMOR = 46, ICON_HUNGER = 62;

    private static final int FULL_ARMOR = 20;

    private static float shownHealth = -1.0F;
    private static float trailHealth;
    private static float trailHold;
    private static float shownMana;
    private static float shownHunger = -1.0F;
    private static long lastFrameMillis;
    private static float frameSeconds;

    private Hud() {}

    @EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onRegisterLayers(RegisterGuiLayersEvent event) {
            event.registerAbove(VanillaGuiLayers.PLAYER_HEALTH, id("left_column"), Hud::renderLeftColumn);
            event.registerAbove(VanillaGuiLayers.FOOD_LEVEL, id("right_column"), Hud::renderRightColumn);
            event.registerAboveAll(id("level_up"), LevelUpNotice::render);
            event.registerAboveAll(id("hint"), HintPanel::render);
        }

        private static ResourceLocation id(String path) {
            return ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, path);
        }
    }

    @EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
    public static final class VanillaRows {
        private VanillaRows() {}

        private static final Set<ResourceLocation> REPLACED =
                Set.of(VanillaGuiLayers.PLAYER_HEALTH, VanillaGuiLayers.ARMOR_LEVEL, VanillaGuiLayers.FOOD_LEVEL);
        // All its layers are drawn where the rows of the game would be. What it adds to tooltips stays.
        private static final String APPLE_SKIN = "appleskin";

        @SubscribeEvent
        public static void onVanillaLayer(RenderGuiLayerEvent.Pre event) {
            if ((REPLACED.contains(event.getName())
                            || event.getName().getNamespace().equals(APPLE_SKIN))
                    && ClientSettings.modernHud()) {
                event.setCanceled(true);
            }
        }

        // In a narrow window the lowest chat line would cover the armor row.
        @SubscribeEvent
        public static void onChat(CustomizeGuiOverlayEvent.Chat event) {
            Minecraft minecraft = Minecraft.getInstance();
            GuiGraphics graphics = event.getGuiGraphics();
            boolean meets =
                    minecraft.gui.getChat().getWidth() + CHAT_MARGIN > graphics.guiWidth() / 2 - BLOCK_WIDTH / 2;
            if (meets
                    && ClientSettings.modernHud()
                    && visiblePlayer(minecraft) != null
                    && minecraft.gameMode.canHurtPlayer()) {
                event.setPosY(Math.min(event.getPosY(), graphics.guiHeight() - minecraft.gui.leftHeight + ROW_HEIGHT));
            }
        }
    }

    private static void renderLeftColumn(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = visiblePlayer(minecraft);
        if (player == null) {
            return;
        }
        advanceClock();
        if (!ClientSettings.modernHud() || !minecraft.gameMode.canHurtPlayer()) {
            return;
        }
        int left = graphics.guiWidth() / 2 - BLOCK_WIDTH / 2;
        int bottom = graphics.guiHeight() - minecraft.gui.leftHeight + ROW_HEIGHT;
        float scale = begin(graphics, left, bottom);
        drawHealth(graphics, minecraft.font, player, left, bottom - ROW_HEIGHT);
        int armor = player.getArmorValue(), rows = armor > 0 ? 2 : 1;
        if (armor > 0) {
            drawArmor(graphics, minecraft.font, armor, left, bottom - ROW_HEIGHT - ROW_PITCH);
        }
        graphics.pose().popPose();
        minecraft.gui.leftHeight += Mth.ceil(rows * ROW_PITCH * scale);
    }

    private static void renderRightColumn(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = visiblePlayer(minecraft);
        if (player == null) {
            return;
        }
        int right = graphics.guiWidth() / 2 + BLOCK_WIDTH / 2;
        int bottom = graphics.guiHeight() - minecraft.gui.rightHeight + ROW_HEIGHT;
        boolean hunger = ClientSettings.modernHud()
                && minecraft.gameMode.canHurtPlayer()
                && !(player.getVehicle() instanceof LivingEntity mount && mount.showVehicleHealth());
        boolean mana = data(player)
                .filter(data -> !data.protectedRecord() && data.characterClass().isPresent())
                .isPresent();
        if (!hunger && !mana) {
            return;
        }
        float scale = begin(graphics, right, bottom);
        int y = bottom - ROW_HEIGHT;
        if (hunger) {
            drawHunger(graphics, minecraft.font, player, right - barWidth(), y);
            y -= ROW_PITCH;
        }
        if (mana) {
            drawMana(graphics, minecraft.font, right - barWidth(), y);
        }
        graphics.pose().popPose();
        minecraft.gui.rightHeight += Mth.ceil(((hunger ? 1 : 0) + (mana ? 1 : 0)) * ROW_PITCH * scale);
    }

    private static LocalPlayer visiblePlayer(Minecraft minecraft) {
        if (minecraft.options.hideGui
                || minecraft.gameMode == null
                || minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR
                || minecraft.getCameraEntity() != minecraft.player) {
            return null;
        }
        return minecraft.player;
    }

    private static Optional<CharacterData> data(LocalPlayer player) {
        return player.getExistingData(CharacterAttachments.CHARACTER);
    }

    private static float begin(GuiGraphics graphics, int anchorX, int anchorY) {
        float scale = ClientSettings.hudScale();
        graphics.pose().pushPose();
        graphics.pose().translate(anchorX, anchorY, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.pose().translate(-anchorX, -anchorY, 0.0F);
        return scale;
    }

    private static int barWidth() {
        return Math.round(BAR_WIDTH / Math.max(1.0F, ClientSettings.hudScale()));
    }

    private static void advanceClock() {
        long now = Util.getMillis();
        frameSeconds = lastFrameMillis == 0L ? 0.0F : Math.min((now - lastFrameMillis) / 1000.0F, 0.25F);
        lastFrameMillis = now;
    }

    private static float approach(float shown, float target, float maximum) {
        if (shown < 0.0F || ClientSettings.reducedMotion()) {
            return target;
        }
        float step = Math.max(Math.abs(target - shown) * 12.0F, maximum * 0.25F) * frameSeconds;
        return Math.abs(target - shown) <= step ? target : shown + Math.signum(target - shown) * step;
    }

    private static void drawHealth(GuiGraphics graphics, Font font, LocalPlayer player, int x, int y) {
        float maximum = Math.max(1.0F, player.getMaxHealth());
        float health = Mth.clamp(player.getHealth(), 0.0F, maximum);
        if (shownHealth < 0.0F || shownHealth > maximum) {
            shownHealth = health;
            trailHealth = health;
        }
        if (health < shownHealth - 0.01F) {
            trailHold = 0.45F;
        }
        shownHealth = approach(shownHealth, health, maximum);
        trailHold = Math.max(0.0F, trailHold - frameSeconds);
        if (trailHealth < shownHealth || ClientSettings.reducedMotion()) {
            trailHealth = shownHealth;
        } else if (trailHold <= 0.0F) {
            trailHealth = Math.max(shownHealth, trailHealth - maximum * 0.6F * frameSeconds);
        }

        int fill = player.hasEffect(MobEffects.WITHER)
                ? FILL_WITHER
                : player.hasEffect(MobEffects.POISON)
                        ? FILL_POISON
                        : player.isFullyFrozen() ? FILL_FROZEN : FILL_HEALTH;
        boolean low = health <= maximum * 0.2F;
        float pulse = low && !ClientSettings.reducedMotion() ? 0.5F + 0.5F * Mth.sin(Util.getMillis() / 160.0F) : 0.0F;
        int fillX = x + SOCKET, fillWidth = barWidth() - SOCKET - 1;
        frame(graphics, x, y, false, ICON_HEART);
        if (low) {
            graphics.fill(
                    fillX,
                    y + 1,
                    fillX + fillWidth,
                    y + ROW_HEIGHT - 1,
                    ((int) ((0.35F + 0.25F * pulse) * 255.0F) << 24) | 0x7A1010);
        }
        bar(graphics, fillX, y + 1, fillWidth, FILL_TRAIL, trailHealth / maximum, false);
        bar(graphics, fillX, y + 1, fillWidth, fill, shownHealth / maximum, false);
        float absorption = player.getAbsorptionAmount();
        if (absorption > 0.0F) {
            strip(graphics, fillX, y + 1, fillWidth, STRIP_ABSORPTION, absorption / maximum);
        }
        if (ClientSettings.showNumbers()) {
            String text = absorption > 0.0F
                    ? number(health) + "+" + number(absorption) + "/" + number(maximum)
                    : number(health) + "/" + number(maximum);
            label(graphics, font, text, fillX, fillWidth, y);
        }
    }

    private static void drawArmor(GuiGraphics graphics, Font font, int armor, int x, int y) {
        int fillX = x + SOCKET, fillWidth = barWidth() - SOCKET - 1;
        frame(graphics, x, y, false, ICON_ARMOR);
        bar(graphics, fillX, y + 1, fillWidth, FILL_ARMOR, armor / (float) FULL_ARMOR, false);
        if (armor > FULL_ARMOR) {
            strip(graphics, fillX, y + 1, fillWidth, STRIP_ARMOR, (armor - FULL_ARMOR) / (float) FULL_ARMOR);
        }
        if (ClientSettings.showNumbers()) {
            label(graphics, font, Integer.toString(armor), fillX, fillWidth, y);
        }
    }

    private static void drawMana(GuiGraphics graphics, Font font, int x, int y) {
        float maximum = Math.max(1.0F, ClientResources.maximum());
        shownMana = approach(Math.min(shownMana, maximum), ClientResources.current(), maximum);
        int fillWidth = barWidth() - SOCKET - 1;
        frame(graphics, x, y, true, ICON_MANA);
        bar(graphics, x + 1, y + 1, fillWidth, FILL_MANA, shownMana / maximum, true);
        if (ClientSettings.showNumbers()) {
            label(graphics, font, number(shownMana) + "/" + number(maximum), x + 1, fillWidth, y);
        }
    }

    private static void drawHunger(GuiGraphics graphics, Font font, LocalPlayer player, int x, int y) {
        float food = player.getFoodData().getFoodLevel();
        shownHunger = approach(shownHunger, food, 20.0F);
        int fillWidth = barWidth() - SOCKET - 1;
        frame(graphics, x, y, true, ICON_HUNGER);
        bar(
                graphics,
                x + 1,
                y + 1,
                fillWidth,
                player.hasEffect(MobEffects.HUNGER) ? FILL_HUNGER_EFFECT : FILL_HUNGER,
                shownHunger / 20.0F,
                true);
        if (ClientSettings.showNumbers()) {
            label(graphics, font, number(food) + "/20", x + 1, fillWidth, y);
        }
    }

    private static void frame(GuiGraphics graphics, int x, int y, boolean mirrored, int iconV) {
        int v = mirrored ? FRAME_MIRRORED_V : FRAME_V, width = barWidth();
        graphics.blit(TEXTURE, x, y, 0.0F, v, FRAME_CAP, ROW_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
        graphics.blit(
                TEXTURE,
                x + FRAME_CAP,
                y,
                width - 2 * FRAME_CAP,
                ROW_HEIGHT,
                20.0F,
                v,
                1,
                ROW_HEIGHT,
                TEXTURE_SIZE,
                TEXTURE_SIZE);
        graphics.blit(
                TEXTURE,
                x + width - FRAME_CAP,
                y,
                FRAME_WIDTH - FRAME_CAP,
                v,
                FRAME_CAP,
                ROW_HEIGHT,
                TEXTURE_SIZE,
                TEXTURE_SIZE);
        RenderSystem.enableBlend();
        graphics.blit(
                TEXTURE, mirrored ? x + width - 8 : x + 1, y + 1, ICON_U, iconV, 7, 7, TEXTURE_SIZE, TEXTURE_SIZE);
    }

    private static void bar(GuiGraphics graphics, int x, int y, int width, int fillV, float share, boolean mirrored) {
        int filled = Mth.clamp(Mth.ceil(width * share - 0.001F), 0, width);
        int start = mirrored ? width - filled : 0;
        for (int offset = start; offset < start + filled; offset += FILL_TILE - 10) {
            graphics.blit(
                    TEXTURE,
                    x + offset,
                    y,
                    offset % 10,
                    fillV,
                    Math.min(FILL_TILE - 10, start + filled - offset),
                    7,
                    TEXTURE_SIZE,
                    TEXTURE_SIZE);
        }
    }

    private static void strip(GuiGraphics graphics, int x, int y, int width, int stripV, float share) {
        int length = Mth.clamp(Mth.ceil(width * share), 1, width);
        for (int offset = 0; offset < length; offset += FILL_TILE) {
            graphics.blit(
                    TEXTURE,
                    x + offset,
                    y,
                    0.0F,
                    stripV,
                    Math.min(FILL_TILE, length - offset),
                    2,
                    TEXTURE_SIZE,
                    TEXTURE_SIZE);
        }
    }

    private static void label(GuiGraphics graphics, Font font, String text, int fillX, int fillWidth, int y) {
        float scale = Math.min(1.0F, (fillWidth - 1.0F) / font.width(text));
        graphics.pose().pushPose();
        graphics.pose()
                .translate(
                        scale == 1.0F ? Math.round(fillX + (fillWidth - font.width(text)) / 2.0F) : fillX + 1.0F,
                        y + 1.0F + 4.0F * (1.0F - scale),
                        0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
        graphics.pose().popPose();
    }

    static String number(float value) {
        float rounded = Math.round(value * 10.0F) / 10.0F;
        return rounded == Math.rint(rounded) || rounded >= 1000.0F
                ? Integer.toString(Math.round(rounded))
                : Float.toString(rounded);
    }
}
