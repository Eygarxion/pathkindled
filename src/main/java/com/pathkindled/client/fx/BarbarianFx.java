package com.pathkindled.client.fx;

import com.pathkindled.kit.Fx;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class BarbarianFx {
    private static final int WHITE = 0xFFFFFF,
            CLAW = 0xFF8430,
            BLOOD = 0xB01424,
            DARK_BLOOD = 0x6A0814,
            DUST = 0xB09878,
            BONE = 0xF2E8D0;
    private static final double[][] RAKES = {{-1.0, -0.85}, {1.0, -0.85}, {1.0, 0.8}, {-1.0, 0.8}};

    private BarbarianFx() {}

    static void scenes() {
        FxEngine.scene(Fx.FRENZY_CLAW, (b, s) -> {
            if (s.amount() < 4) {
                claw(b, s.size(), RAKES[s.amount()], 0);
            } else {
                claw(b, s.size(), RAKES[0], 0);
                claw(b, s.size(), RAKES[1], 100);
            }
        });
        FxEngine.scene(Fx.FRENZY_HIT, (b, s) -> {
            Vec3 heart = heart(s, 0.6);
            Strokes.sparks(b, heart, b.ahead.scale(0.4), 8, 1.4, 1.5, 0xFFB060, b.t, s.amount() * 7);
            Strokes.drops(b, heart, b.ahead.scale(0.5).add(0.0, 0.3, 0.0), 4, 0.16, 1.0, BLOOD, b.age, 60);
        });
        FxEngine.scene(Fx.PREDATORS_RUSH, BarbarianFx::rush);
        FxEngine.scene(Fx.RUSH_STEP, BarbarianFx::step);
        FxEngine.scene(Fx.RUSH_STOP, (b, s) -> {
            b.ground(
                    "cracks",
                    b.ahead.scale(0.5),
                    1.1 * Brush.out(b.since(0, 3)),
                    2,
                    WHITE,
                    1.0F - b.since(16, 26),
                    false,
                    0.002);
            Strokes.dust(b, b.ahead.scale(0.4), 0.3, 2.1, 14, 0.30, DUST, b.since(0, 15), 0);
            Strokes.shards(b, b.ahead.scale(0.6).add(0.0, 0.1, 0.0), 7, 0.12, 0.24, 0.16F, b.age, 24.0F, 50);
        });
        FxEngine.scene(Fx.RAMPAGE, BarbarianFx::rampage);
        FxEngine.scene(Fx.BLOOD_CLEAVE, BarbarianFx::bloodCleave);
        FxEngine.scene(Fx.BLOOD_HIT, BarbarianFx::bloodHit);
        FxEngine.scene(Fx.BLOOD_OATH, BarbarianFx::bloodOath);
        FxEngine.scene(Fx.CRIMSON_HARVEST, BarbarianFx::harvest);
        FxEngine.scene(Fx.HARVEST_HIT, (b, s) -> {
            Vec3 heart = heart(s, 0.55);
            Strokes.cut(b, heart, b.right.add(0.0, 0.05, 0.0), 1.3, 0.12, 0xE02838, b.since(0, 9));
            Strokes.drops(b, heart, b.ahead.scale(0.8).add(0.0, 0.5, 0.0), 9, 0.22, 1.1, BLOOD, b.age, 0);
        });
        FxEngine.scene(Fx.SKULL_CRUSHER, BarbarianFx::skullCrusher);
        FxEngine.scene(Fx.SKULL_HIT, (b, s) -> {
            Vec3 head = heart(s, 0.9);
            splinters(b, head, 9, 0.17, b.age, 0);
            Strokes.star(b, head.add(b.ahead.scale(-0.35)), 0.55, 0xFFF4DC, b.since(0, 6));
        });
        FxEngine.scene(Fx.GROUND_RUPTURE, BarbarianFx::rupture);
        Leaps.register(Fx.CATACLYSM, Fx.CATACLYSM_LAND, "cataclysm", 8, 110, what -> {});
        FxEngine.scene(Fx.CATACLYSM, (b, s) -> {
            Vec3 start = s.what().at().subtract(s.on() == null ? s.what().at() : s.on().getPosition(s.partial()));
            Strokes.dust(b, start, 0.3, 2.2, 14, 0.32, DUST, b.since(0, 14), 0);
            Strokes.shards(b, start.add(0.0, 0.1, 0.0), 6, 0.08, 0.26, 0.15F, b.age, 24.0F, 60);
            Ultimates.cataclysmFalls(b, s);
        });
        FxEngine.scene(Fx.CATACLYSM_LAND, BarbarianFx::cataclysm);
    }

    private static Vec3 heart(FxEngine.Show s, double share) {
        return new Vec3(0.0, s.on() == null ? 1.0 : s.on().getBbHeight() * share, 0.0);
    }

    private static void claw(Brush b, double reach, double[] way, int salt) {
        float drawn = b.since(0, 2.4F), broken = b.since(3.0F, 10.0F);
        Vec3 across = new Vec3(-way[1], way[0], 0.0).normalize();
        for (int nail = -1; nail <= 1; nail++) {
            double off = nail * 0.30;
            Vec3 last = null;
            int parts = 12;
            for (int i = 0; i <= parts; i++) {
                double u = i / (double) parts * 2.0 - 1.0;
                Vec3 at = b.at(
                        0.75 + reach * 0.34 * (1.0 - 0.45 * u * u),
                        1.12 + u * 0.78 * way[1] + off * across.y,
                        u * 1.12 * way[0] + off * across.x);
                if (last != null && (u + 1.0) / 2.0 <= drawn) {
                    int own = salt + nail * 40 + i;
                    float gone = Mth.clamp(broken * 1.7F - b.random(own) * 0.7F, 0.0F, 1.0F);
                    if (gone < 1.0F) {
                        Vec3 fly = new Vec3(way[0] * b.right.x, way[1], way[0] * b.right.z)
                                .scale(gone * 0.35)
                                .add(b.ahead.scale(gone * 0.3))
                                .add(0.0, -gone * gone * 0.4, 0.0);
                        double wide = 0.085 * Math.sin((u + 1.0) / 2.0 * Math.PI) * (nail == 0 ? 1.15 : 0.9) + 0.012;
                        b.strip("ray", last.add(fly), at.add(fly), wide, 0.0F, CLAW, 1.0F - gone, 1.0F - gone);
                        b.strip(
                                "ray",
                                last.add(fly),
                                at.add(fly),
                                wide * 0.45,
                                0.0F,
                                0xFFF0C8,
                                1.0F - gone,
                                1.0F - gone);
                    }
                }
                last = at;
            }
        }
    }

    private static void rush(Brush b, FxEngine.Show s) {
        if (s.on() == null) {
            return;
        }
        double speed = s.on().getPosition(1.0F)
                .subtract(s.on().xo, s.on().yo, s.on().zo)
                .horizontalDistance();
        float shown = (float) Mth.clamp(speed * 2.2 - 0.5, 0.0, 1.0) * Math.min(1.0F, b.age / 3.0F);
        for (int i = 0; i < 8; i++) {
            float beat = Mth.frac(b.age * 0.21F + b.random(i));
            double side = (i % 2 == 0 ? -1.0 : 1.0) * (0.35 + 0.35 * b.random(i + 10)),
                    high = 0.3 + 1.5 * b.random(i + 20);
            Vec3 head = b.at(0.5 - beat * 1.9, high, side);
            b.strip(
                    "streak",
                    head.add(b.ahead.scale(-1.3)),
                    head,
                    0.03,
                    0.0F,
                    i % 3 == 0 ? CLAW : 0xFFE8D0,
                    0.0F,
                    shown * Mth.sin(beat * Mth.PI) * 0.9F);
        }
    }

    private static void step(Brush b, FxEngine.Show s) {
        for (int i = 0; i < b.many(6); i++) {
            float own = b.t;
            Vec3 at = b.at(
                    -0.2 - Brush.out(own) * b.random(i, 0.4F, 1.3F), 0.0, (b.random(i + 10) - 0.5) * (0.4 + own * 0.8));
            b.dull(
                    "dust",
                    own * 6.0F,
                    at.add(0.0, b.floor(at) + 0.10 + own * 0.45 * b.random(i + 20), 0.0),
                    0.14 + 0.2 * own,
                    i,
                    DUST,
                    0.9F * (1.0F - own));
        }
        for (int i = 0; i < b.many(3); i++) {
            Vec3 at = b.thrown(
                    Vec3.ZERO.add(0.0, 0.1, 0.0),
                    b.at(
                            -0.10 - 0.08 * b.random(i + 30),
                            0.16 + 0.12 * b.random(i + 40),
                            (b.random(i + 50) - 0.5) * 0.12),
                    0.05,
                    b.age);
            b.piece(
                    b.soil(Vec3.ZERO),
                    at,
                    0.13F * b.random(i + 60, 0.6F, 1.2F) * (1.0F - b.since(12, 18)),
                    b.tumble(i, 0.4F));
        }
        b.ground("scorch", Vec3.ZERO, 0.26, s.amount(), 0x6A5238, 0.75F * (1.0F - b.since(8, 18)), false, 0.001);
    }

    private static void rampage(Brush b, FxEngine.Show s) {
        Ultimates.beast(b, s);
        float roar = b.since(0, 15);
        if (roar < 1.0F) {
            b.ground(
                    "shock",
                    Vec3.ZERO,
                    5.0 * Brush.out(b.since(0, 11)),
                    0,
                    0xFF6A58,
                    0.9F * (1.0F - b.since(2, 12)),
                    true,
                    0.0);
            for (int i = 0; i < 12; i++) {
                double angle = i * 0.524 + b.random(i) * 0.4, far = 0.55 + 0.25 * b.random(i + 20) + roar * 0.35;
                double high = (0.9 + 1.1 * b.random(i + 40)) * Mth.sin(Math.min(1.0F, roar * 1.35F) * Mth.PI);
                Vec3 foot = b.round(angle, far, 0.0);
                b.standing(
                        "flame",
                        (b.age * 0.6F + i) % 8,
                        foot,
                        b.right.scale(0.34),
                        new Vec3(0.0, Math.max(0.05, high), 0.0),
                        0xFF5048,
                        0.9F);
            }
            for (int i = 0; i < 3; i++) {
                float own = b.since(i * 2.0F, i * 2.0F + 9.0F);
                if (own > 0.0F && own < 1.0F && s.on() != null) {
                    b.hoop(
                            "thinring",
                            new Vec3(0.0, s.on().getEyeHeight(), 0.0).add(b.ahead.scale(0.4 + own * 1.7)),
                            b.ahead,
                            0.15 + own * 0.8,
                            0xFF9080,
                            0.85F * (1.0F - own));
                }
            }
        }
        for (int i = 0; i < b.many(7); i++) {
            float beat = b.age / 26.0F + b.random(i + 60), own = Mth.frac(beat);
            int turn = Mth.floor(beat) * 13 + i;
            double angle = b.random(turn + 70) * 6.283;
            b.sprite(
                    "ember",
                    turn,
                    b.round(angle, 0.35 + 0.25 * b.random(turn + 80), 0.1 + own * 2.1),
                    0.055 * (1.0 - own * 0.5),
                    0.0F,
                    0xFF7058,
                    Mth.sin(own * Mth.PI) * b.shown(0.0F, 1.0F, 0.04F));
        }
    }

    private static void bloodCleave(Brush b, FxEngine.Show s) {
        double reach = s.size(), head = rises(b.age), tail = rises(b.age - 4.0F);
        float dry = Brush.ease(b.since(8.5F, 17)), left = 1.0F - b.since(13, 18);
        Vec3 middle = new Vec3(0.0, 1.08, 0.0);
        if (head - tail < 0.02 && b.age < 9.0F) {
            return;
        }
        double from = Math.min(tail, -1.05 + 1.2 * dry);
        Strokes.crescent(
                b,
                "slash_blood",
                middle,
                reach * Mth.lerp(dry, 0.30, 0.93),
                reach,
                b.age > 9.0F ? from : tail,
                head,
                1.0,
                WHITE,
                left,
                b.age < 9.0F);
        Strokes.crescent(
                b,
                "slash_blood",
                middle.add(b.ahead.scale(0.05)),
                reach * Mth.lerp(dry, 0.62, 0.97),
                reach * 1.02,
                b.age > 9.0F ? from + 0.1 : tail,
                head,
                1.06,
                0x8A2030,
                left,
                b.age < 9.0F);
        for (int i = 0; i < b.many(18); i++) {
            double angle = Mth.lerp(b.random(i), -0.95, 1.0);
            float own = b.age - reaches(angle);
            if (own > 0.0F) {
                Vec3 at = middle.add(b.round(angle, reach * b.random(i + 30, 0.6F, 1.0F), Math.sin(angle)));
                Strokes.drops(
                        b,
                        at,
                        b.round(angle + 1.2, 0.8, 0.7),
                        1,
                        0.17,
                        0.5,
                        i % 3 == 0 ? DARK_BLOOD : BLOOD,
                        own,
                        300 + i * 7);
            }
        }
    }

    private static double rises(float tick) {
        float t = Mth.clamp(tick, 4.0F, 10.0F);
        return t < 7.0F
                ? -1.1 * (1.0 - Math.pow((t - 4.0) / 3.0, 2))
                : 1.05 * (1.0 - Math.pow(1.0 - (t - 7.0) / 3.0, 2));
    }

    private static float reaches(double angle) {
        for (float tick = 4.0F; tick < 10.0F; tick += 0.25F) {
            if (rises(tick) >= angle) {
                return tick;
            }
        }
        return 10.0F;
    }

    private static void bloodHit(Brush b, FxEngine.Show s) {
        Vec3 heart = heart(s, 0.6);
        Strokes.cut(b, heart, b.right.add(0.0, 0.85, 0.0), 1.15, 0.13, 0xC01C2C, b.since(0, 9));
        Strokes.drops(b, heart, b.right.scale(0.6).add(0.0, 0.8, 0.0), 8, 0.17, 0.9, BLOOD, b.age, 0);
        if (s.target() == null) {
            return;
        }
        Vec3 home = s.to().add(0.0, s.target().getBbHeight() * 0.65, 0.0);
        for (int i = 0; i < 6; i++) {
            float own = b.since(3.0F + i * 0.9F, 12.0F + i * 0.9F);
            if (own > 0.0F && own < 1.0F) {
                float way = Brush.in(own);
                Vec3 at = heart.lerp(home, way)
                        .add(
                                (b.random(i + 50) - 0.5) * 0.9 * Mth.sin(own * Mth.PI),
                                0.5 * Mth.sin(own * Mth.PI) * b.random(i + 60),
                                (b.random(i + 70) - 0.5) * 0.9 * Mth.sin(own * Mth.PI));
                b.sprite("mote", 0, at, 0.075, 0.0F, 0xE83040, 1.0F);
                b.strip(
                        "ray",
                        at.add(heart.subtract(home).normalize().scale(0.35)),
                        at,
                        0.03,
                        0.0F,
                        0xC01828,
                        0.0F,
                        0.9F);
            }
        }
    }

    private static void bloodOath(Brush b, FxEngine.Show s) {
        if (s.on() == null) {
            return;
        }
        double wide = s.on().getBbWidth() * 0.5;
        Vec3 chest = b.at(wide + 0.06, s.on().getBbHeight() * 0.68, -0.07);
        float beat = Math.max(beat(b.age), beat(b.age - 7.0F)), shown = 1.0F - b.since(17, 25);
        if (shown > 0.0F) {
            double half = 0.21 * (1.0 + 0.45 * beat);
            b.sprite("glow", 0, chest, half * 2.6, 0.0F, 0xFF2030, 0.75F * shown * (0.35F + 0.65F * beat));
            b.plate(
                    "heart",
                    0,
                    chest.add(b.ahead.scale(0.04)),
                    b.right.scale(half),
                    new Vec3(0.0, half, 0.0),
                    WHITE,
                    shown);
            for (int i = 0; i < 8; i++) {
                double angle = i * 0.785 + 0.3;
                float run = Math.max(b.since(1, 7), 0.0F);
                Vec3 off = b.right.scale(Math.cos(angle)).add(0.0, Math.sin(angle), 0.0);
                Vec3 bend = off.scale(0.30)
                        .add(b.right.scale(0.10 * (b.random(i) - 0.5)))
                        .add(0.0, 0.10 * (b.random(i + 9) - 0.5), 0.0);
                b.strip(
                        "ray",
                        chest.add(off.scale(half)),
                        chest.add(bend),
                        0.024,
                        0.0F,
                        0xFF3040,
                        shown * run,
                        shown * run);
                b.strip(
                        "ray",
                        chest.add(bend),
                        chest.add(off.scale(0.30 + 0.30 * run)),
                        0.018,
                        0.0F,
                        0xD01828,
                        shown * run,
                        0.0F);
            }
        } else {
            float later = Mth.frac(b.age / 22.0F) * 22.0F, dull = Math.max(beat(later), beat(later - 5.0F));
            b.sprite("glow", 0, chest, 0.34, 0.0F, 0xE01828, 0.55F * dull * b.shown(0.0F, 1.0F, 0.03F));
        }
    }

    private static float beat(float age) {
        return age < 0.0F || age > 6.0F ? 0.0F : age < 1.2F ? age / 1.2F : 1.0F - (age - 1.2F) / 4.8F;
    }

    private static void harvest(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float draw = b.since(0, 7);
        if (draw < 1.0F) {
            Ultimates.harvestDrawn(b, s);
            for (int i = 0; i < b.many(16); i++) {
                double angle = i * 0.393 + draw * 1.6, far = Mth.lerp(Brush.ease(draw), 2.6 + b.random(i), 0.7);
                Vec3 at = b.round(angle, far, 0.15 + 0.5 * b.random(i + 20) + 0.5 * draw);
                b.sprite("mote", 1, at, 0.05, 0.0F, 0xD02030, draw * 0.9F);
                b.strip(
                        "ray",
                        b.round(angle - 0.25, far + 0.25, at.y - 0.05),
                        at,
                        0.025,
                        0.0F,
                        BLOOD,
                        0.0F,
                        draw * 0.8F);
            }
            return;
        }
        Ultimates.harvestReturns(b, s);
        float open = Brush.out(b.since(7.4F, 12.5F)), left = 1.0F - b.since(12, 18);
        double out = Mth.lerp(open, 0.8, reach), thick = Mth.lerp(b.since(9, 18), 0.42, 0.10) * reach;
        Vec3 hip = new Vec3(0.0, 1.0, 0.0);
        Strokes.ring(b, "slash_blood", hip, Math.max(0.3, out - thick), out, 0.10, WHITE, left, 4.0F, -b.age * 0.22F);
        Strokes.ring(
                b,
                "slash_blood",
                hip.add(0.0, -0.22, 0.0),
                Math.max(0.3, out - thick * 0.55),
                out * 0.98,
                0.0,
                0xA03040,
                left * 0.8F,
                3.0F,
                -b.age * 0.16F);
        b.ground("shock", Vec3.ZERO, out * 1.02, 0, 0xB04040, 0.75F * left, false, 0.0);
        Strokes.dust(b, Vec3.ZERO, 0.8, reach * 1.05, 24, 0.30, 0xA08070, b.since(7.4F, 20), 0);
        for (int i = 0; i < b.many(26); i++) {
            double angle = i * 0.242 + b.random(i) * 0.2;
            Strokes.drops(
                    b,
                    b.round(angle, 0.9, 1.0),
                    b.round(angle + 0.35, 1.0, 0.25),
                    1,
                    0.42,
                    0.3,
                    i % 3 == 0 ? DARK_BLOOD : BLOOD,
                    b.age - 7.6F,
                    500 + i * 5);
        }
    }

    private static void splinters(Brush b, Vec3 from, int count, double speed, float age, int salt) {
        for (int i = 0; i < b.many(count); i++) {
            double angle = (i + b.random(salt + i)) * 6.283 / b.many(count);
            Vec3 at = b.thrown(
                    from,
                    b.round(
                            angle,
                            speed * b.random(salt + i + 20, 0.4F, 1.1F),
                            speed * b.random(salt + i + 40, 0.6F, 1.7F)),
                    0.045,
                    age);
            b.dull(
                    "splinter",
                    i,
                    at,
                    0.10 + 0.08 * b.random(salt + i + 60),
                    (b.random(salt + i + 80) - 0.5F) * Math.min(age, 14.0F) + i,
                    BONE,
                    1.0F - b.since(16, 24));
        }
    }

    private static void skullCrusher(Brush b, FxEngine.Show s) {
        Vec3 point = b.at(0.1, 0.75, 0.0);
        Strokes.star(b, point, 1.05, 0xFFF4DC, b.since(0, 6));
        b.hoop(
                "ring",
                point,
                new Vec3(0.0, 1.0, 0.0),
                0.3 + 1.1 * Brush.out(b.since(0, 7)),
                BONE,
                0.9F * (1.0F - b.since(1, 7)));
        splinters(b, point, 16, 0.24, b.age, 100);
        Strokes.dust(b, Vec3.ZERO, 0.2, 1.3, 9, 0.24, DUST, b.since(0, 13), 40);
    }

    private static void rupture(Brush b, FxEngine.Show s) {
        double length = s.to().horizontalDistance();
        int parts = Math.max(4, (int) (length / 0.5));
        Vec3[] left = new Vec3[parts + 1],
                right = new Vec3[parts + 1],
                redLeft = new Vec3[parts + 1],
                redRight = new Vec3[parts + 1];
        float[] dark = new float[parts + 1], red = new float[parts + 1];
        float close = b.since(28, 38);
        for (int i = 0; i <= parts; i++) {
            double far = 0.7 + i * (length - 0.7) / parts;
            float open =
                    Brush.out(b.since((float) (far / 1.5), (float) (far / 1.5) + 4.0F)) * (1.0F - Brush.ease(close));
            double jag = (b.random(i) - 0.5) * 0.62,
                    wide = (0.66 - 0.30 * i / parts) * (i == parts ? 0.05 : 0.75 + 0.5 * b.random(i + 40)) * open;
            Vec3 middle = b.at(far, 0.0, jag);
            double ground = b.floor(middle);
            left[i] = b.at(far, ground + 0.014, jag - wide);
            right[i] = b.at(far, ground + 0.014, jag + wide);
            redLeft[i] = b.at(far, ground + 0.022, jag - wide * 0.55);
            redRight[i] = b.at(far, ground + 0.022, jag + wide * 0.55);
            dark[i] = Math.min(1.0F, open * 1.5F);
            red[i] = open * (0.75F + 0.25F * Mth.sin(b.age * 0.35F + i * 1.7F));
        }
        b.band("dark", left, right, dark, 0x3A1410, parts / 4.0F, 0.0F);
        b.band("fire", redLeft, redRight, red, 0xFF6040, parts / 4.0F, b.age * 0.01F);
        int plates = (int) (length / 0.70);
        for (int i = 0; i < plates; i++) {
            double far = 1.0 + i * 0.70;
            float since = b.age - (float) (far / 1.5) - 0.8F;
            if (since <= 0.0F || far > length - 0.2) {
                continue;
            }
            int side = i % 2 == 0 ? -1 : 1;
            float up = Math.min(1.0F, since / 2.6F)
                    * (1.0F + 0.18F * Mth.sin(Math.min(1.0F, since / 6.0F) * Mth.PI))
                    * (1.0F - Brush.ease(b.since(27, 37)));
            float size = 0.74F * b.random(i + 80, 0.75F, 1.25F);
            Vec3 at = b.at(far, 0.0, side * (0.66 + 0.14 * b.random(i + 90)));
            BlockState soil = b.soil(at);
            Quaternionf turn = b.facing()
                    .rotateY(side * 0.18F + (b.random(i + 100) - 0.5F) * 0.5F)
                    .rotateZ(side * -0.62F * up)
                    .rotateX((b.random(i + 110) - 0.5F) * 0.35F);
            b.piece(soil, at.add(0.0, b.floor(at) - size * 0.55 + 0.42 * size * up * 1.6, 0.0), size, turn);
            float burst = Mth.clamp(since / 10.0F, 0.0F, 1.0F);
            if (burst < 1.0F) {
                b.dull(
                        "dust",
                        burst * 6.0F,
                        at.add(0.0, b.floor(at) + 0.2 + burst * 0.6, 0.0),
                        0.2 + 0.25 * burst,
                        i,
                        DUST,
                        0.8F * (1.0F - burst));
            }
        }
        double front = Math.min(length, b.age * 1.5);
        if (b.age * 1.5 < length + 3.0) {
            Strokes.shards(b, b.at(front, 0.1, 0.0), 3, 0.10, 0.22, 0.13F, 4.0F + b.age % 3.0F, 20.0F, (int) b.age * 9);
        }
    }

    private static void cataclysm(Brush b, FxEngine.Show s) {
        double reach = s.size(), hollow = reach * 0.40;
        boolean second = s.amount() > 0;
        float stays = 1.0F - b.since(78, 104);
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * 0.98 * Brush.out(b.since(0, 4)),
                s.amount(),
                WHITE,
                stays * (second ? 0.7F : 1.0F),
                false,
                0.001);
        if (!second) {
            Ultimates.cataclysmStands(b, s);
            b.ground("crater", Vec3.ZERO, hollow * 1.15 * Brush.out(b.since(0, 2)), 1, WHITE, stays, false, 0.004);
            int rim = 15;
            for (int i = 0; i < rim; i++) {
                double angle = i * 6.283 / rim + b.random(i) * 0.2;
                float up = Math.min(1.0F, b.age / 2.5F) * (1.0F - Brush.ease(b.since(74, 100)));
                float size = 0.62F * b.random(i + 20, 0.75F, 1.3F);
                Vec3 at = b.round(angle, hollow * 0.92, 0.0);
                Quaternionf turn = new Quaternionf()
                        .rotationTo(0.0F, 0.0F, 1.0F, (float) at.normalize().x, 0.0F, (float) at.normalize().z)
                        .rotateX(-0.75F * up)
                        .rotateY((b.random(i + 40) - 0.5F) * 0.5F);
                b.piece(b.soil(at), at.add(0.0, b.floor(at) - size * 0.55 + size * 0.62 * up, 0.0), size, turn);
            }
            Strokes.shards(b, new Vec3(0.0, 0.15, 0.0), 20, 0.20, 0.52, 0.26F, b.age, 58.0F, 300);
        }
        b.ground(
                "shock",
                Vec3.ZERO,
                reach * Brush.out(b.since(0, 10)),
                0,
                0xD8C8A8,
                0.9F * (1.0F - b.since(3, 11)),
                false,
                0.006);
        Strokes.blocks(b, reach * 0.62, 12, 0.75, 0.42F, b.age - 1.5F, 12.0F, 500);
        Strokes.blocks(b, reach * 0.90, 16, 0.50, 0.34F, b.age - 3.5F, 11.0F, 700);
        Strokes.dust(b, Vec3.ZERO, 0.6, reach * 1.02, 30, 0.46, DUST, b.since(0, 24), 40);
        for (int i = 0; i < b.many(second ? 5 : 12); i++) {
            float own = b.since(i * 0.5F, 20.0F + i * 1.2F);
            if (own > 0.0F && own < 1.0F) {
                double angle = b.random(i + 200) * 6.283;
                b.dull(
                        "smoke",
                        own * 8.0F,
                        b.round(
                                angle,
                                hollow * 0.6 * b.random(i + 210) + own * 0.8,
                                0.3 + own * 2.8 * b.random(i + 220, 0.5F, 1.0F)),
                        0.45 + 0.75 * own,
                        i,
                        0xC0AE90,
                        0.8F * (1.0F - own));
            }
        }
        if (b.age < 5.0F && !second) {
            Strokes.star(b, new Vec3(0.0, 0.6, 0.0), 1.9, 0xFFD8A0, b.since(0, 5));
        }
    }
}
