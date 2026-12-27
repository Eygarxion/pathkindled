package com.pathkindled.client.skill;

import com.mojang.blaze3d.systems.RenderSystem;
import com.pathkindled.combat.AbilityParameters;
import com.pathkindled.combat.WeaponFamily;
import com.pathkindled.network.UltimateNodePayload;
import com.pathkindled.ultimate.Ultimate;
import com.pathkindled.ultimate.UltimateData;
import com.pathkindled.ultimate.UltimateTree;
import com.pathkindled.ultimate.UltimateWeapons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

final class WeaponTreePage {
    private static final int TEXT = 0xFFE6ECFA,
            MUTED = 0xFF93A2C4,
            AMBER = 0xFFFFD36A,
            BAD = 0xFFE06070,
            OPEN = 0x3FD9D0,
            LOCKED = 0x5A6478;
    private static final int[][][] FORMS = {
        {
            {0, 92},
            {-62, 66},
            {-90, 26},
            {-46, 26},
            {-68, -16},
            {62, 66},
            {46, 26},
            {90, 26},
            {68, -16},
            {-20, 40},
            {20, 40},
            {0, 0},
            {-26, -62},
            {26, -62}
        },
        {
            {0, 92},
            {-52, 76},
            {-104, 60},
            {-78, 20},
            {-116, -10},
            {52, 76},
            {78, 20},
            {104, 60},
            {116, -10},
            {-24, 34},
            {24, 34},
            {0, -8},
            {-30, -64},
            {30, -64}
        },
        {
            {0, 92},
            {-76, 82},
            {-112, 46},
            {-68, 40},
            {-94, -6},
            {76, 82},
            {68, 40},
            {112, 46},
            {94, -6},
            {-22, 44},
            {22, 44},
            {0, -6},
            {-44, -56},
            {44, -56}
        },
        {
            {0, 92},
            {-54, 78},
            {-94, 40},
            {-50, 34},
            {-88, -14},
            {54, 78},
            {50, 34},
            {94, 40},
            {88, -14},
            {-19, 46},
            {19, 46},
            {0, 6},
            {-34, -60},
            {34, -60}
        },
        {
            {0, 92},
            {-70, 92},
            {-104, 44},
            {-60, 44},
            {-82, -8},
            {70, 92},
            {60, 44},
            {104, 44},
            {82, -8},
            {-20, 42},
            {20, 42},
            {0, -8},
            {-30, -62},
            {30, -62}
        }
    };
    private static final int HALF_WIDE = 134, HALF_HIGH = 116;

    private static InteractionHand chosen = InteractionHand.MAIN_HAND;

    private WeaponTreePage() {}

    private static ItemStack stack(InteractionHand hand) {
        Player player = Minecraft.getInstance().player;
        return player == null ? ItemStack.EMPTY : player.getItemInHand(hand);
    }

    static boolean isThere() {
        return UltimateWeapons.of(stack(InteractionHand.MAIN_HAND)) != null
                || UltimateWeapons.of(stack(InteractionHand.OFF_HAND)) != null;
    }

    private static boolean both() {
        return UltimateWeapons.of(stack(InteractionHand.MAIN_HAND)) != null
                && UltimateWeapons.of(stack(InteractionHand.OFF_HAND)) != null;
    }

