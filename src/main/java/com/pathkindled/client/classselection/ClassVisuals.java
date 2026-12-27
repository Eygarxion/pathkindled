package com.pathkindled.client.classselection;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterClass;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public enum ClassVisuals {
    WARRIOR(CharacterClass.WARRIOR),
    BARBARIAN(CharacterClass.BARBARIAN),
    ARCHER(CharacterClass.ARCHER),
    MAGE(CharacterClass.MAGE),
    ASSASSIN(CharacterClass.ASSASSIN),
    HEALER(CharacterClass.HEALER),
    SUMMONER(CharacterClass.SUMMONER);

    static final int ICON_SIZE = 32;

    private static final ClassVisuals[] VALUES = values();

    final CharacterClass characterClass;
    final int accent;
    final ResourceLocation icon;
    final Component description;

    ClassVisuals(CharacterClass characterClass) {
        this.characterClass = characterClass;
        this.accent = characterClass.accent();
        this.icon = ResourceLocation.fromNamespaceAndPath(
                Pathkindled.MOD_ID, "textures/gui/class_selection/icons/" + characterClass.id() + ".png");
        this.description = Component.translatable("class.pathkindled." + characterClass.id() + ".description");
    }

    public int accent() {
        return accent;
    }

    public ResourceLocation icon() {
        return icon;
    }

    public static ClassVisuals of(CharacterClass characterClass) {
        for (ClassVisuals visuals : VALUES) {
            if (visuals.characterClass == characterClass) {
                return visuals;
            }
        }
        throw new IllegalArgumentException("No visuals for " + characterClass);
    }

    static ClassVisuals byIndex(int index) {
        return VALUES[index];
    }

    static int count() {
        return VALUES.length;
    }
}
