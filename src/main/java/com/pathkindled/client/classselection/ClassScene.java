package com.pathkindled.client.classselection;

import com.pathkindled.client.fx.Sculpt;
import com.pathkindled.client.fx.StagePainter;
import com.pathkindled.client.fx.StagePainter.Kind;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

abstract class ClassScene {
    record Cue(float tick, SoundEvent sound, float volume) {}

    static final float DOOR = 14.0F;
    static final int WHITE = 0xFFFFFF, GOLD = 0xFFDC82, DUST = 0xC8BFA8, STONE = 0x8E93A4;

    final float height;
    final int ghostColor;
    private final float shows, from;
    final Cue[] cues;
    private final Matrix4f place = new Matrix4f();

    ClassScene(float height, float from, float shows, int ghostColor, Cue... cues) {
        this.height = height;
        this.from = from;
        this.shows = shows;
        this.ghostColor = ghostColor;
        this.cues = cues;
    }

    static ClassScene of(ClassVisuals visuals) {
        return switch (visuals) {
            case WARRIOR -> new Warrior();
            case BARBARIAN -> new Barbarian();
            case ARCHER -> new Archer();
            case MAGE -> new Mage();
            case ASSASSIN -> new Assassin();
            case HEALER -> new Healer();
            case SUMMONER -> new Summoner();
        };
    }

    final float presence(float tick) {
        return Mth.clamp((tick - from) / shows, 0.0F, 1.0F);
    }

    int ghosts(float tick) {
        return 0;
    }

    boolean door(float tick) {
        return false;
    }

    void before(StagePainter paint, float tick) {}

