package com.pathkindled.kit;

import com.pathkindled.Pathkindled;
import com.pathkindled.combat.Powers;
import com.pathkindled.skill.SkillFacts.Unit;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public enum Flavor {
    STEEL(false, 0xDCE4F0, 0x8FA6C8),
    EARTH(false, 0xD9A862, 0x7A5530),
    BLOOD(false, 0xF0484E, 0x7E1420),
    HUNT(false, 0xB7D66A, 0x4F7A34),
    FIRE(true, 0xFFB545, 0xE2431E),
    FROST(true, 0xD6F4FF, 0x58A8E8),
    STORM(true, 0xF4F0FF, 0x8C6CF6),
    WIND(true, 0xE4FFF2, 0x6CD0A8),
    HOLY(true, 0xFFF3B8, 0xF0B83C),
    DARK(true, 0xC08CFF, 0x4A2080),
    SPIRIT(true, 0xBDF7E4, 0x3CB4A4),
    BONE(true, 0xEDE6CC, 0x7FA05A);
    public final int core, edge;
    private final boolean magical;
    private final ResourceKey<DamageType> damageType;

    Flavor(boolean magical, int core, int edge) {
        this.magical = magical;
        this.core = core;
        this.edge = edge;
        this.damageType = ResourceKey.create(Registries.DAMAGE_TYPE, Pathkindled.id("ability_" + id()));
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Unit power() {
        return magical && this != WIND ? Unit.SPELL : Unit.ATTACK;
    }

    public ResourceKey<DamageType> damageType() {
        return damageType;
    }

    public DamageSource source(ServerLevel level, Player owner, Vec3 from) {
        return Powers.source(level, damageType, null, owner, magical ? from : null);
    }

    public static Flavor of(DamageSource source) {
        for (Flavor flavor : values()) {
            if (source.is(flavor.damageType)) {
                return flavor;
            }
        }
        return STORM;
    }
}
