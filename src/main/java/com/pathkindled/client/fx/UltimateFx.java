package com.pathkindled.client.fx;

import com.pathkindled.kit.Fx;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class UltimateFx {
    private static final int WHITE = 0xFFFFFF,
            NIGHT = 0x120A28,
            VIOLET = 0xB478FF,
            MOON = 0xBCE0FF,
            GOLD = 0xFFD060,
            SUN = 0xFFF0B8,
            STORM = 0x78D0FF,
            JADE = 0x74F0B4,
            FIRE = 0xFF8430,
            EMBER = 0xFFC060,
            BLOOD = 0xF03840,
            SKY = 0xA8E8FF,
            SOUL = 0x5CF0D0,
            LEAF = 0x9CF078,
            ROSE = 0xFF90C0,
            BRASS = 0xF0C060,
            INK = 0x0C1020,
            RUNE = 0x70ECFF,
            GRAVE = 0x74F0A0,
            DAWN = 0xFFC890,
            WALL = 0x88C8FF,
            DUST = 0xB0A898,
            SOOT = 0x4A423E;

    private UltimateFx() {}

    static void scenes() {
        FxEngine.scene(Fx.ULTIMATE_FEEDS, UltimateFx::feeds);
        FxEngine.scene(Fx.ULTIMATE_GROWS, UltimateFx::grows);
        FxEngine.scene(Fx.ULTIMATE_CHAIN, UltimateFx::chain);
        FxEngine.scene(Fx.ULTIMATE_BURST, UltimateFx::burst);
        FxEngine.scene(Fx.ULTIMATE_ECHO, (b, s) -> {
            Vec3 middle = new Vec3(0.0, tall(s) * 0.58, 0.0).subtract(b.ahead.scale(wide(s) * 0.5 + 0.05));
            Strokes.cut(b, middle, b.right.scale(0.9).add(0.0, 0.5, 0.0), 1.0, 0.13, s.amount(), b.since(0, 9));
            Strokes.cut(b, middle, b.right.scale(-0.9).add(0.0, 0.5, 0.0), 0.8, 0.08, WHITE, b.since(2, 11));
            Strokes.sparks(b, middle, b.ahead.scale(-0.3), 8, 1.1, 1.2, s.amount(), b.since(1, 13), 30);
        });
        FxEngine.scene(Fx.NIGHT_GATHERS, UltimateFx::nightGathers);
        FxEngine.scene(Fx.NIGHT_STEP, UltimateFx::nightStep);
        FxEngine.scene(Fx.MOONRISE, UltimateFx::moonrise);
        FxEngine.scene(Fx.OATH_GUARD, UltimateFx::oathGuard);
        FxEngine.scene(Fx.OATH_JUDGEMENT, UltimateFx::judgement);
        FxEngine.scene(Fx.THUNDER_STRIKE, UltimateFx::thunder);
        FxEngine.scene(Fx.TITAN_FIST, UltimateFx::titanFist);
        FxEngine.scene(Fx.TITAN_SLAM, UltimateFx::titanSlam);
        FxEngine.scene(Fx.JADE_SKIN, (b, s) -> plates(b, s, JADE, 0x2C8C60));
        FxEngine.scene(Fx.WYRM_SWEEP, UltimateFx::wyrmSweep);
        FxEngine.scene(Fx.WYRM_BREATH, UltimateFx::wyrmBreath);
        FxEngine.scene(Fx.WYRM_EMBERS, UltimateFx::embers);
        FxEngine.scene(Fx.WORLD_SPLIT, UltimateFx::split);
        FxEngine.scene(Fx.FORGE_ERUPTION, UltimateFx::eruption);
        FxEngine.scene(Fx.MAGMA_MAIL, (b, s) -> plates(b, s, EMBER, 0x6C2C10));
        FxEngine.scene(Fx.HEAVEN_THRUST, UltimateFx::heavenThrust);
        FxEngine.scene(Fx.SKY_LANCE, UltimateFx::skyLance);
        FxEngine.scene(Fx.SKY_FALLS, UltimateFx::skyFalls);
        FxEngine.scene(Fx.SOUL_HARVEST, UltimateFx::soulHarvest);
        FxEngine.scene(Fx.SOUL_RETURNS, UltimateFx::soulReturns);
        FxEngine.scene(Fx.THORN_SONG, UltimateFx::thornSong);
        FxEngine.scene(Fx.THORN_ROOTS, UltimateFx::thornRoots);
        FxEngine.scene(Fx.THORN_BURST, UltimateFx::thornBurst);
        FxEngine.scene(Fx.STAR_FALL, UltimateFx::starFall);
        FxEngine.scene(Fx.SWARM_RISES, UltimateFx::swarm);
        FxEngine.scene(Fx.SCARAB_BURSTS, (b, s) -> {
            Strokes.star(b, Vec3.ZERO, s.size() * 0.5, BRASS, b.since(0, 5));
            b.sprite("ring", 0, Vec3.ZERO, s.size() * (0.2 + 0.6 * Brush.out(b.t)), 0.0F, BRASS, 0.9F * (1.0F - b.t));
            for (int i = 0; i < 7; i++) {
                b.box(
                        b.thrown(
                                new Vec3(0.0, 0.1, 0.0), b.round(i * 0.9, 0.14, 0.12 + 0.1 * b.random(i)), 0.05, b.age),
                        0.05,
                        0.015,
                        0.04,
                        b.tumble(i, 0.5F),
                        i % 2 == 0 ? 0xD09838 : 0x28A890,
                        1.0F - b.t * b.t,
                        false);
            }
        });
        FxEngine.scene(Fx.SIEGE_SHOT, UltimateFx::siegeShot);
        FxEngine.scene(Fx.SIEGE_PULL, (b, s) -> {
            for (int i = 0; i < b.many(26); i++) {
                double angle = i * 2.4, high = 2.4 * (b.random(i) - 0.2);
                float own = b.since(b.random(i + 40) * 4.0F, 8.0F + b.random(i + 40) * 4.0F);
                double from = s.size() * (1.0 - Brush.in(own)), to = Math.max(0.0, from - 1.6);
                b.strip(
                        "streak",
                        b.round(angle, from, high * (0.4 + 0.6 * from / s.size())),
                        b.round(angle, to, high * (0.4 + 0.6 * to / s.size())),
                        0.045,
                        0.0F,
                        i % 3 == 0 ? WHITE : EMBER,
                        0.0F,
                        own <= 0.0F ? 0.0F : 0.9F * (1.0F - own * own));
            }
            b.sprite("glow", 0, Vec3.ZERO, 0.4 + 0.7 * b.t, 0.0F, FIRE, 0.8F * b.t);
        });
        FxEngine.scene(Fx.SIEGE_BLAST, UltimateFx::siegeBlast);
        FxEngine.scene(Fx.WORLD_TURNS, UltimateFx::worldTurns);
        FxEngine.scene(Fx.VERDICT_OPENS, UltimateFx::verdictOpens);
        FxEngine.scene(Fx.VERDICT_SEAL, UltimateFx::verdictSeal);
        FxEngine.scene(Fx.KING_RISES, UltimateFx::kingRises);
        FxEngine.scene(Fx.TRIBUTE_PAID, UltimateFx::tribute);
        FxEngine.scene(Fx.DAWN_RISES, UltimateFx::dawnRises);
        FxEngine.scene(Fx.GATE_STANDS, UltimateFx::gateStands);
        FxEngine.scene(Fx.CROWN_FALLS, UltimateFx::crownFalls);
    }

    private static double tall(FxEngine.Show s) {
        return s.on() == null ? 1.8 : s.on().getBbHeight();
    }

    private static double wide(FxEngine.Show s) {
        return s.on() == null ? 0.6 : s.on().getBbWidth();
    }

    private static Vec3 look(Brush b, FxEngine.Show s) {
        return s.on() == null ? b.ahead : s.on().getViewVector(s.partial());
    }

    private static Vec3 flat(Brush b, FxEngine.Show s) {
        return s.on() == null ? b.ahead : Vec3.directionFromRotation(0.0F, s.on().getViewYRot(s.partial()));
    }

    private static Vec3 foot(Brush b, Vec3 at) {
        return at.add(0.0, b.floor(at), 0.0);
    }

    private static Vec3 bend(Vec3 a, Vec3 m, Vec3 z, float t) {
        return a.scale((1.0 - t) * (1.0 - t)).add(m.scale(2.0 * t * (1.0 - t))).add(z.scale(t * t));
    }

    private static void flames(
            Brush b, Vec3 foot, int count, double wide, double high, double size, float alpha, int salt) {
        if (alpha <= 0.02F) {
            return;
        }
        for (int i = 0; i < b.many(count); i++) {
            float round = b.age / 10.0F + b.random(salt + i), own = Mth.frac(round);
            int lap = salt + i * 31 + Mth.floor(round) * 7;
            Vec3 at = foot.add(
                    b.round(b.random(lap) * 6.283, wide * Math.sqrt(b.random(lap + 3)), size * 0.7 + high * own));
            b.sprite(
                    "flame",
                    (b.age * 0.7F + i) % 8.0F,
                    at,
                    size * (1.0 - 0.45 * own),
                    0.0F,
                    own < 0.3F ? 0xFFE4A8 : own < 0.65F ? 0xFFA440 : 0xE85018,
                    alpha * Math.min(1.0F, own * 6.0F) * (1.0F - own));
        }
    }

    private static void rising(Brush b, double reach, int count, double high, int color, int salt) {
        for (int i = 0; i < b.many(count); i++) {
            float own = b.since(b.random(salt + i) * 0.5F * b.life, (0.5F + 0.5F * b.random(salt + i)) * b.life);
            if (own > 0.0F && own < 1.0F) {
                Vec3 at = b.round(b.random(salt + i + 50) * 6.283, reach * Math.sqrt(b.random(salt + i + 100)), 0.0);
                b.sprite(
                        "mote",
                        i % 4,
                        foot(b, at).add(0.0, 0.1 + high * own, 0.0),
                        0.06,
                        0.0F,
                        i % 4 == 0 ? WHITE : color,
                        1.0F - own);
            }
        }
    }

    private static void wave(Brush b, double from, double to, float t, int color, double lift) {
        if (t > 0.0F && t < 1.0F) {
            b.ground("shock", Vec3.ZERO, Mth.lerp(Brush.out(t), from, to), 0, color, 0.9F * (1.0F - t), true, lift);
        }
    }

    private static void feeds(Brush b, FxEngine.Show s) {
        double big = s.size();
        Vec3 from = new Vec3(0.0, 0.9 * big, 0.0),
                to = s.to().add(0.0, 1.05, 0.0),
                way = to.subtract(from),
                side = way.cross(new Vec3(0.0, 1.0, 0.0));
        side = side.lengthSqr() < 1.0E-4 ? b.right : side.normalize();
        for (int i = 0; i < 5; i++) {
            float head = Brush.ease(b.since(i * 1.1F, 12.0F + i * 1.1F)),
                    tail = Brush.ease(b.since(4.0F + i * 1.1F, 17.0F + i));
            Vec3 start = from.add(b.round(i * 1.257, 0.45 * big, 0.5 * big * (b.random(i) - 0.5))),
                    mid =
                            start.lerp(to, 0.45)
                                    .add(side.scale((i - 2) * 0.35))
                                    .add(0.0, 0.7 + 0.3 * b.random(i + 9), 0.0);
            Vec3 last = bend(start, mid, to, tail);
            for (int k = 1; k <= 6 && head > tail; k++) {
                Vec3 next = bend(start, mid, to, Mth.lerp(k / 6.0F, tail, head));
                b.strip("streak", last, next, 0.05, 0.0F, s.amount(), (k - 1) / 6.0F * 0.9F, k / 6.0F * 0.9F);
                last = next;
            }
            if (head > 0.0F && head < 1.0F) {
                b.sprite("mote", i % 4, bend(start, mid, to, head), 0.10, 0.0F, WHITE, 1.0F);
            }
        }
        b.sprite(
                "ring",
                0,
                from,
                big * (0.7 - 0.5 * b.since(0, 8)),
                b.age * 0.1F,
                s.amount(),
                0.7F * (1.0F - b.since(0, 8)));
        Strokes.star(b, to, 0.35, s.amount(), b.age > 13.0F ? b.since(13, 20) : -1.0F);
    }

    private static void grows(Brush b, FxEngine.Show s) {
        double high = tall(s);
        for (int i = 0; i < 4; i++) {
            float own = b.since(i * 4.0F, 18.0F + i * 4.0F);
            if (own > 0.0F && own < 1.0F) {
                b.level(
                        "ring",
                        new Vec3(0.0, (high + 0.5) * Brush.out(own), 0.0),
                        1.05 - 0.45 * own,
                        i + b.age * 0.05F,
                        i % 2 == 0 ? s.amount() : WHITE,
                        0.9F * (1.0F - own));
            }
        }
        wave(b, 0.3, 2.6, b.since(0, 14), s.amount(), 0.006);
        rising(b, 1.0, 26, 2.4, s.amount(), 10);
        Strokes.star(b, new Vec3(0.0, high + 0.55, 0.0), 0.7, s.amount(), b.age > 16.0F ? b.since(16, 28) : -1.0F);
    }

    private static void chain(Brush b, FxEngine.Show s) {
        Vec3 from = new Vec3(0.0, 1.0, 0.0), to = s.to().add(0.0, 1.0, 0.0);
        float run = Brush.out(b.since(0, 3)), left = 1.0F - b.since(4, b.life);
        b.bolt(from, from.lerp(to, run), 0.030 * s.size() + 0.008, 0.22F, 2, 7, WHITE, s.amount(), left);
        Strokes.star(b, to, 0.45 * s.size() + 0.15, s.amount(), b.age > 2.0F ? b.since(2, 7) : -1.0F);
        Strokes.sparks(b, to, new Vec3(0.0, 0.3, 0.0), 5, 0.9, 1.0, s.amount(), b.since(2, 10), 12);
    }

    private static void burst(Brush b, FxEngine.Show s) {
        double reach = s.size();
        Vec3 middle = new Vec3(0.0, 0.8, 0.0);
        wave(b, 0.3, reach, b.since(0, 10), s.amount(), 0.006);
        b.sprite("glow", 0, middle, 0.9, 0.0F, s.amount(), 0.8F * (1.0F - b.since(0, 6)));
        Strokes.star(b, middle, 1.1, WHITE, b.since(0, 6));
        for (int i = 0; i < b.many(18); i++) {
            Vec3 way = new Vec3(b.random(i) - 0.5, 0.7 * b.random(i + 20) - 0.15, b.random(i + 40) - 0.5).normalize();
            double far = reach * Brush.out(b.t) * b.random(i + 60, 0.5F, 1.0F);
            b.strip(
                    "ray",
                    middle.add(way.scale(Math.max(0.0, far - 0.7))),
                    middle.add(way.scale(far)),
                    0.05,
                    0.0F,
                    i % 3 == 0 ? WHITE : s.amount(),
                    0.0F,
                    1.0F - b.t);
        }
    }

    private static void plates(Brush b, FxEngine.Show s, int light, int stone) {
        float born = Brush.out(b.since(0, 8)), gone = b.since(b.life - 10, b.life);
        double high = tall(s);
        for (int i = 0; i < 8; i++) {
            double angle = i * 0.785 + b.age * 0.045,
                    reach = Mth.lerp(born, 1.6, 0.72) + 0.05 * Mth.sin(b.age * 0.12F + i);
            Vec3 at = b.round(angle, reach, high * (0.30 + 0.42 * (i % 2)) - 0.8 * gone * gone),
                    out = b.round(angle, 1.0, 0.0);
            b.box(
                    at,
                    0.03,
                    0.19 * born,
                    0.13 * born,
                    new Quaternionf().rotationY((float) -Math.atan2(out.z, out.x)),
                    stone,
                    1.0F - gone,
                    false);
            b.box(
                    at.add(out.scale(0.035)),
                    0.012,
                    0.10 * born,
                    0.03 * born,
                    new Quaternionf().rotationY((float) -Math.atan2(out.z, out.x)),
                    light,
                    1.0F - gone,
                    true);
        }
        wave(b, 1.4, 0.4, b.since(0, 9), light, 0.006);
    }

    private static void nightGathers(Brush b, FxEngine.Show s) {
        Vec3 hand = MageFx.hand(b, s, true);
        float in = Brush.in(b.since(0, 5)), out = b.since(5, 12);
        for (int i = 0; i < 9; i++) {
            double angle = i * 0.698 + b.age * 0.3;
            Vec3 at = hand.add(b.round(angle, 0.9 * (1.0 - in), 0.35 * Mth.sin(i * 2.0F) * (1.0F - in)));
            b.model(
                    "night_blade",
                    null,
                    0,
                    at,
                    Brush.along(
                            hand.subtract(at).lengthSqr() < 1.0E-4
                                    ? b.ahead
                                    : hand.subtract(at).normalize()),
                    0.35F,
                    WHITE,
                    in * (1.0F - out),
                    true);
        }
        b.dull("smoke", 3, hand, 0.35 * in, 0.0F, NIGHT, 0.7F * (1.0F - out));
        b.ground("shade", Vec3.ZERO, 1.6 * Brush.out(b.t), 0, NIGHT, 0.7F * (1.0F - b.t), false, 0.004);
    }

    private static void nightStep(Brush b, FxEngine.Show s) {
        for (int i = 0; i < b.many(14); i++) {
            float own = b.since(b.random(i) * 3.0F, 9.0F + b.random(i) * 6.0F);
            b.dull(
                    "smoke",
                    own * 7.9F,
                    b.round(i * 0.9, 0.2 + 0.6 * Brush.out(own), 0.2 + 1.5 * b.random(i + 20)),
                    0.26 + 0.2 * own,
                    i,
                    NIGHT,
                    0.85F * Math.min(1.0F, own * 6.0F) * (1.0F - own));
        }
        for (int i = 0; i < 7; i++) {
            float own = b.since(i * 0.6F, 10.0F + i * 0.6F);
            b.model(
                    "shadow_rag",
                    null,
                    0,
                    b.round(i * 0.9 + b.age * 0.25, 0.75 * (1.0 - 0.6 * own), 0.2 + 1.5 * own),
                    Brush.along(b.round(i * 0.9 + b.age * 0.25, 1.0, 0.0)),
                    0.5F * (1.0F - own),
                    WHITE,
                    1.0F - own,
                    false);
            b.sprite(
                    "mote",
                    i % 4,
                    b.round(i * 1.7, 0.7, 0.3 + 1.4 * own),
                    0.05,
                    0.0F,
                    VIOLET,
                    own <= 0.0F ? 0.0F : 1.0F - own);
        }
    }

    private static void moonrise(Brush b, FxEngine.Show s) {
        for (int i = 0; i < 12; i++) {
            float own = b.since(i * 0.35F, 9 + i * 0.35F);
            Vec3 at = b.at(-0.3 - 1.4 * b.random(i), 0.15 + 1.4 * b.random(i + 10), 1.5 * (b.random(i + 20) - 0.5));
            b.strip(
                    "streak",
                    at.subtract(b.ahead.scale(3.4 * Mth.sin(own * Mth.PI))),
                    at,
                    0.035,
                    0.0F,
                    i % 3 == 0 ? WHITE : MOON,
                    0.0F,
                    0.85F * (1.0F - own));
        }
        if (WeaponFx.ownEyes(s)) {
            return;
        }
        Vec3 moon = b.at(-0.9, 2.0 + 0.5 * Brush.out(b.since(0, 8)), 0.0);
        float there = Brush.out(b.since(0, 4)) * (1.0F - b.since(12, 20));
        b.sprite("glow", 0, moon, 0.95 * there, 0.0F, MOON, 0.6F * there);
        b.model(
                "moon_wave",
                null,
                0,
                moon,
                Brush.along(b.right).rotateZ(1.571F).rotateX(0.4F),
                0.7F * there,
                WHITE,
                there,
                true);
        for (int i = 0; i < 8; i++) {
            b.sprite(
                    "cross",
                    1,
                    moon.add(b.round(i * 0.785 + b.age * 0.03, 0.9 + 0.3 * b.random(i), 0.8 * (b.random(i + 9) - 0.5))),
                    0.06,
                    0.0F,
                    WHITE,
                    there * (0.5F + 0.5F * Mth.sin(b.age * 0.6F + i)));
        }
    }

    private static void oathGuard(Brush b, FxEngine.Show s) {
        double high = tall(s);
        float born = Brush.out(b.since(0, 4)), gone = b.since(b.life - 4, b.life);
        b.rose("hallow", Vec3.ZERO, 1.7, born, GOLD, 0.9F * (1.0F - gone), 0.006);
        for (int i = 0; i < 8; i++) {
            double angle = i * 0.785 + b.age * 0.07;
            Vec3 at = b.round(angle, 1.05, 0.25 * high * born);
            b.model(
                    "oath_sword",
                    null,
                    0,
                    at,
                    Brush.along(b.round(angle, -1.0, 0.0)),
                    0.36F * born,
                    WHITE,
                    0.9F * (1.0F - gone),
                    true);
        }
        b.level("thinring", new Vec3(0.0, high * 0.62, 0.0), 1.05, b.age * 0.07F, SUN, 0.8F * born * (1.0F - gone));
    }

    private static void judgement(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float fall = Brush.in(b.since(1, 8)), gone = b.since(26, 37), hit = b.age - 8.0F;
        b.rose("hallow", Vec3.ZERO, reach, Brush.out(b.since(0, 6)), GOLD, 0.95F * (1.0F - gone), 0.006);
        float scale = 2.0F;
        Vec3 at = new Vec3(0.0, Mth.lerp(fall, 13.0, -0.9), 0.0);
        if (b.age > 1.0F) {
            b.model(
                    "oath_sword",
                    null,
                    0,
                    at,
                    b.facing(),
                    scale,
                    WHITE,
                    Math.min(1.0F, b.since(1, 4)) * (1.0F - gone),
                    true);
            if (fall < 1.0F) {
                b.strip("ray", at.add(0.0, 3.0, 0.0), at.add(0.0, 11.0, 0.0), 0.5, 0.0F, SUN, 0.8F, 0.0F);
            }
        }
        if (hit <= 0.0F) {
            return;
        }
        float flash = Mth.clamp(hit / 6.0F, 0.0F, 1.0F);
        b.beam(
                new Vec3(0.0, 0.0, 0.0),
                new Vec3(0.0, 14.0, 0.0),
                0.35 * (1.0 - flash),
                WHITE,
                GOLD,
                0.8F * (1.0F - flash));
        Strokes.star(b, new Vec3(0.0, 0.5, 0.0), 1.6, SUN, flash);
        wave(b, 0.4, reach * 1.15, b.since(8, 18), SUN, 0.010);
        wave(b, 0.2, reach * 0.8, b.since(11, 21), GOLD, 0.012);
        Strokes.blocks(b, reach * 0.55, 12, 0.32, 0.30F, hit, 12.0F, 60);
        Strokes.shards(b, new Vec3(0.0, 0.1, 0.0), 12, 0.15, 0.32, 0.15F, hit, 22.0F, 90);
        for (int i = 0; i < b.many(14); i++) {
            Vec3 way = b.round(i * 0.449, 1.0, 0.0);
            double far = reach * Brush.out(Math.min(1.0F, hit / 9.0F));
            b.strip(
                    "ray",
                    foot(b, way.scale(far * 0.45)).add(0.0, 0.12, 0.0),
                    foot(b, way.scale(far)).add(0.0, 0.12, 0.0),
                    0.10 * (1.0 - flash),
                    0.0F,
                    i % 2 == 0 ? WHITE : GOLD,
                    0.9F * (1.0F - flash),
                    0.0F);
        }
        rising(b, reach * 0.8, 24, 2.2, GOLD, 200);
    }

    private static void thunder(Brush b, FxEngine.Show s) {
        double big = s.size();
        float left = 1.0F - b.since(5, 12);
        Vec3 top = new Vec3(1.2 * (b.random(1) - 0.5), 15.0, 1.2 * (b.random(2) - 0.5));
        if (left > 0.0F) {
            b.bolt(top, Vec3.ZERO, 0.11 * big, 0.55F, 6, 3, WHITE, STORM, left);
            b.bolt(top.add(0.4, 0.0, -0.3), new Vec3(0.3, 0.0, 0.2), 0.05 * big, 0.8F, 4, 9, WHITE, 0x3C8CFF, left);
        }
        for (int i = 0; i < b.many(9); i++) {
            float own = b.since(0, 20 + i);
            b.dull(
                    "smoke",
                    2 + own * 4.0F,
                    top.add(b.round(i * 0.7, 1.3 * b.random(i + 5), 0.4 * b.random(i + 15))),
                    0.9 + 0.4 * own,
                    i,
                    b.age < 4.0F ? 0xB8D8F0 : 0x38445C,
                    0.8F * (1.0F - own));
        }
        Strokes.star(b, new Vec3(0.0, 0.4, 0.0), 1.3 * big, STORM, b.since(0, 6));
        wave(b, 0.3, 2.8 * big, b.since(0, 10), STORM, 0.008);
        b.ground("scorch", Vec3.ZERO, 1.3 * big, 0, 0x141820, 0.85F * (1.0F - b.since(14, 24)), false, 0.003);
        for (int i = 0; i < 7; i++) {
            float own = b.since(1 + i * 0.5F, 9 + i * 0.5F);
            if (own > 0.0F && own < 1.0F) {
                double angle = i * 0.898 + 0.4;
                Vec3 end = b.round(angle, 2.0 * big * Brush.out(own), 0.0);
                b.bolt(
                        new Vec3(0.0, 0.12, 0.0),
                        foot(b, end).add(0.0, 0.10, 0.0),
                        0.018,
                        0.3F,
                        1,
                        20 + i,
                        WHITE,
                        STORM,
                        1.0F - own);
            }
        }
        Strokes.shards(b, Vec3.ZERO, 9, 0.13, 0.34, 0.13F, b.age, 22.0F, 60);
        Strokes.sparks(b, new Vec3(0.0, 0.2, 0.0), new Vec3(0.0, 0.8, 0.0), 14, 1.6, 1.4, STORM, b.since(0, 14), 90);
    }

    private static void titanFist(Brush b, FxEngine.Show s) {
        Vec3 way = flat(b, s), side = new Vec3(-way.z, 0.0, way.x);
        double reach = s.size();
        float out = Brush.out(b.since(0, 5)), gone = b.since(11, 20);
        boolean own = WeaponFx.ownEyes(s);
        Vec3 at = way.scale(0.6 + (reach - 1.6) * out).add(0.0, 1.25, 0.0);
        b.model(
                "jade_fist",
                null,
                0,
                at,
                Brush.along(way),
                2.6F * (0.4F + 0.6F * Math.min(1.0F, out * 1.4F)),
                WHITE,
                (own ? 0.75F : 1.0F) * (1.0F - gone),
                false);
        for (int i = 0; i < 3; i++) {
            float t = b.since(i * 1.5F, 9 + i * 1.5F);
            b.hoop(
                    "shock",
                    at.add(way.scale(1.1 + 0.6 * t)),
                    way,
                    0.8 + (1.9 - 0.3 * i) * Brush.out(t),
                    i % 2 == 0 ? JADE : WHITE,
                    0.8F * (1.0F - t) * (t > 0.0F ? 1.0F : 0.0F));
        }
        for (int i = 0; i < b.many(16); i++) {
            Vec3 chip = b.thrown(
                    way.scale(reach * 0.55 * b.random(i))
                            .add(side.scale(2.0 * (b.random(i + 20) - 0.5)))
                            .add(0.0, 0.9, 0.0),
                    way.scale(0.10 + 0.15 * b.random(i + 40))
                            .add(side.scale(0.2 * (b.random(i + 60) - 0.5)))
                            .add(0.0, 0.16 * b.random(i + 80), 0.0),
                    0.05,
                    b.age);
            b.box(
                    chip,
                    0.05,
                    0.05,
                    0.07,
                    b.tumble(i, 0.4F),
                    i % 4 == 0 ? 0xE8B438 : i % 2 == 0 ? 0x38A078 : 0xA8ECC8,
                    1.0F - gone,
                    false);
        }
        Strokes.dust(b, way.scale(reach * 0.5), 0.3, reach * 0.6, 16, 0.34, DUST, b.since(0, 18), 120);
        b.strip(
                "wind",
                side.scale(-0.9).add(way.scale(0.5)).add(0.0, 1.2, 0.0),
                at.add(side.scale(-1.2)),
                0.35,
                b.age * 0.2F,
                WHITE,
                0.0F,
                0.6F * (1.0F - gone));
        b.strip(
                "wind",
                side.scale(0.9).add(way.scale(0.5)).add(0.0, 1.2, 0.0),
                at.add(side.scale(1.2)),
                0.35,
                b.age * 0.2F,
                WHITE,
                0.0F,
                0.6F * (1.0F - gone));
    }

    private static void titanSlam(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float fall = Brush.in(b.since(0, 4)), gone = b.since(14, 24);
        Vec3 front = b.ahead.scale(3.0);
        b.model(
                "jade_fist",
                null,
                0,
                front.add(0.0, Mth.lerp(fall, 6.0, 0.8), 0.0),
                new Quaternionf(b.facing()).rotateX(-1.45F),
                2.4F,
                WHITE,
                Math.min(1.0F, b.age / 2.0F) * (1.0F - gone),
                false);
        float hit = b.age - 4.0F;
        if (hit > 0.0F) {
            b.ground(
                    "cracks",
                    front,
                    reach * 0.9 * Brush.out(b.since(4, 9)),
                    1,
                    0x10281C,
                    0.95F * (1.0F - gone),
                    false,
                    0.003);
            b.ground(
                    "cracks",
                    front,
                    reach * 0.6 * Brush.out(b.since(4, 9)),
                    3,
                    JADE,
                    0.8F * (1.0F - b.since(6, 20)),
                    true,
                    0.005);
            wave(b, 0.5, reach * 1.1, b.since(4, 14), JADE, 0.008);
            Strokes.blocks(b, reach * 0.45, 12, 0.5, 0.42F, hit, 16.0F, 40);
            Strokes.blocks(b, reach * 0.85, 18, 0.32, 0.32F, hit - 2.5F, 13.0F, 90);
            Strokes.dust(b, Vec3.ZERO, 0.4, reach, 22, 0.38, DUST, b.since(4, 24), 140);
        }
    }

    private static void wyrmSweep(Brush b, FxEngine.Show s) {
        double reach = s.size();
        Vec3 way = flat(b, s);
        double yaw = Math.atan2(way.x, way.z);
        float run = b.since(0, 9), gone = b.since(10, 24);
        int parts = 30;
        for (int layer = 0; layer < 2; layer++) {
            Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
            float[] alphas = new float[parts + 1];
            for (int i = 0; i <= parts; i++) {
                float share = i / (float) parts * run;
                double angle = -yaw + Math.toRadians(90.0 + 117.0 - 388.0 * share);
                Vec3 ray = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
                double far = reach * (0.78 + 0.22 * Brush.out(gone)) * (layer == 0 ? 1.0 : 0.72),
                        thick = (layer == 0 ? 1.7 : 1.0) * (1.0 - 0.6 * gone);
                outer[i] = ray.scale(far).add(0.0, 0.9 + 0.25 * Math.sin(share * 9.0) - 0.4 * gone, 0.0);
                inner[i] = ray.scale(far - thick).add(0.0, 0.75 - 0.4 * gone, 0.0);
                alphas[i] = (0.25F + 0.75F * share / Math.max(0.05F, run)) * (1.0F - gone);
            }
            b.band("slash_steel", inner, outer, alphas, layer == 0 ? FIRE : 0xFFE4A0, 1.0F, 0.0F);
        }
        for (int i = 0; i < b.many(46); i++) {
            float share = i / 46.0F, own = b.since(share * 9.0F, share * 9.0F + 13.0F);
            if (own <= 0.0F || own >= 1.0F) {
                continue;
            }
            double angle = -yaw + Math.toRadians(90.0 + 117.0 - 388.0 * share), far = reach * b.random(i, 0.55F, 1.0F);
            Vec3 at = new Vec3(Math.cos(angle) * far, 0.0, Math.sin(angle) * far);
            b.sprite(
                    "flame",
                    (b.age * 0.7F + i) % 8.0F,
                    foot(b, at).add(0.0, 0.35 + 0.9 * own, 0.0),
                    0.55 * (1.0 - 0.5 * own),
                    0.0F,
                    own < 0.35F ? 0xFFE4A8 : 0xFF9434,
                    Math.min(1.0F, own * 6.0F) * (1.0F - own));
        }
        b.ground("scorch", Vec3.ZERO, reach * 0.95, 0, 0x1A100C, 0.7F * run * (1.0F - b.since(18, 30)), false, 0.003);
        Strokes.dust(b, Vec3.ZERO, 0.5, reach, 18, 0.32, SOOT, b.since(2, 24), 200);
    }

    private static void wyrmBreath(Brush b, FxEngine.Show s) {
        Vec3 way = flat(b, s), side = new Vec3(-way.z, 0.0, way.x);
        boolean own = WeaponFx.ownEyes(s);
        float born = Brush.out(b.since(0, 3)), gone = b.since(18, 24);
        float large = own ? 1.9F : 3.0F;
        Vec3 head = way.scale(own ? 1.6 : 0.4).add(0.0, tall(s) + (own ? 0.9 : 1.15), 0.0),
                mouth = head.add(way.scale(large * 0.47)).add(0.0, large * -0.08, 0.0);
        b.model(
                "wyrm_head",
                "roar",
                Math.min(23.9F, b.age),
                head,
                new Quaternionf(Brush.along(way.add(0.0, -0.22, 0.0).normalize())),
                large * born,
                WHITE,
                1.0F - gone,
                false);
        double reach = s.size();
        for (int i = 0; i < b.many(70); i++) {
            float starts = 2.0F + b.random(i) * 13.0F, t = b.since(starts, starts + 8.0F);
            if (t <= 0.0F || t >= 1.0F) {
                continue;
            }
            double far = reach * t * b.random(i + 80, 0.8F, 1.05F), out = far * 0.62 * (b.random(i + 160) - 0.5) * 1.6;
            Vec3 goal = way.scale(far).add(side.scale(out)),
                    at =
                            mouth.lerp(
                                    new Vec3(goal.x, b.floor(goal) + 0.7 + 0.6 * b.random(i + 240), goal.z),
                                    Math.min(1.0, t * 1.4));
            at = new Vec3(mouth.x + goal.x * t, at.y, mouth.z + goal.z * t);
            b.sprite(
                    "flame",
                    (b.age * 0.8F + i) % 8.0F,
                    at,
                    (0.28 + 0.75 * t) * b.random(i + 320, 0.8F, 1.2F),
                    0.0F,
                    t < 0.3F ? 0xFFF0C0 : t < 0.65F ? 0xFFA840 : 0xE85418,
                    0.95F * (1.0F - t * t));
        }
        for (int i = 0; i < b.many(14); i++) {
            float t = b.since(6 + i, 20 + i);
            Vec3 at = way.scale(reach * b.random(i + 400, 0.4F, 1.0F))
                    .add(side.scale(reach * 0.7 * (b.random(i + 420) - 0.5)));
            b.dull(
                    "smoke",
                    t * 7.0F,
                    foot(b, at).add(0.0, 0.8 + 1.6 * t, 0.0),
                    0.5 + 0.4 * t,
                    i,
                    SOOT,
                    0.55F * Math.min(1.0F, t * 4.0F) * (1.0F - t));
        }
        if (b.age > 2.0F) {
            b.sprite("glow", 0, mouth, 0.7, 0.0F, FIRE, 0.7F * (1.0F - gone));
        }
    }

    private static void embers(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float alive = Brush.out(b.since(0, 8)) * (1.0F - b.since(b.life - 14, b.life));
        b.ground("scorch", Vec3.ZERO, reach, 1, 0x180E0A, 0.85F * alive, false, 0.003);
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * 0.95,
                0,
                FIRE,
                (0.65F + 0.25F * Mth.sin(b.age * 0.25F)) * alive,
                true,
                0.005);
        for (int i = 0; i < 9; i++) {
            Vec3 at = b.round(i * 2.4, reach * Math.sqrt((i + 0.5) / 9.0) * 0.9, 0.0);
            flames(b, foot(b, at), 3, 0.35, 0.8, 0.34, alive, 100 + i * 40);
        }
    }

    private static void split(Brush b, FxEngine.Show s) {
        Vec3 whole = s.to(), way = whole.multiply(1.0, 0.0, 1.0);
        double length = way.length();
        if (length < 0.5) {
            return;
        }
        way = way.scale(1.0 / length);
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        Quaternionf turn = Brush.along(way);
        float gone = b.since(38, 52);
        int parts = (int) (length / 0.75);
        for (int i = 0; i < parts; i++) {
            float comes = b.age - i * 0.48F;
            if (comes <= 0.0F) {
                continue;
            }
            float up = (comes < 3.0F
                            ? 1.25F * Brush.out(comes / 3.0F)
                            : 1.0F + 0.25F * (1.0F - Brush.ease(Math.min(1.0F, (comes - 3.0F) / 4.0F))))
                    * (1.0F - gone);
            Vec3 middle = way.scale((i + 0.5) * 0.75).add(side.scale(0.30 * Mth.sin(i * 1.7F)));
            double open = 0.52 + 0.24 * b.random(i);
            for (int k = -1; k <= 1; k += 2) {
                Vec3 at = middle.add(side.scale(k * open));
                float size = b.random(i * 2 + k + 1, 0.66F, 1.12F) * up;
                b.piece(
                        b.soil(at),
                        foot(b, at).add(0.0, size * 0.16, 0.0),
                        size,
                        new Quaternionf(turn)
                                .rotateZ(-k * b.random(i * 2 + k + 90, 0.55F, 0.95F))
                                .rotateX(0.35F * (b.random(i + 40) - 0.5F)));
            }
            Vec3 low = foot(b, middle);
            b.box(low.add(0.0, 0.03, 0.0), open * 0.80, 0.02, 0.42, turn, 0x1C0408, 1.0F - gone, false);
            b.box(
                    low.add(0.0, 0.05, 0.0),
                    open * 0.46 * (0.8 + 0.2 * Mth.sin(b.age * 0.4F + i)),
                    0.02,
                    0.42,
                    turn,
                    BLOOD,
                    1.0F - gone,
                    true);
            if (comes < 16.0F) {
                float t = comes / 16.0F;
                b.strip(
                        "ray",
                        low,
                        low.add(0.0, 3.6 * Brush.out(Math.min(1.0F, t * 2.0F)), 0.0),
                        0.62 * (1.0 - t),
                        0.0F,
                        i % 2 == 0 ? 0xFFA098 : BLOOD,
                        0.85F * (1.0F - t),
                        0.0F);
            }
            if (i % 3 == 0) {
                Strokes.dust(b, middle, 0.2, 1.7, 5, 0.42, DUST, Mth.clamp(comes / 14.0F, 0.0F, 1.0F), 100 + i * 9);
            }
        }
        float now = b.since(0, parts * 0.48F);
        if (now < 1.0F) {
            Vec3 head = way.scale(length * now);
            Strokes.star(b, foot(b, head).add(0.0, 0.5, 0.0), 1.5, 0xFFB0A8, 0.3F);
        }
        Strokes.shards(b, way.scale(length * 0.3), 14, 0.18, 0.42, 0.26F, b.age - 1.0F, 30.0F, 300);
        Strokes.shards(b, way.scale(length * 0.7), 14, 0.18, 0.42, 0.26F, b.age - 5.0F, 30.0F, 340);
    }

    private static void eruption(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float gone = b.since(36, 49);
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * Brush.out(b.since(0, 9)),
                0,
                0x140C08,
                0.95F * (1.0F - gone),
                false,
                0.003);
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * 0.96 * Brush.out(b.since(0, 9)),
                0,
                FIRE,
                0.9F * (1.0F - b.since(8, 40)),
                true,
                0.005);
        Strokes.star(b, new Vec3(0.0, 0.4, 0.0), 1.4, EMBER, b.since(0, 6));
        for (int ring = 0; ring < 3; ring++) {
            float comes = b.age - ring * 4.0F;
            int count = 5 + ring * 4;
            double far = reach * (0.24 + 0.30 * ring);
            wave(
                    b,
                    far * 0.7,
                    far + reach * 0.34,
                    b.since(ring * 4.0F, ring * 4.0F + 9.0F),
                    ring % 2 == 0 ? FIRE : EMBER,
                    0.008 + 0.002 * ring);
            for (int i = 0; i < count && comes > 0.0F; i++) {
                float own = comes - b.random(i + ring * 30) * 2.0F;
                if (own <= 0.0F) {
                    continue;
                }
                double angle = (i + 0.4 * b.random(i + ring * 30 + 9) + ring * 0.4) * 6.283 / count;
                Vec3 at = foot(b, b.round(angle, far, 0.0));
                float up = (own < 3.5F
                                ? 1.15F * Brush.out(own / 3.5F)
                                : 1.0F + 0.15F * (1.0F - Brush.ease(Math.min(1.0F, (own - 3.5F) / 4.0F))))
                        - 1.2F * Brush.in(b.since(28 + ring * 2, 42 + ring * 2));
                float size = b.random(i + ring * 30 + 60, 0.95F, 1.4F) * (1.1F - 0.1F * ring);
                b.model(
                        "lava_pillar",
                        null,
                        0,
                        at.add(0.0, -1.4 * size * (1.0F - Math.min(1.0F, up)), 0.0),
                        new Quaternionf().rotationY((float) (angle * 3.0 + i)),
                        size,
                        WHITE,
                        1.0F,
                        false);
                if (own < 12.0F) {
                    for (int k = 0; k < 2; k++) {
                        Vec3 gob = b.thrown(
                                at.add(0.0, 1.0, 0.0),
                                new Vec3(
                                        0.12 * (b.random(i * 3 + k + ring * 90) - 0.5),
                                        0.26 + 0.12 * b.random(i * 3 + k + 200),
                                        0.12 * (b.random(i * 3 + k + 300) - 0.5)),
                                0.045,
                                own);
                        b.cube(
                                gob,
                                0.07 * (1.0 - own / 16.0),
                                b.tumble(i + k, 0.4F),
                                k == 0 ? EMBER : FIRE,
                                1.0F,
                                true);
                    }
                }
                flames(
                        b,
                        at.add(0.0, 0.2, 0.0),
                        2,
                        0.35,
                        1.1,
                        0.34,
                        Math.min(1.0F, own / 4.0F) * (1.0F - b.since(26, 38)),
                        500 + ring * 200 + i * 40);
            }
        }
        for (int i = 0; i < b.many(16); i++) {
            float t = b.since(4 + i, 30 + i);
            b.dull(
                    "smoke",
                    t * 7.0F,
                    foot(b, b.round(i * 2.4, reach * b.random(i + 700), 0.0)).add(0.0, 0.6 + 2.2 * t, 0.0),
                    0.5 + 0.5 * t,
                    i,
                    SOOT,
                    0.5F * Math.min(1.0F, t * 5.0F) * (1.0F - t));
        }
    }

    private static void heavenThrust(Brush b, FxEngine.Show s) {
        Vec3 way = look(b, s),
                eye = new Vec3(0.0, s.on() == null ? 1.62 : s.on().getEyeHeight(), 0.0).add(0.0, -0.5, 0.0),
                side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize(),
                up = side.cross(way);
        double spread = 0.35, turn = s.amount() * 2.4;
        Vec3 off = side.scale(spread * Math.cos(turn)).add(up.scale(spread * 0.6 * Math.sin(turn)));
        Vec3 from = eye.add(way.scale(0.8)).add(off),
                to = eye.add(way.scale(s.size() * Brush.out(b.since(0, 3)))).add(off.scale(0.4));
        float left = 1.0F - b.since(2, 9);
        b.strip("ray", from, to, 0.16 * left, 0.0F, SKY, 0.1F, left);
        b.strip("ray", from, to, 0.06 * left, 0.0F, WHITE, 0.2F, left);
        b.model("sky_lance", null, 0, to.subtract(way.scale(0.9)), Brush.along(way), 0.55F, WHITE, left, true);
        b.hoop("thinring", to.subtract(way.scale(0.8 - 0.4 * b.t)), way, 0.12 + 0.35 * Brush.out(b.t), SKY, left);
    }

    private static void skyLance(Brush b, FxEngine.Show s) {
        Vec3 whole = s.to();
        double length = whole.length();
        if (length < 0.3) {
            return;
        }
        Vec3 way = whole.scale(1.0 / length);
        float run = Brush.out(b.since(0, 5)), gone = b.since(8, 22);
        Vec3 head = whole.scale(run);
        b.beam(Vec3.ZERO, head, 0.17 * (1.0 - gone), WHITE, SKY, 0.8F * (1.0F - gone));
        b.strip("wind", Vec3.ZERO, head, 0.95 * (1.0 - 0.6 * gone), b.age * 0.25F, SKY, 0.1F, 0.7F * (1.0F - gone));
        b.model(
                "sky_lance",
                null,
                0,
                head.subtract(way.scale(1.9)),
                Brush.along(way).rotateZ(b.age * 0.5F),
                2.4F,
                WHITE,
                1.0F - gone,
                true);
        int rings = Math.max(2, (int) (length / 2.2));
        for (int i = 0; i < rings; i++) {
            float own = b.since(i * 5.0F / rings, 9.0F + i * 5.0F / rings);
            if (own > 0.0F && own < 1.0F) {
                b.hoop(
                        i % 2 == 0 ? "shock" : "thinring",
                        way.scale((i + 0.6) * length / rings),
                        way,
                        0.4 + 1.5 * Brush.out(own),
                        i % 3 == 0 ? GOLD : SKY,
                        0.8F * (1.0F - own));
            }
        }
        Strokes.star(b, whole, 1.2, SKY, b.age > 4.0F ? b.since(4, 11) : -1.0F);
        Strokes.sparks(b, whole, way.scale(-0.4), 12, 1.4, 1.4, SKY, b.since(4, 16), 40);
    }

    private static void skyFalls(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float fall = Brush.in(b.since(2, 12)), gone = b.since(24, 34), hit = b.age - 12.0F;
        b.ground(
                "thinring",
                Vec3.ZERO,
                reach * (1.0 - 0.5 * fall),
                0,
                SKY,
                0.9F * (1.0F - b.since(12, 18)),
                true,
                0.006);
        Vec3 at = new Vec3(0.0, Mth.lerp(fall, 20.0, 2.6), 0.0);
        b.model(
                "sky_lance",
                null,
                0,
                at,
                new Quaternionf().rotationX(-Mth.HALF_PI),
                3.0F,
                WHITE,
                Math.min(1.0F, b.age / 4.0F) * (1.0F - gone),
                true);
        if (hit <= 0.0F) {
            b.strip("ray", at, at.add(0.0, 9.0, 0.0), 0.4, 0.0F, SKY, 0.8F, 0.0F);
            return;
        }
        float flash = Mth.clamp(hit / 6.0F, 0.0F, 1.0F);
        Strokes.star(b, new Vec3(0.0, 0.5, 0.0), 1.6, SKY, flash);
        wave(b, 0.4, reach * 1.1, b.since(12, 22), SKY, 0.008);
        wave(b, 0.3, reach * 0.7, b.since(14, 25), WHITE, 0.010);
        Strokes.blocks(b, reach * 0.6, 14, 0.4, 0.32F, hit, 13.0F, 30);
        Strokes.dust(b, Vec3.ZERO, 0.4, reach, 20, 0.34, 0xD8E8F0, b.since(12, 30), 80);
        for (int i = 0; i < b.many(12); i++) {
            Vec3 way = b.round(i * 0.52, 1.0, 0.35);
            double far = reach * Brush.out(Math.min(1.0F, hit / 8.0F));
            b.strip(
                    "wind",
                    way.scale(far * 0.5),
                    way.scale(far),
                    0.22 * (1.0 - flash),
                    b.age * 0.2F,
                    i % 2 == 0 ? WHITE : SKY,
                    0.0F,
                    0.8F * (1.0F - flash));
        }
    }

    private static void soulHarvest(Brush b, FxEngine.Show s) {
        double reach = s.size();
        Vec3 way = flat(b, s);
        float round = Brush.ease(b.since(0, 14)), gone = b.since(14, 24);
        for (int i = 0; i < 3; i++) {
            double angle = Math.atan2(way.z, way.x) + 1.9 - i * 2.094 - round * 6.283,
                    far = reach * Mth.lerp(round, 0.86, 0.50);
            Vec3 ray = new Vec3(Math.cos(angle), 0.0, Math.sin(angle)),
                    at = ray.scale(far).add(0.0, 0.85, 0.0);
            Vec3 goes = new Vec3(ray.z, 0.0, -ray.x);
            b.model(
                    "moon_wave",
                    null,
                    0,
                    at,
                    Brush.along(goes).rotateZ(0.25F),
                    (float) (reach * 0.42),
                    0x68F0D0,
                    Math.min(1.0F, b.age / 2.0F) * (1.0F - gone),
                    true);
            for (int k = 1; k < 5; k++) {
                double back = angle + k * 0.22;
                b.model(
                        "moon_wave",
                        null,
                        0,
                        new Vec3(Math.cos(back) * far, 0.85, Math.sin(back) * far),
                        Brush.along(new Vec3(Math.sin(back), 0.0, -Math.cos(back)))
                                .rotateZ(0.25F),
                        (float) (reach * 0.42) * (1.0F - 0.06F * k),
                        0x208C78,
                        (0.42F - 0.09F * k) * (1.0F - gone),
                        true);
            }
        }
        b.ground("shade", Vec3.ZERO, reach, 0, 0x06201C, 0.6F * Brush.out(b.since(0, 5)) * (1.0F - gone), false, 0.004);
        wave(b, reach, 0.8, b.since(4, 18), SOUL, 0.008);
        for (int i = 0; i < b.many(30); i++) {
            float own = b.since(b.random(i) * 8.0F, 12.0F + b.random(i) * 12.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 at = b.round(
                        i * 2.4 + own * 1.6, reach * (1.0 - 0.8 * Brush.ease(own)) * b.random(i + 60, 0.5F, 1.0F), 0.0);
                b.sprite(
                        "wisp",
                        (b.age * 0.7F + i) % 8.0F,
                        foot(b, at).add(0.0, 0.4 + 0.8 * own, 0.0),
                        0.22,
                        0.0F,
                        i % 3 == 0 ? WHITE : SOUL,
                        0.85F * Mth.sin(own * Mth.PI));
            }
        }
    }

    private static void soulReturns(Brush b, FxEngine.Show s) {
        double high = tall(s);
        Vec3 from = new Vec3(0.0, high * 0.6, 0.0),
                to = s.to().add(0.0, 1.2, 0.0),
                mid =
                        from.lerp(to, 0.4)
                                .add(b.right.scale(1.2 * (b.random(3) - 0.5)))
                                .add(0.0, 1.4, 0.0);
        float rise = b.since(0, 6), go = Brush.ease(b.since(5, 20));
        for (int i = 6; i >= 0; i--) {
            float t = Math.max(0.0F, go - i * 0.05F);
            Vec3 at = bend(from.add(0.0, 0.9 * rise, 0.0), mid, to, t);
            b.sprite(
                    "wisp",
                    (b.age * 0.6F + i) % 8.0F,
                    at,
                    (0.34 - 0.03 * i) * (1.0 - 0.4 * go),
                    0.0F,
                    i == 0 ? WHITE : SOUL,
                    (i == 0 ? 1.0F : 0.6F - 0.07F * i) * Math.min(1.0F, rise * 2.0F) * (1.0F - b.since(20, 24)));
        }
        Strokes.cut(b, from, b.right.add(0.0, 0.2, 0.0), 0.9, 0.12, SOUL, b.since(0, 8));
    }

    private static void thornSong(Brush b, FxEngine.Show s) {
        Vec3 bow = MageFx.hand(b, s, true),
                way = look(b, s),
                side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        for (int i = -3; i <= 3; i++) {
            Vec3 ray = way.add(side.scale(0.13 * i)).normalize();
            double far = 0.5 + 3.2 * Brush.out(b.t);
            b.strip(
                    "wind",
                    bow.add(ray.scale(far * 0.35)),
                    bow.add(ray.scale(far)),
                    0.13 * (1.0 - b.t),
                    b.age * 0.2F,
                    i % 2 == 0 ? LEAF : 0xE0FFC8,
                    0.0F,
                    0.9F * (1.0F - b.t));
        }
        for (int i = 0; i < b.many(16); i++) {
            Vec3 at = bow.add(way.scale(0.3 + 1.6 * b.t * b.random(i)))
                    .add(side.scale((b.random(i + 20) - 0.5) * 1.6 * b.t))
                    .add(0.0, (b.random(i + 40) - 0.4) * b.t - 0.5 * b.t * b.t, 0.0);
            b.sprite("leaf", i, at, 0.09, b.age * 0.2F + i, i % 3 == 0 ? ROSE : LEAF, 1.0F - b.t);
        }
    }

    private static void thornRoots(Brush b, FxEngine.Show s) {
        float up = Brush.out(b.since(0, 5)), gone = b.since(30, 40);
        float size = (float) Math.max(1.0, wide(s) / 0.6) * 1.05F;
        b.model(
                "thorn_coil",
                null,
                0,
                new Vec3(0.0, -1.2 * size * (1.0F - up) - 1.2 * size * Brush.in(gone), 0.0),
                new Quaternionf().rotationY(1.4F * (1.0F - up)),
                size,
                WHITE,
                1.0F,
                false);
        Strokes.dust(b, Vec3.ZERO, 0.2, 0.9 * size, 8, 0.2, 0x8C7850, b.since(0, 12), 10);
        for (int i = 0; i < 6; i++) {
            float own = b.since(4 + i * 3, 20 + i * 3);
            b.sprite(
                    "leaf",
                    i,
                    b.round(i * 1.1 + own, 0.6 * size, 1.6 - 1.4 * own),
                    0.07,
                    b.age * 0.15F + i,
                    ROSE,
                    own <= 0.0F ? 0.0F : 1.0F - own);
        }
    }

    private static void thornBurst(Brush b, FxEngine.Show s) {
        double reach = s.size();
        wave(b, 0.3, reach, b.since(0, 10), LEAF, 0.006);
        for (int i = 0; i < b.many(24); i++) {
            Vec3 way = b.round(i * 0.55, 1.0, 0.35 * b.random(i)).normalize();
            double far = reach * Brush.out(b.since(0, 9)) * b.random(i + 30, 0.6F, 1.0F);
            b.model(
                    "thorn_arrow",
                    null,
                    0,
                    way.scale(far).add(0.0, 0.6, 0.0),
                    Brush.along(way),
                    0.5F,
                    WHITE,
                    1.0F - b.since(8, 14),
                    false);
        }
        for (int i = 0; i < b.many(18); i++) {
            float own = b.since(b.random(i) * 3.0F, 14.0F + b.random(i) * 7.0F);
            b.sprite(
                    "leaf",
                    i,
                    b.round(i * 0.9, reach * 0.7 * Brush.out(own), 0.6 + 1.2 * own - 1.4 * own * own),
                    0.10,
                    b.age * 0.2F + i,
                    i % 2 == 0 ? ROSE : LEAF,
                    own <= 0.0F ? 0.0F : 1.0F - own);
        }
        Strokes.star(b, new Vec3(0.0, 0.7, 0.0), 1.0, 0xE8FFC8, b.since(0, 6));
    }

    private static void starFall(Brush b, FxEngine.Show s) {
        double reach = s.size(), big = Math.min(3.0, reach / 2.2);
        float when = Math.max(1, s.amount()), fall = b.age / when, hit = b.age - when;
        Vec3 from = b.ahead
                .scale(-7.0)
                .add(b.right.scale(3.0 * (b.random(1) - 0.5)))
                .add(0.0, 18.0, 0.0);
        b.ground(
                "thinring",
                Vec3.ZERO,
                reach * (0.35 + 0.65 * Math.min(1.0F, fall)),
                0,
                GOLD,
                hit > 0.0F ? Math.max(0.0F, 0.8F - hit / 6.0F) : 0.7F,
                true,
                0.006);
        if (hit < 0.0F) {
            Vec3 at = from.scale(1.0 - fall), tail = from.scale(1.0 - Math.max(0.0F, fall - 0.45F));
            b.strip("ray", tail, at, 0.45 * big, 0.0F, GOLD, 0.0F, 0.9F);
            b.strip("ray", tail.lerp(at, 0.4), at, 0.18 * big, 0.0F, WHITE, 0.0F, 1.0F);
            b.model("fallen_star", null, 0, at, b.tumble(1, 0.5F), (float) (0.9 * big), WHITE, 1.0F, true);
            b.sprite("glow", 0, at, 0.8, 0.0F, GOLD, 0.7F);
            return;
        }
        float flash = Mth.clamp(hit / 7.0F, 0.0F, 1.0F), gone = Mth.clamp((hit - 14.0F) / 11.0F, 0.0F, 1.0F);
        b.sprite("glow", 0, new Vec3(0.0, 0.5, 0.0), 1.0, 0.0F, SUN, 1.0F - flash);
        Strokes.star(b, new Vec3(0.0, 0.5, 0.0), 1.2 * big, SUN, flash);
        wave(b, 0.3, reach * 1.1, Mth.clamp(hit / 10.0F, 0.001F, 1.0F), GOLD, 0.008);
        b.ground("scorch", Vec3.ZERO, reach * 0.75, 0, 0x14101C, 0.8F * (1.0F - gone), false, 0.003);
        Strokes.shards(b, Vec3.ZERO, (int) (7 * big), 0.13, 0.30, 0.13F, hit, 22.0F, 40);
        if (big > 1.5) {
            Strokes.blocks(b, reach * 0.5, 14, 0.5, 0.40F, hit, 16.0F, 80);
            Strokes.blocks(b, reach * 0.85, 20, 0.3, 0.30F, hit - 3.0F, 12.0F, 120);
        }
        for (int i = 0; i < b.many(9 * big); i++) {
            Vec3 at = b.thrown(
                    new Vec3(0.0, 0.2, 0.0),
                    b.round(i * 2.4, b.random(i + 200, 0.06F, 0.20F), 0.2 + 0.18 * b.random(i + 220)),
                    0.045,
                    hit);
            b.model(
                    "fallen_star",
                    null,
                    0,
                    at.add(0.0, 0.06, 0.0),
                    b.tumble(i, 0.3F),
                    0.16F * (1.0F - gone),
                    WHITE,
                    1.0F,
                    true);
        }
    }

    private static void swarm(Brush b, FxEngine.Show s) {
        Vec3 box = MageFx.hand(b, s, true).add(look(b, s).scale(0.15)).add(0.0, 0.3, 0.0);
        for (int i = 0; i < 8; i++) {
            double angle = i * 0.785 + b.age * 0.5;
            float own = b.since(i * 0.5F, 12.0F + i * 0.5F);
            Vec3 at = box.add(b.round(angle, 0.25 + 0.5 * own, 0.5 * own + 0.1 * Mth.sin(b.age + i))),
                    goes = b.round(angle + 1.571, 1.0, 0.3);
            b.model(
                    "scarab",
                    "fly",
                    b.age,
                    at,
                    Brush.along(goes),
                    0.42F,
                    WHITE,
                    own <= 0.0F ? 0.0F : 1.0F - own * own,
                    false);
        }
        for (int i = 0; i < 6; i++) {
            b.sprite(
                    "ember", i, box.add(b.round(i, 0.4 * b.t, 0.6 * b.t * b.random(i))), 0.05, 0.0F, BRASS, 1.0F - b.t);
        }
    }

    private static void siegeShot(Brush b, FxEngine.Show s) {
        Vec3 way = look(b, s),
                nose = MageFx.hand(b, s, true).add(way.scale(0.9)).add(0.0, 0.12, 0.0),
                side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize(),
                up = side.cross(way);
        float flash = b.since(0, 6);
        b.sprite("glow", 0, nose, 0.95, 0.0F, FIRE, 0.9F * (1.0F - flash));
        for (int i = 0; i < 9; i++) {
            Vec3 ray = side.scale(Math.cos(i * 0.7)).add(up.scale(Math.sin(i * 0.7)));
            b.strip(
                    "ray",
                    nose,
                    nose.add(way.scale(1.7)).add(ray.scale(0.6)),
                    0.16 * (1.0 - flash),
                    0.0F,
                    i % 2 == 0 ? 0xFFE8A0 : FIRE,
                    1.0F - flash,
                    0.0F);
        }
        for (int i = 0; i < 2; i++) {
            float own = b.since(i * 2, 10 + i * 3);
            b.hoop(
                    "shock",
                    nose.add(way.scale(0.4 + 1.2 * own)),
                    way,
                    0.3 + 1.1 * Brush.out(own),
                    i == 0 ? EMBER : WHITE,
                    0.85F * (1.0F - own));
        }
        for (int i = 0; i < b.many(16); i++) {
            Vec3 ray = side.scale(Math.cos(i * 2.4)).add(up.scale(Math.sin(i * 2.4)));
            b.dull(
                    "smoke",
                    1 + b.t * 5.0F,
                    nose.add(way.scale(1.6 * Brush.out(b.t) * b.random(i)))
                            .add(ray.scale(0.9 * b.t))
                            .add(0.0, 0.5 * b.t, 0.0),
                    0.22 + 0.30 * b.t,
                    i,
                    0x807872,
                    0.6F * (1.0F - b.t));
        }
        Strokes.dust(b, Vec3.ZERO, 0.3, 1.8, 14, 0.26, DUST, b.since(0, 18), 80);
    }

    private static void siegeBlast(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float flash = b.since(0, 6), gone = b.since(38, 54);
        b.sprite("spark", b.age * 0.6F, Vec3.ZERO, reach * 0.55 * (1.0 - 0.5 * flash), 0.4F, WHITE, 1.0F - flash);
        b.sprite("glow", 0, Vec3.ZERO, 1.2, 0.0F, 0xFFE0A0, 1.0F - flash);
        wave(b, 0.5, reach * 1.2, b.since(0, 11), FIRE, 0.008);
        wave(b, 0.5, reach * 0.9, b.since(3, 15), 0xFFE8B0, 0.010);
        b.ground("scorch", Vec3.ZERO, reach * 0.8, 0, 0x140E0C, 0.9F * (1.0F - gone), false, 0.003);
        b.ground("cracks", Vec3.ZERO, reach * 0.75, 2, FIRE, 0.8F * (1.0F - b.since(4, 36)), true, 0.005);
        for (int i = 0; i < b.many(56); i++) {
            float round = 13.0F + 15.0F * b.random(i), own = b.since(b.random(i + 60) * 3.0F, round);
            if (own <= 0.0F || own >= 1.0F) {
                continue;
            }
            Vec3
                    way =
                            new Vec3(b.random(i + 120) - 0.5, 0.85 * b.random(i + 180) - 0.10, b.random(i + 240) - 0.5)
                                    .normalize(),
                    at =
                            way.scale(reach * 0.8 * Brush.out(own) * b.random(i + 300, 0.4F, 1.0F))
                                    .add(0.0, 1.4 * own * own, 0.0);
            double size = 0.85 * b.random(i + 360, 0.7F, 1.3F);
            if (own < 0.5F) {
                b.sprite(
                        "flame",
                        (b.age * 0.8F + i) % 8.0F,
                        at,
                        size * (0.6 + 0.8 * own),
                        i,
                        own < 0.2F ? 0xFFF0C8 : EMBER,
                        1.0F - own * 1.2F);
            } else {
                b.dull("smoke", own * 7.0F, at, size * (0.7 + 0.5 * own), i, SOOT, 0.8F * (1.0F - own));
            }
        }
        Strokes.blocks(b, reach * 0.35, 12, 0.7, 0.46F, b.age, 20.0F, 400);
        Strokes.blocks(b, reach * 0.7, 18, 0.45, 0.38F, b.age - 2.0F, 16.0F, 450);
        Strokes.shards(b, Vec3.ZERO, 24, 0.22, 0.46, 0.20F, b.age, 40.0F, 500);
        for (int i = 0; i < 6; i++) {
            Vec3 at = b.thrown(
                    new Vec3(0.0, 0.3, 0.0),
                    b.round(i * 1.05, 0.12 + 0.12 * b.random(i + 700), 0.30 + 0.2 * b.random(i + 710)),
                    0.045,
                    b.age);
            b.model(
                    "siege_ball",
                    null,
                    0,
                    at.add(0.0, 0.12, 0.0),
                    b.tumble(i, b.age < 16.0F ? 0.4F : 0.0F),
                    0.36F * (1.0F - gone),
                    WHITE,
                    1.0F,
                    false);
            flames(b, at, 2, 0.12, 0.5, 0.24, 1.0F - gone, 800 + i * 40);
        }
    }

    private static void worldTurns(Brush b, FxEngine.Show s) {
        double reach = s.size();
        Vec3 heart = new Vec3(0.0, 1.0, 0.0);
        float close = Brush.in(b.since(3, 13)), burst = b.since(13, 24), gone = b.since(20, 36);
        double wide = b.age < 13.0F
                ? Mth.lerp(close, reach * Brush.out(b.since(0, 4)), 1.3)
                : Mth.lerp(Brush.out(burst), 1.3, reach);
        for (int i = 0; i < 3; i++) {
            float spin = b.age * (0.10F + 0.05F * i) * (i % 2 == 0 ? 1 : -1);
            Quaternionf turn = new Quaternionf()
                    .rotationY(spin)
                    .rotateX((i == 0 ? 0.0F : i == 1 ? 1.05F : -0.95F) * (1.0F - 0.6F * burst))
                    .rotateY(spin * 2.0F);
            b.model("astral_ring", null, 0, heart, turn, (float) (wide * (1.0 - 0.14 * i)), WHITE, 1.0F - gone, true);
        }
        for (int i = 0; i < b.many(34); i++) {
            double angle = i * 2.4 + b.age * 0.09, far = wide * b.random(i, 0.35F, 1.0F);
            Vec3 at = b.round(angle, far, 1.0 + 1.4 * (b.random(i + 40) - 0.5));
            b.sprite(
                    i % 5 == 0 ? "cross" : "mote",
                    i % 4,
                    at,
                    i % 5 == 0 ? 0.09 : 0.06,
                    0.0F,
                    i % 3 == 0 ? WHITE : i % 3 == 1 ? VIOLET : 0x88A8FF,
                    1.0F - gone);
            if (b.age > 3.0F && b.age < 13.0F) {
                b.strip("streak", b.round(angle - 0.18, far + 0.8, at.y), at, 0.03, 0.0F, VIOLET, 0.0F, 0.6F);
            }
        }
        b.ground(
                "shade",
                Vec3.ZERO,
                reach,
                0,
                0x0C0620,
                0.65F * Brush.out(b.since(0, 5)) * (1.0F - b.since(13, 20)),
                false,
                0.004);
        if (burst > 0.0F) {
            Strokes.star(b, heart, 1.8, 0xE8D0FF, b.since(13, 20));
            wave(b, 0.5, reach * 1.1, b.since(13, 23), VIOLET, 0.008);
            wave(b, 0.5, reach * 0.8, b.since(15, 26), WHITE, 0.010);
            b.sprite(
                    "ring",
                    0,
                    heart,
                    reach * 0.7 * Brush.out(b.since(13, 21)),
                    0.0F,
                    0xD8B0FF,
                    0.7F * (1.0F - b.since(13, 21)));
        }
    }

    private static void verdictOpens(Brush b, FxEngine.Show s) {
        Vec3 way = flat(b, s);
        double high = tall(s);
        for (int i = 0; i < 10; i++) {
            float own = b.since(i * 1.6F, 12.0F + i * 1.6F);
            if (own > 0.0F && own < 1.0F) {
                double angle = i * 0.628 + 0.4;
                Vec3 at = b.round(angle, 1.2, high * (0.45 + 0.35 * Mth.sin(i * 1.9F)) + 0.4 * own);
                b.model(
                        "glyph",
                        "fly",
                        b.age * 0.6F,
                        at,
                        Brush.along(b.round(angle, 1.0, 0.0)),
                        0.75F * Brush.out(Math.min(1.0F, own * 3.0F)),
                        0x90F0FF,
                        1.0F - own,
                        true);
            }
        }
        for (int i = 0; i < b.many(14); i++) {
            float own = b.since(i, 14 + i);
            Vec3 at = way.scale(0.7).add(b.round(i * 2.4, 0.5 * own, 1.2 + 1.1 * own));
            b.dull("drop", i % 4, at, 0.09, 0.0F, INK, own <= 0.0F ? 0.0F : 1.0F - own);
        }
        b.level(
                "ring",
                new Vec3(0.0, 0.06, 0.0),
                1.3 * Brush.out(b.since(0, 6)),
                b.age * 0.06F,
                RUNE,
                0.8F * (1.0F - b.since(18, 30)));
    }

    private static void verdictSeal(Brush b, FxEngine.Show s) {
        double reach = s.size(), high = tall(s);
        float written = b.since(0, 14), shut = Brush.in(b.since(13, 17)), gone = b.since(24, 36);
        double at = high + 1.1 - (high + 1.0) * shut;
        Vec3 middle = new Vec3(0.0, at, 0.0);
        for (int ring = 0; ring < 2; ring++) {
            int count = ring == 0 ? 6 : 12;
            double far = reach * (ring == 0 ? 0.42 : 0.86) * (1.0 - 0.15 * shut);
            for (int i = 0; i < count; i++) {
                float own = Mth.clamp((written * count - i) * 1.2F, 0.0F, 1.0F);
                if (own > 0.0F) {
                    double angle = i * 6.283 / count + b.age * (ring == 0 ? -0.05 : 0.035);
                    b.model(
                            "glyph",
                            "fly",
                            i * 3.0F,
                            middle.add(b.round(angle, far, 0.0)),
                            new Quaternionf().rotationX(-Mth.HALF_PI).rotateZ((float) angle),
                            (ring == 0 ? 1.0F : 0.8F) * own,
                            i % 3 == 0 ? WHITE : 0x90F0FF,
                            1.0F - gone,
                            true);
                }
            }
        }
        b.level("ring", middle, reach * Brush.out(written), b.age * 0.035F, RUNE, 0.9F * (1.0F - gone));
        b.level("thinring", middle, reach * 0.62 * Brush.out(written), -b.age * 0.05F, WHITE, 0.8F * (1.0F - gone));
        float hit = b.age - 16.0F;
        if (hit > 0.0F) {
            b.ground("shade", Vec3.ZERO, reach * 1.1, 0, INK, 0.9F * (1.0F - gone), false, 0.004);
            wave(b, 0.3, reach * 1.2, b.since(16, 26), RUNE, 0.008);
            for (int i = 0; i < b.many(26); i++) {
                Vec3 drop = b.thrown(
                        new Vec3(0.0, 0.2, 0.0),
                        b.round(i * 2.4, b.random(i, 0.04F, 0.16F), b.random(i + 30, 0.16F, 0.42F)),
                        0.05,
                        hit);
                b.cube(
                        drop.add(0.0, 0.03, 0.0),
                        0.06 * b.random(i + 60, 0.6F, 1.4F) * (1.0 - gone),
                        b.tumble(i, 0.2F),
                        i % 5 == 0 ? RUNE : INK,
                        1.0F,
                        i % 5 == 0);
            }
            Strokes.star(b, new Vec3(0.0, 0.7, 0.0), 1.3, RUNE, b.since(16, 22));
        }
    }

    private static void kingRises(Brush b, FxEngine.Show s) {
        Vec3 way = flat(b, s);
        double high = tall(s);
        boolean own = WeaponFx.ownEyes(s);
        float up = Brush.out(b.since(0, 9)), gone = b.since(26, 36);
        if (!own) {
            Vec3 at = way.scale(-0.9).add(0.0, high * 0.55 + 0.9 * up, 0.0);
            b.model(
                    "king_ghost",
                    "asks",
                    Math.min(35.9F, b.age),
                    at,
                    Brush.along(way),
                    1.37F * (0.6F + 0.4F * up),
                    WHITE,
                    0.85F * up * (1.0F - gone),
                    true);
        }
        b.ground("shade", Vec3.ZERO, 2.4 * up, 0, 0x04140C, 0.7F * (1.0F - gone), false, 0.004);
        for (int i = 0; i < b.many(20); i++) {
            float t = b.since(b.random(i) * 12.0F, 14.0F + b.random(i) * 18.0F);
            if (t > 0.0F && t < 1.0F) {
                b.sprite(
                        "wisp",
                        (b.age * 0.7F + i) % 8.0F,
                        b.round(i * 2.4 + t, own ? 1.6 : 0.9, 0.2 + 2.6 * t),
                        0.20,
                        0.0F,
                        i % 3 == 0 ? WHITE : GRAVE,
                        0.8F * Mth.sin(t * Mth.PI));
            }
        }
        b.level("ring", new Vec3(0.0, 0.08, 0.0), 1.7 * up, b.age * 0.05F, GRAVE, 0.8F * (1.0F - gone));
    }

    private static void tribute(Brush b, FxEngine.Show s) {
        double high = tall(s);
        Vec3 from = new Vec3(0.0, high * 0.7, 0.0),
                to = s.to().add(0.0, 2.1, 0.0),
                mid = from.lerp(to, 0.5).add(0.0, 1.0, 0.0);
        for (int i = 0; i < 10; i++) {
            float t = Brush.ease(b.since(i * 1.1F, 13.0F + i * 1.1F));
            if (t > 0.0F && t < 1.0F) {
                Vec3 at = bend(from.add(b.round(i * 0.63, 0.35, 0.3 * (b.random(i) - 0.5))), mid, to, t);
                b.model(
                        "trick_coin",
                        null,
                        0,
                        at,
                        new Quaternionf().rotationY(b.age * 0.5F + i),
                        0.26F,
                        0x90FFB8,
                        1.0F,
                        true);
                b.sprite("mote", i % 4, at, 0.09, 0.0F, GRAVE, 0.7F);
            }
        }
        float drawn = Brush.ease(b.since(2, 22));
        b.model(
                "curse_skull",
                "scream",
                b.age,
                bend(from.add(0.0, 0.4, 0.0), mid, to, drawn),
                Brush.along(from.subtract(to).normalize()),
                0.75F * (1.0F - 0.5F * drawn),
                0xB8FFD0,
                0.9F * (1.0F - b.since(18, 24)),
                true);
        Strokes.star(b, from, 0.8, GRAVE, b.since(0, 6));
        b.level(
                "ring",
                new Vec3(0.0, 0.1, 0.0),
                0.9 * Brush.out(b.since(0, 8)),
                0.0F,
                GRAVE,
                0.8F * (1.0F - b.since(6, 18)));
    }

    private static void dawnRises(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float up = Brush.ease(b.since(0, 18)), gone = b.since(44, 60), open = Brush.out(b.since(0, 12));
        b.rose("hallow", Vec3.ZERO, reach, open, DAWN, 0.9F * (1.0F - gone), 0.006);
        Vec3 sun = new Vec3(0.0, -0.6 + 4.2 * up, 0.0);
        float shines = Math.min(1.0F, b.age / 6.0F) * (1.0F - gone);
        b.sprite("glow", 0, sun, 1.2, 0.0F, DAWN, 0.9F * shines);
        b.model(
                "dawn_star",
                "fly",
                b.age * 0.6F,
                sun,
                Brush.along(b.eye.subtract(sun).normalize()),
                3.4F * (0.5F + 0.5F * up),
                WHITE,
                shines,
                true);
        Vec3 sight = b.eye.subtract(sun).normalize(),
                side =
                        Math.abs(sight.y) > 0.95
                                ? new Vec3(1.0, 0.0, 0.0)
                                : sight.cross(new Vec3(0.0, 1.0, 0.0)).normalize(),
                over = side.cross(sight);
        for (int i = 0; i < 16; i++) {
            double angle = i * 0.3927 + b.age * 0.012;
            Vec3 ray = side.scale(Math.cos(angle)).add(over.scale(Math.sin(angle)));
            double far = (i % 2 == 0 ? 2.6 : 1.7) * up * (1.0 + 0.08 * Mth.sin(b.age * 0.3F + i));
            b.strip(
                    "ray",
                    sun.add(ray.scale(0.6)),
                    sun.add(ray.scale(0.6 + far)),
                    0.13,
                    0.0F,
                    i % 2 == 0 ? SUN : DAWN,
                    0.8F * shines,
                    0.0F);
        }
        for (int i = 0; i < 12; i++) {
            double angle = i * 0.5236 + 0.2;
            Vec3 at = b.round(angle, reach * (0.45 + 0.4 * (i % 2)), 0.0);
            float t = b.since(8 + i, 30 + i);
            b.strip(
                    "ray",
                    foot(b, at),
                    foot(b, at).add(0.0, 4.5, 0.0),
                    0.22 * Mth.sin(t * Mth.PI),
                    0.0F,
                    i % 3 == 0 ? 0xFFD8D8 : SUN,
                    0.75F * (1.0F - gone),
                    0.0F);
        }
        rising(b, reach, 40, 2.6, DAWN, 100);
        wave(b, 0.5, reach, b.since(2, 18), SUN, 0.010);
    }

    private static void gateStands(Brush b, FxEngine.Show s) {
        double reach = s.size(), stands = Math.min(2.6, reach * 0.5);
        float gone = b.since(30, 44);
        for (int i = 0; i < 6; i++) {
            float comes = b.age - i % 3 * 0.8F,
                    up =
                            comes <= 0.0F
                                    ? 0.0F
                                    : comes < 4.0F
                                            ? 1.1F * Brush.out(comes / 4.0F)
                                            : 1.0F + 0.1F * (1.0F - Brush.ease(Math.min(1.0F, (comes - 4.0F) / 3.0F)));
            up -= 1.15F * Brush.in(gone);
            double angle = i * 1.0472;
            Vec3 at = b.round(angle, stands, 0.0), out = b.round(angle, 1.0, 0.0);
            float size = WeaponFx.ownEyes(s) ? 0.42F : 1.0F;
            if (up > 0.02F) {
                b.model(
                        "last_gate",
                        null,
                        0,
                        foot(b, at).add(0.0, -2.5 * size * (1.0F - Math.min(1.0F, up)), 0.0),
                        Brush.along(out),
                        size * 1.06F,
                        WHITE,
                        1.0F,
                        false);
            }
            if (comes > 0.0F) {
                Strokes.dust(b, at, 0.2, 1.2, 5, 0.26, DUST, Mth.clamp(comes / 16.0F, 0.0F, 1.0F), 40 + i * 9);
            }
        }
        wave(b, stands, reach * 1.1, b.since(2, 13), WALL, 0.008);
        wave(b, stands * 0.6, reach * 0.8, b.since(5, 17), WHITE, 0.010);
        for (int i = 0; i < b.many(18); i++) {
            Vec3 way = b.round(i * 0.349, 1.0, 0.0);
            float t = b.since(1, 9);
            double far = Mth.lerp(Brush.out(t), stands, reach);
            b.strip(
                    "ray",
                    way.scale(far - 0.8).add(0.0, 1.0, 0.0),
                    way.scale(far).add(0.0, 1.0, 0.0),
                    0.10,
                    0.0F,
                    i % 2 == 0 ? WALL : WHITE,
                    0.0F,
                    0.9F * (1.0F - t));
        }
        Strokes.star(b, b.ahead.scale(0.7).add(0.0, 1.2, 0.0), 1.1, WALL, b.since(0, 6));
    }

    private static void crownFalls(Brush b, FxEngine.Show s) {
        double reach = s.size(), high = s.on() == null ? 1.4 : tall(s), hangs = high + 3.4;
        float size = (float) Math.max(1.5, reach * 0.62),
                form = Brush.out(b.since(0, 7)),
                fall = Brush.in(b.since(8, 13)),
                gone = b.since(32, 46),
                hit = b.age - 13.0F;
        Vec3 at = new Vec3(0.0, Mth.lerp(fall, hangs, 0.02), 0.0);
        b.model(
                "royal_crown",
                null,
                0,
                at,
                new Quaternionf().rotationY(b.age * (hit > 0.0F ? 0.0F : 0.06F) + (hit > 0.0F ? 0.78F : 0.0F)),
                size * (0.3F + 0.7F * form),
                WHITE,
                form * (1.0F - gone),
                false);
        for (int i = 0; i < 14; i++) {
            if (form < 1.0F) {
                Vec3 from = b.round(
                        i * 0.449, size * 0.75 * (1.0 + 2.2 * (1.0 - form)), 1.8 * (1.0 - form) * (b.random(i) - 0.3));
                b.cube(
                        at.add(from).add(0.0, 0.3, 0.0),
                        0.08,
                        b.tumble(i, 0.5F),
                        i % 3 == 0 ? 0xF04058 : GOLD,
                        1.0F,
                        true);
            }
        }
        b.ground("thinring", Vec3.ZERO, reach * form, 0, GOLD, 0.9F * (1.0F - b.since(13, 20)), true, 0.006);
        if (hit < 0.0F) {
            b.strip("ray", at.add(0.0, 0.4, 0.0), at.add(0.0, 5.0, 0.0), 0.5 * form, 0.0F, SUN, 0.6F, 0.0F);
            return;
        }
        float flash = Mth.clamp(hit / 7.0F, 0.0F, 1.0F);
        Strokes.star(b, new Vec3(0.0, 0.6, 0.0), 1.7, SUN, flash);
        wave(b, 0.6, reach * 1.2, b.since(13, 24), GOLD, 0.008);
        wave(b, 0.4, reach * 0.9, b.since(16, 28), 0xFF6070, 0.010);
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * 0.95 * Brush.out(b.since(13, 18)),
                1,
                0x1C1008,
                0.95F * (1.0F - gone),
                false,
                0.003);
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * 0.9 * Brush.out(b.since(13, 18)),
                1,
                GOLD,
                0.85F * (1.0F - b.since(15, 34)),
                true,
                0.005);
        Strokes.blocks(b, reach * 0.75, 16, 0.42, 0.34F, hit, 14.0F, 60);
        Strokes.shards(b, new Vec3(0.0, 0.1, 0.0), 12, 0.15, 0.34, 0.15F, hit, 26.0F, 100);
        for (int i = 0; i < b.many(18); i++) {
            Vec3 piece = b.thrown(
                    b.round(i * 0.349, size * 0.72, 0.4),
                    b.round(i * 0.349, 0.05 + 0.12 * b.random(i + 40), 0.2 + 0.2 * b.random(i + 60)),
                    0.05,
                    hit);
            b.box(
                    piece.add(0.0, 0.03, 0.0),
                    0.05,
                    0.018,
                    0.035,
                    b.tumble(i, 0.4F),
                    i % 4 == 0 ? 0xF04058 : GOLD,
                    1.0F - gone,
                    true);
        }
        Strokes.dust(b, Vec3.ZERO, 0.6, reach, 18, 0.32, DUST, b.since(13, 32), 160);
    }
}
