package com.pathkindled.client.fx;

import com.pathkindled.kit.Fx;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class RelicFx {
    private static final int WHITE = 0xFFFFFF, PALE = 0xE8FFF0, LEAF = 0x6FA83C;

    private RelicFx() {}

    static void scenes() {
        FxEngine.scene(Fx.BELL_TOLLS, RelicFx::tolls);
        FxEngine.scene(Fx.DECREE, RelicFx::decree);
        FxEngine.scene(Fx.ROOTS_GIVE, RelicFx::roots);
        FxEngine.scene(Fx.SLIPS_AWAY, RelicFx::slips);
        FxEngine.scene(Fx.NOT_YET, RelicFx::notYet);
        FxEngine.scene(Fx.BRAND_ANSWERS, RelicFx::answers);
    }

    private static double tall(FxEngine.Show s) {
        return s.on() == null ? 1.8 : s.on().getBbHeight();
    }

    private static double wide(FxEngine.Show s) {
        return s.on() == null ? 0.6 : s.on().getBbWidth();
    }

    private static void tolls(Brush b, FxEngine.Show s) {
        double reach = s.size();
        for (int i = 0; i < 3; i++) {
            float own = b.since(i * 4.0F, 14.0F + i * 5.0F);
            if (own > 0.0F && own < 1.0F) {
                double far = Mth.lerp(Brush.out(own), 0.5, reach);
                Strokes.ring(
                        b,
                        "shock",
                        Vec3.ZERO,
                        far * 0.86,
                        far,
                        0.02 + 0.01 * i,
                        i == 0 ? WHITE : s.amount(),
                        (0.85F - 0.22F * i) * (1.0F - own),
                        6.0F,
                        b.age * 0.01F);
                Strokes.pressure(b, "wind", far, 0.05, 0.0, 0.55 * (1.0 - own), s.amount(), 0.35F * (1.0F - own));
            }
        }
        Vec3 at = new Vec3(0.0, tall(s) * 0.62, 0.0).add(b.right.scale(0.45)).add(b.ahead.scale(0.25));
        Strokes.star(b, at, 0.5, s.amount(), b.since(0, 7));
        Strokes.sparks(b, at, new Vec3(0.0, 0.1, 0.0), 8, 0.7, 1.2, s.amount(), b.since(0, 12), 5);
    }

    private static void decree(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float press = Brush.in(b.since(0, 5)), stays = 1.0F - b.since(20, 34);
        double half = 1.5 - 0.35 * press;
        b.level("ring", new Vec3(0.0, 0.9 * (1.0 - press) + 0.03, 0.0), half, b.age * 0.01F, s.amount(), 0.95F * stays);
        b.level(
                "thinring",
                new Vec3(0.0, 0.9 * (1.0 - press) + 0.035, 0.0),
                half * 0.72,
                -b.age * 0.015F,
                WHITE,
                0.8F * stays);
        for (int i = 0; i < 2; i++) {
            float own = b.since(5.0F + i * 5.0F, 20.0F + i * 7.0F);
            if (own > 0.0F && own < 1.0F) {
                double far = Mth.lerp(Brush.out(own), half, reach);
                Strokes.ring(
                        b,
                        "shock",
                        Vec3.ZERO,
                        far * 0.92,
                        far,
                        0.02 + 0.01 * i,
                        i == 0 ? s.amount() : WHITE,
                        0.75F * (1.0F - own),
                        9.0F,
                        0.0F);
            }
        }
        Strokes.star(b, new Vec3(0.0, 0.4, 0.0), 1.2, s.amount(), b.age > 5.0F ? b.since(5, 13) : -1.0F);
        for (int i = 0; i < b.many(12); i++) {
            float own = b.since(5.0F + i * 0.7F, 22.0F + i * 0.7F);
            Vec3 foot = b.round(i * 0.5236, half * 0.9, 0.0);
            b.strip(
                    "ray",
                    foot,
                    foot.add(0.0, 1.6 * Brush.out(own), 0.0),
                    0.06,
                    0.0F,
                    s.amount(),
                    0.8F * (1.0F - own),
                    0.0F);
        }
    }

    private static void roots(Brush b, FxEngine.Show s) {
        b.ground("thinring", Vec3.ZERO, 0.4 + 0.5 * Brush.out(b.t), 0, s.amount(), 0.5F * (1.0F - b.t), true, 0.01);
        for (int i = 0; i < b.many(9); i++) {
            float own = b.since(i, 14.0F + i);
            if (own > 0.0F && own < 1.0F) {
                Vec3 at = b.round(i * 0.698 + own * 2.2, 0.35 + 0.25 * b.random(i), 0.1 + tall(s) * 0.8 * own);
                b.box(
                        at,
                        0.055,
                        0.012,
                        0.035,
                        b.tumble(i, 0.25F),
                        own < 0.6F ? LEAF : s.amount(),
                        1.0F - own * own,
                        own >= 0.6F);
            }
        }
    }

    private static void slips(Brush b, FxEngine.Show s) {
        double high = tall(s), side = wide(s);
        for (int i = 0; i < b.many(16); i++) {
            Vec3 from = new Vec3(
                    (b.random(i) - 0.5) * side * 1.6, high * b.random(i + 20), (b.random(i + 40) - 0.5) * side * 1.6);
            Vec3 at = from.add(b.right.scale((i % 2 == 0 ? 0.8 : -0.8) * Brush.out(b.t)))
                    .add(0.0, 0.25 * b.t, 0.0);
            b.box(
                    at,
                    0.10,
                    0.16,
                    0.012,
                    b.tumble(i, 0.12F),
                    i % 3 == 0 ? WHITE : s.amount(),
                    0.75F * (1.0F - b.t),
                    true);
        }
        Vec3 middle = new Vec3(0.0, high * 0.55, 0.0);
        Strokes.cut(b, middle, b.right.scale(0.7).add(0.0, 0.7, 0.0), 1.3, 0.09, s.amount(), b.since(0, 8));
        b.sprite("glow", 0, middle, 0.8, 0.0F, s.amount(), 0.6F * (1.0F - b.since(0, 7)));
    }

    private static void notYet(Brush b, FxEngine.Show s) {
        double high = tall(s);
        Vec3 heart = new Vec3(0.0, high * 0.66, 0.0);
        float in = b.since(0, 18), beat = b.age - 20.0F;
        for (int i = 0; i < b.many(26); i++) {
            float own = Mth.clamp(in * 1.4F - 0.4F * b.random(i), 0.0F, 1.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 from = b.round(i * 0.9, 2.6, high * (b.random(i + 30) * 1.4 - 0.1)),
                        at = from.lerp(heart, Brush.in(own)),
                        tail = from.lerp(heart, Brush.in(Math.max(0.0F, own - 0.12F)));
                b.strip("ray", tail, at, 0.05, 0.0F, i % 3 == 0 ? PALE : s.amount(), 0.0F, 0.9F);
            }
        }
        b.ground("shade", Vec3.ZERO, 1.7, 0, 0x06120C, 0.7F * (1.0F - b.since(18, 34)), false, 0.004);
        if (beat < 0.0F) {
            return;
        }
        Strokes.star(b, heart, 1.5, PALE, b.since(20, 30));
        for (int i = 0; i < 2; i++) {
            float own = b.since(20.0F + 8.0F * i, 32.0F + 9.0F * i);
            if (own > 0.0F && own < 1.0F) {
                double far = Mth.lerp(Brush.out(own), 0.4, 3.4 - i);
                Strokes.ring(
                        b,
                        "shock",
                        Vec3.ZERO,
                        far * 0.84,
                        far,
                        0.02 + 0.01 * i,
                        i == 0 ? PALE : s.amount(),
                        0.8F * (1.0F - own),
                        5.0F,
                        0.0F);
            }
        }
        for (int i = 0; i < b.many(14); i++) {
            float own = b.since(20.0F + i * 0.6F, 40.0F + i * 0.3F);
            Vec3 at = b.round(i * 0.449 + own, 0.6 + 0.2 * b.random(i), high * 1.2 * own);
            b.sprite("glow", 0, at, 0.10, 0.0F, s.amount(), 0.9F * (1.0F - own));
        }
    }

    private static void answers(Brush b, FxEngine.Show s) {
        Vec3 middle = new Vec3(0.0, tall(s) * 0.58, 0.0).subtract(b.ahead.scale(wide(s) * 0.5 + 0.08));
        b.sprite("glow", 0, middle, 0.55, 0.0F, s.amount(), 0.8F * (1.0F - b.since(0, 7)));
        Strokes.star(b, middle, 0.75, s.amount(), b.since(0, 9));
        Strokes.sparks(b, middle, b.ahead.scale(-0.35), 10, 1.0, 1.3, s.amount(), b.since(0, 13), 11);
    }
}
