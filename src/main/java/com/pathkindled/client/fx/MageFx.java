package com.pathkindled.client.fx;

import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.motion.MotionPlayer;
import com.pathkindled.kit.Fx;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class MageFx {
    private static final int WHITE = 0xFFFFFF,
            FLAME = 0xFFA040,
            EMBER = 0xFFB050,
            ICE = 0xBFEBFF,
            RIME = 0xE8F8FF,
            SPARK = 0xF4F2FF,
            STORM = 0x8C9CFF,
            ASH = 0x4A4442;
    static final int FALL = 18;

    private MageFx() {}

    static void scenes() {
        FxEngine.scene(Fx.FIREBALL_FORM, MageFx::fireballForm);
        FxEngine.scene(Fx.FIREBALL_BURST, MageFx::fireballBurst);
        FxEngine.scene(Fx.FLAME_WAVE, MageFx::flameWave);
        FxEngine.scene(Fx.METEOR_CALL, MageFx::meteorCall);
        FxEngine.scene(Fx.METEOR_FALL, MageFx::meteorFall);
        FxEngine.scene(Fx.METEOR_IMPACT, MageFx::meteorImpact);
        FxEngine.scene(Fx.SCORCHED_EARTH, MageFx::scorchedEarth);
        FxEngine.scene(Fx.FROST_LANCE_FORM, MageFx::lanceForm);
        FxEngine.scene(Fx.FROST_LANCE_BREAK, MageFx::lanceBreak);
        FxEngine.scene(Fx.FROST_NOVA, MageFx::frostNova);
        FxEngine.scene(Fx.FROST_HOLD, (b, s) -> {
            float grown = Brush.out(b.since(0, 4)),
                    gone = b.since(s.what().ticks() - 6, s.what().ticks());
            double wide = s.on() == null ? 0.6 : s.on().getBbWidth();
            b.model(
                    "frost_flake",
                    null,
                    0,
                    new Vec3(0.0, 0.07, 0.0),
                    new Quaternionf().rotationY(b.random(1) * 6.3F),
                    (float) (1.0 + wide * 0.7) * grown,
                    WHITE,
                    1.0F - gone,
                    false);
            for (int i = 0; i < 6; i++) {
                Vec3 at = b.round(i * 1.047 + b.random(i), wide * 0.62, 0.15 + 0.25 * b.random(i + 9));
                b.sprite("flake", i, at, 0.15 * grown, b.random(i + 20) * 3.0F, ICE, 0.9F * (1.0F - gone));
            }
        });
        FxEngine.scene(Fx.BLIZZARD, MageFx::blizzard);
        FxEngine.scene(Fx.CHAIN_ARC, MageFx::chainArc);
        FxEngine.scene(Fx.LIGHTNING_STEP, MageFx::lightningStep);
        FxEngine.scene(Fx.WRATH_CALL, MageFx::wrathCall);
        FxEngine.scene(Fx.WRATH_BOLT, MageFx::wrathBolt);
    }

    static Vec3 hand(Brush b, FxEngine.Show s, boolean main) {
        if (s.on() instanceof AbstractClientPlayer player) {
            MotionPlayer motion = AbilityAnimations.playing(player);
            if (motion != null) {
                return motion.alongWeapon(main, motion.time(s.partial()), 0.0F, s.partial())
                        .subtract(player.getPosition(s.partial()));
            }
        }
        return b.at(0.5, 1.1, main ? 0.35 : -0.35);
    }

    private static void fireballForm(Brush b, FxEngine.Show s) {
        Vec3 palm = hand(b, s, false).add(b.ahead.scale(0.18)).add(0.0, 0.14, 0.0);
        float grown = Brush.ease(b.t);
        b.model("fireball", "fly", b.age * 2.2F, palm, b.facing(), 0.10F + 0.62F * grown, WHITE, 1.0F, true);
        b.sprite("glow", 0, palm, 0.25 + 0.4 * grown, 0.0F, FLAME, 0.55F);
        for (int i = 0; i < b.many(9); i++) {
            float own = Mth.frac(b.age * 0.16F + b.random(i));
            Vec3 off = new Vec3(b.random(i + 10) - 0.5, b.random(i + 20) - 0.5, b.random(i + 30) - 0.5)
                    .normalize()
                    .scale(0.75 * (1.0 - own));
            b.sprite("ember", i, palm.add(off), 0.045, 0.0F, EMBER, own);
        }
    }

    private static void billows(Brush b, Vec3 middle, double reach, int count, double size, float lasts, int salt) {
        for (int i = 0; i < b.many(count); i++) {
            float own = b.since(b.random(salt + i) * 2.5F, lasts * b.random(salt + i + 40, 0.7F, 1.2F));
            if (own <= 0.0F || own >= 1.0F) {
                continue;
            }
            Vec3 way = new Vec3(
                            b.random(salt + i + 80) - 0.5,
                            b.random(salt + i + 120) * 0.75 - 0.18,
                            b.random(salt + i + 160) - 0.5)
                    .normalize();
            Vec3 at = middle.add(way.scale(reach * b.random(salt + i + 200, 0.35F, 0.95F) * Brush.out(own)))
                    .add(0.0, own * own * reach * 0.35, 0.0);
            double half = size * b.random(salt + i + 240, 0.7F, 1.25F) * (0.45 + 0.75 * Brush.out(own));
            int frame = Math.min(7, 1 + (int) (own * 6.5F));
            float heat = 1.0F - Brush.ease(own * 1.5F - 0.15F);
            b.dull("smoke", frame, at, half, i * 1.7F, 0x3C3431, 0.85F * (1.0F - own * own));
            b.sprite(
                    "smoke",
                    frame,
                    at,
                    half * 0.96,
                    i * 1.7F,
                    Mth.color(1.0F, 0.30F + 0.48F * heat, 0.04F + 0.26F * heat * heat),
                    heat * 0.98F);
        }
    }

    private static void fireballBurst(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float open = b.since(0, 11);
        Strokes.star(b, Vec3.ZERO, reach * 0.55, 0xFFE0A0, b.since(0, 4));
        billows(b, Vec3.ZERO, reach * 0.95, 20, reach * 0.36, 19.0F, 500);
        for (int shell = 0; shell < 6 && b.age < 9.0F; shell++) {
            Vec3 way = new Vec3(b.random(shell + 700) - 0.5, b.random(shell + 710) * 0.6, b.random(shell + 720) - 0.5)
                    .normalize();
            b.model(
                    "flame_crest",
                    "roll",
                    b.age,
                    way.scale(reach * 1.05 * Brush.out(b.age / 9.0F)),
                    b.tumble(shell, 0.35F),
                    0.75F * (float) (reach / 2.5),
                    WHITE,
                    1.0F - b.since(5, 9),
                    true);
        }
        if (open < 1.0F) {
            for (int i = 0; i < b.many(8); i++) {
                Vec3 way =
                        new Vec3(b.random(i) - 0.5, b.random(i + 40) * 0.7 - 0.15, b.random(i + 80) - 0.5).normalize();
                double far = reach * (0.18 + 0.72 * Brush.out(open)) * b.random(i + 120, 0.7F, 1.05F);
                double size = reach
                        * 0.30
                        * Mth.sin(Math.min(1.0F, open * 0.85F + 0.15F) * Mth.PI)
                        * b.random(i + 160, 0.7F, 1.2F);
                Vec3 at = way.scale(far).add(0.0, open * 0.35, 0.0);
                b.standing(
                        "flame",
                        (b.age * 0.7F + i) % 8,
                        at.add(0.0, -size, 0.0),
                        b.right.scale(size * 0.8),
                        new Vec3(0.0, size * 2.0, 0.0),
                        WHITE,
                        1.0F);
            }
        }
        Strokes.sparks(b, Vec3.ZERO, new Vec3(0.0, 0.25, 0.0), 22, reach * 1.1, 2.2, 0xFFC060, b.since(0, 16), 300);
        Vec3 floor = new Vec3(0.0, 0.0, 0.0);
        b.ground(
                "scorch",
                floor,
                reach * 0.75 * Brush.out(b.since(0, 5)),
                0,
                WHITE,
                0.85F * (1.0F - b.since(30, 48)),
                false,
                0.0);
    }

    private static void flameWave(Brush b, FxEngine.Show s) {
        double reach = s.size();
        for (int row = 0; row < 3; row++) {
            float own = b.age - row * 2.6F;
            if (own <= 0.0F || own >= 12.0F) {
                continue;
            }
            double far = 0.7 + (reach - 0.9) * Brush.out(own / 12.0F) * (1.0 - row * 0.10);
            int count = Math.max(8, (int) (far * 6.283 / 1.15));
            for (int i = 0; i < count; i++) {
                double angle = (i + row * 0.5) * 6.283 / count;
                Vec3 at = b.round(angle, far, 0.0);
                Vec3 way = b.round(angle, 1.0, 0.0);
                float big = (1.35F + 0.35F * b.random(i * 3 + row)) * (float) Mth.clamp(far / reach + 0.35, 0.5, 1.0);
                b.model(
                        "flame_crest",
                        "roll",
                        own + b.random(i + row * 50) * 1.4F,
                        at.add(0.0, b.floor(at), 0.0),
                        Brush.along(way),
                        big,
                        WHITE,
                        own > 9.5F ? 1.0F - (own - 9.5F) / 2.5F : 1.0F,
                        true);
                if (own > 6.0F && i % 2 == 0) {
                    float ash = (own - 6.0F) / 6.0F;
                    b.dull(
                            "dust",
                            ash * 6.0F,
                            at.add(way.scale(0.4)).add(0.0, b.floor(at) + 0.7 + ash * 0.9, 0.0),
                            0.12 + 0.1 * ash,
                            i,
                            ASH,
                            0.9F * (1.0F - ash));
                }
            }
        }
        b.ground(
                "scorch",
                Vec3.ZERO,
                reach * 0.98 * Brush.out(b.since(0, 11)),
                1,
                WHITE,
                0.55F * (1.0F - b.since(18, 30)),
                false,
                0.0);
        for (int i = 0; i < b.many(26); i++) {
            float own = b.since(b.random(i) * 9.0F, b.random(i) * 9.0F + 14.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 at = b.round(
                        b.random(i + 30) * 6.283, reach * (0.3 + 0.7 * b.random(i)) + own * 0.4, 0.2 + own * 1.8);
                b.sprite("ember", i, at, 0.055 * (1.0 - own * 0.6), 0.0F, EMBER, 1.0F - own);
            }
        }
    }

    private static void meteorCall(Brush b, FxEngine.Show s) {
        double high = s.on() == null ? 1.8 : s.on().getBbHeight();
        float grown = Brush.ease(b.since(1, 15)), torn = b.since(17, 21), left = 1.0F - b.since(20, 26);
        Vec3 over = new Vec3(0.0, high + 1.0 + 0.10 * Mth.sin(b.age * 0.6F), 0.0)
                .lerp(new Vec3(0.0, high - 0.1, 0.0).add(b.ahead.scale(0.7)), Brush.in(torn));
        if (torn < 1.0F) {
            b.model(
                    "meteor",
                    "fall",
                    b.age * 1.5F,
                    over,
                    b.facing(),
                    (0.10F + 0.46F * grown) * (1.0F - torn * 0.6F),
                    WHITE,
                    1.0F,
                    false);
            b.sprite("glow", 0, over, 0.5 + 0.9 * grown, 0.0F, 0xFF7020, 0.5F * grown * (1.0F - torn));
            b.level("thinring", over, 0.7 + 0.25 * grown, b.age * 0.1F, FLAME, 0.8F * grown * (1.0F - torn));
        }
        b.ground("arcane", Vec3.ZERO, 1.9 * grown, 0, 0xFF8A3C, 0.85F * left * grown, true, 0.0);
        b.ground("glow", Vec3.ZERO, 2.3 * grown, 0, 0xFF5A18, 0.45F * left, true, 0.002);
        for (int i = 0; i < b.many(22); i++) {
            float own = Mth.frac(b.age * 0.055F + b.random(i));
            double angle = b.random(i + 40) * 6.283 + own * 2.2, far = Mth.lerp(own, 1.9, 0.15);
            Vec3 at = b.round(angle, far, own * (high + 1.0));
            b.sprite("ember", i, at, 0.06, 0.0F, EMBER, Mth.sin(own * Mth.PI) * left);
            b.strip(
                    "ray",
                    at.add(0.0, -0.32, 0.0),
                    at,
                    0.02,
                    0.0F,
                    0xFF7A28,
                    0.0F,
                    0.7F * Mth.sin(own * Mth.PI) * left);
        }
    }

    private static void meteorFall(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float way = b.since(0, FALL), down = way * way * 0.75F + way * 0.25F;
        Vec3 sky = s.to(), at = sky.scale(1.0 - down).add(0.0, 1.0, 0.0), back = sky.normalize();
        float shown = 1.0F - b.since(FALL, FALL + 1.5F), marked = Brush.out(b.since(0, 3));
        double shadow = reach * (0.16 + 0.84 * down);
        b.ground("shade", Vec3.ZERO, shadow, 0, 0x140A08, 0.60F + 0.35F * down, false, 0.002);
        b.ground("arcane", Vec3.ZERO, reach * marked, 0, 0xFF7A30, 0.45F + 0.35F * down, true, 0.004);
        b.ground("ring", Vec3.ZERO, shadow, 0, 0xFF5A20, 0.35F + 0.55F * down, true, 0.006);
        b.ground("thinring", Vec3.ZERO, reach * marked, 0, 0xFFD080, 0.95F, true, 0.008);
        for (int i = 0; i < 36; i++) {
            Vec3 foot = b.round(i * 0.17453, reach * 0.985 * marked, 0.0),
                    ground = foot.add(0.0, b.floor(foot) + 0.02, 0.0);
            double high = (0.22 + 0.65 * down) * (0.75 + 0.35 * Mth.sin(b.age * 0.9F + i * 2.4F));
            b.strip(
                    "ray",
                    ground,
                    ground.add(0.0, high, 0.0),
                    reach * 0.09,
                    0.0F,
                    i % 3 == 0 ? 0xFFD080 : 0xFF7A30,
                    0.75F,
                    0.0F);
        }
        if (shown <= 0.0F) {
            return;
        }
        double size = reach * 0.36;
        for (int i = 0; i < 16; i++) {
            float share = i / 16.0F;
            Vec3 place = at.add(back.scale(0.8 + share * 7.5))
                    .add(
                            (b.random(i) - 0.5) * 1.3 * share,
                            (b.random(i + 20) - 0.5) * 1.3 * share,
                            (b.random(i + 40) - 0.5) * 1.3 * share);
            double half = size * (1.15 - share * 0.75);
            if (share < 0.6F) {
                b.sprite(
                        "flame",
                        (b.age * 0.9F + i) % 8.0F,
                        place,
                        half,
                        i * 0.7F + b.age * 0.2F,
                        share < 0.25F ? 0xFFE8B0 : FLAME,
                        0.9F * (1.0F - share));
            }
            b.dull(
                    "smoke",
                    (b.age * 0.35F + i) % 8,
                    place.add(back.scale(1.6)),
                    half * 1.1,
                    i,
                    0x50443E,
                    0.55F * (1.0F - share));
        }
        b.sprite("glow", 0, at, size * 2.4, 0.0F, 0xFF7020, 0.6F);
        b.model(
                "meteor",
                "fall",
                b.age * 2.0F,
                at,
                Brush.along(back.scale(-1.0)),
                (float) (size / 0.72),
                WHITE,
                1.0F,
                false);
    }

    private static void meteorImpact(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float cool = b.since(6, 58);
        b.ground(
                "crater",
                Vec3.ZERO,
                reach * 0.52 * Brush.out(b.since(0, 2)),
                1,
                0xD0B8A8,
                1.0F - b.since(80, 100),
                false,
                0.004);
        b.ground(
                "scorch",
                Vec3.ZERO,
                reach * Math.min(1.0F, 0.25F + b.since(1, 18)),
                0,
                WHITE,
                0.95F * (1.0F - b.since(76, 100)),
                false,
                0.002);
        b.ground(
                "shock",
                Vec3.ZERO,
                reach * Brush.out(b.since(0, 9)),
                0,
                0xFFC890,
                0.95F * (1.0F - b.since(3, 10)),
                true,
                0.006);
        Strokes.star(b, new Vec3(0.0, 1.0, 0.0), reach * 0.75, 0xFFD080, b.since(0, 5));
        float open = b.since(0, 15);
        billows(b, new Vec3(0.0, 0.7, 0.0), reach * 0.85, 44, reach * 0.24, 26.0F, 800);
        if (open < 1.0F) {
            for (int i = 0; i < b.many(16); i++) {
                double angle = i * 2.399, up = b.random(i) * 1.25;
                double far = reach * (0.15 + 0.8 * Brush.out(open)) * b.random(i + 40, 0.65F, 1.05F);
                Vec3 at = b.round(angle, far * Math.cos(up), far * Math.sin(up) * 0.85);
                double size = reach * 0.24 * Mth.sin(Math.min(1.0F, open * 0.8F + 0.2F) * Mth.PI);
                b.standing(
                        "flame",
                        (b.age * 0.6F + i) % 8,
                        at,
                        b.right.scale(size * 0.85),
                        new Vec3(0.0, size * 2.3, 0.0),
                        i % 4 == 0 ? 0xFFE0C0 : WHITE,
                        1.0F);
            }
        }
        Ultimates.meteorWave(b, s);
        for (int i = 0; i < b.many(12); i++) {
            double angle = i * 0.524 + b.random(i + 80) * 0.4;
            Vec3 at = b.thrown(
                    new Vec3(0.0, 0.6, 0.0),
                    b.round(angle, 0.10 + 0.22 * b.random(i + 90), 0.32 + 0.30 * b.random(i + 100)),
                    0.05,
                    b.age);
            float size = 0.16F * b.random(i + 110, 0.6F, 1.5F) * (1.0F - b.since(56, 74));
            b.model(
                    "meteor",
                    null,
                    0,
                    at.add(0.0, size * 0.5, 0.0),
                    b.tumble(i, b.age < 16.0F ? 0.4F : 0.0F),
                    size,
                    Mth.color(1.0F - cool * 0.6F, 1.0F - cool * 0.75F, 1.0F - cool * 0.75F),
                    1.0F,
                    false);
            if (b.age < 18.0F) {
                b.sprite("flame", (b.age + i) % 8.0F, at, 0.16, 0.0F, FLAME, 0.8F * (1.0F - b.age / 18.0F));
            }
        }
        Strokes.shards(b, new Vec3(0.0, 0.2, 0.0), 14, 0.17, 0.42, 0.22F, b.age, 60.0F, 300);
        for (int i = 0; i < b.many(16); i++) {
            float own = b.since(i * 1.3F, 26.0F + i * 2.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 at = b.round(
                        b.random(i + 130) * 6.283,
                        reach * 0.35 * b.random(i + 140) + own * 1.2,
                        0.5 + own * (3.0 + 2.5 * b.random(i + 150)));
                b.dull("smoke", own * 8.0F, at, 0.6 + 1.1 * own, i, 0x4A423E, 0.85F * (1.0F - own));
            }
        }
        Strokes.sparks(
                b,
                new Vec3(0.0, 0.6, 0.0),
                new Vec3(0.0, 0.8, 0.0),
                34,
                reach * 0.8,
                2.2,
                0xFFC870,
                b.since(0, 24),
                400);
    }

    private static void scorchedEarth(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float left = 1.0F - b.since(s.what().ticks() - 14, s.what().ticks());
        b.ground("scorch", Vec3.ZERO, reach * 1.0, 0, WHITE, 0.85F * left, false, 0.003);
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * 0.9,
                1,
                0xFF8030,
                0.85F * left * (0.8F + 0.2F * Mth.sin(b.age * 0.2F)),
                true,
                0.006);
        for (int i = 0; i < b.many(reach * 5.0); i++) {
            double angle = i * 2.399, far = reach * 0.93 * Math.sqrt((i + 0.5) / b.many(reach * 5.0));
            Vec3 at = b.round(angle, far, 0.0);
            double high = (0.45 + 0.5 * b.random(i)) * (0.75 + 0.25 * Mth.sin(b.age * 0.5F + i * 2.1F)) * left;
            b.standing(
                    "flame",
                    (b.age * 0.45F + i * 1.7F) % 8,
                    at.add(0.0, b.floor(at), 0.0),
                    b.right.scale(0.22 + 0.12 * b.random(i + 40)),
                    new Vec3(0.0, high, 0.0),
                    WHITE,
                    0.95F);
            if (i % 3 == 0) {
                float own = Mth.frac(b.age / 24.0F + b.random(i + 80));
                b.sprite(
                        "ember",
                        i,
                        at.add(0.0, b.floor(at) + own * 1.7, 0.0),
                        0.05,
                        0.0F,
                        EMBER,
                        Mth.sin(own * Mth.PI) * left);
            }
        }
    }

    private static void lanceForm(Brush b, FxEngine.Show s) {
        Vec3 grip = hand(b, s, false).add(0.0, 0.10, 0.0);
        float grown = Brush.ease(b.since(1, 6));
        Vec3 look = s.on() == null ? b.ahead : s.on().getViewVector(s.partial());
        b.model(
                "frost_lance",
                null,
                0,
                grip.add(look.scale(0.25)),
                Brush.along(look),
                0.25F + 0.85F * grown,
                WHITE,
                Math.min(1.0F, b.age / 3.0F),
                false);
        for (int i = 0; i < b.many(14); i++) {
            float own = b.since(b.random(i) * 3.0F, b.random(i) * 3.0F + 4.0F);
            Vec3 line = grip.add(look.scale((b.random(i + 20) - 0.4) * 2.2)),
                    off =
                            new Vec3(b.random(i + 40) - 0.5, b.random(i + 60) - 0.5, b.random(i + 80) - 0.5)
                                    .normalize()
                                    .scale(0.8 * (1.0 - own));
            b.sprite("flake", i, line.add(off), 0.07, b.age * 0.2F + i, ICE, own < 1.0F ? own : 0.0F);
        }
    }

    private static void lanceBreak(Brush b, FxEngine.Show s) {
        Vec3 way = s.to().normalize();
        Strokes.star(b, Vec3.ZERO, 0.8, ICE, b.since(0, 5));
        b.hoop("thinring", Vec3.ZERO, way, 0.2 + 0.9 * Brush.out(b.since(0, 8)), RIME, 0.9F * (1.0F - b.since(1, 8)));
        for (int i = 0; i < b.many(11); i++) {
            Vec3 speed = way.scale(0.10 + 0.16 * b.random(i))
                    .add(
                            (b.random(i + 20) - 0.5) * 0.22,
                            (b.random(i + 40) - 0.2) * 0.22,
                            (b.random(i + 60) - 0.5) * 0.22);
            Vec3 at = speed.scale(b.age).add(0.0, -0.016 * b.age * b.age, 0.0);
            b.model(
                    "frost_lance",
                    null,
                    0,
                    at,
                    b.tumble(i, 0.3F),
                    0.12F + 0.12F * b.random(i + 80),
                    WHITE,
                    1.0F - b.since(8, 15),
                    false);
        }
        for (int i = 0; i < b.many(10); i++) {
            Vec3 off = new Vec3(b.random(i + 100) - 0.5, b.random(i + 110) - 0.4, b.random(i + 120) - 0.5)
                    .scale(0.6 + 1.6 * Brush.out(b.t));
            b.sprite("flake", i, off.add(0.0, -b.t * 0.5, 0.0), 0.12, b.age * 0.1F + i, ICE, 1.0F - b.t);
        }
    }

    private static void frostNova(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float run = Brush.out(b.since(0, 9)), left = 1.0F - b.since(24, 36);
        b.ground("frost", Vec3.ZERO, reach * Math.max(0.1, run), 0, WHITE, 0.95F * left, false, 0.002);
        b.ground(
                "thinring",
                Vec3.ZERO,
                reach * Math.max(0.1, run),
                0,
                RIME,
                0.95F * (1.0F - b.since(8, 20)),
                true,
                0.006);
        for (int i = 0; i < 6; i++) {
            double angle = i * 1.0472 + 0.26;
            Vec3 at = b.round(angle, reach * 0.74 * run, 0.0);
            float size = (0.35F + 1.15F * run) * (float) (reach / 5.0);
            float gone = b.since(12 + i * 0.7F, 22 + i * 0.7F);
            b.model(
                    "frost_flake",
                    null,
                    0,
                    at.add(0.0, b.floor(at) + 0.42 + 0.12 * Mth.sin(b.age * 0.3F + i) - 0.3 * gone, 0.0),
                    new Quaternionf()
                            .rotationY(b.age * 0.12F * (i % 2 == 0 ? 1 : -1))
                            .rotateX(0.10F),
                    size,
                    WHITE,
                    1.0F - gone,
                    false);
        }
        int rim = b.many(reach * 7.0);
        for (int i = 0; i < rim; i++) {
            double angle = i * 6.283 / rim + b.random(i) * 0.1;
            float up = b.since(7 + b.random(i + 40) * 3.0F, 12);
            Vec3 at = b.round(angle, reach * b.random(i + 80, 0.94F, 1.02F), 0.0);
            b.sprite(
                    "flake",
                    i,
                    at.add(0.0, b.floor(at) + 0.10, 0.0),
                    0.13 * up * b.random(i + 120, 0.7F, 1.4F),
                    b.random(i + 160) * 3.0F,
                    RIME,
                    left);
        }
        for (int i = 0; i < b.many(20); i++) {
            float own = b.since(b.random(i + 200) * 8.0F, b.random(i + 200) * 8.0F + 16.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 at = b.round(b.random(i + 220) * 6.283, reach * b.random(i + 240), 0.2 + own * 0.9);
                b.sprite("snow", i, at, 0.045, 0.0F, WHITE, Mth.sin(own * Mth.PI));
            }
        }
    }

    private static void blizzard(Brush b, FxEngine.Show s) {
        double reach = s.size();
        int life = s.what().ticks() - Ultimates.trace(Fx.BLIZZARD);
        float shown = Math.min(1.0F, b.age / 14.0F) * (1.0F - b.since(life - 16, life));
        Ultimates.blizzardFreezes(b, s);
        if (shown <= 0.0F) {
            return;
        }
        double turn = 0.35 * Mth.sin(b.age * 0.021F);
        Vec3 wind = b.at(Math.cos(turn), 0.0, Math.sin(turn)).normalize(), side = new Vec3(-wind.z, 0.0, wind.x);
        float gust = 0.62F + 0.38F * Mth.sin(b.age * 0.085F) * Mth.cos(b.age * 0.031F + 1.0F);
        b.ground("frost", Vec3.ZERO, reach * 0.98, 0, WHITE, 0.55F * shown, false, 0.002);
        b.ground("glow", Vec3.ZERO, reach * 1.12, 0, 0xF4FAFF, 0.75F * shown, false, 0.004);
        int streaks = b.many(reach * 46.0);
        for (int i = 0; i < streaks; i++) {
            float speed = 0.055F * b.random(i, 0.7F, 1.35F), own = Mth.frac(b.random(i + 300) + b.age * speed);
            int pass = Mth.floor(b.random(i + 300) + b.age * speed);
            double off = (b.random(i + pass * 7 + 600) * 2.0 - 1.0) * reach * 0.96,
                    half = Math.sqrt(Math.max(0.0, reach * reach - off * off));
            double high = 0.2 + 4.6 * b.random(i + pass * 11 + 900);
            float clear = Mth.sin((float) off * 0.9F + b.age * 0.045F) * 0.5F + 0.5F;
            float alpha = shown * Mth.clamp(gust * 1.5F - clear * 0.9F, 0.0F, 1.0F) * Mth.sin(own * Mth.PI);
            Vec3 at = side.scale(off)
                    .add(wind.scale((own * 2.0 - 1.0) * half))
                    .add(0.0, high + (0.5 - own) * half * 0.62, 0.0);
            if (alpha > 0.03F && at.y > b.floor(at)) {
                Vec3 along = wind.scale(1.0).add(0.0, -0.31, 0.0);
                if (i % 7 == 0) {
                    b.sprite(
                            "flake",
                            i,
                            at,
                            0.13 * b.random(i + 40, 0.7F, 1.5F),
                            b.age * 0.25F + i,
                            WHITE,
                            Math.min(1.0F, alpha * 1.4F));
                } else {
                    b.strip(
                            "ray",
                            at.subtract(along.scale(0.5 + 0.7 * gust)),
                            at,
                            0.034 + 0.026 * b.random(i + 80),
                            0.0F,
                            i % 5 == 0 ? ICE : WHITE,
                            0.0F,
                            Math.min(1.0F, alpha * 1.4F));
                }
            }
        }
        for (int i = 0; i < b.many(reach * 8.0); i++) {
            float own = Mth.frac(b.random(i + 1200) + b.age * 0.028F * b.random(i + 1240, 0.8F, 1.3F));
            double off = (b.random(i + 1280) * 2.0 - 1.0) * reach * 0.92, half = Math.sqrt(reach * reach - off * off);
            Vec3 at = side.scale(off + 0.3 * Mth.sin(own * 6.0F + i)).add(wind.scale((own * 2.0 - 1.0) * half));
            b.dull(
                    "smoke",
                    (own * 8.0F + i) % 8,
                    at.add(0.0, b.floor(at) + 0.24 + 0.16 * b.random(i + 1320), 0.0),
                    0.55 + 0.45 * b.random(i + 1360),
                    i,
                    0xF6FBFF,
                    0.75F * shown * (0.5F + 0.5F * gust) * Mth.sin(own * Mth.PI));
        }
        for (int i = 0; i < b.many(reach * 4.5); i++) {
            float own = Mth.frac(b.random(i + 1400) + b.age * 0.04F);
            double off = (b.random(i + 1440) * 2.0 - 1.0) * reach * 0.8,
                    half = Math.sqrt(reach * reach - off * off) * 0.95;
            Vec3 at = side.scale(off)
                    .add(wind.scale((own * 2.0 - 1.0) * half))
                    .add(0.0, 1.2 + 2.6 * b.random(i + 1480) - own, 0.0);
            b.strip(
                    "wind",
                    at.subtract(wind.scale(2.2)).add(0.0, 0.7, 0.0),
                    at,
                    0.42,
                    b.age * 0.02F,
                    0xF2FAFF,
                    0.0F,
                    0.7F * shown * gust * Mth.sin(own * Mth.PI));
            b.dull(
                    "smoke",
                    (i + b.age * 0.1F) % 8,
                    at.add(0.0, -0.4, 0.0),
                    0.8 + 0.5 * b.random(i + 1520),
                    i,
                    0xEAF4FC,
                    0.30F * shown * gust * Mth.sin(own * Mth.PI));
        }
    }

    private static void chainArc(Brush b, FxEngine.Show s) {
        float left = 1.0F - b.t * b.t;
        boolean first = s.amount() == 0;
        b.bolt(
                Vec3.ZERO,
                s.to(),
                (first ? 0.075 : 0.055) * left,
                first ? 0.62F : 0.42F,
                first ? 3 : 1,
                0,
                SPARK,
                STORM,
                left);
        b.bolt(Vec3.ZERO, s.to(), 0.026 * left, 0.95F, 0, 500, SPARK, 0xB48CFF, left * 0.8F);
        Strokes.star(b, s.to(), first ? 0.8 : 0.6, 0xC8D0FF, b.since(0, 5));
        for (int i = 0; i < 4; i++) {
            int now = (int) (b.age / 2.0F) * 17 + i;
            Vec3
                    a =
                            s.to().add(
                                            (b.random(now) - 0.5) * 0.9,
                                            (b.random(now + 40) - 0.6) * 1.4,
                                            (b.random(now + 80) - 0.5) * 0.9),
                    c =
                            a.add(
                                    (b.random(now + 120) - 0.5) * 0.8,
                                    (b.random(now + 160) - 0.5) * 0.9,
                                    (b.random(now + 200) - 0.5) * 0.8);
            b.bolt(a, c, 0.018, 0.2F, 0, now, SPARK, STORM, left * 0.9F);
        }
        Strokes.sparks(b, s.to(), new Vec3(0.0, 0.2, 0.0), 7, 1.2, 1.8, 0xD8DCFF, b.t, 300);
    }

    private static void lightningStep(Brush b, FxEngine.Show s) {
        Vec3 to = s.to();
        float apart = b.since(2, 11), left = 1.0F - b.since(5, 12);
        double[][] body = {
            {-0.25, 1.45, 0.25, 1.45},
            {0.25, 1.45, 0.25, 1.9},
            {0.25, 1.9, -0.25, 1.9},
            {-0.25, 1.9, -0.25, 1.45},
            {-0.26, 1.4, 0.26, 1.4},
            {-0.26, 1.4, -0.24, 0.72},
            {0.26, 1.4, 0.24, 0.72},
            {-0.24, 0.72, 0.24, 0.72},
            {-0.3, 1.38, -0.58, 0.98},
            {-0.58, 0.98, -0.42, 0.6},
            {0.3, 1.38, 0.62, 1.12},
            {0.62, 1.12, 0.78, 1.42},
            {-0.14, 0.7, -0.3, 0.32},
            {-0.3, 0.32, -0.34, 0.0},
            {0.14, 0.7, 0.34, 0.4},
            {0.34, 0.4, 0.3, 0.0}
        };
        for (int i = 0; i < body.length; i++) {
            double[] line = body[i];
            Vec3 fly = new Vec3(
                            (b.random(i) - 0.5) * 1.4, (b.random(i + 20) - 0.3) * 1.2, (b.random(i + 40) - 0.5) * 1.4)
                    .scale(apart * apart);
            boolean dark = b.random(i + (int) (b.age / 1.5F) * 23 + 60) < apart * 0.7F;
            if (!dark && left > 0.0F) {
                b.bolt(
                        b.right.scale(line[0]).add(0.0, line[1], 0.0).add(fly),
                        b.right.scale(line[2]).add(0.0, line[3], 0.0).add(fly),
                        0.026 * left,
                        0.07F,
                        0,
                        i * 31,
                        SPARK,
                        STORM,
                        left);
            }
        }
        if (b.age < 9.0F) {
            float gone = b.since(2, 9);
            for (int cord = 0; cord < 3; cord++) {
                Vec3 high = new Vec3(0.0, 0.25 + cord * 0.5, 0.0).add(b.right.scale((cord - 1) * 0.3));
                b.bolt(
                        to.scale(gone * 0.9).add(high),
                        to.add(high),
                        (cord == 1 ? 0.06 : 0.035) * (1.0 - gone * 0.6),
                        0.55F,
                        cord == 1 ? 3 : 0,
                        cord * 700,
                        SPARK,
                        cord == 1 ? STORM : 0xB48CFF,
                        1.0F - gone);
            }
        }
        int marks = Math.max(2, (int) (to.length() / 0.9));
        for (int i = 0; i <= marks; i++) {
            Vec3 at = to.scale(i / (double) marks);
            b.ground(
                    "scorch",
                    at,
                    0.30 + 0.12 * b.random(i + 90),
                    i,
                    0xC0C0E0,
                    0.6F * (1.0F - b.since(12, 26)),
                    false,
                    0.001);
        }
        float ring = b.since(1, 9);
        b.ground("thinring", to, s.size() * Brush.out(ring), 0, 0xC8D0FF, 0.9F * (1.0F - ring), true, 0.004);
        Strokes.star(b, to.add(0.0, 0.9, 0.0), 1.0, 0xD0D4FF, b.since(0, 6));
        for (int i = 0; i < 7 && b.age < 10.0F; i++) {
            double angle = i * 0.9 + b.random(i + (int) (b.age / 2.0F) * 9);
            Vec3 end = to.add(b.round(angle, s.size() * 0.75 * b.random(i + 120, 0.5F, 1.0F), 0.08));
            b.bolt(to.add(0.0, 0.5, 0.0), end, 0.02, 0.35F, 0, i * 77, SPARK, STORM, 1.0F - b.age / 10.0F);
        }
        Strokes.sparks(b, to.add(0.0, 0.8, 0.0), new Vec3(0.0, 0.4, 0.0), 12, 1.5, 2.0, 0xDCE0FF, b.since(0, 11), 200);
    }

    private static void wrathCall(Brush b, FxEngine.Show s) {
        float shown = Math.min(1.0F, b.age / 12.0F)
                * (1.0F - b.since(s.what().ticks() - 18, s.what().ticks()));
        double high = 10.5;
        int beat = (int) (b.age / 8.0F);
        float flash = Math.max(0.0F, 1.0F - (b.age - beat * 8.0F) / 3.0F) * (b.age > 9.0F ? 1.0F : 0.0F);
        for (int i = 0; i < b.many(34); i++) {
            double angle = i * 2.399 + b.age * 0.006, far = 8.5 * Math.sqrt((i + 0.5) / 34.0);
            Vec3 at = b.round(angle, far, high + 0.9 * (b.random(i) - 0.5) + 0.12 * Mth.sin(b.age * 0.08F + i));
            boolean lit = b.random(i + beat * 13 + 60) < 0.35F * flash;
            b.dull(
                    "smoke",
                    3 + i % 3,
                    at,
                    1.55 + 0.7 * b.random(i + 30),
                    i * 1.3F,
                    lit ? 0xC8CCF8 : 0x3A3E50,
                    (lit ? 0.95F : 0.82F) * shown);
        }
        Ultimates.wrathRing(b, shown, beat, flash);
        if (s.on() instanceof AbstractClientPlayer) {
            Vec3 finger = hand(b, s, false).add(0.0, 0.25, 0.0);
            float rise = Brush.in(b.since(3, 10));
            Vec3 top = finger.lerp(new Vec3(0.0, high, 0.0), rise);
            if (b.age < 12.0F && rise > 0.0F) {
                b.bolt(finger, top, 0.020, 0.42F, 1, 0, SPARK, STORM, 0.95F);
            } else if (b.age < 40.0F && flash > 0.0F) {
                b.bolt(finger, new Vec3(0.0, high, 0.0), 0.030 * flash, 0.55F, 1, beat * 91, SPARK, STORM, flash);
            }
            b.sprite("glow", 0, finger, 0.3 + 0.2 * flash, 0.0F, STORM, 0.7F * shown * (b.age < 40.0F ? 1.0F : 0.0F));
        }
    }

    private static void wrathBolt(Brush b, FxEngine.Show s) {
        Vec3 sky = s.to();
        if (s.amount() >= 64) {
            Ultimates.lastBolt(b, s);
        }
        float first = 1.0F - b.since(0, 5), second = b.since(4, 5) * (1.0F - b.since(5, 10));
        if (first > 0.0F) {
            b.bolt(sky, Vec3.ZERO, 0.17 * first, 1.5F, 5, 0, WHITE, STORM, first);
            b.bolt(
                    sky.add(0.4, 0.0, 0.3),
                    new Vec3(0.0, 0.2, 0.0),
                    0.06 * first,
                    2.1F,
                    3,
                    900,
                    SPARK,
                    0xB48CFF,
                    first * 0.9F);
        }
        if (second > 0.0F) {
            b.bolt(sky, Vec3.ZERO, 0.10 * second, 1.4F, 3, 0, WHITE, STORM, second);
        }
        Strokes.star(b, new Vec3(0.0, 0.5, 0.0), 1.7, 0xD0D8FF, b.since(0, 5));
        b.ground("scorch", Vec3.ZERO, 1.25, s.amount(), WHITE, 0.95F * (1.0F - b.since(20, 34)), false, 0.002);
        b.ground("glow", Vec3.ZERO, 2.4, 0, 0xA8B4FF, 0.9F * (1.0F - b.since(0, 7)), true, 0.004);
        for (int i = 0; i < 6 && b.age < 9.0F; i++) {
            double angle = i * 1.047 + b.random(i + (int) (b.age / 2.0F) * 7);
            b.bolt(
                    new Vec3(0.0, 0.12, 0.0),
                    b.round(angle, 2.0 * b.random(i + 30, 0.6F, 1.1F), 0.10),
                    0.022,
                    0.30F,
                    0,
                    i * 57,
                    SPARK,
                    STORM,
                    1.0F - b.age / 9.0F);
        }
        Strokes.sparks(
                b, new Vec3(0.0, 0.3, 0.0), new Vec3(0.0, 0.8, 0.0), 16, 1.8, 2.0, 0xE0E4FF, b.since(0, 13), 100);
        Strokes.shards(b, new Vec3(0.0, 0.1, 0.0), 5, 0.11, 0.26, 0.14F, b.age, 26.0F, 200);
    }
}
