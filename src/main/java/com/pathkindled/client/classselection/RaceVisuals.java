package com.pathkindled.client.classselection;

import com.pathkindled.Pathkindled;
import com.pathkindled.client.KeyIcons;
import com.pathkindled.client.skill.SkillKeys;
import com.pathkindled.race.Race;
import com.pathkindled.race.RacePowers;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public enum RaceVisuals {
    // '*' works by itself, 'V' with the key of the race, 'W' are the wings; '+' and '-' are small gifts and burdens.
    HUMAN(Race.HUMAN, 0xFF9A4A, "*+++"),
    DWARF(Race.DWARF, 0xF0A83C, "*++-"),
    FOREST_ELF(Race.FOREST_ELF, 0x6CDC5C, "*++-"),
    ORC(Race.ORC, 0xE8563C, "*++-"),
    HIGH_ELF(Race.HIGH_ELF, 0x7CC4FF, "*++-"),
    DARK_ELF(Race.DARK_ELF, 0xB47CFF, "V++-"),
    GOBLIN(Race.GOBLIN, 0xC4E04C, "V++-"),
    GNOME(Race.GNOME, 0x4CDCE0, "V++-"),
    HALF_GIANT(Race.HALF_GIANT, 0xD8A878, "V++-"),
    TROLL(Race.TROLL, 0x8CC464, "*V+-"),
    DEMON(Race.DEMON, 0xFF6A2C, "*V+-"),
    FAIRY(Race.FAIRY, 0x7CF0DC, "WV+-");

    record Row(char mark, Component text) {
        boolean isPower() {
            return mark != '+' && mark != '-';
        }

        // A power is written "Name: what it does".
        String name() {
            String whole = text.getString();
            return isPower() ? whole.substring(0, whole.indexOf(':')) : "";
        }

        String effect() {
            String whole = text.getString();
            return isPower() ? whole.substring(whole.indexOf(':') + 1).trim() : whole;
        }

        Component key() {
            return switch (mark) {
                case 'V' -> KeyIcons.of(SkillKeys.RACE);
                case 'W' -> KeyIcons.of(Minecraft.getInstance().options.keyJump);
                default -> Component.empty();
            };
        }
    }

    private static final RaceVisuals[] VALUES = values();

    final Race race;
    final int accent;
    final ResourceLocation icon;
    final Component line, classes;
    final List<Row> rows;

    RaceVisuals(Race race, int accent, String marks) {
        this.race = race;
        this.accent = accent;
        this.icon = Pathkindled.id("textures/gui/race_selection/icons/" + race.id() + ".png");
        String key = "race.pathkindled." + race.id();
        this.line = Component.translatable(key + ".line");
        this.classes = Component.translatable(key + ".classes");
        this.rows = IntStream.range(0, marks.length())
                .mapToObj(index -> new Row(marks.charAt(index), Component.translatable(key + ".trait." + (index + 1))))
                .toList();
    }

    public Component displayName() {
        return race.displayName();
    }

    public int accent() {
        return accent;
    }

    public ResourceLocation icon() {
        return icon;
    }

    Component use(Row row) {
        String how = "screen.pathkindled.race.";
        return switch (row.mark()) {
            case 'V' ->
                Component.translatable(how + "every", RacePowers.of(race).orElseThrow().rest / 20);
            case 'W' -> Component.translatable(how + "twice");
            default -> Component.translatable(how + "by_itself");
        };
    }

    public List<Component> describe() {
        List<Component> lines = new ArrayList<>();
        lines.add(race.displayName().copy().withStyle(style -> style.withColor(accent)
                .withBold(true)));
        lines.add(line.copy().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(height().copy().append(" · ").append(race.diet.displayName()).withStyle(ChatFormatting.DARK_AQUA));
        for (Row row : rows) {
            char mark = row.mark();
            if (!row.isPower()) {
                lines.add(Component.literal(mark + " ")
                        .withStyle(mark == '+' ? ChatFormatting.AQUA : ChatFormatting.RED)
                        .append(Component.literal(row.effect()).withStyle(ChatFormatting.WHITE)));
                continue;
            }
            lines.add(Component.literal("◆ " + row.name() + " ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(row.key())
                    .append(Component.literal(" ").append(use(row)).withStyle(ChatFormatting.DARK_GRAY)));
            lines.add(Component.literal(row.effect()).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    Component height() {
        return Component.translatable(
                "screen.pathkindled.race_selection.height",
                String.format(Locale.ROOT, "%.2f", race.height)
                        .replace(
                                '.',
                                Component.translatable("screen.pathkindled.race_selection.decimal")
                                        .getString()
                                        .charAt(0)));
    }

    static RaceVisuals byIndex(int index) {
        return VALUES[index];
    }

    static int count() {
        return VALUES.length;
    }

    public static RaceVisuals of(Race race) {
        return VALUES[race.ordinal()];
    }
}
