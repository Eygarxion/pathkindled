package com.pathkindled.item;

import com.pathkindled.character.CharacterClass;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public enum Suits {
    ARMOR,
    WEAPON,
    SHIELD,
    ACCESSORY;

    public void describe(List<CharacterClass> classes, List<Component> tooltip) {
        MutableComponent names = Component.empty();
        for (CharacterClass one : classes) {
            if (one != classes.getFirst()) {
                names.append(" / ");
            }
            names.append(one.displayName().copy().withColor(one.accent()));
        }
        tooltip.add(Component.translatable("tooltip.pathkindled.suits." + name().toLowerCase(Locale.ROOT), names)
                .withColor(classes.getLast().accent()));
    }
}
