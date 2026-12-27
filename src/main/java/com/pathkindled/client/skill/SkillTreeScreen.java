package com.pathkindled.client.skill;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.character.CharacterData;
import com.pathkindled.client.KeyIcons;
import com.pathkindled.client.classselection.ClassVisuals;
import com.pathkindled.network.SkillRequestPayload;
import com.pathkindled.progression.Leveling;
import com.pathkindled.skill.AbilitySlot;
import com.pathkindled.skill.SkillCatalog;
import com.pathkindled.skill.SkillDefinition;
import com.pathkindled.skill.SkillLedger;
import com.pathkindled.skill.SkillRules;
import com.pathkindled.skill.SkillRules.NodeState;
import com.pathkindled.skill.SkillTree;
import com.pathkindled.skill.SkillType;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

public final class SkillTreeScreen extends Screen {
    private static final int HEADER = 34;
    private static final int FOOTER = 30, SLOT_DOWN = 8;
    private static final int FRAME = 28;
    static final int NODE_HALF = FRAME / 2;
    static final int NODE_ICON = 20;
    private static final int MARKER = 9, MARKER_V = 32;
    private static final float MIN_ZOOM = 0.35F, MAX_ZOOM = 2.5F;
    private static final int MIDNIGHT_TOP = 0xFF0B1228, MIDNIGHT_BOTTOM = 0xFF050816;
    private static final int PANEL = 0xC80C1430;
    private static final int TURQUOISE = 0x3FD9D0;
    private static final int TEXT = 0xFFE6ECFA, MUTED = 0xFF93A2C4, BAD = 0xFFF08A8A, AMBER = 0xFFFFD36A;
    private static final int[] STATE_COLORS = {0x5A6478, TURQUOISE, 0, 0xFFD36A, 0x9A4250, 0xFFE08A};

    private float panX, panY, zoom = 1.0F;
    private boolean viewFitted;
    private boolean dragging;
    private boolean statsPage;
    private boolean weaponPage;
    private long nextStatsRequest;
    private SkillLedger statsLedger;
    private Component refusal;
    private long refusalUntil;

    public SkillTreeScreen() {
        super(Component.translatable("screen.pathkindled.skills.title"));
    }

    private record View(
            CharacterData data, CharacterClass characterClass, SkillCatalog catalog, SkillTree tree, int accent) {
        SkillLedger ledger() {
            return data.skills();
        }

        NodeState state(SkillDefinition skill) {
            return SkillRules.nodeState(
                    catalog, characterClass, data.skills(), data.level(), skill.id(), System.currentTimeMillis());
        }
    }

