package com.pathkindled.start;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

public enum Deed implements StringRepresentable {
    CHOSEN,
    POINT_SPENT,
    ABILITY_USED,
    WEAPON_ABILITY_USED,
    RACE_POWER_USED,
    FULL_SET_WORN,
    ACCESSORY_WORN,
    RELIC_WORN,
    MARK_ANSWERED,
    ULTIMATE_WEAPON_MADE;

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
