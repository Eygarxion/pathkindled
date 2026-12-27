package com.pathkindled.client.fx;

import com.pathkindled.kit.Fx;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class Ultimates {
    private static final int WHITE = 0xFFFFFF,
            GOLD = 0xFFD070,
            PALE = 0xFFF0B8,
            STEEL = 0xB8D0F0,
            EARTH = 0xB4A890,
            BLOOD = 0xC01828,
            DARK_BLOOD = 0x6A0814,
            LEAF = 0x9CF080,
            MINT = 0xE8FFD8,
            WIND = 0xC8F8EC,
            ICE = 0xBFEBFF,
            FLAME = 0xFFA040,
            EMBER = 0xFFB050,
            STORM = 0x8C9CFF,
            SPARK = 0xF4F2FF,
            VIOLET = 0x9448F0,
            LILAC = 0xD0A0FF,
            NIGHT = 0x12061E,
            SHADE = 0x6A48B8,
            ASH = 0x4A423E;

    private static final Map<Fx, Integer> TRACE =
            new EnumMap<>(Map.of(Fx.LAST_BASTION, 30, Fx.BLIZZARD, 20, Fx.PLAGUE_CLOUD, 30, Fx.ABYSS, 26));
    private static final Map<Integer, Vec3> STOOD = new HashMap<>();
    private static final Map<Integer, Terrain> LEFT = new HashMap<>();

    private Ultimates() {}

    static void clear() {
        STOOD.clear();
        LEFT.clear();
    }

    static int trace(Fx what) {
        return TRACE.getOrDefault(what, 0);
    }

    static void scenes() {
        FxEngine.scene(Fx.BASTION_CALLED, Ultimates::bastionCalled);
        FxEngine.scene(Fx.LAST_BASTION, Ultimates::bastion);
        FxEngine.scene(Fx.VERDICT_SPOKEN, Ultimates::verdictSpoken);
        FxEngine.begin(Fx.VERDICT_FADES, what -> FxEngine.end(Fx.VERDICT_SPOKEN, what.entity()));
        FxEngine.scene(
                Fx.VERDICT_FADES,
                (b, s) -> verdictSword(
                        b, new Vec3(0.0, height(s) + 0.75 + 0.8 * b.t, 0.0), b.facing(), 0.9F * (1.0F - b.t)));
        FxEngine.scene(Fx.BANNER_PLANTED, Ultimates::banner);
        FxEngine.scene(Fx.RAGE_GATHERS, Ultimates::rageGathers);
        FxEngine.eachTick(Fx.CRIMSON_HARVEST, (what, age) -> {
            Entity on = Minecraft.getInstance().level.getEntity(what.entity());
            if (on != null && age <= 8) {
                STOOD.put(what.entity(), on.position());
            }
            return true;
        });
        FxEngine.scene(Fx.DEADEYE_DRAWN, Ultimates::deadeyeDrawn);
        FxEngine.scene(Fx.RAIN_DRAWN, Ultimates::rainDrawn);
        FxEngine.scene(Fx.WIND_DRAWN, Ultimates::windDrawn);
        FxEngine.begin(Fx.TEMPEST, what -> FxEngine.endOf(Fx.TEMPEST, what.author()));
        FxEngine.begin(Fx.TEMPEST_BREAKS, what -> FxEngine.endOf(Fx.TEMPEST, what.author()));
        FxEngine.scene(Fx.TEMPEST_BREAKS, Ultimates::tempestBreaks);
        FxEngine.scene(Fx.FROST_GATHERS, Ultimates::frostGathers);
        FxEngine.scene(Fx.DARK_GATHERS, Ultimates::darkGathers);
    }

    private static double height(FxEngine.Show s) {
        return s.on() == null ? 1.8 : s.on().getBbHeight();
    }

    private static Vec3 start(FxEngine.Show s) {
        return s.on() == null ? Vec3.ZERO : s.what().at().subtract(s.on().getPosition(s.partial()));
    }

    private static boolean goesOn(FxEngine.Show s) {
        return !(Minecraft.getInstance().level.getEntity(s.what().author()) instanceof LivingEntity by)
                || !by.isDeadOrDying();
    }

    private static void gather(
            Brush b,
            String name,
            Vec3 into,
            int count,
            double from,
            double turn,
            double half,
            int color,
            int tail,
            float shown,
            int salt) {
        for (int i = 0; i < b.many(count); i++) {
            float own = Mth.frac(b.age * 0.095F + b.random(salt + i)), near = Brush.in(own);
            double angle = b.random(salt + i + 40) * 6.283 + turn * near, up = (b.random(salt + i + 80) - 0.4) * from;
            Vec3 at = into.add(b.round(angle, from * (1.0 - near), up * (1.0 - near))),
                    before =
                            into.add(b.round(angle - turn * 0.12, from * (1.0 - near) + 0.28, up * (1.0 - near) * 1.1));
            float alpha = Mth.sin(own * Mth.PI) * shown;
            b.strip("ray", before, at, half * 0.45, 0.0F, tail, 0.0F, 0.8F * alpha);
            b.sprite(name, i, at, half, i + own * 3.0F, color, alpha);
        }
    }

    private static void bastionCalled(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float run = b.since(0, 9), gone = b.since(10, 14);
        b.ground("glow", Vec3.ZERO, reach * 0.5 * run, 0, 0x5C9CFF, 0.5F * run * (1.0F - gone), true, 0.002);
        int parts = Math.max(20, (int) (reach * 5.0));
        for (int i = 0; i < parts; i++) {
            double share = (i + 0.5) / parts * 2.0 - 1.0;
            float lit = Mth.clamp((run - (float) Math.abs(share)) * 8.0F, 0.0F, 1.0F);
            if (lit > 0.0F) {
                Vec3 at = b.round(share * Math.PI, reach, 0.0), foot = at.add(0.0, b.floor(at) + 0.02, 0.0);
                b.strip(
                        "ray",
                        foot,
                        foot.add(0.0, (0.35 + 0.35 * b.random(i)) * lit, 0.0),
                        0.17,
                        0.0F,
                        i % 3 == 0 ? GOLD : 0x8CC0FF,
                        0.85F * lit * (1.0F - gone),
                        0.0F);
                if (i % 2 == 0) {
                    b.dull(
                            "dust",
                            lit * 4.0F,
                            foot.add(0.0, 0.12 + 0.2 * lit, 0.0),
                            0.22,
                            i,
                            EARTH,
                            0.7F * Mth.sin(lit * Mth.PI));
                }
            }
        }
        gather(b, "mote", new Vec3(0.0, 1.1, 0.0), 14, 2.6, 1.6, 0.055, 0xCFE4FF, 0x6CB0FF, 1.0F - gone, 100);
    }

    private static void bastion(Brush b, FxEngine.Show s) {
        double reach = s.size();
        int life = s.what().ticks() - trace(Fx.LAST_BASTION),
                walls = Math.max(10, (int) Math.round(reach * 6.283 / 1.55));
        float scale = (float) (reach * 6.283 / walls / 1.42),
                low = Brush.ease(b.since(20, 34)),
                falls = b.since(life, life + 16),
                flash = b.since(7, 17);
        boolean inside = b.eye.horizontalDistance() < reach;
        for (int i = 0; i < walls && falls < 1.0F; i++) {
            double angle = i * 6.283185 / walls;
            float late = i % 4 * 1.5F, own = b.age - late;
            if (own <= 0.0F) {
                continue;
            }
            Vec3 at = b.round(angle, reach, 0.0);
            float shake = falls > 0.0F ? 0.05F * Mth.sin(b.age * 2.6F + i * 1.7F) : 0.0F,
                    sinks = Brush.in(Mth.clamp(falls * 1.5F - 0.5F * b.random(i + 10), 0.0F, 1.0F));
            double down = scale * (1.28 * low + 0.95 * sinks);
            b.model(
                    "bastion_wall",
                    "rise",
                    own,
                    at.add(0.0, b.floor(at) - down, 0.0),
                    Brush.along(b.round(angle, 1.0, 0.0)).rotateZ(shake),
                    scale,
                    WHITE,
                    (inside ? 0.72F : 0.96F) * (1.0F - 0.6F * sinks),
                    false);
            if (falls > 0.0F && i % 2 == 0) {
                b.dull(
                        "dust",
                        falls * 6.0F,
                        at.add(0.0, b.floor(at) + 0.2 + 0.4 * falls, 0.0),
                        0.35 + 0.3 * falls,
                        i,
                        EARTH,
                        0.8F * (1.0F - falls));
            }
        }
        if (flash > 0.0F && flash < 1.0F) {
            float light = 1.0F - flash;
            b.ground("glow", Vec3.ZERO, reach * 1.02, 0, GOLD, 0.8F * light, true, 0.004);
            for (int i = 0; i < walls; i++) {
                Vec3 at = b.round((i + 0.5) * 6.283185 / walls, reach, 0.0), foot = at.add(0.0, b.floor(at), 0.0);
                b.strip(
                        "ray",
                        foot,
                        foot.add(0.0, 1.2 + 2.0 * Brush.out(flash), 0.0),
                        0.10,
                        0.0F,
                        i % 2 == 0 ? GOLD : PALE,
                        0.95F * light,
                        0.0F);
            }
        }
        float seam = b.since(7, 12) * (1.0F - b.since(life + 2, life + 28));
        Strokes.ring(
                b,
                "ray",
                new Vec3(0.0, 0.05, 0.0),
                reach * 0.975,
                reach * 1.0,
                0.0,
                0x8CC0FF,
                0.7F * seam * (0.85F + 0.15F * Mth.sin(b.age * 0.15F)),
                6.0F,
                0.0F);
        Strokes.dust(b, Vec3.ZERO, reach * 0.92, reach * 1.05, 26, 0.34, EARTH, b.since(0, 16), 0);
        Strokes.shards(b, new Vec3(0.0, 0.1, 0.0), 8, 0.10, 0.22, 0.14F, b.age, 26.0F, 200);
        for (int i = 0; i < 6 && falls > 0.0F; i++) {
            Vec3 at = b.round(i * 1.047 + 0.4, reach * 0.98, 0.3);
            Vec3 place = b.thrown(at.add(0.0, b.floor(at), 0.0), b.round(i * 2.4, 0.05, 0.16), 0.05, b.age - life);
            b.piece(
                    b.soil(at),
                    place,
                    0.24F * (1.0F - b.since(life + 20, life + 30)),
                    b.tumble(i, b.age - life < 12.0F ? 0.3F : 0.0F));
        }
    }

    private static void verdictSword(Brush b, Vec3 point, Quaternionf turn, float alpha) {
        b.model("verdict_sword", null, 0, point, turn, 1.2F, WHITE, alpha, true);
        b.sprite("glow", 0, point.add(0.0, 3.05, 0.0), 0.9, 0.0F, GOLD, 0.55F * alpha);
    }

    private static void verdictSpoken(Brush b, FxEngine.Show s) {
        float falls = s.amount(),
                shown = Brush.ease(b.since(0, 6)),
                drawn = Brush.ease(b.since(falls - 7.0F, falls - 3.0F)),
                down = Brush.in(b.since(falls - 3.0F, falls));
        if (!goesOn(s) || b.age >= falls + 0.5F) {
            return;
        }
        double hangs = height(s) + 0.75 + 0.07 * Mth.sin(b.age * 0.2F) + 1.4 * (1.0F - shown) + 0.8 * drawn,
                at = Mth.lerp(down, hangs, -0.45);
        float turned = (1.0F - drawn) * 0.45F * Mth.sin(b.age * 0.09F);
        verdictSword(b, new Vec3(0.0, at, 0.0), b.facing().rotateY(turned), shown * 0.95F);
        float calm = shown * (1.0F - down);
        b.level("holy", new Vec3(0.0, at + 3.05, 0.0), 0.95 + 0.25 * drawn, b.age * 0.03F, GOLD, 0.8F * calm);
        b.ground("thinring", Vec3.ZERO, 1.25 - 0.35 * b.since(0, falls), 0, GOLD, 0.75F * calm, true, 0.004);
        for (int i = 0; i < 3; i++) {
            float run = Mth.frac(b.age * (0.05F + 0.05F * drawn) + i / 3.0F);
            b.sprite(
                    "spark",
                    i,
                    new Vec3(0.0, at + 2.9 * (1.0 - run), 0.0),
                    0.16,
                    0.0F,
                    PALE,
                    0.9F * calm * Mth.sin(run * Mth.PI));
        }
        if (down > 0.0F) {
            for (int side = -1; side <= 1; side += 2) {
                b.strip(
                        "ray",
                        new Vec3(0.0, at + 1.0, 0.0).add(b.right.scale(side * 0.16)),
                        new Vec3(0.0, hangs + 4.4, 0.0).add(b.right.scale(side * 0.16)),
                        0.12,
                        0.0F,
                        GOLD,
                        0.9F * down,
                        0.0F);
            }
        }
    }

    static void verdictStands(Brush b, FxEngine.Show s) {
        float gone = Brush.ease(b.since(15, 32)), shake = 1.0F - b.since(0, 7);
        verdictSword(
                b,
                new Vec3(0.0, -0.45, 0.0),
                b.facing().rotateZ(0.05F * shake * Mth.sin(b.age * 2.8F)),
                0.95F * (1.0F - gone));
        float ring = b.since(0, 9);
        b.ground(
                "holy", Vec3.ZERO, 0.6 + 1.7 * Brush.out(ring), 0, GOLD, 0.95F * (1.0F - b.since(18, 38)), true, 0.005);
        b.ground("glow", Vec3.ZERO, 2.4, 0, GOLD, 0.8F * (1.0F - b.since(0, 20)), true, 0.006);
        for (int i = 0; i < 8; i++) {
            Vec3 at = b.round(i * 0.785, 0.9 + 1.2 * Brush.out(ring), 0.0), foot = at.add(0.0, b.floor(at), 0.0);
            b.strip(
                    "ray",
                    foot,
                    foot.add(0.0, 1.9 * (1.0F - ring), 0.0),
                    0.10,
                    0.0F,
                    i % 2 == 0 ? PALE : GOLD,
                    0.9F * (1.0F - ring),
                    0.0F);
        }
        for (int i = 0; i < b.many(14); i++) {
            float own = b.since(14.0F + 12.0F * b.random(i), 26.0F + 12.0F * b.random(i));
            Vec3 at = b.round(i * 2.399, 0.10 + 0.35 * own, 3.9 * (1.0 - i / 14.0) + 0.9 * own);
            b.sprite("mote", i, at, 0.07, 0.0F, i % 2 == 0 ? PALE : GOLD, Mth.sin(own * Mth.PI));
        }
    }

    private static void banner(Brush b, FxEngine.Show s) {
        int life = s.what().ticks();
        float gone = Brush.ease(b.since(life - 18, life)), planted = b.since(4, 14);
        Quaternionf turn =
                Brush.along(b.ahead.scale(-1.0).add(b.right.scale(0.35)).normalize());
        b.model(
                "war_banner",
                b.age < 16.0F ? "plant" : "wave",
                b.age < 16.0F ? b.age : b.age - 16.0F,
                new Vec3(0.0, -0.12 - 0.5 * gone, 0.0),
                turn,
                1.12F,
                WHITE,
                1.0F - gone,
                false);
        b.ground(
                "shock",
                Vec3.ZERO,
                1.6 * Brush.out(planted),
                0,
                0xFF7058,
                0.8F * (1.0F - planted) * b.since(3, 4),
                true,
                0.004);
        b.ground("cracks", Vec3.ZERO, 0.85 * Brush.out(b.since(4, 7)), 1, WHITE, 0.9F * (1.0F - gone), false, 0.002);
        Strokes.dust(b, Vec3.ZERO, 0.1, 0.9, 10, 0.24, EARTH, b.since(4, 17), 20);
        Strokes.shards(b, new Vec3(0.0, 0.05, 0.0), 5, 0.07, 0.18, 0.12F, b.age - 4.0F, 22.0F, 60);
        for (int i = 0; i < b.many(12); i++) {
            float own = gone > 0.0F ? Mth.frac(gone * 1.4F + b.random(i)) : Mth.frac(b.age * 0.03F + b.random(i));
            Vec3 at = b.right
                    .scale((b.random(i + 20) - 0.5) * 0.9)
                    .add(0.0, gone > 0.0F ? 0.8 + 2.4 * b.random(i + 40) + 0.7 * own : 0.1 + 2.0 * own, 0.0);
            b.sprite(
                    "ember",
                    i,
                    at,
                    0.05,
                    0.0F,
                    0xFF7058,
                    Mth.sin(own * Mth.PI) * (gone > 0.0F ? 1.0F : 0.5F * b.since(6, 14)));
        }
    }

    static void onslaughtEnds(Brush b, FxEngine.Show s) {
        double reach = s.size();
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * 0.96 * Brush.out(b.since(0, 5)),
                2,
                WHITE,
                0.95F * (1.0F - b.since(28, 48)),
                false,
                0.001);
        b.ground("glow", Vec3.ZERO, reach, 0, 0xFF5038, 0.7F * (1.0F - b.since(0, 14)), true, 0.003);
        b.ground(
                "ring",
                Vec3.ZERO,
                reach * (0.1 + 0.9 * Brush.out(b.since(1, 14))),
                1,
                GOLD,
                0.95F * (1.0F - b.since(8, 15)),
                true,
                0.010);
        Strokes.star(b, new Vec3(0.0, 0.5, 0.0), 1.5, 0xFFD0A0, b.since(0, 6));
        Strokes.blocks(b, reach * 0.45, 10, 0.95, 0.46F, b.age, 13.0F, 900);
        Strokes.blocks(b, reach * 0.88, 16, 0.80, 0.40F, b.age - 3.0F, 13.0F, 1100);
        Strokes.shards(b, new Vec3(0.0, 0.1, 0.0), 14, 0.17, 0.40, 0.19F, b.age, 44.0F, 1300);
        for (int i = 0; i < 9; i++) {
            float own = b.since(1.0F + i % 3, 15.0F + i % 3);
            Vec3 at = b.round(i * 0.698, reach * 0.62, 0.0), foot = at.add(0.0, b.floor(at), 0.0);
            b.strip(
                    "ray",
                    foot,
                    foot.add(0.0, 2.6 * Mth.sin(own * Mth.PI), 0.0),
                    0.16,
                    0.0F,
                    i % 2 == 0 ? 0xFF7058 : GOLD,
                    0.8F * (1.0F - own),
                    0.0F);
        }
    }

    private static void rageGathers(Brush b, FxEngine.Show s) {
        boolean own = WeaponFx.ownEyes(s);
        b.ground(
                "shade",
                Vec3.ZERO,
                2.6 * (1.0 - 0.4 * b.t),
                0,
                0x3A0408,
                0.8F * Mth.sin(b.t * Mth.PI * 0.8F),
                false,
                0.002);
        for (int i = 0; i < b.many(14); i++) {
            double angle = i * 2.399, far = Mth.lerp(Brush.in(b.t), 2.4 + 0.6 * b.random(i), 0.25);
            Vec3 at = b.round(angle + b.t, far, own ? 0.15 : 0.1 + 1.1 * b.t),
                    before = b.round(angle + b.t - 0.25, far + 0.7, own ? 0.05 : 0.05 + 0.5 * b.t);
            b.strip("ray", before, at, 0.05, 0.0F, i % 3 == 0 ? DARK_BLOOD : BLOOD, 0.0F, 0.95F);
        }
    }

    static void beast(Brush b, FxEngine.Show s) {
        if (s.on() instanceof AbstractClientPlayer player && b.age < 22.0F) {
            Vec3 look = Vec3.directionFromRotation(0.0F, player.getViewYRot(s.partial()));
            boolean own = WeaponFx.ownEyes(s);
            Vec3 at = own
                    ? look.scale(3.4).add(0.0, player.getEyeHeight() + 1.75, 0.0)
                    : look.scale(0.55).add(0.0, player.getBbHeight() + 0.35, 0.0);
            b.model(
                    "blood_beast",
                    "roar",
                    b.age,
                    at,
                    Brush.along(own ? look.add(0.0, 0.1, 0.0) : look),
                    own ? 0.95F : 1.35F,
                    WHITE,
                    (own ? 0.55F : 0.92F) * (1.0F - b.since(15, 22)),
                    true);
            if (!own) {
                for (int i = 0; i < 9; i++) {
                    Vec3
                            from =
                                    new Vec3(
                                            (b.random(i) - 0.5) * 0.4,
                                            player.getBbHeight() * 0.6,
                                            (b.random(i + 9) - 0.5) * 0.4),
                            to = at.add(look.scale(-0.5)).add(b.round(i * 0.7, 0.45, 0.2 * Mth.sin(i * 1.4F)));
                    b.strip(
                            "dark",
                            from,
                            to,
                            0.16,
                            b.age * 0.08F,
                            i % 2 == 0 ? BLOOD : DARK_BLOOD,
                            0.9F * (1.0F - b.since(12, 20)),
                            0.4F * (1.0F - b.since(12, 20)));
                }
            }
        }
        Vec3 place = start(s);
        float left = 1.0F - b.since(34, 58);
        if (left > 0.0F) {
            b.ground("scorch", place, 2.1, 0, 0xA03028, 0.75F * left * b.since(0, 3), false, 0.001);
            for (int claw = 0; claw < 4; claw++) {
                Vec3 side = b.right.scale((claw - 1.5) * 0.42),
                        from = place.add(side).add(b.ahead.scale(0.5)),
                        to =
                                place.add(side.scale(1.35))
                                        .add(b.ahead.scale(
                                                0.5 + (1.9 - 0.3 * Math.abs(claw - 1.5)) * Brush.out(b.since(1, 6))));
                furrow(b, from, to, 0.085, 0x1C0608, 0.95F * left, false, 0.012);
                furrow(b, from, to, 0.032, 0xFF4838, 0.9F * left * (1.0F - b.since(10, 40)), true, 0.018);
            }
        }
        if (!WeaponFx.ownEyes(s) && s.on() != null) {
            float breath = b.age % 26.0F / 12.0F;
            for (int i = 0; i < 4 && breath < 1.0F && b.age > 26.0F; i++) {
                Vec3 mouth = new Vec3(0.0, s.on().getEyeHeight() - 0.12, 0.0)
                        .add(s.on().getViewVector(s.partial()).scale(0.35 + 0.6 * breath));
                b.dull(
                        "smoke",
                        1 + breath * 5.0F,
                        mouth.add(
                                (b.random(i) - 0.5) * 0.3 * breath,
                                0.12 * breath,
                                (b.random(i + 5) - 0.5) * 0.3 * breath),
                        0.08 + 0.16 * breath,
                        i,
                        0xC84840,
                        0.65F * (1.0F - breath) * b.shown(0.0F, 1.0F, 0.04F));
            }
        }
    }

    private static void furrow(
            Brush b, Vec3 from, Vec3 to, double half, int color, float alpha, boolean bright, double lift) {
        Vec3 way = to.subtract(from), side = new Vec3(-way.z, 0.0, way.x);
        if (side.lengthSqr() < 1.0E-4) {
            return;
        }
        side = side.normalize();
        int parts = 5;
        Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
        float[] alphas = new float[parts + 1];
        for (int i = 0; i <= parts; i++) {
            double share = i / (double) parts, wide = half * Math.sin(Math.PI * Math.min(1.0, 0.12 + share * 0.84));
            Vec3 at = from.add(way.scale(share));
            at = new Vec3(at.x, b.floor(at) + 0.02 + lift, at.z);
            inner[i] = at.add(side.scale(-wide));
            outer[i] = at.add(side.scale(wide));
            alphas[i] = alpha;
        }
        b.band(bright ? "light" : "dark", inner, outer, alphas, color, 1.0F, 0.0F);
    }

    static void harvestDrawn(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float draw = b.since(0, 7);
        b.ground("shade", Vec3.ZERO, reach * 0.98, 0, 0x3A0408, 0.55F * draw, false, 0.001);
        Strokes.crescent(
                b,
                "slash_blood",
                new Vec3(0.0, 0.10, 0.0),
                reach * 0.86,
                reach * 0.99,
                -2.4,
                -2.4 + 6.0 * Brush.ease(draw),
                0.0,
                WHITE,
                0.95F,
                true);
    }

    static void harvestReturns(Brush b, FxEngine.Show s) {
        double reach = s.size();
        for (int i = 0; i < b.many(18); i++) {
            float born = 12.0F + 9.0F * b.random(i), own = Brush.in(b.since(born, born + 13.0F));
            if (own <= 0.0F || own >= 1.0F) {
                continue;
            }
            double angle = i * 2.399 + 1.6 * own,
                    far = reach * b.random(i + 20, 0.55F, 0.95F) * (1.0 - own),
                    up = 0.15 + 0.9 * own + 0.5 * Mth.sin(own * Mth.PI);
            Vec3 at = b.round(angle, far, up),
                    before = b.round(angle - 0.22, far + 0.55 * (1.0 - own) + 0.12, up - 0.12);
            b.strip("ray", before, at, 0.05, 0.0F, i % 3 == 0 ? 0xFF4048 : BLOOD, 0.0F, 0.95F);
            b.sprite("drop", i, at, 0.07, 0.0F, i % 2 == 0 ? BLOOD : DARK_BLOOD, 0.95F);
        }
        if (s.on() != null && !WeaponFx.ownEyes(s)) {
            b.sprite(
                    "glow", 0, new Vec3(0.0, 1.1, 0.0), 0.75, 0.0F, 0xFF3038, 0.6F * Mth.sin(b.since(14, 36) * Mth.PI));
        }
        Vec3 stood = STOOD.get(s.what().entity());
        if (stood == null || s.on() == null) {
            return;
        }
        float left = 1.0F - b.since(40, 63);
        b.from(stood.subtract(s.on().getPosition(s.partial())), there -> {
            there.ground("scorch", Vec3.ZERO, reach * 0.9, 1, 0x9C2028, 0.6F * left, false, 0.001);
            Strokes.crescent(
                    there,
                    "slash_blood",
                    new Vec3(0.0, 0.06, 0.0),
                    reach * 0.80,
                    reach * 0.97,
                    0.0,
                    6.27,
                    0.0,
                    0xB04048,
                    0.75F * left,
                    false);
        });
    }

    static void cataclysmFalls(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float marked = b.since(4, 12);
        if (s.on() == null) {
            return;
        }
        double left = s.what().at().y;
        Terrain ground = LEFT.get(s.what().entity());
        if (ground == null || ground.base() != left || ground.level() != b.terrain.level()) {
            LEFT.put(s.what().entity(), ground = new Terrain(b.terrain.level(), left));
        }
        b.over(ground, there -> {
            there.ground("shade", Vec3.ZERO, reach * (0.3 + 0.35 * marked), 0, 0x140A08, 0.75F * marked, false, 0.002);
            there.ground("thinring", Vec3.ZERO, reach, 0, 0xFF9040, 0.75F * marked, true, 0.006);
            there.ground(
                    "ring",
                    Vec3.ZERO,
                    reach * (1.0 - 0.75 * Mth.frac(b.age / 9.0F)),
                    0,
                    0xFF6A28,
                    0.7F * marked * Mth.sin(Mth.frac(b.age / 9.0F) * Mth.PI),
                    true,
                    0.008);
        });
        Vec3 speed = s.on().getDeltaMovement(),
                back =
                        speed.lengthSqr() < 0.01
                                ? new Vec3(0.0, 1.0, 0.0)
                                : speed.normalize().scale(-1.0);
        boolean own = WeaponFx.ownEyes(s);
        for (int i = 0; i < 14 && b.age > 3.0F && !own; i++) {
            float share = i / 14.0F;
            Vec3 at = new Vec3(0.0, 1.0, 0.0)
                    .add(back.scale(0.2 + 2.6 * share))
                    .add((b.random(i) - 0.5) * 0.7, (b.random(i + 20) - 0.5) * 0.7, (b.random(i + 40) - 0.5) * 0.7);
            b.sprite(
                    "flame",
                    (b.age * 0.8F + i) % 8.0F,
                    at,
                    0.42 * (1.0 - 0.6 * share),
                    i * 0.7F,
                    share < 0.3F ? 0xFFE0B0 : FLAME,
                    0.85F * (1.0F - share) * marked);
        }
    }

    static void cataclysmStands(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float stays = 1.0F - b.since(74, 102), cool = b.since(8, 70);
        int spikes = Math.max(7, (int) (reach * 1.25));
        for (int i = 0; i < spikes; i++) {
            boolean outer = i % 2 == 1;
            double angle = (i + 0.35 * b.random(i)) * 6.283 / spikes, far = reach * (outer ? 0.74 : 0.48);
            Vec3 at = b.round(angle, far, 0.0);
            float own = b.age - (outer ? 3.0F : 0.5F), size = b.random(i + 30, 0.75F, 1.1F) * (outer ? 0.62F : 0.80F);
            if (own > 0.0F && stays > 0.0F) {
                b.model(
                        "rock_spike",
                        "burst",
                        own,
                        at.add(0.0, b.floor(at) - 1.3 * size * (1.0F - Brush.ease(stays)), 0.0),
                        Brush.along(b.round(angle, -1.0, 0.0)),
                        size,
                        Mth.color(1.0F, 1.0F - 0.25F * cool, 1.0F - 0.3F * cool),
                        1.0F,
                        false);
            }
        }
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * 0.94 * Brush.out(b.since(0, 5)),
                3,
                0xFF7A28,
                0.95F * (1.0F - cool),
                true,
                0.007);
        b.ground("glow", Vec3.ZERO, reach * 0.7, 0, 0xFF6418, 0.8F * (1.0F - b.since(2, 40)), true, 0.009);
        for (int i = 0; i < b.many(20); i++) {
            float own = b.since(4.0F + 40.0F * b.random(i), 22.0F + 46.0F * b.random(i));
            Vec3 at = b.round(i * 2.399, reach * 0.8 * Math.sqrt(b.random(i + 30)), 0.0);
            b.sprite(
                    "ember",
                    i,
                    at.add(0.0, b.floor(at) + 0.1 + 1.8 * own, 0.0),
                    0.06,
                    0.0F,
                    EMBER,
                    Mth.sin(own * Mth.PI));
        }
    }

    private static void deadeyeDrawn(Brush b, FxEngine.Show s) {
        if (!(s.on() instanceof AbstractClientPlayer player)) {
            return;
        }
        Vec3 look = player.getViewVector(s.partial()),
                tip = new Vec3(0.0, player.getEyeHeight() - 0.12, 0.0).add(look.scale(1.15));
        float shown = b.since(0, 6), lands = Brush.ease(b.since(26, 38)), gone = b.since(38, 40);
        double angle = b.age * 0.20;
        Vec3 round = b.round(angle, 1.7, player.getBbHeight() + 0.95 + 0.15 * Mth.sin(b.age * 0.3F)),
                at = round.lerp(tip.add(0.0, 0.30, 0.0), lands);
        Vec3 way = b.round(angle + 1.5708, 1.0, 0.0).lerp(look, lands);
        b.model(
                "hunting_falcon",
                lands > 0.6F ? "stoop" : "strike",
                lands > 0.6F ? b.age : 9.0F + 3.0F * Mth.sin(b.age * 0.5F),
                at,
                Brush.along(way.normalize()),
                0.42F,
                WHITE,
                0.85F * shown * (1.0F - gone),
                true);
        for (int ring = 0; ring < 3; ring++) {
            float own = b.since(ring * 11.0F, ring * 11.0F + 13.0F);
            if (own > 0.0F && own < 1.0F) {
                b.hoop("thinring", tip, look, 0.55 * (1.0 - own) + 0.05, LEAF, 0.85F * Mth.sin(own * Mth.PI));
            }
        }
        gather(b, "mote", tip, 12, 1.1, 2.4, 0.035, MINT, LEAF, shown * (1.0F - gone), 100);
        b.sprite("glow", 0, tip, 0.10 + 0.16 * b.since(0, 38), 0.0F, LEAF, 0.6F * (1.0F - gone));
    }

    static void falconStrikes(Brush b, FxEngine.Show s) {
        double high = height(s) * 0.6;
        Vec3 heart = new Vec3(0.0, high, 0.0),
                from = s.on() == null ? heart : s.what().to().subtract(s.on().getPosition(s.partial()));
        Vec3 way = heart.subtract(from).normalize();
        if (s.size() > 0.8F) {
            float fly = b.since(0, 3), rise = b.since(3, 20);
            if (fly < 1.0F) {
                double far = Math.max(0.0, from.distanceTo(heart) - 2.2) * (1.0 - fly);
                b.model(
                        "hunting_falcon",
                        "stoop",
                        b.age,
                        heart.subtract(way.scale(far)),
                        Brush.along(way),
                        1.0F,
                        WHITE,
                        0.9F,
                        true);
                b.strip(
                        "light",
                        heart.subtract(way.scale(far + 4.0)),
                        heart.subtract(way.scale(far)),
                        0.30,
                        0.0F,
                        LEAF,
                        0.0F,
                        0.75F);
            } else if (rise < 1.0F) {
                Vec3 at = heart.add(way.scale(0.35 + 1.3 * rise)).add(0.0, 0.35 + 2.6 * rise * rise, 0.0);
                b.model(
                        "hunting_falcon",
                        "strike",
                        b.age - 3.0F,
                        at,
                        Brush.along(way.add(0.0, 0.9 * rise, 0.0).normalize()),
                        1.35F,
                        WHITE,
                        0.92F * (1.0F - b.since(12, 20)),
                        true);
            }
            b.hoop(
                    "ring",
                    heart,
                    way,
                    0.3 + 1.5 * Brush.out(b.since(2, 10)),
                    LEAF,
                    0.9F * (1.0F - b.since(3, 10)) * b.since(1, 2));
            Strokes.star(b, heart, 1.25, LEAF, b.since(2, 9));
        }
        for (int i = 0; i < b.many(s.size() > 0.8F ? 11 : 4); i++) {
            float born = 3.0F + 3.0F * b.random(i), own = b.since(born, born + 24.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 out = b.round(i * 2.399, 0.35 + 1.0 * Brush.out(own * 2.0F), 0.0),
                        at = heart.add(out).add(0.10 * Mth.sin(own * 14.0F + i), 0.0, 0.10 * Mth.cos(own * 12.0F + i));
                double fall = high + 0.35 - 1.9 * own;
                b.sprite(
                        "feather",
                        i,
                        new Vec3(at.x, Math.max(b.floor(at) + 0.05, fall), at.z),
                        0.13,
                        i + 1.2F * Mth.sin(own * 11.0F + i),
                        i % 3 == 0 ? MINT : LEAF,
                        0.95F * (1.0F - own * own));
            }
        }
    }

    private static void rainDrawn(Brush b, FxEngine.Show s) {
        float grown = Brush.ease(b.since(0, 8)), gone = b.since(8, 10);
        Vec3 over = new Vec3(0.0, height(s) + 0.35, 0.0).add(b.ahead.scale(0.45));
        for (int i = 0; i < 7; i++) {
            Vec3 way = new Vec3(0.0, 1.0, 0.0)
                    .add(b.right.scale((i - 3) * 0.16))
                    .add(b.ahead.scale(0.12))
                    .normalize();
            Vec3 at = over.add(b.right.scale((i - 3) * 0.24)).add(0.0, 0.5 * grown + 0.10 * (3 - Math.abs(i - 3)), 0.0);
            b.model("war_arrow", null, 0, at, Brush.along(way), 0.9F * grown, WHITE, grown * (1.0F - gone), true);
            b.strip(
                    "ray",
                    at.subtract(way.scale(0.7)),
                    at.add(way.scale(0.35)),
                    0.05,
                    0.0F,
                    LEAF,
                    0.0F,
                    0.85F * grown * (1.0F - gone));
        }
        b.ground("thinring", Vec3.ZERO, 1.5 - 0.7 * grown, 0, LEAF, 0.8F * grown * (1.0F - gone), true, 0.004);
        gather(b, "leaf", over, 12, 1.4, 2.0, 0.07, LEAF, LEAF, 1.0F - gone, 100);
    }

    static void rainOpensAndEnds(Brush b, FxEngine.Show s) {
        double reach = s.size();
        int count = Math.max(14, (int) (reach * 4.0));
        float hit = b.age - 7.0F, gone = b.since(26, 36);
        for (int i = 0; i < count && gone < 1.0F; i++) {
            Vec3 foot = b.round(i * 6.283 / count, reach * 0.97, 0.0),
                    way = b.round(i * 6.283 / count, -0.16, -1.0).normalize();
            foot = foot.add(0.0, b.floor(foot), 0.0);
            Vec3 at = foot.subtract(way.scale(Math.max(0.0F, -hit) * 3.0 + 0.36));
            b.model("war_arrow", null, 0, at, Brush.along(way), 1.35F, WHITE, 1.0F - gone, false);
            if (hit < 0.0F) {
                b.strip("ray", at.subtract(way.scale(6.0)), at, 0.06, 0.0F, 0xF8FCF0, 0.0F, 0.9F);
            }
        }
        b.ground(
                "ring",
                Vec3.ZERO,
                reach * Brush.out(b.since(7, 12)),
                0,
                LEAF,
                0.9F * (1.0F - b.since(9, 18)) * b.since(6, 7),
                true,
                0.006);
        Strokes.dust(b, Vec3.ZERO, reach * 0.85, reach * 0.98, 22, 0.30, EARTH, b.since(7, 20), 40);

        float last = s.what().ticks() - 50.0F, down = b.since(last - 6.0F, last), own = b.age - last;
        if (down <= 0.0F) {
            return;
        }
        float melts = Brush.ease(b.since(last + 22.0F, last + 40.0F));
        Vec3 way = new Vec3(0.0, -1.0, 0.0).add(b.ahead.scale(0.12)).normalize(),
                at = way.scale(-(20.0 * (1.0 - down) + 1.5));
        float quiver = own > 0.0F ? 0.05F * Math.max(0.0F, 1.0F - own / 8.0F) * Mth.sin(own * 2.6F) : 0.0F;
        b.model("war_arrow", null, 0, at, Brush.along(way).rotateX(quiver), 5.2F, WHITE, 1.0F - melts, false);
        if (own < 0.0F) {
            b.strip("light", at.subtract(way.scale(10.0)), at, 0.5, 0.0F, LEAF, 0.0F, 0.8F);
            return;
        }
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * 0.55 * Brush.out(b.since(last, last + 4.0F)),
                1,
                WHITE,
                0.95F * (1.0F - melts),
                false,
                0.003);
        b.ground(
                "ring",
                Vec3.ZERO,
                reach * Brush.out(b.since(last, last + 11.0F)),
                0,
                LEAF,
                0.95F * (1.0F - b.since(last + 3.0F, last + 12.0F)),
                true,
                0.008);
        Strokes.star(b, new Vec3(0.0, 0.6, 0.0), 1.6, LEAF, b.since(last, last + 6.0F));
        Strokes.dust(b, Vec3.ZERO, 0.4, reach * 0.8, 20, 0.38, EARTH, b.since(last, last + 18.0F), 80);
        Strokes.shards(b, new Vec3(0.0, 0.1, 0.0), 9, 0.14, 0.36, 0.18F, own, 34.0F, 120);
        for (int i = 0; i < b.many(16) && melts > 0.0F; i++) {
            float up = Mth.frac(melts + b.random(i));
            b.sprite(
                    "leaf",
                    i,
                    way.scale(-3.6 * b.random(i + 20)).add(b.round(i * 2.4, 0.2 + 0.7 * up, 0.5 * up)),
                    0.09,
                    i + up * 4.0F,
                    LEAF,
                    Mth.sin(melts * Mth.PI));
        }
    }

    private static void windDrawn(Brush b, FxEngine.Show s) {
        float grown = Brush.ease(b.since(0, 8)), gone = b.since(8, 10);
        Vec3 hand = MageFx.hand(b, s, false);
        for (int arm = 0; arm < 3; arm++) {
            int parts = 9;
            Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
            float[] alphas = new float[parts + 1];
            for (int i = 0; i <= parts; i++) {
                float share = i / (float) parts;
                double angle = arm * 2.094 + share * 3.2 + b.age * 0.35,
                        far = 2.1 * (1.0 - share) * (1.0 - 0.45 * grown) + 0.08;
                Vec3 at = hand.scale(share).add(b.round(angle, far, 0.15 + 0.5 * share));
                inner[i] = at;
                outer[i] = at.add(0.0, 0.26 * (1.0 - 0.5 * share), 0.0);
                alphas[i] = 0.85F * Mth.sin(share * Mth.PI) * grown * (1.0F - gone);
            }
            b.band("wind", inner, outer, alphas, WHITE, 2.0F, -b.age * 0.08F);
        }
        Strokes.dust(b, Vec3.ZERO, 2.2, 0.5, 10, 0.18, 0xCFE0D4, b.t, 30);
        gather(b, "mote", hand, 8, 1.2, 2.6, 0.04, WHITE, WIND, 1.0F - gone, 200);
    }

    static void tempestStands(Brush b, Vec3 middle, double size, float whole, float shown) {
        for (int ring = 0; ring < 3; ring++) {
            int parts = 14;
            Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
            float[] alphas = new float[parts + 1];
            for (int i = 0; i <= parts; i++) {
                float share = i / (float) parts;
                double angle = ring * 2.3 + share * 4.0 + whole * (0.26 - ring * 0.03),
                        up = 3.6 + ring * 1.25 + share * 0.8,
                        wide = size * (0.34 + 0.115 * up);
                inner[i] = middle.add(Math.cos(angle) * wide, up, Math.sin(angle) * wide);
                outer[i] = middle.add(Math.cos(angle) * wide * 1.07, up + 0.5, Math.sin(angle) * wide * 1.07);
                alphas[i] = Mth.sin(share * Mth.PI) * (0.65F - 0.12F * ring) * shown * Math.min(1.0F, whole / 14.0F);
            }
            b.band("wind", inner, outer, alphas, WHITE, 2.0F, whole * 0.03F);
        }
        for (int i = 0; i < b.many(9); i++) {
            float up = Mth.frac(b.random(i + 300) + whole * 0.014F);
            double angle = i * 0.7 + whole * 0.30, wide = size * (0.35 + 0.65 * up);
            Vec3 at = middle.add(Math.cos(angle) * wide, 0.3 + up * 5.2, Math.sin(angle) * wide);
            b.piece(
                    b.soil(middle),
                    at,
                    0.26F
                            * b.random(i + 320, 0.6F, 1.3F)
                            * shown
                            * Math.min(1.0F, Math.min(up * 6.0F, (1.0F - up) * 5.0F)),
                    b.tumble(i, 0.25F));
        }
    }

    private static void tempestBreaks(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float open = Brush.out(b.since(0, 10)), left = 1.0F - b.since(4, 12);
        for (int i = 0; i < 12; i++) {
            Vec3 way = b.round(i * 0.5236, 1.0, 0.55 + 0.5 * b.random(i)).normalize(),
                    at = new Vec3(0.0, 1.0 + 2.0 * b.random(i + 12), 0.0).add(way.scale(0.4 + reach * 1.05 * open));
            b.model("gale_arrow", null, 0, at, Brush.along(way), 1.2F, WHITE, left, true);
            b.strip("ray", at.subtract(way.scale(1.6)), at, 0.05, 0.0F, WIND, 0.0F, 0.85F * left);
        }
        for (int ring = 0; ring < 3; ring++) {
            float own = b.since(ring * 1.5F, 11.0F + ring * 1.5F);
            if (own > 0.0F && own < 1.0F) {
                b.level(
                        "thinring",
                        new Vec3(0.0, 0.5 + ring * 1.6 + own, 0.0),
                        reach * (0.35 + 0.6 * Brush.out(own)),
                        b.age * 0.1F,
                        WIND,
                        0.85F * (1.0F - own));
            }
        }
        b.ground(
                "shock",
                Vec3.ZERO,
                reach * Brush.out(b.since(0, 9)),
                0,
                0xDCE8E0,
                0.85F * (1.0F - b.since(2, 10)),
                false,
                0.005);
        Strokes.dust(b, Vec3.ZERO, 0.4, reach * 0.95, 20, 0.34, 0xCFD8C8, b.since(0, 18), 60);
        Strokes.shards(b, new Vec3(0.0, 2.2, 0.0), 12, 0.13, 0.20, 0.22F, b.age, 28.0F, 90);
        for (int i = 0; i < b.many(12); i++) {
            float own = b.since(4.0F * b.random(i), 18.0F + 12.0F * b.random(i));
            Vec3 at = b.round(i * 2.399 + own * 2.0, reach * (0.3 + 0.6 * own), 3.2 * (1.0 - own) + 0.1);
            b.sprite("leaf", i, at, 0.09, i + own * 7.0F, 0xB8E8C8, Mth.sin(own * Mth.PI));
        }
    }

    private static void flame(Brush b, Vec3 foot, double wide, double high, float frame, int color, float alpha) {
        Vec3 side = new Vec3(b.eye.z - foot.z, 0.0, foot.x - b.eye.x);
        b.standing(
                "flame",
                frame % 8.0F,
                foot,
                side.lengthSqr() < 1.0E-4
                        ? b.right.scale(wide)
                        : side.normalize().scale(wide),
                new Vec3(0.0, high, 0.0),
                color,
                alpha);
    }

    static void meteorWave(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float run = b.since(1, 18), front = 0.10F + 0.90F * (float) Math.pow(run, 0.82);
        double far = reach * front;
        if (run > 0.0F && run < 1.0F) {
            float tired = 1.0F - 0.55F * run, dies = 1.0F - b.since(15.5F, 18);
            int crests = Math.max(14, (int) (reach * 4.6));
            for (int i = 0; i < crests; i++) {
                double angle = i * 6.283 / crests;
                Vec3 at = b.round(angle, far * b.random(i + 700, 0.97F, 1.0F), 0.0);
                b.model(
                        "flame_crest",
                        "roll",
                        b.age + i * 1.7F,
                        at.add(0.0, b.floor(at), 0.0),
                        Brush.along(b.round(angle, 1.0, 0.0)),
                        2.9F * tired * b.random(i + 740, 0.85F, 1.12F),
                        WHITE,
                        dies,
                        true);
            }
            for (int row = 0; row < 3; row++) {
                double own = far - 0.30 - 0.60 * row;
                if (own <= 0.1) {
                    continue;
                }
                int count = Math.max(6, b.many(own * 6.283 / 0.62));
                for (int i = 0; i < count; i++) {
                    Vec3 at = b.round((i + 0.5 * row + 0.4 * b.random(i + row * 70 + 780)) * 6.283 / count, own, 0.0);
                    double high = (3.1 - 0.55 * row) * tired * b.random(i + row * 70 + 900, 0.66F, 1.12F);
                    flame(
                            b,
                            at.add(0.0, b.floor(at) - 0.08, 0.0),
                            1.05 * tired + 0.18,
                            high,
                            b.age * 0.8F + i * 1.9F + row,
                            row == 0 ? 0xFFF4D0 : row == 1 ? WHITE : 0xFFB890,
                            0.96F * dies);
                }
            }
            Strokes.ring(
                    b,
                    "light",
                    new Vec3(0.0, 0.12, 0.0),
                    Math.max(0.05, far - 0.9),
                    far,
                    0.0,
                    0xFFC060,
                    0.95F * dies,
                    8.0F,
                    0.0F);
            b.ground("ring", Vec3.ZERO, far, 0, 0xFFE0A0, 0.95F * dies, true, 0.012);
        }
        float cool = b.since(16, 64);
        b.ground("glow", Vec3.ZERO, far * (1.05 - 0.35 * cool), 0, 0xFF6010, 0.95F * (1.0F - cool), true, 0.008);
        b.ground(
                "cracks",
                Vec3.ZERO,
                Math.min(far, reach * 0.95),
                1,
                0xFF9038,
                0.95F * b.since(3, 9) * (1.0F - b.since(30, 74)),
                true,
                0.010);
        int flames = b.many(reach * 6.5);
        for (int i = 0; i < flames; i++) {
            double own = reach * 0.94 * Math.sqrt((i + 0.5) / flames);
            float lit = b.age - 2.0F - 15.0F * (float) Math.pow(own / reach, 1.2),
                    left = 1.0F - lit / (16.0F + 24.0F * b.random(i + 1000));
            if (lit > 0.0F && left > 0.0F) {
                Vec3 at = b.round(i * 2.399, own, 0.0);
                double high = (0.5 + 0.6 * b.random(i + 1040))
                        * Math.min(1.0F, left * 2.2F)
                        * (0.85 + 0.15 * Mth.sin(b.age * 0.7F + i));
                flame(
                        b,
                        at.add(0.0, b.floor(at), 0.0),
                        0.26 + 0.14 * b.random(i + 1080),
                        high,
                        b.age * 0.5F + i * 1.7F,
                        WHITE,
                        0.95F);
            }
        }
        float past = b.since(15, 36);
        for (int i = 0; i < b.many(reach * 4.0) && past > 0.0F && past < 1.0F; i++) {
            Vec3 at = b.round(i * 2.399, reach * (0.96 + 0.16 * Brush.out(past)), 0.0);
            b.dull(
                    "smoke",
                    1 + past * 6.0F,
                    at.add(0.0, b.floor(at) + 0.18 + 0.5 * past * b.random(i + 1120), 0.0),
                    0.35 + 0.35 * past,
                    i,
                    i % 3 == 0 ? 0x8A7E74 : ASH,
                    0.55F * (1.0F - past));
        }
    }

    private static void frostGathers(Brush b, FxEngine.Show s) {
        float grown = Brush.ease(b.since(0, 9)), gone = b.since(10, 13);
        Vec3 over = new Vec3(0.0, height(s) + 0.75, 0.0).add(b.ahead.scale(0.35));
        b.model(
                "frost_flake",
                null,
                0,
                over,
                b.facing().rotateZ(b.age * 0.12F),
                0.4F + 1.5F * grown + 0.9F * gone,
                WHITE,
                1.0F - gone,
                true);
        b.sprite("glow", 0, over, 0.3 + 0.7 * grown, 0.0F, ICE, 0.6F * (1.0F - gone));
        gather(b, "flake", over, 18, 2.2, 2.2, 0.08, WHITE, ICE, 1.0F - gone, 100);
        b.ground("frost", Vec3.ZERO, 1.9 * grown, 0, WHITE, 0.7F * grown * (1.0F - gone), false, 0.002);
        Strokes.star(b, over, 1.1, ICE, b.since(9, 13));
    }

    static void blizzardFreezes(Brush b, FxEngine.Show s) {
        double reach = s.size();
        int life = s.what().ticks() - trace(Fx.BLIZZARD);
        float freeze = Brush.out(b.since(life - 14, life - 6)), melts = Brush.ease(b.since(life, life + 19));
        for (int i = 0; i < 8; i++) {
            float born = 5.0F + i * 5.0F, own = b.age - born;
            if (own <= 0.0F || melts >= 1.0F) {
                continue;
            }
            double angle = i * 2.399 + 0.5 * b.random(i), far = reach * (0.40 + 0.48 * b.random(i + 10));
            Vec3 at = b.round(angle, far, 0.0);
            float size = b.random(i + 20, 0.60F, 1.05F) * (1.0F + 0.25F * freeze) * (1.0F - 0.55F * melts);
            b.model(
                    "ice_spire",
                    "grow",
                    own,
                    at.add(0.0, b.floor(at) - 0.7 * melts, 0.0),
                    new Quaternionf().rotationY(i * 1.9F),
                    size,
                    WHITE,
                    0.96F * (1.0F - melts * melts),
                    true);
            if (own < 8.0F) {
                Strokes.shards(b, at.add(0.0, b.floor(at) + 0.1, 0.0), 3, 0.06, 0.18, 0.10F, own, 8.0F, 60 + i * 11);
            }
        }
        if (freeze > 0.0F) {
            b.ground("frost", Vec3.ZERO, reach * freeze, 0, WHITE, 0.95F * (1.0F - melts), false, 0.006);
            b.ground("ring", Vec3.ZERO, reach * freeze, 0, ICE, 0.9F * (1.0F - b.since(life - 8, life)), true, 0.008);
            for (int i = 0; i < 18; i++) {
                Vec3 at = b.round(i * 0.349, reach * 0.96, 0.0), foot = at.add(0.0, b.floor(at), 0.0);
                b.strip(
                        "ray",
                        foot,
                        foot.add(0.0, 1.5 * Mth.sin(b.since(life - 10 + i % 3, life + 2 + i % 3) * Mth.PI), 0.0),
                        0.14,
                        0.0F,
                        i % 2 == 0 ? ICE : WHITE,
                        0.85F,
                        0.0F);
            }
        }
        for (int i = 0; i < b.many(14) && melts > 0.0F; i++) {
            float own = Mth.frac(melts * 1.6F + b.random(i + 40));
            Vec3 at = b.round(i * 2.399, reach * 0.8 * Math.sqrt(b.random(i + 60)), 0.15 + 0.9 * own);
            b.sprite("snow", i, at, 0.05, 0.0F, WHITE, Mth.sin(own * Mth.PI) * (1.0F - melts));
        }
    }

    static void wrathRing(Brush b, float shown, int beat, float flash) {
        double high = 10.2;
        for (int i = 0; i < 5; i++) {
            double from = i * 1.2566 + b.age * 0.05, to = from + 1.05;
            boolean lit = b.random(i + beat * 7 + 700) < 0.55F;
            if (lit) {
                b.bolt(
                        b.round(from, 6.2, high),
                        b.round(to, 6.2, high - 0.3 * b.random(i + beat)),
                        0.045,
                        0.55F,
                        1,
                        i * 37 + beat * 11,
                        SPARK,
                        STORM,
                        shown * (0.35F + 0.65F * flash));
            }
        }
        b.level("thinring", new Vec3(0.0, high - 0.4, 0.0), 6.2, b.age * 0.03F, STORM, 0.5F * shown);
    }

    static void lastBolt(Brush b, FxEngine.Show s) {
        Vec3 sky = s.to();
        float pillar = 1.0F - b.since(0, 9);
        if (pillar > 0.0F) {
            for (int i = 0; i < 4; i++) {
                double angle = i * 1.571 + b.age * 0.3;
                b.bolt(
                        sky.add(b.round(angle, 0.7, 0.0)),
                        b.round(angle + 0.8, 0.18, 0.1),
                        0.11 * pillar,
                        1.7F,
                        3,
                        1200 + i * 90,
                        WHITE,
                        STORM,
                        pillar);
            }
            b.strip("light", sky, Vec3.ZERO, 0.55 * pillar, 0.0F, 0xB8C4FF, 0.7F * pillar, 0.9F * pillar);
        }
        Strokes.star(b, new Vec3(0.0, 0.7, 0.0), 3.0, 0xD0D8FF, b.since(0, 7));
        b.ground(
                "cracks",
                Vec3.ZERO,
                2.2 * Brush.out(b.since(0, 4)),
                1,
                0x9CA8FF,
                0.95F * (1.0F - b.since(20, 44)),
                true,
                0.006);
        b.ground(
                "shock",
                Vec3.ZERO,
                2.6 * Brush.out(b.since(0, 9)),
                0,
                0xC8D0FF,
                0.95F * (1.0F - b.since(2, 10)),
                true,
                0.008);
        for (int i = 0; i < 7; i++) {
            int step = (int) (b.age / 3.0F);
            float left = 1.0F - b.since(14.0F + 3.0F * i, 24.0F + 3.0F * i);
            double angle = i * 0.898 + (b.random(i + step * 7) - 0.5) * 0.7;
            if (left > 0.0F && b.age > 5.0F && b.random(i + step * 13 + 40) < 0.7F) {
                Vec3 from = b.round(angle, 0.5 + 0.8 * b.random(i + step), 0.0),
                        to = b.round(angle + 0.3, 1.5 + 0.9 * b.random(i + step + 20), 0.0);
                b.bolt(
                        from.add(0.0, b.floor(from) + 0.08, 0.0),
                        to.add(0.0, b.floor(to) + 0.08, 0.0),
                        0.022,
                        0.28F,
                        0,
                        i * 57 + step,
                        SPARK,
                        STORM,
                        left);
            }
        }
    }

    static void shadowPool(Brush b, Vec3 under, float until) {
        float open = Brush.out(b.since(0, 7)), closes = Brush.ease(b.since(until, until + 12.0F));
        if (closes >= 1.0F) {
            return;
        }
        double wide = 2.0 * open * (1.0 - closes);
        b.from(under, there -> {
            there.ground("glow", Vec3.ZERO, wide * 1.15, 0, 0x0A0412, 0.95F, false, 0.003);
            there.ground("shade", Vec3.ZERO, wide, 0, 0x1C0C38, 0.95F, false, 0.005);
            Strokes.ring(
                    there,
                    "ray",
                    new Vec3(0.0, 0.05, 0.0),
                    wide * 0.93,
                    wide,
                    0.0,
                    0xA884F0,
                    0.8F * (1.0F - closes),
                    5.0F,
                    b.age * 0.05F);
            for (int i = 0; i < b.many(9); i++) {
                float own = Mth.frac(b.age * 0.05F + b.random(i + 900));
                Vec3 at = there.round(i * 2.399, wide * b.random(i + 920, 0.4F, 0.95F), 0.05 + 0.8 * own);
                there.sprite(
                        "wisp",
                        (b.age * 0.5F + i) % 8,
                        at,
                        0.16 * (1.0 - 0.5 * own),
                        0.0F,
                        SHADE,
                        0.7F * Mth.sin(own * Mth.PI) * open);
            }
        });
    }

    static void cutsStay(Brush b, Vec3 heart) {
        for (int side = -1; side <= 1; side += 2) {
            Vec3 way = b.right.scale(side * 0.95).add(0.0, 1.0, 0.0);
            Strokes.cut(b, heart, way, 3.1, 0.23, 0xA884F0, b.since(side < 0 ? 0 : 1, side < 0 ? 17 : 18));
        }
        b.ground(
                "shock",
                new Vec3(0.0, -heart.y, 0.0),
                2.4 * Brush.out(b.since(0, 9)),
                0,
                SHADE,
                0.9F * (1.0F - b.since(2, 10)),
                true,
                0.004);
        for (int i = 0; i < 10; i++) {
            float left = 1.0F - b.since(10.0F + 1.3F * i, 17.0F + 1.4F * i);
            if (left <= 0.0F) {
                continue;
            }
            double angle = i * 2.399;
            Vec3
                    way =
                            b.right
                                    .scale(Math.cos(angle))
                                    .add(0.0, Math.sin(angle), 0.0)
                                    .scale(0.75 + 0.5 * b.random(i + 60)),
                    at =
                            heart.add(b.right.scale((b.random(i + 70) - 0.5) * 0.5))
                                    .add(0.0, (b.random(i + 80) - 0.5) * 0.8, 0.0);
            b.strip("ray", at, at.add(way), 0.035 * left + 0.01, 0.0F, 0xE4D4FF, 0.95F * left, 0.0F);
            b.strip("ray", at, at.subtract(way), 0.035 * left + 0.01, 0.0F, 0xA884F0, 0.95F * left, 0.0F);
        }
    }

    static void plagueSkull(Brush b, double reach, int life) {
        float rise = Brush.ease(b.since(6, 20)), gone = Brush.ease(b.since(42, 58));
        if (rise > 0.0F && gone < 1.0F) {
            float size = 1.7F + 0.12F * (float) reach;
            Vec3 at = new Vec3(0.0, 1.0 + 2.5 * rise + 0.9 * gone + 0.08 * Mth.sin(b.age * 0.2F), 0.0);
            b.model(
                    "plague_skull",
                    "laugh",
                    Math.max(0.0F, b.age - 18.0F),
                    at,
                    b.facing().rotateY(0.25F * Mth.sin(b.age * 0.07F)),
                    size * (0.4F + 0.6F * rise) * (1.0F + 0.35F * gone),
                    WHITE,
                    0.82F * rise * (1.0F - gone),
                    true);
            for (int i = 0; i < b.many(12); i++) {
                float own = Mth.frac(b.age * 0.04F + b.random(i + 700));
                double angle = i * 2.399 + own;
                b.dull(
                        "smoke",
                        1 + own * 5.0F,
                        b.round(angle, (0.9 - 0.4 * own) * (1.0 + gone), 0.4 + at.y * own),
                        0.45 + 0.3 * own,
                        i,
                        i % 2 == 0 ? 0xA8B83C : 0x7E9C30,
                        0.5F * Mth.sin(own * Mth.PI) * rise * (1.0F - gone));
            }
        }
        float sour = b.since(20, 60) * (1.0F - b.since(life + 6, life + 30));
        for (int i = 0; i < 7; i++) {
            Vec3 at = b.round(i * 2.399, reach * (0.18 + 0.66 * Math.sqrt(b.random(i + 740))), 0.0);
            b.ground("scorch", at, 0.55 + 0.6 * b.random(i + 760), i, 0x6C8820, 0.8F * sour, false, 0.001 + 0.0007 * i);
            float bubble = Mth.frac(b.age * 0.035F + b.random(i + 780));
            b.sprite(
                    "mote",
                    1,
                    at.add(0.0, b.floor(at) + 0.05 + 0.35 * bubble, 0.0),
                    0.05 + 0.03 * bubble,
                    0.0F,
                    0xD0E860,
                    0.8F * sour * Mth.sin(bubble * Mth.PI));
        }
    }

    static void lotusScatters(Brush b, FxEngine.Show s) {
        double reach = Math.min(4.0, s.size());
        float bursts = b.since(36, 46);
        if (bursts <= 0.0F) {
            return;
        }
        Vec3 place = start(s);
        if (bursts < 1.0F) {
            b.level(
                    "ring",
                    new Vec3(0.0, 0.6, 0.0),
                    0.4 + reach * 0.9 * Brush.out(bursts),
                    b.age * 0.1F,
                    0xA884F0,
                    0.9F * (1.0F - bursts));
            Strokes.star(b, new Vec3(0.0, 1.0, 0.0), 1.5, 0xE4D4FF, b.since(36, 42));
        }
        for (int i = 0; i < b.many(34); i++) {
            Vec3 speed =
                    b.round(i * 2.399, reach / 26.0 * b.random(i + 40, 0.4F, 1.0F), 0.10 + 0.13 * b.random(i + 80));
            Vec3 at = b.thrown(new Vec3(0.0, 0.7, 0.0).add(place.scale(0.0)), speed, 0.022, b.age - 36.0F);
            float left = 1.0F - b.since(54.0F + 8.0F * b.random(i + 120), 62.0F + 8.0F * b.random(i + 120));
            b.sprite(
                    "petal",
                    i + (b.age < 56.0F ? b.age * 0.2F : 0.0F),
                    at,
                    0.11,
                    i + 0.6F * Mth.sin(b.age * 0.2F + i),
                    i % 3 == 0 ? 0xE4D4FF : 0xB890FF,
                    left);
        }
    }

    static void miracleBlossom(Brush b, double reach) {
        float opens = b.since(0, 16), gone = Brush.ease(b.since(20, 40));
        if (gone >= 1.0F) {
            return;
        }
        double high = 5.4 + 0.9 * gone;
        b.model(
                "light_blossom",
                "open",
                12.0F * Brush.ease(opens),
                new Vec3(0.0, high, 0.0),
                new Quaternionf().rotationY(b.age * 0.03F).rotateX(Mth.PI),
                7.5F * (0.35F + 0.65F * Brush.out(opens)) * (1.0F + 0.2F * gone),
                WHITE,
                0.88F * (1.0F - gone),
                true);
        b.level(
                "holy",
                new Vec3(0.0, high - 0.35, 0.0),
                reach * 0.5 * Brush.out(opens),
                -b.age * 0.02F,
                GOLD,
                0.7F * (1.0F - gone));
        Strokes.star(b, new Vec3(0.0, high, 0.0), 2.6, PALE, b.since(8, 18));
        for (int i = 0; i < b.many(20) && gone > 0.0F; i++) {
            Vec3 at = b.round(
                    i * 2.399, 1.0 + 2.6 * b.random(i + 1500) + 1.2 * gone, high - 1.6 * gone * b.random(i + 1540));
            b.sprite("petal", i, at, 0.18, i + gone * 3.0F, i % 2 == 0 ? 0xFFE9B0 : WHITE, Mth.sin(gone * Mth.PI));
        }
    }

    static void scales(Brush b, double reach, int life, float left) {
        float shown = Brush.ease(b.since(3, 13)) * left, weighed = b.since(6, life - 14);
        double high = 9.6 + 1.6 * (1.0F - Brush.ease(b.since(3, 13)));
        b.model(
                "judgment_scales",
                "weigh",
                40.0F * weighed,
                new Vec3(0.0, high, 0.0),
                b.facing(),
                2.6F,
                WHITE,
                0.95F * shown,
                true);
        b.level(
                "holy",
                new Vec3(0.0, high + 0.4, 0.0),
                Math.min(4.6, reach * 0.55),
                b.age * 0.02F,
                GOLD,
                0.75F * shown);
        b.sprite("glow", 0, new Vec3(0.0, high - 0.3, 0.0), 1.5, 0.0F, GOLD, 0.5F * shown);
    }

    static void lastRay(Brush b, Vec3 foot, float at) {
        float wide = Mth.clamp(at / 12.0F, 0.0F, 1.0F), left = 1.0F - Mth.clamp((at - 16.0F) / 23.0F, 0.0F, 1.0F);
        if (at < 0.0F || left <= 0.0F) {
            return;
        }
        if (wide < 1.0F) {
            float light = 1.0F - wide;
            b.strip(
                    "ray",
                    foot,
                    foot.add(0.0, 44.0, 0.0),
                    0.7 + 1.7 * Brush.out(wide),
                    0.0F,
                    0xFFE088,
                    0.75F * light,
                    0.45F * light);
            b.strip(
                    "ray",
                    foot,
                    foot.add(0.0, 44.0, 0.0),
                    0.35 + 0.7 * Brush.out(wide),
                    0.0F,
                    WHITE,
                    0.95F * light,
                    0.7F * light);
        }
        b.from(foot, there -> {
            there.ground(
                    "cracks",
                    Vec3.ZERO,
                    2.5 * Brush.out(Mth.clamp(at / 5.0F, 0.0F, 1.0F)),
                    2,
                    0xFFC040,
                    0.98F * left,
                    true,
                    0.010);
            there.ground("glow", Vec3.ZERO, 2.6, 0, 0xFFD060, 0.8F * left * left, true, 0.007);
            there.ground("ring", Vec3.ZERO, 0.5 + 2.3 * Brush.out(wide), 0, PALE, 0.95F * (1.0F - wide), true, 0.012);
            for (int i = 0; i < b.many(14); i++) {
                float own = Mth.frac(at * 0.045F + b.random(i + 800));
                Vec3 up = there.round(i * 2.399, 2.0 * Math.sqrt(b.random(i + 830)), 0.1 + 1.9 * own);
                there.sprite(
                        i % 3 == 0 ? "cross" : "mote",
                        i % 3 == 0 ? 1 : i,
                        up,
                        i % 3 == 0 ? 0.10 : 0.06,
                        0.0F,
                        i % 2 == 0 ? PALE : GOLD,
                        Mth.sin(own * Mth.PI) * left);
            }
        });
    }

    private static void darkGathers(Brush b, FxEngine.Show s) {
        float grown = Brush.ease(b.since(0, 9)), gone = b.since(10, 13);
        Vec3 over = MageFx.hand(b, s, false).add(0.0, 0.35, 0.0);
        boolean own = WeaponFx.ownEyes(s);
        double size = (own ? 0.16 : 0.34) * grown * (1.0 - gone);
        b.sprite("glow", 0, over, size * 2.6, 0.0F, VIOLET, 0.75F * grown * (1.0F - gone));
        for (int i = 0; i < 3; i++) {
            b.cloud("glow", 0, over, size * (1.5 - 0.3 * i), 0.0F, 0x020004, 0.98F * (1.0F - gone));
        }
        b.hoop("thinring", over, b.eye.subtract(over).normalize(), size * 1.25, LILAC, 0.9F * grown * (1.0F - gone));
        gather(
                b,
                "mote",
                over,
                own ? 8 : 18,
                own ? 0.9 : 1.9,
                3.4,
                own ? 0.025 : 0.05,
                LILAC,
                VIOLET,
                1.0F - gone,
                100);
        b.ground("glow", Vec3.ZERO, 1.9 * grown, 0, NIGHT, 0.85F * grown * (1.0F - gone), false, 0.002);
    }

    static void abyssReaches(Brush b, FxEngine.Show s) {
        double reach = s.size();
        int life = s.what().ticks() - trace(Fx.ABYSS);
        for (int slot = 0; slot < 6; slot++) {
            float round = 42.0F, began = 7.0F + slot * 6.5F, at = b.age - began;
            if (at < 0.0F) {
                continue;
            }
            int turn = (int) (at / round);
            float own = at - turn * round, born = began + turn * round, sinks = Math.min(24.0F, life - 9.0F - born);
            if (sinks < 8.0F || own > sinks + 12.0F) {
                continue;
            }
            double angle = slot * 1.047 + turn * 0.7 + 0.4 * b.random(slot + turn * 9),
                    far = reach * (0.42 + 0.40 * b.random(slot + turn * 11 + 30));
            Vec3 foot = b.round(angle, far, 0.0);
            float size = b.random(slot + turn * 5 + 60, 0.62F, 0.98F);
            boolean down = own > sinks;
            b.model(
                    "abyss_hand",
                    down ? "sink" : "reach",
                    down ? own - sinks : own,
                    foot.add(0.0, b.floor(foot) - 0.05, 0.0),
                    Brush.along(b.round(angle + 0.9 * (b.random(slot + turn) - 0.5), -1.0, 0.0)),
                    size,
                    WHITE,
                    1.0F,
                    false);
            float mouth = b.shownFrom(born, born + sinks + 10.0F, 4.0F);
            b.from(foot, there -> {
                there.ground("glow", Vec3.ZERO, 0.75 * size * mouth, 0, 0x020004, 0.95F * mouth, false, 0.012);
                there.ground("thinring", Vec3.ZERO, 0.62 * size * mouth, 0, LILAC, 0.8F * mouth, true, 0.016);
            });
        }
        float falls = b.since(life - 9, life), after = b.since(life, life + 26);
        if (falls > 0.0F && falls < 1.0F) {
            for (int i = 0; i < b.many(22); i++) {
                double angle = i * 2.399 + 2.0 * falls,
                        far = reach * 0.98 * (1.0 - Brush.in(falls)) * b.random(i + 500, 0.7F, 1.0F);
                Vec3 at = b.round(angle, far, 0.2 + 0.9 * falls * b.random(i + 530));
                b.strip(
                        "ray",
                        b.round(angle - 0.2, far + 0.9, at.y),
                        at,
                        0.05,
                        0.0F,
                        i % 2 == 0 ? LILAC : VIOLET,
                        0.0F,
                        0.95F * falls);
            }
            Strokes.ring(
                    b,
                    "ray",
                    new Vec3(0.0, 0.14, 0.0),
                    reach * (1.0 - Brush.in(falls)) * 0.95 + 0.05,
                    reach * (1.0 - Brush.in(falls)) + 0.1,
                    0.03,
                    LILAC,
                    0.95F,
                    4.0F,
                    -b.age * 0.1F);
            b.sprite("glow", 0, new Vec3(0.0, 0.6, 0.0), 0.9 * falls, 0.0F, LILAC, 0.9F * falls);
        }
        if (after > 0.0F) {
            Strokes.star(b, new Vec3(0.0, 0.7, 0.0), reach * 0.42, LILAC, b.since(life, life + 7));
            b.ground(
                    "shock",
                    Vec3.ZERO,
                    reach * 0.95 * Brush.out(b.since(life, life + 8)),
                    0,
                    VIOLET,
                    0.9F * (1.0F - b.since(life + 2, life + 9)),
                    true,
                    0.008);
            b.ground("scorch", Vec3.ZERO, reach * 0.6, 2, 0x3C2060, 0.85F * (1.0F - after), false, 0.003);
            b.ground("cracks", Vec3.ZERO, reach * 0.72, 3, VIOLET, 0.95F * (1.0F - after), true, 0.006);
            for (int i = 0; i < b.many(14); i++) {
                Vec3 at = b.round(
                        i * 2.399, reach * 0.6 * Math.sqrt(b.random(i + 560)), 0.1 + 1.6 * after * b.random(i + 590));
                b.sprite("mote", i, at, 0.06, 0.0F, i % 2 == 0 ? LILAC : VIOLET, Mth.sin(after * Mth.PI));
            }
        }
    }
}
