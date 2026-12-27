package com.pathkindled.client.classselection;

import com.mojang.blaze3d.platform.InputConstants;
import com.pathkindled.client.ClientSettings;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

abstract class SelectionScreen extends Screen {
    static final Component DISCONNECT = Component.translatable("screen.pathkindled.class_selection.disconnect");
    private static final Component DIALOG_CONFIRM =
            Component.translatable("screen.pathkindled.class_selection.dialog.confirm");
    private static final Component DIALOG_CANCEL =
            Component.translatable("screen.pathkindled.class_selection.dialog.cancel");
    private static final Component WAITING = Component.translatable("screen.pathkindled.class_selection.waiting");
    private static final Component TITLE = Component.translatable("screen.pathkindled.class_selection.title");
    private static final Component TIMEOUT = Component.translatable("screen.pathkindled.class_selection.timeout");

    static final float FADE_OUT_SHARE = 0.4F;
    static final int ERROR_RGB = 0xFF8A7A;
    static final int PANEL_RGB = 0x0E1B36;

    private static final float TICKS = 20.0F;
    private static final float TRANSITION_SECONDS = 0.22F;
    private static final float NOTICE_SECONDS = 3.5F;
    private static final float SERVER_TIMEOUT_SECONDS = 6.0F;
    private static final long ENTRANCE_SOUND_GAP_MILLIS = 700L;
    private static final int TITLE_TOP_RGB = 0xF4FFFD;
    private static final int TITLE_BOTTOM_RGB = 0x86F2E4;
    private static final int TITLE_SHADOW_RGB = 0x052A3A;

    final AmbientMotes motes = new AmbientMotes();
    PanelButton confirmButton;
    PanelButton dialogConfirmButton;
    PanelButton dialogCancelButton;
    PanelButton leaveButton;

    float transition = 1.0F;
    float entranceSeconds;
    float previousSeconds;
    float dialogFade;
    float sceneSeconds;
    boolean confirming;
    boolean awaitingServer;
    Component notice = Component.empty();
    int noticeRgb = ERROR_RGB;

    private final Component subtitle;
    private final Component dialogTitle;
    private FormattedCharSequence titleText = FormattedCharSequence.EMPTY;
    private float awaitingSeconds;
    private float noticeSeconds;
    private long lastFrameNanos;
    private long lastEntranceSoundMillis;
    private ClassFigure heard;

    private List<FormattedCharSequence> dialogMessage = List.of();
    private float dialogTextScale;
    private int dialogBadge;
    private int dialogX;
    private int dialogY;
    private int dialogWidth;
    private int dialogHeight;

    SelectionScreen(Component subtitle, Component dialogTitle) {
        super(subtitle);
        this.subtitle = subtitle;
        this.dialogTitle = dialogTitle;
    }

    abstract boolean isMandatory();

    abstract SelectionLayout layout();

    abstract SelectionSlot[] slots();

    abstract SelectionSlot selectedSlot();

    abstract ClassFigure selectedFigure();

    abstract void confirm();

    abstract void renderNotice(GuiGraphics graphics, float alpha);

    void advanceScene(float seconds) {}

    void applyInputState() {
        boolean free = !confirming && !awaitingServer;
        dialogConfirmButton.visible = confirming;
        dialogCancelButton.visible = confirming;
        confirmButton.active = free;
        for (SelectionSlot slot : slots()) {
            slot.active = free;
        }
    }

    void setConfirming(boolean open) {
        confirming = open;
        if (open) {
            rebuildWidgets();
        } else {
            applyInputState();
        }
    }

    void awaitServer() {
        awaitingServer = true;
        awaitingSeconds = 0.0F;
    }

    void refused(Component reason) {
        awaitingServer = false;
        applyInputState();
        showNotice(reason, ERROR_RGB);
    }

    void showNotice(Component text, int rgb) {
        notice = text;
        noticeRgb = rgb;
        noticeSeconds = NOTICE_SECONDS;
    }

    void play(SimpleSoundInstance sound) {
        minecraft.getSoundManager().play(sound);
    }

