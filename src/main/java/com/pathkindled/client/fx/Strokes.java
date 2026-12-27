package com.pathkindled.client.fx;

import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class Strokes {
    private Strokes() {}

    static void cut(Brush b, Vec3 middle, Vec3 way, double length, double half, int color, float t) {
        if (t < 0.0F || t >= 1.0F) {
            return;
        }
        Vec3 reach = way.normalize().scale(length * (0.35 + 0.65 * Brush.out(t * 2.5F)));
        double wide = half * (1.0 - t) * (1.0 - t);
        float alpha = Math.min(1.0F, (1.0F - t) * 1.6F);
        for (int side = -1; side <= 1; side += 2) {
            b.strip("ray", middle, middle.add(reach.scale(side)), wide, 0.0F, color, alpha, 0.0F);
            b.strip("ray", middle, middle.add(reach.scale(side * 0.8)), wide * 0.45, 0.0F, 0xFFFFFF, alpha, 0.0F);
        }
    }

    static void sparks(
            Brush b, Vec3 from, Vec3 way, int count, double speed, double spread, int color, float t, int salt) {
        if (t <= 0.0F || t >= 1.0F) {
            return;
        }
        for (int i = 0; i < b.many(count); i++) {
            Vec3 off = way.add(
                            (b.random(salt + i) - 0.5) * spread,
                            (b.random(salt + i + 40) - 0.35) * spread,
                            (b.random(salt + i + 80) - 0.5) * spread)
                    .scale(speed * b.random(salt + i + 120, 0.5F, 1.2F));
            double far = Brush.out(t);
            Vec3 at = from.add(off.scale(far)).add(0.0, -0.9 * t * t, 0.0);
            b.strip(
                    "streak",
                    at.subtract(off.scale(0.22 * (1.0F - t))),
                    at,
                    0.022 + 0.016 * b.random(salt + i + 160),
                    0.0F,
                    color,
                    0.0F,
                    1.0F - t * t);
        }
    }

    static void dust(
            Brush b, Vec3 middle, double from, double to, int count, double size, int color, float t, int salt) {
        if (t <= 0.0F || t >= 1.0F) {
            return;
        }
        double reach = Mth.lerp(Brush.out(t), from, to);
        for (int i = 0; i < b.many(count); i++) {
            double angle = (i + b.random(salt + i)) * 6.283 / b.many(count);
            Vec3 at = middle.add(b.round(angle, reach * b.random(salt + i + 30, 0.75F, 1.1F), 0.0));
            b.dull(
                    "dust",
                    t * 6.0F,
                    at.add(0.0, b.floor(at) + 0.12 + 0.35 * t * b.random(salt + i + 60), 0.0),
                    size * (0.6 + 0.7 * t),
                    i,
                    color,
                    0.85F * (1.0F - t));
        }
    }

    static void blocks(Brush b, double reach, int count, double height, float size, float at, float stays, int salt) {
        if (at <= 0.0F || at >= stays) {
            return;
        }
        float share = at / stays, up = Mth.sin(share * Mth.PI);
        for (int i = 0; i < b.many(count); i++) {
            double angle = (i + 0.7 * b.random(salt + i)) * 6.283 / b.many(count);
            Vec3 foot = b.round(angle, reach * b.random(salt + i + 30, 0.9F, 1.1F), 0.0);
            BlockState soil = b.soil(foot);
            float own = size * b.random(salt + i + 60, 0.7F, 1.2F) * Math.min(1.0F, (1.0F - share) * 4.0F);
            Quaternionf turn = new Quaternionf()
                    .rotationY((float) -angle)
                    .rotateX((b.random(salt + i + 90) - 0.5F) * 0.8F * up)
                    .rotateZ(-0.45F * up);
            b.piece(
                    soil,
                    foot.add(
                            0.0,
                            b.floor(foot)
                                    - own * 0.5
                                    + (height * b.random(salt + i + 120, 0.6F, 1.1F) + own * 0.4) * up,
                            0.0),
                    own,
                    turn);
        }
    }

    static void shards(
            Brush b, Vec3 from, int count, double out, double up, float size, float at, float stays, int salt) {
        if (at <= 0.0F || at >= stays) {
            return;
        }
        for (int i = 0; i < b.many(count); i++) {
            double angle = (i + b.random(salt + i)) * 6.283 / b.many(count);
            Vec3 speed =
                    b.round(angle, out * b.random(salt + i + 30, 0.4F, 1.2F), up * b.random(salt + i + 60, 0.6F, 1.2F));
            Vec3 place = b.thrown(from, speed, 0.05, at);
            float left = Mth.clamp((stays - at) / 6.0F, 0.0F, 1.0F);
            b.piece(
                    b.soil(from),
                    place.add(0.0, size * 0.3, 0.0),
                    size * b.random(salt + i + 90, 0.5F, 1.2F) * left,
                    b.tumble(salt + i, at < 14.0F ? 0.35F : 0.0F));
        }
    }

    static void crescent(
            Brush b,
            String name,
            Vec3 middle,
            double inner,
            double outer,
            double from,
            double to,
            double tilt,
            int color,
            float alpha,
            boolean tail) {
        if (alpha <= 0.02F || Math.abs(to - from) < 0.02) {
            return;
        }
        int parts = Mth.clamp((int) (Math.abs(to - from) * 9.0), 4, 44);
        Vec3[] in = new Vec3[parts + 1], out = new Vec3[parts + 1];
        float[] alphas = new float[parts + 1];
        for (int i = 0; i <= parts; i++) {
            float share = i / (float) parts;
            double angle = Mth.lerp(share, from, to),
                    narrow = tail ? 0.35 + 0.65 * share : Math.sin(share * Math.PI) * 0.85 + 0.15,
                    high = Math.sin(angle) * tilt;
            in[i] = middle.add(b.round(angle, outer - (outer - inner) * narrow, high * 0.8));
            out[i] = middle.add(b.round(angle, outer, high));
            alphas[i] = alpha * (tail ? share : (float) Math.pow(Math.sin(share * Math.PI), 0.6));
        }
        b.band(name, in, out, alphas, color, 1.0F, 0.0F);
    }

    static void ring(
            Brush b,
            String name,
            Vec3 middle,
            double inner,
            double outer,
            double lift,
            int color,
            float alpha,
            float repeat,
            float turn) {
        if (alpha <= 0.02F) {
            return;
        }
        int parts = 40;
        Vec3[] in = new Vec3[parts + 1], out = new Vec3[parts + 1];
        float[] alphas = new float[parts + 1];
        for (int i = 0; i <= parts; i++) {
            double angle = i * Math.PI * 2.0 / parts + turn;
            in[i] = middle.add(b.round(angle, inner, 0.0));
            out[i] = middle.add(b.round(angle, outer, lift));
            alphas[i] = alpha;
        }
        b.band(name, in, out, alphas, color, repeat, 0.0F);
    }

    static void drops(
            Brush b, Vec3 from, Vec3 way, int count, double speed, double spread, int color, float at, int salt) {
        for (int i = 0; i < b.many(count); i++) {
            Vec3 throwing = way.add(
                            (b.random(salt + i) - 0.5) * spread,
                            (b.random(salt + i + 40) - 0.2) * spread,
                            (b.random(salt + i + 80) - 0.5) * spread)
                    .scale(speed * b.random(salt + i + 120, 0.5F, 1.2F));
            Vec3 place = from.add(throwing.scale(at)).add(0.0, -0.022 * at * at, 0.0);
            if (at > 0.0F && place.y > b.floor(place)) {
                b.dull(
                        "drop",
                        i,
                        place,
                        0.05 + 0.05 * b.random(salt + i + 160),
                        b.random(salt + i + 200) * 0.6F,
                        color,
                        1.0F);
            }
        }
    }

    static void pressure(
            Brush b, String name, double reach, double half, double low, double high, int color, float alpha) {
        if (alpha <= 0.02F) {
            return;
        }
        int parts = 14;
        Vec3[] foot = new Vec3[parts + 1], head = new Vec3[parts + 1];
        float[] alphas = new float[parts + 1];
        for (int i = 0; i <= parts; i++) {
            double angle = Mth.lerp(i / (double) parts, -half, half), bow = Math.cos(angle / half * Math.PI / 2.0);
            double middle = (low + high) / 2.0, tall = (high - low) / 2.0 * (0.25 + 0.75 * bow);
            foot[i] = b.round(angle, reach, middle - tall);
            head[i] = b.round(angle, reach * (1.0 - 0.10 * bow), middle + tall);
            alphas[i] = alpha * (float) Math.pow(Math.max(0.0, bow), 0.5);
        }
        b.band(name, foot, head, alphas, color, 1.0F, 0.0F);
    }

    static void star(Brush b, Vec3 at, double half, int color, float t) {
        if (t < 0.0F || t >= 1.0F) {
            return;
        }
        double size = half * (1.0 - 0.6 * t);
        b.sprite("spark", t * 4.0F, at, size, 0.3F, 0xFFFFFF, 1.0F - t * t);
        b.sprite("spark", t * 4.0F, at, size * 0.8, 1.08F, color, 1.0F - t * t);
        b.sprite("glow", 0, at, size * 1.3, 0.0F, color, 0.5F * (1.0F - t));
    }
}
