package com.pathkindled.client.classselection;

import com.pathkindled.client.fx.Sculpt;
import com.pathkindled.client.fx.StagePainter;
import com.pathkindled.client.fx.StagePainter.Kind;
import com.pathkindled.race.Race;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

final class RaceScene {
    private static final int EMBER = 0xFFA850,
            FIRE = 0xFF6A20,
            STEEL = 0xC8D4E4,
            LEAF = 0x9CF080,
            STAR = 0xFFF0B8,
            SKY = 0xA8D8FF,
            VIOLET = 0xB47CFF,
            GLOOM = 0x2A1C40,
            COIN = 0xFFD860,
            SPARK = 0x7CF4FF,
            MOSS = 0x7CB04A,
            DEW = 0x9CFFE8,
            ROSE = 0xFFB0DC;

    private RaceScene() {}

    static ClassScene of(Race race) {
        return switch (race) {
            case HUMAN -> new Human();
            case DWARF -> new Dwarf();
            case FOREST_ELF -> new ForestElf();
            case ORC -> new Orc();
            case HIGH_ELF -> new HighElf();
            case DARK_ELF -> new DarkElf();
            case GOBLIN -> new Goblin();
            case GNOME -> new Gnome();
            case HALF_GIANT -> new HalfGiant();
            case TROLL -> new Troll();
            case DEMON -> new Demon();
            case FAIRY -> new Fairy();
        };
    }

    private static void step(
            StagePainter paint, Sculpt.Pose pose, String foot, float tick, float at, float size, boolean heavy) {
        float age = tick - at;
        if (age > 0.0F && age < 16.0F) {
            Vector3f place = pose.joint(foot);
            ClassScene.puffs(
                    paint,
                    tick,
                    at,
                    heavy ? 8 : 4,
                    place.x,
                    place.z,
                    1.0F * size,
                    (heavy ? 9.0F : 4.0F) * size,
                    (heavy ? 2.6F : 1.7F) * size,
                    15.0F,
                    ClassScene.DUST,
                    heavy ? 0.7F : 0.45F);
            if (heavy) {
                ClassScene.wave(
                        paint,
                        Kind.LIT,
                        "shock",
                        tick,
                        at,
                        10.0F,
                        place.x,
                        place.z,
                        3.0F * size,
                        15.0F * size,
                        ClassScene.DUST,
                        0.7F);
            }
        }
    }

    private static final class Human extends ClassScene {
        private Human() {
            super(34.6F, 0.0F, 5.0F, EMBER, new Cue(66.0F, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.4F));
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            Vector3f lamp = pose.joint("lamp").sub(0.1F, 3.0F, 0.1F);
            float beat = 1.0F + 0.10F * Mth.sin(tick * 0.31F) + 0.05F * Mth.sin(tick * 0.83F);
            paint.toward(Kind.BRIGHT, "glow", 0, lamp, 6.5F * beat, 0.0F, EMBER, 0.62F);
            paint.toward(Kind.BRIGHT, "glow", 0, lamp, 2.6F * beat, 0.0F, WHITE, 0.45F);
            paint.ground(Kind.BRIGHT, "glow", 0, lamp.x, 0.1F, lamp.z, 11.0F * beat, 0.0F, EMBER, 0.22F);
            if (!plain && tick < 100.0F) {
                for (int i = 1; i <= 6; i++) {
                    step(paint, pose, i % 2 == 1 ? "legR2" : "legL2", tick, i * 10.0F, 1.0F, false);
                }
                float gust = glow(tick, 62.0F, 70.0F, 84.0F, 98.0F);
                for (int i = 0; i < 14 && gust > 0.0F; i++) {
                    float own = (tick / 26.0F + chance(i, 1)) % 1.0F;
                    paint.toward(
                            Kind.BRIGHT,
                            "ember",
                            i % 4,
                            20.0F - 44.0F * own,
                            5.0F + 24.0F * chance(i, 2) + 4.0F * Mth.sin(own * 6.0F + i),
                            -4.0F + 14.0F * (chance(i, 3) - 0.5F),
                            0.55F,
                            0.55F,
                            0.0F,
                            EMBER,
                            gust * Mth.sin(own * Mth.PI));
                }
            }
            rising(
                    paint,
                    "ember",
                    4,
                    tick,
                    4,
                    0.0F,
                    1.0F,
                    0.0F,
                    14.0F,
                    24.0F,
                    70.0F,
                    0.45F,
                    EMBER,
                    plain ? 0.6F : 0.7F * share(waited, 0.0F, 30.0F));
        }
    }

