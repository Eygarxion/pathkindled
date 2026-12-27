package com.pathkindled.client.fx;

import com.pathkindled.client.weapon.WeaponMoments;
import com.pathkindled.kit.Fx;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class ArcherFx {
    private static final int WHITE = 0xFFFFFF, PALE = 0xDCE8F4, LEAF = 0xA8E070, WIND = 0xC8F8EC, DUST = 0xB8A888;

    private ArcherFx() {}

    static void scenes() {
        FxEngine.scene(Fx.PIERCING_SHOT, ArcherFx::piercingShot);
        FxEngine.scene(Fx.PIERCING_HIT, ArcherFx::piercingHit);
        FxEngine.begin(Fx.HOLD_BREATH, what -> WeaponMoments.breathe(what.entity(), what.ticks()));
        FxEngine.scene(Fx.HOLD_BREATH, ArcherFx::holdBreath);
        FxEngine.begin(Fx.BREATH_SPENT, what -> {
            WeaponMoments.breathe(what.entity(), 6);
            FxEngine.end(Fx.HOLD_BREATH, what.entity());
        });
        FxEngine.scene(Fx.BREATH_SPENT, (b, s) -> vapor(b, s, 5, 1.7F));
        FxEngine.scene(Fx.DEADEYE_AIM, ArcherFx::deadeyeAim);
        FxEngine.begin(Fx.DEADEYE_HIT, what -> FxEngine.end(Fx.DEADEYE_AIM, what.entity()));
        FxEngine.scene(Fx.DEADEYE_HIT, ArcherFx::deadeyeHit);
        FxEngine.scene(Fx.TRAP_SET, (b, s) -> {
            float gone = b.since(s.what().ticks() - 8, s.what().ticks());
            b.ground(
                    "snare",
                    Vec3.ZERO,
                    1.5 * Brush.out(b.since(2, 9)),
                    0,
                    WHITE,
                    (0.75F + 0.15F * Mth.sin(b.age * 0.15F)) * (1.0F - gone),
                    true,
                    b.age * 0.004);
            b.model(
                    "jaw_trap",
                    "set",
                    b.age,
                    Vec3.ZERO.add(0.0, 0.03 + b.floor(Vec3.ZERO), 0.0),
                    b.facing(),
                    1.25F,
                    WHITE,
                    1.0F - gone,
                    false);
        });
        FxEngine.begin(Fx.TRAP_SNAP, what -> FxEngine.end(Fx.TRAP_SET, what.at()));
        FxEngine.scene(Fx.TRAP_SNAP, ArcherFx::trapSnap);
        FxEngine.begin(Fx.HUNTERS_MARK, what -> FxEngine.end(Fx.HUNTERS_MARK, what.entity()));
        FxEngine.scene(Fx.HUNTERS_MARK, ArcherFx::huntersMark);
        FxEngine.scene(Fx.ARROW_RAIN_SHOT, ArcherFx::rainShot);
        FxEngine.scene(Fx.ARROW_RAIN, ArcherFx::arrowRain);
        FxEngine.scene(Fx.GALE_ARROWS, ArcherFx::galeArrows);
        FxEngine.scene(Fx.WINDSTEP, ArcherFx::windstep);
        FxEngine.scene(Fx.TEMPEST, ArcherFx::tempest);
    }

    private static void piercingShot(Brush b, FxEngine.Show s) {
        Vec3 way = s.to().normalize();
        for (int ring = 0; ring < 3; ring++) {
            float own = b.since(ring * 1.2F, ring * 1.2F + 6.0F);
            if (own > 0.0F && own < 1.0F) {
                b.hoop(
                        "thinring",
                        way.scale(0.3 + ring * 0.75),
                        way,
                        (0.16 + 0.42 * Brush.out(own)) * (1.0 - ring * 0.18),
                        WHITE,
                        (1.0F - own) * 0.9F);
            }
        }
        b.rod(way.scale(0.2), way.scale(1.0 + 7.0 * Brush.out(b.since(0, 4))), 0.022 * (1.0 - b.t), WHITE, 1.0F - b.t);
    }

    private static void piercingHit(Brush b, FxEngine.Show s) {
        Vec3 way = s.to().normalize();
        b.sprite("spark", b.t * 4.0F, Vec3.ZERO, 0.42 * (1.0 - b.t * 0.5), 0.6F, WHITE, 1.0F);
        b.hoop("thinring", way.scale(0.1 + b.t * 0.5), way, 0.1 + 0.4 * Brush.out(b.t), PALE, 1.0F - b.t);
        for (int i = 0; i < b.many(7); i++) {
            Vec3 off = way.scale(0.12 + 0.2 * b.random(i))
                    .add(
                            (b.random(i + 20) - 0.5) * 0.22,
                            (b.random(i + 40) - 0.3) * 0.2,
                            (b.random(i + 60) - 0.5) * 0.22);
            b.strip(
                    "streak",
                    off.scale(b.age * 0.8),
                    off.scale(b.age * 0.8 + 1.4),
                    0.025,
                    0.0F,
                    WHITE,
                    0.2F,
                    1.0F - b.t);
        }
    }

    private static void holdBreath(Brush b, FxEngine.Show s) {
        vapor(b, s, 3, 1.0F);
    }

    private static void vapor(Brush b, FxEngine.Show s, int count, float strength) {
        if (s.on() == null) {
            return;
        }
        Vec3 mouth = new Vec3(0.0, s.on().getEyeHeight() - 0.12, 0.0), look = s.on().getViewVector(s.partial());
        for (int i = 0; i < count; i++) {
            float own = b.since(i * 2.0F, i * 2.0F + 16.0F);
            if (own > 0.0F && own < 1.0F) {
                b.dull(
                        "dust",
                        own * 6.0F,
                        mouth.add(look.scale(0.35 + 0.5 * Brush.out(own) * strength))
                                .add(0.0, own * 0.22, 0.0),
                        0.05 + 0.13 * own * strength,
                        i,
                        0xF0F6FA,
                        0.55F * (1.0F - own));
            }
        }
    }

    private static void deadeyeAim(Brush b, FxEngine.Show s) {
        if (s.on() == null) {
            return;
        }
        float closed = Brush.ease(b.since(0, 34)), last = b.since(34, 40);
        double beat = 1.0 + 0.06 * Mth.sin(b.age * (0.3F + closed * 0.5F));
        Vec3 head = new Vec3(0.0, s.on().getBbHeight() + 0.62, 0.0);
        b.sprite(
                "reticle",
                0,
                head,
                Mth.lerp(closed, 1.25, 0.42) * beat,
                (1.0F - closed) * 1.57F,
                WHITE,
                Math.min(1.0F, b.age / 5.0F) * (1.0F - b.since(41, 45)));
        if (last > 0.0F) {
            b.sprite("glow", 0, head, 0.5 * last, 0.0F, 0x9CF080, 0.6F * last * (1.0F - b.since(41, 45)));
        }
    }

    private static void deadeyeHit(Brush b, FxEngine.Show s) {
        Ultimates.falconStrikes(b, s);
        float t = b.since(0, 14);
        if (t >= 1.0F) {
            return;
        }
        double high = s.on() == null ? 0.0 : s.on().getBbHeight() * 0.6;
        Vec3 heart = new Vec3(0.0, high, 0.0);
        for (int corner = 0; corner < 4; corner++) {
            double angle = corner * Math.PI / 2.0 + 0.8, far = 0.25 + 1.1 * Brush.out(t);
            Vec3 at = heart.add(b.right.scale(Math.cos(angle) * far)).add(0.0, Math.sin(angle) * far, 0.0);
            b.sprite("splinter", corner, at, 0.16 * (1.0 - t * 0.6), corner + t * 3.0F, 0x9CF080, 1.0F - t);
        }
        b.sprite("spark", t * 4.0F, heart, 0.9 * (1.0 - t * 0.4), 0.0F, 0xE8FFD8, 1.0F - t * 0.6F);
        b.sprite("spark", t * 4.0F, heart, 0.6 * (1.0 - t * 0.4), 0.785F, 0x9CF080, 1.0F - t);
    }

    private static void trapSnap(Brush b, FxEngine.Show s) {
        float gone = b.since(s.what().ticks() - 8, s.what().ticks());
        Vec3 ground = Vec3.ZERO.add(0.0, 0.03 + b.floor(Vec3.ZERO), 0.0);
        b.model(
                "jaw_trap",
                "snap",
                b.age,
                ground,
                b.facing(),
                1.25F + 0.1F * Mth.sin(Math.min(1.0F, b.age / 5.0F) * Mth.PI),
                WHITE,
                1.0F - gone,
                false);
        float burst = b.since(1.5F, 12.0F);
        if (burst > 0.0F && burst < 1.0F) {
            b.ground("shock", Vec3.ZERO, s.size() * Brush.out(burst), 1, DUST, 0.7F * (1.0F - burst), false, 0.0);
            for (int i = 0; i < b.many(12); i++) {
                double angle = i * 0.524 + b.random(i);
                Vec3 at = b.thrown(
                        b.round(angle, 0.35, 0.3),
                        b.round(angle, 0.07 + 0.09 * b.random(i + 20), 0.14 + 0.1 * b.random(i + 30)),
                        0.035,
                        b.age - 1.5F);
                b.dull("dust", burst * 6.0F, at, 0.1 + 0.12 * burst, i, DUST, 1.0F - burst);
            }
            for (int i = 0; i < 6; i++) {
                Vec3 off = b.round(i * 1.047 + 0.3, 0.16 + 0.1 * b.random(i + 50), 0.1 + 0.08 * b.random(i + 60));
                b.strip(
                        "streak",
                        off.scale(1.5 + burst * 5.0).add(0.0, 0.5, 0.0),
                        off.scale(2.6 + burst * 6.0).add(0.0, 0.5, 0.0),
                        0.03,
                        0.0F,
                        0xFFE8B0,
                        0.0F,
                        1.0F - burst);
            }
        }
    }

    private static void huntersMark(Brush b, FxEngine.Show s) {
        if (s.on() == null) {
            return;
        }
        float come = Brush.out(b.since(0, 7)),
                go = b.since(s.what().ticks() - 10, s.what().ticks());
        Vec3 head = new Vec3(0.0, s.on().getBbHeight() + 0.55 + 0.05 * Mth.sin(b.age * 0.12F), 0.0);
        b.sprite(
                "quarry",
                0,
                head,
                (1.25 - 0.87 * come) * (1.0 + 0.05 * Mth.sin(b.age * 0.2F)),
                (1.0F - come) * 2.4F,
                WHITE,
                come * (1.0F - go));
        for (int i = 0; i < 4; i++) {
            float own = b.since(5 + i, 20 + i);
            if (own > 0.0F && own < 1.0F) {
                double angle = i * 1.57 + own * 2.0;
                b.sprite(
                        "leaf",
                        b.age * 0.4F + i,
                        head.add(b.round(angle, 0.3 + own * 0.4, -own * 0.7)),
                        0.12,
                        own * 3.0F,
                        WHITE,
                        1.0F - own);
            }
        }
    }

    private static void rainShot(Brush b, FxEngine.Show s) {
        Vec3 way = s.to().normalize();
        for (int i = 0; i < 7; i++) {
            Vec3 off = way.add((b.random(i) - 0.5) * 0.3, 0.0, (b.random(i + 9) - 0.5) * 0.3)
                    .normalize();
            double far = 0.6 + b.age * (1.9 + 0.5 * b.random(i + 18));
            b.model("war_arrow", null, 0, off.scale(far), Brush.along(off), 1.0F, WHITE, 1.0F - b.since(8, 14), false);
            b.strip(
                    "ray",
                    off.scale(Math.max(0.4, far - 2.2)),
                    off.scale(far - 0.4),
                    0.03,
                    0.0F,
                    LEAF,
                    0.0F,
                    0.6F * (1.0F - b.t));
        }
    }

    private static void arrowRain(Brush b, FxEngine.Show s) {
        int life = s.what().ticks(), many = b.many(s.size() * 24.0);
        float high = 20.0F, speed = 3.0F, fall = high / speed, stay = 22.0F, round = fall + stay + 6.0F;
        b.ground("thinring", Vec3.ZERO, s.size(), 0, LEAF, 0.35F * b.shown(0.0F, 1.0F, 0.06F), true, 0.0);
        Ultimates.rainOpensAndEnds(b, s);
        for (int i = 0; i < many; i++) {
            float own = b.age - i * round / many;
            int turn = Mth.floor(own / round);
            own -= turn * round;
            if (turn < 0 || b.age - own + fall > life - 4) {
                continue;
            }
            int which = i * 31 + turn * 977;
            double angle = b.random(which) * 6.283, reach = s.size() * Math.sqrt(b.random(which + 1)) * 0.97;
            Vec3 foot = new Vec3(Math.cos(angle) * reach, 0.0, Math.sin(angle) * reach),
                    way =
                            new Vec3((b.random(which + 2) - 0.5) * 0.22, -1.0, (b.random(which + 3) - 0.5) * 0.22)
                                    .normalize();
            foot = foot.add(0.0, b.floor(foot), 0.0);
            float left = Math.max(0.0F, fall - own) * speed;
            float gone = b.since(b.age - own + fall + stay, b.age - own + round);
            Vec3 at = foot.subtract(way.scale(left + 0.36));
            b.model("war_arrow", null, 0, at, Brush.along(way), 1.2F, WHITE, 1.0F - gone, false);
            if (left > 0.0F) {
                b.strip("ray", at.subtract(way.scale(5.5)), at, 0.055, 0.0F, 0xF8FCF0, 0.0F, 0.9F);
            } else {
                float hit = Mth.clamp((own - fall) / 7.0F, 0.0F, 1.0F);
                if (hit < 1.0F) {
                    b.dull(
                            "dust",
                            hit * 6.0F,
                            foot.add(0.0, 0.1 + hit * 0.15, 0.0),
                            0.16 + 0.2 * hit,
                            which,
                            DUST,
                            0.9F * (1.0F - hit));
                }
            }
        }
    }

    private static void galeArrows(Brush b, FxEngine.Show s) {
        Vec3 way = s.to().normalize(), side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize(), up = side.cross(way);
        for (int curl = 0; curl < 3; curl++) {
            int parts = 12;
            Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
            float[] alphas = new float[parts + 1];
            for (int i = 0; i <= parts; i++) {
                float along = i / (float) parts;
                double angle = curl * 2.094 + along * 4.2 + b.age * 0.45,
                        wide = (0.12 + 0.75 * along) * (0.4 + 0.9 * Brush.out(b.t)),
                        far = 0.1 + along * (0.5 + 1.6 * Brush.out(b.t));
                Vec3 spoke = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
                inner[i] = way.scale(far).add(spoke.scale(wide));
                outer[i] = way.scale(far + 0.05).add(spoke.scale(wide + 0.10 + 0.12 * along));
                alphas[i] = Mth.sin(along * Mth.PI) * (1.0F - b.t);
            }
            b.band("wind", inner, outer, alphas, 0xFFFFFF, 1.0F, b.age * 0.06F);
        }
        for (int i = 0; i < b.many(5); i++) {
            b.sprite(
                    "feather",
                    i,
                    way.scale(0.5 + b.age * 0.14)
                            .add(side.scale((b.random(i) - 0.5) * (0.6 + b.t)))
                            .add(up.scale((b.random(i + 9) - 0.5) * (0.6 + b.t))),
                    0.11,
                    b.age * 0.3F + i,
                    WIND,
                    1.0F - b.t);
        }
    }

    private static void windstep(Brush b, FxEngine.Show s) {
        Vec3 way = s.to();
        double length = way.length();
        if (length < 0.2) {
            return;
        }
        Vec3 along = way.normalize(),
                side = along.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        b.ground(
                "ring",
                Vec3.ZERO,
                0.4 + 1.5 * Brush.out(b.since(0, 8)),
                0,
                WIND,
                0.8F * (1.0F - b.since(0, 9)),
                true,
                0.0);
        for (int lane = 0; lane < 2; lane++) {
            int parts = 18;
            Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
            float[] alphas = new float[parts + 1];
            for (int i = 0; i <= parts; i++) {
                float share = i / (float) parts;
                double sway = Math.sin(share * 9.0 + lane * 3.1 + b.age * 0.15) * 0.22;
                Vec3 at = way.scale(share)
                        .add(side.scale((lane == 0 ? -0.32 : 0.32) + sway))
                        .add(0.0, 0.55 + lane * 0.55 + sway * 0.6, 0.0);
                inner[i] = at;
                outer[i] = at.add(0.0, 0.30 * (1.0 - b.t * 0.6), 0.0);
                float torn = Mth.sin(share * 23.0F + lane * 2.0F) * 0.5F + 0.5F;
                alphas[i] = Mth.clamp(
                                (1.0F - b.t) * 1.3F - Math.max(0.0F, b.t * 1.5F - share) * 0.9F - torn * b.t,
                                0.0F,
                                1.0F)
                        * Math.min(1.0F, share * 5.0F);
            }
            b.band("wind", inner, outer, alphas, 0xFFFFFF, 3.0F, -b.age * 0.05F);
        }
        for (int i = 0; i < b.many(10); i++) {
            float share = b.random(i);
            Vec3 at = way.scale(share)
                    .add(side.scale((b.random(i + 20) - 0.5) * 1.1 + Mth.sin(b.age * 0.3F + i) * 0.15))
                    .add(0.0, 1.3 * (1.0 - b.t) * b.random(i + 40) + 0.1, 0.0)
                    .add(along.scale(b.age * 0.03));
            b.sprite("leaf", b.age * 0.35F + i, at, 0.10, i + b.age * 0.1F, WIND, 1.0F - b.t * b.t);
        }
    }

    private static void tempest(Brush b, FxEngine.Show s) {
        float along = Math.min(1.0F, b.age / 10.0F), whole = b.age + s.amount() * 10.0F;
        float shown = Math.min(s.amount() == 0 ? Math.min(1.0F, b.age / 6.0F) : 1.0F, 1.0F);
        Vec3 middle = s.to().scale(along);
        double size = s.size();
        if (shown <= 0.0F) {
            return;
        }
        Ultimates.tempestStands(b, middle, size, whole, shown);
        for (int i = 0; i < 18; i++) {
            float up = Mth.frac(i / 18.0F + whole * 0.022F);
            double angle = i * 2.4 + whole * 0.42, wide = size * (0.30 + 0.62 * up);
            Vec3 at = middle.add(Math.cos(angle) * wide, 0.25 + up * 3.7, Math.sin(angle) * wide),
                    way = new Vec3(-Math.sin(angle), 0.32, Math.cos(angle));
            b.model(
                    "gale_arrow",
                    null,
                    0,
                    at,
                    Brush.along(way),
                    1.15F,
                    WHITE,
                    shown * Math.min(1.0F, Math.min(up * 6.0F, (1.0F - up) * 6.0F)),
                    true);
        }
        for (int ring = 0; ring < 4; ring++) {
            int parts = 14;
            Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
            float[] alphas = new float[parts + 1];
            for (int i = 0; i <= parts; i++) {
                float share = i / (float) parts;
                double angle = ring * 1.9 + share * 3.6 + whole * (0.34 - ring * 0.03),
                        up = 0.15 + ring * 0.95 + share * 0.7,
                        wide = size * (0.28 + 0.16 * up);
                inner[i] = middle.add(Math.cos(angle) * wide, up, Math.sin(angle) * wide);
                outer[i] = middle.add(Math.cos(angle) * wide * 1.10, up + 0.34, Math.sin(angle) * wide * 1.10);
                alphas[i] = Mth.sin(share * Mth.PI) * 0.75F * shown;
            }
            b.band("wind", inner, outer, alphas, 0xFFFFFF, 2.0F, whole * 0.03F);
        }
        for (int i = 0; i < b.many(9); i++) {
            float up = Mth.frac(b.random(i) + whole * 0.03F);
            double angle = i * 1.3 - whole * -0.5, wide = size * (0.35 + 0.7 * up);
            b.dull(
                    "dust",
                    up * 5.0F,
                    middle.add(Math.cos(angle) * wide, 0.1 + up * 1.4, Math.sin(angle) * wide),
                    0.18,
                    i,
                    0xCFE0D4,
                    0.5F * (1.0F - up) * shown);
        }
    }
}
