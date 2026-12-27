package com.pathkindled.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pathkindled.combat.AbilityProjectile;
import com.pathkindled.combat.SpectralDagger;
import com.pathkindled.kit.KitBolt;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class Missiles {
    interface Missile {
        void draw(Brush brush, KitBolt bolt, Vec3 way, Vec3[] wake);
    }

    private static final Map<KitBolt.Look, Missile> MISSILES = new EnumMap<>(KitBolt.Look.class);
    private static final int WHITE = 0xFFFFFF;

    static {
        look(KitBolt.Look.BODKIN, (b, bolt, way, wake) -> {
            b.model("bodkin", null, 0, Vec3.ZERO, spun(way, b.age * 0.9F), bolt.size(), WHITE, 1.0F, false);
            b.strip("ray", way.scale(-3.6), way.scale(0.6), 0.055, 0.0F, WHITE, 0.0F, 0.95F);
            b.hoop(
                    "thinring",
                    way.scale(-0.5 - Mth.frac(b.age * 0.5F) * 1.6),
                    way,
                    0.12 + 0.2 * Mth.frac(b.age * 0.5F),
                    WHITE,
                    0.6F * (1.0F - Mth.frac(b.age * 0.5F)));
        });
        look(KitBolt.Look.MARK_ARROW, (b, bolt, way, wake) -> {
            b.model("war_arrow", null, 0, Vec3.ZERO, spun(way, b.age * 0.5F), bolt.size(), WHITE, 1.0F, false);
            b.strip("ray", way.scale(-1.9), way.scale(0.3), 0.045, 0.0F, 0xA8E070, 0.0F, 0.8F);
            for (int i = 0; i < Math.min(wake.length, 5); i++) {
                b.sprite("leaf", b.age * 0.4F + i, wake[i].add(0.0, -0.05 * i, 0.0), 0.10, i, WHITE, 0.9F - i * 0.18F);
            }
        });
        look(KitBolt.Look.GALE, (b, bolt, way, wake) -> {
            b.model("gale_arrow", null, 0, Vec3.ZERO, spun(way, b.age * 0.7F), bolt.size() * 1.1F, WHITE, 1.0F, true);
            curl(b, way, wake, 0.20, 0.55F, 0xFFFFFF);
        });
        look(KitBolt.Look.FIREBALL, (b, bolt, way, wake) -> {
            float born = Math.min(1.0F, 0.45F + b.age / 6.0F);
            for (int i = wake.length - 1; i > 0; i--) {
                float share = i / (float) wake.length;
                Vec3 at = wake[i].add(
                        (b.random(i + bolt.tickCount * 3) - 0.5) * 0.3 * share,
                        (b.random(i + bolt.tickCount * 3 + 20) - 0.3) * 0.3 * share,
                        (b.random(i + bolt.tickCount * 3 + 40) - 0.5) * 0.3 * share);
                b.dull("smoke", 1 + share * 6.0F, at, 0.16 + 0.22 * share, i, 0x5C504A, 0.5F * (1.0F - share));
                b.sprite(
                        "flame",
                        (b.age + i * 3) % 8.0F,
                        at,
                        0.34 * (1.0 - share),
                        i * 0.8F,
                        share < 0.3F ? 0xFFE8B0 : 0xFFA040,
                        0.95F * (1.0F - share));
            }
            for (int i = 0; i < 5; i++) {
                float own = Mth.frac(b.age * 0.11F + b.random(i));
                b.sprite(
                        "ember",
                        i,
                        way.scale(-own * 1.9)
                                .add(
                                        (b.random(i + 60) - 0.5) * 0.7 * own,
                                        (b.random(i + 70) - 0.5) * 0.7 * own + 0.2 * own,
                                        (b.random(i + 80) - 0.5) * 0.7 * own),
                        0.05,
                        0.0F,
                        0xFFC060,
                        1.0F - own);
            }
            b.sprite("glow", 0, Vec3.ZERO, 0.95, 0.0F, 0xFF8428, 0.6F);
            b.model(
                    "fireball",
                    "fly",
                    b.age * 1.8F,
                    Vec3.ZERO,
                    Brush.along(way),
                    bolt.size() * born,
                    WHITE,
                    1.0F,
                    true);
        });
        look(KitBolt.Look.ROCK, (b, bolt, way, wake) -> {
            float size = bolt.size() * Math.min(1.0F, 0.55F + b.age / 7.0F);
            for (int i = 1; i < wake.length; i++) {
                float share = i / (float) wake.length;
                b.dull(
                        "dust",
                        share * 5.9F,
                        wake[i].add(
                                (b.random(i + bolt.tickCount * 3) - 0.5) * 0.4,
                                (b.random(i + bolt.tickCount * 3 + 20) - 0.5) * 0.4 - 0.2 * share,
                                (b.random(i + bolt.tickCount * 3 + 40) - 0.5) * 0.4),
                        0.16 + 0.24 * share,
                        i,
                        0xB8A284,
                        0.6F * (1.0F - share));
                if (i % 2 == 0) {
                    b.model(
                            "torn_rock",
                            null,
                            0,
                            wake[i].add((b.random(i) - 0.5) * 0.5, -0.5 * share * share, (b.random(i + 9) - 0.5) * 0.5),
                            b.tumble(i, 0.3F),
                            0.13F * (1.0F - share),
                            WHITE,
                            1.0F,
                            false);
                }
            }
            b.model(
                    "torn_rock",
                    null,
                    0,
                    Vec3.ZERO,
                    Brush.along(way).rotateX(-b.age * 0.32F).rotateZ(0.4F),
                    size,
                    WHITE,
                    1.0F,
                    false);
        });
        look(KitBolt.Look.FROST_LANCE, (b, bolt, way, wake) -> {
            b.strip("ray", way.scale(-3.2), way.scale(-0.4), 0.13, 0.0F, 0xBFEBFF, 0.0F, 0.6F);
            for (int i = 1; i < wake.length; i++) {
                b.sprite(
                        i % 2 == 0 ? "flake" : "snow",
                        i,
                        wake[i].add(
                                (b.random(i) - 0.5) * 0.35,
                                (b.random(i + 9) - 0.5) * 0.35 - i * 0.03,
                                (b.random(i + 18) - 0.5) * 0.35),
                        i % 2 == 0 ? 0.10 : 0.05,
                        b.age * 0.1F + i,
                        0xDDF6FF,
                        0.9F * (1.0F - i / (float) wake.length));
            }
            b.model("frost_lance", null, 0, Vec3.ZERO, spun(way, b.age * 0.35F), bolt.size(), WHITE, 1.0F, false);
        });
        look(KitBolt.Look.SKULL, (b, bolt, way, wake) -> {
            float born = Math.min(1.0F, 0.4F + b.age / 6.0F);
            b.sprite("glow", 0, Vec3.ZERO, 0.95 * bolt.size() * born, 0.0F, 0x40D848, 0.5F);
            for (int i = 1; i < wake.length; i++) {
                float share = i / (float) wake.length;
                b.strip(
                        "wind",
                        wake[i],
                        wake[i - 1],
                        0.20 * (1.0 - share),
                        b.age * 0.08F,
                        0x58E858,
                        0.75F * (1.0F - share),
                        0.75F * (1.0F - share + 1.0F / wake.length));
                Vec3 torn = wake[i].add(
                        (b.random(i + bolt.tickCount) - 0.5) * 0.7 * share,
                        (b.random(i + bolt.tickCount + 30) - 0.35) * 0.7 * share,
                        (b.random(i + bolt.tickCount + 60) - 0.5) * 0.7 * share);
                b.cube(
                        torn,
                        0.055 * (1.0 - share),
                        b.tumble(i, 0.2F),
                        i % 2 == 0 ? 0xB4FF90 : 0x48C850,
                        0.95F * (1.0F - share),
                        true);
            }
            b.model(
                    "curse_skull",
                    "scream",
                    b.age * 1.5F,
                    Vec3.ZERO,
                    spun(way, 0.12F * Mth.sin(b.age * 0.7F)),
                    bolt.size() * born,
                    WHITE,
                    1.0F,
                    true);
        });
        look(KitBolt.Look.AXE, (b, bolt, way, wake) -> {
            float small = 1.0F - Mth.clamp((b.age - 14.0F) / 4.0F, 0.0F, 1.0F), turn = b.age * 0.78F;
            b.thing(bolt.carried(), Vec3.ZERO, Brush.along(way), -turn, 5.0F, 1.0F * bolt.size() * small);
            wheel(b, way, turn, 0.72 * small, 0xF0F6FF);
            curl(b, way, wake, 0.10, 0.4F, 0xD8E4F0);
        });
        look(KitBolt.Look.SWIFT_ARROW, (b, bolt, way, wake) -> {
            b.model("swift_arrow", null, 0, Vec3.ZERO, spun(way, b.age * 0.8F), bolt.size() * 1.1F, WHITE, 1.0F, false);
            b.strip("wind", way.scale(-1.7), way.scale(-0.2), 0.10, b.age * 0.15F, 0xFFE0C8, 0.0F, 0.8F);
        });
        look(KitBolt.Look.FAR_ARROW, (b, bolt, way, wake) -> {
            b.model("far_arrow", null, 0, Vec3.ZERO, spun(way, b.age * 0.35F), bolt.size() * 1.1F, WHITE, 1.0F, false);
            b.strip("ray", way.scale(-5.5), way.scale(-0.6), 0.05, 0.0F, 0xE8F4FF, 0.0F, 0.95F);
            for (int i = 0; i < 2; i++) {
                float own = Mth.frac(b.age * 0.22F + i * 0.5F);
                b.hoop("thinring", way.scale(-0.4 - own * 2.6), way, 0.10 + 0.30 * own, 0xD8ECFF, 0.6F * (1.0F - own));
            }
        });
        look(KitBolt.Look.RAPID_BOLT, (b, bolt, way, wake) -> {
            b.model("rapid_bolt", null, 0, Vec3.ZERO, spun(way, b.age * 0.6F), bolt.size() * 1.25F, WHITE, 1.0F, false);
            b.strip("streak", way.scale(-1.6), way.scale(-0.15), 0.05, 0.0F, 0x70F0DC, 0.0F, 1.0F);
        });
        look(KitBolt.Look.BLAST_BOLT, (b, bolt, way, wake) -> {
            b.model("blast_bolt", "burn", b.age, Vec3.ZERO, spun(way, 0.0F), bolt.size() * 1.15F, WHITE, 1.0F, false);
            Vec3 fuse = way.scale(-0.3).add(0.0, 0.22, 0.0);
            b.sprite("spark", b.age % 2.0F, fuse, 0.16 + 0.05 * Mth.sin(b.age * 2.0F), b.age, 0xFFD060, 1.0F);
            for (int i = 1; i < wake.length; i++) {
                float share = i / (float) wake.length;
                b.dull(
                        "smoke",
                        1 + share * 5.0F,
                        wake[i].add(0.0, 0.2 + 0.25 * share, 0.0),
                        0.10 + 0.16 * share,
                        i,
                        0x8C8480,
                        0.6F * (1.0F - share));
                b.sprite(
                        "ember",
                        i + bolt.tickCount,
                        wake[i].add(
                                (b.random(i + bolt.tickCount) - 0.5) * 0.4 * share,
                                0.2 - 0.6 * share * share,
                                (b.random(i + bolt.tickCount + 40) - 0.5) * 0.4 * share),
                        0.05,
                        0.0F,
                        WHITE,
                        1.0F - share);
            }
        });
        look(KitBolt.Look.PAGE, (b, bolt, way, wake) -> {
            float born = Math.min(1.0F, 0.5F + b.age / 8.0F);
            b.model(
                    "page",
                    "fly",
                    b.age * 0.8F,
                    Vec3.ZERO,
                    Brush.along(way).rotateZ(0.5F * Mth.sin(b.age * 0.25F + bolt.getId())),
                    bolt.size() * 1.15F * born,
                    WHITE,
                    1.0F,
                    false);
            b.sprite("glow", 0, Vec3.ZERO, 0.45, 0.0F, 0x58A8F0, 0.35F);
            for (int i = 1; i < wake.length; i++) {
                float share = i / (float) wake.length;
                b.cube(
                        wake[i].add(0.12 * Mth.sin(i * 2.0F + b.age), -0.25 * share * share, 0.12 * Mth.cos(i * 2.0F)),
                        0.035 * (1.0 - share),
                        b.tumble(i, 0.2F),
                        i % 2 == 0 ? 0xB0E4FF : 0x4C9CF0,
                        1.0F - share,
                        true);
            }
        });
        look(KitBolt.Look.ARCANE, (b, bolt, way, wake) -> {
            b.model(
                    "arcane_bolt",
                    "fly",
                    b.age * 1.4F,
                    Vec3.ZERO,
                    Brush.along(way),
                    bolt.size() * 1.7F,
                    WHITE,
                    1.0F,
                    true);
            b.sprite("glow", 0, Vec3.ZERO, 0.62, 0.0F, 0x9848F0, 0.6F);
            curl(b, way, wake, 0.16, 0.5F, 0xB878FF);
        });
        look(KitBolt.Look.GLYPH, (b, bolt, way, wake) -> {
            float born = Math.min(1.0F, 0.1F + b.age / 4.0F);
            b.model(
                    "glyph",
                    "fly",
                    b.age * 1.2F,
                    Vec3.ZERO,
                    Brush.along(way),
                    bolt.size() * 1.35F * born,
                    WHITE,
                    1.0F,
                    true);
            for (int i = 1; i < Math.min(5, wake.length); i++) {
                b.model(
                        "glyph",
                        "fly",
                        (b.age - i * 0.8F) * 1.2F,
                        wake[i].scale(0.7),
                        Brush.along(way),
                        bolt.size() * (1.0F - 0.16F * i) * born,
                        0x9CD0FF,
                        0.42F - 0.09F * i,
                        true);
            }
        });
        look(KitBolt.Look.WISP, (b, bolt, way, wake) -> {
            Vec3 sway = way.cross(new Vec3(0.0, 1.0, 0.0))
                    .scale(0.10 * Mth.sin(b.age * 0.9F))
                    .add(0.0, 0.05 * Mth.cos(b.age * 0.7F), 0.0);
            b.model(
                    "soul_wisp",
                    "fly",
                    b.age * 1.1F,
                    sway,
                    spun(way, 0.25F * Mth.sin(b.age * 0.9F)),
                    bolt.size() * 1.6F * Math.min(1.0F, 0.5F + b.age / 4.0F),
                    WHITE,
                    1.0F,
                    true);
            b.sprite("glow", 0, sway, 0.6, 0.0F, 0x7858F0, 0.55F);
            for (int i = 2; i < wake.length; i++) {
                b.sprite(
                        "wisp",
                        (b.age * 0.6F + i) % 8.0F,
                        wake[i],
                        0.13 * (1.0 - i / (double) wake.length),
                        0.0F,
                        0xA088FF,
                        0.7F * (1.0F - i / (float) wake.length));
            }
        });
        look(KitBolt.Look.DAWN, (b, bolt, way, wake) -> {
            b.sprite("glow", 0, Vec3.ZERO, 0.65, 0.0F, 0xFFD060, 0.6F);
            b.model(
                    "dawn_star",
                    "fly",
                    b.age * 1.5F,
                    Vec3.ZERO,
                    Brush.along(way),
                    bolt.size() * 1.4F,
                    WHITE,
                    1.0F,
                    true);
            b.strip("ray", way.scale(-2.2), way.scale(-0.1), 0.10, 0.0F, 0xFFE8A0, 0.0F, 0.8F);
            for (int i = 1; i < wake.length; i += 2) {
                b.sprite(
                        "cross",
                        1,
                        wake[i].add(0.0, -0.10 * i / wake.length, 0.0),
                        0.06,
                        0.0F,
                        0xFFF0C0,
                        1.0F - i / (float) wake.length);
            }
        });
        look(KitBolt.Look.NIGHT_BLADE, (b, bolt, way, wake) -> {
            b.model(
                    "night_blade",
                    null,
                    0,
                    Vec3.ZERO,
                    spun(way, b.age * 0.35F),
                    bolt.size() * 1.1F,
                    WHITE,
                    1.0F,
                    false);
            b.strip("wind", way.scale(-2.4), way.scale(-0.3), 0.17, b.age * 0.1F, 0x7838E0, 0.0F, 0.85F);
            b.strip("dark", way.scale(-1.8), way.scale(-0.2), 0.10, 0.0F, 0x140A2C, 0.0F, 0.9F);
            for (int i = 1; i < wake.length; i += 2) {
                b.sprite(
                        "cross",
                        1,
                        wake[i].add(
                                (b.random(i) - 0.5) * 0.3,
                                (b.random(i + 9) - 0.5) * 0.3,
                                (b.random(i + 18) - 0.5) * 0.3),
                        0.05,
                        0.0F,
                        i % 4 == 1 ? WHITE : 0xB890FF,
                        1.0F - i / (float) wake.length);
            }
        });
        look(KitBolt.Look.MOON_WAVE, (b, bolt, way, wake) -> {
            float big = Math.abs(bolt.size()),
                    born = Math.min(1.0F, 0.4F + b.age / 4.0F),
                    left = 1.0F - Mth.clamp((b.age - 8.0F) / 4.0F, 0.0F, 1.0F),
                    roll = bolt.size() < 0.0F ? -0.55F : 0.55F;
            for (int i = 3; i >= 0; i--) {
                b.model(
                        "moon_wave",
                        null,
                        0,
                        way.scale(-0.45 * i),
                        Brush.along(way).rotateZ(roll),
                        big * born * (1.0F - 0.06F * i),
                        i == 0 ? WHITE : 0x88C0FF,
                        (i == 0 ? 1.0F : 0.42F - 0.1F * i) * left,
                        true);
            }
            Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
            for (int i = 0; i < 7; i++) {
                double lane = (i - 3) * 0.33 * big;
                Vec3 at = side.scale(lane * Math.cos(roll)).add(0.0, -lane * Math.sin(roll), 0.0);
                b.strip(
                        "ray",
                        at.subtract(way.scale(1.6 + 0.8 * b.random(i))),
                        at,
                        0.05,
                        0.0F,
                        i % 2 == 0 ? WHITE : 0xB8DCFF,
                        0.0F,
                        0.6F * left);
            }
        });
        look(KitBolt.Look.THORN_ARROW, (b, bolt, way, wake) -> {
            b.model("thorn_arrow", null, 0, Vec3.ZERO, spun(way, b.age * 0.6F), bolt.size() * 1.1F, WHITE, 1.0F, false);
            b.strip("wind", way.scale(-2.0), way.scale(-0.2), 0.12, b.age * 0.15F, 0x9CF078, 0.0F, 0.85F);
            for (int i = 1; i < wake.length; i += 2) {
                b.sprite(
                        "leaf",
                        i + bolt.tickCount / 2,
                        wake[i].add(0.0, -0.04 * i, 0.0),
                        0.08,
                        i + b.age * 0.1F,
                        i % 4 == 1 ? 0xFF90C0 : 0x9CF078,
                        1.0F - i / (float) wake.length);
            }
        });
        look(KitBolt.Look.STAR_ARROW, (b, bolt, way, wake) -> {
            b.model("star_arrow", null, 0, Vec3.ZERO, spun(way, b.age * 0.5F), bolt.size() * 1.2F, WHITE, 1.0F, true);
            b.strip("ray", way.scale(-7.5), way.scale(-0.3), 0.16, 0.0F, 0xFFD870, 0.0F, 0.95F);
            b.strip("ray", way.scale(-4.0), way.scale(-0.3), 0.07, 0.0F, WHITE, 0.0F, 1.0F);
            b.sprite("glow", 0, way.scale(0.4), 0.55, 0.0F, 0xFFE090, 0.7F);
            for (int i = 0; i < 6; i++) {
                float own = Mth.frac(b.age * 0.13F + b.random(i));
                b.sprite(
                        "cross",
                        1,
                        way.scale(-own * 5.0)
                                .add(
                                        (b.random(i + 9) - 0.5) * 0.9 * own,
                                        (b.random(i + 18) - 0.5) * 0.9 * own - 0.3 * own * own,
                                        (b.random(i + 27) - 0.5) * 0.9 * own),
                        0.08,
                        0.0F,
                        i % 2 == 0 ? WHITE : 0x90B0FF,
                        1.0F - own);
            }
        });
        look(KitBolt.Look.SCARAB, (b, bolt, way, wake) -> {
            float beat = b.age * 0.9F + bolt.getId() * 1.7F;
            Vec3 sway = way.cross(new Vec3(0.0, 1.0, 0.0))
                    .scale(0.14 * Mth.sin(beat))
                    .add(0.0, 0.09 * Mth.cos(beat * 1.3F), 0.0);
            b.model(
                    "scarab",
                    "fly",
                    b.age * 2.0F,
                    sway,
                    Brush.along(way).rotateZ(0.35F * Mth.cos(beat)),
                    bolt.size() * 1.05F,
                    WHITE,
                    1.0F,
                    false);
            b.strip(
                    "streak",
                    way.scale(-1.1).add(sway.scale(-0.6)),
                    sway.subtract(way.scale(0.2)),
                    0.045,
                    0.0F,
                    0xF0C060,
                    0.0F,
                    0.9F);
            b.sprite("ember", bolt.tickCount, way.scale(-0.6), 0.05, 0.0F, 0xFFE0A0, 0.8F);
        });
        look(KitBolt.Look.SIEGE_BALL, (b, bolt, way, wake) -> {
            float size = bolt.size() * Math.min(1.35F, 0.7F + b.age / 7.0F);
            for (int i = wake.length - 1; i > 0; i--) {
                float share = i / (float) wake.length;
                Vec3 at = wake[i].add(
                        (b.random(i + bolt.tickCount * 3) - 0.5) * 0.5 * share,
                        (b.random(i + bolt.tickCount * 3 + 20) - 0.3) * 0.5 * share,
                        (b.random(i + bolt.tickCount * 3 + 40) - 0.5) * 0.5 * share);
                b.dull(
                        "smoke",
                        1 + share * 6.0F,
                        at.add(0.0, 0.25 * share, 0.0),
                        0.28 + 0.34 * share,
                        i,
                        0x3C3430,
                        0.65F * (1.0F - share));
                b.sprite(
                        "flame",
                        (b.age + i * 3) % 8.0F,
                        at,
                        0.52 * (1.0 - share),
                        i * 0.8F,
                        share < 0.3F ? 0xFFE8B0 : 0xFF9838,
                        0.95F * (1.0F - share));
            }
            b.sprite("glow", 0, Vec3.ZERO, 0.95, 0.0F, 0xFF7A28, 0.6F);
            b.model(
                    "siege_ball",
                    null,
                    0,
                    Vec3.ZERO,
                    Brush.along(way).rotateX(-b.age * 0.35F).rotateZ(0.4F),
                    size,
                    WHITE,
                    1.0F,
                    false);
        });
        look(KitBolt.Look.VERDICT_PAGE, (b, bolt, way, wake) -> {
            float born = Math.min(1.0F, 0.5F + b.age / 6.0F);
            b.model(
                    "page",
                    "fly",
                    b.age,
                    Vec3.ZERO,
                    Brush.along(way).rotateZ(0.6F * Mth.sin(b.age * 0.3F + bolt.getId())),
                    bolt.size() * 1.25F * born,
                    0xE8F4FF,
                    1.0F,
                    true);
            b.model("glyph", "fly", b.age, way.scale(0.25), Brush.along(way), 0.55F * born, 0x90F0FF, 0.95F, true);
            for (int i = 1; i < wake.length; i++) {
                float share = i / (float) wake.length;
                b.cube(
                        wake[i].add(0.10 * Mth.sin(i * 2.0F), -0.45 * share * share, 0.10 * Mth.cos(i * 2.0F)),
                        0.055 * (1.0 - share),
                        b.tumble(i, 0.2F),
                        i % 4 == 0 ? 0x70ECFF : 0x0C1020,
                        1.0F - share,
                        i % 4 == 0);
            }
        });
        look(KitBolt.Look.BONE_ARROW, (b, bolt, way, wake) -> {
            b.model("bone_arrow", null, 0, Vec3.ZERO, spun(way, b.age * 0.4F), bolt.size(), WHITE, 1.0F, false);
            b.strip("streak", way.scale(-1.9), way.scale(-0.3), 0.04, 0.0F, 0xB080F0, 0.0F, 0.85F);
        });
    }

    private static final List<Missile> THROWN = List.of(
            (b, bolt, way, wake) -> {
                b.model("spectral_dagger", null, 0, Vec3.ZERO, Brush.along(way), 0.95F, WHITE, 1.0F, true);
                b.strip("wind", way.scale(-2.0), way.scale(-0.3), 0.13, b.age * 0.1F, 0xA878FF, 0.0F, 0.8F);
                b.sprite("glow", 0, Vec3.ZERO, 0.34, 0.0F, 0x8450E8, 0.5F);
            },
            (b, bolt, way, wake) -> {
                b.model("fan_blade", null, 0, Vec3.ZERO, Brush.along(way), 0.95F, WHITE, 1.0F, false);
                b.strip("ray", way.scale(-1.7), way.scale(-0.2), 0.035, 0.0F, 0xD8D0FF, 0.0F, 0.9F);
            },
            (b, bolt, way, wake) -> {
                b.model("kunai", null, 0, Vec3.ZERO, spun(way, b.age * 0.55F), 1.05F, WHITE, 1.0F, false);
                b.strip("ray", way.scale(-2.6), way.scale(-0.35), 0.05, 0.0F, 0x8CF048, 0.0F, 0.9F);
                for (int i = 0; i < 4; i++) {
                    float own = Mth.frac(b.age * 0.13F + b.random(i));
                    b.sprite(
                            "drop",
                            i,
                            way.scale(-own * 2.4).add(0.0, -0.5 * own * own, 0.0),
                            0.06,
                            0.0F,
                            0x7CE040,
                            1.0F - own);
                }
            });

    static Vec3 way(Entity flies, float partial) {
        float yaw = Mth.lerp(partial, flies.yRotO, flies.getYRot()) * Mth.DEG_TO_RAD,
                pitch = Mth.lerp(partial, flies.xRotO, flies.getXRot()) * Mth.DEG_TO_RAD;
        return new Vec3(Mth.sin(yaw) * Mth.cos(pitch), Mth.sin(pitch), Mth.cos(yaw) * Mth.cos(pitch));
    }

    private Missiles() {}

    private static void look(KitBolt.Look look, Missile missile) {
        MISSILES.put(look, missile);
    }

    private static void wheel(Brush b, Vec3 way, float turn, double radius, int color) {
        Vec3 level = way.multiply(1.0, 0.0, 1.0),
                ahead = level.lengthSqr() < 1.0E-4 ? b.ahead : level.normalize(),
                up = new Vec3(0.0, 1.0, 0.0);
        int parts = 7;
        for (int lane = 0; lane < 2; lane++) {
            Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
            float[] alphas = new float[parts + 1];
            for (int i = 0; i <= parts; i++) {
                double angle = lane * Math.PI + Math.PI / 2.0 - turn + i * 0.2;
                Vec3 ray = ahead.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
                inner[i] = ray.scale(radius * 0.72);
                outer[i] = ray.scale(radius);
                alphas[i] = 0.8F * (1.0F - i / (float) parts);
            }
            b.band("slash_steel", inner, outer, alphas, color, 1.0F, 0.0F);
        }
    }

    static Quaternionf spun(Vec3 way, float turn) {
        return Brush.along(way).rotateZ(turn);
    }

    static void curl(Brush b, Vec3 way, Vec3[] wake, double wide, float speed, int color) {
        int parts = wake.length - 1;
        if (parts < 1) {
            return;
        }
        Vec3
                side =
                        Math.abs(way.y) > 0.95
                                ? new Vec3(1.0, 0.0, 0.0)
                                : way.cross(new Vec3(0.0, 1.0, 0.0)).normalize(),
                up = side.cross(way);
        for (int lane = 0; lane < 2; lane++) {
            Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
            float[] alphas = new float[parts + 1];
            for (int i = 0; i <= parts; i++) {
                double angle = lane * Math.PI + (b.age - i) * speed, far = wide * (0.5 + i * 0.16);
                Vec3 spoke = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
                inner[i] = wake[i].add(spoke.scale(far));
                outer[i] = wake[i].add(spoke.scale(far + 0.11));
                alphas[i] = 0.9F * (1.0F - i / (float) parts);
            }
            b.band("wind", inner, outer, alphas, color, 1.0F, 0.0F);
        }
    }

    public static void draw(AbilityProjectile flying, PoseStack pose, MultiBufferSource buffers, float partial) {
        Vec3 real = flying.getPosition(partial), at = Flights.place(flying, real, partial);
        pose.translate(at.x - real.x, at.y - real.y, at.z - real.z);
        draw(flying, pose, buffers, at, way(flying, partial), flying.tickCount + partial);
    }

    static void draw(
            AbilityProjectile flying, PoseStack pose, MultiBufferSource buffers, Vec3 at, Vec3 way, float age) {
        Missile missile = flying instanceof KitBolt bolt
                ? MISSILES.get(bolt.look())
                : flying instanceof SpectralDagger blade
                        ? THROWN.get(Mth.clamp(blade.look(), 0, THROWN.size() - 1))
                        : null;
        if (missile == null) {
            return;
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        float near = Flights.near(camera.distanceTo(at), flying instanceof KitBolt bolt ? bolt.size() : 0.8F);
        List<Vec3> past = flying.flight.wake;
        Vec3[] wake = new Vec3[past.size() + 1];
        wake[0] = Vec3.ZERO;
        for (int i = 0; i < past.size(); i++) {
            wake[i + 1] = Flights.beside(flying, past.get(i)).subtract(at);
        }
        pose.scale(near, near, near);
        Brush brush = new Brush(
                pose,
                buffers,
                at,
                camera,
                new Terrain(Minecraft.getInstance().level, at.y),
                0.0F,
                age,
                40,
                flying.getId() * 31,
                1.0F);
        brush.whole = true;
        missile.draw(brush, flying instanceof KitBolt bolt ? bolt : null, way, wake);
    }
}