    private static final class Dwarf extends ClassScene {
        private Dwarf() {
            super(
                    28.0F,
                    0.0F,
                    0.5F,
                    STEEL,
                    new Cue(2.0F, SoundEvents.DEEPSLATE_BREAK, 0.7F),
                    new Cue(19.0F, SoundEvents.PLAYER_BIG_FALL, 0.45F),
                    new Cue(54.0F, SoundEvents.ARMOR_EQUIP_IRON.value(), 0.4F));
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (plain || tick > 120.0F) {
                return;
            }
            paint.ground(
                    Kind.LIT,
                    "cracks",
                    0,
                    0.0F,
                    0.08F,
                    0.0F,
                    15.0F * soft(share(tick, 0.0F, 4.0F)),
                    35.0F,
                    WHITE,
                    0.95F * glow(tick, 0.0F, 1.5F, 74.0F, 112.0F));
            paint.ground(
                    Kind.LIT,
                    "shade",
                    0,
                    0.0F,
                    0.06F,
                    0.0F,
                    8.5F * glow(tick, 1.0F, 4.0F, 10.0F, 19.0F),
                    0.0F,
                    0x101014,
                    0.9F);
            pieces(
                    paint,
                    Kind.LIT,
                    "splinter",
                    4,
                    tick,
                    2.0F,
                    18,
                    0.0F,
                    0.5F,
                    0.0F,
                    0.8F,
                    3.1F,
                    1.7F,
                    66.0F,
                    STONE,
                    1.0F);
            pieces(
                    paint,
                    Kind.LIT,
                    "splinter",
                    4,
                    tick,
                    5.0F,
                    14,
                    0.0F,
                    6.0F,
                    0.0F,
                    1.1F,
                    2.2F,
                    1.1F,
                    56.0F,
                    0xB4B8C8,
                    1.0F);
            puffs(paint, tick, 1.5F, 12, 0.0F, 0.0F, 3.0F, 15.0F, 4.0F, 26.0F, DUST, 0.85F);
            wave(paint, Kind.LIT, "shock", tick, 19.0F, 12.0F, 0.0F, 0.0F, 5.0F, 27.0F, DUST, 0.85F);
            puffs(paint, tick, 19.0F, 11, 0.0F, 0.0F, 5.0F, 19.0F, 3.2F, 20.0F, DUST, 0.75F);
            pieces(
                    paint,
                    Kind.BRIGHT,
                    "ember",
                    4,
                    tick,
                    19.0F,
                    10,
                    0.0F,
                    0.6F,
                    -2.0F,
                    0.9F,
                    1.7F,
                    0.55F,
                    24.0F,
                    EMBER,
                    1.0F);
            gleam(paint, tick, 57.0F, 9.0F, pose.joint("head").add(0.0F, 7.5F, -5.4F), 4.2F, COIN);
        }
    }

