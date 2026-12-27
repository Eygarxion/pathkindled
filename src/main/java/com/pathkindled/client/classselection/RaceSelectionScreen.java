package com.pathkindled.client.classselection;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.client.ClientSettings;
import com.pathkindled.network.SelectRacePayload;
import com.pathkindled.race.Race;
import com.pathkindled.race.RaceData;
import com.pathkindled.race.Races;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

public final class RaceSelectionScreen extends SelectionScreen {
    public enum Mode {
        MANDATORY,
        CHANGE,
        PREVIEW
    }

    private static final Component SUBTITLE = Component.translatable("screen.pathkindled.race_selection.subtitle");
    private static final Component CONFIRM = Component.translatable("screen.pathkindled.race_selection.confirm");
    private static final Component OWN = Component.translatable("screen.pathkindled.race_selection.own");
    private static final Component IMPACT = Component.translatable("screen.pathkindled.race_selection.impact");
    private static final Component BACK = Component.translatable("screen.pathkindled.race_selection.back");

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int LINE = 164, LINE_MOST = 230;
    private static final int FRAME_RGB = 0x4A5F8A;
    private static final int PALE = 0xD8E2F5, GOLD = 0xFFD070, ROSE = 0xFF9A8A, QUIET = 0x9FB2D8;

    private record Texts(List<FormattedCharSequence> line, List<Entry> rows) {}

    private record Entry(char mark, String name, Component key, Component use, List<String> lines) {}

    private final Mode mode;
    private final InteractionHand hand;
    private final RaceStage stage = new RaceStage();
    private final SlotButton[] slots = new SlotButton[RaceVisuals.count()];
    private final ClassFigure[] figures = new ClassFigure[RaceVisuals.count()];
    private final List<Texts> texts = new ArrayList<>();

    private RaceSelectionLayout layout;
    private boolean loaded;
    private int panelX, panelY, panelWidth, panelHeight;
    private float textScale;
    private RaceVisuals selected = RaceVisuals.HUMAN;
    private RaceVisuals previous = selected;

    public RaceSelectionScreen(Mode mode, InteractionHand hand) {
        super(SUBTITLE, Component.translatable("screen.pathkindled.race_selection.dialog.title"));
        this.mode = mode;
        this.hand = hand;
    }

    @Override
    public boolean isMandatory() {
        return mode == Mode.MANDATORY;
    }

    @Override
    SelectionLayout layout() {
        return layout;
    }

    @Override
    SelectionSlot[] slots() {
        return slots;
    }

    @Override
    SelectionSlot selectedSlot() {
        return slots[selected.ordinal()];
    }

    @Override
    ClassFigure selectedFigure() {
        return figures[selected.ordinal()];
    }

    private boolean isOwn(RaceVisuals visuals) {
        return mode == Mode.CHANGE && minecraft.player != null && Races.is(minecraft.player, visuals.race);
    }

    @Override
    protected void init() {
        int widest = 0;
        for (int index = 0; index < RaceVisuals.count(); index++) {
            widest = Math.max(widest, font.width(RaceVisuals.byIndex(index).race.displayName()));
        }
        layout =
                RaceSelectionLayout.compute(width, height, minecraft.getWindow().getGuiScale(), widest);
        stage.prepare(minecraft);
        load();
        prepareTitle();
        fitPanel();
        for (int index = 0; index < slots.length; index++) {
            slots[index] = addRenderableWidget(
                    new SlotButton(RaceVisuals.byIndex(index), layout.slotX(index), layout.slotY(), layout.slotSize()));
        }
        float unit = layout.unit();
        int inset = layout.panelInset();
        confirmButton = addRenderableWidget(new PanelButton(
                unit,
                CONFIRM,
                true,
                layout.buttonScale(),
                panelX + inset,
                panelY + panelHeight - inset - layout.buttonHeight(),
                panelWidth - 2 * inset,
                layout.buttonHeight(),
                () -> setConfirming(true)));
        Component leave = isMandatory() ? DISCONNECT : BACK;
        float scale = snapped(0.8F * unit);
        leaveButton = addRenderableWidget(new PanelButton(
                unit,
                leave,
                false,
                scale,
                Math.round(6 * unit),
                Math.round(6 * unit),
                Math.round(font.width(leave) * scale + 14 * unit),
                Math.round(15 * unit),
                () -> {
                    if (isMandatory()) {
                        disconnect();
                    } else {
                        onClose();
                    }
                }));
        String message = mode == Mode.CHANGE ? "change" : "message";
        layoutDialog(
                Component.translatable(
                        "screen.pathkindled.race_selection.dialog." + message, selected.race.displayName()),
                210.0F,
                24.0F,
                scale);
        applyInputState();
    }

