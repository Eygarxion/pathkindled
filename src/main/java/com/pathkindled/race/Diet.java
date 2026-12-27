package com.pathkindled.race;

import java.util.Locale;
import net.minecraft.network.chat.Component;

public enum Diet {
    OMNIVORE,
    CARNIVORE,
    HERBIVORE;

    public boolean eats(Foods.Kind kind) {
        return this == OMNIVORE
                || kind == Foods.Kind.ANY
                || kind == (this == CARNIVORE ? Foods.Kind.MEAT : Foods.Kind.PLANT);
    }

    public Component displayName() {
        return Component.translatable("diet.pathkindled." + name().toLowerCase(Locale.ROOT));
    }
}
