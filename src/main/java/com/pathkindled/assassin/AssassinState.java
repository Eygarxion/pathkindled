package com.pathkindled.assassin;

import com.pathkindled.combat.SkillTimers;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class AssassinState extends SkillTimers {
    Vec3 stepOrigin;
    ResourceKey<Level> stepDimension;
    boolean coatingFresh;

    UUID cutsTarget;
    int cutsDone;
    public float cutsDamage;
    public float lotusDamage;
    int nextCutTick;
    int cutsStart;
    Vec3 cloudCenter;
    int cloudUntil;
    int nextCloudTick;
    float cloudDamage;
    int wavesDone = AssassinAbilities.LOTUS_WAVES;
    int nextWaveTick;
}
