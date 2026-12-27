package com.pathkindled.client.fx;

import com.pathkindled.Pathkindled;
import com.pathkindled.kit.Fx;
import com.pathkindled.network.FxPayload;
import com.pathkindled.summon.Helper;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class FxSounds {
    private static final int REST = 2;
    // the game has 247 voices for everything
    private static final int MOST = 28;
    private static final int FADE = 8;

    private static final Map<Fx, Function<FxPayload, String>> NAMES = new EnumMap<>(Fx.class);
    private static final Map<Fx, ToDoubleFunction<FxPayload>> PITCHES = new EnumMap<>(Fx.class);
    private static final Map<Fx, ToIntFunction<FxPayload>> DELAYS = new EnumMap<>(Fx.class);
    private static final Map<Fx, Integer> LASTING = new EnumMap<>(Fx.class);

    private static final Map<String, Long> SOUNDED = new HashMap<>();
    private static final List<Playing> PLAYING = new ArrayList<>();
    private static final Set<ResourceLocation> KNOWN = new HashSet<>();

    static {
        String[] kinds = new String[Helper.Kind.values().length];
        for (Helper.Kind kind : Helper.Kind.values()) {
            kinds[kind.ordinal()] = kind.id();
        }
        NAMES.put(Fx.HUNTING_HOWL, what -> what.amount() == 1 ? "hunting_howl_answer" : "hunting_howl");
        NAMES.put(Fx.HELPER_HITS, what -> "helper_hits_" + kinds[Math.floorMod(what.amount(), kinds.length)]);
        NAMES.put(Fx.HELPER_GOES, what -> spirit(what.amount() & 15) ? "helper_goes_spirit" : "helper_goes_dead");
        NAMES.put(
                Fx.GRAVE_OPENS, what -> switch (Helper.Kind.values()[Math.floorMod(what.amount() & 15, kinds.length)]) {
                    case GHOUL -> "grave_opens_ghoul";
                    case GRAVE_GUARD -> "grave_opens_guard";
                    default -> "grave_opens_archer";
                });

        PITCHES.put(Fx.CHAIN_ARC, what -> 1.0 + 0.11 * what.amount());
        PITCHES.put(Fx.CUT, what -> 1.0 + 0.07 * what.amount());
        PITCHES.put(Fx.VERDICT_CUT, what -> 1.0 + 0.04 * what.amount());
        PITCHES.put(Fx.TEMPEST, what -> 1.0 + 0.035 * what.amount());
        PITCHES.put(Fx.IMPALE_THRUST, what -> 1.0 + 0.09 * what.amount());
        PITCHES.put(Fx.IMPALE_HIT, what -> 1.0 + 0.07 * what.amount());
        PITCHES.put(Fx.JUDGMENT_RAY, what -> 1.0 + 0.04 * what.amount());
        PITCHES.put(Fx.LOTUS_DAGGER, what -> 1.0 + 0.08 * what.amount());
        PITCHES.put(Fx.ONSLAUGHT_WAVE, what -> what.amount() % 2 == 0 ? 1.0 : 0.91);
        PITCHES.put(Fx.RUSH_STEP, what -> what.amount() % 2 == 0 ? 1.0 : 0.92);
        PITCHES.put(
                Fx.FRENZY_CLAW, what -> new double[] {1.0, 0.92, 1.07, 0.88, 0.78}[Math.clamp(what.amount(), 0, 4)]);
        PITCHES.put(Fx.FIST_FLIES, what -> what.amount() == 2 ? 0.88 : 1.0);
        PITCHES.put(Fx.FIST_HIT, what -> what.amount() == 2 ? 1.12 : 1.0);
        PITCHES.put(Fx.EXECUTIONER_HIT, what -> what.amount() == 1 ? 0.84 : 1.0);
        PITCHES.put(Fx.CATACLYSM_LAND, what -> 1.0 + 0.12 * what.amount());
        PITCHES.put(Fx.HAMMER_FORMS, what -> 14.0 / Math.max(7, what.amount()));

        DELAYS.put(Fx.CIRCLE_TOUCH, FxPayload::amount);
        DELAYS.put(Fx.WOLF_FORMS, what -> what.amount() >> 4);
        DELAYS.put(Fx.BEAR_RISES, what -> what.amount() >> 4);
        DELAYS.put(Fx.GRAVE_OPENS, what -> what.amount() >> 4);
        DELAYS.put(Fx.AXE_RETURNS, what -> Math.max(0, what.ticks() - 6));

        LASTING.put(Fx.ARROW_RAIN, 96);
        LASTING.put(Fx.SCORCHED_EARTH, 76);
        LASTING.put(Fx.BLIZZARD, 132);
        LASTING.put(Fx.PLAGUE_CLOUD, 80);
        LASTING.put(Fx.MIRACLE, 400);
        LASTING.put(Fx.SANCTUARY, 94);
        LASTING.put(Fx.JUDGMENT_CALL, 400);
        LASTING.put(Fx.ABYSS, 112);
        LASTING.put(Fx.MENDING_LIGHT, 400);
        LASTING.put(Fx.DEMONS_WRATH, 100);
    }

    private FxSounds() {}

    private static boolean spirit(int kind) {
        return kind == Helper.Kind.SPIRIT_WOLF.ordinal() || kind == Helper.Kind.SPIRIT_BEAR.ordinal();
    }

    static void begin(FxPayload what) {
        Minecraft minecraft = Minecraft.getInstance();
        String name = NAMES.containsKey(what.what())
                ? NAMES.get(what.what()).apply(what)
                : what.what().id();
        double pitch =
                PITCHES.containsKey(what.what()) ? PITCHES.get(what.what()).applyAsDouble(what) : 1.0;
        int delay = DELAYS.containsKey(what.what())
                ? Math.max(0, DELAYS.get(what.what()).applyAsInt(what))
                : 0;
        play(
                "fx." + name,
                pitch,
                delay,
                what.at(),
                what.entity() < 0 ? null : minecraft.level.getEntity(what.entity()),
                LASTING.containsKey(what.what()) ? what : null);
    }

    static void tick(FxPayload what, int age) {
        Integer full = LASTING.get(what.what());
        int trace = Ultimates.trace(what.what());
        if (trace > 0 && age == what.ticks() - trace) {
            end(what);
        } else if (full != null && age > 0 && age % full == 0 && what.ticks() - trace - age > 20) {
            begin(what);
        }
    }

    static void end(FxPayload what) {
        for (Playing sound : PLAYING) {
            if (sound.of == what) {
                sound.fade();
            }
        }
    }

    public static void motion(String name, Entity player) {
        play(
                "motion." + (name.endsWith("_two") ? name.substring(0, name.length() - 4) : name),
                1.0,
                0,
                player.position(),
                player,
                null);
    }

    public static void play(String name, Vec3 at, Entity on) {
        play(name, 1.0, 0, at, on, null);
    }

    private static void play(String name, double pitch, int delay, Vec3 at, Entity on, FxPayload of) {
        Minecraft minecraft = Minecraft.getInstance();
        ResourceLocation id = Pathkindled.id(name);
        if (minecraft.level == null
                || !KNOWN.contains(id) && minecraft.getSoundManager().getSoundEvent(id) == null) {
            return;
        }
        KNOWN.add(id);
        long now = minecraft.level.getGameTime();
        String key = name + "/" + Math.round(pitch * 50.0) + "/" + delay;
        Long last = SOUNDED.get(key);
        PLAYING.removeIf(sound -> sound.over(now));
        if (last != null && now - last >= 0 && now - last < REST || PLAYING.size() >= MOST) {
            return;
        }
        SOUNDED.put(key, now);
        Playing sound = new Playing(
                SoundEvent.createVariableRangeEvent(id),
                (float) pitch * (0.96F + minecraft.level.random.nextFloat() * 0.08F),
                at,
                on,
                of,
                now + delay);
        PLAYING.add(sound);
        if (delay > 0) {
            minecraft.getSoundManager().playDelayed(sound, delay);
        } else {
            minecraft.getSoundManager().play(sound);
        }
    }

    static void clear() {
        SOUNDED.clear();
        PLAYING.clear();
        KNOWN.clear();
    }

    private static final class Playing extends AbstractTickableSoundInstance {
        private final Entity on;
        private final FxPayload of;
        private final long due;
        private int fading;

        private Playing(SoundEvent event, float pitch, Vec3 at, Entity on, FxPayload of, long due) {
            super(event, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.volume = 1.0F;
            this.pitch = pitch;
            this.on = on;
            this.of = of;
            this.due = due;
            place(on == null ? at : on.position());
        }

        private void place(Vec3 at) {
            x = at.x;
            y = at.y;
            z = at.z;
        }

        private boolean over(long now) {
            return isStopped()
                    || now > due + 2
                            && !Minecraft.getInstance().getSoundManager().isActive(this);
        }

        private void fade() {
            fading = Math.max(fading, 1);
        }

        @Override
        public void tick() {
            if (on != null && !on.isRemoved()) {
                place(on.position());
            }
            if (fading > 0 && ++fading > FADE) {
                stop();
            }
            volume = Math.max(0.0F, 1.0F - fading / (float) FADE);
        }
    }
}