    private static final class ForestElf extends ClassScene {
        private ForestElf() {
            super(
                    33.8F,
                    0.0F,
                    2.0F,
                    LEAF,
                    new Cue(1.0F, SoundEvents.AZALEA_LEAVES_BREAK, 0.6F),
                    new Cue(18.0F, SoundEvents.GRASS_STEP, 0.6F));
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 84.0F) {
                Vector3f hips = pose.joint("hips");
                float open = soft(share(tick, 14.0F, 60.0F));
                for (int i = 0; i < 34; i++) {
                    float turn = Mth.TWO_PI * chance(i, 1) + tick * (0.34F - 0.20F * open),
                            wide = 6.0F + 5.0F * chance(i, 2) + 14.0F * open,
                            low = 26.0F * (chance(i, 3) - 0.5F);
                    float y = Mth.lerp(
                            open,
                            hips.y + low,
                            Math.max(0.5F, 4.0F + 22.0F * chance(i, 4) - 26.0F * share(tick, 30.0F, 80.0F)));
                    paint.toward(
                            Kind.LIT,
                            "leaf",
                            (tick * 0.4F + i) % 6.0F,
                            hips.x * (1.0F - open) + Mth.sin(turn) * wide,
                            y,
                            hips.z * (1.0F - open) - Mth.cos(turn) * wide * 0.8F,
                            1.1F,
                            1.1F,
                            40.0F * Mth.sin(tick * 0.25F + i),
                            WHITE,
                            Math.min(share(tick, 0.0F, 3.0F), 1.0F - share(tick, 58.0F + 14.0F * chance(i, 5), 82.0F)));
                }
                wave(paint, Kind.LIT, "ring", tick, 18.0F, 12.0F, 0.0F, 0.0F, 3.0F, 21.0F, 0xD8F0D0, 0.6F);
                puffs(paint, tick, 18.0F, 6, 0.0F, 0.0F, 3.0F, 11.0F, 2.2F, 15.0F, DUST, 0.45F);
                float grown = glow(tick, 19.0F, 34.0F, 60.0F, 82.0F);
                paint.ground(
                        Kind.BRIGHT,
                        "thinring",
                        0,
                        0.0F,
                        0.1F,
                        0.0F,
                        13.0F * soft(share(tick, 18.0F, 34.0F)),
                        0.0F,
                        LEAF,
                        0.6F * grown);
                paint.ground(
                        Kind.BRIGHT,
                        "thinring",
                        0,
                        0.0F,
                        0.12F,
                        0.0F,
                        9.0F * soft(share(tick, 22.0F, 40.0F)),
                        0.0F,
                        LEAF,
                        0.4F * grown);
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
                    112.0F,
                    1.0F,
                    WHITE,
                    plain ? 0.8F : share(waited, 0.0F, 30.0F));
            float round = Math.max(0.0F, waited) % 240.0F,
                    there = glow(round, 74.0F, 96.0F, 146.0F, 170.0F),
                    shown = plain ? 1.0F : share(waited, 6.0F, 26.0F);
            if (shown > 0.0F) {
                Vector3f hand = pose.joint("armL2").add(0.0F, 4.2F + 0.4F * Mth.sin(tick * 0.2F), -1.5F);
                float turn = tick * 0.045F;
                Vector3f free = new Vector3f(
                        Mth.sin(turn) * 13.0F, 21.0F + 6.0F * Mth.sin(turn * 1.7F), -Mth.cos(turn) * 11.0F);
                free.lerp(hand, there * there * (3.0F - 2.0F * there));
                paint.toward(
                        Kind.BRIGHT, "glow", 0, free, 3.6F + 0.7F * Mth.sin(tick * 0.27F), 0.0F, LEAF, 0.8F * shown);
                paint.toward(Kind.BRIGHT, "mote", 1, free, 0.9F, 0.0F, WHITE, shown);
                for (int i = 1; i < 6; i++) {
                    paint.toward(
                            Kind.BRIGHT,
                            "mote",
                            2,
                            new Vector3f(free)
                                    .add(
                                            0.8F * Mth.sin(tick * 0.3F + i),
                                            -0.75F * i,
                                            0.8F * Mth.cos(tick * 0.27F + i * 2)),
                            0.5F,
                            0.0F,
                            LEAF,
                            shown * (0.6F - 0.1F * i));
                }
            }
        }
    }

    private static final class Orc extends ClassScene {
        private Orc() {
            super(
                    38.7F,
                    0.0F,
                    4.0F,
                    FIRE,
                    new Cue(12.0F, SoundEvents.PLAYER_BIG_FALL, 0.3F),
                    new Cue(36.0F, SoundEvents.PLAYER_BIG_FALL, 0.35F),
                    new Cue(60.0F, SoundEvents.RAVAGER_ROAR, 0.22F));
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 100.0F) {
                for (int i = 1; i <= 4; i++) {
                    step(paint, pose, i % 2 == 1 ? "legR2" : "legL2", tick, i * 12.0F, 1.1F, true);
                }
                float roars = glow(tick, 60.0F, 64.0F, 80.0F, 87.0F);
                Vector3f mouth = pose.joint("head").add(0.0F, 1.5F, -7.0F);
                for (int i = 0; i < 5; i++) {
                    float own = share(tick, 61.0F + 4.2F * i, 72.0F + 4.2F * i);
                    if (own > 0.0F && own < 1.0F) {
                        paint.toward(
                                Kind.BRIGHT,
                                "thinring",
                                0,
                                mouth,
                                2.5F + 18.0F * soft(own),
                                0.0F,
                                0xFFB890,
                                0.45F * (1.0F - own));
                    }
                }
                for (int i = 0; i < 12 && roars > 0.0F; i++) {
                    float own = (tick / 13.0F + chance(i, 1)) % 1.0F, side = (chance(i, 2) - 0.5F) * 2.0F;
                    paint.toward(
                            Kind.LIT,
                            "smoke",
                            own * 7.9F,
                            side * (7.0F + 16.0F * own),
                            1.6F + 2.0F * own,
                            -7.0F - 15.0F * own,
                            1.6F + 3.2F * own,
                            1.6F + 3.2F * own,
                            0.0F,
                            DUST,
                            0.55F * roars * (1.0F - own));
                }
            }
            float round = Math.max(0.0F, waited) % 240.0F;
            if (waited > 0.0F) {
                Vector3f fists = pose.joint("armL2").add(1.0F, 0.5F, -3.0F);
                float strikes = share(round, 127.0F, 137.0F);
                if (strikes > 0.0F && strikes < 1.0F) {
                    paint.toward(
                            Kind.BRIGHT,
                            "thinring",
                            0,
                            fists,
                            2.0F + 7.0F * soft(strikes),
                            0.0F,
                            0xFFD8B0,
                            0.6F * (1.0F - strikes));
                    paint.toward(
                            Kind.LIT,
                            "dust",
                            strikes * 5.9F,
                            fists.x,
                            fists.y,
                            fists.z - 1.5F,
                            3.2F,
                            3.2F,
                            0.0F,
                            DUST,
                            0.7F * (1.0F - strikes));
                }
                snort(paint, pose, share(round, 60.0F, 78.0F), 1.0F);
                snort(paint, pose, share(round, 204.0F, 222.0F), 1.0F);
            }
        }

        private static void snort(StagePainter paint, Sculpt.Pose pose, float own, float size) {
            if (own <= 0.0F || own >= 1.0F) {
                return;
            }
            Vector3f nose = pose.joint("head").add(0.0F, 3.0F, -7.0F);
            for (int side = -1; side <= 1; side += 2) {
                float wide = (1.0F + 2.6F * own) * size;
                paint.toward(
                        Kind.LIT,
                        "smoke",
                        own * 7.9F,
                        nose.x + side * (1.0F + 4.5F * own),
                        nose.y - 2.5F * own,
                        nose.z - 3.0F * own,
                        wide,
                        wide,
                        0.0F,
                        0xE8ECF4,
                        0.5F * (1.0F - own));
            }
        }
    }

    private static final class HighElf extends ClassScene {
        private HighElf() {
            super(
                    35.6F,
                    2.0F,
                    14.0F,
                    SKY,
                    new Cue(4.0F, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.5F),
                    new Cue(56.0F, SoundEvents.AMETHYST_BLOCK_CHIME, 0.35F),
                    new Cue(74.0F, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.14F));
        }

        private static void star(StagePainter paint, float size, float turn, int rgb, float alpha) {
            for (int i = 0; i < 4; i++) {
                float wide = i % 2 == 0 ? size : 0.68F * size;
                paint.ground(
                        Kind.BRIGHT, "spark", 0, 0.0F, 0.12F + 0.01F * i, 0.0F, wide, turn + 45.0F * i, rgb, alpha);
            }
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 140.0F) {
                star(
                        paint,
                        18.0F * soft(share(tick, 4.0F, 40.0F)),
                        tick * 0.5F,
                        STAR,
                        0.55F * glow(tick, 4.0F, 24.0F, 84.0F, 124.0F));
                paint.ground(
                        Kind.BRIGHT,
                        "thinring",
                        0,
                        0.0F,
                        0.11F,
                        0.0F,
                        15.5F * soft(share(tick, 10.0F, 44.0F)),
                        0.0F,
                        SKY,
                        0.7F * glow(tick, 10.0F, 26.0F, 84.0F, 118.0F));
                for (int i = 0; i < 26; i++) {
                    float own = (tick - 4.0F - 34.0F * chance(i, 1)) / (30.0F + 16.0F * chance(i, 2));
                    if (own <= 0.0F || own >= 1.0F) {
                        continue;
                    }
                    float turn = Mth.TWO_PI * chance(i, 3) + own * 2.2F, wide = 5.0F + 12.0F * chance(i, 4);
                    float y = 58.0F * (1.0F - own) + 2.0F + 8.0F * chance(i, 5),
                            open = Mth.sin(own * Mth.PI),
                            size = (0.8F + 0.9F * chance(i, 6)) * open;
                    paint.toward(
                            Kind.BRIGHT,
                            "spark",
                            0,
                            Mth.sin(turn) * wide,
                            y,
                            -Mth.cos(turn) * wide * 0.7F,
                            size,
                            size,
                            20.0F * Mth.sin(tick * 0.2F + i),
                            i % 3 == 0 ? SKY : STAR,
                            open);
                }
                wave(paint, Kind.BRIGHT, "ring", tick, 56.0F, 16.0F, 0.0F, 0.0F, 4.0F, 27.0F, SKY, 0.7F);
                gleam(paint, tick, 70.0F, 13.0F, pose.joint("star"), 7.0F, STAR);
            }
            float lit = plain ? 1.0F : share(tick, 72.0F, 82.0F);
            if (lit > 0.0F) {
                Vector3f star = pose.joint("star");
                paint.toward(
                        Kind.BRIGHT, "glow", 0, star, 5.2F + 0.7F * Mth.sin(tick * 0.16F), 0.0F, STAR, 0.62F * lit);
                rising(
                        paint,
                        "mote",
                        4,
                        tick,
                        4,
                        star.x,
                        star.y - 2.5F,
                        star.z,
                        1.6F,
                        -7.0F,
                        26.0F,
                        0.42F,
                        STAR,
                        0.8F * lit);
            }
            rising(
                    paint,
                    "mote",
                    4,
                    tick,
                    5,
                    0.0F,
                    1.0F,
                    0.0F,
                    15.0F,
                    30.0F,
                    80.0F,
                    0.42F,
                    SKY,
                    0.6F * (plain ? 1.0F : share(waited, 0.0F, 30.0F)));
        }
    }

    private static final class DarkElf extends ClassScene {
        private DarkElf() {
            super(
                    33.6F,
                    0.0F,
                    4.0F,
                    VIOLET,
                    new Cue(2.0F, SoundEvents.SOUL_ESCAPE.value(), 0.5F),
                    new Cue(48.0F, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.25F));
        }

        @Override
        void before(StagePainter paint, float tick) {
            float pool = glow(tick, 0.0F, 10.0F, 40.0F, 74.0F);
            for (int layer = 0; layer < 3; layer++) {
                paint.ground(
                        Kind.LIT,
                        "shade",
                        0,
                        0.0F,
                        0.05F + 0.02F * layer,
                        0.0F,
                        (17.0F - 3.0F * layer) * soft(share(tick, 0.0F, 12.0F)),
                        40.0F * layer + tick,
                        0x140C24,
                        0.85F * pool);
            }
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 92.0F) {
                paint.ground(
                        Kind.BRIGHT,
                        "thinring",
                        0,
                        0.0F,
                        0.13F,
                        0.0F,
                        15.0F * soft(share(tick, 0.0F, 14.0F)),
                        0.0F,
                        VIOLET,
                        0.7F * glow(tick, 2.0F, 10.0F, 36.0F, 60.0F));
                float drawn = glow(tick, 2.0F, 10.0F, 44.0F, 66.0F);
                for (int i = 0; i < 18 && drawn > 0.0F; i++) {
                    float turn = Mth.TWO_PI * i / 18.0F - tick * 0.09F,
                            own = (tick / 34.0F + chance(i, 1)) % 1.0F,
                            wide = Mth.lerp(own, 14.0F, 6.0F);
                    paint.toward(
                            Kind.LIT,
                            "smoke",
                            own * 7.9F,
                            Mth.sin(turn) * wide,
                            1.5F + 28.0F * own * share(tick, 4.0F, 34.0F),
                            -Mth.cos(turn) * wide * 0.8F,
                            2.6F + 2.4F * own,
                            3.4F + 2.4F * own,
                            0.0F,
                            GLOOM,
                            0.75F * drawn * (1.0F - own));
                }
                puffs(paint, tick, 41.0F, 12, 0.0F, 0.0F, 5.0F, 20.0F, 3.8F, 30.0F, GLOOM, 0.85F);
                wave(paint, Kind.BRIGHT, "ring", tick, 42.0F, 13.0F, 0.0F, 0.0F, 5.0F, 24.0F, VIOLET, 0.6F);
                for (int side = -1; side <= 1; side += 2) {
                    gleam(
                            paint,
                            tick,
                            48.0F,
                            11.0F,
                            at(pose, "gaze", side * 1.9F, 0.0F, 0.0F).sub(0.0F, 0.0F, 0.9F),
                            2.6F,
                            VIOLET);
                }
            }
            float stays = plain ? 1.0F : share(tick, 50.0F, 74.0F);
            for (int i = 0; i < 4; i++) {
                float own = (tick / 82.0F + i / 4.0F) % 1.0F,
                        turn = Mth.TWO_PI * chance(i + 5 * Mth.floor(tick / 82.0F + i / 4.0F), 2);
                paint.toward(
                        Kind.LIT,
                        "smoke",
                        1.0F + own * 6.9F,
                        Mth.sin(turn) * (6.0F + 5.0F * own),
                        1.6F + 3.0F * own,
                        -Mth.cos(turn) * 6.0F,
                        2.8F + 1.6F * own,
                        2.8F + 1.6F * own,
                        0.0F,
                        GLOOM,
                        0.5F * stays * Mth.sin(own * Mth.PI));
            }
            float round = Math.max(0.0F, waited) % 240.0F;
            gleam(paint, round, 108.0F, 12.0F, pose.joint("spider"), 3.4F, VIOLET);
            rising(paint, "mote", 4, tick, 4, 0.0F, 1.0F, 0.0F, 13.0F, 26.0F, 74.0F, 0.42F, VIOLET, 0.6F * stays);
        }
    }

    private static final class Goblin extends ClassScene {
        private Goblin() {
            super(
                    23.4F,
                    0.0F,
                    3.0F,
                    COIN,
                    new Cue(6.0F, SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.35F),
                    new Cue(38.0F, SoundEvents.PLAYER_SMALL_FALL, 0.5F),
                    new Cue(41.0F, SoundEvents.CHAIN_FALL, 0.6F));
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 110.0F) {
                for (int i = 1; i <= 7; i++) {
                    step(paint, pose, i % 2 == 1 ? "legL2" : "legR2", tick, i * 5.0F, 0.75F, false);
                }
                for (int i = 0; i < 3; i++) {
                    float at = 9.0F + 8.0F * i, x = -27.0F * 0.8F * (1.0F - at / 36.0F);
                    pieces(
                            paint,
                            Kind.BRIGHT,
                            "mote",
                            3,
                            tick,
                            at,
                            2,
                            x,
                            12.0F,
                            6.0F,
                            0.35F,
                            1.4F,
                            0.75F,
                            60.0F,
                            COIN,
                            1.0F);
                }
                pieces(
                        paint,
                        Kind.BRIGHT,
                        "mote",
                        3,
                        tick,
                        39.0F,
                        13,
                        0.0F,
                        13.0F,
                        -2.0F,
                        0.75F,
                        2.3F,
                        0.85F,
                        60.0F,
                        COIN,
                        1.0F);
                puffs(paint, tick, 38.0F, 7, 0.0F, -3.0F, 2.0F, 10.0F, 2.2F, 16.0F, DUST, 0.6F);
            }
            float round = Math.max(0.0F, waited) % 240.0F;
            if (waited > 0.0F) {
                gleam(paint, round, 143.0F, 9.0F, pose.joint("toss"), 3.4F, COIN);
                gleam(paint, round, 187.0F, 9.0F, pose.joint("toss"), 3.4F, COIN);
            }
        }
    }

    private static final class Gnome extends ClassScene {
        private Gnome() {
            super(
                    22.7F,
                    5.0F,
                    1.5F,
                    SPARK,
                    new Cue(1.0F, SoundEvents.REDSTONE_TORCH_BURNOUT, 0.5F),
                    new Cue(6.0F, SoundEvents.FIREWORK_ROCKET_TWINKLE_FAR, 0.5F),
                    new Cue(15.0F, SoundEvents.PLAYER_SMALL_FALL, 0.6F));
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 100.0F) {
                float hole = glow(tick, 0.0F, 5.0F, 9.0F, 17.0F), y = 31.0F;
                if (hole > 0.0F) {
                    paint.toward(
                            Kind.BRIGHT,
                            "ring",
                            0,
                            0.0F,
                            y,
                            2.0F,
                            13.0F * hole,
                            13.0F * hole,
                            tick * 21.0F,
                            SPARK,
                            0.9F * hole);
                    paint.toward(
                            Kind.BRIGHT,
                            "thinring",
                            0,
                            0.0F,
                            y,
                            2.0F,
                            9.5F * hole,
                            9.5F * hole,
                            tick * -30.0F,
                            WHITE,
                            0.7F * hole);
                    for (int i = 0; i < 9; i++) {
                        float turn = 40.0F * i + 90.0F * chance(i + 13 * Mth.floor(tick / 2.0F), 1),
                                out = 6.0F + 9.0F * chance(i + 13 * Mth.floor(tick / 2.0F), 2);
                        paint.toward(
                                Kind.BRIGHT,
                                "streak",
                                0,
                                Mth.sin(turn * Mth.DEG_TO_RAD) * out,
                                y + Mth.cos(turn * Mth.DEG_TO_RAD) * out,
                                0.0F,
                                4.0F,
                                0.5F,
                                90.0F - turn,
                                i % 2 == 0 ? WHITE : SPARK,
                                hole);
                    }
                }
                pieces(
                        paint,
                        Kind.BRIGHT,
                        "ember",
                        4,
                        tick,
                        6.0F,
                        16,
                        0.0F,
                        29.0F,
                        0.0F,
                        1.1F,
                        1.2F,
                        0.6F,
                        34.0F,
                        SPARK,
                        1.0F);
                wave(paint, Kind.LIT, "ring", tick, 15.0F, 10.0F, 0.0F, 0.0F, 3.0F, 17.0F, DUST, 0.6F);
                puffs(paint, tick, 15.0F, 8, 0.0F, 0.0F, 3.0F, 12.0F, 2.4F, 17.0F, DUST, 0.6F);
                float smokes = glow(tick, 16.0F, 20.0F, 50.0F, 70.0F);
                Vector3f hat = pose.joint("head").add(0.0F, 8.0F, 0.0F);
                for (int i = 0; i < 5 && smokes > 0.0F; i++) {
                    float own = (tick / 22.0F + i / 5.0F) % 1.0F;
                    paint.toward(
                            Kind.LIT,
                            "smoke",
                            own * 7.9F,
                            hat.x + 2.0F * Mth.sin(i * 2.4F + own * 3.0F),
                            hat.y + 11.0F * own,
                            hat.z,
                            1.2F + 2.4F * own,
                            1.2F + 2.4F * own,
                            0.0F,
                            0x6C6C78,
                            0.7F * smokes * (1.0F - own));
                }
            }
            float round = Math.max(0.0F, waited) % 240.0F;
            if (waited > 0.0F) {
                Vector3f dial = pose.joint("armL1").add(0.0F, -1.0F, -2.6F);
                for (float tap : new float[] {80.0F, 90.0F}) {
                    pieces(
                            paint,
                            Kind.BRIGHT,
                            "ember",
                            4,
                            round,
                            tap,
                            3,
                            dial.x,
                            dial.y,
                            dial.z,
                            0.4F,
                            0.9F,
                            0.4F,
                            12.0F,
                            SPARK,
                            1.0F);
                }
                gleam(paint, round, 100.0F, 10.0F, dial, 6.5F, SPARK);
                pieces(
                        paint,
                        Kind.BRIGHT,
                        "ember",
                        4,
                        round,
                        101.0F,
                        12,
                        dial.x,
                        dial.y,
                        dial.z,
                        0.7F,
                        1.5F,
                        0.5F,
                        26.0F,
                        SPARK,
                        1.0F);
            }
        }
    }

    private static final class HalfGiant extends ClassScene {
        private HalfGiant() {
            super(
                    42.5F,
                    0.0F,
                    6.0F,
                    STEEL,
                    new Cue(14.0F, SoundEvents.PLAYER_BIG_FALL, 0.3F),
                    new Cue(42.0F, SoundEvents.PLAYER_BIG_FALL, 0.4F),
                    new Cue(70.0F, SoundEvents.PLAYER_BIG_FALL, 0.5F));
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (plain || tick > 130.0F) {
                return;
            }
            for (int i = 1; i <= 5; i++) {
                float at = i * 14.0F;
                step(paint, pose, i % 2 == 1 ? "legR2" : "legL2", tick, at, 1.3F, true);
                Vector3f foot = pose.joint(i % 2 == 1 ? "legR2" : "legL2");
                pieces(
                        paint,
                        Kind.LIT,
                        "splinter",
                        4,
                        tick,
                        at,
                        5,
                        foot.x,
                        0.5F,
                        foot.z,
                        0.5F,
                        1.6F,
                        0.9F,
                        26.0F,
                        STONE,
                        1.0F);
            }
            wave(paint, Kind.LIT, "shock", tick, 70.0F, 16.0F, 0.0F, 0.0F, 6.0F, 34.0F, DUST, 0.7F);
            falling(
                    paint,
                    Kind.LIT,
                    "snow",
                    3,
                    tick,
                    16,
                    26.0F,
                    60.0F,
                    44.0F,
                    0.6F,
                    WHITE,
                    0.9F * glow(tick, 66.0F, 74.0F, 96.0F, 124.0F));
        }
    }

    private static final class Troll extends ClassScene {
        private Troll() {
            super(
                    38.5F,
                    0.0F,
                    3.0F,
                    MOSS,
                    new Cue(20.0F, SoundEvents.STONE_PLACE, 0.5F),
                    new Cue(34.0F, SoundEvents.ROOTED_DIRT_BREAK, 0.7F),
                    new Cue(58.0F, SoundEvents.RAVAGER_AMBIENT, 0.3F));
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            Vector3f back = pose.joint("chest");
            if (!plain && tick < 130.0F) {
                for (float shakes : new float[] {21.0F, 27.0F}) {
                    pieces(
                            paint, Kind.LIT, "leaf", 6, tick, shakes, 5, 0.0F, 15.0F, 2.0F, 0.6F, 0.9F, 0.9F, 34.0F,
                            0xC8E0A0, 1.0F);
                }
                paint.ground(
                        Kind.LIT,
                        "cracks",
                        0,
                        0.0F,
                        0.08F,
                        0.0F,
                        17.0F * soft(share(tick, 30.0F, 44.0F)),
                        12.0F,
                        WHITE,
                        0.8F * glow(tick, 30.0F, 36.0F, 84.0F, 122.0F));
                pieces(
                        paint,
                        Kind.LIT,
                        "splinter",
                        4,
                        tick,
                        34.0F,
                        13,
                        0.0F,
                        3.0F,
                        0.0F,
                        0.85F,
                        1.9F,
                        1.3F,
                        60.0F,
                        STONE,
                        1.0F);
                pieces(
                        paint, Kind.LIT, "leaf", 6, tick, 40.0F, 15, 0.0F, 18.0F, 2.0F, 0.9F, 1.6F, 1.0F, 52.0F,
                        0xB8D890, 1.0F);
                puffs(paint, tick, 34.0F, 12, 0.0F, 0.0F, 7.0F, 21.0F, 3.8F, 30.0F, DUST, 0.75F);
                for (float shakes : new float[] {70.0F, 74.0F, 78.0F}) {
                    pieces(
                            paint,
                            Kind.LIT,
                            shakes == 74.0F ? "splinter" : "leaf",
                            4,
                            tick,
                            shakes,
                            7,
                            back.x,
                            back.y + 6.0F,
                            back.z,
                            1.3F,
                            1.3F,
                            0.85F,
                            34.0F,
                            shakes == 74.0F ? STONE : 0xB8D890,
                            1.0F);
                }
            }
            float shown = plain ? 1.0F : share(waited, 0.0F, 20.0F);
            Vector3f head = pose.joint("head");
            for (int i = 0; i < 3 && shown > 0.0F; i++) {
                float turn = tick * (0.13F + 0.03F * i) + i * 2.1F;
                paint.toward(
                        Kind.LIT,
                        "white",
                        0,
                        head.x + 9.0F * Mth.sin(turn) + 1.4F * Mth.sin(tick * 0.9F + i),
                        head.y + 7.0F + 3.0F * Mth.sin(turn * 1.7F + i),
                        head.z - 8.0F * Mth.cos(turn),
                        0.28F,
                        0.28F,
                        0.0F,
                        0x181410,
                        0.9F * shown);
            }
            float yawns = share(Math.max(0.0F, waited) % 260.0F, 168.0F, 196.0F);
            if (yawns > 0.0F && yawns < 1.0F) {
                paint.toward(
                        Kind.LIT,
                        "smoke",
                        yawns * 7.9F,
                        head.x,
                        head.y + 1.0F + 5.0F * yawns,
                        head.z - 9.0F - 4.0F * yawns,
                        1.8F + 3.4F * yawns,
                        1.8F + 3.4F * yawns,
                        0.0F,
                        0xC8D8B0,
                        0.45F * (1.0F - yawns));
            }
        }
    }

    private static final class Demon extends ClassScene {
        private Demon() {
            super(
                    37.0F,
                    4.0F,
                    7.0F,
                    FIRE,
                    new Cue(0.5F, SoundEvents.FIRECHARGE_USE, 0.3F),
                    new Cue(58.0F, SoundEvents.BLAZE_SHOOT, 0.3F),
                    new Cue(74.0F, SoundEvents.PLAYER_ATTACK_STRONG, 0.35F));
        }

        private static void flames(
                StagePainter paint,
                float tick,
                int count,
                float x,
                float y,
                float z,
                float wide,
                float high,
                float size,
                float alpha) {
            for (int i = 0; i < count && alpha > 0.02F; i++) {
                float round = tick / 13.0F + (float) i / count + 0.37F * chance(i, 1);
                int lap = Mth.floor(round);
                float own = round - lap,
                        turn = Mth.TWO_PI * chance(i + 19 * lap, 2),
                        out = wide * Mth.sqrt(chance(i + 19 * lap, 3)),
                        big = size * (0.7F + 0.6F * chance(i + 19 * lap, 4)) * (1.0F - 0.45F * own);
                paint.toward(
                        Kind.BRIGHT,
                        "flame",
                        (tick * 0.6F + i) % 8.0F,
                        x + Mth.sin(turn) * out,
                        y + big + high * own,
                        z - Mth.cos(turn) * out * 0.8F,
                        big * 0.75F,
                        big * 1.2F,
                        0.0F,
                        own < 0.35F ? 0xFFD890 : own < 0.7F ? 0xFF9A3C : 0xE84818,
                        alpha * Math.min(1.0F, 5.0F * own) * (1.0F - own));
            }
        }

        private static void palm(StagePainter paint, Sculpt.Pose pose, float tick, String hand, float lit) {
            if (lit > 0.02F) {
                Vector3f at = pose.joint(hand).add(0.0F, 2.2F, -2.4F);
                paint.toward(Kind.BRIGHT, "glow", 0, at, 5.5F * lit, 0.0F, FIRE, 0.75F * lit);
                flames(paint, tick, 7, at.x, at.y - 1.5F, at.z, 1.1F, 6.0F, 1.9F, lit);
            }
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            Vector3f breast = pose.joint("chest");
            if (!plain && tick < 140.0F) {
                float burns = glow(tick, 0.0F, 6.0F, 30.0F, 52.0F);
                paint.ground(
                        Kind.LIT,
                        "scorch",
                        0,
                        0.0F,
                        0.07F,
                        0.0F,
                        15.0F * soft(share(tick, 0.0F, 14.0F)),
                        15.0F,
                        WHITE,
                        0.9F * glow(tick, 0.0F, 6.0F, 96.0F, 136.0F));
                paint.ground(
                        Kind.BRIGHT,
                        "cracks",
                        0,
                        0.0F,
                        0.09F,
                        0.0F,
                        15.5F * soft(share(tick, 2.0F, 18.0F)),
                        50.0F,
                        FIRE,
                        (0.7F + 0.2F * Mth.sin(tick * 0.4F)) * glow(tick, 2.0F, 10.0F, 74.0F, 112.0F));
                flames(paint, tick, 44, 0.0F, 0.0F, 0.0F, 13.0F, 30.0F, 5.2F, burns);
                rising(paint, "ember", 4, tick, 24, 0.0F, 2.0F, 0.0F, 14.0F, 46.0F, 30.0F, 0.6F, EMBER, burns);
                wave(paint, Kind.BRIGHT, "ring", tick, 57.0F, 13.0F, 0.0F, 0.0F, 5.0F, 32.0F, FIRE, 0.95F);
                wave(paint, Kind.BRIGHT, "shock", tick, 58.0F, 15.0F, 0.0F, 0.0F, 4.0F, 27.0F, 0xFFC070, 0.7F);
                pieces(
                        paint,
                        Kind.BRIGHT,
                        "ember",
                        4,
                        tick,
                        57.0F,
                        24,
                        breast.x,
                        breast.y,
                        breast.z,
                        1.2F,
                        1.5F,
                        0.65F,
                        40.0F,
                        EMBER,
                        1.0F);
                float open = glow(tick, 54.0F, 61.0F, 71.0F, 76.0F);
                palm(paint, pose, tick, "armR2", open);
                palm(paint, pose, tick, "armL2", open);
                pieces(
                        paint,
                        Kind.BRIGHT,
                        "ember",
                        4,
                        tick,
                        74.0F,
                        12,
                        pose.joint("armR2").x,
                        pose.joint("armR2").y,
                        -6.0F,
                        0.6F,
                        1.1F,
                        0.5F,
                        24.0F,
                        FIRE,
                        1.0F);
                for (int side = -1; side <= 1; side += 2) {
                    gleam(
                            paint,
                            tick,
                            32.0F,
                            12.0F,
                            at(pose, "gaze", side * 1.9F, 0.0F, 0.0F).sub(0.0F, 0.0F, 0.9F),
                            2.8F,
                            EMBER);
                }
            }
            float stays = plain ? 1.0F : share(tick, 60.0F, 90.0F), beat = 0.5F + 0.5F * Mth.sin(tick * 0.105F);
            paint.toward(
                    Kind.BRIGHT,
                    "glow",
                    0,
                    breast.x,
                    breast.y + 5.0F,
                    breast.z - 4.0F,
                    7.0F + 2.0F * beat,
                    7.0F + 2.0F * beat,
                    0.0F,
                    FIRE,
                    (0.22F + 0.22F * beat) * stays);
            rising(paint, "ember", 4, tick, 10, 0.0F, 1.0F, 0.0F, 11.0F, 36.0F, 58.0F, 0.5F, EMBER, 0.95F * stays);
            float round = Math.max(0.0F, waited) % 240.0F;
            if (waited > 0.0F) {
                palm(paint, pose, tick, "armR2", glow(round, 82.0F, 104.0F, 136.0F, 141.0F));
                Vector3f fist = pose.joint("armR2").add(0.0F, 0.0F, -2.0F);
                pieces(
                        paint,
                        Kind.BRIGHT,
                        "ember",
                        4,
                        round,
                        140.5F,
                        12,
                        fist.x,
                        fist.y,
                        fist.z,
                        0.7F,
                        1.3F,
                        0.5F,
                        26.0F,
                        FIRE,
                        1.0F);
            }
        }
    }

    private static final class Fairy extends ClassScene {
        private static final float SIZE = 0.74F;

        private Fairy() {
            super(
                    24.1F,
                    0.0F,
                    3.0F,
                    DEW,
                    new Cue(2.0F, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.5F),
                    new Cue(66.0F, SoundEvents.AMETHYST_BLOCK_CHIME, 0.35F));
        }

        private static Vector3f way(float tick) {
            float left = 1.0F - Mth.clamp(tick / 64.0F, 0.0F, 1.0F);
            double turn = Mth.TWO_PI * 1.55 * Math.pow(left, 1.15), wide = 30.0 * Math.pow(left, 0.9);
            return new Vector3f(
                            (float) (wide * Math.sin(turn)),
                            (float) (3.6 + 34.0 * Math.pow(left, 1.3) + 2.2 * Math.sin((1.0F - left) * 9.0F)) + 11.0F,
                            (float) (-wide * Math.cos(turn) * 0.55))
                    .mul(SIZE);
        }

        @Override
        void after(StagePainter paint, Sculpt.Pose pose, float tick, float waited, boolean plain) {
            if (!plain && tick < 120.0F) {
                for (int i = 0; i < 60; i++) {
                    float born = 1.1F * i, age = tick - born;
                    if (age <= 0.0F || age >= 34.0F) {
                        continue;
                    }
                    Vector3f at = way(born)
                            .add(
                                    3.0F * (chance(i, 1) - 0.5F),
                                    4.0F * (chance(i, 2) - 0.5F) - 0.006F * age * age,
                                    3.0F * (chance(i, 3) - 0.5F));
                    float left = 1.0F - age / 34.0F;
                    paint.toward(
                            Kind.BRIGHT,
                            i % 4 == 0 ? "spark" : "mote",
                            1,
                            at,
                            (i % 4 == 0 ? 1.3F : 0.65F) * left,
                            9.0F * i,
                            i % 3 == 0 ? ROSE : i % 3 == 1 ? DEW : STAR,
                            left);
                }
                wave(paint, Kind.BRIGHT, "thinring", tick, 66.0F, 16.0F, 0.0F, 0.0F, 2.0F, 17.0F, DEW, 0.8F);
                falling(
                        paint,
                        Kind.BRIGHT,
                        "petal",
                        6,
                        tick,
                        12,
                        13.0F,
                        36.0F,
                        50.0F,
                        0.95F,
                        0xFFD8EC,
                        0.9F * glow(tick, 60.0F, 70.0F, 92.0F, 116.0F));
            }
            Vector3f back = pose.joint("chest");
            float stays = plain ? 1.0F : share(tick, 4.0F, 14.0F);
            paint.toward(
                    Kind.BRIGHT, "glow", 0, back.x, back.y + 5.0F, back.z + 4.0F, 7.5F, 6.5F, 0.0F, DEW, 0.26F * stays);
            for (int i = 0; i < 12; i++) {
                float round = tick / 38.0F + i / 12.0F;
                int lap = Mth.floor(round);
                float own = round - lap, side = (chance(i + 23 * lap, 4) - 0.5F) * 20.0F;
                paint.toward(
                        Kind.BRIGHT,
                        "mote",
                        own * 3.9F,
                        back.x + side + Mth.sin(own * 5.0F + i),
                        back.y + 9.0F - 21.0F * own,
                        back.z + 3.0F * (chance(i + 23 * lap, 5) - 0.5F),
                        0.55F,
                        0.55F,
                        0.0F,
                        i % 3 == 0 ? ROSE : i % 3 == 1 ? DEW : STAR,
                        0.95F * stays * Mth.sin(own * Mth.PI));
            }
            float round = Math.max(0.0F, waited) % 240.0F, turns = glow(round, 128.0F, 138.0F, 152.0F, 170.0F);
            for (int i = 0; i < 16 && turns > 0.0F; i++) {
                float turn = Mth.TWO_PI * i / 16.0F + round * 0.18F, wide = 9.0F + 6.0F * share(round, 128.0F, 168.0F);
                paint.toward(
                        Kind.BRIGHT,
                        "spark",
                        0,
                        back.x + Mth.sin(turn) * wide,
                        back.y + 3.0F + 3.0F * Mth.sin(turn * 2.0F),
                        back.z - Mth.cos(turn) * wide,
                        1.0F * turns,
                        1.0F * turns,
                        0.0F,
                        i % 2 == 0 ? ROSE : DEW,
                        turns);
            }
            Vector3f hand = pose.joint("armR2").add(0.0F, 1.0F, -1.5F);
            rising(
                    paint,
                    "mote",
                    4,
                    tick,
                    6,
                    hand.x,
                    hand.y,
                    hand.z,
                    1.6F,
                    6.0F,
                    20.0F,
                    0.5F,
                    STAR,
                    waited > 0.0F ? glow(round, 50.0F, 58.0F, 86.0F, 96.0F) : 0.0F);
        }
    }
}
