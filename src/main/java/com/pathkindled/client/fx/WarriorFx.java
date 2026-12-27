package com.pathkindled.client.fx;

import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.combat.VfxRenderer;
import com.pathkindled.client.motion.MotionPlayer;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.Vfx;
import com.pathkindled.network.VfxPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class WarriorFx {
    private static final int WHITE = 0xFFFFFF,
            AIR = 0xE4ECF4,
            STEEL = 0xB8D0F0,
            AZURE = 0x68B4FF,
            GOLD = 0xFFD070,
            DUST = 0xB4A890,
            RED = 0xFF6A50;
    private static final double[][] LINES = {
        {-1.0, -0.9}, {1.0, 0.7}, {-1.0, -0.08}, {0.0, 0.0}, {1.0, -0.85}, {-0.9, 0.9}, {1.0, 0.05}
    };

    private WarriorFx() {}

    static void scenes() {
        FxEngine.scene(Fx.SHOULDER_BASH, WarriorFx::shoulderBash);
        FxEngine.scene(Fx.SHOULDER_HIT, (b, s) -> {
            Vec3 at = new Vec3(0.0, s.on() == null ? 1.0 : s.on().getBbHeight() * 0.62, 0.0).add(b.ahead.scale(-0.35));
            Strokes.star(b, at, 0.75, STEEL, b.t);
            Strokes.sparks(b, at, b.ahead, 9, 1.5, 1.6, AIR, b.t, 0);
        });
        FxEngine.scene(Fx.IRON_STANCE, WarriorFx::ironStance);
        FxEngine.scene(Fx.LUNGE, WarriorFx::lunge);
        FxEngine.scene(Fx.LUNGE_HIT, (b, s) -> {
            Vec3 heart = heart(s, 0.62);
            Strokes.cut(b, heart, b.right.add(0.0, 0.16, 0.0), 1.7, 0.10, AZURE, b.since(0, 9));
            Strokes.sparks(
                    b, heart, b.right.scale(0.9).add(b.ahead.scale(0.3)), 9, 1.6, 0.9, 0xA8D8FF, b.since(0, 8), 0);
        });
        FxEngine.scene(Fx.RIPOSTE, WarriorFx::riposte);
        FxEngine.scene(Fx.RIPOSTE_HIT, (b, s) -> {
            Vec3 heart = heart(s, 0.66), parry = heart.add(b.ahead.scale(-0.9));
            Strokes.star(b, parry, 0.8, GOLD, b.since(0, 7));
            Strokes.sparks(b, parry, b.right.scale(0.8).add(0.0, 0.6, 0.0), 14, 1.5, 1.2, 0xFFDC90, b.since(0, 9), 0);
            Strokes.cut(b, heart, b.ahead.add(0.0, 0.1, 0.0), 1.1, 0.07, STEEL, b.since(1, 9));
        });
        FxEngine.scene(Fx.VERDICT_CUT, WarriorFx::verdictCut);
        FxEngine.scene(Fx.VERDICT_BLOW, WarriorFx::verdictBlow);
        FxEngine.scene(Fx.SWEEPING_CLEAVE, WarriorFx::sweepingCleave);
        Leaps.register(Fx.EARTHSHAKER, Fx.EARTHSHAKER_LAND, "earthshaker", 5, 16, what -> {
            VfxRenderer.receive(new VfxPayload(
                    Vfx.Shape.SPIKES, Flavor.EARTH, what.at(), what.at(), what.yaw(), what.size(), 16, -1));
            VfxRenderer.receive(new VfxPayload(
                    Vfx.Shape.RING, Flavor.EARTH, what.at(), what.at(), what.yaw(), what.size(), 11, -1));
        });
        FxEngine.scene(Fx.EARTHSHAKER, (b, s) -> {
            Vec3 start = s.what().at().subtract(s.on() == null ? s.what().at() : s.on().getPosition(s.partial()));
            Strokes.dust(b, start, 0.3, 1.5, 9, 0.24, DUST, b.since(0, 11), 0);
        });
        FxEngine.scene(
                Fx.EARTHSHAKER_LAND,
                (b, s) -> Strokes.dust(b, Vec3.ZERO, 0.5, s.size() * 1.05, 20, 0.36, DUST, b.since(0, 15), 0));
        FxEngine.scene(Fx.ONSLAUGHT, (b, s) -> {
            if (s.on() != null) {
                Vec3 clang = new Vec3(0.0, s.on().getBbHeight() * 0.66, 0.0).add(b.ahead.scale(0.62));
                Strokes.star(b, clang, 0.62, STEEL, b.since(0, 7));
                Strokes.sparks(b, clang, new Vec3(0.0, 0.5, 0.0), 14, 1.3, 1.9, 0xFFE8B8, b.since(0, 11), 0);
            }
        });
        FxEngine.scene(Fx.ONSLAUGHT_WAVE, WarriorFx::onslaughtWave);
    }

    private static Vec3 heart(FxEngine.Show s, double share) {
        return new Vec3(0.0, s.on() == null ? 1.0 : s.on().getBbHeight() * share, 0.0);
    }

    private static void shoulderBash(Brush b, FxEngine.Show s) {
        double reach = s.to().horizontalDistance();
        float run = Brush.out(b.since(0, 7)), late = Brush.out(b.since(1.5F, 9));
        Strokes.pressure(
                b,
                "slash_steel",
                0.7 + (reach - 0.9) * run,
                0.45 + 0.42 * run,
                0.15,
                1.95,
                WHITE,
                0.95F * (1.0F - b.since(3, 8)));
        Strokes.pressure(
                b,
                "wind",
                0.4 + (reach - 1.3) * late,
                0.4 + 0.36 * late,
                0.4,
                1.7,
                WHITE,
                0.8F * (1.0F - b.since(4, 10)) * b.since(1, 2));
        for (int i = 0; i < b.many(9); i++) {
            double angle = (b.random(i) - 0.5) * 1.5;
            Vec3 at = b.round(angle, (0.5 + reach * 0.75 * run) * b.random(i + 20, 0.7F, 1.05F), 0.0);
            b.dull(
                    "dust",
                    b.t * 6.0F,
                    at.add(0.0, b.floor(at) + 0.12 + 0.25 * b.t, 0.0),
                    0.16 + 0.14 * b.t,
                    i,
                    DUST,
                    0.8F * (1.0F - b.t));
        }
        for (int i = 0; i < b.many(6); i++) {
            Vec3 off = b.round((b.random(i + 40) - 0.5) * 1.1, 1.0, (b.random(i + 50) - 0.3) * 0.9 + 0.9);
            b.strip(
                    "streak",
                    off.scale(0.5 + 1.4 * run),
                    off.scale(0.9 + 2.0 * run),
                    0.025,
                    0.0F,
                    WHITE,
                    0.0F,
                    0.9F * (1.0F - b.since(3, 8)));
        }
    }

    private static void ironStance(Brush b, FxEngine.Show s) {
        if (s.on() == null) {
            return;
        }
        Vec3 start = s.what().at().subtract(s.on().getPosition(s.partial())), tip = start.add(b.ahead.scale(0.85));
        b.ground("cracks", tip, 1.25 * Brush.out(b.since(0, 3)), 0, WHITE, 1.0F - b.since(38, 52), false, 0.002);
        b.ground(
                "shock",
                start,
                s.size() * Brush.out(b.since(0, 11)),
                0,
                0xC8D4E4,
                0.55F * (1.0F - b.since(3, 11)),
                false,
                0.0);
        Strokes.dust(b, tip, 0.1, 0.9, 7, 0.17, DUST, b.since(0, 12), 0);
        Strokes.sparks(b, tip.add(0.0, 0.2, 0.0), new Vec3(0.0, 0.8, 0.0), 8, 0.9, 1.4, 0xFFE0A8, b.since(0, 8), 60);
        double wide = s.on().getBbWidth() * 0.62;
        for (int i = 0; i < 3; i++) {
            float beat = b.age / 17.0F + i / 3.0F;
            int turn = Mth.floor(beat);
            float own = (beat - turn) * 17.0F / 7.0F;
            if (own < 1.0F && b.age > 4.0F) {
                double angle = b.random(turn * 7 + i) * 6.283;
                Vec3 at = new Vec3(
                        Math.cos(angle) * wide, 0.4 + 1.2 * b.random(turn * 7 + i + 50), Math.sin(angle) * wide);
                b.sprite("spark", own * 4.0F, at, 0.20 * Mth.sin(own * Mth.PI), 0.0F, 0xE8F2FF, 1.0F);
            }
        }
    }

    private static void lunge(Brush b, FxEngine.Show s) {
        Vec3 way = s.to();
        if (way.length() < 0.3) {
            return;
        }
        Vec3 along = way.normalize();
        for (int line = 0; line < 3; line++) {
            double high = 0.55 + line * 0.38, side = (line - 1) * 0.26;
            float gone = b.since(line, 10 + line);
            Vec3 from = way.scale(gone).add(b.right.scale(side)).add(0.0, high, 0.0),
                    to = way.add(b.right.scale(side)).add(0.0, high, 0.0);
            b.strip(
                    "ray",
                    from,
                    to,
                    0.055 * (1.0 - gone * 0.7),
                    0.0F,
                    line == 1 ? 0xC8E6FF : AZURE,
                    0.0F,
                    0.95F * (1.0F - gone));
        }
        Strokes.dust(b, Vec3.ZERO, 0.2, 0.9, 7, 0.18, DUST, b.since(0, 10), 0);
        Strokes.sparks(
                b, along.scale(0.3).add(0.0, 0.8, 0.0), along.scale(-1.0), 5, 1.0, 0.6, 0xA8D8FF, b.since(0, 7), 30);
    }

    private static void riposte(Brush b, FxEngine.Show s) {
        if (!(s.on() instanceof AbstractClientPlayer player)
                || Minecraft.getInstance().getCameraEntity() == player
                        && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            return;
        }
        MotionPlayer motion = AbilityAnimations.playing(player);
        float own = b.age % 20.0F / 7.0F;
        if (motion != null && motion.name.equals("riposte") && own < 1.0F) {
            Vec3 at = motion.alongWeapon(
                            true,
                            motion.time(s.partial()),
                            Trails.reach(player.getMainHandItem()) * (0.15F + 0.85F * own),
                            s.partial())
                    .subtract(player.getPosition(s.partial()));
            b.sprite("spark", 0, at, 0.24 * Mth.sin(own * Mth.PI), 0.4F, WHITE, 1.0F);
            b.sprite("glow", 0, at, 0.22 * Mth.sin(own * Mth.PI), 0.0F, STEEL, 0.7F);
        }
    }

    private static void verdictCut(Brush b, FxEngine.Show s) {
        double[] line = LINES[Math.floorMod(s.amount(), LINES.length)];
        Vec3 heart = heart(s, 0.6);
        boolean thrust = line[0] == 0.0;
        Vec3 way = thrust ? b.ahead.add(0.0, 0.05, 0.0) : b.right.scale(line[0]).add(0.0, line[1], 0.0);
        Strokes.cut(b, heart, way, thrust ? 1.2 : 1.45, 0.095, STEEL, b.since(0, 10));
        Strokes.sparks(b, heart, way.scale(0.8), 8, 1.4, 0.8, 0xFFE8C0, b.since(0, 8), s.amount() * 11);
        if (thrust) {
            b.hoop(
                    "thinring",
                    heart.add(b.ahead.scale(-0.4)),
                    b.ahead,
                    0.15 + 0.5 * Brush.out(b.since(0, 7)),
                    WHITE,
                    0.9F * (1.0F - b.since(1, 7)));
        }
    }

    private static void verdictBlow(Brush b, FxEngine.Show s) {
        Ultimates.verdictStands(b, s);
        double high = s.on() == null ? 1.8 : s.on().getBbHeight();
        Vec3 heart = new Vec3(0.0, high * 0.55, 0.0);
        Strokes.cut(
                b,
                heart,
                new Vec3(0.0, 1.0, 0.0).add(b.right.scale(-0.22)),
                high * 0.5 + 1.5,
                0.22,
                GOLD,
                b.since(0, 13));
        Strokes.star(b, heart, 1.15, GOLD, b.since(0, 8));
        b.ground("cracks", Vec3.ZERO, 1.9 * Brush.out(b.since(0, 3)), 1, WHITE, 1.0F - b.since(26, 38), false, 0.002);
        b.ground(
                "shock",
                Vec3.ZERO,
                3.2 * Brush.out(b.since(0, 10)),
                0,
                DUST,
                0.7F * (1.0F - b.since(2, 10)),
                false,
                0.0);
        Strokes.sparks(b, heart, b.ahead.scale(0.4).add(0.0, 0.3, 0.0), 18, 2.2, 2.0, 0xFFD890, b.since(0, 11), 0);
        Strokes.shards(b, new Vec3(0.0, 0.1, 0.0), 9, 0.13, 0.30, 0.17F, b.age, 32.0F, 300);
        Strokes.dust(b, Vec3.ZERO, 0.4, 2.4, 14, 0.30, DUST, b.since(0, 16), 40);
    }

    private static void sweepingCleave(Brush b, FxEngine.Show s) {
        double head = way(b.age), tail = way(b.age - 3.6F), reach = s.size();
        float left = 1.0F - b.since(8.5F, 14);
        Vec3 hip = new Vec3(0.0, 0.95, 0.0);
        Strokes.crescent(b, "slash_red", hip, reach * 0.36, reach, tail, head, 0.0, WHITE, left, true);
        Strokes.crescent(
                b,
                "slash_red",
                hip.add(0.0, 0.10, 0.0),
                reach * 0.70,
                reach * 1.03,
                way(b.age - 1.8F),
                head,
                0.12,
                0xFFB090,
                left * 0.9F,
                true);
        for (int i = 0; i < b.many(16); i++) {
            double angle = Mth.lerp(b.random(i), 1.4, -1.45);
            float own = b.since(passes(angle), passes(angle) + 8.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 at = b.round(angle - own * 0.35, reach * b.random(i + 30, 0.72F, 1.02F) + own * 0.35, 0.0);
                b.dull(
                        "dust",
                        own * 6.0F,
                        at.add(0.0, b.floor(at) + 0.12 + own * 0.35, 0.0),
                        0.15 + 0.2 * own,
                        i,
                        DUST,
                        0.8F * (1.0F - own));
                Vec3 edge = b.round(angle, reach * 0.98, 0.95);
                b.strip(
                        "streak",
                        edge,
                        edge.add(b.round(angle - 1.35, 0.35 + own * 0.5, 0.0)),
                        0.03 * (1.0 - own),
                        0.0F,
                        RED,
                        0.9F * (1.0F - own),
                        0.0F);
            }
        }
    }

    private static double way(float tick) {
        float t = Mth.clamp(tick, 2.0F, 8.0F);
        return t < 5.0F
                ? 1.48 * (1.0 - Math.pow((t - 2.0) / 3.0, 2))
                : -1.48 * (1.0 - Math.pow(1.0 - (t - 5.0) / 3.0, 2));
    }

    private static float passes(double angle) {
        for (float tick = 2.0F; tick < 8.0F; tick += 0.25F) {
            if (way(tick) <= angle) {
                return tick;
            }
        }
        return 8.0F;
    }

    private static void onslaughtWave(Brush b, FxEngine.Show s) {
        double reach = s.size();
        if (s.amount() >= 8) {
            Ultimates.onslaughtEnds(b, s);
        }
        for (int ring = 0; ring < 2; ring++) {
            float own = b.since(ring * 2.2F, 11.0F + ring * 2.2F);
            if (own > 0.0F && own < 1.0F) {
                b.ground(
                        ring == 0 ? "ring" : "thinring",
                        Vec3.ZERO,
                        reach * (0.15 + 0.85 * Brush.out(own)),
                        s.amount(),
                        ring == 0 ? 0x6CB8FF : 0xD8EEFF,
                        (1.0F - own) * 0.95F,
                        true,
                        0.004 * ring);
            }
        }
        for (int step = 0; step < 3; step++) {
            Strokes.blocks(
                    b,
                    reach * (0.34 + 0.27 * step),
                    6 + step * 3,
                    0.45 + 0.12 * step,
                    0.36F,
                    b.age - step * 2.2F,
                    11.0F,
                    s.amount() * 40 + step * 200);
        }
        Strokes.dust(b, Vec3.ZERO, 0.4, reach * 0.9, 16, 0.26, DUST, b.since(0, 14), s.amount() * 13);
    }
}
