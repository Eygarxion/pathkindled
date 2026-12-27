package com.pathkindled.client.fx;

import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class PassiveFx {
    private static final int WHITE = 0xFFFFFF,
            STEEL = 0xE4ECF6,
            SPARK = 0xFFD890,
            WIND = 0xD8F6E4,
            STORM = 0xB8A0FF,
            DUST = 0xB49A78,
            LIGHT = 0xFFE9A8,
            SPIRIT = 0xA8F0E0,
            IVORY = 0xEDE6CC,
            ICE = 0xBFE8FF;

    private PassiveFx() {}

    static void scenes() {
        FxEngine.scene(Fx.ROLLING_ASSAULT, (b, s) -> {
            Vec3 from = breast(s.on()),
                    to = s.to().add(breast(s.target())),
                    way = to.subtract(from),
                    side = across(way);
            float run = Brush.out(b.since(0, 4)), gone = b.since(3, 9);
            int parts = 8;
            Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
            float[] alphas = new float[parts + 1];
            for (int i = 0; i <= parts; i++) {
                float u = i / (float) parts * run;
                double bow = 0.55 * Mth.sin(u * Mth.PI);
                Vec3 at = from.add(way.scale(u)).add(side.scale(bow));
                inner[i] = at;
                outer[i] = at.add(side.scale(0.07 + 0.16 * Mth.sin(u * Mth.PI)));
                alphas[i] = (i / (float) parts) * (1.0F - gone);
            }
            b.band("slash_steel", inner, outer, alphas, STEEL, 1.0F, 0.0F);
            Strokes.cut(b, to, side.add(0.0, 0.35, 0.0), 0.5, 0.07, STEEL, b.since(3, 11));
            Strokes.sparks(b, to, way.normalize().scale(0.5), 4, 0.9, 0.7, SPARK, b.since(3, 11), 9);
        });
        FxEngine.scene(Fx.WHISTLING_ARROW, (b, s) -> {
            Vec3 from = breast(s.on()),
                    to = s.to().add(breast(s.target())),
                    way = to.subtract(from),
                    side = across(way);
            float head = Brush.out(b.since(0, 7)), tail = Brush.in(b.since(2, 11));
            for (int twin = 0; twin < 2; twin++) {
                Vec3 last = null;
                for (int i = 0; i <= 7; i++) {
                    float u = Mth.lerp(i / 7.0F, tail, head);
                    double turn = u * 7.0 + twin * Math.PI + b.age * 0.3, wide = 0.24 * Mth.sin(u * Mth.PI) + 0.03;
                    Vec3 at = from.add(way.scale(u))
                            .add(side.scale(Math.cos(turn) * wide))
                            .add(0.0, Math.sin(turn) * wide, 0.0);
                    if (last != null) {
                        b.strip(
                                "streak",
                                last,
                                at,
                                0.045,
                                0.0F,
                                WIND,
                                0.8F * (i - 1) / 7.0F * (1.0F - tail),
                                0.8F * i / 7.0F * (1.0F - tail));
                    }
                    last = at;
                }
            }
            b.sprite(
                    "feather",
                    0,
                    from.add(way.scale(head)).add(0.0, 0.18 * Mth.sin(b.age * 0.8F), 0.0),
                    0.09,
                    b.age * 0.5F,
                    WHITE,
                    1.0F - tail);
        });
        FxEngine.scene(Fx.STATIC_CHARGE, (b, s) -> {
            Vec3 from = new Vec3(0.0, 0.12, 0.0),
                    foot = s.to().add(0.0, 0.12, 0.0),
                    head = s.to().add(breast(s.target()));
            float alpha = 1.0F - b.since(5, 11);
            b.bolt(from, foot, 0.022, 0.24F, 0, 3, WHITE, STORM, alpha);
            if (b.age > 1.5F) {
                for (int i = 0; i < 3; i++) {
                    double angle = i * 2.09 + b.random(i) * 1.2,
                            wide = s.target() == null ? 0.4 : s.target().getBbWidth() * 0.62;
                    b.bolt(
                            foot.add(b.round(angle, wide, 0.0)),
                            head.add(b.round(angle + 0.9, wide * 0.8, 0.35 * b.random(i + 5))),
                            0.014,
                            0.16F,
                            0,
                            11 + i,
                            WHITE,
                            STORM,
                            alpha * 0.85F);
                }
            }
        });
        FxEngine.scene(Fx.SHOCKWAVE, (b, s) -> {
            Vec3 way = s.to();
            float run = Brush.out(b.since(0, 5)), gone = b.since(7, 12);
            int stones = 6;
            for (int i = 0; i < stones; i++) {
                float u = (i + 0.6F) / stones, own = b.since(u * 5.0F, u * 5.0F + 7.0F);
                if (own <= 0.0F || own >= 1.0F) {
                    continue;
                }
                Vec3 at = way.scale(u).add(across(way).scale((b.random(i) - 0.5) * 0.35));
                BlockState soil = b.soil(at);
                b.piece(
                        soil,
                        at.add(0.0, b.floor(at) + 0.02 + 0.30 * Mth.sin(own * Mth.PI), 0.0),
                        0.16F + 0.08F * b.random(i + 9),
                        b.tumble(i, 0.05F));
            }
            Vec3 last = Vec3.ZERO;
            for (int i = 1; i <= stones; i++) {
                float u = i / (float) stones;
                Vec3 next = way.scale(u)
                        .add(across(way)
                                .scale(
                                        i == stones
                                                ? 0.0
                                                : (i % 2 == 0 ? 0.10 : -0.10) * (0.6 + 0.6 * b.random(i + 20))));
                if (u <= run + 0.01F) {
                    Vec3 middle = last.lerp(next, 0.5), piece = next.subtract(last);
                    b.box(
                            middle.add(0.0, b.floor(middle) + 0.012, 0.0),
                            0.035 * (1.0 - 0.4 * u),
                            0.012,
                            piece.length() * 0.52,
                            Brush.along(piece),
                            0x1E140C,
                            0.9F * (1.0F - gone),
                            false);
                }
                last = next;
            }
            Strokes.dust(b, way, 0.1, 0.8, 6, 0.17, DUST, b.since(3, 12), 17);
        });
        FxEngine.scene(Fx.RADIANT_STRIKE, (b, s) -> {
            double tall = s.target() == null ? 1.8 : s.target().getBbHeight();
            Vec3 over = s.to().add(0.0, tall + 0.45, 0.0);
            Strokes.star(b, over, 0.45, LIGHT, b.since(0, 9));
            for (int i = 0; i < 5; i++) {
                float own = b.since(1 + i * 0.7F, 8 + i * 0.7F);
                Vec3 at = over.add(b.round(i * 1.256, 0.30, 0.0));
                double fall = tall * Brush.in(own);
                b.strip(
                        "ray",
                        at.add(0.0, -fall, 0.0),
                        at.add(0.0, Math.min(0.0, 0.5 - fall), 0.0),
                        0.022,
                        0.0F,
                        LIGHT,
                        0.9F * (1.0F - own),
                        0.0F);
            }
        });
        FxEngine.scene(Fx.ECHOING_CALL, (b, s) -> {
            Vec3 from = breast(s.on()), way = s.to().add(breast(s.target())).subtract(from);
            for (int i = 0; i < 3; i++) {
                float own = b.since(i * 2.0F, i * 2.0F + 7.0F);
                if (own > 0.0F && own < 1.0F) {
                    b.hoop(
                            "thinring",
                            from.add(way.scale(own)),
                            way.normalize(),
                            0.10 + 0.34 * own,
                            SPIRIT,
                            0.85F * (1.0F - own * own));
                }
            }
        });
    }

    static void more() {
        FxEngine.scene(Fx.SOUL_WISP, (b, s) -> {
            Flavor made = Flavor.values()[Math.floorMod(s.amount(), Flavor.values().length)];
            wisp(
                    b,
                    s,
                    breast(s.on()),
                    s.to().add(breast(s.target())),
                    0.55F * s.size(),
                    made.core,
                    made.edge,
                    s.what().ticks() - 3.0F,
                    0.7);
        });
        FxEngine.scene(Fx.CURSE_LEAPS, (b, s) -> {
            Vec3 from = breast(s.on()), to = s.to().add(breast(s.target()));
            b.sprite("glow", 0, from, 0.5 * Brush.out(b.since(0, 4)), 0.0F, 0x3A1466, 0.8F * (1.0F - b.since(4, 10)));
            wisp(b, s, from, to, 1.0F, 0xC08CFF, 0x4A2080, 9.0F, 1.1);
            float bites = b.since(8, 14);
            if (bites > 0.0F) {
                for (int i = 0; i < 3; i++) {
                    double angle = i * 2.09 + b.random(i), wide = 0.75 * (1.0 - 0.6 * Brush.out(bites));
                    b.strip(
                            "dark",
                            to.add(b.round(angle, wide, 0.4)),
                            to.add(b.round(angle + 1.0, wide * 0.5, -0.3)),
                            0.09,
                            b.age * 0.1F,
                            0x7038B0,
                            1.0F - bites,
                            0.0F);
                }
            }
        });
        FxEngine.begin(Fx.RIBCAGE, what -> FxEngine.end(Fx.RIBCAGE, what.entity()));
        FxEngine.scene(Fx.RIBCAGE, (b, s) -> {
            boolean own = WeaponFx.ownEyes(s);
            float come = b.since(0, 8),
                    gone = b.since(s.what().ticks() - 8, s.what().ticks());
            for (int i = 0; i < s.amount(); i++) {
                double angle = i * 2.094 + b.age * 0.045;
                Vec3 foot = b.round(angle, 0.95, own ? -0.35 : -0.05 - 0.4 * gone);
                b.model(
                        "rib",
                        "close",
                        14.0F * come,
                        foot,
                        Brush.along(foot.multiply(-1.0, 0.0, -1.0)),
                        own ? 0.34F : 0.55F,
                        WHITE,
                        (own ? 0.75F : 1.0F) * (1.0F - gone),
                        false);
            }
        });
        FxEngine.scene(Fx.RIB_BREAKS, (b, s) -> {
            Vec3 at = breast(s.on()).add(b.ahead.scale(0.75));
            Strokes.star(b, at, 0.45, IVORY, b.since(0, 6));
            for (int i = 0; i < b.many(9); i++) {
                Vec3 piece =
                        b.thrown(at, b.round(b.random(i) * 6.283, 0.10, 0.10 + 0.14 * b.random(i + 10)), 0.045, b.age);
                b.dull(
                        "splinter",
                        i,
                        piece,
                        0.07 + 0.05 * b.random(i + 30),
                        b.age * 0.4F + i,
                        IVORY,
                        1.0F - b.since(8, 16));
            }
        });
        FxEngine.scene(Fx.BONE_WALL, (b, s) -> {
            Vec3 middle = b.ahead.scale(-1.15);
            for (int i = -2; i <= 2; i++) {
                float own = b.since(Math.abs(i) * 0.6F, 4.0F + Math.abs(i) * 0.6F), sinks = b.age - 14.0F - Math.abs(i);
                if (own > 0.0F) {
                    Vec3 foot = middle.add(b.right.scale(i * 0.36)).add(b.ahead.scale(0.10 * i * i));
                    b.model(
                            "rib",
                            sinks > 0.0F ? "sink" : "close",
                            sinks > 0.0F ? sinks : 9.0F * own,
                            foot.add(0.0, b.floor(foot) - 0.05, 0.0),
                            Brush.along(b.ahead),
                            0.85F - 0.08F * Math.abs(i),
                            WHITE,
                            1.0F,
                            false);
                }
            }
            Vec3 hit = middle.add(0.0, 1.1, 0.0);
            Strokes.star(b, hit, 0.6, IVORY, b.since(2, 8));
            Strokes.sparks(b, hit, b.ahead.scale(-0.4), 5, 0.8, 0.9, IVORY, b.since(2, 11), 5);
            Strokes.dust(b, middle, 0.2, 0.9, 6, 0.2, DUST, b.since(0, 12), 3);
        });
        FxEngine.scene(Fx.ICE_BREAKS, (b, s) -> {
            Vec3 heart = breast(s.on());
            float run = Brush.out(b.since(0, 7)), gone = b.since(9, s.what().ticks());
            Strokes.star(b, heart, 0.7, ICE, b.since(0, 7));
            if (s.size() > 1.5F) {
                b.ground(
                        "frost",
                        Vec3.ZERO,
                        s.size() * Math.max(0.1, run),
                        0,
                        WHITE,
                        0.8F * (1.0F - gone),
                        false,
                        0.002);
                b.ground(
                        "thinring",
                        Vec3.ZERO,
                        s.size() * Math.max(0.1, run),
                        0,
                        ICE,
                        0.9F * (1.0F - gone),
                        true,
                        0.006);
            }
            for (int i = 0; i < b.many(12); i++) {
                double angle = i * 0.5236 + 0.4 * b.random(i),
                        far = (0.35 + 0.65 * b.random(i + 20)) * Math.max(1.0, s.size()) * run;
                Vec3 at = b.round(angle, far, heart.y * (1.0 - 0.85 * run) + 0.45 * Mth.sin(run * Mth.PI));
                b.sprite(
                        "flake",
                        i,
                        at,
                        0.13 + 0.08 * b.random(i + 40),
                        b.age * 0.25F + i,
                        i % 3 == 0 ? WHITE : ICE,
                        1.0F - gone);
            }
        });
    }

    private static void wisp(
            Brush b, FxEngine.Show s, Vec3 from, Vec3 to, float size, int core, int edge, float arrives, double bow) {
        float now = Brush.in(b.since(0, arrives));
        Vec3 way = to.subtract(from), side = across(way).scale((b.random(3) > 0.5F ? 1.0 : -1.0) * bow);
        Vec3[] line = new Vec3[6];
        for (int i = 0; i < line.length; i++) {
            float u = Math.max(0.0F, now - i * 0.055F);
            line[i] = from.add(way.scale(u))
                    .add(side.scale(Mth.sin(u * Mth.PI) * 0.6))
                    .add(0.0, 0.6 * bow * Mth.sin(u * Mth.PI), 0.0);
        }
        if (now < 1.0F) {
            Vec3 ahead = line[0].subtract(line[2]);
            b.model(
                    "soul_wisp",
                    "fly",
                    b.age * 1.2F,
                    line[0],
                    Brush.along(ahead.lengthSqr() < 1.0E-6 ? way : ahead),
                    size,
                    core,
                    1.0F,
                    true);
            b.sprite("glow", 0, line[0], 0.34 * size, 0.0F, edge, 0.6F);
            for (int i = 1; i < line.length; i++) {
                b.strip(
                        "streak",
                        line[i],
                        line[i - 1],
                        0.05 * size,
                        0.0F,
                        core,
                        0.55F * (1.0F - (i + 1) / 6.0F),
                        0.55F * (1.0F - i / 6.0F));
            }
        }
        Strokes.star(b, to, 0.35 * size + 0.1, core, b.since(arrives, arrives + 4.0F));
    }

    private static Vec3 breast(Entity one) {
        return new Vec3(0.0, one == null ? 1.0 : one.getBbHeight() * 0.58, 0.0);
    }

    private static Vec3 across(Vec3 way) {
        Vec3 flat = new Vec3(way.z, 0.0, -way.x);
        return flat.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : flat.normalize();
    }
}