    private static InteractionHand hand() {
        return UltimateWeapons.of(stack(chosen)) != null
                ? chosen
                : chosen == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    private static int[][] form(Ultimate kind) {
        return FORMS[
                switch (kind.family().style()) {
                    case MELEE ->
                        kind.family() == WeaponFamily.GREATSWORD
                                        || kind.family() == WeaponFamily.GREAT_AXE
                                        || kind.family() == WeaponFamily.WAR_HAMMER
                                        || kind.family() == WeaponFamily.SPEAR
                                        || kind.family() == WeaponFamily.SCYTHE
                                ? 1
                                : 0;
                    case BOW, CROSSBOW -> 2;
                    case CASTING -> 3;
                    case SHIELD -> 4;
                }];
    }

    private record Place(int panel, float middleX, float middleY, float scale) {
        static Place of(int width, int top, int bottom) {
            int panel = Math.clamp(width * 34L / 100, 118, 190);
            float room = width - panel - 12.0F,
                    scale =
                            Math.min(
                                    1.45F,
                                    Math.min(
                                            (room - 12.0F) / (2.0F * HALF_WIDE),
                                            (bottom - top - 12.0F) / (2.0F * HALF_HIGH)));
            return new Place(panel, panel + 8 + room / 2.0F, (top + bottom) / 2.0F - 6.0F * scale, scale);
        }

        float x(int[] node) {
            return middleX + node[0] * scale;
        }

        float y(int[] node) {
            return middleY + node[1] * scale;
        }
    }

    private static float half(int node) {
        return SkillTreeScreen.NODE_HALF
                * (node >= UltimateTree.FIRST_WONDER
                        ? 1.3F
                        : UltimateTree.rival(node) >= 0 ? 1.0F : node == 0 ? 1.1F : 0.9F);
    }

    private static int nodeAt(Ultimate kind, Place place, double mouseX, double mouseY) {
        int[][] form = form(kind);
        for (int node = 0; node < UltimateTree.NODES; node++) {
            float half = half(node) * place.scale();
            if (Math.abs(mouseX - place.x(form[node])) <= half && Math.abs(mouseY - place.y(form[node])) <= half) {
                return node;
            }
        }
        return -1;
    }

    static void draw(
            GuiGraphics graphics, Font font, int width, int height, int top, int bottom, int mouseX, int mouseY) {
        ItemStack stack = stack(hand());
        Ultimate kind = UltimateWeapons.of(stack);
        if (kind == null) {
            return;
        }
        UltimateData data = UltimateData.get(stack);
        Place place = Place.of(width, top, bottom);
        int light = kind.color();
        graphics.fill(0, top, width, bottom, 0x90050816);
        drawWeapon(graphics, font, stack, kind, data, place, top, bottom);
        int[][] form = form(kind);
        for (int node = 1; node < UltimateTree.NODES; node++) {
            for (int[] group : UltimateTree.needs(node)) {
                for (int from : group) {
                    boolean there = data.has(from), here = data.has(node);
                    int color = here && there
                            ? 0xFF000000 | light
                            : there && UltimateTree.state(data.taken(), node) == UltimateTree.State.OPEN
                                    ? 0xC0000000 | OPEN
                                    : 0x704A5878;
                    SkillTreeScreen.line(
                            graphics,
                            place.x(form[from]),
                            place.y(form[from]),
                            place.x(form[node]),
                            place.y(form[node]),
                            color,
                            group.length > 1 && !(here && there) ? 5 : 0);
                }
            }
        }
        for (int node = 0; node < UltimateTree.NODES; node++) {
            int rival = UltimateTree.rival(node);
            if (rival > node) {
                float x0 = place.x(form[node]),
                        x1 = place.x(form[rival]),
                        y0 = place.y(form[node]),
                        y1 = place.y(form[rival]);
                SkillTreeScreen.line(graphics, x0, y0, x1, y1, 0x90E06070, 2);
                int x = Math.round((x0 + x1) / 2.0F), y = Math.round((y0 + y1) / 2.0F);
                for (int row = -3; row <= 3; row++) {
                    int half = 3 - Math.abs(row);
                    graphics.fill(x - half, y + row, x + half + 1, y + row + 1, BAD);
                }
            }
        }
        int pointed = nodeAt(kind, place, mouseX, mouseY);
        for (int node = 0; node < UltimateTree.NODES; node++) {
            drawNode(graphics, kind, data, place, form, node, node == pointed);
        }
        if (pointed >= 0) {
            drawTooltip(graphics, font, kind, data, pointed, mouseX, mouseY, width, height);
        }
    }

    private static void drawNode(
            GuiGraphics graphics,
            Ultimate kind,
            UltimateData data,
            Place place,
            int[][] form,
            int node,
            boolean pointed) {
        UltimateTree.State state = UltimateTree.state(data.taken(), node);
        boolean can = UltimateTree.canTake(data.taken(), data.level(), node),
                wonder = node >= UltimateTree.FIRST_WONDER;
        int color =
                switch (state) {
                    case TAKEN -> kind.color();
                    case OPEN -> can ? OPEN : 0x7C8AA8;
                    case LOCKED -> LOCKED;
                    case CLOSED -> 0x9A4250;
                };
        float pulse = can ? 0.8F + 0.2F * Mth.sin(System.currentTimeMillis() % 2000L / 2000.0F * Mth.TWO_PI) : 1.0F,
                scale = half(node) / SkillTreeScreen.NODE_HALF * place.scale();
        int h = SkillTreeScreen.NODE_HALF;
        graphics.pose().pushPose();
        graphics.pose().translate(place.x(form[node]), place.y(form[node]), 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        if (state == UltimateTree.State.TAKEN) {
            graphics.fill(-h - 2, -h - 2, h + 2, h + 2, 0x30000000 | kind.color());
        }
        if (pointed) {
            graphics.fill(-h - 2, -h - 2, h + 2, h + 2, 0x30FFFFFF);
        }
        RenderSystem.enableBlend();
        graphics.setColor(
                (color >> 16 & 255) / 255.0F * pulse,
                (color >> 8 & 255) / 255.0F * pulse,
                (color & 255) / 255.0F * pulse,
                1.0F);
        graphics.blit(
                AbilitySlotsHud.ATLAS,
                -h,
                -h,
                (wonder ? 3 : UltimateTree.rival(node) >= 0 ? 2 : 1) * (float) (2 * h),
                0.0F,
                2 * h,
                2 * h,
                AbilitySlotsHud.ATLAS_WIDTH,
                AbilitySlotsHud.ATLAS_HEIGHT);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        if (wonder) {
            int edge = state == UltimateTree.State.CLOSED ? 0xFF6A3038 : AMBER;
            graphics.renderOutline(-h - 1, -h - 1, 2 * h + 2, 2 * h + 2, edge);
        }
        ResourceLocation icon =
                kind.item().withPath(path -> "textures/gui/skills/ultimate/" + path + "/" + node + ".png");
        AbilitySlotsHud.drawIcon(
                graphics,
                icon,
                0,
                0,
                SkillTreeScreen.NODE_ICON,
                state == UltimateTree.State.LOCKED ? 0.42F : state == UltimateTree.State.CLOSED ? 0.3F : 1.0F);
        SkillTreeScreen.marker(
                graphics,
                h - 3,
                -h + 3,
                switch (state) {
                    case TAKEN -> 2;
                    case OPEN -> can ? 1 : 0;
                    case LOCKED -> 0;
                    case CLOSED -> 4;
                },
                0xFF000000 | (state == UltimateTree.State.LOCKED ? 0x9AA6C0 : color));
        graphics.pose().popPose();
    }

    private static void drawWeapon(
            GuiGraphics graphics,
            Font font,
            ItemStack stack,
            Ultimate kind,
            UltimateData data,
            Place place,
            int top,
            int bottom) {
        int left = 6, right = place.panel(), light = 0xFF000000 | kind.color(), y = top + 8;
        graphics.fill(left - 1, top + 5, right + 1, bottom - 5, 0x80000000 | kind.color());
        graphics.fill(left, top + 6, right, bottom - 6, SkillTreeScreen.themed(0xF00A1026, kind.color()));
        int wide = right - left - 12, high = bottom - top - 24;
        String ability = kind.ability().id().toLanguageKey("ability");
        List<FormattedCharSequence> lines = font.split(Component.translatable(ability + ".description"), wide),
                name = font.split(Component.translatable(stack.getDescriptionId()), wide);
        float big = Math.min(4.0F, high / 58.0F),
                room =
                        (bottom - 10 - y - (4 + name.size() * 10 + 2 + 11 + 10 + 20 + 4 + 14 + lines.size() * 10))
                                / 16.0F;
        big = room >= 1.0F ? Math.min(big, room) : big;
        graphics.pose().pushPose();
        graphics.pose().translate((left + right) / 2.0F - 8.0F * big, y, 0.0F);
        graphics.pose().scale(big, big, 1.0F);
        graphics.renderItem(stack, 0, 0);
        graphics.pose().popPose();
        if (both()) {
            for (InteractionHand hand : InteractionHand.values()) {
                int x = hand == InteractionHand.MAIN_HAND ? left + 3 : right - 21;
                graphics.fill(x, y, x + 18, y + 18, hand == hand() ? 0x60FFFFFF : 0x40000000);
                graphics.renderItem(stack(hand), x + 1, y + 1);
            }
        }
        y += Math.round(16 * big) + 4;
        for (FormattedCharSequence line : name) {
            graphics.drawString(font, line, (left + right - font.width(line)) / 2, y, light, true);
            y += 10;
        }
        y += 2;
        int level = data.level();
        boolean complete = level >= UltimateData.MAX_LEVEL;
        graphics.drawString(
                font, Component.translatable("screen.pathkindled.ultimate.level", level), left + 6, y, TEXT, false);
        Component points = Component.translatable("screen.pathkindled.ultimate.points", data.points());
        graphics.drawString(
                font, points, right - 6 - font.width(points), y, data.points() > 0 ? 0xFF000000 | OPEN : MUTED, false);
        y += 11;
        long from = UltimateData.total(level),
                needed = complete ? 1L : UltimateData.total(level + 1) - from,
                has = complete ? 1L : data.experience() - from;
        graphics.fill(left + 5, y, right - 5, y + 7, 0xFF26304E);
        graphics.fill(left + 6, y + 1, right - 6, y + 6, 0xFF0A1024);
        graphics.fill(
                left + 6,
                y + 1,
                left + 6 + (int) ((right - left - 12) * Math.clamp(has / (double) needed, 0.0, 1.0)),
                y + 6,
                light);
        y += 10;
        List<Component> rows = new ArrayList<>();
        rows.add(
                complete
                        ? Component.translatable("screen.pathkindled.ultimate.complete")
                        : Component.translatable("screen.pathkindled.ultimate.experience", has, needed));
        rows.add(Component.translatable(
                "screen.pathkindled.ultimate.grows", Math.round(level * Ultimate.PER_LEVEL * 100.0)));
        for (Component row : rows) {
            for (FormattedCharSequence line : font.split(row, wide)) {
                graphics.drawString(font, line, left + 6, y, MUTED, false);
                y += 10;
            }
        }
        y += 4;
        if (y + 12 + lines.size() * 10 <= bottom - 10) {
            graphics.fill(left + 6, y - 2, right - 6, y - 1, 0x40000000 | kind.color());
            graphics.drawString(font, Component.translatable(ability), left + 6, y + 2, light, false);
            AbilityParameters parameters = kind.ability().baseParameters(Minecraft.getInstance().player, stack);
            Component seconds = Component.translatable(
                    "tooltip.pathkindled.ultimate.seconds",
                    String.valueOf(Math.round(parameters.cooldownTicks / 2.0) / 10.0));
            if (font.width(Component.translatable(ability)) + font.width(seconds) + 8 < wide) {
                graphics.drawString(font, seconds, right - 6 - font.width(seconds), y + 2, MUTED, false);
            }
            y += 14;
            for (FormattedCharSequence line : lines) {
                graphics.drawString(font, line, left + 6, y, MUTED, false);
                y += 10;
            }
        }
    }

    private static void drawTooltip(
            GuiGraphics graphics,
            Font font,
            Ultimate kind,
            UltimateData data,
            int node,
            int mouseX,
            int mouseY,
            int width,
            int height) {
        UltimateTree.State state = UltimateTree.state(data.taken(), node);
        int wide = Math.min(210, width - 24);
        List<FormattedCharSequence> lines = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        line(font, lines, colors, kind.nodeName(node), 0xFF000000 | kind.color(), wide);
        line(font, lines, colors, kind.nodeText(node), TEXT, wide);
        if (UltimateTree.rival(node) >= 0) {
            line(font, lines, colors, Component.translatable("screen.pathkindled.ultimate.or"), BAD, wide);
        }
        boolean can = UltimateTree.canTake(data.taken(), data.level(), node);
        String key =
                switch (state) {
                    case TAKEN -> "taken";
                    case OPEN -> can ? "open" : "no_point";
                    case LOCKED -> "locked";
                    case CLOSED -> "closed";
                };
        line(
                font,
                lines,
                colors,
                Component.translatable("screen.pathkindled.ultimate.state." + key),
                state == UltimateTree.State.TAKEN ? 0xFF000000 | kind.color() : can ? 0xFF000000 | OPEN : MUTED,
                wide);
        int across = lines.stream().mapToInt(font::width).max().orElse(0) + 12, high = lines.size() * 10 + 10;
        int x = mouseX + 14 + across > width - 4 ? Math.max(4, mouseX - 10 - across) : mouseX + 14,
                y = Math.clamp(mouseY - 8, 4, Math.max(4, height - high - 4));
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 400.0F);
        graphics.fill(x - 1, y - 1, x + across + 1, y + high + 1, 0xFF000000 | kind.color());
        graphics.fill(x, y, x + across, y + high, SkillTreeScreen.themed(0xFF0A1026, kind.color()));
        for (int index = 0; index < lines.size(); index++) {
            graphics.drawString(font, lines.get(index), x + 6, y + 6 + index * 10, colors.get(index), index == 0);
        }
        graphics.pose().popPose();
    }

    private static void line(
            Font font, List<FormattedCharSequence> lines, List<Integer> colors, Component text, int color, int wide) {
        for (FormattedCharSequence line : font.split(text, wide)) {
            lines.add(line);
            colors.add(color);
        }
    }

    static void click(double mouseX, double mouseY, int width, int top, int bottom) {
        Ultimate kind = UltimateWeapons.of(stack(hand()));
        if (kind == null) {
            return;
        }
        Place place = Place.of(width, top, bottom);
        if (both() && mouseY >= top + 8 && mouseY < top + 26) {
            if (mouseX >= 9 && mouseX < 27) {
                chosen = InteractionHand.MAIN_HAND;
            } else if (mouseX >= place.panel() - 21 && mouseX < place.panel() - 3) {
                chosen = InteractionHand.OFF_HAND;
            }
        }
        int node = nodeAt(kind, place, mouseX, mouseY);
        UltimateData data = UltimateData.get(stack(hand()));
        if (node >= 0
                && (UltimateTree.canTake(data.taken(), data.level(), node)
                        || UltimateTree.canGiveBack(data.taken(), node))) {
            PacketDistributor.sendToServer(new UltimateNodePayload(hand() == InteractionHand.OFF_HAND, node));
            Minecraft.getInstance()
                    .getSoundManager()
                    .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, data.has(node) ? 0.8F : 1.2F));
        }
    }

    static float[] at(int node, int width, int top, int bottom) {
        Place place = Place.of(width, top, bottom);
        int[] spot = form(UltimateWeapons.of(stack(hand())))[node];
        return new float[] {place.x(spot), place.y(spot)};
    }
}
