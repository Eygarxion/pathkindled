package com.pathkindled.client.classselection;

import com.mojang.logging.LogUtils;
import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.character.ClassSelection;
import com.pathkindled.client.ClientSettings;
import com.pathkindled.network.SelectClassPayload;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

public final class ClassSelectionScreen extends SelectionScreen {
    public enum Mode {
        MANDATORY,
        PREVIEW
    }

    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "textures/gui/class_selection/ember_valley.png");

    private static final Component SUBTITLE = Component.translatable("screen.pathkindled.class_selection.subtitle");
    private static final Component CONFIRM_CLASS = Component.translatable("screen.pathkindled.class_selection.confirm");
    private static final Component PREVIEW_NOTICE =
            Component.translatable("screen.pathkindled.class_selection.preview_notice");

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int AMBER = 0xFFB65C;

    private final Mode mode;
    private final SlotButton[] slots = new SlotButton[ClassVisuals.count()];
    private final ClassFigure[] models = new ClassFigure[ClassVisuals.count()];
    private final List<List<FormattedCharSequence>> descriptionLines = new ArrayList<>();

    private ClassSelectionLayout layout;
    private boolean modelsLoaded;
    private int lineHeight;
    private ClassVisuals selected = ClassVisuals.of(CharacterClass.ARCHER);
    private ClassVisuals previous = selected;

    public ClassSelectionScreen(Mode mode) {
        super(SUBTITLE, Component.translatable("screen.pathkindled.class_selection.dialog.title"));
        this.mode = mode;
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
        return models[selected.ordinal()];
    }

    @Override
    protected void init() {
        int maxLabelWidth = 0;
        for (int index = 0; index < ClassVisuals.count(); index++) {
            maxLabelWidth = Math.max(
                    maxLabelWidth,
                    font.width(ClassVisuals.byIndex(index).characterClass.displayName()));
        }
        layout = ClassSelectionLayout.compute(
                width, height, minecraft.getWindow().getGuiScale(), maxLabelWidth);
        lineHeight = Math.round(10 * layout.bodyScale());

        minecraft.getTextureManager().getTexture(BACKGROUND).setFilter(true, false);
        minecraft.getTextureManager().getTexture(SceneEffects.WATERFALL).setFilter(true, false);
        loadModels();

        prepareTitle();
        int maxDescriptionLines = wrapDescriptions();

        for (int index = 0; index < slots.length; index++) {
            int size = layout.slotSize();
            slots[index] = addRenderableWidget(new SlotButton(
                    ClassVisuals.byIndex(index),
                    layout.slotCenterX(index) - size / 2,
                    layout.slotCenterY() - size / 2,
                    size));
        }

        int buttonY = layout.descriptionY() + maxDescriptionLines * lineHeight + Math.round(8 * layout.unit());
        confirmButton = addRenderableWidget(new PanelButton(
                layout.unit(),
                CONFIRM_CLASS,
                true,
                layout.subtitleScale(),
                layout.panelCenterX() - layout.buttonWidth() / 2,
                buttonY,
                layout.buttonWidth(),
                layout.buttonHeight(),
                () -> setConfirming(true)));

        float unit = layout.unit();
        int disconnectWidth = Math.round(font.width(DISCONNECT) * layout.bodyScale() + 14 * unit);
        leaveButton = addRenderableWidget(new PanelButton(
                layout.unit(),
                DISCONNECT,
                false,
                layout.bodyScale(),
                Math.round(6 * unit),
                Math.round(6 * unit),
                disconnectWidth,
                Math.round(16 * unit),
                this::disconnect));
        leaveButton.visible = isMandatory();

        layoutDialog(
                Component.translatable(
                        "screen.pathkindled.class_selection.dialog.message", selected.characterClass.displayName()),
                200.0F,
                20.0F,
                layout.bodyScale());
        applyInputState();
    }

    private void loadModels() {
        if (modelsLoaded) {
            return;
        }
        modelsLoaded = true;
        for (int index = 0; index < models.length; index++) {
            CharacterClass characterClass = ClassVisuals.byIndex(index).characterClass;
            try {
                models[index] = ClassFigure.load(ClassVisuals.byIndex(index));
            } catch (IOException | RuntimeException exception) {
                LOGGER.error("Could not load the class preview model for '{}'", characterClass.id(), exception);
            }
        }
    }

    // The longest description sets the height, so the layout does not jump between classes.
    private int wrapDescriptions() {
        descriptionLines.clear();
        int wrapWidth = Math.round(layout.panelWidth() / layout.bodyScale());
        int maxLines = 1;
        for (int index = 0; index < ClassVisuals.count(); index++) {
            List<FormattedCharSequence> lines = font.split(ClassVisuals.byIndex(index).description, wrapWidth);
            descriptionLines.add(lines);
            maxLines = Math.max(maxLines, lines.size());
        }
        return maxLines;
    }

    private void select(ClassVisuals visuals) {
        if (visuals != selected) {
            if (transition >= FADE_OUT_SHARE) {
                previous = selected;
                previousSeconds = entranceSeconds;
                transition = 0.0F;
            }
            selected = visuals;
            entranceSeconds = 0.0F;
            play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F + 0.07F * visuals.ordinal(), 0.5F));
        }
    }

    @Override
    void confirm() {
        if (isMandatory()) {
            PacketDistributor.sendToServer(new SelectClassPayload(selected.characterClass.id()));
            awaitServer();
        } else {
            showNotice(PREVIEW_NOTICE, AMBER);
        }
        setConfirming(false);
    }

    public void onRejected(ClassSelection.Result reason) {
        refused(Component.translatable(
                "screen.pathkindled.class_selection.rejected." + reason.name().toLowerCase(Locale.ROOT)));
    }

    public void onAccepted() {
        play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0F, 0.6F));
        if (minecraft.player != null) {
            CharacterClass chosen = minecraft
                    .player
                    .getData(CharacterAttachments.CHARACTER)
                    .characterClass()
                    .orElse(selected.characterClass);
            minecraft.player.displayClientMessage(
                    Component.translatable("message.pathkindled.class_chosen", chosen.displayName()), false);
        }
        minecraft.setScreen(null);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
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
                ClassSelectionLayout.BACKGROUND_WIDTH,
                ClassSelectionLayout.BACKGROUND_HEIGHT);
        SceneEffects.render(graphics, layout, sceneSeconds);
        renderCharacter(graphics);

        graphics.fillGradient(
                0,
                Math.round(0.74F * height),
                width,
                height,
                UiDraw.argb(UiDraw.NAVY, 0.0F),
                UiDraw.argb(UiDraw.NAVY, 0.55F));
        motes.render(graphics, width, height, layout.motePixel(), layout.panelCenterX() - layout.panelWidth() / 2);

        renderHeader(graphics);
        renderClassInfo(graphics);
    }

    private void renderCharacter(GuiGraphics graphics) {
        int x = layout.characterAnchorX();
        int y = layout.characterAnchorY();
        float presence = 1.0F - dialogFade;
        boolean plain = ClientSettings.reducedMotion();
        if (transition < FADE_OUT_SHARE) {
            drawModel(
                    graphics, previous, x, y, previousSeconds, plain, (1.0F - transition / FADE_OUT_SHARE) * presence);
        } else if (plain) {
            float appear = UiDraw.easeOut((transition - FADE_OUT_SHARE) / (1.0F - FADE_OUT_SHARE));
            drawModel(graphics, selected, x, y, entranceSeconds, true, appear * presence);
        } else {
            drawModel(graphics, selected, x, y, entranceSeconds, false, presence);
        }
    }

    private float unitOf(ClassVisuals visuals) {
        ClassFigure model = models[visuals.ordinal()];
        return layout.characterUnit(model == null ? 34.0F : model.height());
    }

    private void drawModel(
            GuiGraphics graphics, ClassVisuals visuals, float x, float y, float seconds, boolean plain, float alpha) {
        ClassFigure model = models[visuals.ordinal()];
        if (model == null || alpha < 0.01F) {
            return;
        }
        try {
            float unit = unitOf(visuals);
            model.animate(seconds, plain);
            drawShadows(graphics, model, x, y, unit, alpha * model.presence());
            model.render(graphics, x, y, unit, alpha);
        } catch (RuntimeException exception) {
            // new players cannot skip this screen, so a broken preview must not lock them out
            LOGGER.error("Could not draw the class preview model for '{}'", visuals.characterClass.id(), exception);
            models[visuals.ordinal()] = null;
        }
    }

    private void drawShadows(GuiGraphics graphics, ClassFigure model, float x, float y, float unit, float alpha) {
        float centerX = (model.contactX(0) + model.contactX(1)) / 2.0F,
                centerY = (model.contactY(0) + model.contactY(1)) / 2.0F;
        float near = 1.0F / (1.0F + Math.min(model.contactLift(0), model.contactLift(1)) * 0.15F);
        drawShadow(
                graphics,
                x + centerX * unit,
                y + centerY * unit,
                10.5F * unit * (0.7F + 0.3F * near),
                2.5F * unit * (0.7F + 0.3F * near),
                0x000000,
                0.2F * near * alpha);
        for (int foot = 0; foot < 2; foot++) {
            float contact = Mth.clamp(1.0F - model.contactLift(foot) / 3.0F, 0.0F, 1.0F);
            drawShadow(
                    graphics,
                    x + model.contactX(foot) * unit,
                    y + model.contactY(foot) * unit,
                    3.6F * unit,
                    1.2F * unit,
                    0x000000,
                    0.36F * contact * alpha);
        }
    }

    private void renderClassInfo(GuiGraphics graphics) {
        int accent = UiDraw.mix(previous.accent, selected.accent, UiDraw.easeOut(transition));
        UiDraw.ornamentLine(
                graphics,
                layout.panelCenterX(),
                layout.dividerY(),
                layout.panelWidth() / 2,
                Math.max(1, Math.round(1.5F * layout.unit())),
                accent,
                0.9F);

        if (transition < FADE_OUT_SHARE) {
            drawClassInfo(graphics, previous, 1.0F - transition / FADE_OUT_SHARE, 0.0F);
        } else {
            float appear = UiDraw.easeOut((transition - FADE_OUT_SHARE) / (1.0F - FADE_OUT_SHARE));
            drawClassInfo(graphics, selected, appear, (1.0F - appear) * 3.0F * layout.unit());
        }
    }

    private void drawClassInfo(GuiGraphics graphics, ClassVisuals visuals, float alpha, float offsetY) {
        if (alpha < 0.03F) {
            return;
        }
        Component name = visuals.characterClass.displayName();
        float scale = layout.nameScale();
        float texel = layout.texelSize(14.0F * scale, ClassVisuals.ICON_SIZE);
        float iconSize = ClassVisuals.ICON_SIZE * texel;
        float gap = 4.0F * layout.unit();
        float nameWidth = font.width(name) * scale;
        float left = layout.panelCenterX() - (iconSize + gap + nameWidth) / 2.0F;

        UiDraw.icon(graphics, visuals.icon, left + iconSize / 2.0F, layout.nameY() + offsetY, texel, 1.0F, alpha);
        UiDraw.centeredText(
                graphics,
                font,
                name,
                left + iconSize + gap + nameWidth / 2.0F,
                layout.nameY() - 4.0F * scale + offsetY,
                scale,
                UiDraw.WHITE,
                alpha);

        List<FormattedCharSequence> lines = descriptionLines.get(visuals.ordinal());
        for (int line = 0; line < lines.size(); line++) {
            UiDraw.centeredText(
                    graphics,
                    font,
                    lines.get(line),
                    layout.panelCenterX(),
                    layout.descriptionY() + line * lineHeight + offsetY,
                    layout.bodyScale(),
                    UiDraw.TURQUOISE,
                    alpha);
        }
    }

    @Override
    void renderNotice(GuiGraphics graphics, float alpha) {
        drawNotice(graphics, layout.centerX(), 0.715F * height, layout.bodyScale(), alpha);
    }

    private final class SlotButton extends SelectionSlot {
        private final ClassVisuals visuals;

        SlotButton(ClassVisuals visuals, int x, int y, int size) {
            super(x, y, size, visuals.characterClass.displayName(), visuals.accent, visuals.icon, visuals == selected);
            this.visuals = visuals;
        }

        @Override
        public void onPress() {
            select(visuals);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            float labelY = layout.labelY() - 4.0F * layout.bodyScale();
            draw(graphics, layout, sceneSeconds, 0.86F, labelY, layout.bodyScale());
        }
    }
}
