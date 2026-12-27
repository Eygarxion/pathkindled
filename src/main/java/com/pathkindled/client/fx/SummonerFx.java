package com.pathkindled.client.fx;

import com.pathkindled.kit.Fx;
import com.pathkindled.summon.Helper;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class SummonerFx {
    private static final int WHITE = 0xFFFFFF,
            SPIRIT = 0x4CE8D8,
            PALE = 0xC4FFF4,
            DEEP = 0x18A090,
            CURSE = 0x58E050,
            SAP = 0xB4FF90,
            VIOLET = 0x9448F0,
            LILAC = 0xD0A0FF,
            NIGHT = 0x12061E,
            IVORY = 0xF4EAD0,
            GRAVE = 0x46E8A0,
            SOIL = 0x6A5844;
    private static final int BEAR_DROPS = 37, WOLF_LANDS = 12;

    private SummonerFx() {}

    static void scenes() {
        FxEngine.scene(Fx.WOLF_CALLED, SummonerFx::wolfCalled);
        FxEngine.scene(Fx.WOLF_FORMS, SummonerFx::wolfForms);
        FxEngine.scene(Fx.HUNTING_HOWL, SummonerFx::howl);
        FxEngine.begin(Fx.HUNTED_MARK, what -> FxEngine.end(Fx.HUNTED_MARK, what.entity()));
        FxEngine.scene(Fx.HUNTED_MARK, SummonerFx::mark);
        FxEngine.scene(Fx.BEAR_CALLED, SummonerFx::bearCalled);
        FxEngine.scene(Fx.BEAR_RISES, SummonerFx::bearRises);
        FxEngine.scene(Fx.CURSE_GATHERS, SummonerFx::curseGathers);
        FxEngine.scene(Fx.CURSE_BREAKS, SummonerFx::curseBreaks);
        FxEngine.scene(Fx.ENFEEBLE, SummonerFx::enfeeble);
        FxEngine.begin(Fx.ENFEEBLED, what -> FxEngine.end(Fx.ENFEEBLED, what.entity()));
        FxEngine.scene(Fx.ENFEEBLED, SummonerFx::enfeebled);
        FxEngine.scene(Fx.ABYSS, SummonerFx::abyss);
        FxEngine.scene(Fx.ABYSS_PULL, (b, s) -> {
            Vec3 heart = new Vec3(0.0, 0.7, 0.0),
                    drain = s.what().to().subtract(s.what().at()).add(0.0, 0.1, 0.0);
            for (int i = 0; i < 4; i++) {
                float own = b.since(i * 0.8F, 7.0F + i);
                if (own > 0.0F && own < 1.0F) {
                    Vec3 start = heart.add(b.round(i * 1.57 + b.random(i), 0.25, 0.3 * b.random(i + 9)));
                    Vec3 head = start.lerp(drain, Brush.in(own)),
                            tail = start.lerp(drain, Brush.in(Math.max(0.0F, own - 0.25F)));
                    b.strip("dark", tail, head, 0.12 * (1.0 - 0.5 * own), b.age * 0.1F, VIOLET, 0.0F, 0.95F);
                    b.strip("streak", tail, head, 0.03, 0.0F, LILAC, 0.0F, 1.0F);
                }
            }
        });
        FxEngine.scene(Fx.GRAVE_CALLED, SummonerFx::graveCalled);
        FxEngine.scene(Fx.GRAVE_OPENS, SummonerFx::graveOpens);
        FxEngine.scene(Fx.BONE_SPIKES, SummonerFx::ribs);
        FxEngine.scene(Fx.BONE_BITE, SummonerFx::bite);
        FxEngine.scene(Fx.ARMY_CALLED, SummonerFx::army);
        FxEngine.scene(Fx.HELPER_HITS, SummonerFx::helperHits);
        FxEngine.scene(Fx.HELPER_GOES, SummonerFx::helperGoes);
    }

    private static double height(FxEngine.Show s) {
        return s.on() == null ? 1.8 : s.on().getBbHeight();
    }

    private static boolean ownEyes(FxEngine.Show s) {
        Minecraft minecraft = Minecraft.getInstance();
        return s.on() != null
                && minecraft.getCameraEntity() == s.on()
                && minecraft.options.getCameraType().isFirstPerson();
    }

    private static Helper.Kind kind(int number) {
        return Helper.Kind.values()[Math.floorMod(number, Helper.Kind.values().length)];
    }

    private static void lock(
            Brush b, Vec3 from, Vec3 bend, Vec3 to, float head, float tail, double half, int color, float alpha) {
        if (head <= tail || alpha <= 0.02F) {
            return;
        }
        Vec3 last = curve(from, bend, to, tail);
        int parts = 6;
        for (int i = 1; i <= parts; i++) {
            float share = i / (float) parts;
            Vec3 next = curve(from, bend, to, Mth.lerp(share, tail, head));
            b.strip(
                    "wind",
                    last,
                    next,
                    half * (0.3 + 0.7 * share),
                    b.age * 0.1F,
                    color,
                    alpha * (share - 1.0F / parts),
                    alpha * share);
            last = next;
        }
    }

    private static Vec3 curve(Vec3 a, Vec3 m, Vec3 z, float t) {
        return a.scale((1.0 - t) * (1.0 - t)).add(m.scale(2.0 * t * (1.0 - t))).add(z.scale(t * t));
    }

    private static void bits(
            Brush b,
            Vec3 middle,
            double wide,
            double low,
            double high,
            int count,
            float from,
            float until,
            int first,
            int second,
            int salt) {
        for (int i = 0; i < b.many(count); i++) {
            float start = from + b.random(salt + i) * (until - from) * 0.6F,
                    own = b.since(start, start + (until - from) * 0.4F);
            if (own <= 0.0F || own >= 1.0F) {
                continue;
            }
            Vec3 at = middle.add(b.round(
                    b.random(salt + i + 50) * 6.283 + own * 0.8,
                    wide * Math.sqrt(b.random(salt + i + 100)),
                    low + (high - low) * (0.3 * b.random(salt + i + 150) + 0.7 * Brush.out(own))));
            if (at.distanceToSqr(b.eye) > 1.7) {
                b.cube(
                        at,
                        0.035 * b.random(salt + i + 200, 0.6F, 1.5F) * (1.0 - own * 0.6),
                        b.tumble(salt + i, 0.1F),
                        i % 3 == 0 ? second : first,
                        0.95F * (1.0F - own),
                        true);
            }
        }
    }

    private static void echo(Brush b, Vec3 mouth, Vec3 way, float at, int count, float apart, double reach, int color) {
        Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0));
        side = side.lengthSqr() < 1.0E-4 ? b.right : side.normalize();
        Vec3 up = side.cross(way).normalize();
        for (int wave = 0; wave < count; wave++) {
            float own = (at - wave * apart) / 13.0F;
            if (own <= 0.0F || own >= 1.0F) {
                continue;
            }
            double out = 0.35 + reach * Brush.out(own), thick = 0.10 + 0.07 * own;
            float alpha = (1.0F - own) * Math.min(1.0F, own * 6.0F);
            int parts = 9;
            for (int plane = 0; plane < 2; plane++) {
                Vec3 across = plane == 0 ? up : side;
                Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
                float[] alphas = new float[parts + 1];
                for (int i = 0; i <= parts; i++) {
                    double angle = Mth.lerp(i / (double) parts, -0.62, 0.62);
                    Vec3 ray = way.scale(Math.cos(angle)).add(across.scale(Math.sin(angle)));
                    inner[i] = mouth.add(ray.scale(out - thick));
                    outer[i] = mouth.add(ray.scale(out));
                    alphas[i] = alpha * (i == 0 || i == parts ? 0.5F : 1.0F);
                }
                b.band("ray", inner, outer, alphas, color, 1.0F, 0.0F);
            }
        }
    }

    private static void wolfCalled(Brush b, FxEngine.Show s) {
        Vec3 palm = MageFx.hand(b, s, false);
        float gone = b.since(9, 15);
        b.sprite("glow", 0, palm, 0.22 + 0.2 * b.since(0, 7), 0.0F, SPIRIT, 0.8F * (1.0F - gone));
        Vec3 goal = b.at(2.45, 0.75, -1.55);
        for (int i = 0; i < 5; i++) {
            float head = Brush.out(b.since(2.0F + i * 0.5F, 8.0F + i * 0.5F)),
                    tail = Brush.ease(b.since(7.0F + i, 14.0F));
            Vec3 bend = palm.lerp(goal, 0.5)
                    .add(b.right.scale(0.5 * Math.sin(i * 2.3)))
                    .add(0.0, 0.35 * Math.cos(i * 1.7) - 0.15, 0.0);
            lock(
                    b,
                    palm,
                    bend,
                    goal.add(b.ahead.scale(0.25 * (i - 2))),
                    head,
                    tail,
                    0.09,
                    i % 2 == 0 ? SPIRIT : PALE,
                    0.9F);
        }
        bits(b, palm.lerp(goal, 0.6), 0.7, -0.2, 0.7, 10, 2, 15, SPIRIT, PALE, 300);
    }

    private static void wolfForms(Brush b, FxEngine.Show s) {
        float grown = b.since(0, 10), gone = b.since(16, 26);
        b.ground("glow", Vec3.ZERO, 1.7, 0, SPIRIT, 0.55F * grown * (1.0F - gone), true, 0.004);
        for (int i = 0; i < 8; i++) {
            double side = (i % 2 == 0 ? 1 : -1) * (0.18 + 0.10 * (i / 2 % 2)), high = 1.35 - 0.16 * (i / 2);
            float head = Brush.ease(b.since(i * 0.7F, 7.0F + i * 0.7F)),
                    tail = Brush.ease(b.since(5.0F + i * 0.7F, 13.0F + i * 0.7F));
            lock(
                    b,
                    b.at(0.9, high + 0.2, side * 0.6),
                    b.at(0.1, high + 0.55, side * 2.4),
                    b.at(-1.05, high - 0.35 - 0.15 * (i / 2), side),
                    head,
                    tail,
                    0.12,
                    i % 3 == 0 ? PALE : SPIRIT,
                    0.85F);
        }
        bits(b, Vec3.ZERO, 1.0, 0.1, 1.9, 18, 0, 24, SPIRIT, PALE, 40);
        for (int i = 0; i < 4; i++) {
            Vec3 paw = b.at(i < 2 ? 0.45 : -0.45, 0.0, i % 2 == 0 ? 0.24 : -0.24);
            float own = b.since(WOLF_LANDS + (i < 2 ? 0 : 1), WOLF_LANDS + 9);
            if (own > 0.0F) {
                b.ground("thinring", paw, 0.12 + 0.55 * Brush.out(own), 0, PALE, 1.0F - own, true, 0.006);
            }
        }
        Strokes.dust(b, Vec3.ZERO, 0.4, 1.2, 9, 0.16, 0xB8D8D4, b.since(WOLF_LANDS, WOLF_LANDS + 10), 700);
    }

    private static void howl(Brush b, FxEngine.Show s) {
        boolean wolf = s.amount() == 1;
        double high = height(s);
        float begins = wolf ? 9.0F : 4.0F;
        Vec3 look =
                s.on() == null ? b.ahead : Vec3.directionFromRotation(0.0F, s.on().getPreciseBodyRotation(s.partial()));
        Vec3 way = look.scale(wolf ? 0.55 : 0.35).add(0.0, 1.0, 0.0).normalize();
        Vec3 mouth = wolf
                ? look.scale(0.62).add(0.0, 1.45, 0.0)
                : new Vec3(0.0, high * (ownEyes(s) ? 1.15 : 0.92), 0.0).add(look.scale(ownEyes(s) ? 0.9 : 0.05));
        echo(b, mouth, way, b.age - begins, 5, 3.2F, wolf ? 2.0 : 2.7, wolf ? SPIRIT : PALE);
        float run = b.since(begins, begins + 16);
        if (run > 0.0F && run < 1.0F) {
            b.ground(
                    "thinring",
                    Vec3.ZERO,
                    0.5 + (wolf ? 2.6 : 4.6) * Brush.out(run),
                    0,
                    SPIRIT,
                    0.8F * (1.0F - run),
                    true,
                    0.005);
        }
        bits(b, mouth, 0.8, 0.0, 1.5, 9, begins, begins + 24, SPIRIT, PALE, 90);
    }

    private static void mark(Brush b, FxEngine.Show s) {
        int life = s.what().ticks();
        float come = Brush.out(b.since(0, 8)), gone = b.since(life - 8, life), alpha = come * (1.0F - gone);
        double high = height(s), wide = s.on() == null ? 0.6 : s.on().getBbWidth();
        Vec3 over = new Vec3(0.0, high + 0.62 + 0.04 * Mth.sin(b.age * 0.15F), 0.0);
        float beat = Mth.frac(b.age / 22.0F),
                kick = b.age < 10.0F ? 0.0F : 1.0F - b.since(0, 1) * Math.min(1.0F, beat * 4.0F);
        b.sprite("prey", 0, over, 0.30 * (1.8 - 0.8 * come) * (1.0 + 0.12 * kick), 0.0F, WHITE, alpha);
        b.sprite("glow", 0, over, 0.5, 0.0F, SPIRIT, 0.35F * alpha);
        Vec3 side = b.eye.multiply(1.0, 0.0, 1.0);
        side = side.lengthSqr() < 1.0E-3 ? b.right : new Vec3(-side.z, 0.0, side.x).normalize();
        for (int k = -1; k <= 1; k += 2) {
            for (int i = 0; i < 3; i++) {
                float own = Mth.frac(beat - i * 0.16F + 1.0F), far = 1.0F - Brush.out(own);
                double out = 0.42 + i * 0.17 + 0.35 * (1.0 - come) + 0.10 * far;
                b.sprite(
                        "echo",
                        0,
                        over.add(side.scale(k * out)),
                        0.17 + 0.045 * i,
                        k * Mth.HALF_PI,
                        i == 0 ? PALE : SPIRIT,
                        alpha * (0.35F + 0.65F * (1.0F - own)));
            }
        }
        for (int i = 0; i < 6; i++) {
            float own = b.age < 12.0F ? b.since(0, 12) : beat;
            double reach = wide * 0.7 + 0.35 + 0.8 * (1.0 - Brush.out(own));
            Vec3 at = b.round(i * 1.0472 + b.age * 0.01, reach, 0.0);
            double turn = i * 1.0472 + b.age * 0.01;
            Vec3 along = b.round(turn + Math.PI / 2.0, 0.16, 0.0), in = b.round(turn, 0.05, 0.0);
            double y = b.floor(at) + 0.03;
            b.plate(
                    "white",
                    0,
                    at.add(0.0, y, 0.0),
                    along,
                    in,
                    SPIRIT,
                    0.75F * alpha * (own < 0.15F ? own / 0.15F : 1.0F - own * own));
        }
    }

    private static void bearCalled(Brush b, FxEngine.Show s) {
        float held = b.since(3, 8), gone = b.since(43, 50);
        for (int side = 0; side < 2; side++) {
            Vec3 hand = MageFx.hand(b, s, side == 0);
            b.sprite("glow", 0, hand, 0.25 + 0.25 * b.since(4, 34), 0.0F, SPIRIT, 0.8F * held * (1.0F - gone));
            for (int i = 0; i < 3; i++) {
                Vec3 foot = b.at(1.1 + 0.9 * i, 0.0, (side == 0 ? 1 : -1) * (0.7 - 0.2 * i));
                foot = foot.add(0.0, b.floor(foot) + 0.05, 0.0);
                Vec3 bend = hand.lerp(foot, 0.5)
                        .add(b.right.scale(0.25 * Mth.sin(b.age * 0.35F + i * 2.0F + side)))
                        .add(0.0, -0.2, 0.0);
                lock(b, foot, bend, hand, held, 0.0F, 0.10, i == 1 ? PALE : SPIRIT, 0.85F * (1.0F - gone));
            }
        }
        bits(b, b.ahead.scale(1.4), 1.3, 0.0, 2.6, 16, 5, 46, SPIRIT, PALE, 500);
    }

    private static void bearRises(Brush b, FxEngine.Show s) {
        float open = Brush.ease(b.since(0, 9)), gone = b.since(46, 62), low = 1.0F - b.since(30, 40);
        b.ground(
                "cracks", Vec3.ZERO, 3.1 * (0.4 + 0.6 * open), 1, 0x0A1E1E, 0.85F * open * (1.0F - gone), false, 0.002);
        b.ground(
                "glow",
                Vec3.ZERO,
                3.0 * open,
                0,
                SPIRIT,
                0.75F * open * (0.35F + 0.65F * low) * (1.0F - gone),
                true,
                0.004);
        Strokes.blocks(b, 1.9, 13, 0.6, 0.55F, b.age, 36.0F, 100);
        Strokes.shards(b, Vec3.ZERO, 16, 0.12, 0.42, 0.26F, b.age - 1.0F, 44.0F, 140);
        for (int i = 0; i < b.many(26); i++) {
            double angle = i * 6.283 / b.many(26) + 0.2 * b.random(i);
            Vec3 foot = b.round(angle, 1.9 + 0.35 * b.random(i + 30), 0.0);
            double size = (0.45 + 0.45 * b.random(i + 60)) * open * low * (0.8 + 0.2 * Mth.sin(b.age * 0.6F + i));
            b.sprite(
                    "wisp",
                    (b.age * 0.6F + i * 3) % 8.0F,
                    foot.add(0.0, b.floor(foot) + size * 0.95, 0.0),
                    size,
                    0.0F,
                    i % 3 == 0 ? PALE : SPIRIT,
                    0.85F * low);
        }
        for (int i = 0; i < 6; i++) {
            float own = Mth.frac(b.age / 26.0F + i / 6.0F);
            double angle = i * 1.047 + own * 4.2, far = 2.1 - 0.9 * own;
            lock(
                    b,
                    b.round(angle, far, own * 2.6),
                    b.round(angle + 0.5, far * 0.95, own * 2.6 + 0.5),
                    b.round(angle + 1.0, far * 0.85, own * 2.6 + 1.1),
                    1.0F,
                    0.0F,
                    0.16,
                    i % 2 == 0 ? SPIRIT : PALE,
                    0.7F * low * open * Mth.sin(own * Mth.PI));
        }
        bits(b, Vec3.ZERO, 2.2, 0.0, 3.6, 30, 0, 46, SPIRIT, PALE, 200);
        echo(b, b.at(0.7, 3.2, 0.0), b.at(0.8, 0.45, 0.0).normalize(), b.age - 28.0F, 3, 3.0F, 2.6, PALE);
        float fell = b.age - BEAR_DROPS;
        if (fell > 0.0F) {
            float run = fell / 13.0F;
            b.ground("shock", Vec3.ZERO, 1.0 + 4.6 * Brush.out(run), 0, PALE, Math.max(0.0F, 1.0F - run), true, 0.006);
            Strokes.dust(b, Vec3.ZERO, 1.2, 4.6, 26, 0.34, 0xB0C8C0, fell / 18.0F, 800);
            Strokes.blocks(b, 1.4 + 0.22 * fell, 18, 0.55, 0.42F, fell, 13.0F, 840);
        }
    }

    private static void curseGathers(Brush b, FxEngine.Show s) {
        Vec3 palm = MageFx.hand(b, s, false).add(b.ahead.scale(0.12));
        for (int i = 0; i < b.many(18); i++) {
            float own = b.since(b.random(i) * 2.0F, 3.2F + b.random(i) * 2.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 far = palm.add(b.round(
                        b.random(i + 20) * 6.283, 0.9 + 0.5 * b.random(i + 30), 1.4 * (b.random(i + 40) - 0.45)));
                double turn = 1.6 * (1.0 - own);
                Vec3 off = far.subtract(palm).scale(1.0 - Brush.in(own));
                Vec3 at = palm.add(
                        off.x * Math.cos(turn) - off.z * Math.sin(turn),
                        off.y,
                        off.x * Math.sin(turn) + off.z * Math.cos(turn));
                b.cube(
                        at,
                        0.04 * (1.2 - 0.6 * own) * Mth.clamp(at.distanceTo(b.eye) - 0.45, 0.0, 1.0),
                        b.tumble(i, 0.3F),
                        i % 3 == 0 ? SAP : CURSE,
                        0.95F,
                        true);
            }
        }
        float grown = b.since(1.0F, 5.0F);
        b.sprite("glow", 0, palm, 0.2 + 0.35 * grown, 0.0F, CURSE, 0.8F);
        if (b.age < 5.4F) {
            b.model(
                    "curse_skull",
                    "form",
                    b.age * 1.2F,
                    palm.add(b.ahead.scale(0.1)),
                    b.facing(),
                    0.25F + 0.4F * grown,
                    WHITE,
                    1.0F,
                    true);
        } else {
            b.hoop(
                    "thinring",
                    palm.add(b.ahead.scale(0.25 + 0.5 * b.since(5.4F, 9))),
                    b.ahead,
                    0.2 + 0.55 * b.since(5.4F, 9),
                    CURSE,
                    1.0F - b.since(5.4F, 9));
        }
    }

    private static void curseBreaks(Brush b, FxEngine.Show s) {
        float burst = b.age - 3.0F;
        if (burst < 0.0F) {
            b.model(
                    "curse_skull",
                    "form",
                    5.0F + b.age * 0.33F,
                    Vec3.ZERO,
                    b.facing(),
                    1.25F + 0.1F * b.age,
                    WHITE,
                    1.0F,
                    true);
            b.sprite("glow", 0, Vec3.ZERO, 1.0, 0.0F, CURSE, 0.6F);
            return;
        }
        float t = burst / 14.0F;
        Strokes.star(b, Vec3.ZERO, 0.9, CURSE, burst / 6.0F);
        for (int i = 0; i < b.many(22); i++) {
            Vec3 way = new Vec3(b.random(i) - 0.5, b.random(i + 30) - 0.3, b.random(i + 60) - 0.5)
                    .normalize()
                    .scale(1.5 * Brush.out(t) * b.random(i + 90, 0.5F, 1.1F));
            b.cube(
                    way.add(0.0, -0.7 * t * t, 0.0),
                    0.07 * (1.0 - t) * b.random(i + 120, 0.6F, 1.4F),
                    b.tumble(i, 0.25F),
                    i % 4 == 0 ? SAP : i % 4 == 1 ? 0x2C9C38 : CURSE,
                    1.0F - t,
                    true);
        }
        for (int i = 0; i < 3; i++) {
            double angle = i * 2.094 + b.random(1);
            Vec3 at = b.round(
                    angle + 1.4 * t, 0.35 + 0.8 * Brush.out(t), 0.25 + 1.3 * t + 0.12 * Mth.sin(burst * 0.7F + i));
            b.sprite(
                    "skull",
                    0,
                    at,
                    0.17 * (1.0 - 0.4 * t),
                    0.2F * Mth.sin(burst * 0.6F + i),
                    CURSE,
                    0.95F * (1.0F - t));
        }
        b.ground("glow", new Vec3(0.0, 0.0, 0.0), 1.3, 0, CURSE, 0.35F * (1.0F - t), true, 0.004);
    }

    private static void enfeeble(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float open = Brush.out(b.since(0, 6)), gone = b.since(30, 42);
        b.ground("glow", Vec3.ZERO, reach * 1.15 * open, 0, CURSE, 0.5F * open * (1.0F - gone), true, 0.003);
        b.ground("cracks", Vec3.ZERO, reach * open, 0, 0x1A0C28, 0.8F * (1.0F - gone), false, 0.002);
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * 0.7 * open,
                2,
                CURSE,
                0.55F * (1.0F - gone) * (0.7F + 0.3F * Mth.sin(b.age * 0.5F)),
                true,
                0.006);
        int vines = Mth.clamp((int) (reach * reach * 0.85), 8, 24);
        for (int i = 0; i < vines; i++) {
            double far = reach * 0.93 * Math.sqrt((i + 0.5) / vines), angle = i * 2.399 + b.random(400) * 6.0;
            Vec3 foot = b.round(angle, far, 0.0);
            float start = (float) (far / reach * 4.0 + 1.5 * b.random(i)), own = b.age - start;
            if (own <= 0.0F) {
                continue;
            }
            float turn = (float)
                    (far > reach * 0.45
                            ? Math.atan2(-foot.x, -foot.z) + Math.PI + 1.1 * (b.random(i + 40) - 0.5)
                            : b.random(i + 40) * 6.283);
            float scale = (0.75F + 0.75F * b.random(i + 80)) * (float) (1.25 - 0.45 * far / reach);
            boolean dries = b.age > 28.0F;
            float sway = 0.05F * Mth.sin(b.age * 0.22F + i * 1.7F);
            b.model(
                    "thorn",
                    dries ? "wither" : "grow",
                    dries ? b.age - 28.0F : own * 1.25F,
                    foot.add(0.0, b.floor(foot) - 0.04, 0.0),
                    new Quaternionf()
                            .rotationY(turn)
                            .rotateX(-0.10F + sway)
                            .rotateZ(0.35F * (b.random(i + 120) - 0.5F)),
                    scale,
                    WHITE,
                    1.0F - b.since(34, 42),
                    false);
        }
        bits(b, Vec3.ZERO, reach * 0.9, 0.05, 1.7, (int) (reach * 8), 0, 38, CURSE, SAP, 1000);
        Strokes.shards(b, Vec3.ZERO, (int) (reach * 4), reach * 0.05, 0.22, 0.16F, b.age, 24.0F, 1200);
    }

    private static void enfeebled(Brush b, FxEngine.Show s) {
        int life = s.what().ticks();
        double wide = s.on() == null ? 0.6 : s.on().getBbWidth();
        float own = Math.min(14.0F, b.age * 1.4F), dries = b.age - (life - 12);
        for (int i = 0; i < 4; i++) {
            double angle = i * 1.571 + 0.5;
            Vec3 foot = b.round(angle, wide * 0.55 + 0.24, 0.0);
            Quaternionf turn = new Quaternionf()
                    .rotationY((float) (Math.atan2(-foot.x, -foot.z) + Math.PI + 1.15))
                    .rotateX(-0.25F);
            b.model(
                    "thorn",
                    dries > 0.0F ? "wither" : "grow",
                    dries > 0.0F ? dries : own,
                    foot.add(0.0, b.floor(foot) - 0.06, 0.0),
                    turn,
                    (float) Math.min(0.75, 0.30 + 0.22 * wide + 0.04 * i),
                    WHITE,
                    1.0F - b.since(life - 5, life),
                    false);
        }
        if (b.age < 14.0F) {
            Strokes.star(b, new Vec3(0.0, height(s) * 0.55, 0.0), 0.55, VIOLET, b.age / 7.0F);
        }
        for (int i = 0; i < 3; i++) {
            float fall = Mth.frac(b.age / 24.0F + i / 3.0F);
            Vec3 at = b.round(i * 2.094 + b.age * 0.03, wide * 0.5 + 0.12, height(s) * (0.85 - 0.75 * fall));
            b.sprite(
                    "mote",
                    1 + fall * 2.0F,
                    at,
                    0.05,
                    0.0F,
                    i == 0 ? LILAC : VIOLET,
                    Mth.sin(fall * Mth.PI) * (1.0F - b.since(life - 10, life)));
        }
    }

    private static void abyss(Brush b, FxEngine.Show s) {
        double reach = s.size();
        int life = s.what().ticks() - Ultimates.trace(Fx.ABYSS);
        Ultimates.abyssReaches(b, s);
        if (b.age >= life) {
            return;
        }
        float open = Brush.out(b.since(0, 8)),
                gone = Brush.ease(b.since(life - 10, life)),
                there = Math.min(1.0F, 0.35F + open) * (1.0F - gone);
        double wide = reach * (0.35 + 0.65 * open) * (1.0 - 0.75 * gone);
        b.ground("glow", Vec3.ZERO, wide * 1.12, 0, NIGHT, 0.95F * there, false, 0.002);
        b.ground("glow", Vec3.ZERO, wide * 0.8, 0, NIGHT, 0.95F * there, false, 0.004);
        int arms = 6, parts = 26;
        double spin = b.age * 0.085;
        for (int layer = 0; layer < 2; layer++) {
            for (int arm = 0; arm < arms; arm++) {
                Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
                float[] alphas = new float[parts + 1];
                for (int i = 0; i <= parts; i++) {
                    double share = i / (double) parts, r = wide * Math.pow(1.0 - share, 1.25) + 0.05;
                    double angle = arm * 6.2832 / arms
                            + layer * 0.52
                            - spin * (layer == 0 ? 1.0 : 1.35)
                            - 2.9 * share
                            - 0.6 * share * share;
                    double half = (layer == 0 ? 0.30 : 0.11) * (0.25 + 0.75 * (1.0 - share)) * wide / 4.5;
                    double bowl = 0.05 + layer * 0.04 + 0.55 * Math.pow(r / Math.max(0.1, wide), 2.0) * there;
                    Vec3 mid = b.round(angle, r, 0.0);
                    double floor = b.floor(mid) + bowl;
                    inner[i] = b.round(angle, Math.max(0.02, r - half), floor - 0.10 * half);
                    outer[i] = b.round(angle, r + half, floor + 0.10 * half);
                    alphas[i] = there * (float) (Math.min(1.0, share * 5.0) * (0.55 + 0.45 * share));
                }
                b.band(
                        layer == 0 ? "dark" : "slash_violet",
                        inner,
                        outer,
                        alphas,
                        layer == 0 ? (arm % 2 == 0 ? VIOLET : 0x5A20B0) : LILAC,
                        layer == 0 ? 3.0F : 2.0F,
                        b.age * 0.06F);
            }
        }
        for (int i = 0; i < 3; i++) {
            b.level("glow", new Vec3(0.0, 0.10 + 0.012 * i, 0.0), wide * (0.36 - 0.07 * i), 0.0F, 0x020004, there);
        }
        Strokes.ring(
                b,
                "ray",
                new Vec3(0.0, 0.13, 0.0),
                wide * 0.150,
                wide * 0.172,
                0.02,
                LILAC,
                0.8F * there,
                3.0F,
                (float) -spin * 2.0F);
        float beat = b.age % 20.0F / 20.0F;
        double close = wide * (1.0 - Brush.in(beat)) + 0.2;
        Strokes.ring(
                b,
                "ray",
                new Vec3(0.0, 0.10 + 0.55 * Math.pow(close / wide, 2.0), 0.0),
                close * 0.965,
                close,
                0.03,
                VIOLET,
                0.75F * there * Math.min(1.0F, beat * 5.0F),
                4.0F,
                0.0F);
        int stones = b.many(reach * 4.5);
        for (int i = 0; i < stones; i++) {
            float round = 34.0F + 16.0F * b.random(i), own = Mth.frac(b.age / round + b.random(i + 50));
            if (b.age < own * round) {
                continue;
            }
            double r = wide * (0.98 - 0.94 * Math.pow(own, 1.4)),
                    angle = b.random(i + 100) * 6.283 - 5.2 * own * own - 1.0 * own;
            Vec3 at = b.round(angle, r, 0.0);
            float size = (0.12F + 0.16F * b.random(i + 150))
                    * Math.min(1.0F, own * 8.0F)
                    * (own > 0.86F ? (1.0F - own) / 0.14F : 1.0F)
                    * there;
            double hop = 0.16 * Math.abs(Mth.sin(own * 21.0F + i));
            b.piece(
                    b.soil(at),
                    at.add(
                            0.0,
                            b.floor(at)
                                    + 0.08
                                    + hop * (1.0 - own)
                                    + 0.35 * Math.pow(r / wide, 2.0)
                                    - 0.22 * Math.max(0.0, own - 0.86) / 0.14,
                            0.0),
                    size,
                    b.tumble(i, 0.22F));
        }
        for (int i = 0; i < b.many(reach * 5.0); i++) {
            float own = Mth.frac(b.age / 26.0F + b.random(i + 300));
            double r = wide * (1.05 - own), angle = b.random(i + 350) * 6.283 - 3.6 * own;
            Vec3 at = b.round(angle, r, 0.25 + 1.1 * b.random(i + 400) * (1.0 - own) * (1.0 - own)),
                    before = b.round(angle + 0.25, r + 0.28, 0.3 + 1.1 * b.random(i + 400) * (1.1 - own) * (1.1 - own));
            b.strip("streak", before, at, 0.03, 0.0F, i % 3 == 0 ? LILAC : VIOLET, 0.0F, there * Mth.sin(own * Mth.PI));
        }
    }

    private static void graveCalled(Brush b, FxEngine.Show s) {
        Vec3 hand = MageFx.hand(b, s, false);
        float held = b.since(5, 9), gone = b.since(30, 36);
        b.sprite("glow", 0, hand, 0.22 + 0.18 * held, 0.0F, GRAVE, 0.7F * (1.0F - gone));
        for (int i = 0; i < 5; i++) {
            Vec3 foot = b.at(1.5 + 0.35 * i, 0.0, -0.9 + 0.3 * (i % 3 - 1));
            foot = foot.add(0.0, b.floor(foot) + 0.03, 0.0);
            Vec3 bend = hand.lerp(foot, 0.55)
                    .add(b.right.scale(0.18 * Mth.sin(b.age * 0.4F + i)))
                    .add(0.0, -0.25, 0.0);
            Vec3 last = foot;
            for (int part = 1; part <= 7 && held > 0.0F; part++) {
                Vec3 next = curve(foot, bend, hand, held * part / 7.0F);
                b.strip(
                        "streak",
                        last,
                        next,
                        0.025,
                        0.0F,
                        i % 2 == 0 ? GRAVE : 0xD0FFE8,
                        0.8F * (1.0F - gone),
                        0.8F * (1.0F - gone));
                last = next;
            }
            float climbs = Mth.frac(b.age / 14.0F + i * 0.37F);
            b.dull(
                    "splinter",
                    i,
                    curve(foot, bend, hand, climbs * held),
                    0.08,
                    b.age * 0.2F + i,
                    IVORY,
                    held * (1.0F - gone) * Mth.sin(climbs * Mth.PI));
        }
    }

    private static void graveOpens(Brush b, FxEngine.Show s) {
        int wait = s.amount() >> 4;
        float at = b.age - wait;
        if (at <= 0.0F) {
            return;
        }
        Helper.Kind who = kind(s.amount() & 15);
        float rise = who.rise, open = Brush.out(at / 7.0F), gone = Mth.clamp((at - rise - 10.0F) / 13.0F, 0.0F, 1.0F);
        double wide = who == Helper.Kind.GRAVE_GUARD ? 1.35 : 1.05;
        b.ground("crater", Vec3.ZERO, wide * 1.25 * open, 0, 0x2A2018, 0.95F * (1.0F - gone), false, 0.002);
        b.ground(
                "glow",
                Vec3.ZERO,
                wide * 1.35 * open,
                0,
                GRAVE,
                0.75F * open * (1.0F - Mth.clamp((at - rise) / 12.0F, 0.0F, 1.0F)),
                true,
                0.004);
        Vec3 caller = s.to();
        Vec3 stone = b.at(-0.35, 0.0, (caller.x * b.right.x + caller.z * b.right.z > 0.0 ? -1 : 1) * wide * 0.95);
        stone = stone.add(0.0, b.floor(stone), 0.0);
        float sinks = at - rise - 8.0F;
        b.model(
                "gravestone",
                sinks > 0.0F ? "sink" : "rise",
                sinks > 0.0F ? sinks : at,
                stone,
                b.facing().rotateY(0.25F * (b.random(3) - 0.5F)),
                who == Helper.Kind.GRAVE_GUARD ? 1.1F : 0.95F,
                WHITE,
                1.0F,
                false);
        for (int i = 0; i < b.many(12); i++) {
            double angle = i * 6.283 / b.many(12) + 0.3 * b.random(i);
            Vec3 foot =
                    b.round(angle, wide * (0.35 + 0.65 * Brush.out(at / 6.0F)) * b.random(i + 20, 0.85F, 1.15F), 0.0);
            float size = (0.18F + 0.17F * b.random(i + 40)) * Math.min(1.0F, at / 2.0F) * (1.0F - gone);
            b.piece(
                    b.soil(Vec3.ZERO),
                    foot.add(
                            0.0,
                            b.floor(foot)
                                    + size * 0.3
                                    + 0.45 * Mth.sin(Math.min(1.0F, at / 6.0F) * Mth.PI) * b.random(i + 60),
                            0.0),
                    size,
                    b.tumble(i, at < 6.0F ? 0.3F : 0.0F));
        }
        Strokes.shards(b, new Vec3(0.0, 0.1, 0.0), 9, 0.09, 0.30, 0.15F, at, 22.0F, 260);
        Strokes.dust(b, Vec3.ZERO, 0.4, wide * 1.5, 9, 0.24, SOIL, at / 14.0F, 300);
        bits(b, Vec3.ZERO, wide * 0.8, 0.0, 1.9, 13, wait, wait + rise + 8, GRAVE, 0xD8FFE8, 340);
    }

    private static void ribs(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float gone = b.since(27, 38);
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * Brush.out(b.since(0, 4)),
                3,
                0x2C241A,
                0.85F * (1.0F - gone),
                false,
                0.002);
        b.ground(
                "glow",
                Vec3.ZERO,
                reach * 0.9,
                0,
                GRAVE,
                0.45F * Brush.out(b.since(0, 5)) * (1.0F - b.since(8, 30)),
                true,
                0.004);
        int pairs = Mth.clamp((int) Math.round(reach * 1.7), 4, 9);
        for (int i = 0; i < pairs * 2; i++) {
            boolean left = i % 2 == 0;
            double along = ((i / 2) + 0.5) / pairs * 2.0 - 1.0,
                    wide = reach * 0.72 * Math.sqrt(Math.max(0.12, 1.0 - along * along * 0.85));
            Vec3 foot = b.at(along * reach * 0.88, 0.0, left ? -wide : wide);
            float own = b.age - (i / 2) * 0.45F - (left ? 0.0F : 0.7F);
            if (own <= 0.0F) {
                continue;
            }
            float scale = (float) Mth.clamp(wide / 1.75, 0.65, 2.0) * (0.92F + 0.16F * b.random(i));
            Vec3 in = b.right.scale(left ? 1.0 : -1.0).add(b.ahead.scale(0.18 * (b.random(i + 30) - 0.5)));
            float sinks = b.age - 27.0F - i * 0.25F;
            b.model(
                    "rib",
                    sinks > 0.0F ? "sink" : "close",
                    sinks > 0.0F ? sinks : own * 2.1F,
                    foot.add(0.0, b.floor(foot) - 0.05, 0.0),
                    Brush.along(in).rotateX(-0.35F * Math.min(1.0F, own / 4.0F)),
                    scale,
                    WHITE,
                    1.0F,
                    false);
            float broke = own / 9.0F;
            if (broke < 1.0F) {
                for (int k = 0; k < b.many(3); k++) {
                    Vec3 speed =
                            b.round(b.random(i * 7 + k) * 6.283, 0.09, 0.26 * b.random(i * 7 + k + 60, 0.6F, 1.2F));
                    b.piece(
                            b.soil(foot),
                            b.thrown(foot, speed, 0.05, own),
                            0.15F * (1.0F - broke),
                            b.tumble(i * 7 + k, 0.3F));
                }
            }
        }
        for (int i = 0; i < b.many(reach * 5.0); i++) {
            float own = b.since(4.0F + b.random(i) * 3.0F, 14.0F + b.random(i) * 6.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 from = b.at(
                        (b.random(i + 40) * 2.0 - 1.0) * reach * 0.8,
                        1.2 + 0.6 * b.random(i + 80),
                        0.5 * (b.random(i + 120) - 0.5));
                Vec3 to =
                        from.add(b.round(b.random(i + 160) * 6.283, 0.9 * Brush.out(own), 0.5 * own - 1.6 * own * own));
                b.dull("splinter", i, to, 0.09, b.age * 0.35F + i, IVORY, 1.0F - own);
            }
        }
    }

    private static void bite(Brush b, FxEngine.Show s) {
        double high = height(s) * 0.55;
        Vec3 middle = new Vec3(0.0, high, 0.0), side = b.right, up = new Vec3(0.0, 1.0, 0.0);
        float t = b.since(0, 9);
        for (int k = -1; k <= 1; k += 2) {
            double out = 0.62 - 0.42 * Brush.out(t);
            for (int i = -1; i <= 1; i++) {
                Vec3 at = middle.add(side.scale(k * (out + 0.08 * Math.abs(i)))).add(up.scale(0.30 * i));
                b.strip(
                        "slash_bone",
                        at.add(side.scale(k * 0.35)).add(up.scale(0.10 * i)),
                        at.subtract(side.scale(k * 0.12)),
                        0.08 * (1.0 - t),
                        0.0F,
                        WHITE,
                        0.0F,
                        1.0F - t);
            }
        }
        float crack = b.since(2, 18);
        if (crack > 0.0F) {
            Vec3 last = middle.add(up.scale(0.45)).add(side.scale(0.10));
            for (int i = 1; i <= 5; i++) {
                Vec3 next = middle.add(up.scale(0.45 - 0.18 * i))
                        .add(side.scale((i % 2 == 0 ? 1 : -1) * 0.11 * b.random(i, 0.5F, 1.2F)));
                Vec3 toEye = b.eye.subtract(middle).normalize().scale(0.45);
                b.rod(last.add(toEye), next.add(toEye), 0.018 * (1.0 - crack), IVORY, 1.0F - crack);
                last = next;
            }
        }
        Strokes.star(b, middle, 0.5, IVORY, b.since(1, 7));
        for (int i = 0; i < b.many(6); i++) {
            Vec3 at = b.thrown(middle, b.round(b.random(i) * 6.283, 0.11, 0.18 + 0.1 * b.random(i + 10)), 0.045, b.age);
            b.dull("splinter", i, at, 0.08, b.age * 0.4F + i, IVORY, 1.0F - b.since(10, 20));
        }
    }

    private static void army(Brush b, FxEngine.Show s) {
        float run = Brush.out(b.since(3, 18)), gone = b.since(52, 70);
        b.ground("glow", Vec3.ZERO, 6.2 * run, 0, GRAVE, 0.42F * run * (1.0F - gone), true, 0.003);
        b.ground("thinring", Vec3.ZERO, 0.6 + 5.6 * run, 0, 0xC8FFE0, 0.9F * (1.0F - b.since(10, 24)), true, 0.006);
        for (int i = 0; i < b.many(22); i++) {
            double angle = i * 2.399, far = (1.4 + 4.4 * Math.sqrt(b.random(i))) * run;
            Vec3 at = b.round(angle + b.age * 0.006, far, 0.0);
            b.dull(
                    "smoke",
                    1 + i % 5,
                    at.add(0.0, b.floor(at) + 0.22, 0.0),
                    0.55 + 0.3 * b.random(i + 30),
                    i,
                    0x9CD8BC,
                    0.30F * run * (1.0F - gone));
        }
        for (int i = 0; i < b.many(16); i++) {
            float own = b.since(9.0F + 14.0F * b.random(i + 60), 34.0F + 14.0F * b.random(i + 60));
            Vec3 foot = b.round(b.random(i + 90) * 6.283, 1.6 + 4.0 * b.random(i + 120), 0.0);
            foot = foot.add(0.0, b.floor(foot), 0.0);
            double tall = 2.4 * Mth.sin(Math.min(1.0F, own) * Mth.PI) * b.random(i + 150, 0.5F, 1.1F);
            b.strip("ray", foot, foot.add(0.0, tall, 0.0), 0.07, 0.0F, i % 3 == 0 ? 0xD8FFE8 : GRAVE, 0.75F, 0.0F);
        }
        bits(b, Vec3.ZERO, 5.4, 0.0, 2.8, 30, 6, 60, GRAVE, 0xD8FFE8, 700);
        float order = b.since(41, 55);
        if (order > 0.0F && order < 1.0F) {
            Strokes.pressure(
                    b, "slash_green", 1.0 + 6.5 * Brush.out(order), 0.75, 0.15, 1.5, GRAVE, 0.9F * (1.0F - order));
        }
        for (int side = 0; side < 2; side++) {
            b.sprite(
                    "glow",
                    0,
                    MageFx.hand(b, s, side == 0),
                    0.3 + 0.2 * b.since(8, 18),
                    0.0F,
                    GRAVE,
                    0.7F * b.since(2, 8) * (1.0F - b.since(44, 54)));
        }
    }

    private static void helperHits(Brush b, FxEngine.Show s) {
        double high = height(s) * 0.55;
        Vec3 middle =
                new Vec3(0.0, high, 0.0).subtract(b.ahead.scale((s.on() == null ? 0.6 : s.on().getBbWidth()) * 0.5));
        float t = b.t;
        switch (kind(s.amount())) {
            case SPIRIT_WOLF -> {
                double gap = 0.42 * (1.0 - Brush.out(b.since(0, 3)));
                for (int k = -1; k <= 1; k += 2) {
                    for (int i = -2; i <= 2; i++) {
                        Vec3 root = middle.add(b.right.scale(0.13 * i))
                                .add(0.0, k * (0.22 + gap + 0.03 * Math.abs(i)), 0.0);
                        b.strip(
                                "ray",
                                root,
                                root.add(0.0, -k * (Math.abs(i) == 2 ? 0.30 : 0.18), 0.0),
                                0.045,
                                0.0F,
                                i % 2 == 0 ? PALE : SPIRIT,
                                1.0F - t,
                                0.2F * (1.0F - t));
                    }
                }
                Strokes.sparks(b, middle, b.ahead.scale(-0.4), 7, 0.9, 1.2, SPIRIT, b.since(2, 11), 20);
            }
            case SPIRIT_BEAR -> {
                Vec3 way = b.right.scale(0.8).add(0.0, -0.6, 0.0);
                for (int i = -1; i <= 1; i++) {
                    Strokes.cut(
                            b,
                            middle.add(b.right.scale(0.16 * i)).add(0.0, 0.26 * i, 0.0),
                            way,
                            1.15 - 0.15 * Math.abs(i),
                            0.11,
                            SPIRIT,
                            b.since(Math.abs(i) * 0.6F, 9));
                }
                Vec3 foot = Vec3.ZERO;
                b.ground("thinring", foot, 0.5 + 2.0 * Brush.out(t), 0, PALE, 0.8F * (1.0F - t), true, 0.005);
                Strokes.dust(b, foot, 0.4, 2.0, 10, 0.24, 0xB0C8C0, t, 50);
            }
            case GHOUL -> {
                for (int i = -1; i <= 1; i++) {
                    Strokes.cut(
                            b,
                            middle.add(b.right.scale(0.12 * i)),
                            new Vec3(b.right.x * 0.35, 1.0, b.right.z * 0.35),
                            0.52,
                            0.035,
                            0xD85048,
                            b.since(i + 1, 9));
                }
                Strokes.drops(b, middle, b.ahead.scale(-0.4), 5, 0.12, 0.8, 0x8C2A28, b.age, 70);
            }
            default -> {
                Strokes.star(b, middle, 0.62, 0xD8E0E8, b.since(0, 6));
                b.hoop(
                        "thinring",
                        middle,
                        b.ahead,
                        0.2 + 0.7 * Brush.out(b.since(0, 8)),
                        0xC8D4DC,
                        0.9F * (1.0F - b.since(0, 8)));
                Strokes.dust(b, Vec3.ZERO, 0.3, 1.2, 7, 0.2, 0xA8A49C, t, 90);
            }
        }
    }

    private static void helperGoes(Brush b, FxEngine.Show s) {
        Helper.Kind who = kind(s.amount() & 15);
        double high = who.height, wide = who.width;
        if ((s.amount() & 16) != 0 && b.age < 13.0F) {
            b.model(who.id(), "vanish", b.age, Vec3.ZERO, b.facing(), 1.0F, WHITE, 1.0F - b.since(8, 13), false);
        }
        if (who.isSpirit()) {
            for (int i = 0; i < 7; i++) {
                double angle = i * 0.898 + b.random(i);
                Vec3 from = b.round(angle, wide * 0.4, high * b.random(i + 20, 0.2F, 0.8F));
                lock(
                        b,
                        from,
                        from.add(b.round(angle + 1.2, wide * 0.9 + 0.5, 0.35)),
                        from.add(b.round(angle + 2.9, wide * 0.5 + 0.3, 1.0 + 0.7 * b.random(i + 40))),
                        Brush.out(b.since(i * 0.6F, 15)),
                        Brush.ease(b.since(5, 22)),
                        0.10 + 0.05 * wide,
                        i % 2 == 0 ? SPIRIT : PALE,
                        0.8F);
            }
            bits(b, Vec3.ZERO, wide * 0.8, 0.1, high + 1.0, (int) (14 + 12 * wide), 0, 25, SPIRIT, PALE, 60);
            return;
        }
        for (int i = 0; i < b.many(16); i++) {
            Vec3 from = b.round(b.random(i) * 6.283, wide * 0.35, high * b.random(i + 20, 0.25F, 0.95F));
            Vec3 at = b.thrown(
                    from,
                    b.round(b.random(i + 40) * 6.283, 0.05, 0.10 * b.random(i + 60)),
                    0.05,
                    Math.max(0.0F, b.age - 3.0F));
            b.dull(
                    "splinter",
                    i,
                    at,
                    0.10 * b.random(i + 80, 0.7F, 1.3F),
                    i + (at.y > b.floor(at) + 0.08 ? b.age * 0.3F : 0.0F),
                    IVORY,
                    1.0F - b.since(17, 26));
        }
        Strokes.dust(b, Vec3.ZERO, 0.2, wide + 0.7, 10, 0.26, SOIL, b.since(4, 20), 120);
        b.ground("glow", Vec3.ZERO, wide + 0.8, 0, GRAVE, 0.5F * (1.0F - b.t), true, 0.004);
        bits(b, Vec3.ZERO, wide * 0.7, 0.1, high + 0.6, 9, 2, 25, GRAVE, 0xD8FFE8, 160);
    }
}
