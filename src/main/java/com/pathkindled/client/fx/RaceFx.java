package com.pathkindled.client.fx;

import com.pathkindled.kit.Fx;
import com.pathkindled.race.Race;
import com.pathkindled.race.Races;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class RaceFx {
    private static final int WHITE = 0xFFFFFF,
            VIOLET = 0xB47CFF,
            NIGHT = 0x1A1028,
            COIN = 0xFFD860,
            MANA = 0x5CECF8,
            DUST = 0xB8A284,
            FIRE = 0xFF7A28,
            EMBER = 0xFFB050,
            DEW = 0x9CFFE8,
            ROSE = 0xFFB0DC,
            GOLD = 0xFFF0B0,
            BLOOD = 0xE02030;

    private RaceFx() {}

    static void scenes() {
        FxEngine.scene(Fx.SHADOW_VEIL, RaceFx::veil);
        FxEngine.scene(Fx.SCAMPER, RaceFx::scamper);
        FxEngine.scene(Fx.MANA_SPARK, RaceFx::manaSpark);
        FxEngine.scene(Fx.EARTHSHAKE, RaceFx::earthshake);
        FxEngine.scene(Fx.ROCK_TORN, RaceFx::rockTorn);
        FxEngine.scene(Fx.ROCK_BREAKS, RaceFx::rockBreaks);
        FxEngine.scene(Fx.WRATH_WAKES, RaceFx::wrathWakes);
        FxEngine.scene(Fx.DEMONS_WRATH, RaceFx::wrath);
        FxEngine.eachTick(
                Fx.DEMONS_WRATH,
                (what, age) -> Minecraft.getInstance().level.getEntity(what.entity()) instanceof Player player
                        && player.isAlive()
                        && Races.is(player, Race.DEMON));
        FxEngine.scene(Fx.FAIRY_DUST, RaceFx::fairyDust);
        FxEngine.scene(Fx.DUSTED, RaceFx::dusted);
        FxEngine.scene(Fx.SEARING, RaceFx::searing);
        FxEngine.scene(Fx.BLOOD_PRICE, RaceFx::bloodPrice);
    }

    private static double tall(Entity on) {
        return on == null ? 1.8 : on.getBbHeight();
    }

    private static float body(FxEngine.Show s) {
        return s.on() instanceof LivingEntity living
                ? Mth.rotLerp(s.partial(), living.yBodyRotO, living.yBodyRot)
                : s.what().yaw();
    }

    private static boolean within(FxEngine.Show s) {
        Minecraft minecraft = Minecraft.getInstance();
        return s.on() != null
                && minecraft.getCameraEntity() == s.on()
                && minecraft.options.getCameraType().isFirstPerson();
    }

    private static void veil(Brush b, FxEngine.Show s) {
        double big = s.size();
        float shut = Brush.ease(b.since(9, 19)), gone = b.since(18, 28);
        for (int i = 0; i < 3; i++) {
            b.ground(
                    "shade",
                    Vec3.ZERO,
                    big * (1.7 - 0.35 * i) * Brush.out(b.since(0, 6)),
                    i,
                    NIGHT,
                    0.8F * (1.0F - b.since(14, 32)),
                    false,
                    0.004 * i);
        }
        for (int i = 0; i < 9; i++) {
            float own = b.since(i * 0.7F, 15 + i * 0.7F);
            double angle = i * 2.4 + b.age * (0.20 + 0.22 * shut), reach = big * Mth.lerp(shut, 1.15 - 0.03 * i, 0.30);
            Vec3 inward = b.round(angle, -1.0, 0.0),
                    at = b.round(angle, reach, big * (0.15 + 1.75 * Brush.out(own) * (0.35 + 0.65 * (i % 3) / 2.0)));
            b.model(
                    "shadow_rag",
                    null,
                    0,
                    at,
                    Brush.along(inward).rotateZ(0.25F * Mth.sin(b.age * 0.3F + i)),
                    (float) big * 0.62F * Math.min(1.0F, own * 3.0F) * (1.0F - gone),
                    WHITE,
                    1.0F - gone,
                    false);
        }
        for (int i = 0; i < b.many(12); i++) {
            float own = b.since(14 + b.random(i) * 4.0F, 28 + b.random(i) * 6.0F);
            Vec3 at = b.round(
                    i * 0.7, big * (0.25 + 0.75 * Brush.out(own)), big * (0.2 + 1.5 * b.random(i + 20) + 0.3 * own));
            b.dull(
                    "smoke",
                    own * 7.9F,
                    at,
                    big * (0.28 + 0.30 * own),
                    i,
                    NIGHT,
                    0.85F * Math.min(1.0F, own * 6.0F) * (1.0F - own));
        }
        for (int i = 0; i < b.many(14); i++) {
            float own = b.since(4 + b.random(i + 40) * 12.0F, 18 + b.random(i + 40) * 14.0F);
            b.sprite(
                    "mote",
                    i % 4,
                    b.round(i * 1.9 + own, big * (0.9 - 0.5 * own), big * (0.1 + 1.9 * own)),
                    0.05,
                    0.0F,
                    VIOLET,
                    own <= 0.0F ? 0.0F : 1.0F - own);
        }
    }

    private static void scamper(Brush b, FxEngine.Show s) {
        double big = s.size(), length = s.to().length();
        Vec3 way = length < 0.1 ? b.ahead : s.to().normalize(), side = new Vec3(-way.z, 0.0, way.x);
        Strokes.dust(b, Vec3.ZERO, 0.1, 1.3 * big, 12, 0.26 * big, DUST, b.since(0, 14), 3);
        int steps = Math.max(2, (int) (length * 1.5));
        for (int i = 0; i < steps; i++) {
            float u = (i + 0.5F) / steps;
            Vec3 at = s.to().scale(u).add(side.scale(i % 2 == 0 ? 0.16 * big : -0.16 * big));
            Strokes.dust(
                    b, at, 0.05, 0.45 * big, 4, 0.15 * big, DUST, b.since(1 + u * 5.0F, 11 + u * 5.0F), 60 + i * 7);
        }
        float run = Brush.out(b.since(0, 6)), fades = b.since(4, 12);
        for (int i = 0; i < 4; i++) {
            Vec3 off = side.scale((b.random(i) - 0.5) * 0.7 * big).add(0.0, big * (0.35 + 0.35 * i), 0.0);
            b.strip(
                    "streak",
                    off.add(s.to().scale(Math.max(0.0, run - 0.55))),
                    off.add(s.to().scale(run)),
                    0.05 * big,
                    0.0F,
                    0xE8F0C0,
                    0.0F,
                    0.75F * (1.0F - fades));
        }
        for (int i = 0; i < 6; i++) {
            float at = b.age - i * 0.8F;
            if (at <= 0.0F) {
                continue;
            }
            Vec3 from = s.to().scale(i / 7.0).add(0.0, 0.7 * big, 0.0);
            Vec3 place = b.thrown(
                    from,
                    side.scale((i % 2 == 0 ? 1 : -1) * b.random(i + 9, 0.03F, 0.09F))
                            .add(way.scale(-0.03))
                            .add(0.0, b.random(i + 18, 0.16F, 0.26F), 0.0),
                    0.045,
                    at);
            float left = Mth.clamp((24.0F - b.age) / 5.0F, 0.0F, 1.0F);
            boolean lies = at > 15.0F;
            Quaternionf turn = lies
                    ? new Quaternionf().rotationX(Mth.HALF_PI).rotateZ(i)
                    : new Quaternionf().rotationY(i).rotateX(at * 0.7F);
            b.model("trick_coin", null, 0, place.add(0.0, 0.06, 0.0), turn, 0.30F * left, WHITE, 1.0F, false);
            if (!lies && (int) (at * 0.7F / Math.PI + 0.5F) % 2 == 0) {
                b.sprite("spark", 0, place, 0.13, at, COIN, 0.8F * Math.abs(Mth.sin(at * 0.7F)));
            }
        }
    }

    private static void manaSpark(Brush b, FxEngine.Show s) {
        double big = s.size(), high = tall(s.on());
        Vec3 look = s.on() == null ? b.ahead : s.on().getViewVector(s.partial());
        Vec3 at = within(s)
                ? new Vec3(0.0, high * 0.92 + 0.42, 0.0).add(look.x * 1.5, look.y * 1.5, look.z * 1.5)
                : new Vec3(0.0, high + 0.55 * big, 0.0);
        float born = Brush.out(b.since(0, 5)),
                pops = b.since(18, 24),
                size =
                        born
                                * (1.0F + 0.25F * Mth.sin(Math.min(1.0F, b.since(17, 21)) * Mth.PI))
                                * (1.0F - b.since(22, 28));
        Quaternionf turn = Brush.along(b.eye.subtract(at));
        b.model("mana_dial", "back", b.age, at, turn, (float) (0.85F * big) * size, WHITE, 1.0F, false);
        b.sprite("glow", 0, at, 0.75 * big * size, 0.0F, MANA, 0.35F + 0.35F * Mth.sin(pops * Mth.PI));
        if (pops > 0.0F && pops < 1.0F) {
            b.sprite("ring", 0, at, big * (0.4 + 0.9 * Brush.out(pops)), b.age * 0.2F, MANA, 0.9F * (1.0F - pops));
            for (int i = 0; i < 4; i++) {
                b.bolt(
                        at.add(b.across(turn, i * 1.571 + 0.6, 0.35 * big)),
                        at.add(b.across(turn, i * 1.571 + 0.9, 1.1 * big)),
                        0.014,
                        0.18F,
                        0,
                        5 + i,
                        WHITE,
                        MANA,
                        1.0F - pops);
            }
        }
        Vec3 heart = new Vec3(0.0, high * 0.62, 0.0);
        for (int i = 0; i < 10; i++) {
            float own = b.since(17 + i * 0.6F, 25 + i * 0.6F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 swing = b.round(i * 0.63 + own * 4.0, 0.55 * big * Mth.sin(own * Mth.PI), 0.0);
                b.sprite(
                        "mote",
                        i % 4,
                        at.lerp(heart, Brush.in(own)).add(swing),
                        0.07,
                        0.0F,
                        i % 3 == 0 ? WHITE : MANA,
                        1.0F);
            }
        }
        float takes = b.since(23, 30);
        Strokes.star(b, heart, 0.55 * big, MANA, takes > 0.0F ? takes : -1.0F);
    }

    private static void earthshake(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float sinks = b.since(30, 45);
        b.ground(
                "cracks",
                Vec3.ZERO,
                reach * Brush.out(b.since(0, 7)),
                0,
                WHITE,
                0.95F * (1.0F - b.since(32, 46)),
                false,
                0.0);
        b.ground(
                "crater",
                Vec3.ZERO,
                1.5 * Brush.out(b.since(0, 3)),
                1,
                WHITE,
                0.9F * (1.0F - b.since(32, 46)),
                false,
                0.006);
        for (int ring = 0; ring < 2; ring++) {
            float wave = b.since(1 + ring * 4.0F, 13 + ring * 4.0F);
            b.ground(
                    "shock",
                    Vec3.ZERO,
                    Mth.lerp(Brush.out(wave), 0.8, reach * (ring == 0 ? 1.0 : 1.15)),
                    ring,
                    DUST,
                    wave <= 0.0F ? 0.0F : 0.9F * (1.0F - wave),
                    false,
                    0.01 + 0.004 * ring);
            int slabs = ring == 0 ? 6 : 10;
            double at = reach * (ring == 0 ? 0.40 : 0.78);
            for (int i = 0; i < slabs; i++) {
                float comes = b.age - 1.5F - ring * 3.5F - b.random(i + ring * 20) * 1.5F;
                if (comes <= 0.0F) {
                    continue;
                }
                double angle = (i + 0.35 * (b.random(i + 40 + ring * 20) - 0.5) + ring * 0.5) * 6.2832 / slabs;
                Vec3 foot = b.round(angle, at, 0.0), outward = b.round(angle, 1.0, 0.0);
                float
                        up =
                                comes < 4.0F
                                        ? 1.12F * Brush.out(comes / 4.0F)
                                        : 1.0F + 0.12F * (1.0F - Brush.ease((comes - 4.0F) / 3.0F)),
                        size = (ring == 0 ? 0.8F : 1.05F) * b.random(i + 60 + ring * 20, 0.8F, 1.2F);
                up -= 1.25F * Brush.in(sinks);
                b.model(
                        "earth_slab",
                        null,
                        0,
                        foot.add(0.0, b.floor(foot) - 1.15 * size * (1.0F - up), 0.0),
                        Brush.along(outward.scale(-1.0)).rotateX(0.35F * (1.0F - Math.min(1.0F, up))),
                        size,
                        WHITE,
                        1.0F,
                        false);
                Strokes.dust(b, foot, 0.1, 0.8, 3, 0.24, DUST, comes / 14.0F, 100 + i * 5 + ring * 90);
            }
        }
        Strokes.blocks(b, reach * 0.60, 12, 0.7, 0.34F, b.age - 3.0F, 15.0F, 210);
        Strokes.blocks(b, reach * 0.98, 16, 0.45, 0.26F, b.age - 6.5F, 13.0F, 260);
        Strokes.shards(b, Vec3.ZERO, 14, 0.17, 0.30, 0.18F, b.age, 34.0F, 320);
        Strokes.dust(b, Vec3.ZERO, 0.4, reach * 0.9, 22, 0.42, DUST, b.since(1, 22), 360);
    }

    private static void rockTorn(Brush b, FxEngine.Show s) {
        double big = s.size();
        Vec3 hole = b.ahead.scale(0.9 * big);
        b.ground("crater", hole, 0.95 * big, 0, WHITE, 0.95F * (1.0F - b.since(16, 26)), false, 0.0);
        Strokes.shards(b, hole.add(0.0, 0.1, 0.0), 12, 0.11, 0.30, 0.20F * (float) big, b.age, 25.0F, 10);
        Strokes.dust(b, hole, 0.2, 1.3 * big, 12, 0.30 * big, DUST, b.since(0, 16), 60);
        for (int i = 0; i < 5; i++) {
            Vec3 at = b.thrown(
                    hole.add(0.0, 1.5 * big, 0.0),
                    b.ahead
                            .scale(0.10 + 0.05 * i)
                            .add((b.random(i) - 0.5) * 0.08, 0.10, (b.random(i + 9) - 0.5) * 0.08),
                    0.05,
                    b.age);
            b.piece(
                    b.soil(hole),
                    at.add(0.0, 0.05, 0.0),
                    0.13F * Mth.clamp((24.0F - b.age) / 6.0F, 0.0F, 1.0F),
                    b.tumble(i, 0.3F));
        }
    }

    private static void rockBreaks(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float gone = b.since(32, 44);
        b.ground("cracks", Vec3.ZERO, reach * Brush.out(b.since(0, 4)), 0, WHITE, 0.95F * (1.0F - gone), false, 0.0);
        b.ground(
                "shock",
                Vec3.ZERO,
                reach * (0.35 + 0.75 * Brush.out(b.since(0, 10))),
                0,
                DUST,
                0.9F * (1.0F - b.since(1, 11)),
                false,
                0.01);
        b.sprite("glow", 0, new Vec3(0.0, 0.5, 0.0), 1.1, 0.0F, 0xFFE8C0, 0.55F * (1.0F - b.since(0, 5)));
        for (int i = 0; i < 9; i++) {
            Vec3 speed = b.round(
                    i * 0.698 + b.random(i) * 0.5, b.random(i + 20, 0.09F, 0.22F), b.random(i + 40, 0.18F, 0.40F));
            Vec3 at = b.thrown(new Vec3(0.0, 0.45, 0.0), speed, 0.05, b.age);
            float size = b.random(i + 60, 0.22F, 0.50F) * (1.0F - b.since(34, 44));
            b.model(
                    "torn_rock",
                    null,
                    0,
                    at.add(0.0, size * 0.35, 0.0),
                    b.tumble(i, b.age < 16.0F ? 0.4F : 0.0F),
                    size,
                    WHITE,
                    1.0F,
                    false);
        }
        Strokes.blocks(b, reach * 0.7, 10, 0.6, 0.30F, b.age - 1.0F, 14.0F, 90);
        Strokes.shards(b, Vec3.ZERO, 12, 0.18, 0.34, 0.15F, b.age, 32.0F, 140);
        Strokes.dust(b, Vec3.ZERO, 0.3, reach * 1.1, 18, 0.46, DUST, b.since(0, 22), 180);
        for (int i = 0; i < b.many(5); i++) {
            float own = b.since(1 + i, 20 + i * 2.0F);
            b.dull(
                    "smoke",
                    own * 7.9F,
                    new Vec3((b.random(i + 230) - 0.5) * reach, 0.4 + 1.3 * own, (b.random(i + 240) - 0.5) * reach),
                    0.5 + 0.5 * own,
                    i,
                    DUST,
                    0.6F * Math.min(1.0F, own * 5.0F) * (1.0F - own));
        }
    }

    private static Vec3 shard(FxEngine.Show s, int index, double big, float age) {
        float yaw = body(s);
        Vec3 back = Vec3.directionFromRotation(0.0F, yaw).scale(-1.0),
                right = Vec3.directionFromRotation(0.0F, yaw + 90.0F);
        double angle = (index - 2) * 0.62, beat = 0.04 * Mth.sin(age * 0.13F + index * 1.7F);
        return back.scale((0.50 + 0.05 * Math.abs(index - 2)) * big)
                .add(right.scale(Math.sin(angle) * (0.86 + beat) * big))
                .add(0.0, tall(s.on()) * 0.74 + (Math.cos(angle) * (0.86 + beat) - 0.30) * big, 0.0);
    }

    private static Quaternionf shardTurn(FxEngine.Show s, int index) {
        return Brush.along(Vec3.directionFromRotation(0.0F, body(s))).rotateZ(-(index - 2) * 0.62F);
    }

    private static void licks(
            Brush b, Vec3 foot, int count, double wide, double high, double size, float alpha, int salt) {
        if (alpha <= 0.02F) {
            return;
        }
        for (int i = 0; i < b.many(count); i++) {
            float round = b.age / 11.0F + b.random(salt + i), own = Mth.frac(round);
            int lap = salt + i * 31 + Mth.floor(round) * 7;
            double angle = b.random(lap) * 6.283, out = wide * Math.sqrt(b.random(lap + 3));
            b.sprite(
                    "flame",
                    (b.age * 0.7F + i) % 8.0F,
                    foot.add(b.round(angle, out, size * 0.8 + high * own)),
                    size * (1.0 - 0.4 * own),
                    0.0F,
                    own < 0.3F ? 0xFFE0A0 : own < 0.65F ? 0xFFA040 : 0xE84A18,
                    alpha * Math.min(1.0F, own * 6.0F) * (1.0F - own));
        }
    }

    private static void wrathWakes(Brush b, FxEngine.Show s) {
        double big = s.size();
        float burns = b.shownFrom(0, 30, 5);
        b.ground(
                "cracks",
                Vec3.ZERO,
                1.9 * big * Brush.out(b.since(0, 6)),
                0,
                FIRE,
                (0.8F + 0.2F * Mth.sin(b.age * 0.7F)) * (1.0F - b.since(26, 40)),
                true,
                0.0);
        b.ground(
                "ring",
                Vec3.ZERO,
                big * (0.5 + 1.9 * Brush.out(b.since(1, 12))),
                1,
                EMBER,
                b.age < 1.0F ? 0.0F : 0.95F * (1.0F - b.since(2, 14)),
                true,
                0.01);
        int tongues = 14;
        for (int i = 0; i < tongues; i++) {
            Vec3 foot = b.round(i * 6.2832 / tongues, 1.15 * big, 0.0);
            licks(b, foot.add(0.0, b.floor(foot), 0.0), 2, 0.12, 0.9 * big, 0.26 * big, burns, i * 13);
        }
        b.sprite(
                "glow",
                0,
                new Vec3(0.0, 0.9 * big, 0.0),
                1.6 * big,
                0.0F,
                FIRE,
                0.5F * burns * (within(s) ? 0.3F : 1.0F));
        for (int i = 0; i < 5; i++) {
            float up = Brush.out(b.since(2 + i, 9 + i)), goes = Brush.ease(b.since(12 + i, 22 + i));
            if (up <= 0.0F || within(s) && goes >= 1.0F) {
                continue;
            }
            Vec3 out = b.round(i * 1.2566 + 0.3, 1.2 * big, -0.7 + 1.5 * big * up);
            Quaternionf turn = new Quaternionf()
                    .rotationY(i * 1.3F + b.age * 0.2F * (1.0F - goes))
                    .slerp(shardTurn(s, i), goes);
            b.model(
                    "wrath_shard",
                    null,
                    0,
                    out.lerp(shard(s, i, big, b.age), goes),
                    turn,
                    (float) big * 0.95F,
                    WHITE,
                    b.since(33, 40) >= 1.0F ? 0.0F : 1.0F,
                    false);
        }
        Strokes.shards(b, Vec3.ZERO, 8, 0.12, 0.26, 0.13F, b.age - 1.0F, 26.0F, 400);
        Strokes.sparks(
                b, new Vec3(0.0, 0.3, 0.0), new Vec3(0.0, 1.0, 0.0), 16, 1.9 * big, 1.6, EMBER, b.since(2, 16), 440);
    }

    private static void wrath(Brush b, FxEngine.Show s) {
        double big = s.size();
        float
                there =
                        b.since(30, 38)
                                * (1.0F
                                        - b.since(
                                                s.what().ticks() - 12, s.what().ticks())),
                beat = 0.5F + 0.5F * Mth.sin(b.age * 0.22F);
        if (there <= 0.0F) {
            return;
        }
        b.ground(
                "ring",
                Vec3.ZERO,
                0.75 * big,
                (int) (b.age / 5.0F) % 4,
                FIRE,
                (0.35F + 0.25F * beat) * there,
                true,
                0.0);
        if (!within(s)) {
            for (int i = 0; i < 5; i++) {
                Vec3 at = shard(s, i, big, b.age);
                b.model("wrath_shard", null, 0, at, shardTurn(s, i), (float) big * 0.95F * there, WHITE, 1.0F, false);
                b.sprite("glow", 0, at, 0.32 * big, 0.0F, FIRE, (0.25F + 0.20F * beat) * there);
            }
            licks(b, new Vec3(0.0, 0.1, 0.0), 4, 0.35 * big, 0.5 * big, 0.12 * big, 0.8F * there, 7);
        }
        for (int i = 0; i < b.many(7); i++) {
            float round = b.age / 26.0F + b.random(i + 50), own = Mth.frac(round);
            int lap = i * 17 + Mth.floor(round) * 5;
            Vec3 at = b.round(b.random(lap) * 6.283, (0.35 + 0.45 * b.random(lap + 1)) * big, 0.1 + 2.1 * big * own);
            b.sprite(
                    "ember",
                    i % 4,
                    at.add(0.08 * Mth.sin(own * 7.0F + i), 0.0, 0.0),
                    0.05,
                    0.0F,
                    EMBER,
                    there * (1.0F - own) * Math.min(1.0F, own * 6.0F));
        }
    }

    private static void fairyDust(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float shuts = b.since(38, 50), left = 1.0F - Brush.in(shuts);
        b.ground(
                "thinring",
                Vec3.ZERO,
                reach * Brush.out(b.since(3, 16)),
                0,
                DEW,
                b.age < 3.0F ? 0.0F : 0.85F * (1.0F - b.since(12, 26)),
                true,
                0.0);
        b.ground("thinring", Vec3.ZERO, 0.42 * reach * Brush.out(b.since(1, 9)), 1, ROSE, 0.75F * left, true, 0.006);
        b.model(
                "fairy_bloom",
                "open",
                b.age,
                new Vec3(0.0, b.floor(Vec3.ZERO) + 0.05, 0.0),
                new Quaternionf().rotationY(b.age * 0.02F),
                1.9F * Brush.out(b.since(0, 5)) * left,
                WHITE,
                0.95F,
                true);
        int small = 11;
        for (int i = 0; i < small; i++) {
            float at = b.age - 5.0F - b.random(i) * 7.0F;
            if (at <= 0.0F) {
                continue;
            }
            Vec3 foot =
                    b.round(i * 6.2832 / small + b.random(i + 10) * 0.5, reach * b.random(i + 20, 0.40F, 0.86F), 0.0);
            b.model(
                    "fairy_bloom",
                    "open",
                    at,
                    foot.add(0.0, b.floor(foot) + 0.04, 0.0),
                    new Quaternionf().rotationY(i),
                    b.random(i + 30, 0.55F, 0.95F) * Brush.out(at / 5.0F) * left,
                    WHITE,
                    0.95F,
                    true);
        }
        for (int i = 0; i < b.many(70); i++) {
            float at = b.since(2 + b.random(i + 40) * 8.0F, 28 + b.random(i + 40) * 22.0F);
            if (at <= 0.0F || at >= 1.0F) {
                continue;
            }
            double out = reach * Math.sqrt(b.random(i + 120)) * Brush.out(at * 1.8F),
                    high = 0.2 + b.random(i + 200, 1.6F, 3.0F) * Mth.sin((float) Math.pow(at, 0.6) * Mth.PI);
            Vec3 place = b.round(b.random(i + 280) * 6.283 + 0.5 * at, out, high);
            float blink = 0.6F + 0.4F * Mth.sin(b.age * 0.9F + i);
            b.sprite(
                    i % 5 == 0 ? "spark" : "mote",
                    i % 4,
                    place,
                    i % 5 == 0 ? 0.10 : 0.055,
                    i,
                    i % 3 == 0 ? ROSE : i % 3 == 1 ? DEW : GOLD,
                    blink * Math.min(1.0F, (1.0F - at) * 3.0F));
        }
        for (int i = 0; i < b.many(10); i++) {
            float own = b.since(6 + i, 34 + i);
            Vec3 at = b.round(i * 0.9 + own * 1.4, reach * (0.2 + 0.5 * own), 2.2 * (1.0 - own) + 0.1);
            b.sprite(
                    "petal",
                    (b.age * 0.3F + i) % 6.0F,
                    at,
                    0.10,
                    b.age * 0.1F + i,
                    0xFFD8EC,
                    own <= 0.0F ? 0.0F : Math.min(1.0F, (1.0F - own) * 4.0F));
        }
    }

    private static void dusted(Brush b, FxEngine.Show s) {
        double big = s.size(), high = tall(s.on());
        float there = 1.0F - b.since(s.what().ticks() - 20, s.what().ticks());
        if (!within(s) || b.age < 16.0F) {
            Strokes.star(b, new Vec3(0.0, high * 0.6, 0.0), 0.5 * big, DEW, b.since(2, 14));
        }
        boolean glides = s.on() != null && !s.on().onGround();
        for (int i = 0; i < b.many(glides ? 16 : 7); i++) {
            float round = b.age / 22.0F + b.random(i), own = Mth.frac(round);
            int lap = i * 13 + Mth.floor(round) * 3;
            Vec3 at = b.round(
                    b.random(lap) * 6.283,
                    (0.25 + 0.35 * b.random(lap + 1)) * big,
                    glides ? 0.5 * big - 1.3 * own : high * (0.9 - 0.85 * own));
            b.sprite(
                    i % 4 == 0 ? "spark" : "mote",
                    i % 4,
                    at,
                    i % 4 == 0 ? 0.08 : 0.045,
                    i,
                    i % 3 == 0 ? ROSE : i % 3 == 1 ? DEW : GOLD,
                    there * Mth.sin(own * Mth.PI));
        }
    }

    private static void searing(Brush b, FxEngine.Show s) {
        double big = s.size(), high = tall(s.on());
        for (int i = 0; i < b.many(9); i++) {
            float own = b.since(b.random(i) * 6.0F, 13 + b.random(i) * 8.0F);
            Vec3 at = b.round(i * 0.75, 0.32 * big + 0.25 * own, high * (0.25 + 0.65 * b.random(i + 20)) + 0.8 * own);
            b.dull(
                    "smoke",
                    own * 7.9F,
                    at,
                    big * (0.14 + 0.24 * own),
                    i,
                    0xF0F4F8,
                    0.65F * Math.min(1.0F, own * 6.0F) * (1.0F - own));
        }
        for (int i = 0; i < b.many(6); i++) {
            float own = b.since(b.random(i + 40) * 5.0F, 7 + b.random(i + 40) * 6.0F);
            b.sprite(
                    "ember",
                    i % 4,
                    b.round(i * 1.05 + 0.4, 0.30 * big, high * (0.3 + 0.6 * b.random(i + 60))),
                    0.07,
                    0.0F,
                    FIRE,
                    own <= 0.0F ? 0.0F : 1.0F - own);
        }
    }

    private static void bloodPrice(Brush b, FxEngine.Show s) {
        double big = s.size(), high = tall(s.on());
        Vec3 heart = new Vec3(0.0, high * 0.70, 0.0),
                hand = MageFx.hand(b, s, true).add(0.0, 0.18 * big, 0.0);
        int drops = Mth.clamp(s.amount(), 1, 5);
        boolean own = within(s);
        double size = big * (own ? 0.13 : 0.55), apart = big * (own ? 0.16 : 0.62);
        if (own) {
            heart = hand.add(0.0, -0.55 * big, 0.0);
        }
        for (int i = 0; i < drops; i++) {
            float goes = b.since(i * 1.2F, 13 + i * 1.2F);
            if (goes <= 0.0F || goes >= 1.0F) {
                continue;
            }
            float out = Brush.out(goes * 2.0F), in = Brush.ease((goes - 0.45F) / 0.55F);
            Vec3 wide = heart.add(b.round((i - (drops - 1) / 2.0) * 0.8, apart, 0.2 * apart * Mth.sin(i * 2.0F)));
            Vec3 at = heart.lerp(wide, out).lerp(hand, in);
            b.model(
                    "blood_shard",
                    null,
                    0,
                    at,
                    new Quaternionf().rotationY(b.age * 0.35F + i),
                    (float) size * Math.min(1.0F, goes * 5.0F) * (1.0F - 0.5F * in),
                    WHITE,
                    1.0F,
                    true);
            b.sprite("glow", 0, at, 0.35 * size, 0.0F, BLOOD, 0.6F);
            if (goes < 0.5F) {
                b.strip("ribbon", heart, at, 0.06 * size, b.age * 0.1F, BLOOD, 0.0F, 0.8F * (1.0F - goes * 2.0F));
            }
        }
        float burns = b.since(11, 24);
        if (burns > 0.0F && !own) {
            b.sprite("ring", 0, heart, big * (0.12 + 0.30 * burns), 0.0F, BLOOD, 0.5F * (1.0F - burns));
        }
        licks(b, hand, 3, 0.06, (own ? 0.15 : 0.35) * big, (own ? 0.05 : 0.10) * big, b.shownFrom(9, 22, 4), 90);
    }
}