    private Optional<View> view() {
        if (minecraft == null || minecraft.player == null) {
            return Optional.empty();
        }
        return minecraft
                .player
                .getExistingData(CharacterAttachments.CHARACTER)
                .filter(data -> !data.protectedRecord() && data.characterClass().isPresent())
                .map(data -> {
                    CharacterClass characterClass = data.characterClass().get();
                    return new View(
                            data,
                            characterClass,
                            ClientSkills.catalog(),
                            ClientSkills.catalog().tree(characterClass),
                            ClassVisuals.of(characterClass).accent());
                });
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public void showRefusal(SkillRules.Result result) {
        refusal = Component.translatable(result.translationKey());
        refusalUntil = System.currentTimeMillis() + 3000L;
    }

    private int canvasCenterY() {
        return HEADER + (height - HEADER - FOOTER) / 2;
    }

    private void fitView(SkillTree tree) {
        if (tree.skills().isEmpty()) {
            return;
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (SkillDefinition skill : tree.skills().values()) {
            minX = Math.min(minX, skill.x());
            maxX = Math.max(maxX, skill.x());
            minY = Math.min(minY, skill.y());
            maxY = Math.max(maxY, skill.y());
        }
        panX = (minX + maxX) / 2.0F;
        panY = (minY + maxY) / 2.0F;
        float fitX = (width - 40.0F) / (maxX - minX + 2 * FRAME);
        float fitY = (height - HEADER - FOOTER - 24.0F) / (maxY - minY + 2 * FRAME);
        zoom = Mth.clamp(Math.min(fitX, fitY), MIN_ZOOM, 1.25F);
        viewFitted = true;
    }

    private float treeX(double screenX) {
        return (float) ((screenX - width / 2.0) / zoom + panX);
    }

    private float treeY(double screenY) {
        return (float) ((screenY - canvasCenterY()) / zoom + panY);
    }

    private Optional<SkillDefinition> nodeAt(SkillTree tree, double mouseX, double mouseY) {
        if (mouseY < HEADER || mouseY >= height - FOOTER) {
            return Optional.empty();
        }
        float x = treeX(mouseX), y = treeY(mouseY);
        SkillDefinition best = null;
        float bestDistance = Float.MAX_VALUE;
        for (SkillDefinition skill : tree.skills().values()) {
            float half = nodeHalf(skill.type());
            float dx = Math.abs(x - skill.x()), dy = Math.abs(y - skill.y());
            if (dx <= half && dy <= half && Math.max(dx, dy) < bestDistance) {
                best = skill;
                bestDistance = Math.max(dx, dy);
            }
        }
        return Optional.ofNullable(best);
    }

    static final int BACKGROUND_WIDTH = 1672, BACKGROUND_HEIGHT = 941;
    private static final Map<CharacterClass, Boolean> BACKGROUND_PRESENT = new EnumMap<>(CharacterClass.class);

    static ResourceLocation background(CharacterClass characterClass) {
        return Pathkindled.id("textures/gui/skill_backgrounds/" + characterClass.id() + ".png");
    }

    static int[] cover(int screenWidth, int screenHeight) {
        double scale = Math.max(screenWidth / (double) BACKGROUND_WIDTH, screenHeight / (double) BACKGROUND_HEIGHT);
        int drawnWidth = (int) Math.ceil(BACKGROUND_WIDTH * scale),
                drawnHeight = (int) Math.ceil(BACKGROUND_HEIGHT * scale);
        return new int[] {(screenWidth - drawnWidth) / 2, (screenHeight - drawnHeight) / 2, drawnWidth, drawnHeight};
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Optional<CharacterClass> characterClass = minecraft == null || minecraft.player == null
                ? Optional.empty()
                : minecraft
                        .player
                        .getExistingData(CharacterAttachments.CHARACTER)
                        .flatMap(CharacterData::characterClass);
        if (characterClass.isPresent()
                && BACKGROUND_PRESENT.computeIfAbsent(characterClass.get(), key -> {
                    boolean present = minecraft
                            .getResourceManager()
                            .getResource(background(key))
                            .isPresent();
                    if (present) {
                        minecraft
                                .getTextureManager()
                                .getTexture(background(key))
                                .setFilter(true, false);
                    }
                    return present;
                })) {
            int[] at = cover(width, height);
            graphics.blit(
                    background(characterClass.get()),
                    at[0],
                    at[1],
                    at[2],
                    at[3],
                    0.0F,
                    0.0F,
                    BACKGROUND_WIDTH,
                    BACKGROUND_HEIGHT,
                    BACKGROUND_WIDTH,
                    BACKGROUND_HEIGHT);
            graphics.fill(0, HEADER, width, height - FOOTER, 0x38050816);
            return;
        }
        graphics.fillGradient(0, 0, width, height, MIDNIGHT_TOP, MIDNIGHT_BOTTOM);
        for (int index = 0; index < 70; index++) {
            int x = Math.floorMod(index * 7919 + 131, Math.max(1, width));
            int y = HEADER + Math.floorMod(index * 104729 + 17, Math.max(1, height - HEADER - FOOTER));
            graphics.fill(x, y, x + 1, y + 1, index % 5 == 0 ? 0x66BFE9FF : 0x33FFFFFF);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        Optional<View> found = view();
        if (found.isEmpty()) {
            graphics.drawCenteredString(
                    font,
                    Component.translatable("screen.pathkindled.skills.no_class"),
                    width / 2,
                    height / 2 - 4,
                    MUTED);
            return;
        }
        View view = found.get();
        if (System.currentTimeMillis() >= nextStatsRequest || statsLedger != view.ledger()) {
            nextStatsRequest = System.currentTimeMillis() + 500L;
            statsLedger = view.ledger();
            send(SkillRequestPayload.Action.STATS, Optional.empty(), 0);
        }
        weaponPage &= WeaponTreePage.isThere();
        Optional<SkillDefinition> hovered =
                statsPage || weaponPage ? Optional.empty() : nodeAt(view.tree(), mouseX, mouseY);
        if (weaponPage) {
            WeaponTreePage.draw(graphics, font, width, height, HEADER, height - FOOTER, mouseX, mouseY);
        } else if (statsPage) {
            CharacterStatsPage.draw(
                    graphics,
                    font,
                    ClientSkills.stats(),
                    width,
                    HEADER,
                    height - FOOTER,
                    view.accent(),
                    mouseX,
                    mouseY);
        } else if (view.tree().skills().isEmpty()) {
            graphics.drawCenteredString(
                    font,
                    Component.translatable("screen.pathkindled.skills.empty"),
                    width / 2,
                    canvasCenterY() - 10,
                    TEXT);
            graphics.drawCenteredString(
                    font,
                    Component.translatable("screen.pathkindled.skills.empty.detail"),
                    width / 2,
                    canvasCenterY() + 4,
                    MUTED);
        } else {
            if (!viewFitted) {
                fitView(view.tree());
            }
            graphics.enableScissor(0, HEADER, width, height - FOOTER);
            graphics.pose().pushPose();
            graphics.pose().translate(width / 2.0F, canvasCenterY(), 0.0F);
            graphics.pose().scale(zoom, zoom, 1.0F);
            graphics.pose().translate(-panX, -panY, 0.0F);
            drawRegions(graphics, view);
            drawConnections(graphics, view);
            for (SkillDefinition skill : view.tree().skills().values()) {
                float size = nodeScale(skill.type());
                graphics.pose().pushPose();
                graphics.pose().translate(skill.x(), skill.y(), 0.0F);
                graphics.pose().scale(size, size, 1.0F);
                graphics.pose().translate(-skill.x(), -skill.y(), 0.0F);
                drawNode(graphics, view, skill, hovered.filter(skill::equals).isPresent());
                graphics.pose().popPose();
            }
            drawExclusions(graphics, view, hovered);
            graphics.pose().popPose();
            graphics.disableScissor();
        }
        drawHeader(graphics, view);
        drawFooter(graphics, view, mouseX, mouseY);
        if (refusal != null && System.currentTimeMillis() < refusalUntil) {
            int textWidth = font.width(refusal);
            int x = (width - textWidth) / 2, y = height - FOOTER - 18;
            graphics.fill(x - 6, y - 4, x + textWidth + 6, y + 12, 0xE0401820);
            graphics.drawString(font, refusal, x, y, BAD, false);
        }
        hovered.ifPresent(skill -> drawTooltip(graphics, view, skill, mouseX, mouseY));
    }

    private void drawConnections(GuiGraphics graphics, View view) {
        SkillLedger ledger = view.ledger();
        if (view.tree().linked()) {
            for (SkillDefinition skill : view.tree().skills().values()) {
                for (ResourceLocation link : skill.links()) {
                    SkillDefinition other = view.tree().skills().get(link);
                    if (other == null || skill.id().compareTo(link) > 0) {
                        continue;
                    }
                    boolean here = ledger.rank(skill.id()) > 0, there = ledger.rank(link) > 0;
                    int color = here && there
                            ? 0xFF000000 | view.accent()
                            : here || there ? 0xC0000000 | TURQUOISE : 0x804A5878;
                    line(graphics, skill.x(), skill.y(), other.x(), other.y(), color, 0);
                }
            }
            return;
        }
        for (SkillDefinition skill : view.tree().skills().values()) {
            boolean owned = ledger.rank(skill.id()) > 0;
            List<ResourceLocation> sources = new ArrayList<>(skill.requires());
            skill.upgradeOf().filter(target -> !sources.contains(target)).ifPresent(sources::add);
            for (ResourceLocation sourceId : sources) {
                SkillDefinition source = view.tree().skills().get(sourceId);
                if (source == null) {
                    continue;
                }
                boolean sourceOwned = ledger.rank(sourceId) > 0;
                int color = owned && sourceOwned
                        ? 0xFF000000 | view.accent()
                        : sourceOwned ? 0xC0000000 | TURQUOISE : 0x804A5878;
                boolean optional = !skill.requireAll()
                        && skill.requires().size() > 1
                        && skill.requires().contains(sourceId);
                line(graphics, source.x(), source.y(), skill.x(), skill.y(), color, optional ? 6 : 0);
            }
        }
    }

    private void drawExclusions(GuiGraphics graphics, View view, Optional<SkillDefinition> hovered) {
        for (SkillDefinition skill : view.tree().skills().values()) {
            if (skill.exclusiveGroup().isEmpty()) {
                continue;
            }
            float half = nodeHalf(skill.type());
            marker(graphics, skill.x() - half + 3.0F, skill.y() + half - 3.0F, 4, 0xFFE06070);
            if (hovered.isPresent()
                    && !hovered.get().equals(skill)
                    && hovered.get().exclusiveGroup().equals(skill.exclusiveGroup())) {
                SkillDefinition from = hovered.get();
                line(graphics, from.x(), from.y(), skill.x(), skill.y(), 0xE0E06070, 2);
                int x0 = Math.round(skill.x() - half - 3.0F),
                        y0 = Math.round(skill.y() - half - 3.0F),
                        x1 = Math.round(skill.x() + half + 3.0F),
                        y1 = Math.round(skill.y() + half + 3.0F);
                graphics.fill(x0, y0, x1, y0 + 1, 0xFFE06070);
                graphics.fill(x0, y1 - 1, x1, y1, 0xFFE06070);
                graphics.fill(x0, y0, x0 + 1, y1, 0xFFE06070);
                graphics.fill(x1 - 1, y0, x1, y1, 0xFFE06070);
            }
        }
    }

    static void line(GuiGraphics graphics, float x0, float y0, float x1, float y1, int color, int dash) {
        float dx = x1 - x0, dy = y1 - y0;
        int length = (int) Math.sqrt(dx * dx + dy * dy);
        if (length < 1) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(x0, y0, 0.0F);
        graphics.pose().mulPose(Axis.ZP.rotation((float) Math.atan2(dy, dx)));
        if (dash == 0) {
            graphics.fill(0, -1, length, 1, color);
        } else {
            for (int start = 0; start < length; start += dash * 2) {
                graphics.fill(start, -1, Math.min(length, start + dash), 1, color);
            }
        }
        graphics.pose().popPose();
    }

    static void marker(GuiGraphics graphics, float centerX, float centerY, int index, int argb) {
        graphics.pose().pushPose();
        graphics.pose().translate(centerX - MARKER / 2.0F, centerY - MARKER / 2.0F, 0.0F);
        graphics.fill(-1, -1, MARKER + 1, MARKER + 1, 0xE0080C1C);
        RenderSystem.enableBlend();
        graphics.setColor((argb >> 16 & 255) / 255.0F, (argb >> 8 & 255) / 255.0F, (argb & 255) / 255.0F, 1.0F);
        graphics.blit(
                AbilitySlotsHud.ATLAS,
                0,
                0,
                index * (float) MARKER,
                MARKER_V,
                MARKER,
                MARKER,
                AbilitySlotsHud.ATLAS_WIDTH,
                AbilitySlotsHud.ATLAS_HEIGHT);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.pose().popPose();
    }

    static float nodeHalf(SkillType type) {
        return NODE_HALF * nodeScale(type);
    }

    static float nodeScale(SkillType type) {
        return switch (type) {
            case ATTRIBUTE -> 0.8F;
            case PASSIVE, UPGRADE -> 1.0F;
            case ACTIVE, SPECIALIZATION -> 1.2F;
            case ULTIMATE -> 1.35F;
        };
    }

    private void drawRegions(GuiGraphics graphics, View view) {
        if (view.tree().regions().isEmpty()) {
            return;
        }
        int top = Integer.MAX_VALUE, bottom = Integer.MIN_VALUE;
        for (SkillDefinition skill : view.tree().skills().values()) {
            top = Math.min(top, skill.y());
            bottom = Math.max(bottom, skill.y());
        }
        top -= 44;
        bottom += 30;
        for (SkillTree.Region region : view.tree().regions()) {
            graphics.fill(region.left() + 6, top, region.right() - 6, bottom, 0x0C000000 | region.color());
            graphics.fill(region.left() + 6, top, region.right() - 6, top + 1, 0x50000000 | region.color());
            for (int stroke = 0; stroke < 3; stroke++) {
                int x = region.left() + 60 + stroke * 90;
                line(
                        graphics,
                        x,
                        bottom - 40 - stroke * 90,
                        x + 70,
                        bottom - 150 - stroke * 90,
                        0x10000000 | region.color(),
                        1);
            }
            Component title = Component.translatable(region.titleKey());
            graphics.drawString(
                    font,
                    title,
                    (region.left() + region.right()) / 2 - font.width(title) / 2,
                    top + 3,
                    0xB0000000 | region.color(),
                    false);
        }
    }

    private static int frameIndex(SkillType type) {
        return switch (type) {
            case ATTRIBUTE -> 0;
            case PASSIVE, UPGRADE -> 1;
            case ACTIVE -> 2;
            case ULTIMATE, SPECIALIZATION -> 3;
        };
    }

    private int stateColor(View view, NodeState state) {
        return state == NodeState.PURCHASED ? view.accent() : STATE_COLORS[state.ordinal()];
    }

    private void drawNode(GuiGraphics graphics, View view, SkillDefinition skill, boolean hovered) {
        NodeState state = view.state(skill);
        int color = stateColor(view, state);
        float pulse = state == NodeState.AVAILABLE
                ? 0.82F + 0.18F * Mth.sin(System.currentTimeMillis() % 2000L / 2000.0F * Mth.TWO_PI)
                : 1.0F;
        int x = skill.x(), y = skill.y();
        if (hovered) {
            graphics.fill(x - NODE_HALF - 2, y - NODE_HALF - 2, x + NODE_HALF + 2, y + NODE_HALF + 2, 0x30FFFFFF);
        }
        RenderSystem.enableBlend();
        graphics.setColor(
                (color >> 16 & 255) / 255.0F * pulse,
                (color >> 8 & 255) / 255.0F * pulse,
                (color & 255) / 255.0F * pulse,
                1.0F);
        graphics.blit(
                AbilitySlotsHud.ATLAS,
                x - NODE_HALF,
                y - NODE_HALF,
                frameIndex(skill.type()) * (float) FRAME,
                0.0F,
                FRAME,
                FRAME,
                AbilitySlotsHud.ATLAS_WIDTH,
                AbilitySlotsHud.ATLAS_HEIGHT);
        if (skill.type() == SkillType.ULTIMATE) {
            int o = NODE_HALF + 1;
            graphics.fill(x - o, y - o, x + o, y - o + 1, AMBER);
            graphics.fill(x - o, y + o - 1, x + o, y + o, AMBER);
            graphics.fill(x - o, y - o, x - o + 1, y + o, AMBER);
            graphics.fill(x + o - 1, y - o, x + o, y + o, AMBER);
            for (int cornerX = -1; cornerX <= 1; cornerX += 2) {
                for (int cornerY = -1; cornerY <= 1; cornerY += 2) {
                    graphics.fill(
                            x + cornerX * o - 1, y + cornerY * o - 1, x + cornerX * o + 2, y + cornerY * o + 2, AMBER);
                }
            }
        } else if (skill.type() == SkillType.SPECIALIZATION) {
            int o = NODE_HALF + 1, arm = 6, bracket = 0xFF000000 | TURQUOISE;
            for (int cornerX = -1; cornerX <= 1; cornerX += 2) {
                for (int cornerY = -1; cornerY <= 1; cornerY += 2) {
                    int cx = x + cornerX * o, cy = y + cornerY * o;
                    graphics.fill(
                            Math.min(cx, cx - cornerX * arm),
                            cy - (cornerY > 0 ? 1 : 0),
                            Math.max(cx, cx - cornerX * arm),
                            cy + (cornerY > 0 ? 0 : 1),
                            bracket);
                    graphics.fill(
                            cx - (cornerX > 0 ? 1 : 0),
                            Math.min(cy, cy - cornerY * arm),
                            cx + (cornerX > 0 ? 0 : 1),
                            Math.max(cy, cy - cornerY * arm),
                            bracket);
                }
            }
        }
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        AbilitySlotsHud.drawIcon(
                graphics,
                skill.icon(),
                x,
                y,
                NODE_ICON,
                state == NodeState.LOCKED ? 0.42F : state == NodeState.EXCLUDED ? 0.3F : 1.0F);
        if (state == NodeState.REFUNDABLE) {
            for (int offset = -NODE_HALF - 2; offset < NODE_HALF + 2; offset += 6) {
                graphics.fill(x + offset, y - NODE_HALF - 3, x + offset + 3, y - NODE_HALF - 2, AMBER);
                graphics.fill(x + offset, y + NODE_HALF + 2, x + offset + 3, y + NODE_HALF + 3, AMBER);
                graphics.fill(x - NODE_HALF - 3, y + offset, x - NODE_HALF - 2, y + offset + 3, AMBER);
                graphics.fill(x + NODE_HALF + 2, y + offset, x + NODE_HALF + 3, y + offset + 3, AMBER);
            }
        }
        marker(
                graphics,
                x + NODE_HALF - 3,
                y - NODE_HALF + 3,
                state.ordinal(),
                0xFF000000 | (state == NodeState.LOCKED ? 0x9AA6C0 : color));
        int rank = view.ledger().rank(skill.id());
        if (skill.maxRank() > 1) {
            int pipsWidth = skill.maxRank() * 5 - 1;
            for (int pip = 0; pip < skill.maxRank(); pip++) {
                int pipX = x - pipsWidth / 2 + pip * 5;
                graphics.fill(
                        pipX,
                        y + NODE_HALF + 1,
                        pipX + 4,
                        y + NODE_HALF + 4,
                        pip < rank ? 0xFF000000 | color : 0xFF2A3350);
            }
        }
        for (AbilitySlot slot : AbilitySlot.values()) {
            if (skill.id().equals(view.ledger().slots().get(slot))) {
                graphics.drawString(
                        font, KeyIcons.of(SkillKeys.of(slot)), x - NODE_HALF - 3, y + NODE_HALF - 6, 0xFFFFFFFF, false);
            }
        }
    }

    private void drawHeader(GuiGraphics graphics, View view) {
        CharacterData data = view.data();
        int accent = 0xFF000000 | view.accent();
        graphics.fill(0, 0, width, HEADER, themed(PANEL, view.accent()));
        graphics.fill(0, HEADER - 1, width, HEADER, 0x80000000 | view.accent());
        graphics.pose().pushPose();
        graphics.pose().translate(6.0F, 5.0F, 0.0F);
        graphics.pose().scale(0.75F, 0.75F, 1.0F);
        RenderSystem.enableBlend();
        graphics.blit(ClassVisuals.of(view.characterClass()).icon(), 0, 0, 0.0F, 0.0F, 32, 32, 32, 32);
        graphics.pose().popPose();
        graphics.drawString(font, view.characterClass().displayName(), 36, 6, accent, true);
        Component level = Component.translatable("screen.pathkindled.skills.level", data.level());
        graphics.drawString(font, level, 36, 19, MUTED, false);
        int barX = 36 + font.width(level) + 8, barWidth = Math.min(120, Math.max(40, width / 5));
        long needed = Leveling.experienceForNextLevel(data.level());
        graphics.fill(barX - 1, 20, barX + barWidth + 1, 27, 0xFF26304E);
        graphics.fill(barX, 21, barX + barWidth, 26, 0xFF0A1024);
        int filled = needed <= 0 ? barWidth : (int) Math.min(barWidth, barWidth * data.experience() / needed);
        graphics.fill(barX, 21, barX + filled, 26, 0xFF000000 | view.accent());
        Component experience = needed <= 0
                ? Component.translatable("hud.pathkindled.max_level")
                : Component.translatable("screen.pathkindled.skills.experience", data.experience(), needed);
        if (barX + barWidth + 8 + font.width(experience) < width / 2 - 70) {
            graphics.drawString(font, experience, barX + barWidth + 6, 19, MUTED, false);
        }

        int available = SkillRules.available(data.skills(), data.level());
        Component availableText = Component.translatable("screen.pathkindled.skills.available", available);
        Component spentText = Component.translatable(
                "screen.pathkindled.skills.spent", data.skills().spent(), Leveling.skillPointsEarned(data.level()));
        int nextLevel = Leveling.nextSkillPointLevel(data.level());
        if (available <= 0 && nextLevel > 0) {
            availableText = Component.translatable("screen.pathkindled.skills.next_point", available, nextLevel);
        }
        graphics.drawString(
                font,
                availableText,
                width - 8 - font.width(availableText),
                6,
                available > 0 ? 0xFF000000 | TURQUOISE : MUTED,
                true);
        graphics.drawString(font, spentText, width - 8 - font.width(spentText), 19, MUTED, false);

        long remaining = data.skills().refundDeadline() - System.currentTimeMillis();
        if (data.skills().refundDeadline() != 0L && remaining > 0L) {
            Component countdown = Component.translatable("screen.pathkindled.skills.refund_window", clock(remaining));
            int textWidth = font.width(countdown);
            int x = (width - textWidth) / 2 + 6;
            marker(graphics, x - 9, 16, 3, AMBER);
            graphics.drawString(font, countdown, x, 12, AMBER, true);
        }
    }

    static String clock(long millis) {
        long seconds = (millis + 999L) / 1000L;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    private int slotX(AbilitySlot slot) {
        return 8 + slot.ordinal() * 26;
    }

    private int resetViewLeft() {
        return width - 8 - font.width(Component.translatable("screen.pathkindled.skills.reset_view")) - 12;
    }

    private Component pageButtonText() {
        return Component.translatable(
                statsPage || weaponPage
                        ? "screen.pathkindled.skills.show_tree"
                        : "screen.pathkindled.skills.show_stats");
    }

    private int pageButtonLeft() {
        return resetViewLeft() - 6 - font.width(pageButtonText()) - 12;
    }

    private int weaponButtonLeft() {
        return pageButtonLeft() - 6 - font.width(Component.translatable("screen.pathkindled.ultimate.tab")) - 12;
    }

    private void drawFooter(GuiGraphics graphics, View view, int mouseX, int mouseY) {
        int top = height - FOOTER;
        graphics.fill(0, top, width, height, themed(PANEL, view.accent()));
        graphics.fill(0, top, width, top + 1, 0x4026304E);
        for (AbilitySlot slot : AbilitySlot.values()) {
            AbilitySlotsHud.drawSlot(graphics, font, view.data(), slot, slotX(slot), top + SLOT_DOWN);
        }
        Component reset = Component.translatable("screen.pathkindled.skills.reset_view");
        int left = resetViewLeft();
        boolean over = mouseX >= left && mouseX < width - 8 && mouseY >= top + 7 && mouseY < top + 23;
        graphics.fill(left, top + 7, width - 8, top + 23, themed(over ? 0xFF2A4468 : 0xFF182444, view.accent()));
        graphics.fill(left, top + 22, width - 8, top + 23, 0xFF000000 | view.accent());
        graphics.drawString(font, reset, left + 6, top + 11, TEXT, false);
        int page = pageButtonLeft();
        boolean overPage = mouseX >= page && mouseX < left - 6 && mouseY >= top + 7 && mouseY < top + 23;
        graphics.fill(page, top + 7, left - 6, top + 23, themed(overPage ? 0xFF2A4468 : 0xFF182444, view.accent()));
        graphics.fill(page, top + 22, left - 6, top + 23, 0xFF000000 | view.accent());
        graphics.drawString(font, pageButtonText(), page + 6, top + 11, TEXT, false);
        left = page;
        if (WeaponTreePage.isThere()) {
            int from = weaponButtonLeft();
            boolean overWeapon = mouseX >= from && mouseX < page - 6 && mouseY >= top + 7 && mouseY < top + 23;
            graphics.fill(
                    from,
                    top + 7,
                    page - 6,
                    top + 23,
                    themed(overWeapon || weaponPage ? 0xFF2A4468 : 0xFF182444, view.accent()));
            graphics.fill(from, top + 22, page - 6, top + 23, 0xFFFFD36A);
            graphics.drawString(
                    font,
                    Component.translatable("screen.pathkindled.ultimate.tab"),
                    from + 6,
                    top + 11,
                    weaponPage ? 0xFFFFD36A : TEXT,
                    false);
            left = from;
        }
        Component hint = weaponPage
                ? Component.translatable("screen.pathkindled.ultimate.hint")
                : Component.translatable(
                        "screen.pathkindled.skills.hint", KeyIcons.mouse(0), KeyIcons.mouse(1), KeyIcons.mouse(2));
        int hintLeft = slotX(AbilitySlot.ULTIMATE) + 30;
        if (font.width(hint) < left - hintLeft - 8) {
            graphics.drawString(
                    font, hint, hintLeft + (left - hintLeft - font.width(hint)) / 2, top + 11, MUTED, false);
        }
    }

    private void drawTooltip(GuiGraphics graphics, View view, SkillDefinition skill, int mouseX, int mouseY) {
        SkillTooltip.draw(
                graphics,
                font,
                new SkillTooltip.Context(
                        view.data(), view.characterClass(), view.catalog(), view.tree(), view.accent()),
                skill,
                mouseX,
                mouseY,
                width,
                height);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Optional<View> found = view();
        if (found.isEmpty()) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        View view = found.get();
        int top = height - FOOTER;
        if (mouseY >= top) {
            if (mouseX >= resetViewLeft() && mouseX < width - 8) {
                viewFitted = false;
                return true;
            }
            if (mouseX >= pageButtonLeft() && mouseX < resetViewLeft() - 6) {
                statsPage = !statsPage && !weaponPage;
                weaponPage = false;
                nextStatsRequest = 0L;
                return true;
            }
            if (WeaponTreePage.isThere() && mouseX >= weaponButtonLeft() && mouseX < pageButtonLeft() - 6) {
                weaponPage = !weaponPage;
                statsPage = false;
                return true;
            }
            for (AbilitySlot slot : AbilitySlot.values()) {
                if (mouseX >= slotX(slot)
                        && mouseX < slotX(slot) + AbilitySlotsHud.SLOT_SIZE
                        && view.ledger().slots().containsKey(slot)) {
                    send(SkillRequestPayload.Action.ASSIGN, Optional.empty(), slot.ordinal());
                    return true;
                }
            }
            return true;
        }
        if (weaponPage) {
            if (button == 0) {
                WeaponTreePage.click(mouseX, mouseY, width, HEADER, height - FOOTER);
            }
            return true;
        }
        if (statsPage) {
            return true;
        }
        Optional<SkillDefinition> clicked = nodeAt(view.tree(), mouseX, mouseY);
        if (clicked.isEmpty()) {
            dragging = mouseY >= HEADER;
            return true;
        }
        SkillDefinition skill = clicked.get();
        SkillLedger ledger = view.ledger();
        int rank = ledger.rank(skill.id());
        if (button == 1) {
            if (rank > 0) {
                send(SkillRequestPayload.Action.REFUND, Optional.of(skill.id()), rank - 1);
            }
        } else if (button == 0) {
            if (SkillRules.checkPurchase(
                            view.catalog(),
                            view.characterClass(),
                            ledger,
                            view.data().level(),
                            skill.id())
                    == SkillRules.Result.OK) {
                send(SkillRequestPayload.Action.PURCHASE, Optional.of(skill.id()), rank + 1);
            } else if (rank > 0 && skill.slot().isPresent()) {
                boolean equipped =
                        skill.id().equals(ledger.slots().get(skill.slot().get()));
                send(
                        SkillRequestPayload.Action.ASSIGN,
                        equipped ? Optional.empty() : Optional.of(skill.id()),
                        skill.slot().get().ordinal());
            } else if (rank == 0) {
                showRefusal(SkillRules.checkPurchase(
                        view.catalog(),
                        view.characterClass(),
                        ledger,
                        view.data().level(),
                        skill.id()));
            }
        }
        return true;
    }

    private static void send(SkillRequestPayload.Action action, Optional<ResourceLocation> skill, int value) {
        PacketDistributor.sendToServer(new SkillRequestPayload(action, skill, value));
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            panX -= (float) (dragX / zoom);
            panY -= (float) (dragY / zoom);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        float anchorX = treeX(mouseX), anchorY = treeY(mouseY);
        zoom = Mth.clamp(zoom * (float) Math.pow(1.15, scrollY), MIN_ZOOM, MAX_ZOOM);
        panX = anchorX - (float) ((mouseX - width / 2.0) / zoom);
        panY = anchorY - (float) ((mouseY - canvasCenterY()) / zoom);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (SkillKeys.OPEN_TREE.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void resize(Minecraft client, int newWidth, int newHeight) {
        super.resize(client, newWidth, newHeight);
        viewFitted = false;
    }

    static int themed(int color, int accent) {
        float share = 0.16F;
        int mixed = color & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            mixed |= Math.round(Mth.lerp(share, color >> shift & 0xFF, accent >> shift & 0xFF)) << shift;
        }
        return mixed;
    }
}
