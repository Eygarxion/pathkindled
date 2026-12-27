package com.pathkindled.skill;

import java.util.Optional;

// Ids are saved and used in data files, never change them.
public enum AbilitySlot {
    PRIMARY("primary"),
    SECONDARY("secondary"),
    ULTIMATE("ultimate");

    private static final AbilitySlot[] VALUES = values();
    private final String id;

    AbilitySlot(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Optional<AbilitySlot> byId(String id) {
        for (AbilitySlot slot : VALUES) {
            if (slot.id.equals(id)) {
                return Optional.of(slot);
            }
        }
        return Optional.empty();
    }

    public static Optional<AbilitySlot> byIndex(int index) {
        return index >= 0 && index < VALUES.length ? Optional.of(VALUES[index]) : Optional.empty();
    }
}