    void disconnect() {
        boolean localServer = minecraft.isLocalServer();
        if (minecraft.level != null) {
            minecraft.level.disconnect();
        }
        if (localServer) {
            minecraft.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
            minecraft.setScreen(new TitleScreen());
        } else {
            minecraft.disconnect();
            minecraft.setScreen(new JoinMultiplayerScreen(new TitleScreen()));
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (confirming && keyCode == InputConstants.KEY_ESCAPE) {
            setConfirming(false);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return !isMandatory();
    }

    // Opened from the chat, the screen would start with the first slot focused.
    @Override
    protected void setInitialFocus() {}

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        advance();
        super.render(graphics, confirming ? -1 : mouseX, confirming ? -1 : mouseY, partialTick);
        float shown = Math.min((NOTICE_SECONDS - noticeSeconds) / 0.25F, noticeSeconds / 0.5F);
        float alpha = awaitingServer ? 1.0F : Math.min(1.0F, shown);
        if (alpha >= 0.03F) {
            renderNotice(graphics, alpha);
        }
        if (confirming) {
            renderDialog(graphics, mouseX, mouseY, partialTick);
        }
    }

    private void advance() {
        long now = Util.getNanos();
        float seconds = lastFrameNanos == 0L ? 0.0F : Math.min((now - lastFrameNanos) / 1.0e9F, 0.1F);
        lastFrameNanos = now;

        sceneSeconds += seconds;
        transition = Math.min(1.0F, transition + seconds / TRANSITION_SECONDS);
        noticeSeconds = Math.max(0.0F, noticeSeconds - seconds);
        motes.advance(seconds);
        advanceScene(seconds);

        if (awaitingServer) {
            awaitingSeconds += seconds;
            if (awaitingSeconds > SERVER_TIMEOUT_SECONDS) {
                refused(TIMEOUT);
            }
        }

        advanceEntrance(seconds);

        float step = Math.min(1.0F, seconds * 14.0F);
        dialogFade += ((confirming ? 1.0F : 0.0F) - dialogFade) * step;
        for (SelectionSlot slot : slots()) {
            slot.animate(step, slot == selectedSlot());
        }
        confirmButton.animate(step);
        dialogConfirmButton.animate(step);
        dialogCancelButton.animate(step);
        leaveButton.animate(step);
    }

    private void advanceEntrance(float seconds) {
        previousSeconds += seconds;
        if (transition < FADE_OUT_SHARE) {
            entranceSeconds = 0.0F;
            return;
        }
        float before = entranceSeconds * TICKS;
        entranceSeconds += seconds;
        ClassFigure figure = selectedFigure();
        if (figure == null || ClientSettings.reducedMotion()) {
            return;
        }
        float now = entranceSeconds * TICKS;
        for (ClassScene.Cue cue : figure.scene().cues) {
            if (before <= cue.tick()
                    && now > cue.tick()
                    && (heard == figure || Util.getMillis() - lastEntranceSoundMillis > ENTRANCE_SOUND_GAP_MILLIS)) {
                lastEntranceSoundMillis = Util.getMillis();
                heard = figure;
                play(SimpleSoundInstance.forUI(cue.sound(), 1.0F, cue.volume()));
            }
        }
    }

    void prepareTitle() {
        titleText = FormattedCharSequence.forward(TITLE.getString(), Style.EMPTY.withBold(true));
    }

    void renderHeader(GuiGraphics graphics) {
        SelectionLayout layout = layout();
        float scale = layout.titleScale();
        float left = layout.centerX() - font.width(titleText) * scale / 2.0F;
        float top = layout.titleY() - 4.0F * scale;
        int split = Math.round(top + 3.5F * scale);

        float shadow = Math.max(1.0F, Math.round(scale * layout.guiScale() / 3.0F)) / layout.guiScale();
        drawTitle(graphics, left + shadow, top + shadow, scale, UiDraw.argb(TITLE_SHADOW_RGB, 0.6F));
        graphics.enableScissor(0, 0, width, split);
        drawTitle(graphics, left, top, scale, UiDraw.argb(TITLE_TOP_RGB, 1.0F));
        graphics.disableScissor();
        graphics.enableScissor(0, split, width, height);
        drawTitle(graphics, left, top, scale, UiDraw.argb(TITLE_BOTTOM_RGB, 1.0F));
        graphics.disableScissor();

        UiDraw.ornamentLine(
                graphics,
                layout.centerX(),
                layout.ornamentY(),
                layout.ornamentHalfWidth(),
                Math.max(2, Math.round(2.5F * layout.unit())),
                UiDraw.CYAN,
                1.0F);
        UiDraw.centeredText(
                graphics,
                font,
                subtitle,
                layout.centerX(),
                layout.subtitleY() - 4.0F * layout.subtitleScale(),
                layout.subtitleScale(),
                UiDraw.TURQUOISE,
                1.0F);
    }

    private void drawTitle(GuiGraphics graphics, float left, float top, float scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(left, top, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, titleText, 0, 0, color, false);
        graphics.pose().popPose();
    }

    void drawNotice(GuiGraphics graphics, int centerX, float centerY, float scale, float alpha) {
        Component text = awaitingServer ? WAITING : notice;
        float unit = layout().unit();
        int paddingX = Math.round(8 * unit);
        int paddingY = Math.round(4 * unit);
        int boxWidth = Math.round(font.width(text) * scale) + 2 * paddingX;
        int boxHeight = Math.round(8 * scale) + 2 * paddingY;
        int x = centerX - boxWidth / 2;
        int y = Math.round(centerY) - boxHeight / 2;
        int frame = awaitingServer ? UiDraw.TURQUOISE : noticeRgb;
        UiDraw.roundedRect(graphics, x, y, boxWidth, boxHeight, UiDraw.argb(PANEL_RGB, 0.9F * alpha));
        UiDraw.roundedOutline(graphics, x, y, boxWidth, boxHeight, UiDraw.argb(frame, 0.9F * alpha));
        UiDraw.centeredText(graphics, font, text, centerX, y + paddingY, scale, UiDraw.WHITE, alpha);
    }

    void layoutDialog(Component message, float wide, float badge, float textScale) {
        SelectionLayout layout = layout();
        float unit = layout.unit();
        int padding = Math.round(10 * unit);
        dialogTextScale = textScale;
        dialogBadge = Math.round(ClassVisuals.ICON_SIZE * layout.texelSize(badge * unit, ClassVisuals.ICON_SIZE));
        dialogWidth = Math.min(width - 2 * padding, Math.round(wide * unit));
        dialogMessage = font.split(message, Math.round((dialogWidth - 2 * padding) / textScale));

        int buttonHeight = Math.round(18 * unit);
        dialogHeight = padding
                + Math.round(9 * layout.subtitleScale())
                + Math.round(9 * unit)
                + dialogBadge
                + Math.round(5 * unit)
                + dialogMessage.size() * Math.round(10 * textScale)
                + Math.round(9 * unit)
                + buttonHeight
                + padding;
        dialogX = (width - dialogWidth) / 2;
        dialogY = (height - dialogHeight) / 2;

        int gap = Math.round(8 * unit);
        int buttonWidth = (dialogWidth - 2 * padding - gap) / 2;
        int buttonY = dialogY + dialogHeight - padding - buttonHeight;
        dialogCancelButton = addWidget(new PanelButton(
                unit,
                DIALOG_CANCEL,
                false,
                textScale,
                dialogX + padding,
                buttonY,
                buttonWidth,
                buttonHeight,
                () -> setConfirming(false)));
        dialogConfirmButton = addWidget(new PanelButton(
                unit,
                DIALOG_CONFIRM,
                true,
                textScale,
                dialogX + padding + buttonWidth + gap,
                buttonY,
                buttonWidth,
                buttonHeight,
                this::confirm));
    }

    private void renderDialog(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float unit = layout().unit(), head = layout().subtitleScale();
        int accent = selectedSlot().accent;
        UiDraw.halo(
                graphics,
                dialogX,
                dialogY,
                dialogWidth,
                dialogHeight,
                0x000000,
                0.5F,
                Math.max(3, Math.round(5 * unit)));
        UiDraw.roundedRect(graphics, dialogX, dialogY, dialogWidth, dialogHeight, UiDraw.argb(PANEL_RGB, 0.97F));
        UiDraw.roundedOutline(graphics, dialogX, dialogY, dialogWidth, dialogHeight, UiDraw.argb(accent, 0.9F));

        int y = dialogY + Math.round(10 * unit);
        UiDraw.centeredText(graphics, font, dialogTitle, width / 2.0F, y, head, UiDraw.WHITE, 1.0F);
        y += Math.round(9 * head) + Math.round(3 * unit);
        UiDraw.ornamentLine(
                graphics, width / 2, y, dialogWidth / 3, Math.max(1, Math.round(1.5F * unit)), accent, 0.9F);
        y += Math.round(6 * unit);

        FormattedCharSequence name = selectedSlot().getMessage().getVisualOrderText();
        float gap = 5.0F * unit, left = (width - (dialogBadge + gap + font.width(name) * head)) / 2.0F;
        UiDraw.icon(
                graphics,
                selectedSlot().icon,
                left + dialogBadge / 2.0F,
                y + dialogBadge / 2.0F,
                (float) dialogBadge / ClassVisuals.ICON_SIZE,
                1.0F,
                1.0F);
        graphics.pose().pushPose();
        graphics.pose().translate(left + dialogBadge + gap, y + (dialogBadge - 8.0F * head) / 2.0F, 0.0F);
        graphics.pose().scale(head, head, 1.0F);
        graphics.drawString(font, name, 0, 0, UiDraw.argb(accent, 1.0F), true);
        graphics.pose().popPose();
        y += dialogBadge + Math.round(5 * unit);

        for (FormattedCharSequence line : dialogMessage) {
            UiDraw.centeredText(graphics, font, line, width / 2.0F, y, dialogTextScale, UiDraw.TURQUOISE, 1.0F);
            y += Math.round(10 * dialogTextScale);
        }

        dialogCancelButton.render(graphics, mouseX, mouseY, partialTick);
        dialogConfirmButton.render(graphics, mouseX, mouseY, partialTick);
    }

    static void drawShadow(
            GuiGraphics graphics,
            float centerX,
            float centerY,
            float halfWidth,
            float halfHeight,
            int rgb,
            float alpha) {
        int rows = Math.max(1, Math.round(halfHeight));
        if (alpha < 0.02F) {
            return;
        }
        for (int row = -rows; row <= rows; row++) {
            float reach = Mth.sqrt(1.0F - (float) (row * row) / ((rows + 1) * (rows + 1)));
            int half = Math.round(halfWidth * reach);
            graphics.fill(
                    Math.round(centerX) - half,
                    Math.round(centerY) + row,
                    Math.round(centerX) + half,
                    Math.round(centerY) + row + 1,
                    UiDraw.argb(rgb, alpha * (0.55F + 0.45F * reach)));
        }
    }
}
