package com.pathkindled.client.skill;

import com.pathkindled.client.classselection.RaceVisuals;
import com.pathkindled.progression.CharacterStats;
import com.pathkindled.race.Races;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class CharacterStatsPage {
    private static final int TOOLTIP_WIDTH = 230;
    private static final int ROW = 14, COLUMN = 210, NARROWEST = 160, GAP = 12, PADDING = 10;

    private CharacterStatsPage() {}

    static void draw(
            GuiGraphics graphics,
            Font font,
            List<CharacterStats.Row> rows,
            int width,
            int top,
            int bottom,
            int accent,
            int mouseX,
            int mouseY) {
        Component title = Component.translatable("screen.pathkindled.stats.title");
        if (rows.isEmpty()) {
            graphics.drawCenteredString(font, title, width / 2, (top + bottom) / 2 - 4, 0xFF93A2C4);
            return;
        }
        int room = bottom - top - 8;
        int columns =
                width >= COLUMN * 2 + GAP + PADDING * 2 + 16 || rows.size() * ROW + PADDING * 2 + 16 > room ? 2 : 1;
        int perColumn = (rows.size() + columns - 1) / columns;
        int boxHeight = perColumn * ROW + PADDING * 2 + 16;
        int columnWidth =
                Math.max(NARROWEST, Math.min(COLUMN, (width - 16 - PADDING * 2 - GAP * (columns - 1)) / columns));
        int boxWidth = columnWidth * columns + GAP * (columns - 1) + PADDING * 2;
        float scale = Math.min(1.0F, Math.min((width - 16.0F) / boxWidth, (float) room / boxHeight));
        graphics.pose().pushPose();
        graphics.pose().translate((width - boxWidth * scale) / 2.0F, (top + bottom - boxHeight * scale) / 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        int left = 0, y0 = 0;
        graphics.fill(left - 1, y0 - 1, left + boxWidth + 1, y0 + boxHeight + 1, 0xC0000000 | accent);
        graphics.fill(left, y0, left + boxWidth, y0 + boxHeight, SkillTreeScreen.themed(0xE80C1430, accent));
        graphics.drawString(font, title, left + PADDING, y0 + PADDING - 2, 0xFF000000 | accent, true);
        float x0 = (width - boxWidth * scale) / 2.0F, y1 = (top + bottom - boxHeight * scale) / 2.0F;
        Optional<RaceVisuals> race = Races.of(Minecraft.getInstance().player).map(RaceVisuals::of);
        boolean asked = false;
        if (race.isPresent()) {
            Component name = Component.literal("").append(race.get().displayName());
            int right = left + boxWidth - PADDING, from = right - font.width(name) - 20;
            asked = mouseX >= x0 + from * scale
                    && mouseX < x0 + right * scale
                    && mouseY >= y1 + 3 * scale
                    && mouseY < y1 + 21 * scale;
            AbilitySlotsHud.drawIcon(graphics, race.get().icon(), from + 8, y0 + PADDING + 2, 16, 1.0F);
            graphics.drawString(
                    font,
                    name,
                    right - font.width(name),
                    y0 + PADDING - 2,
                    asked ? 0xFFFFFFFF : 0xFF000000 | race.get().accent(),
                    true);
        }
        for (int index = 0; index < rows.size(); index++) {
            CharacterStats.Row row = rows.get(index);
            int x = left + PADDING + index / perColumn * (columnWidth + GAP);
            int y = y0 + PADDING + 14 + index % perColumn * ROW;
            graphics.fill(x, y + 11, x + columnWidth, y + 12, 0x3093A2C4);
            graphics.drawString(
                    font, Component.translatable("screen.pathkindled.stats." + row.key()), x, y + 1, 0xFF93A2C4, false);
            Component value = value(row);
            graphics.drawString(font, value, x + columnWidth - font.width(value), y + 1, 0xFFE6ECFA, false);
        }
        graphics.pose().popPose();
        if (asked) {
            graphics.renderTooltip(
                    font,
                    race.get().describe().stream()
                            .flatMap(line -> font.split(line, TOOLTIP_WIDTH).stream())
                            .toList(),
                    mouseX,
                    mouseY);
        }
    }

    private static Component value(CharacterStats.Row row) {
        String unit = "screen.pathkindled.stats.unit." + row.unit().name().toLowerCase(Locale.ROOT);
        boolean share = row.unit() == CharacterStats.Unit.PERCENT || row.unit() == CharacterStats.Unit.BONUS_PERCENT;
        String text = number(share ? row.value() * 100.0 : row.value());
        return Component.translatable(unit, row.maximum() > 0.0 ? text + " / " + number(row.maximum()) : text);
    }

    private static String number(double value) {
        double rounded = Math.round(value * 100.0) / 100.0;
        String text = rounded == Math.rint(rounded) ? Long.toString((long) rounded) : Double.toString(rounded);
        return Minecraft.getInstance().getLanguageManager().getSelected().startsWith("tr")
                ? text.replace('.', ',')
                : text;
    }
}