    private float snapped(float scale) {
        float pixel = layout.guiScale();
        return Math.max(1, Math.round(scale * pixel)) / pixel;
    }

    private void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (mode == Mode.CHANGE && minecraft.player != null) {
            Races.of(minecraft.player).ifPresent(race -> selected = previous = RaceVisuals.of(race));
        }
        for (int index = 0; index < figures.length; index++) {
            Race race = RaceVisuals.byIndex(index).race;
            try {
                figures[index] = ClassFigure.load("folk_" + race.id(), RaceScene.of(race));
            } catch (IOException | RuntimeException problem) {
                LOGGER.error("Could not load the preview model for '{}'", race.id(), problem);
            }
        }
    }

    // A wider panel is better than smaller letters.
    private void fitPanel() {
        int pixels = Math.max(1, Math.round(layout.textScale() * layout.guiScale())), line = LINE;
        while (!fits(pixels, line)) {
            if (line < LINE_MOST) {
                line += 6;
            } else if (pixels > 1) {
                pixels--;
                line = LINE;
            } else {
                break;
            }
        }
        panelX = layout.panelRight() - panelWidth;
        panelY = layout.panelBottom() - panelHeight;
    }

    private boolean fits(int pixels, int line) {
        int inset = layout.panelInset();
        textScale = pixels / layout.guiScale();
        panelWidth =
                Math.min(layout.panelMost(), Math.max(layout.panelLeast(), Math.round(line * textScale) + 2 * inset));
        cutTexts();
        float needed = 0.0F;
        for (int index = 0; index < RaceVisuals.count(); index++) {
            needed = Math.max(needed, race(null, RaceVisuals.byIndex(index), 0, 1.0F, 0.0F));
        }
        panelHeight = Math.max(layout.panelHeight(), Mth.ceil(needed) + layout.buttonHeight() + 2 * inset);
        return panelHeight <= layout.panelBottom() - layout.panelTop();
    }

    private void cutTexts() {
        texts.clear();
        int room = Math.round((panelWidth - 2 * layout.panelInset()) / textScale), indent = 12;
        for (int index = 0; index < RaceVisuals.count(); index++) {
            RaceVisuals visuals = RaceVisuals.byIndex(index);
            List<Entry> rows = new ArrayList<>();
            for (RaceVisuals.Row row : visuals.rows) {
                rows.add(new Entry(
                        row.mark(),
                        row.name(),
                        row.key(),
                        visuals.use(row),
                        font.getSplitter().splitLines(row.effect(), room - indent, Style.EMPTY).stream()
                                .map(line -> line.getString())
                                .toList()));
            }
            texts.add(new Texts(font.split(visuals.line, room), rows));
        }
    }

    private void select(RaceVisuals visuals) {
        if (visuals != selected) {
            if (transition >= FADE_OUT_SHARE) {
                previous = selected;
                previousSeconds = entranceSeconds;
                transition = 0.0F;
            }
            selected = visuals;
            entranceSeconds = 0.0F;
            play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75F + 0.045F * visuals.ordinal(), 0.5F));
            play(SimpleSoundInstance.forUI(SoundEvents.FIRECHARGE_USE, 1.5F, 0.07F));
            applyInputState();
        }
    }

    @Override
    void applyInputState() {
        super.applyInputState();
        confirmButton.active &= !isOwn(selected);
        confirmButton.setMessage(isOwn(selected) ? OWN : CONFIRM);
    }

    @Override
    void advanceScene(float seconds) {
        stage.advance(seconds, selected.ordinal());
    }

    @Override
    void confirm() {
        if (mode != Mode.PREVIEW) {
            PacketDistributor.sendToServer(new SelectRacePayload(selected.race.id(), mode == Mode.CHANGE, hand));
            awaitServer();
        }
        setConfirming(false);
    }

    void onAnswer(Races.Result result) {
        if (result == Races.Result.ACCEPTED) {
            onAccepted();
        } else {
            refused(Component.translatable("screen.pathkindled.race_selection.rejected."
                    + result.name().toLowerCase(Locale.ROOT)));
        }
    }

    void onAccepted() {
        play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 0.9F, 0.55F));
        if (minecraft.player != null) {
            Race chosen = minecraft
                    .player
                    .getExistingData(CharacterAttachments.RACE)
                    .flatMap(RaceData::race)
                    .orElse(selected.race);
            minecraft.player.displayClientMessage(
                    Component.translatable("message.pathkindled.race_chosen", chosen.displayName()), false);
        }
        minecraft.setScreen(null);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean left = keyCode == InputConstants.KEY_LEFT, right = keyCode == InputConstants.KEY_RIGHT;
        if (!confirming && !awaitingServer && (left || right)) {
            select(RaceVisuals.byIndex(Math.floorMod(selected.ordinal() + (left ? -1 : 1), RaceVisuals.count())));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        stage.render(graphics, layout, width, height, sceneSeconds, entranceSeconds, ClientSettings.reducedMotion());
        renderFigure(graphics);
        graphics.fillGradient(
                0,
                Math.round(0.76F * height),
                width,
                height,
                UiDraw.argb(UiDraw.NAVY, 0.0F),
                UiDraw.argb(UiDraw.NAVY, 0.45F));
        motes.render(graphics, width, height, layout.motePixel(), panelX);
        renderHeader(graphics);
        renderPanel(graphics);
    }

    private void renderFigure(GuiGraphics graphics) {
        float presence = 1.0F - dialogFade;
        boolean plain = ClientSettings.reducedMotion();
        if (transition < FADE_OUT_SHARE) {
            drawFigure(graphics, previous, previousSeconds, plain, (1.0F - transition / FADE_OUT_SHARE) * presence);
        } else {
            drawFigure(
                    graphics,
                    selected,
                    entranceSeconds,
                    plain,
                    (plain ? UiDraw.easeOut((transition - FADE_OUT_SHARE) / (1.0F - FADE_OUT_SHARE)) : 1.0F)
                            * presence);
        }
    }

    private void drawFigure(GuiGraphics graphics, RaceVisuals visuals, float seconds, boolean plain, float alpha) {
        ClassFigure figure = figures[visuals.ordinal()];
        if (figure == null || alpha < 0.01F) {
            return;
        }
        try {
            float unit = layout.unitOf(figure.height());
            figure.animate(seconds, plain);
            drawShadows(graphics, figure, unit, alpha * figure.presence());
            figure.render(graphics, layout.anchorX(), layout.anchorY(), unit, alpha);
        } catch (RuntimeException problem) {
            // new players cannot skip this screen, so a broken figure must not lock them out
            LOGGER.error("Could not draw the preview model for '{}'", visuals.race.id(), problem);
            figures[visuals.ordinal()] = null;
        }
    }

    private void drawShadows(GuiGraphics graphics, ClassFigure figure, float unit, float alpha) {
        float x = layout.anchorX(),
                y = layout.anchorY(),
                middleX = (figure.contactX(0) + figure.contactX(1)) / 2.0F,
                middleY = (figure.contactY(0) + figure.contactY(1)) / 2.0F;
        float size = figure.height() / 34.0F,
                near = 1.0F / (1.0F + Math.min(figure.contactLift(0), figure.contactLift(1)) * 0.12F);
        drawShadow(
                graphics,
                x + middleX * unit,
                y + middleY * unit,
                11.0F * size * unit * (0.7F + 0.3F * near),
                2.9F * size * unit * (0.7F + 0.3F * near),
                0x04060C,
                0.34F * near * alpha);
        for (int foot = 0; foot < 2; foot++) {
            float contact = Mth.clamp(1.0F - figure.contactLift(foot) / 3.0F, 0.0F, 1.0F);
            drawShadow(
                    graphics,
                    x + figure.contactX(foot) * unit,
                    y + figure.contactY(foot) * unit,
                    3.8F * size * unit,
                    1.3F * size * unit,
                    0x04060C,
                    0.40F * contact * alpha);
        }
    }

    private float text(GuiGraphics graphics, String what, float x, float y, float scale, int rgb, float alpha) {
        return text(graphics, Component.literal(what), x, y, scale, rgb, alpha);
    }

    private float text(GuiGraphics graphics, Component what, float x, float y, float scale, int rgb, float alpha) {
        if (alpha >= 0.03F) {
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0.0F);
            graphics.pose().scale(scale, scale, 1.0F);
            graphics.drawString(font, what, 0, 0, UiDraw.argb(rgb, alpha), true);
            graphics.pose().popPose();
        }
        return x + font.width(what) * scale;
    }

    private void renderPanel(GuiGraphics graphics) {
        int x = panelX, y = panelY, w = panelWidth, h = panelHeight;
        int accent = UiDraw.mix(previous.accent, selected.accent, UiDraw.easeOut(transition));
        UiDraw.halo(graphics, x, y, w, h, 0x000000, 0.28F, 3);
        UiDraw.roundedRect(graphics, x, y, w, h, UiDraw.argb(PANEL_RGB, 0.80F));
        graphics.fillGradient(
                x + 1,
                y + 1,
                x + w - 1,
                y + Math.round(0.27F * h),
                UiDraw.argb(accent, 0.16F),
                UiDraw.argb(accent, 0.0F));
        UiDraw.roundedOutline(graphics, x, y, w, h, UiDraw.argb(UiDraw.mix(FRAME_RGB, accent, 0.45F), 0.9F));
        if (transition < FADE_OUT_SHARE) {
            race(graphics, previous, accent, 1.0F - transition / FADE_OUT_SHARE, panelY);
        } else {
            float appear = UiDraw.easeOut((transition - FADE_OUT_SHARE) / (1.0F - FADE_OUT_SHARE));
            race(graphics, selected, accent, appear, panelY + (1.0F - appear) * 3.0F * layout.unit());
        }
    }

    private float race(GuiGraphics graphics, RaceVisuals visuals, int accent, float alpha, float top) {
        if (graphics != null && alpha < 0.03F) {
            return 0.0F;
        }
        boolean draws = graphics != null;
        float unit = layout.unit(),
                scale = textScale,
                line = 10.2F * scale,
                texel = layout.texelSize(27.6F * unit, ClassVisuals.ICON_SIZE),
                icon = ClassVisuals.ICON_SIZE * texel;
        int x = panelX, w = panelWidth, inset = layout.panelInset();
        float middle = x + w / 2.0F, y = top + 3.0F * unit, left = x + inset, right = x + w - inset;
        if (draws) {
            UiDraw.icon(graphics, visuals.icon, middle, y + icon / 2.0F, texel, 1.0F, alpha);
        }
        y += icon + 2.5F * unit;
        float name = layout.nameScale();
        if (draws) {
            UiDraw.centeredText(graphics, font, visuals.race.displayName(), middle, y, name, UiDraw.WHITE, alpha);
        }
        y += 9.0F * name + 3.2F * unit;
        if (draws) {
            UiDraw.ornamentLine(
                    graphics,
                    Math.round(middle),
                    Math.round(y),
                    Math.round(w * 0.42F),
                    Math.max(1, Math.round(1.5F * unit)),
                    accent,
                    0.9F * alpha);
        }
        y += 4.6F * unit;
        Texts own = texts.get(visuals.ordinal());
        for (FormattedCharSequence one : own.line()) {
            if (draws) {
                UiDraw.centeredText(graphics, font, one, middle, y, scale, UiDraw.TURQUOISE, alpha);
            }
            y += line;
        }
        y += 2.0F * unit;
        if (draws) {
            float after = text(graphics, IMPACT.getString(), left, y, scale, QUIET, alpha) + 6.0F * scale;
            for (int point = 0; point < 3; point++) {
                diamond(
                        graphics,
                        after + (3.0F + point * 9.0F) * scale,
                        y + 3.5F * scale,
                        scale,
                        point < visuals.race.impact ? accent : 0x384870,
                        alpha);
            }
            String height = visuals.height().getString();
            text(graphics, height, right - font.width(height) * scale, y, scale, QUIET, alpha);
        }
        y += line;
        String diet = visuals.race.diet.displayName().getString(), classes = visuals.classes.getString();
        if (draws) {
            text(graphics, diet, left, y, scale, PALE, alpha);
        }
        if ((font.width(diet) + font.width(classes) + 8) * scale > right - left) {
            y += line;
        }
        if (draws) {
            text(graphics, classes, right - font.width(classes) * scale, y, scale, PALE, alpha);
        }
        y += line + 1.0F * unit;
        if (draws) {
            graphics.fill(
                    Math.round(left),
                    Math.round(y),
                    Math.round(right),
                    Math.round(y) + 1,
                    UiDraw.argb(FRAME_RGB, 0.6F * alpha));
        }
        y += 3.4F * unit;
        for (Entry row : own.rows()) {
            boolean power = !row.name().isEmpty();
            int color = power ? GOLD : row.mark() == '+' ? UiDraw.TURQUOISE : ROSE;
            float at = left + 12.0F * scale;
            if (draws && power) {
                diamond(graphics, left + 3.0F * scale, y + 3.5F * scale, scale, color, alpha);
                float after = text(graphics, row.name(), at, y, scale, GOLD, alpha) + 5.0F * scale;
                text(graphics, row.key(), after, y, scale, UiDraw.WHITE, alpha);
                float wide = font.width(row.use()) * scale;
                text(graphics, row.use(), right - wide, y, scale, QUIET, alpha);
            } else if (draws) {
                text(graphics, row.mark() == '+' ? "+" : "-", left, y, scale, color, alpha);
            }
            if (power) {
                y += line;
            }
            for (String cut : row.lines()) {
                if (draws) {
                    text(graphics, cut, at, y, scale, row.mark() == '-' ? UiDraw.mix(PALE, ROSE, 0.55F) : PALE, alpha);
                }
                y += line;
            }
            y += 2.6F * unit;
        }
        return y - top;
    }

    private static void diamond(GuiGraphics graphics, float x, float y, float scale, int rgb, float alpha) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        UiDraw.diamond(graphics, 0, 0, 3, UiDraw.argb(rgb, alpha));
        graphics.pose().popPose();
    }

    @Override
    void renderNotice(GuiGraphics graphics, float alpha) {
        drawNotice(graphics, layout.anchorX(), 0.735F * height, snapped(layout.unit()), alpha);
    }

    private final class SlotButton extends SelectionSlot {
        private final RaceVisuals visuals;

        SlotButton(RaceVisuals visuals, int x, int y, int size) {
            super(x, y, size, visuals.race.displayName(), visuals.accent, visuals.icon, visuals == selected);
            this.visuals = visuals;
        }

        @Override
        public void onPress() {
            select(visuals);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            draw(graphics, layout, sceneSeconds, 0.95F, layout.labelY(), layout.textScale());
        }
    }
}
