package com.pathkindled.skill;

import java.util.Optional;

public enum SkillType {
    ACTIVE("active"),
    ULTIMATE("ultimate"),
    PASSIVE("passive"),
    ATTRIBUTE("attribute"),
    UPGRADE("upgrade"),
    SPECIALIZATION("specialization");

    private final String id;

    SkillType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Optional<SkillType> byId(String id) {
        for (SkillType type : values()) {
            if (type.id.equals(id)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
