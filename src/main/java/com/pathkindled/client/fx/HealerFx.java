package com.pathkindled.client.fx;

import com.pathkindled.kit.Fx;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class HealerFx {
    private static final int WHITE = 0xFFFFFF, GOLD = 0xFFD060, PALE = 0xFFF0B8, AMBER = 0xF0A830, BLUSH = 0xFFD8D8;

    private HealerFx() {}

    static void scenes() {
        FxEngine.scene(Fx.HEAL_SPARK, HealerFx::spark);
        FxEngine.scene(Fx.HEAL_BLOOM, HealerFx::bloom);
        FxEngine.scene(Fx.RENEWAL, (b, s) -> {
            crosses(b, s, 4, 0.55, 0.5, 1.5, 0, 15);
            b.sprite("glow", 0, heart(s), 0.55, 0.0F, GOLD, 0.35F * Mth.sin(b.t * Mth.PI));
        });
        FxEngine.scene(Fx.LIGHT_GATHERS, HealerFx::gathers);
        FxEngine.scene(Fx.CIRCLE_OF_LIGHT, HealerFx::circle);
        FxEngine.scene(Fx.CIRCLE_TOUCH, (b, s) -> {
            float own = b.age - s.amount();
            if (own > 0.0F) {
                double high = height(s) * Brush.ease(own / 13.0F);
                b.level(
                        "thinring",
                        new Vec3(0.0, high, 0.0),
                        0.62,
                        0.0F,
                        PALE,
                        0.9F * Mth.sin(Math.min(1.0F, own / 14.0F) * Mth.PI));
                b.sprite(
                        "glow",
                        0,
                        new Vec3(0.0, high * 0.8, 0.0),
                        0.7,
                        0.0F,
                        GOLD,
                        0.45F * Mth.sin(Math.min(1.0F, own / 14.0F) * Mth.PI));
                crosses(b, s, 6, 0.6, 0.3, 1.7, s.amount(), 18);
            }
        });
        FxEngine.scene(Fx.MIRACLE_CALL, (b, s) -> {
            Vec3 breast = hands(b, s);
            float out = b.since(8, 14);
            b.sprite("glow", 0, breast, 0.2 + 0.5 * b.since(0, 8), 0.0F, BLUSH, 0.8F * (1.0F - out));
            b.model(
                    "light_blossom",
                    "open",
                    9.0F * b.since(1, 9),
                    breast.add(0.0, 0.1 + 1.6 * Brush.in(out), 0.0),
                    new Quaternionf().rotationY(b.age * 0.12F),
                    0.35F + 0.5F * b.since(0, 9),
                    WHITE,
                    1.0F - out,
                    true);
        });
        FxEngine.begin(Fx.MIRACLE, what -> FxEngine.end(Fx.MIRACLE, what.at()));
        FxEngine.scene(Fx.MIRACLE, HealerFx::miracle);
        FxEngine.scene(Fx.MIRACLE_BLOOM, (b, s) -> {
            Vec3 over = new Vec3(0.0, height(s) + 0.45, 0.0);
            float gone = b.since(11, 18);
            if (!ownEyes(s)) {
                b.model(
                        "light_blossom",
                        "open",
                        Math.min(12.0F, b.age * 1.6F),
                        over.add(0.0, 0.25 * b.t, 0.0),
                        new Quaternionf().rotationY(b.age * 0.1F),
                        0.75F,
                        WHITE,
                        1.0F - gone,
                        true);
            }
            crosses(b, s, 5, 0.55, 0.4, 1.6, 0, 17);
        });
        FxEngine.scene(Fx.WARD_WEAVE, HealerFx::weave);
        FxEngine.begin(Fx.HOLY_WARD, what -> FxEngine.end(Fx.HOLY_WARD, what.entity()));
        FxEngine.scene(Fx.HOLY_WARD, HealerFx::ward);
        FxEngine.eachTick(
                Fx.HOLY_WARD,
                (what, age) -> age < 10
                        || !(Minecraft.getInstance().level.getEntity(what.entity()) instanceof LivingEntity kept)
                        || kept.getAbsorptionAmount() > 0.0F);
        FxEngine.scene(Fx.SANCTUARY, HealerFx::sanctuary);
        FxEngine.scene(Fx.ANGEL_CALLED, HealerFx::angelCalled);
        FxEngine.scene(Fx.ANGEL_LEAVES, HealerFx::angelLeaves);
        FxEngine.scene(Fx.ANGEL_FALLS, HealerFx::angelFalls);
        FxEngine.begin(Fx.ANGEL_WINGS, what -> FxEngine.end(Fx.ANGEL_WINGS, what.entity()));
        FxEngine.eachTick(
                Fx.ANGEL_WINGS,
                (what, age) -> age < 8
                        || Minecraft.getInstance().level.getEntity(what.target()) instanceof LivingEntity angel
                                && angel.isAlive());
        FxEngine.scene(Fx.ANGEL_WINGS, HealerFx::angelWings);
        FxEngine.scene(Fx.SMITE_CALL, (b, s) -> {
            Vec3 fist = MageFx.hand(b, s, false);
            Vec3 look = s.on() == null ? b.ahead : s.on().getViewVector(s.partial());
            b.sprite(
                    "spark",
                    0,
                    fist,
                    (ownEyes(s) ? 0.35 : 1.0) * (0.16 + 0.3 * Mth.sin(b.t * Mth.PI)),
                    b.age * 0.2F,
                    PALE,
                    1.0F);
            if (b.age > 4.0F) {
                b.strip("ray", fist, fist.add(look.scale(1.5)), 0.09 * (1.0 - b.since(4, 7)), 0.0F, PALE, 1.0F, 0.0F);
            }
            Vec3 staff = b.right.scale(0.55).add(b.ahead.scale(0.25));
            b.ground(
                    "shock",
                    staff,
                    0.75 * Brush.out(b.since(5, 7)),
                    0,
                    GOLD,
                    0.8F * (b.age > 4.8F ? 1.0F - b.since(5.4F, 7) : 0.0F),
                    true,
                    0.004);
        });
        FxEngine.scene(Fx.SMITE, HealerFx::smite);
        FxEngine.scene(Fx.HAMMER_FORMS, HealerFx::hammerForms);
        FxEngine.scene(Fx.HAMMER_STRIKE, HealerFx::hammerStrike);
        FxEngine.begin(Fx.JUDGMENT_CALL, what -> FxEngine.end(Fx.JUDGMENT_CALL, what.entity()));
        FxEngine.scene(Fx.JUDGMENT_CALL, HealerFx::judgmentCall);
        FxEngine.begin(Fx.JUDGMENT_RAY, what -> FxEngine.end(Fx.JUDGMENT_RAY, what.entity()));
        FxEngine.scene(Fx.JUDGMENT_RAY, HealerFx::ray);
        FxEngine.scene(Fx.JUDGMENT_HIT, (b, s) -> {
            Vec3 heart = heart(s);
            Strokes.star(b, heart, 0.9, PALE, b.since(0, 6));
            for (int i = 0; i < b.many(9); i++) {
                float own = b.since(b.random(i) * 3.0F, 8.0F + b.random(i) * 6.0F);
                if (own > 0.0F && own < 1.0F) {
                    Vec3 at = b.round(
                            b.random(i + 20) * 6.283, 0.25 + 0.35 * b.random(i + 40), heart.y * 0.5 + own * 2.6);
                    b.rod(at, at.add(0.0, 0.45 * (1.0 - own), 0.0), 0.035, i % 2 == 0 ? WHITE : GOLD, 1.0F - own);
                }
            }
        });
    }

    private static double height(FxEngine.Show s) {
        return s.on() == null ? 1.8 : s.on().getBbHeight();
    }

    private static Vec3 heart(FxEngine.Show s) {
        return new Vec3(0.0, height(s) * 0.62, 0.0);
    }

    private static boolean ownEyes(FxEngine.Show s) {
        Minecraft minecraft = Minecraft.getInstance();
        return s.on() != null
                && minecraft.getCameraEntity() == s.on()
                && minecraft.options.getCameraType().isFirstPerson();
    }

    private static float clear(Brush b, Vec3 foot) {
        return (float) Mth.clamp((Math.hypot(b.eye.x - foot.x, b.eye.z - foot.z) - 1.6) / 2.6, 0.0, 1.0);
    }

    private static Vec3 hands(Brush b, FxEngine.Show s) {
        return MageFx.hand(b, s, true).lerp(MageFx.hand(b, s, false), 0.5).add(0.0, 0.08, 0.0);
    }

    private static void crosses(
            Brush b, FxEngine.Show s, int count, double wide, double low, double high, float from, float until) {
        boolean own = ownEyes(s);
        for (int i = 0; i < b.many(count); i++) {
            float start = from + b.random(i + 900) * (until - from) * 0.45F,
                    gone = b.since(start, start + (until - from) * 0.55F);
            if (gone <= 0.0F || gone >= 1.0F) {
                continue;
            }
            double angle = i * 2.399 + b.random(i + 920);
            Vec3 at = b.round(
                    angle + 0.35 * Mth.sin(gone * 5.0F + i),
                    (own ? 1.5 : wide) * b.random(i + 940, 0.75F, 1.1F),
                    low + (high - low) * (0.25 * b.random(i + 960) + 0.75 * Brush.out(gone)));
            b.sprite(
                    "cross",
                    gone < 0.15F ? 0 : gone < 0.65F ? 1 : gone < 0.85F ? 2 : 3,
                    at,
                    (own ? 0.055 : 0.11) * b.random(i + 980, 0.8F, 1.25F),
                    0.0F,
                    WHITE,
                    1.0F - 0.6F * gone * gone);
        }
    }

    private static void helix(
            Brush b,
            String name,
            double radius,
            double from,
            double to,
            double low,
            double high,
            double half,
            int color,
            float alpha,
            float repeat,
            float scroll) {
        int parts = Math.max(6, (int) (Math.abs(to - from) * 4.0));
        Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
        float[] alphas = new float[parts + 1];
        for (int i = 0; i <= parts; i++) {
            double share = i / (double) parts, angle = Mth.lerp(share, from, to), y = Mth.lerp(share, low, high);
            inner[i] = b.round(angle, radius, y - half);
            outer[i] = b.round(angle, radius, y + half);
            alphas[i] = alpha * (float) Math.min(1.0, Math.min(share, 1.0 - share) * 6.0 + 0.05);
        }
        b.band(name, inner, outer, alphas, color, repeat, scroll);
    }

    private static void rim(Brush b, double radius, double half, int color, float alpha) {
        int parts = Math.max(24, (int) (radius * 9.0));
        Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
        float[] alphas = new float[parts + 1];
        for (int i = 0; i <= parts; i++) {
            double angle = i * 6.2832 / parts, y = b.floor(b.round(angle, radius, 0.0)) + 0.02;
            inner[i] = b.round(angle, Math.max(0.0, radius - half), y);
            outer[i] = b.round(angle, radius + half, y);
            alphas[i] = alpha;
        }
        b.band("light", inner, outer, alphas, color, (float) (radius * 3.0), 0.0F);
    }

    private static void spark(Brush b, FxEngine.Show s) {
        Vec3 palms = hands(b, s),
                goal =
                        s.target() == null || s.target() == s.on()
                                ? heart(s)
                                : s.to().add(0.0, s.target().getBbHeight() * 0.62, 0.0);
        float away = Brush.ease((b.age - 3.0F) / 2.4F), grown = Brush.out(b.since(0, 3));
        double bow = Math.min(1.0, goal.subtract(palms).length() * 0.10) + 0.15;
        Vec3 at = over(palms, goal, bow, away);
        if (away < 1.0F) {
            b.sprite("glow", 0, at, 0.16 + 0.30 * grown, 0.0F, GOLD, 0.75F);
            b.sprite("spark", 0, at, 0.10 + 0.16 * grown, b.age * 0.25F, WHITE, 1.0F);
            for (int i = 0; i < 4; i++) {
                double angle = b.age * 0.5 + i * 1.571;
                b.sprite(
                        "mote",
                        1,
                        at.add(b.round(angle, 0.22 * grown, 0.10 * Mth.sin(b.age * 0.6F + i * 2.0F))),
                        0.035,
                        0.0F,
                        PALE,
                        0.9F);
            }
        }
        if (away > 0.0F) {
            float left = 1.0F - b.since(5.6F, 7);
            Vec3 last = at;
            for (int i = 1; i <= 7; i++) {
                float then = Math.max(0.0F, away - i * 0.11F);
                Vec3 next = over(palms, goal, bow, then);
                if (next.distanceToSqr(last) > 1.0E-4) {
                    b.strip(
                            "light",
                            next,
                            last,
                            0.11 * (1.0 - i * 0.12),
                            0.0F,
                            PALE,
                            0.9F * left * (1.0F - i / 7.0F),
                            0.9F * left * (1.0F - (i - 1) / 7.0F));
                }
                last = next;
            }
        }
    }

    private static Vec3 over(Vec3 from, Vec3 to, double bow, float share) {
        return from.lerp(to, share).add(0.0, Math.sin(share * Math.PI) * bow, 0.0);
    }

    private static void bloom(Brush b, FxEngine.Show s) {
        double high = height(s);
        float up = Brush.ease(b.since(0, 14)), tail = Brush.ease(b.since(5, 20)), left = 1.0F - b.since(17, 22);
        if (up > tail) {
            helix(
                    b,
                    "light",
                    0.62,
                    tail * 9.4,
                    up * 9.4,
                    0.1 + tail * high,
                    0.1 + up * high,
                    0.05 + 0.03 * left,
                    PALE,
                    0.95F * left,
                    2.0F,
                    0.0F);
        }
        b.sprite("glow", 0, heart(s), 0.5 + 0.55 * Mth.sin(b.t * Mth.PI), 0.0F, GOLD, 0.55F * (1.0F - b.t));
        b.ground("glow", Vec3.ZERO, 1.0, 0, GOLD, 0.5F * (1.0F - b.t), true, 0.004);
        crosses(b, s, 8, 0.6, 0.3, high + 0.2, 1, 26);
    }

    private static void gathers(Brush b, FxEngine.Show s) {
        Vec3 hand = MageFx.hand(b, s, false);
        for (int i = 0; i < b.many(16); i++) {
            float own = b.since(b.random(i) * 3.0F, 5.0F + b.random(i) * 3.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 far = b.round(b.random(i + 20) * 6.283, 1.7, 0.6 + 2.2 * b.random(i + 40));
                Vec3 at = far.lerp(hand, Brush.in(own));
                b.strip("ray", far.lerp(hand, Math.max(0.0F, Brush.in(own) - 0.12F)), at, 0.02, 0.0F, GOLD, 0.0F, 0.9F);
                b.sprite("mote", 1, at, 0.04, 0.0F, PALE, 1.0F);
            }
        }
        float full = b.since(1, 7), spent = b.since(10, 12);
        b.sprite("glow", 0, hand, 0.2 + 0.35 * full, 0.0F, GOLD, 0.8F * (1.0F - spent));
        b.sprite("spark", 0, hand, 0.35 * full, b.age * 0.15F, WHITE, 1.0F - spent);
    }

    private static void circle(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float run = Brush.out(b.since(0, 10));
        double now = Math.max(0.15, reach * run);
        float left = 1.0F - b.since(9, 18);
        rim(b, now, 0.07, WHITE, left);
        rim(b, now * 0.985, 0.17, GOLD, 0.45F * left);
        b.ground("glow", Vec3.ZERO, now * 1.25, 0, GOLD, 0.35F * left, true, 0.004);
        int parts = 48;
        Vec3[] foot = new Vec3[parts + 1], hem = new Vec3[parts + 1];
        float[] alphas = new float[parts + 1];
        double high = 0.62 * (1.0 - 0.4 * run);
        for (int i = 0; i <= parts; i++) {
            Vec3 at = b.round(i * 6.2832 / parts, now, 0.0);
            double y = b.floor(at);
            foot[i] = at.add(0.0, y + 0.01, 0.0);
            hem[i] = b.round(i * 6.2832 / parts, now + 0.10, y + high);
            alphas[i] = 0.75F * left;
        }
        b.band("slash_gold", hem, foot, alphas, PALE, 12.0F, b.age * 0.05F);
        int lights = b.many(reach * 6.0);
        for (int i = 0; i < lights; i++) {
            double far = Math.sqrt((i + 0.5) / lights) * reach * 0.95, angle = i * 2.399;
            float woke = (float) (10.0 * (1.0 - Math.sqrt(Math.max(0.0, 1.0 - far / reach)))),
                    own = b.since(woke, woke + 12.0F + 6.0F * b.random(i));
            if (own > 0.0F && own < 1.0F) {
                Vec3 at = b.round(angle, far, 0.0);
                at = at.add(0.0, b.floor(at) + 0.05 + own * 0.75, 0.0);
                b.sprite("mote", 1 + own * 2.0F, at, 0.05, 0.0F, i % 3 == 0 ? WHITE : GOLD, Mth.sin(own * Mth.PI));
            }
        }
    }

    private static void miracle(Brush b, FxEngine.Show s) {
        double reach = s.size();
        int life = s.what().ticks();
        float shown = Brush.ease(b.age / 12.0F) * (1.0F - Brush.ease(b.since(life - 16, life)));
        Ultimates.miracleBlossom(b, reach);
        float beat = b.age % 20.0F, pulse = (1.0F - Brush.ease(beat / 9.0F)) * shown;
        b.ground("glow", Vec3.ZERO, reach * 1.35, 0, 0xFFE098, (0.30F + 0.35F * pulse) * shown, true, 0.004);
        for (int i = 0; i < 13; i++) {
            double angle = i * 2.399, far = reach * 0.86 * Math.sqrt((i + 0.4) / 13.0);
            Vec3 foot = b.round(angle, far, 0.0),
                    sky = foot.scale(0.45).add(b.right.scale(3.4)).add(0.0, 15.0, 0.0);
            float glow = (0.55F + 0.45F * Mth.sin(b.age * 0.045F + i * 1.9F)) * shown * clear(b, foot);
            b.strip(
                    "ray",
                    foot.add(0.0, b.floor(foot), 0.0),
                    sky,
                    0.45 + 0.55 * b.random(i),
                    0.0F,
                    i % 3 == 0 ? BLUSH : 0xFFE8A8,
                    (0.34F + 0.20F * pulse) * glow,
                    0.10F * glow);
        }
        float opens = (1.0F - Brush.ease(b.since(16, 46))) * shown;
        for (int i = 0; i < 5 && opens > 0.0F; i++) {
            Vec3 foot = b.round(i * 1.2566, 0.7, 0.0);
            float glow = opens * clear(b, foot);
            b.strip(
                    "ray",
                    foot,
                    foot.scale(1.8).add(b.right.scale(3.4)).add(0.0, 16.0, 0.0),
                    0.75,
                    0.0F,
                    0xFFF0C0,
                    0.42F * glow,
                    0.16F * glow);
        }
        int petals = b.many(reach * 13.0);
        for (int i = 0; i < petals; i++) {
            float round = 74.0F + 30.0F * b.random(i),
                    at = b.age + b.random(i + 300) * round,
                    own = Mth.frac(at / round);
            int pass = Mth.floor(at / round);
            if (at - own * round < b.random(i + 300) * round && b.age < own * round) {
                continue;
            }
            double angle = b.random(i + pass * 13 + 600) * 6.283,
                    far = reach * 0.97 * Math.sqrt(b.random(i + pass * 17 + 900));
            Vec3 foot = b.round(angle, far, 0.0);
            double floor = b.floor(foot) + 0.03, fallen = own * 1.25, high = Math.max(0.0, 6.5 * (1.0 - fallen));
            double sway = high > 0.0 ? 1.0 : 0.0;
            Vec3 place = foot.add(b.right.scale(0.35 * sway * Mth.sin(at * 0.11F + i)))
                    .add(b.ahead.scale(0.35 * sway * Mth.cos(at * 0.09F + i * 2.0F)))
                    .add(0.0, floor + high, 0.0);
            float seen = Math.min(1.0F, own * 9.0F) * (own > 0.93F ? (1.0F - own) / 0.07F : 1.0F) * shown;
            b.sprite(
                    "petal",
                    (int) (at * 0.22F) + i,
                    place,
                    0.125 + 0.035 * pulse,
                    high > 0.0 ? at * 0.05F + i : i,
                    i % 3 == 0 ? BLUSH : i % 3 == 1 ? WHITE : 0xFFE9B0,
                    seen);
        }
        for (int i = 0; i < b.many(12); i++) {
            float own = Mth.frac(b.age / 96.0F + i / 12.0F);
            if (b.age < own * 96.0F) {
                continue;
            }
            Vec3 foot = b.round(
                    i * 2.399 + Mth.floor(b.age / 96.0F + i / 12.0F), reach * (0.25 + 0.6 * b.random(i + 40)), 0.0);
            Vec3 place = foot.add(0.0, b.floor(foot) + 0.12 + 6.0 * Math.max(0.0, 1.0 - own * 1.15), 0.0)
                    .add(b.right.scale(0.4 * Mth.sin(b.age * 0.06F + i)));
            b.model(
                    "light_blossom",
                    "open",
                    9.0F + 4.0F * pulse,
                    place,
                    new Quaternionf().rotationY(b.age * 0.05F + i).rotateX(0.25F * Mth.sin(b.age * 0.08F + i)),
                    1.25F + 0.2F * pulse,
                    WHITE,
                    Math.min(1.0F, own * 8.0F) * (1.0F - Brush.ease((own - 0.92F) / 0.08F)) * shown,
                    false);
        }
        int wreath = Math.max(12, (int) (reach * 2.6));
        for (int i = 0; i < wreath; i++) {
            float woke = b.since(2.0F + 8.0F * b.random(i + 80), 14.0F + 6.0F * b.random(i + 80));
            Vec3 at = b.round(
                    (i + 0.3 * b.random(i + 60)) * 6.2832 / wreath, reach * b.random(i + 70, 0.965F, 1.0F), 0.0);
            b.model(
                    "light_blossom",
                    "open",
                    woke * 8.0F + 5.0F * pulse,
                    at.add(0.0, b.floor(at) + 0.05, 0.0),
                    new Quaternionf().rotationY(i * 1.3F).rotateX(0.18F),
                    (0.65F + 0.45F * b.random(i + 90)) * (0.3F + 0.7F * woke) * (1.0F + 0.12F * pulse),
                    WHITE,
                    Math.min(1.0F, woke * 2.0F) * shown,
                    pulse > 0.25F);
        }
        for (int i = 0; i < b.many(reach * 2.0) && beat < 14.0F; i++) {
            float own = beat / 14.0F;
            Vec3 at = b.round(b.random(i + 1200) * 6.283, reach * 0.9 * Math.sqrt(b.random(i + 1300)), 0.0);
            b.sprite(
                    "cross",
                    own < 0.7F ? 1 : 2,
                    at.add(0.0, b.floor(at) + 0.2 + own * 1.1, 0.0),
                    0.09,
                    0.0F,
                    WHITE,
                    (1.0F - own) * shown);
        }
    }

    private static void weave(Brush b, FxEngine.Show s) {
        Vec3 hand = MageFx.hand(b, s, false);
        boolean self = s.target() == null || s.target() == s.on();
        Vec3 to = self ? Vec3.ZERO : s.to();
        double high = self || s.target() == null ? height(s) : s.target().getBbHeight();
        float runs = Brush.ease(b.since(1, 5)), gone = b.since(5, 9);
        if (!self) {
            Vec3 goal = to.add(0.0, high * 0.5, 0.0), side = new Vec3(-to.z, 0.0, to.x).normalize();
            Vec3 last = null;
            for (int i = 0; i <= 12; i++) {
                float share = Math.max(gone, runs * i / 12.0F);
                Vec3 at = hand.lerp(goal, share)
                        .add(side.scale(Math.sin(share * 5.5) * 0.5 * (1.0 - share)))
                        .add(0.0, Math.sin(share * Math.PI) * 0.5, 0.0);
                if (last != null && at.distanceToSqr(last) > 1.0E-4) {
                    b.strip("ribbon", last, at, 0.10, 0.0F, WHITE, 0.95F, 0.95F);
                }
                last = at;
            }
        }
        float wound = Brush.ease(b.since(2, 6));
        b.from(
                to,
                there -> helix(
                        there,
                        "ribbon",
                        0.74,
                        0.0,
                        wound * 11.0,
                        0.12,
                        0.12 + wound * high * 0.85,
                        0.11,
                        WHITE,
                        0.95F * (1.0F - gone),
                        6.0F,
                        0.0F));
        b.sprite("glow", 0, hand, 0.35, 0.0F, GOLD, 0.6F * (1.0F - gone));
    }

    private static void ward(Brush b, FxEngine.Show s) {
        double high = height(s);
        boolean own = ownEyes(s);
        float shut = Brush.ease(b.since(0, 5)),
                left = 1.0F - b.since(s.what().ticks() - 8, s.what().ticks()),
                quiet = 1.0F - 0.42F * b.since(8, 24);
        double[][] lay = {{0.50, 0.42, 0.0}, {0.50, -0.42, 2.09}, {0.36, 0.0, 0.0}};
        for (int i = 0; i < 3; i++) {
            double middle = high * lay[i][0],
                    radius = Mth.lerp(shut, 1.5, i == 2 ? 0.66 : 0.72),
                    turn = b.age * 0.028 * (i == 1 ? -1 : 1);
            hoop(b, middle, radius, lay[i][1], lay[i][2], turn, own ? 0.075 : 0.10, 0.92F * shut * left * quiet, own);
        }
        float lock = b.since(4, 12);
        if (lock > 0.0F && lock < 1.0F) {
            Vec3 clasp = s.on() == null ? b.ahead : Vec3.directionFromRotation(0.0F, s.on().getYRot());
            Strokes.star(b, new Vec3(clasp.x * 0.78, high * 0.55, clasp.z * 0.78), 0.55, PALE, lock);
            b.level(
                    "thinring",
                    new Vec3(0.0, high * 0.5, 0.0),
                    0.75 + 0.7 * Brush.out(lock),
                    0.0F,
                    GOLD,
                    0.8F * (1.0F - lock));
        }
        for (int i = 0; i < b.many(own ? 0 : 4); i++) {
            float at = Mth.frac(b.age / 34.0F + b.random(i));
            Vec3 place = b.round(b.random(i + 10) * 6.283 + b.age * 0.02, 0.78, high * (0.2 + 0.7 * b.random(i + 20)));
            b.sprite("spark", at * 3.0F, place, 0.07, 0.0F, PALE, Mth.sin(at * Mth.PI) * left);
        }
    }

    private static void hoop(
            Brush b,
            double middle,
            double radius,
            double tilt,
            double toward,
            double turn,
            double half,
            float alpha,
            boolean own) {
        int parts = 28;
        Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
        float[] alphas = new float[parts + 1];
        for (int i = 0; i <= parts; i++) {
            double angle = i * 6.2832 / parts, y = Math.sin(angle - toward - turn) * radius * tilt * 1.6;
            inner[i] = b.round(angle, radius, middle + y - half);
            outer[i] = b.round(angle, radius, middle + y + half);
            alphas[i] = own ? alpha * (float) Mth.clamp((1.25 - middle - y) * 4.0, 0.0, 1.0) : alpha;
        }
        b.band("ribbon", inner, outer, alphas, WHITE, 9.0F, (float) turn * 1.4F);
    }

    private static void sanctuary(Brush b, FxEngine.Show s) {
        double reach = s.size();
        int life = s.what().ticks();
        float left = 1.0F - Brush.ease(b.since(life - 14, life)),
                drawn = Brush.ease(b.since(0, 13)),
                lit = Brush.ease(b.since(5, 15)) * left;
        b.ground("glow", Vec3.ZERO, reach * 1.12, 0, 0xFFE8B0, 0.34F * lit, true, 0.0);
        b.rose("hallow", Vec3.ZERO, reach, drawn, GOLD, (0.86F + 0.10F * Mth.sin(b.age * 0.13F)) * left, 0.004);
        if (b.age < 18.0F) {
            b.ground(
                    "ring",
                    Vec3.ZERO,
                    reach * (0.15 + 0.95 * drawn),
                    0,
                    PALE,
                    0.95F * (1.0F - b.since(9, 18)),
                    true,
                    0.008);
            b.ground(
                    "glow",
                    Vec3.ZERO,
                    reach * (0.3 + 0.8 * drawn),
                    0,
                    WHITE,
                    0.6F * (1.0F - b.since(4, 16)),
                    true,
                    0.006);
        }
        for (int wave = 0; wave < 2; wave++) {
            float own = Mth.frac(b.age / 52.0F + wave * 0.5F);
            b.ground("thinring", Vec3.ZERO, reach * own, 0, PALE, 0.55F * Mth.sin(own * Mth.PI) * lit, true, 0.008);
        }
        for (int i = 0; i < 40; i++) {
            Vec3 foot = b.round(i * 0.15708, reach * 0.975, 0.0), ground = foot.add(0.0, b.floor(foot) + 0.02, 0.0);
            b.strip(
                    "ray",
                    ground,
                    ground.add(0.0, 0.42 + 0.10 * Mth.sin(b.age * 0.11F + i * 1.3F), 0.0),
                    reach * 0.08,
                    0.0F,
                    GOLD,
                    0.42F * lit,
                    0.0F);
        }
        for (int i = 0; i < 4; i++) {
            double head = i * 1.5708 + b.age * 0.05;
            Vec3 last = null;
            for (int part = 0; part < 6; part++) {
                Vec3 at = b.round(head - part * 0.075, reach * 0.972, 0.0), on = at.add(0.0, b.floor(at) + 0.07, 0.0);
                if (last != null) {
                    b.strip(
                            "streak",
                            on,
                            last,
                            0.055,
                            0.0F,
                            WHITE,
                            (1.0F - part / 6.0F) * lit,
                            (1.0F - (part - 1) / 6.0F) * lit);
                } else {
                    b.sprite("spark", 1, on, 0.17, b.age * 0.2F, PALE, lit);
                }
                last = on;
            }
        }
        for (int i = 0; i < 8; i++) {
            Vec3 at = b.round(i * 0.7854, reach * 0.47, 0.0);
            float opens = b.since(6 + i % 2 * 2, 16 + i % 2 * 2);
            b.model(
                    "light_blossom",
                    "open",
                    8.0F * opens,
                    at.add(0.0, b.floor(at) + 0.03, 0.0),
                    new Quaternionf().rotationY((float) i),
                    1.05F * opens * left,
                    WHITE,
                    1.0F,
                    true);
        }
        for (int i = 0; i < b.many(reach * 13.0); i++) {
            float round = 62.0F + 30.0F * b.random(i + 300), own = Mth.frac(b.age / round + b.random(i));
            double angle = b.random(i + 40) * 6.283 + own * 0.7 * (i % 2 == 0 ? 1 : -1);
            Vec3 foot = b.round(angle, reach * 0.95 * Math.sqrt(b.random(i + 80)), 0.0),
                    at = foot.add(0.0, b.floor(foot) + 0.05 + own * (1.6 + 1.1 * b.random(i + 120)), 0.0);
            float seen = Math.min(1.0F, own * 7.0F) * (1.0F - own * own) * lit * clear(b, foot);
            if (i % 7 == 0) {
                b.sprite("cross", 1, at, 0.10, 0.0F, WHITE, seen);
            } else {
                b.sprite(
                        "mote",
                        own < 0.5F ? 0 : 1,
                        at,
                        0.055 + 0.03 * b.random(i + 160),
                        0.0F,
                        i % 3 == 0 ? PALE : GOLD,
                        seen);
            }
        }
        for (Player player : Minecraft.getInstance().level.players()) {
            Vec3 feet = player.getPosition(s.partial()).subtract(b.origin);
            if (feet.horizontalDistance() < reach && Math.abs(feet.y) < 2.5 && !player.isSpectator()) {
                b.ground("thinring", feet, 0.62 + 0.05 * Mth.sin(b.age * 0.2F), 0, WHITE, 0.8F * lit, true, 0.012);
                for (int i = 0; i < 3; i++) {
                    float own = Mth.frac(b.age / 30.0F + i / 3.0F);
                    b.sprite(
                            "mote",
                            0,
                            feet.add(b.round(b.age * 0.12 + i * 2.094, 0.55, 0.1 + own * 1.7)),
                            0.05,
                            0.0F,
                            PALE,
                            Mth.sin(own * Mth.PI) * lit);
                }
            }
        }
        if (s.amount() == 1) {
            for (int i = 0; i < b.many(reach * 3.0); i++) {
                float own = Mth.frac(b.age / 40.0F + b.random(i + 200));
                Vec3 foot = b.round(i * 2.399, reach * 0.92 * Math.sqrt((i + 0.5) / b.many(reach * 3.0)), 0.0);
                b.sprite(
                        "cross",
                        own < 0.6F ? 1 : 2,
                        foot.add(0.0, b.floor(foot) + 0.12, 0.0),
                        0.10,
                        0.0F,
                        AMBER,
                        0.8F * Mth.sin(own * Mth.PI) * lit);
            }
        }
    }

    private static void angelCalled(Brush b, FxEngine.Show s) {
        boolean own = ownEyes(s);
        Vec3 over = b.at(-1.4, 0.0, 0.5);
        float ray = Math.min(1.0F, b.age / 5.0F) * (1.0F - b.since(14, 30));
        for (int i = 0; i < 5; i++) {
            Vec3 foot = over.add(b.round(i * 1.257 + 0.4, own ? 2.2 : 0.35 + 0.5 * b.since(0, 12), 0.0));
            b.strip(
                    "ray",
                    foot,
                    foot.add(foot.subtract(over).scale(own ? 0.2 : 2.4)).add(0.0, 13.0, 0.0),
                    0.45,
                    0.0F,
                    i % 2 == 0 ? 0xFFE8A8 : PALE,
                    0.36F * ray,
                    0.05F * ray);
        }
        b.ground("holy", over, 1.9 * Brush.out(b.since(0, 9)), 0, GOLD, 0.8F * ray, true, 0.004);
        float given = b.since(10, 22);
        if (given > 0.0F && given < 1.0F) {
            b.ground("ring", Vec3.ZERO, 3.2 * Brush.out(given), 0, PALE, 0.85F * (1.0F - given), true, 0.006);
        }
        feathers(b, own ? 6 : 14, 1.5, 4.2, 1, 30, 1.0F);
    }

    private static void angelLeaves(Brush b, FxEngine.Show s) {
        int life = s.what().ticks();
        float up = Brush.in(b.since(7, life)), seen = 1.0F - b.since(life - 11, life);
        Vec3 at = new Vec3(0.0, 9.0 * up, 0.0);
        b.model("guardian_angel", "leave", b.age, at, b.facing(), 1.0F, WHITE, seen, true);
        for (int i = 0; i < 3; i++) {
            Vec3 foot = b.round(i * 2.094 + 0.3, 0.5, 0.0);
            b.strip(
                    "ray",
                    foot,
                    foot.scale(2.0).add(0.0, 14.0, 0.0),
                    0.5,
                    0.0F,
                    0xFFE8A8,
                    0.30F * b.since(2, 9) * (1.0F - b.since(life - 6, life)),
                    0.02F);
        }
        feathers(b, 12, 1.6, 3.4, 5, life, 1.0F);
    }

    private static void angelFalls(Brush b, FxEngine.Show s) {
        int life = s.what().ticks();
        float gone = b.since(8, 22);
        Vec3 heart = new Vec3(0.0, 1.6, 0.0);
        b.model(
                "guardian_angel",
                "fall",
                b.age,
                new Vec3(0.0, -0.35 * Brush.in(b.since(0, 20)), 0.0),
                b.facing(),
                1.0F,
                WHITE,
                1.0F - gone,
                true);
        Strokes.star(b, heart, 1.5, PALE, b.since(0, 8));
        b.hoop("thinring", heart, b.ahead, 0.3 + 2.6 * Brush.out(b.since(1, 14)), GOLD, 0.9F * (1.0F - b.since(1, 14)));
        for (int i = 0; i < b.many(46); i++) {
            double side = i % 2 == 0 ? 1.0 : -1.0,
                    out = side * (0.5 + 2.1 * b.random(i)),
                    high = 1.5 + 1.3 * b.random(i + 50);
            float own = b.since(4.0F + 5.0F * b.random(i + 100), life - 6.0F * b.random(i + 150));
            if (own > 0.0F && own < 1.0F) {
                Vec3 place = b.at(
                        -0.35 - 0.5 * own * b.random(i + 200),
                        high + 0.5 * Mth.sin(own * 2.2F) - 1.9 * own * own * high * 0.5,
                        out * (1.0 + 0.5 * Brush.out(own)));
                b.sprite(
                        "feather",
                        i + (int) (b.age * 0.2F),
                        place.add(0.0, Math.max(0.0, b.floor(place) + 0.05 - place.y), 0.0),
                        0.10 + 0.07 * b.random(i + 250),
                        0.8F * Mth.sin(b.age * 0.25F + i),
                        i % 3 == 0 ? 0xFFF0C8 : WHITE,
                        Math.min(1.0F, own * 8.0F) * (1.0F - own * own));
            }
        }
    }

    private static void angelWings(Brush b, FxEngine.Show s) {
        boolean own = ownEyes(s);
        float yaw = s.on() instanceof LivingEntity body
                ? Mth.rotLerp(s.partial(), body.yBodyRotO, body.yBodyRot)
                : s.what().yaw();
        Vec3 ahead = Vec3.directionFromRotation(0.0F, yaw);
        if (b.age < 26.0F) {
            float seen = Math.min(1.0F, b.age / 3.0F) * (1.0F - b.since(20, 26));
            b.model(
                    "guardian_wings",
                    "fold",
                    b.age,
                    ahead.scale(-0.20),
                    Brush.along(ahead),
                    1.0F,
                    WHITE,
                    seen * (own ? 0.10F : 0.92F),
                    true);
        }
        feathers(b, 6, 0.8, 2.2, 4, 34, 1.0F);
        kept(b, s, b.since(4, 20), b.since(s.what().ticks() - 8, s.what().ticks()));
    }

    private static void feathers(Brush b, int count, double wide, double high, float from, float until, float alpha) {
        for (int i = 0; i < b.many(count); i++) {
            float round = 38.0F + 20.0F * b.random(i + 500),
                    at = b.age - from + b.random(i + 520) * round * 0.6F,
                    own = Mth.frac(at / round);
            if (at < 0.0F || b.age < from || b.age > until) {
                continue;
            }
            int pass = Mth.floor(at / round);
            Vec3 place = b.round(
                    b.random(i + pass * 7 + 540) * 6.283,
                    wide * b.random(i + pass * 5 + 560, 0.6F, 1.3F),
                    Math.max(0.05, high * (1.0 - own * 1.1)));
            place = place.add(b.right.scale(0.22 * Mth.sin(at * 0.2F + i)));
            b.sprite(
                    "feather",
                    i + (int) (at * 0.15F),
                    place,
                    0.11,
                    0.5F * Mth.sin(at * 0.2F + i),
                    i % 3 == 0 ? 0xFFF0C8 : WHITE,
                    Math.min(1.0F, own * 6.0F) * (1.0F - own * own) * alpha);
        }
    }

    private static void kept(Brush b, FxEngine.Show s, float begun, float over) {
        float alpha = begun * (1.0F - over);
        for (int i = 0; i < 3 && alpha > 0.02F; i++) {
            double angle = b.age * 0.09 + i * 2.0944;
            double wide = ownEyes(s) ? 1.15 : 0.72;
            Vec3 at = b.round(angle, wide, height(s) * 0.48 + 0.08 * Mth.sin(b.age * 0.12F + i));
            b.sprite("feather", i, at, 0.15, 0.4F, PALE, 0.95F * alpha);
            b.strip("ray", b.round(angle - 0.7, wide, at.y), at, 0.02, 0.0F, GOLD, 0.0F, 0.7F * alpha);
        }
    }

    private static void smite(Brush b, FxEngine.Show s) {
        double high = height(s);
        Vec3 heart = new Vec3(0.0, high * 0.62, 0.0);
        float size = (float) Mth.clamp(high / 1.9, 0.8, 1.8),
                pop = Brush.out(b.since(0, 2.5F)),
                runs = b.since(3.5F, 13);
        if (b.age < 5.0F) {
            b.model(
                    "light_cross",
                    null,
                    0,
                    heart,
                    b.facing(),
                    size * (0.35F + 0.95F * pop),
                    WHITE,
                    1.0F - b.since(3.5F, 5),
                    true);
        }
        b.sprite("glow", 0, heart, size * (0.8 + 1.0 * pop), 0.0F, 0xFFF4D0, 0.85F * (1.0F - b.since(1, 8)));
        Strokes.star(b, heart, size * 1.1, WHITE, b.since(0, 6));
        if (runs < 1.0F) {
            Vec3[] ways = {new Vec3(0.0, 1.0, 0.0), new Vec3(0.0, -1.0, 0.0), b.right, b.right.scale(-1.0)};
            double[] far = {2.0, 1.15, 1.45, 1.45};
            for (int i = 0; i < 4; i++) {
                double tip = far[i] * size * (0.45 + 0.75 * Brush.out(b.since(0, 9))), foot = tip * Brush.ease(runs);
                double half = 0.085 * size * (1.0 - runs);
                b.rod(heart.add(ways[i].scale(foot)), heart.add(ways[i].scale(tip)), half, WHITE, 1.0F);
                b.strip(
                        "light",
                        heart.add(ways[i].scale(foot)),
                        heart.add(ways[i].scale(tip)),
                        half * 2.6,
                        0.0F,
                        GOLD,
                        0.7F * (1.0F - runs),
                        0.2F * (1.0F - runs));
            }
        }
        Strokes.sparks(b, heart, new Vec3(0.0, 0.15, 0.0), 10, 1.5 * size, 2.2, PALE, b.since(0, 11), 40);
        double wide = s.size();
        if (wide > 0.1) {
            float out = Brush.out(b.since(1, 8)), gone = b.since(7, 16);
            for (int i = 0; i < 12; i++) {
                Vec3 at = b.round(i * 0.5236, wide * out, 0.0);
                b.sprite(
                        "cross",
                        gone < 0.5F ? 1 : 2,
                        at.add(0.0, b.floor(at) + 0.22, 0.0),
                        0.16,
                        0.0F,
                        WHITE,
                        1.0F - gone);
            }
            for (int i = 0; i < 4; i++) {
                Vec3 tip = b.round(i * 1.5708, wide * out, 0.0), mid = tip.scale(gone);
                b.strip(
                        "light",
                        mid.add(0.0, b.floor(mid) + 0.04, 0.0),
                        tip.add(0.0, b.floor(tip) + 0.04, 0.0),
                        0.10,
                        0.0F,
                        PALE,
                        0.9F * (1.0F - gone),
                        0.9F * (1.0F - gone));
            }
        }
    }

    private static void hammerForms(Brush b, FxEngine.Show s) {
        if (s.target() == null) {
            return;
        }
        int falls = 5, lands = s.amount();
        double high = s.target().getBbHeight();
        float size = s.size() * (float) Mth.clamp(high / 1.9, 0.85, 1.6);
        float made = Brush.ease(b.since(0, lands - falls)),
                down = b.since(lands - falls + 1.0F, lands),
                way = down * down * (0.4F + 0.6F * down),
                after = b.since(lands, lands + 2.0F);
        double over = high + 0.42 * size;
        Vec3 foot = s.to(), at = foot.add(0.0, Mth.lerp(way, over + 1.75 + 0.25 * made, over), 0.0);
        float lean = 0.42F * (1.0F - way) + 0.05F * Mth.sin(b.age * 0.9F) * (1.0F - down);
        Quaternionf turn = b.facing().rotateZ(lean);
        double floor = foot.y + b.floor(foot);
        b.from(foot, there -> {
            there.ground("glow", Vec3.ZERO, 1.1 + 0.9 * made, 0, GOLD, 0.55F * made * (1.0F - after), true, 0.004);
            there.ground(
                    "thinring",
                    Vec3.ZERO,
                    2.5 * (1.15 - 0.15 * made),
                    0,
                    PALE,
                    0.55F * made * (1.0F - after),
                    true,
                    0.006);
        });
        for (int i = 0; i < 14; i++) {
            float own = b.since(b.random(i) * 0.3F * lands, 0.35F * lands + b.random(i) * 0.3F * lands);
            if (own >= 1.0F || own <= 0.0F) {
                continue;
            }
            Vec3 way3 =
                    new Vec3(b.random(i + 20) - 0.5, 0.25 + b.random(i + 40) * 0.8, b.random(i + 60) - 0.5).normalize();
            Vec3 tip = at.add(way3.scale(3.4 * (1.0 - Brush.in(own))));
            b.rod(tip, tip.add(way3.scale(0.75 * (1.0 - own * 0.6))), 0.05, i % 3 == 0 ? WHITE : GOLD, own);
        }
        b.sprite("glow", 0, at, size * (0.7 + 0.8 * made), 0.0F, GOLD, 0.5F * made * (1.0F - after));
        b.model(
                "light_hammer",
                null,
                0,
                at,
                turn,
                size * (0.55F + 0.45F * made),
                WHITE,
                made * made * (1.0F - after),
                true);
        for (int i = 0; i < 3; i++) {
            Vec3 off = b.round(i * 2.094, 0.25 * size, 0.0);
            b.strip(
                    "ray",
                    at.add(off).add(0.0, 1.6 * size, 0.0),
                    at.add(off).add(0.0, 1.6 * size + 3.0 + 5.0 * way, 0.0),
                    0.28 * size,
                    0.0F,
                    0xFFE8A0,
                    0.5F * made * (1.0F - after),
                    0.0F);
        }
        if (floor > 1.0E6) {
            return;
        }
        if (down > 0.0F && after < 1.0F) {
            for (int i = 0; i < 6; i++) {
                Vec3 off = b.round(i * 1.047, 0.75 * size, 0.0).add(at);
                b.strip("ray", off, off.add(0.0, 2.4 * down, 0.0), 0.05, 0.0F, WHITE, 0.8F * (1.0F - after), 0.0F);
            }
        }
    }

    private static void hammerStrike(Brush b, FxEngine.Show s) {
        double reach = s.size(), high = s.amount() / 10.0;
        Vec3 crown = new Vec3(0.0, high + 0.15, 0.0);
        float run = Brush.out(b.since(0, 7));
        Strokes.star(b, crown, 1.5, WHITE, b.since(0, 6));
        b.ground("glow", Vec3.ZERO, reach * 1.1, 0, GOLD, 0.8F * (1.0F - b.since(2, 18)), true, 0.004);
        b.ground("shock", Vec3.ZERO, reach * run, 0, 0xFFD878, 1.0F - b.since(6, 14), true, 0.008);
        b.ground("thinring", Vec3.ZERO, reach * run, 0, WHITE, 1.0F - b.since(8, 18), true, 0.010);
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * 0.62,
                1,
                0xFFC040,
                0.95F * Math.min(1.0F, b.age) * (1.0F - b.since(16, 36)),
                true,
                0.006);
        Strokes.blocks(b, reach * 0.55, 9, 0.34, 0.30F, b.age, 16.0F, 0);
        Strokes.dust(b, Vec3.ZERO, 0.5, reach * 1.1, 14, 0.26, 0xC8BCA0, b.since(0, 14), 60);
        for (int i = 0; i < b.many(16); i++) {
            Vec3 speed =
                    b.round(i * 0.3927 + b.random(i), 0.10 + 0.16 * b.random(i + 20), 0.10 + 0.26 * b.random(i + 40));
            Vec3 at = crown.add(speed.scale(b.age)).add(0.0, -0.014 * b.age * b.age, 0.0);
            float gone = b.since(6.0F + 6.0F * b.random(i + 60), 14.0F + 10.0F * b.random(i + 60));
            if (gone < 1.0F && at.y > -0.2) {
                b.box(
                        at,
                        0.05 + 0.09 * b.random(i + 80),
                        0.16 + 0.16 * b.random(i + 100),
                        0.05,
                        b.tumble(i, 0.45F),
                        i % 3 == 0 ? WHITE : i % 3 == 1 ? PALE : GOLD,
                        1.0F - gone,
                        true);
            }
        }
        float ray = 1.0F - b.since(0, 10);
        if (ray > 0.0F) {
            b.beam(Vec3.ZERO, new Vec3(0.0, 9.0, 0.0), 0.32 * ray, WHITE, GOLD, 0.8F * ray);
        }
        for (int i = 0; i < b.many(10); i++) {
            float own = b.since(4.0F + b.random(i + 200) * 8.0F, 22.0F + b.random(i + 200) * 16.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 at = b.round(b.random(i + 220) * 6.283, reach * Math.sqrt(b.random(i + 240)), 0.0);
                b.sprite("mote", 1, at.add(0.0, b.floor(at) + own * 1.4, 0.0), 0.05, 0.0F, GOLD, Mth.sin(own * Mth.PI));
            }
        }
    }

    private static void judgmentCall(Brush b, FxEngine.Show s) {
        int life = s.what().ticks();
        float left = 1.0F - b.since(life - 12, life);
        double reach = s.size();
        if (b.age < 16.0F) {
            Vec3 up = MageFx.hand(b, s, true), low = MageFx.hand(b, s, false);
            float gone = b.since(10, 16);
            if (low.y > up.y) {
                Vec3 swap = up;
                up = low;
                low = swap;
            }
            float thin = ownEyes(s) ? 0.3F * (1.0F - b.since(8, 11)) : 1.0F - gone;
            b.rod(low, up, 0.022 * thin, WHITE, 1.0F);
            b.strip("light", low, up, 0.09 * thin, 0.0F, GOLD, 0.8F, 0.8F);
            float shot = b.since(6, 9);
            if (shot > 0.0F) {
                b.rod(up, up.add(0.0, 26.0 * shot, 0.0), 0.030 * (1.0 - gone), WHITE, 1.0F - gone);
            }
            b.sprite("spark", 0, up.lerp(low, 0.5), 0.3 * Mth.sin(b.since(0, 8) * Mth.PI), 0.0F, PALE, 1.0F);
        }
        float shown = Brush.ease(b.since(4, 12)) * left;
        Ultimates.scales(b, reach, life, left);
        rim(b, reach, 0.05, GOLD, 0.8F * shown);
        for (int i = 0; i < 12; i++) {
            Vec3 at = b.round(i * 0.5236 + b.age * 0.006, reach, 0.0);
            at = at.add(0.0, b.floor(at), 0.0);
            b.strip(
                    "ray",
                    at,
                    at.add(0.0, 0.9 + 0.25 * Mth.sin(b.age * 0.15F + i), 0.0),
                    0.035,
                    0.0F,
                    PALE,
                    0.8F * shown,
                    0.0F);
        }
    }

    private static void ray(Brush b, FxEngine.Show s) {
        Vec3 before = s.what().to().subtract(b.origin),
                goal = s.target() == null ? s.what().at().subtract(b.origin) : s.to();
        boolean last = s.size() > 0.5F;
        int way = s.what().ticks() - (last ? 40 : 4);
        boolean first = s.amount() == 0;
        float gone = last ? b.since(way + 2, way + 13) : 0.0F, share = first ? 1.0F : Brush.ease(b.age / way);
        Vec3 foot = before.lerp(goal, share);
        foot = new Vec3(foot.x, b.floor(foot), foot.z);
        if (last) {
            Ultimates.lastRay(b, foot, b.age - way);
        }
        double fall = first ? 30.0 * (1.0 - Brush.in(b.since(0, way))) : 0.0;
        float flare = b.age < way ? 0.0F : 1.0F - b.since(way, way + 4);
        double wide = (0.24 + 0.16 * flare) * (first ? 0.5 + 0.5 * b.since(0, way) : 1.0) * (1.0 - gone);
        Vec3 from = foot.add(0.0, fall, 0.0), sky = foot.add(0.0, 44.0, 0.0);
        float strength = 1.0F - gone * gone;
        b.strip("ray", from, sky, wide * 5.0, 0.0F, 0xFFC850, 0.22F * strength, 0.10F * strength);
        b.strip("ray", from, sky, wide * 2.6, 0.0F, 0xFFE088, 0.55F * strength, 0.30F * strength);
        b.beam(from, sky, wide, WHITE, 0xFFD868, strength);
        b.strip("ray", from, sky, wide * 1.15, 0.0F, WHITE, 0.95F * strength, 0.95F * strength);
        if (fall > 0.6) {
            return;
        }
        Vec3 spot = foot;
        b.from(spot, there -> {
            there.ground("glow", Vec3.ZERO, 1.9 + 0.8 * flare, 0, 0xFFD060, 0.95F * strength, true, 0.006);
            there.ground("scorch", Vec3.ZERO, 0.8, 0, WHITE, 0.6F * strength, false, 0.003);
        });
        b.sprite("glow", 0, foot.add(0.0, 0.25, 0.0), 0.9 + 0.7 * flare, 0.0F, 0xFFF0C0, 0.95F * strength);
        if (!first) {
            Vec3 old = null;
            for (int i = 0; i <= 8; i++) {
                float at = share * i / 8.0F;
                Vec3 place = before.lerp(goal, at);
                place = new Vec3(place.x, b.floor(place) + 0.035, place.z);
                if (old != null && place.distanceToSqr(old) > 1.0E-4) {
                    float fresh = (0.25F + 0.75F * i / 8.0F) * (1.0F - b.since(way, way + (last ? 13 : 4)));
                    b.band(
                            "light",
                            new Vec3[] {old.add(side(old, place, 0.13)), place.add(side(old, place, 0.13))},
                            new Vec3[] {old.add(side(old, place, -0.13)), place.add(side(old, place, -0.13))},
                            new float[] {fresh * 0.8F, fresh},
                            0xFFB038,
                            1.0F,
                            0.0F);
                }
                old = place;
            }
        }
        for (int i = 0; i < b.many(9); i++) {
            float own = Mth.frac(b.age * 0.13F + b.random(i));
            Vec3 at = foot.add(
                    b.round(b.random(i + 20) * 6.283, 0.2 + 0.8 * own, 0.1 + own * (0.7 + 0.8 * b.random(i + 40))));
            b.sprite("ember", i, at, 0.05, 0.0F, 0xFFD070, (1.0F - own) * strength);
        }
        if (flare > 0.0F) {
            Vec3 hit = foot;
            b.from(
                    hit,
                    there -> there.ground(
                            "shock", Vec3.ZERO, 0.6 + 1.9 * (1.0 - flare), 0, 0xFFE8A0, 0.9F * flare, true, 0.008));
        }
    }

    private static Vec3 side(Vec3 from, Vec3 to, double wide) {
        Vec3 way = to.subtract(from);
        double long2 = Math.max(1.0E-6, Math.hypot(way.x, way.z));
        return new Vec3(-way.z / long2 * wide, 0.0, way.x / long2 * wide);
    }
}
