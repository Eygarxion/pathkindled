package com.pathkindled.item;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class Paragraph {
    private static final int WIDEST = 58;

    private Paragraph() {}

    public static Object[] arguments(List<String> numbers) {
        return numbers.stream()
                .map(number -> number.endsWith("%")
                        ? Component.translatable("format.pathkindled.percent", number.substring(0, number.length() - 1))
                        : number)
                .toArray();
    }

    public static List<Component> of(Component text) {
        return lines(text.getString()).stream()
                .<Component>map(line -> Component.literal(line).withStyle(ChatFormatting.GRAY))
                .toList();
    }

    public static List<String> lines(String text) {
        List<String> widest = broken(text, WIDEST);
        for (int width = text.length() / widest.size(); width < WIDEST; width++) {
            List<String> even = broken(text, width);
            if (even.size() == widest.size()) {
                return even;
            }
        }
        return widest;
    }

    private static List<String> broken(String text, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && line.length() + 1 + word.length() > width) {
                lines.add(line.toString());
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        lines.add(line.toString());
        return lines;
    }
}
