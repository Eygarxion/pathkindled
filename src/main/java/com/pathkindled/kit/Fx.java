package com.pathkindled.kit;

import com.pathkindled.network.FxPayload;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public enum Fx {
    PIERCING_SHOT,
    PIERCING_HIT,
    HOLD_BREATH,
    BREATH_SPENT,
    DEADEYE_AIM,
    DEADEYE_HIT,
    TRAP_SET,
    TRAP_SNAP,
    HUNTERS_MARK,
    ARROW_RAIN_SHOT,
    ARROW_RAIN,
    GALE_ARROWS,
    WINDSTEP,
    TEMPEST,
    SHOULDER_BASH,
    SHOULDER_HIT,
    IRON_STANCE,
    LAST_BASTION,
    LUNGE,
    LUNGE_HIT,
    RIPOSTE,
    RIPOSTE_HIT,
    VERDICT_CUT,
    VERDICT_BLOW,
    SWEEPING_CLEAVE,
    EARTHSHAKER,
    EARTHSHAKER_LAND,
    ONSLAUGHT,
    ONSLAUGHT_WAVE,
    FRENZY_CLAW,
    FRENZY_HIT,
    PREDATORS_RUSH,
    RUSH_STEP,
    RUSH_STOP,
    RAMPAGE,
    BLOOD_CLEAVE,
    BLOOD_HIT,
    BLOOD_OATH,
    CRIMSON_HARVEST,
    HARVEST_HIT,
    SKULL_CRUSHER,
    SKULL_HIT,
    GROUND_RUPTURE,
    CATACLYSM,
    CATACLYSM_LAND,
    FIREBALL_FORM,
    FIREBALL_BURST,
    FLAME_WAVE,
    METEOR_CALL,
    METEOR_FALL,
    METEOR_IMPACT,
    SCORCHED_EARTH,
    FROST_LANCE_FORM,
    FROST_LANCE_BREAK,
    FROST_NOVA,
    FROST_HOLD,
    BLIZZARD,
    CHAIN_ARC,
    LIGHTNING_STEP,
    WRATH_CALL,
    WRATH_BOLT,
    SHADOW_STEP,
    SHADOW_ARRIVE,
    SMOKE_CAPSULE,
    SMOKE_CLOUD,
    HIDDEN,
    THOUSAND_CUTS,
    CUTS_LOST,
    CUT,
    KUNAI_READY,
    KUNAI_HIT,
    VENOM_COAT,
    PLAGUE_CLOUD,
    FAN_SPREAD,
    FAN_LOOSE,
    WALTZ_DASH,
    BLADE_WALTZ,
    WALTZ_HIT,
    LOTUS_BLOOM,
    LOTUS_DAGGER,
    LOTUS_HIT,
    BLADE_STRIKE,
    HEAL_SPARK,
    HEAL_BLOOM,
    RENEWAL,
    LIGHT_GATHERS,
    CIRCLE_OF_LIGHT,
    CIRCLE_TOUCH,
    MIRACLE_CALL,
    MIRACLE,
    MIRACLE_BLOOM,
    WARD_WEAVE,
    HOLY_WARD,
    SANCTUARY,
    ANGEL_CALLED,
    ANGEL_WINGS,
    ANGEL_LEAVES,
    ANGEL_FALLS,
    SMITE_CALL,
    SMITE,
    HAMMER_FORMS,
    HAMMER_STRIKE,
    JUDGMENT_CALL,
    JUDGMENT_RAY,
    JUDGMENT_HIT,
    WOLF_CALLED,
    WOLF_FORMS,
    HUNTING_HOWL,
    HUNTED_MARK,
    BEAR_CALLED,
    BEAR_RISES,
    CURSE_GATHERS,
    CURSE_BREAKS,
    ENFEEBLE,
    ENFEEBLED,
    ABYSS,
    ABYSS_PULL,
    GRAVE_CALLED,
    GRAVE_OPENS,
    BONE_SPIKES,
    BONE_BITE,
    ARMY_CALLED,
    HELPER_HITS,
    HELPER_GOES,
    VOLLEY_DRAW,
    CRESCENT_CUT,
    CRESCENT_HIT,
    AXE_THROW,
    AXE_HIT,
    AXE_RETURNS,
    RUSHING_FIST,
    FIST_FLIES,
    FIST_HIT,
    GREAT_SWEEP,
    SWEEP_HIT,
    EXECUTIONER,
    EXECUTIONER_HIT,
    GROUND_SLAM,
    IMPALE_THRUST,
    IMPALE_HIT,
    REAP,
    REAP_HIT,
    FAN_SHOT,
    FAR_SHOT,
    FAR_SHOT_HIT,
    RAPID_SHOT,
    BLASTING_SHOT,
    BLAST,
    ARCANE_GATHER,
    ARCANE_BURST,
    PAGE_STORM,
    PAGE_HIT,
    SOUL_DRAIN,
    MENDING_LIGHT,
    MENDED,
    PARRY,
    SPELL_BLUNTED,
    SWORD_GUARD,
    SWORD_TURNS,
    SWORD_READY,
    SWORD_ANSWER,
    SWORD_ANSWER_HIT,
    STAFF_CAST,
    ARCANE_HIT,
    BOOK_CAST,
    GLYPH_HIT,
    SKULL_CAST,
    WISP_HIT,
    HOLY_CAST,
    DAWN_HIT,
    ROLLING_ASSAULT,
    WHISTLING_ARROW,
    STATIC_CHARGE,
    SHOCKWAVE,
    RADIANT_STRIKE,
    ECHOING_CALL,
    SOUL_WISP,
    CURSE_LEAPS,
    RIBCAGE,
    RIB_BREAKS,
    BONE_WALL,
    ICE_BREAKS,
    BASTION_CALLED,
    VERDICT_SPOKEN,
    VERDICT_FADES,
    BANNER_PLANTED,
    RAGE_GATHERS,
    DEADEYE_DRAWN,
    RAIN_DRAWN,
    WIND_DRAWN,
    TEMPEST_BREAKS,
    FROST_GATHERS,
    DARK_GATHERS,
    SHADOW_VEIL,
    SCAMPER,
    MANA_SPARK,
    EARTHSHAKE,
    ROCK_TORN,
    ROCK_BREAKS,
    WRATH_WAKES,
    DEMONS_WRATH,
    FAIRY_DUST,
    DUSTED,
    SEARING,
    BLOOD_PRICE,
    ULTIMATE_FEEDS,
    ULTIMATE_GROWS,
    ULTIMATE_CHAIN,
    ULTIMATE_BURST,
    ULTIMATE_ECHO,
    NIGHT_GATHERS,
    NIGHT_STEP,
    MOONRISE,
    OATH_GUARD,
    OATH_JUDGEMENT,
    THUNDER_STRIKE,
    TITAN_FIST,
    TITAN_SLAM,
    JADE_SKIN,
    WYRM_SWEEP,
    WYRM_BREATH,
    WYRM_EMBERS,
    WORLD_SPLIT,
    FORGE_ERUPTION,
    MAGMA_MAIL,
    HEAVEN_THRUST,
    SKY_LANCE,
    SKY_FALLS,
    SOUL_HARVEST,
    SOUL_RETURNS,
    THORN_SONG,
    THORN_ROOTS,
    THORN_BURST,
    STAR_FALL,
    SWARM_RISES,
    SCARAB_BURSTS,
    SIEGE_SHOT,
    SIEGE_PULL,
    SIEGE_BLAST,
    WORLD_TURNS,
    VERDICT_OPENS,
    VERDICT_SEAL,
    KING_RISES,
    TRIBUTE_PAID,
    DAWN_RISES,
    GATE_STANDS,
    CROWN_FALLS,
    BELL_TOLLS,
    DECREE,
    ROOTS_GIVE,
    SLIPS_AWAY,
    NOT_YET,
    BRAND_ANSWERS;

    private static final double SEEN_FROM = 80.0;
    private static int author = -1;

    public static <T> T by(Entity who, Supplier<T> work) {
        // clients run much of this code too, the note belongs to the server thread
        if (who == null || who.level().isClientSide()) {
            return work.get();
        }
        int before = author;
        author = who.getId();
        try {
            return work.get();
        } finally {
            author = before;
        }
    }

    public static void by(Entity who, Runnable work) {
        by(who, () -> {
            work.run();
            return null;
        });
    }

    public static Fx of(String node) {
        for (Fx one : values()) {
            if (one.id().equals(node)) {
                return one;
            }
        }
        return null;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public void at(ServerLevel level, Vec3 at, float yaw, double size, int ticks, int amount) {
        send(level, new FxPayload(this, at, at, yaw, (float) size, ticks, amount, -1, -1, author));
    }

    public void at(ServerLevel level, Vec3 at, float yaw, double size, int ticks) {
        at(level, at, yaw, size, ticks, 0);
    }

    public void before(ServerLevel level, Vec3 at, Vec3 caller, float yaw, double size, int ticks, int amount) {
        send(level, new FxPayload(this, at, caller, yaw, (float) size, ticks, amount, -1, -1, author));
    }

    public void on(ServerLevel level, Entity entity, double size, int ticks, int amount) {
        send(
                level,
                new FxPayload(
                        this,
                        entity.position(),
                        entity.position(),
                        entity.getYRot(),
                        (float) size,
                        ticks,
                        amount,
                        entity.getId(),
                        -1,
                        author));
    }

    public void on(ServerLevel level, Entity entity, double size, int ticks) {
        on(level, entity, size, ticks, 0);
    }

    public void on(ServerLevel level, Entity entity, double size, int ticks, float yaw) {
        on(level, entity, size, ticks, yaw, 0);
    }

    public void on(ServerLevel level, Entity entity, double size, int ticks, float yaw, int amount) {
        send(
                level,
                new FxPayload(
                        this,
                        entity.position(),
                        entity.position(),
                        yaw,
                        (float) size,
                        ticks,
                        amount,
                        entity.getId(),
                        -1,
                        author));
    }

    public void line(ServerLevel level, Vec3 from, Vec3 to, double size, int ticks, int amount) {
        Vec3 way = to.subtract(from);
        send(
                level,
                new FxPayload(
                        this,
                        from,
                        to,
                        (float) Math.toDegrees(Math.atan2(-way.x, way.z)),
                        (float) size,
                        ticks,
                        amount,
                        -1,
                        -1,
                        author));
    }

    public void line(ServerLevel level, Vec3 from, Vec3 to, double size, int ticks) {
        line(level, from, to, size, ticks, 0);
    }

    public void from(ServerLevel level, Entity entity, Vec3 before, float yaw, double size, int ticks) {
        from(level, entity, before, yaw, size, ticks, 0);
    }

    public void from(ServerLevel level, Entity entity, Vec3 before, float yaw, double size, int ticks, int amount) {
        send(
                level,
                new FxPayload(
                        this, entity.position(), before, yaw, (float) size, ticks, amount, entity.getId(), -1, author));
    }

    public void between(ServerLevel level, Entity from, Entity to, double size, int ticks, int amount) {
        send(
                level,
                new FxPayload(
                        this,
                        from.position(),
                        to.position(),
                        from.getYRot(),
                        (float) size,
                        ticks,
                        amount,
                        from.getId(),
                        to.getId(),
                        author));
    }

    public void hunting(
            ServerLevel level, Entity on, Vec3 before, Vec3 goal, Entity target, double size, int ticks, int amount) {
        send(
                level,
                new FxPayload(
                        this,
                        goal,
                        before,
                        on.getYRot(),
                        (float) size,
                        ticks,
                        amount,
                        on.getId(),
                        target == null ? -1 : target.getId(),
                        author));
    }

    private static void send(ServerLevel level, FxPayload payload) {
        PacketDistributor.sendToPlayersNear(
                level, null, payload.at().x, payload.at().y, payload.at().z, SEEN_FROM, payload);
    }
}