    abstract void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain);

    final Vector3f at(Sculpt.Pose pose, String bone, float x, float y, float z) {
        return StagePainter.point(pose.place(bone, place), x, y, z);
    }

    static float share(float tick, float first, float last) {
        return Mth.clamp((tick - first) / (last - first), 0.0F, 1.0F);
    }

    static float glow(float tick, float a, float b, float c, float d) {
        return tick <= a || tick >= d
                ? 0.0F
                : tick < b ? (tick - a) / (b - a) : tick <= c ? 1.0F : (d - tick) / (d - c);
    }

    static float soft(float share) {
        return 1.0F - (1.0F - share) * (1.0F - share);
    }

    static float chance(int number, int salt) {
        int mixed = number * 0x9E3779B9 ^ salt * 0x85EBCA6B;
        mixed ^= mixed >>> 15;
        mixed *= 0x2C1B3CDB;
        mixed ^= mixed >>> 13;
        return (mixed & 0xFFFF) / 65535.0F;
    }

    static void puffs(
            StagePainter paint,
            float tick,
            float start,
            int count,
            float x,
            float z,
            float near,
            float far,
            float size,
            float life,
            int rgb,
            float alpha) {
        float age = tick - start;
        if (age <= 0.0F || age >= life) {
            return;
        }
        for (int i = 0; i < count; i++) {
            float own = age / (life * (0.7F + 0.3F * chance(i, 1)));
            if (own >= 1.0F) {
                continue;
            }
            float angle = Mth.TWO_PI * (i + 0.6F * chance(i, 2)) / count,
                    out = Mth.lerp(soft(own), near, far * (0.75F + 0.4F * chance(i, 3)));
            float wide = size * (0.6F + 0.7F * soft(own)) * (0.75F + 0.5F * chance(i, 4));
            paint.toward(
                    Kind.LIT,
                    "smoke",
                    own * 7.99F,
                    x + Mth.sin(angle) * out,
                    wide * 0.72F + own * 1.5F,
                    z - Mth.cos(angle) * out * 0.85F,
                    wide,
                    wide,
                    40.0F * chance(i, 5) - 20.0F,
                    rgb,
                    alpha * Math.min(1.0F, 3.0F * (1.0F - own)));
        }
    }

    static void pieces(
            StagePainter paint,
            Kind kind,
            String picture,
            int frames,
            float tick,
            float start,
            int count,
            float x,
            float y,
            float z,
            float speed,
            float rise,
            float size,
            float life,
            int rgb,
            float alpha) {
        float age = tick - start;
        if (age <= 0.0F || age >= life) {
            return;
        }
        for (int i = 0; i < count; i++) {
            float angle = Mth.TWO_PI * (i + chance(i, 6)) / count,
                    fast = speed * (0.45F + 0.75F * chance(i, 7)),
                    up = rise * (0.5F + 0.7F * chance(i, 8));
            float landed = (up + Mth.sqrt(up * up + 0.72F * Math.max(0.0F, y))) / 0.36F, own = Math.min(age, landed);
            float high = Math.max(0.35F, y + up * own - 0.18F * own * own);
            paint.toward(
                    kind,
                    picture,
                    (i + own * 0.6F) % frames,
                    x + Mth.sin(angle) * fast * own,
                    high,
                    z - Mth.cos(angle) * fast * own * 0.8F,
                    size,
                    size,
                    (chance(i, 9) - 0.5F) * 50.0F * own,
                    rgb,
                    alpha * Math.min(1.0F, 4.0F * (1.0F - age / life)));
        }
    }

    static void rising(
            StagePainter paint,
            String picture,
            int frames,
            float tick,
            int count,
            float x,
            float y,
            float z,
            float wide,
            float high,
            float life,
            float size,
            int rgb,
            float alpha) {
        if (alpha <= 0.02F) {
            return;
        }
        for (int i = 0; i < count; i++) {
            float round = tick / life + (float) i / count;
            int lap = Mth.floor(round);
            float own = round - lap,
                    angle = Mth.TWO_PI * chance(i + 31 * lap, 10),
                    out = wide * Mth.sqrt(chance(i + 31 * lap, 11));
            float sway = Mth.sin(own * 5.0F + i) * wide * 0.12F;
            paint.toward(
                    Kind.BRIGHT,
                    picture,
                    own * (frames - 0.01F),
                    x + Mth.sin(angle) * out + sway,
                    y + high * own,
                    z - Mth.cos(angle) * out,
                    size,
                    size,
                    0.0F,
                    rgb,
                    alpha * Mth.sin(own * Mth.PI));
        }
    }

    static void falling(
            StagePainter paint,
            Kind kind,
            String picture,
            int frames,
            float tick,
            int count,
            float wide,
            float high,
            float life,
            float size,
            int rgb,
            float alpha) {
        if (alpha <= 0.02F) {
            return;
        }
        for (int i = 0; i < count; i++) {
            float round = tick / life + (i + 0.37F) / count;
            int lap = Mth.floor(round);
            float own = round - lap,
                    side = (chance(i + 17 * lap, 12) - 0.5F) * 2.0F,
                    deep = (chance(i + 17 * lap, 13) - 0.5F) * 2.0F;
            float x = side * wide + Mth.sin(own * 9.0F + i * 2.0F) * 3.0F - own * 7.0F;
            paint.toward(
                    kind,
                    picture,
                    (own * life * 0.22F + i) % frames,
                    x,
                    0.4F + high * (1.0F - own),
                    deep * wide * 0.6F,
                    size,
                    size,
                    30.0F * Mth.sin(own * 7.0F + i),
                    rgb,
                    alpha * Math.min(1.0F, 7.0F * own) * Math.min(1.0F, 7.0F * (1.0F - own)));
        }
    }

    static void wave(
            StagePainter paint,
            Kind kind,
            String picture,
            float tick,
            float start,
            float life,
            float x,
            float z,
            float near,
            float far,
            int rgb,
            float alpha) {
        float own = (tick - start) / life;
        if (own > 0.0F && own < 1.0F) {
            paint.ground(
                    kind, picture, 0, x, 0.12F, z, Mth.lerp(soft(own), near, far), 0.0F, rgb, alpha * (1.0F - own));
        }
    }

    static void gleam(StagePainter paint, float tick, float start, float life, Vector3f where, float size, int rgb) {
        float own = (tick - start) / life;
        if (own > 0.0F && own < 1.0F) {
            float open = Mth.sin(own * Mth.PI);
            paint.toward(Kind.BRIGHT, "spark", 0, where, size * open, 45.0F * own, WHITE, open);
            paint.toward(Kind.BRIGHT, "glow", 0, where, size * 1.5F * open, 0.0F, rgb, 0.55F * open);
        }
    }

    private static final class Warrior extends ClassScene {
        private static final int STEEL = 0xBFD4FF;

        private Warrior() {
            super(
                    35.31F,
                    0.0F,
                    3.0F,
                    STEEL,
                    new Cue(9.0F, SoundEvents.PLAYER_BIG_FALL, 0.4F),
                    new Cue(47.0F, SoundEvents.SHIELD_BLOCK, 0.35F));
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 110.0F) {
                float falls = glow(tick, 0.0F, 3.0F, 8.0F, 13.0F);
                for (int i = 0; i < 5 && falls > 0.0F; i++) {
                    float x = -4.0F + 2.6F * i - 5.0F * (1.0F - share(tick, 0.0F, 9.0F));
                    float low = Math.max(4.0F + 5.0F * chance(i, 20), 58.0F * (1.0F - share(tick, 0.0F, 9.0F)) + 18.0F);
                    paint.column(
                            Kind.BRIGHT,
                            "ray",
                            x,
                            low,
                            low + 26.0F + 14.0F * chance(i, 21),
                            5.0F,
                            0.32F,
                            STEEL,
                            0.4F * falls);
                }
                paint.ground(
                        Kind.LIT,
                        "cracks",
                        0,
                        0.4F,
                        0.08F,
                        -1.0F,
                        14.0F * soft(share(tick, 9.0F, 12.0F)),
                        20.0F,
                        WHITE,
                        0.75F * glow(tick, 9.0F, 9.5F, 62.0F, 100.0F));
                wave(paint, Kind.LIT, "shock", tick, 9.0F, 11.0F, 0.0F, 0.0F, 5.0F, 27.0F, DUST, 0.8F);
                puffs(paint, tick, 9.0F, 11, 0.0F, 0.0F, 6.0F, 20.0F, 3.6F, 20.0F, DUST, 0.75F);
                pieces(
                        paint,
                        Kind.LIT,
                        "splinter",
                        4,
                        tick,
                        9.0F,
                        9,
                        0.0F,
                        0.5F,
                        -1.0F,
                        0.95F,
                        2.0F,
                        1.1F,
                        46.0F,
                        STONE,
                        1.0F);
                Vector3f rim = at(pose, "shield", -8.8F, 17.5F, -2.0F);
                pieces(
                        paint,
                        Kind.BRIGHT,
                        "ember",
                        4,
                        tick,
                        47.0F,
                        10,
                        rim.x,
                        rim.y,
                        rim.z,
                        0.9F,
                        1.3F,
                        0.55F,
                        18.0F,
                        GOLD,
                        1.0F);
                float rings = share(tick, 47.0F, 55.0F);
                if (rings > 0.0F && rings < 1.0F) {
                    paint.toward(
                            Kind.BRIGHT,
                            "thinring",
                            0,
                            rim,
                            2.0F + 11.0F * soft(rings),
                            0.0F,
                            GOLD,
                            0.8F * (1.0F - rings));
                }
                gleam(paint, tick, 46.6F, 7.0F, rim, 5.0F, GOLD);
            }
            float salute = waited % 200.0F;
            if (salute > 94.0F && salute < 118.0F) {
                float up = share(salute, 95.0F, 112.0F);
                gleam(paint, salute, 95.0F, 20.0F, at(pose, "heldR", 6.15F, 11.9F, -5.0F - 16.5F * up), 2.6F, STEEL);
            }
        }
    }

    private static final class Barbarian extends ClassScene {
        private static final int EMBER = 0xFF9A48;

        private Barbarian() {
            super(
                    32.77F,
                    0.0F,
                    4.0F,
                    EMBER,
                    new Cue(17.0F, SoundEvents.PLAYER_ATTACK_STRONG, 0.35F),
                    new Cue(19.5F, SoundEvents.PLAYER_BIG_FALL, 0.4F));
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 130.0F) {
                puffs(paint, tick, 4.0F, 5, 17.0F, 9.0F, 1.0F, 6.0F, 2.4F, 14.0F, DUST, 0.6F);
                puffs(paint, tick, 9.5F, 7, 12.0F, 4.0F, 1.0F, 8.0F, 2.8F, 15.0F, DUST, 0.65F);
                float x = -17.5F, z = -14.0F;
                paint.ground(
                        Kind.LIT,
                        "cracks",
                        0,
                        x,
                        0.08F,
                        z + 1.5F,
                        10.5F * soft(share(tick, 19.2F, 23.0F)),
                        70.0F,
                        WHITE,
                        0.9F * glow(tick, 19.2F, 20.0F, 74.0F, 118.0F));
                wave(paint, Kind.LIT, "shock", tick, 19.2F, 12.0F, x + 4.0F, z + 3.0F, 4.0F, 21.0F, DUST, 0.8F);
                puffs(paint, tick, 19.2F, 9, x, z, 3.0F, 14.0F, 3.6F, 22.0F, DUST, 0.75F);
                pieces(
                        paint,
                        Kind.LIT,
                        "splinter",
                        4,
                        tick,
                        19.2F,
                        12,
                        x,
                        0.5F,
                        z,
                        0.7F,
                        2.5F,
                        1.25F,
                        60.0F,
                        STONE,
                        1.0F);
                pieces(
                        paint,
                        Kind.BRIGHT,
                        "ember",
                        4,
                        tick,
                        19.2F,
                        12,
                        x,
                        1.0F,
                        z,
                        0.75F,
                        2.2F,
                        0.6F,
                        26.0F,
                        EMBER,
                        1.0F);
                pieces(
                        paint,
                        Kind.LIT,
                        "splinter",
                        4,
                        tick,
                        34.0F,
                        7,
                        x,
                        1.0F,
                        z,
                        0.6F,
                        1.9F,
                        1.0F,
                        40.0F,
                        STONE,
                        1.0F);
                puffs(paint, tick, 34.0F, 5, x, z, 1.0F, 6.0F, 2.4F, 14.0F, DUST, 0.6F);
                Vector3f mouth = at(pose, "head", 0.0F, 25.2F, -5.6F);
                for (int i = 0; i < 3; i++) {
                    float own = share(tick, 45.0F + 3.2F * i, 55.0F + 3.2F * i);
                    if (own > 0.0F && own < 1.0F) {
                        paint.toward(
                                Kind.BRIGHT,
                                "thinring",
                                0,
                                mouth,
                                2.5F + 15.0F * soft(own),
                                0.0F,
                                0xFFC890,
                                0.42F * (1.0F - own));
                    }
                }
            }
            float round = waited % 200.0F;
            if (waited > 0.0F && round > 97.0F && round < 134.0F) {
                Vector3f breast = at(pose, "chest", -1.0F, 20.0F, -5.0F);
                for (float beat : new float[] {97.0F, 106.0F}) {
                    float own = share(round, beat, beat + 7.0F);
                    if (own > 0.0F && own < 1.0F) {
                        paint.toward(
                                Kind.LIT,
                                "dust",
                                own * 5.9F,
                                breast.x + 2.0F,
                                breast.y + own,
                                breast.z - 1.0F,
                                1.6F + 2.0F * own,
                                1.6F + 2.0F * own,
                                0.0F,
                                DUST,
                                0.6F * (1.0F - own));
                    }
                }
                float own = share(round, 110.0F, 132.0F);
                if (own > 0.0F && own < 1.0F) {
                    Vector3f mouth = at(pose, "head", 0.0F, 25.0F, -6.0F - 5.0F * own);
                    paint.toward(
                            Kind.LIT,
                            "smoke",
                            own * 7.9F,
                            mouth.x,
                            mouth.y + 2.5F * own,
                            mouth.z,
                            1.4F + 2.6F * own,
                            1.4F + 2.6F * own,
                            0.0F,
                            0xE8ECF4,
                            0.4F * (1.0F - own));
                }
            }
        }
    }

    private static final class Archer extends ClassScene {
        private static final int LEAF = 0x8CF0B4;

        private Archer() {
            super(33.17F, 0.0F, 3.0F, LEAF, new Cue(13.5F, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.4F));
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 80.0F) {
                puffs(paint, tick, 14.0F, 8, 0.0F, 0.0F, 4.0F, 14.0F, 2.8F, 17.0F, DUST, 0.6F);
                wave(paint, Kind.LIT, "ring", tick, 14.0F, 10.0F, 0.0F, 0.0F, 4.0F, 20.0F, 0xD8F0D0, 0.55F);
                for (int i = 0; i < 18; i++) {
                    float behind = 1.5F + 6.0F * chance(i, 22), then = tick - behind, x, y, z;
                    float settle = share(tick, 15.0F, 44.0F + 22.0F * chance(i, 23));
                    float fly = share(then, 0.0F, 14.0F);
                    float angle = Mth.TWO_PI * chance(i, 24) + 0.16F * tick * (1.0F - 0.6F * settle),
                            wide = 7.0F + 9.0F * chance(i, 25) + 5.0F * settle;
                    float around = soft(share(tick, 12.0F, 20.0F));
                    x = Mth.lerp(around, 33.0F * (1.0F - fly) + 5.0F * (chance(i, 26) - 0.5F), Mth.sin(angle) * wide);
                    z = Mth.lerp(
                            around,
                            12.0F * (1.0F - fly) + 5.0F * (chance(i, 27) - 0.5F),
                            -Mth.cos(angle) * wide * 0.8F);
                    float rise = 3.0F + 19.0F * chance(i, 28);
                    y = Mth.lerp(
                            around,
                            27.0F * (1.0F - fly * fly) + 14.0F + 8.0F * (chance(i, 29) - 0.5F),
                            rise * Mth.sin(Mth.PI * Math.min(1.0F, 0.18F + settle * 0.82F)));
                    float shown = Math.min(share(then, 0.0F, 3.0F), 5.0F * (1.0F - settle));
                    paint.toward(
                            Kind.LIT,
                            "leaf",
                            (tick * 0.35F + i) % 6.0F,
                            x,
                            Math.max(0.4F, y),
                            z,
                            1.05F,
                            1.05F,
                            40.0F * Mth.sin(tick * 0.2F + i),
                            WHITE,
                            Mth.clamp(shown, 0.0F, 1.0F));
                }
                float drawn = glow(tick, 43.0F, 53.0F, 57.0F, 61.0F);
                if (drawn > 0.0F) {
                    Vector3f point = at(pose, "arrow", 0.0F, 12.0F, -15.6F);
                    paint.toward(Kind.BRIGHT, "glow", 0, point, 3.4F * drawn, 0.0F, LEAF, 0.8F * drawn);
                    for (int i = 0; i < 6; i++) {
                        float own = (tick / 9.0F + i / 6.0F) % 1.0F,
                                angle = Mth.TWO_PI * chance(i + 7 * Mth.floor(tick / 9.0F + i / 6.0F), 30),
                                out = 7.0F * (1.0F - own);
                        paint.toward(
                                Kind.BRIGHT,
                                "mote",
                                1,
                                point.x + Mth.sin(angle) * out,
                                point.y + Mth.cos(angle) * out,
                                point.z + 1.0F,
                                0.6F,
                                0.6F,
                                0.0F,
                                LEAF,
                                drawn * own);
                    }
                    gleam(paint, tick, 52.0F, 6.0F, point, 4.0F, LEAF);
                }
            }
            falling(
                    paint,
                    Kind.LIT,
                    "leaf",
                    6,
                    Math.max(0.0F, plain ? tick : waited),
                    3,
                    15.0F,
                    38.0F,
                    118.0F,
                    1.0F,
                    WHITE,
                    plain ? 0.0F : share(waited, 0.0F, 30.0F));
        }
    }

    private static final class Mage extends ClassScene {
        private static final int BLUE = 0x6CD8FF, DEEP = 0x0A1E5C;
        private static final float MIDDLE = 21.0F, WIDE = 14.5F, HIGH = 21.5F;

        private Mage() {
            super(42.05F, 6.0F, 1.5F, BLUE, new Cue(57.5F, SoundEvents.ENCHANTMENT_TABLE_USE, 0.35F));
        }

        private static float open(float tick) {
            float in = share(tick, 0.0F, 7.0F), out = share(tick, 30.0F, 42.0F);
            return soft(in) * (1.0F - out * out);
        }

        @Override
        boolean door(float tick) {
            return tick < 27.0F;
        }

        @Override
        void before(StagePainter paint, float tick) {
            float open = open(tick);
            if (open > 0.02F) {
                float high = HIGH * (0.35F + 0.65F * open);
                for (int layer = 0; layer < 2; layer++) {
                    paint.door(
                            Kind.BRIGHT,
                            "shade",
                            0,
                            0.0F,
                            MIDDLE,
                            DOOR + 0.3F,
                            WIDE * open,
                            high,
                            3.0F * tick,
                            DEEP,
                            0.9F);
                }
            }
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            float open = plain ? 0.0F : open(tick);
            if (open > 0.02F) {
                float high = HIGH * (0.35F + 0.65F * open);
                paint.door(
                        Kind.BRIGHT,
                        "arcane",
                        0,
                        0.0F,
                        MIDDLE,
                        DOOR - 0.15F,
                        0.8F * WIDE * open,
                        0.8F * high,
                        4.0F * tick,
                        BLUE,
                        0.5F * open);
                paint.door(
                        Kind.BRIGHT,
                        "ring",
                        0,
                        0.0F,
                        MIDDLE,
                        DOOR - 0.3F,
                        WIDE * open,
                        high,
                        -7.0F * tick,
                        BLUE,
                        0.95F * open);
                paint.door(
                        Kind.BRIGHT,
                        "ring",
                        0,
                        0.0F,
                        MIDDLE,
                        DOOR - 0.45F,
                        0.92F * WIDE * open,
                        0.92F * high,
                        11.0F * tick,
                        WHITE,
                        0.4F * open);
                for (int i = 0; i < 12; i++) {
                    float own = (tick / 16.0F + i / 12.0F) % 1.0F, angle = Mth.TWO_PI * (i / 12.0F + tick / 90.0F);
                    paint.toward(
                            Kind.BRIGHT,
                            "mote",
                            1 + i % 2,
                            Mth.sin(angle) * (0.95F * WIDE * open + 4.0F * own),
                            MIDDLE + Mth.cos(angle) * (0.95F * high + 4.0F * own),
                            DOOR - 1.0F - 9.0F * own,
                            0.7F,
                            0.7F,
                            0.0F,
                            BLUE,
                            open * (1.0F - own));
                }
            }
            if (!plain && tick < 130.0F) {
                wave(paint, Kind.BRIGHT, "thinring", tick, 14.0F, 9.0F, 9.8F, 7.6F, 0.8F, 6.0F, BLUE, 0.8F);
                wave(paint, Kind.BRIGHT, "thinring", tick, 32.0F, 9.0F, 9.8F, -3.6F, 0.8F, 6.0F, BLUE, 0.8F);
                float runes = glow(tick, 58.0F, 62.0F, 84.0F, 118.0F);
                paint.ground(
                        Kind.BRIGHT,
                        "arcane",
                        0,
                        1.0F,
                        0.1F,
                        0.0F,
                        6.0F + 11.0F * soft(share(tick, 58.0F, 68.0F)),
                        1.6F * tick,
                        BLUE,
                        0.75F * runes);
                wave(paint, Kind.BRIGHT, "ring", tick, 58.0F, 13.0F, 10.4F, -3.4F, 2.0F, 27.0F, BLUE, 0.85F);
                rising(
                        paint,
                        "mote",
                        4,
                        tick,
                        9,
                        1.0F,
                        0.5F,
                        0.0F,
                        15.0F,
                        20.0F,
                        26.0F,
                        0.6F,
                        BLUE,
                        0.9F * glow(tick, 60.0F, 66.0F, 84.0F, 112.0F));
                gleam(paint, tick, 57.5F, 9.0F, at(pose, "heldR", 6.15F, 11.9F, -16.6F), 7.0F, BLUE);
            }
            float lit = plain ? 1.0F : share(tick, 60.0F, 68.0F);
            if (lit > 0.0F) {
                Vector3f orb = at(pose, "orb", 0.0F, 40.0F, -16.0F);
                float beat = 1.0F + 0.12F * Mth.sin(tick * 0.16F);
                paint.toward(Kind.BRIGHT, "glow", 0, orb, 6.0F * beat * lit, 0.0F, BLUE, 0.6F * lit);
                paint.toward(
                        Kind.BRIGHT,
                        "glow",
                        0,
                        at(pose, "heldR", 6.15F, 11.9F, -16.6F),
                        4.6F * (2.0F - beat),
                        0.0F,
                        BLUE,
                        0.38F * lit);
                rising(
                        paint,
                        "mote",
                        4,
                        tick,
                        3,
                        orb.x,
                        orb.y - 1.0F,
                        orb.z,
                        2.6F,
                        7.0F,
                        34.0F,
                        0.42F,
                        BLUE,
                        0.8F * lit);
            }
        }
    }

    private static final class Assassin extends ClassScene {
        private static final int VIOLET = 0xB47CFF, SMOKE = 0x3A2C54;

        private Assassin() {
            super(33.14F, 0.0F, 3.0F, 0x8A4CE8, new Cue(13.0F, SoundEvents.PLAYER_ATTACK_SWEEP, 0.35F));
        }

        @Override
        int ghosts(float tick) {
            return tick < 20.0F ? 3 : tick < 23.0F ? 1 : 0;
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 80.0F) {
                puffs(paint, tick, -1.0F, 8, 29.0F, 5.0F, 1.0F, 8.0F, 4.6F, 17.0F, SMOKE, 0.9F);
                puffs(paint, tick, 5.0F, 5, 18.0F, 2.0F, 1.0F, 6.0F, 3.0F, 15.0F, SMOKE, 0.75F);
                float from = share(tick, 9.0F, 17.0F), turn = -92.0F - 250.0F * from;
                float cut = glow(tick, 9.0F, 11.0F, 17.0F, 22.0F);
                if (cut > 0.0F) {
                    Vector3f middle = at(pose, "chest", 0.0F, 17.0F, 0.0F);
                    paint.arc(
                            "slash_violet",
                            middle.x,
                            middle.y - 1.0F,
                            middle.z,
                            12.5F,
                            19.0F,
                            turn + 90.0F + 150.0F,
                            turn + 90.0F,
                            2.0F,
                            WHITE,
                            0.95F * cut);
                    paint.arc(
                            "slash_violet",
                            middle.x,
                            middle.y + 1.5F,
                            middle.z,
                            12.5F,
                            19.0F,
                            turn - 90.0F + 150.0F,
                            turn - 90.0F,
                            -2.0F,
                            WHITE,
                            0.95F * cut);
                }
                puffs(paint, tick, 18.0F, 11, 0.0F, 0.0F, 5.0F, 19.0F, 4.0F, 28.0F, SMOKE, 0.85F);
                wave(paint, Kind.BRIGHT, "thinring", tick, 18.0F, 10.0F, 0.0F, 0.0F, 6.0F, 23.0F, VIOLET, 0.6F);
                for (int side = -1; side <= 1; side += 2) {
                    gleam(paint, tick, 34.0F, 9.0F, at(pose, "head", side * 1.9F, 28.3F, -4.8F), 2.2F, VIOLET);
                }
            }
            float stays = plain ? 0.0F : share(tick, 40.0F, 60.0F);
            for (int i = 0; i < 4 && stays > 0.0F; i++) {
                float own = (tick / 74.0F + i / 4.0F) % 1.0F,
                        angle = Mth.TWO_PI * chance(i + 5 * Mth.floor(tick / 74.0F + i / 4.0F), 31);
                paint.toward(
                        Kind.LIT,
                        "smoke",
                        1.0F + own * 6.9F,
                        Mth.sin(angle) * (6.0F + 5.0F * own),
                        1.6F + 3.0F * own,
                        -Mth.cos(angle) * 6.0F,
                        2.8F + 1.6F * own,
                        2.8F + 1.6F * own,
                        0.0F,
                        SMOKE,
                        0.42F * stays * Mth.sin(own * Mth.PI));
            }
            float round = waited % 200.0F;
            if (waited > 0.0F) {
                gleam(paint, round, 103.0F, 8.0F, at(pose, "heldR", 6.15F, 11.9F, -9.0F), 3.0F, VIOLET);
            }
        }
    }

    private static final class Healer extends ClassScene {
        private static final int SUN = 0xFFE9A8, TEAL = 0x8CF4E4;

        private Healer() {
            super(
                    37.96F,
                    1.0F,
                    13.0F,
                    SUN,
                    new Cue(40.0F, SoundEvents.AMETHYST_BLOCK_CHIME, 0.35F),
                    new Cue(62.0F, SoundEvents.AMETHYST_BLOCK_CHIME, 0.3F));
        }

        @Override
        void before(StagePainter paint, float tick) {
            float shaft = glow(tick, 0.0F, 9.0F, 40.0F, 66.0F);
            if (shaft > 0.0F) {
                for (int i = 0; i < 4; i++) {
                    paint.column(
                            Kind.BRIGHT,
                            "white",
                            0.0F,
                            0.0F,
                            96.0F,
                            2.0F - 0.2F * i,
                            (14.0F - 3.0F * i) * (0.5F + 0.5F * shaft),
                            SUN,
                            0.07F * shaft);
                }
                for (int i = 0; i < 6; i++) {
                    paint.column(
                            Kind.BRIGHT,
                            "white",
                            -11.0F + 4.4F * i,
                            0.0F,
                            96.0F,
                            1.0F,
                            0.22F + 0.2F * chance(i, 36),
                            SUN,
                            0.3F * shaft * (0.55F + 0.45F * Mth.sin(tick * 0.17F + i * 2.0F)));
                }
            }
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 150.0F) {
                float seal = glow(tick, 18.0F, 34.0F, 86.0F, 124.0F);
                paint.ground(
                        Kind.BRIGHT,
                        "holy",
                        0,
                        0.0F,
                        0.1F,
                        0.0F,
                        15.0F * (0.7F + 0.3F * soft(share(tick, 18.0F, 36.0F))),
                        0.8F * tick,
                        SUN,
                        0.62F * seal);
                falling(
                        paint,
                        Kind.BRIGHT,
                        "feather",
                        4,
                        tick,
                        9,
                        13.0F,
                        52.0F,
                        62.0F,
                        1.5F,
                        0xFFF6DC,
                        0.95F * glow(tick, 6.0F, 16.0F, 60.0F, 92.0F));
                wave(paint, Kind.BRIGHT, "thinring", tick, 40.0F, 13.0F, -2.4F, -2.6F, 1.0F, 17.0F, SUN, 0.9F);
                wave(paint, Kind.BRIGHT, "ring", tick, 62.0F, 16.0F, 0.0F, 0.0F, 4.0F, 28.0F, SUN, 0.8F);
                rising(
                        paint,
                        "mote",
                        4,
                        tick,
                        12,
                        0.0F,
                        0.5F,
                        0.0F,
                        16.0F,
                        26.0F,
                        30.0F,
                        0.65F,
                        SUN,
                        0.9F * glow(tick, 60.0F, 66.0F, 86.0F, 116.0F));
            }
            float lit = plain ? 1.0F : share(tick, 54.0F, 64.0F);
            if (lit > 0.0F) {
                Vector3f orb = at(pose, "orb", 0.0F, 40.0F, -16.0F);
                float round = waited % 240.0F,
                        grown = waited > 0.0F ? glow(round, 150.0F, 168.0F, 186.0F, 214.0F) : 0.0F;
                paint.toward(
                        Kind.BRIGHT,
                        "glow",
                        0,
                        orb,
                        (6.2F + 3.0F * grown + 0.6F * Mth.sin(tick * 0.13F)) * lit,
                        0.0F,
                        SUN,
                        0.62F * lit);
                rising(paint, "cross", 4, tick, 3, orb.x, orb.y, orb.z, 3.0F, 8.0F, 40.0F, 0.6F, TEAL, 0.75F * lit);
                if (waited > 0.0F) {
                    wave(paint, Kind.BRIGHT, "thinring", round, 166.0F, 20.0F, 0.0F, 0.0F, 5.0F, 21.0F, SUN, 0.65F);
                    rising(paint, "mote", 4, tick, 7, 0.0F, 0.5F, 0.0F, 14.0F, 22.0F, 34.0F, 0.55F, SUN, 0.8F * grown);
                }
            }
            falling(
                    paint,
                    Kind.BRIGHT,
                    "petal",
                    6,
                    Math.max(0.0F, waited),
                    3,
                    14.0F,
                    38.0F,
                    130.0F,
                    0.95F,
                    0xFFF0D0,
                    plain ? 0.0F : 0.85F * share(waited, 0.0F, 30.0F));
        }
    }

    private static final class Summoner extends ClassScene {
        private static final int VIOLET = 0xC07CFF, MIST = 0x33244C;

        private Summoner() {
            super(
                    33.69F,
                    3.0F,
                    12.0F,
                    VIOLET,
                    new Cue(20.0F, SoundEvents.SOUL_ESCAPE.value(), 0.5F),
                    new Cue(66.0F, SoundEvents.FIRECHARGE_USE, 0.16F));
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 150.0F) {
                float rite = glow(tick, 0.0F, 12.0F, 70.0F, 112.0F);
                paint.ground(
                        Kind.BRIGHT,
                        "rite",
                        0,
                        0.0F,
                        0.1F,
                        0.0F,
                        17.0F * soft(share(tick, 0.0F, 14.0F)),
                        -1.5F * tick,
                        0xA858FF,
                        0.85F * rite);
                paint.ground(
                        Kind.BRIGHT,
                        "thinring",
                        0,
                        0.0F,
                        0.12F,
                        0.0F,
                        12.0F * soft(share(tick, 3.0F, 18.0F)),
                        0.0F,
                        VIOLET,
                        0.55F * rite);
                float mist = glow(tick, 0.0F, 7.0F, 26.0F, 46.0F);
                for (int i = 0; i < 16 && mist > 0.0F; i++) {
                    float angle = Mth.TWO_PI * i / 16.0F + tick * 0.11F * (1.0F + 0.4F * chance(i, 32)),
                            wide =
                                    Mth.lerp(soft(share(tick, 0.0F, 26.0F)), 20.0F, 7.0F)
                                            + 4.0F * chance(i, 33)
                                            + 0.35F * Math.max(0.0F, tick - 28.0F);
                    float high = 1.5F + share(tick, 6.0F, 34.0F) * 20.0F * chance(i, 34),
                            size = 3.4F + 2.6F * chance(i, 35);
                    paint.toward(
                            Kind.LIT,
                            "smoke",
                            (tick * 0.12F + i) % 5.0F,
                            Mth.sin(angle) * wide,
                            high,
                            -Mth.cos(angle) * wide * 0.8F,
                            size,
                            size,
                            0.0F,
                            MIST,
                            0.72F * mist);
                }
                float souls = glow(tick, 12.0F, 24.0F, 58.0F, 78.0F);
                for (int i = 0; i < 6 && souls > 0.0F; i++) {
                    float own = (tick / 30.0F + i / 6.0F) % 1.0F, angle = Mth.TWO_PI * (i / 6.0F + own * 0.35F);
                    paint.toward(
                            Kind.BRIGHT,
                            "wisp",
                            (tick * 0.5F + i) % 8.0F,
                            Mth.sin(angle) * 13.0F,
                            2.0F + 26.0F * own,
                            -Mth.cos(angle) * 10.0F,
                            1.3F,
                            2.0F,
                            0.0F,
                            VIOLET,
                            0.8F * souls * Mth.sin(own * Mth.PI));
                }
                puffs(paint, tick, 60.0F, 8, 0.0F, 0.0F, 4.0F, 14.0F, 2.9F, 20.0F, MIST, 0.7F);
                Vector3f crown = at(pose, "skull", 0.0F, 43.0F, -16.0F);
                pieces(
                        paint,
                        Kind.BRIGHT,
                        "mote",
                        4,
                        tick,
                        66.0F,
                        10,
                        crown.x,
                        crown.y,
                        crown.z,
                        0.55F,
                        1.6F,
                        0.6F,
                        24.0F,
                        VIOLET,
                        1.0F);
                gleam(paint, tick, 65.0F, 9.0F, crown, 7.0F, VIOLET);
            }
            float burns = plain ? 1.0F : share(tick, 64.0F, 70.0F);
            if (burns > 0.0F) {
                Vector3f skull = at(pose, "skull", 0.0F, 43.5F, -15.5F);
                float round = waited % 240.0F,
                        flares = waited > 0.0F ? glow(round, 150.0F, 158.0F, 176.0F, 200.0F) : 0.0F;
                paint.toward(
                        Kind.BRIGHT,
                        "glow",
                        0,
                        skull,
                        6.5F + 3.0F * flares + 0.5F * Mth.sin(tick * 0.31F),
                        0.0F,
                        0x9A48FF,
                        (0.5F + 0.2F * flares) * burns);
                rising(
                        paint,
                        "mote",
                        4,
                        tick,
                        5,
                        skull.x,
                        skull.y,
                        skull.z,
                        2.4F,
                        11.0F + 5.0F * flares,
                        26.0F,
                        0.5F,
                        VIOLET,
                        0.95F * burns);
            }
        }
    }
}
