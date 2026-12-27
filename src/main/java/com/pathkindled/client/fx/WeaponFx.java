package com.pathkindled.client.fx;

import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.motion.MotionPlayer;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class WeaponFx {
    private static final int WHITE = 0xFFFFFF,
            STEEL = 0xE4ECF6,
            SPARK = 0xFFD890,
            GOLD = 0xFFD060,
            DUST = 0xB0A898,
            SHADE = 0xA878FF,
            WIND = 0xD8ECFF,
            JADE = 0x70F0DC,
            FIRE = 0xFFA040,
            ARCANE = 0xB070FF,
            PALE = 0xE4CCFF,
            INK = 0x58A8F0,
            LETTER = 0xC0ECFF,
            SOUL = 0x8E74F4,
            GHOST = 0xD8CCFF,
            DAWN = 0xFFE8A0,
            RED = 0xD84038;

    private WeaponFx() {}

    static void scenes() {
        FxEngine.scene(Fx.VOLLEY_DRAW, WeaponFx::volley);
        FxEngine.scene(Fx.CRESCENT_CUT, WeaponFx::crescent);
        FxEngine.scene(Fx.CRESCENT_HIT, WeaponFx::crescentHit);
        FxEngine.scene(Fx.AXE_THROW, (b, s) -> {
            Vec3 hand = MageFx.hand(b, s, true), way = look(b, s);
            b.hoop(
                    "thinring",
                    hand.add(way.scale(0.4 + 0.8 * b.t)),
                    way,
                    0.25 + 0.6 * Brush.out(b.t),
                    WIND,
                    0.9F * (1.0F - b.t));
            Strokes.sparks(b, hand, way.scale(0.7), 6, 1.6, 0.7, STEEL, b.t, 10);
        });
        FxEngine.scene(Fx.AXE_HIT, WeaponFx::axeHit);
        FxEngine.scene(Fx.AXE_RETURNS, WeaponFx::axeReturns);
        FxEngine.scene(Fx.RUSHING_FIST, (b, s) -> {
            for (int i = 0; i < 7; i++) {
                Vec3 at = b.at(-0.5 - 0.5 * b.random(i), 0.3 + 1.4 * b.random(i + 10), 1.1 * (b.random(i + 20) - 0.5));
                b.strip(
                        "streak",
                        at.subtract(b.ahead.scale(1.3 * Mth.sin(b.t * Mth.PI))),
                        at,
                        0.03,
                        0.0F,
                        WHITE,
                        0.0F,
                        0.8F * (1.0F - b.t));
            }
            Strokes.dust(b, b.at(-0.4, 0.0, 0.0), 0.1, 0.9, 7, 0.18, DUST, b.t, 30);
        });
        FxEngine.scene(Fx.FIST_FLIES, WeaponFx::fist);
        FxEngine.scene(Fx.FIST_HIT, WeaponFx::fistHit);
        FxEngine.scene(Fx.GREAT_SWEEP, WeaponFx::sweep);
        FxEngine.scene(Fx.SWEEP_HIT, (b, s) -> {
            Vec3 out = s.to().scale(-1.0).multiply(1.0, 0.0, 1.0),
                    along = out.lengthSqr() < 1.0E-4 ? b.right : new Vec3(out.z, 0.0, -out.x).normalize();
            Vec3 middle = new Vec3(0.0, Math.min(1.0, height(s) * 0.55), 0.0);
            Strokes.cut(b, middle, along.add(0.0, 0.08, 0.0), 0.95, 0.10, STEEL, b.since(0, 8));
            Strokes.sparks(
                    b,
                    middle,
                    along.scale(0.8).add(out.normalize().scale(0.6)),
                    9,
                    1.2,
                    0.7,
                    SPARK,
                    b.since(0, 11),
                    20);
            Strokes.dust(b, Vec3.ZERO, 0.2, 0.9, 6, 0.18, DUST, b.since(1, 12), 60);
        });
        FxEngine.scene(Fx.EXECUTIONER, WeaponFx::executioner);
        FxEngine.scene(Fx.EXECUTIONER_HIT, WeaponFx::executed);
        FxEngine.scene(Fx.GROUND_SLAM, WeaponFx::slam);
        FxEngine.scene(Fx.IMPALE_THRUST, WeaponFx::thrust);
        FxEngine.scene(Fx.IMPALE_HIT, (b, s) -> {
            Vec3 at = new Vec3(0.0, height(s) * (0.62 - 0.08 * s.amount()), 0.0)
                    .add(b.right.scale(0.10 * (s.amount() - 1)));
            Vec3 front = at.subtract(b.ahead.scale(width(s) * 0.5 + 0.05));
            Strokes.star(b, front, 0.42 + 0.08 * s.amount(), STEEL, b.since(0, 5));
            b.hoop("thinring", front, b.ahead, 0.08 + 0.32 * Brush.out(b.t), STEEL, 1.0F - b.t);
            Strokes.sparks(b, front, b.ahead.scale(-0.5), 5, 0.9, 0.9, SPARK, b.t, 7 * s.amount());
        });
        FxEngine.scene(Fx.REAP, WeaponFx::reap);
        FxEngine.scene(Fx.REAP_HIT, WeaponFx::reaped);
        FxEngine.scene(Fx.FAN_SHOT, (b, s) -> {
            Vec3 bow = MageFx.hand(b, s, true), way = look(b, s);
            Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
            for (int i = -1; i <= 1; i++) {
                Vec3 ray = way.add(side.scale(0.16 * i)).normalize();
                double far = 0.5 + 2.4 * Brush.out(b.t);
                b.strip(
                        "wind",
                        bow.add(ray.scale(far * 0.35)),
                        bow.add(ray.scale(far)),
                        0.11 * (1.0 - b.t),
                        b.age * 0.2F,
                        0xFFE4D0,
                        0.0F,
                        0.9F * (1.0F - b.t));
            }
            for (int i = 0; i < 5; i++) {
                Vec3 at = bow.add(way.scale(0.3 + 0.9 * b.t * b.random(i)))
                        .add(side.scale((b.random(i + 9) - 0.5) * 0.8 * b.t))
                        .add(0.0, -0.4 * b.t * b.t, 0.0);
                b.sprite("feather", i, at, 0.09, b.age * 0.15F + i, i % 2 == 0 ? 0xF0A080 : WHITE, 1.0F - b.t);
            }
        });
        FxEngine.scene(Fx.FAR_SHOT, (b, s) -> {
            Vec3 bow = MageFx.hand(b, s, true), way = look(b, s);
            for (int i = 0; i < 3; i++) {
                float own = b.since(i, 8 + i);
                b.hoop(
                        "thinring",
                        bow.add(way.scale(0.5 + i * 0.8 + 0.6 * own)),
                        way,
                        0.15 + (0.55 - 0.12 * i) * Brush.out(own),
                        WIND,
                        0.9F * (1.0F - own));
            }
            b.strip(
                    "ray",
                    bow.add(way.scale(0.4)),
                    bow.add(way.scale(9.0 * Brush.out(b.since(0, 4)))),
                    0.06 * (1.0 - b.t),
                    0.0F,
                    WHITE,
                    0.9F * (1.0F - b.t),
                    0.0F);
            Strokes.dust(b, Vec3.ZERO, 0.2, 0.9, 7, 0.16, DUST, b.since(0, 11), 40);
        });
        FxEngine.scene(Fx.FAR_SHOT_HIT, (b, s) -> {
            Vec3 middle = new Vec3(0.0, height(s) * 0.6, 0.0);
            b.strip(
                    "ray",
                    middle.subtract(b.ahead.scale(1.0)),
                    middle.add(b.ahead.scale(0.6 + 2.0 * Brush.out(b.t))),
                    0.10 * (1.0 - b.t),
                    0.0F,
                    WIND,
                    0.2F,
                    1.0F - b.t);
            b.hoop(
                    "thinring",
                    middle.add(b.ahead.scale(width(s) * 0.5 + 0.5 * b.t)),
                    b.ahead,
                    0.12 + 0.55 * Brush.out(b.t),
                    WIND,
                    1.0F - b.t);
            for (int i = 0; i < 6; i++) {
                b.dull(
                        "splinter",
                        i,
                        b.thrown(
                                middle,
                                b.ahead
                                        .scale(0.12 + 0.08 * b.random(i))
                                        .add(b.round(b.random(i + 9) * 6.28, 0.05, 0.12)),
                                0.05,
                                b.age),
                        0.07,
                        b.age * 0.4F + i,
                        0xC8B8A0,
                        1.0F - b.t);
            }
        });
        FxEngine.scene(Fx.RAPID_SHOT, WeaponFx::rapid);
        FxEngine.scene(Fx.BLASTING_SHOT, WeaponFx::blastingShot);
        FxEngine.scene(Fx.BLAST, WeaponFx::blast);
        FxEngine.scene(Fx.ARCANE_GATHER, WeaponFx::arcaneGather);
        FxEngine.scene(Fx.ARCANE_BURST, WeaponFx::arcaneBurst);
        FxEngine.scene(Fx.PAGE_STORM, WeaponFx::pages);
        FxEngine.scene(Fx.PAGE_HIT, (b, s) -> {
            Vec3 middle = new Vec3(0.0, height(s) * 0.6, 0.0);
            b.sprite("glow", 0, middle, 0.8, 0.0F, INK, 0.6F * (1.0F - b.t));
            for (int i = 0; i < 9; i++) {
                Vec3 off = b.round(
                        b.random(i) * 6.283,
                        0.25 + 0.7 * Brush.out(b.t) * b.random(i + 9, 0.5F, 1.1F),
                        0.5 * (b.random(i + 20) - 0.3) - 0.5 * b.t * b.t);
                b.box(
                        middle.add(off),
                        0.07,
                        0.008,
                        0.05,
                        b.tumble(i, 0.3F),
                        i % 3 == 0 ? LETTER : 0xF4ECD4,
                        1.0F - b.t,
                        i % 3 == 0);
            }
        });
        FxEngine.scene(Fx.SOUL_DRAIN, WeaponFx::drain);
        FxEngine.begin(Fx.MENDING_LIGHT, what -> FxEngine.end(Fx.MENDING_LIGHT, what.entity()));
        FxEngine.scene(Fx.MENDING_LIGHT, WeaponFx::mending);
        FxEngine.eachTick(
                Fx.MENDING_LIGHT,
                (what, age) -> age < 8
                        || Minecraft.getInstance().level.getEntity(what.entity()) instanceof LivingEntity healer
                                && healer.isUsingItem());
        FxEngine.scene(Fx.MENDED, WeaponFx::mended);
        FxEngine.scene(Fx.PARRY, WeaponFx::parry);
        FxEngine.scene(Fx.SPELL_BLUNTED, WeaponFx::spellBlunted);
        FxEngine.scene(Fx.SWORD_GUARD, WeaponFx::swordGuard);
        FxEngine.scene(Fx.SWORD_TURNS, WeaponFx::swordTurns);
        FxEngine.begin(Fx.SWORD_TURNS, what -> FxEngine.end(Fx.SWORD_GUARD, what.entity()));
        FxEngine.scene(Fx.SWORD_READY, WeaponFx::swordReady);
        FxEngine.scene(Fx.SWORD_ANSWER, WeaponFx::swordAnswer);
        FxEngine.begin(Fx.SWORD_ANSWER, what -> FxEngine.end(Fx.SWORD_READY, what.entity()));
        FxEngine.scene(Fx.SWORD_ANSWER_HIT, WeaponFx::swordAnswered);
        FxEngine.scene(Fx.STAFF_CAST, (b, s) -> {
            Vec3 tip = tip(b, s, 0.92F);
            float full = b.since(0, 3), out = b.since(3, 9);
            for (int i = 0; i < 6; i++) {
                double angle = i * 1.047 + b.age * 0.9, far = 0.42 * (1.0 - full);
                b.cube(
                        tip.add(b.round(angle, far, far * Mth.sin(i * 2.1F))),
                        0.03,
                        b.tumble(i, 0.3F),
                        i % 2 == 0 ? PALE : ARCANE,
                        full * (1.0F - b.since(3, 5)),
                        true);
            }
            b.sprite("glow", 0, tip, 0.2 + 0.25 * full, 0.0F, ARCANE, 0.75F * (1.0F - out));
            b.sprite("spark", 0, tip, 0.22 * full * (1.0 - out), b.age * 0.3F, WHITE, 1.0F);
            if (out > 0.0F) {
                b.hoop(
                        "thinring",
                        tip.add(look(b, s).scale(0.5 * out)),
                        look(b, s),
                        0.10 + 0.35 * Brush.out(out),
                        PALE,
                        1.0F - out);
            }
        });
        FxEngine.scene(Fx.ARCANE_HIT, (b, s) -> {
            Strokes.star(b, Vec3.ZERO, 0.55, ARCANE, b.since(0, 6));
            for (int i = 0; i < 10; i++) {
                Vec3 way = new Vec3(b.random(i) - 0.5, b.random(i + 20) - 0.35, b.random(i + 40) - 0.5).normalize();
                b.box(
                        way.scale(0.15 + 0.75 * Brush.out(b.t)),
                        0.022,
                        0.10 * (1.0 - b.t),
                        0.022,
                        new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) way.x, (float) way.y, (float) way.z),
                        i % 3 == 0 ? PALE : ARCANE,
                        1.0F - b.t,
                        true);
            }
        });
        FxEngine.scene(Fx.BOOK_CAST, WeaponFx::bookCast);
        FxEngine.scene(Fx.GLYPH_HIT, (b, s) -> {
            for (int i = 0; i < 2; i++) {
                float own = b.since(i * 2, 9 + i * 2);
                b.model(
                        "glyph",
                        "fly",
                        b.age * 0.7F * (i == 0 ? 1 : -1),
                        Vec3.ZERO,
                        b.facing(),
                        0.7F + (1.0F + 0.4F * i) * Brush.out(own),
                        i == 0 ? WHITE : 0x9CD0FF,
                        1.0F - own,
                        true);
            }
            b.sprite("glow", 0, Vec3.ZERO, 0.6, 0.0F, INK, 0.6F * (1.0F - b.t));
        });
        FxEngine.scene(Fx.SKULL_CAST, WeaponFx::skullCast);
        FxEngine.scene(Fx.WISP_HIT, (b, s) -> {
            b.sprite("glow", 0, Vec3.ZERO, 0.6, 0.0F, SOUL, 0.6F * (1.0F - b.t));
            for (int i = 0; i < 6; i++) {
                double angle = i * 1.047 + b.random(i) + b.t * 1.2;
                Vec3 at = b.round(angle, 0.15 + 0.55 * Brush.out(b.t), -0.1 + 0.8 * b.t * b.random(i + 9, 0.5F, 1.2F));
                b.sprite(
                        "wisp",
                        (b.age * 0.7F + i) % 8.0F,
                        at,
                        0.24 * (1.0 - 0.6 * b.t),
                        0.0F,
                        i % 2 == 0 ? GHOST : SOUL,
                        0.95F * (1.0F - b.t));
            }
        });
        FxEngine.scene(Fx.HOLY_CAST, (b, s) -> {
            Vec3 tip = tip(b, s, 0.84F);
            float full = b.since(0, 3), out = b.since(3, 9);
            b.sprite("glow", 0, tip, 0.25 + 0.35 * full, 0.0F, GOLD, 0.7F * (1.0F - out));
            for (int i = 0; i < 8; i++) {
                Vec3 ray = across(b, tip, i * 0.785F + 0.1F);
                b.strip(
                        "ray",
                        tip.add(ray.scale(0.14 + 0.18 * out)),
                        tip.add(ray.scale(0.16 + (i % 2 == 0 ? 0.40 : 0.24) * full)),
                        0.045,
                        0.0F,
                        DAWN,
                        1.0F - out,
                        0.0F);
            }
        });
        FxEngine.scene(Fx.DAWN_HIT, (b, s) -> {
            b.sprite("glow", 0, Vec3.ZERO, 0.75, 0.0F, GOLD, 0.6F * (1.0F - b.t));
            for (int i = 0; i < 8; i++) {
                Vec3 ray = across(b, Vec3.ZERO, i * 0.785F);
                double far = 0.2 + (i % 2 == 0 ? 0.75 : 0.45) * Brush.out(b.t);
                b.strip(
                        "ray",
                        ray.scale(far * 0.45),
                        ray.scale(far),
                        0.07 * (1.0 - b.t),
                        0.0F,
                        i % 2 == 0 ? WHITE : DAWN,
                        1.0F - b.t,
                        0.2F * (1.0F - b.t));
            }
        });
    }

    private static double height(FxEngine.Show s) {
        return s.on() == null ? 1.8 : s.on().getBbHeight();
    }

    private static double width(FxEngine.Show s) {
        return s.on() == null ? 0.6 : s.on().getBbWidth();
    }

    private static Vec3 look(Brush b, FxEngine.Show s) {
        return s.on() == null ? b.ahead : s.on().getViewVector(s.partial());
    }

    static boolean ownEyes(FxEngine.Show s) {
        Minecraft minecraft = Minecraft.getInstance();
        return s.on() != null
                && minecraft.getCameraEntity() == s.on()
                && minecraft.options.getCameraType().isFirstPerson();
    }

    private static Vec3 tip(Brush b, FxEngine.Show s, float share) {
        if (s.on() instanceof AbstractClientPlayer player) {
            MotionPlayer motion = AbilityAnimations.playing(player);
            if (motion != null) {
                return motion.alongWeapon(
                                true,
                                motion.time(s.partial()),
                                Trails.reach(player.getMainHandItem()) * share,
                                s.partial())
                        .subtract(player.getPosition(s.partial()));
            }
        }
        return b.at(0.9, 1.5, 0.35);
    }

    private static Vec3 across(Brush b, Vec3 at, float angle) {
        Vec3 sight = b.eye.subtract(at).normalize(),
                side =
                        Math.abs(sight.y) > 0.95
                                ? new Vec3(1.0, 0.0, 0.0)
                                : sight.cross(new Vec3(0.0, 1.0, 0.0)).normalize(),
                up = side.cross(sight);
        return side.scale(Mth.cos(angle)).add(up.scale(Mth.sin(angle)));
    }

    private static Vec3 curve(Vec3 a, Vec3 m, Vec3 z, float t) {
        return a.scale((1.0 - t) * (1.0 - t)).add(m.scale(2.0 * t * (1.0 - t))).add(z.scale(t * t));
    }

    private static void thread(
            Brush b,
            String name,
            Vec3 from,
            Vec3 bend,
            Vec3 to,
            float tail,
            float head,
            double half,
            int color,
            float alphaTail,
            float alphaHead) {
        if (head - tail < 0.01F) {
            return;
        }
        Vec3 last = curve(from, bend, to, tail);
        int parts = 8;
        for (int i = 1; i <= parts; i++) {
            float share = i / (float) parts;
            Vec3 next = curve(from, bend, to, Mth.lerp(share, tail, head));
            b.strip(
                    name,
                    last,
                    next,
                    half,
                    b.age * 0.08F,
                    color,
                    Mth.lerp(share - 1.0F / parts, alphaTail, alphaHead),
                    Mth.lerp(share, alphaTail, alphaHead));
            last = next;
        }
    }

    private static void volley(Brush b, FxEngine.Show s) {
        if (!(s.on() instanceof AbstractClientPlayer player) || b.age > 5.0F) {
            return;
        }
        Vec3 fist = MageFx.hand(b, s, true), tip = tip(b, s, 1.0F), along = tip.subtract(fist);
        if (along.lengthSqr() < 1.0E-4) {
            return;
        }
        Vec3 way = along.normalize(),
                side =
                        Math.abs(way.y) > 0.95
                                ? b.right
                                : way.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        float out = Brush.ease(b.age / 4.0F);
        int count = Math.max(1, s.amount());
        for (int i = 0; i < count; i++) {
            double lane = i - (count - 1) / 2.0;
            Vec3 at = fist.lerp(tip, 0.55)
                    .add(side.scale(0.24 * lane * out))
                    .add(way.scale(-0.08 * Math.abs(lane) * out));
            b.model(
                    "spectral_dagger",
                    null,
                    0,
                    at,
                    Brush.along(way.add(side.scale(0.18 * lane * out)).normalize()),
                    (ownEyes(s) ? 0.55F : 0.85F),
                    WHITE,
                    0.25F + 0.65F * out,
                    true);
        }
        b.sprite("glow", 0, fist.lerp(tip, 0.6), (ownEyes(s) ? 0.25 : 0.5) * out, 0.0F, SHADE, 0.5F * out);
    }

    private static void crescent(Brush b, FxEngine.Show s) {
        for (int i = 0; i < 9; i++) {
            float own = b.since(i * 0.3F, 8 + i * 0.3F);
            Vec3 at = b.at(-0.3 - 0.9 * b.random(i), 0.15 + 1.1 * b.random(i + 10), 1.3 * (b.random(i + 20) - 0.5));
            b.strip(
                    "streak",
                    at.subtract(b.ahead.scale(2.2 * Mth.sin(own * Mth.PI))),
                    at,
                    0.03,
                    0.0F,
                    i % 3 == 0 ? WHITE : WIND,
                    0.0F,
                    0.75F * (1.0F - own));
        }
        Strokes.dust(b, b.at(-1.0, 0.0, 0.0), 0.1, 1.0, 8, 0.2, DUST, b.since(0, 11), 40);
        float drawn = Brush.out(b.since(1.6F, 4.6F)), gone = b.since(5, 15);
        if (drawn <= 0.0F || gone >= 1.0F || ownEyes(s) && b.age < 2.4F) {
            return;
        }
        int parts = 22;
        Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
        float[] alphas = new float[parts + 1];
        Vec3 middle = b.at(0.2, 1.15, 0.0);
        for (int i = 0; i <= parts; i++) {
            float share = i / (float) parts * drawn;
            double angle = Mth.lerp(share, 1.45, -1.55),
                    rise = -0.95 + 2.1 * share,
                    reach = 2.05 + 0.25 * Math.sin(share * Math.PI);
            float left = Mth.clamp((share - gone * 1.15F) / 0.35F + (1.0F - gone), 0.0F, 1.0F);
            double wide = 0.52 * Math.sin(Math.min(1.0, share * 1.05) * Math.PI) * left * (1.0 - 0.7 * gone);
            outer[i] = middle.add(b.round(angle, reach, rise));
            inner[i] = middle.add(b.round(angle, reach - wide - 0.02, rise - wide * 0.35));
            alphas[i] = left * (1.0F - gone * gone);
        }
        b.band("slash_steel", inner, outer, alphas, WHITE, 1.0F, 0.0F);
    }

    private static void crescentHit(Brush b, FxEngine.Show s) {
        Vec3 middle = new Vec3(0.0, height(s) * 0.55, 0.0).subtract(b.ahead.scale(width(s) * 0.5 + 0.04)),
                way = b.right.scale(-0.85).add(0.0, 0.75, 0.0).normalize(),
                off = way.cross(b.ahead).normalize();
        float run = Brush.out(b.since(0, 3)), gone = b.since(4, 13);
        double open = 0.05 * Mth.sin(b.since(1, 9) * Mth.PI), length = 0.85;
        Vec3 from = middle.subtract(way.scale(length)),
                to = from.add(way.scale(2.0 * length * run)),
                tail = from.lerp(to, gone);
        for (int k = -1; k <= 1; k += 2) {
            b.strip(
                    "ray",
                    tail.add(off.scale(k * open)),
                    to.add(off.scale(k * open * 0.3)),
                    0.075 * (1.0 - gone),
                    0.0F,
                    k < 0 ? WHITE : STEEL,
                    0.4F * (1.0F - gone),
                    1.0F - gone);
        }
        Strokes.sparks(b, middle, way.scale(0.9).subtract(b.ahead.scale(0.2)), 8, 1.3, 0.5, WHITE, b.since(1, 11), 50);
    }

    private static void axeHit(Brush b, FxEngine.Show s) {
        double high = height(s);
        Vec3 middle = new Vec3(0.0, high * 0.62, 0.0).subtract(b.ahead.scale(width(s) * 0.5 + 0.05));
        Strokes.cut(b, middle, b.right.scale(0.22).add(0.0, -1.0, 0.0), 0.75, 0.13, STEEL, b.since(0, 8));
        Strokes.star(b, middle, 0.6, SPARK, b.since(0, 5));
        for (int i = 0; i < 7; i++) {
            Vec3 from =
                    middle.add(b.right.scale(0.5 * (b.random(i) - 0.5))).add(0.0, 0.5 * (b.random(i + 9) - 0.5), 0.0);
            Vec3 at = b.thrown(
                    from,
                    b.ahead
                            .scale(-0.07 - 0.06 * b.random(i + 18))
                            .add(b.right.scale(0.18 * (b.random(i + 27) - 0.5)))
                            .add(0.0, 0.14 * b.random(i + 36), 0.0),
                    0.05,
                    b.age);
            b.box(
                    at,
                    0.085,
                    0.02,
                    0.065,
                    b.tumble(i, b.age < 12.0F ? 0.4F : 0.0F),
                    i % 2 == 0 ? 0xA4ACB8 : 0x747C88,
                    1.0F - b.since(13, 18),
                    false);
        }
    }

    private static void axeReturns(Brush b, FxEngine.Show s) {
        if (!(s.on() instanceof Player player)) {
            return;
        }
        Vec3 hand = MageFx.hand(b, s, true),
                from = s.to(),
                bend =
                        from.lerp(hand, 0.5)
                                .add(0.0, 1.2 + 0.12 * from.length(), 0.0)
                                .add(b.right.scale(0.8));
        float t = Brush.ease(b.t), before = Brush.ease(Math.max(0.0F, b.t - 0.06F));
        Vec3 at = curve(from, bend, hand, t), way = hand.subtract(from).multiply(1.0, 0.0, 1.0);
        way = way.lengthSqr() < 1.0E-3 ? b.ahead.scale(-1.0) : way.normalize();
        if (at.distanceToSqr(b.eye) > 1.2) {
            b.thing(player.getMainHandItem(), at, Brush.along(way), -b.age * 0.85F, 5.0F, 1.0F);
        }
        thread(b, "wind", from, bend, hand, Math.max(0.0F, before - 0.22F), t, 0.10, WIND, 0.0F, 0.7F);
        if (b.t > 0.93F) {
            Strokes.star(b, hand, 0.35, STEEL, (b.t - 0.93F) / 0.07F);
        }
    }

    private static void fist(Brush b, FxEngine.Show s) {
        boolean right = s.amount() != 1;
        Vec3 way = look(b, s), hand = MageFx.hand(b, s, right).add(way.scale(0.35));
        float t = b.t;
        double big = s.amount() == 2 ? 1.25 : 1.0;
        b.hoop(
                "shock",
                hand.add(way.scale(0.35 * t)),
                way,
                big * (0.2 + 0.55 * Brush.out(t)),
                SPARK,
                0.85F * (1.0F - t));
        b.hoop(
                "thinring",
                hand.add(way.scale(0.15 + 0.7 * t)),
                way,
                big * (0.12 + 0.35 * Brush.out(t)),
                WHITE,
                1.0F - t);
        Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize(), up = side.cross(way);
        for (int i = 0; i < 7; i++) {
            float angle = i * 0.898F + 0.3F;
            Vec3 ray = side.scale(Mth.cos(angle)).add(up.scale(Mth.sin(angle)));
            Vec3 at = hand.add(ray.scale(big * (0.22 + 0.25 * t)));
            b.strip(
                    "ray",
                    at.add(way.scale(0.1)),
                    at.subtract(way.scale(0.65 * (1.0 - t))).add(ray.scale(0.12)),
                    0.04,
                    0.0F,
                    i % 2 == 0 ? GOLD : WHITE,
                    1.0F - t,
                    0.0F);
        }
    }

    private static void fistHit(Brush b, FxEngine.Show s) {
        double high = height(s);
        Vec3 middle = new Vec3(0.0, high * 0.66, 0.0).subtract(b.ahead.scale(width(s) * 0.5 + 0.08));
        Strokes.star(b, middle, s.amount() == 2 ? 0.95 : 0.8, SPARK, b.since(0, 6));
        Strokes.sparks(b, middle, b.ahead.scale(-0.3), 10, 1.0, 1.6, GOLD, b.since(0, 11), 20);
        if (s.amount() < 2) {
            for (int i = 0; i < 3; i++) {
                double angle = i * 2.094 + b.age * 0.35;
                b.sprite(
                        "spark",
                        0,
                        b.round(angle, 0.38, high + 0.22 + 0.04 * Mth.sin(b.age * 0.5F + i)),
                        0.13,
                        b.age * 0.1F,
                        SPARK,
                        1.0F - b.since(9, 14));
            }
        }
    }

    private static void sweep(Brush b, FxEngine.Show s) {
        if (!(s.on() instanceof AbstractClientPlayer player)) {
            return;
        }
        MotionPlayer motion = AbilityAnimations.playing(player);
        Strokes.dust(b, Vec3.ZERO, 0.3, 0.9, 8, 0.2, DUST, b.since(0, 16), 20);
        if (motion == null) {
            return;
        }
        float now = motion.time(s.partial()), reach = Trails.reach(player.getMainHandItem());
        Vec3 here = player.getPosition(s.partial());
        for (int i = 0; i < b.many(16); i++) {
            float then = now - i * 0.42F, own = i * 0.42F / 6.5F;
            if (then < 6.2F || then > 15.0F) {
                continue;
            }
            Vec3 blade = motion.alongWeapon(true, then, reach, s.partial()).subtract(here),
                    out = blade.multiply(1.0, 0.0, 1.0);
            Vec3 at = out.normalize().scale(out.length() * b.random(i + 10, 0.85F, 1.25F) + 0.5 * own);
            b.dull(
                    "dust",
                    own * 6.0F,
                    at.add(0.0, b.floor(at) + 0.12 + 0.5 * own, 0.0),
                    0.22 + 0.25 * own,
                    i,
                    DUST,
                    0.75F * (1.0F - own));
            if (i % 3 == 0) {
                b.dull(
                        "leaf",
                        (int) (b.age * 0.4F) + i,
                        at.add(0.0, b.floor(at) + 0.3 + 1.2 * own, 0.0),
                        0.08,
                        b.age * 0.3F + i,
                        0x8CAC5C,
                        1.0F - own);
            }
        }
    }

    private static void executioner(Brush b, FxEngine.Show s) {
        float down = Brush.out(b.since(-1.5F, 1.2F)), gone = b.since(1, 10);
        if (gone < 1.0F) {
            int parts = 18;
            Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
            float[] alphas = new float[parts + 1];
            Vec3 middle = b.at(0.35, 1.25, 0.12);
            for (int i = 0; i <= parts; i++) {
                float share = i / (float) parts * down;
                double angle = Mth.lerp(share, 2.05, -0.72),
                        lean = 0.42 * (0.5 - share),
                        wide = 0.85 * Math.sin(Math.min(1.0, 0.15 + share) * Math.PI * 0.9) * (1.0 - 0.6 * gone);
                Vec3 ray = b.ahead
                        .scale(Math.cos(angle))
                        .add(0.0, Math.sin(angle), 0.0)
                        .add(b.right.scale(lean));
                outer[i] = middle.add(ray.scale(2.45));
                inner[i] = middle.add(ray.scale(2.45 - wide));
                alphas[i] = (0.35F + 0.65F * share) * (1.0F - gone) * (ownEyes(s) ? 0.6F : 1.0F);
            }
            b.band("slash_steel", inner, outer, alphas, 0xFFF4E8, 1.0F, 0.0F);
        }
        Vec3 bite = b.at(2.05, 0.0, 0.05);
        bite = bite.add(0.0, b.floor(bite), 0.0);
        float hit = b.age;
        for (int i = 0; i < 6; i++) {
            for (int k = -1; k <= 1; k += 2) {
                float own = Mth.clamp((hit - i * 0.5F) / 3.0F, 0.0F, 1.0F), sink = b.since(13, 21);
                Vec3 at = b.at(1.55 + i * 0.27, 0.0, 0.05 + k * (0.17 + 0.03 * i % 2));
                float size = (0.26F - 0.025F * i) * own * (1.0F - sink);
                b.piece(
                        b.soil(at),
                        at.add(0.0, b.floor(at) - size * 0.2, 0.0),
                        size,
                        new Quaternionf()
                                .rotationY((float) Math.atan2(-b.ahead.x, -b.ahead.z))
                                .rotateZ(k * 0.55F * own)
                                .rotateX(0.3F * (b.random(i * 2 + k) - 0.5F)));
            }
        }
        Strokes.star(b, bite.add(0.0, 0.12, 0.0), 0.7, SPARK, b.since(0, 5));
        Strokes.sparks(
                b,
                bite.add(0.0, 0.1, 0.0),
                b.ahead.scale(0.35).add(0.0, 0.5, 0.0),
                12,
                1.4,
                1.2,
                SPARK,
                b.since(0, 12),
                70);
        Strokes.dust(b, bite, 0.2, 1.4, 10, 0.26, DUST, b.since(0, 16), 100);
    }

    private static void executed(Brush b, FxEngine.Show s) {
        Vec3 middle = new Vec3(0.0, height(s) * 0.58, 0.0).subtract(b.ahead.scale(width(s) * 0.5 + 0.05)),
                way = b.right.scale(-0.35).add(0.0, -1.0, 0.0);
        boolean last = s.amount() == 1;
        Strokes.cut(
                b, middle, way, last ? 1.35 : 1.05, last ? 0.20 : 0.15, last ? RED : STEEL, b.since(0, last ? 12 : 9));
        Strokes.drops(b, middle, b.ahead.scale(-0.2).add(0.0, 0.4, 0.0), last ? 14 : 7, 0.14, 1.1, 0xA01C1C, b.age, 30);
        if (last) {
            Strokes.cut(b, middle, b.right.scale(0.9).add(0.0, -0.55, 0.0), 0.9, 0.12, 0x701018, b.since(1, 12));
            b.sprite(
                    "skull",
                    0,
                    new Vec3(0.0, height(s) + 0.35 + 0.35 * b.t, 0.0),
                    0.20 * Brush.out(b.since(1, 4)),
                    0.0F,
                    0xF0B0A8,
                    1.0F - b.since(8, 16));
        }
    }

    private static void slam(Brush b, FxEngine.Show s) {
        Vec3 impact = b.at(1.75, 0.0, 0.32);
        double reach = s.size();
        float gone = b.since(26, 40);
        b.from(impact.add(0.0, b.floor(impact), 0.0), c -> {
            float run = Brush.out(c.since(0, 5));
            c.ground("cracks", Vec3.ZERO, reach * 0.95 * run, 0, 0x1C1814, 0.95F * (1.0F - gone), false, 0.002);
            c.ground("cracks", Vec3.ZERO, reach * 0.62 * run, 2, 0x1C1814, 0.95F * (1.0F - gone), false, 0.004);
            c.ground("cracks", Vec3.ZERO, reach * 0.62 * run, 2, 0xFFB860, 0.8F * (1.0F - c.since(1, 12)), true, 0.006);
            c.ground("crater", Vec3.ZERO, 1.15 * run, 0, 0x2A241C, 0.9F * (1.0F - gone), false, 0.005);
            Strokes.star(c, new Vec3(0.0, 0.25, 0.0), 1.1, SPARK, c.since(0, 5));
            c.ground(
                    "shock",
                    Vec3.ZERO,
                    0.4 + (reach + 0.6) * Brush.out(c.since(0, 10)),
                    0,
                    0xFFF0D8,
                    0.75F * (1.0F - c.since(0, 10)),
                    true,
                    0.008);
            Strokes.blocks(c, 0.95, 8, 0.42, 0.50F, c.age, 24.0F, 200);
            Strokes.blocks(c, 1.75, 12, 0.34, 0.42F, c.age - 1.6F, 17.0F, 240);
            Strokes.blocks(c, 2.65, 16, 0.24, 0.34F, c.age - 3.4F, 13.0F, 280);
            Strokes.blocks(c, 3.55, 18, 0.15, 0.26F, c.age - 5.4F, 10.0F, 320);
            Strokes.shards(c, new Vec3(0.0, 0.15, 0.0), 16, 0.15, 0.36, 0.17F, c.age, 30.0F, 400);
            Strokes.dust(c, Vec3.ZERO, 0.5, reach + 0.4, 24, 0.36, DUST, c.since(0, 20), 480);
            Strokes.dust(c, Vec3.ZERO, 0.2, 1.5, 9, 0.42, 0x988E80, c.since(1, 26), 540);
        });
    }

    private static void thrust(Brush b, FxEngine.Show s) {
        Vec3 way = look(b, s), tip = tip(b, s, 1.0F);
        float t = b.t;
        double reach = 6.0;
        Vec3
                eye =
                        new Vec3(0.0, height(s) == 0.0 ? 1.62 : s.on() == null ? 1.62 : s.on().getEyeHeight(), 0.0)
                                .add(0.0, -0.5, 0.0),
                far = eye.add(way.scale(reach));
        b.strip(
                "ray",
                tip.subtract(way.scale(0.6)),
                tip.lerp(far, Brush.out(b.since(0, 3))),
                0.085 * (1.0 - t),
                0.0F,
                STEEL,
                0.15F,
                1.0F - t);
        b.strip(
                "ray",
                tip.subtract(way.scale(0.4)),
                tip.add(way.scale(1.1)),
                0.13 * (1.0 - t),
                0.0F,
                WHITE,
                0.2F,
                1.0F - t);
        Strokes.star(b, tip.add(way.scale(0.15)), 0.40 + 0.08 * s.amount(), STEEL, b.since(0, 5));
        b.hoop(
                "thinring",
                tip.add(way.scale(0.35 + 0.5 * t)),
                way,
                0.08 + 0.26 * Brush.out(t),
                WIND,
                0.9F * (1.0F - t));
        if (s.amount() == 2) {
            Strokes.dust(b, b.at(0.6, 0.0, -0.1), 0.1, 0.7, 6, 0.18, DUST, t, 20);
        }
    }

    private static void reap(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float round = Brush.out(b.since(0, 4)), pull = Brush.ease(b.since(3, 13)), gone = b.since(9, 18);
        double now = Mth.lerp(pull, reach, 1.5);
        for (int layer = 0; layer < 3; layer++) {
            double wide = (0.62 - 0.16 * layer) * (1.0 - 0.5 * gone), outer = now + 0.28 * layer * (1.0 - pull);
            Strokes.crescent(
                    b,
                    layer == 0 ? "slash_bone" : "dark",
                    new Vec3(0.0, 0.62 - 0.16 * layer, 0.0),
                    outer - wide,
                    outer,
                    1.22,
                    1.22 - 2.44 * round,
                    0.0,
                    layer == 0 ? 0xF4F0E4 : layer == 1 ? 0x584878 : 0x3A3050,
                    (layer == 0 ? 1.0F : 0.7F) * (1.0F - gone),
                    false);
        }
        for (int i = 0; i < b.many(16); i++) {
            double angle = 1.2 - 2.4 * b.random(i);
            float own = b.since(1.0F + 3.0F * b.random(i + 20), 12.0F + 4.0F * b.random(i + 20));
            if (own > 0.0F && own < 1.0F) {
                Vec3 at = b.round(angle, Mth.lerp(Brush.ease(own), reach * b.random(i + 40, 0.6F, 1.0F), 1.3), 0.0);
                b.dull(
                        i % 2 == 0 ? "leaf" : "dust",
                        (int) (own * 5.0F) + i,
                        at.add(0.0, b.floor(at) + 0.12 + 0.45 * Mth.sin(own * Mth.PI), 0.0),
                        0.10,
                        b.age * 0.3F + i,
                        i % 2 == 0 ? 0xA8B070 : DUST,
                        0.9F * (1.0F - own * own));
            }
        }
    }

    private static void reaped(Brush b, FxEngine.Show s) {
        Vec3 from = new Vec3(0.0, height(s) * 0.55, 0.0), to = s.to().add(0.0, 1.15, 0.0), way = to.subtract(from);
        Strokes.cut(
                b, from, way.cross(new Vec3(0.0, 1.0, 0.0)).add(0.0, 0.25, 0.0), 0.8, 0.10, 0xF4F0E4, b.since(0, 8));
        Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0));
        side = side.lengthSqr() < 1.0E-4 ? b.right : side.normalize();
        for (int i = 0; i < 3; i++) {
            float head = Brush.ease(b.since(2.0F + i, 12.0F + i)), tail = Brush.ease(b.since(6.0F + i, 17.0F));
            Vec3 bend = from.lerp(to, 0.45).add(side.scale(0.7 * (i - 1))).add(0.0, 0.35, 0.0);
            thread(b, "streak", from, bend, to, tail, head, 0.035, i == 1 ? 0xFF7868 : RED, 0.0F, 1.0F);
            if (head > 0.02F && head < 0.98F) {
                b.sprite("mote", 1, curve(from, bend, to, head), 0.07, 0.0F, 0xFFB0A0, 1.0F);
            }
        }
    }

    private static void rapid(Brush b, FxEngine.Show s) {
        Vec3 way = look(b, s),
                nose = MageFx.hand(b, s, true).add(way.scale(0.55)).add(0.0, 0.12, 0.0),
                side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        for (int k = -1; k <= 1; k += 2) {
            Vec3 at = nose.subtract(way.scale(0.45)).add(side.scale(k * (0.12 + 0.35 * Brush.out(b.t))));
            b.dull(
                    "smoke",
                    1 + b.t * 5.0F,
                    at.add(0.0, 0.12 * b.t, 0.0),
                    0.10 + 0.08 * b.t,
                    s.amount() + k,
                    0xC8D8D4,
                    0.7F * (1.0F - b.t));
        }
        Strokes.star(b, nose, 0.28, JADE, b.since(0, 4));
        b.hoop("thinring", nose.add(way.scale(0.2 + 0.5 * b.t)), way, 0.05 + 0.2 * Brush.out(b.t), JADE, 1.0F - b.t);
        Vec3 clip = b.thrown(nose.subtract(way.scale(0.4)), side.scale(0.10).add(0.0, 0.14, 0.0), 0.05, b.age);
        b.box(clip, 0.03, 0.012, 0.05, b.tumble(s.amount(), 0.5F), 0xB08848, 1.0F - b.t * b.t, false);
    }

    private static void blastingShot(Brush b, FxEngine.Show s) {
        Vec3 way = look(b, s),
                nose = MageFx.hand(b, s, true).add(way.scale(0.7)).add(0.0, 0.12, 0.0);
        float flash = b.since(0, 4);
        b.sprite("glow", 0, nose, 0.8, 0.0F, FIRE, 0.8F * (1.0F - flash));
        for (int i = 0; i < 5; i++) {
            b.strip(
                    "ray",
                    nose,
                    nose.add(way.scale(0.9 - 0.25 * Math.abs(i - 2)))
                            .add(across(b, nose, i * 1.3F).scale(0.35)),
                    0.10 * (1.0 - flash),
                    0.0F,
                    i % 2 == 0 ? 0xFFE8A0 : FIRE,
                    1.0F - flash,
                    0.0F);
        }
        if (!ownEyes(s)) {
            for (int i = 0; i < b.many(10); i++) {
                Vec3 back = way.scale(-0.7 - 1.7 * Brush.out(b.t) * b.random(i, 0.5F, 1.0F))
                        .add(across(b, nose, i * 0.7F).scale(0.35 * b.t + 0.1));
                b.dull(
                        "smoke",
                        1 + b.t * 5.0F,
                        nose.add(back).add(0.0, 0.4 * b.t, 0.0),
                        0.16 + 0.24 * b.t,
                        i,
                        0xA8A09A,
                        0.7F * (1.0F - b.t));
            }
        }
        Strokes.sparks(b, nose, way.scale(0.8), 10, 1.5, 0.8, 0xFFC860, b.since(0, 12), 40);
        Strokes.dust(b, Vec3.ZERO, 0.2, 1.2, 10, 0.2, DUST, b.since(0, 14), 80);
    }

    private static void blast(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float flash = b.since(0, 5);
        b.sprite("glow", 0, Vec3.ZERO, reach * 0.55, 0.0F, 0xFFE0A0, 0.95F * (1.0F - flash));
        b.sprite("spark", b.age * 0.6F, Vec3.ZERO, reach * 0.6 * (1.0 - 0.5 * flash), 0.4F, WHITE, 1.0F - flash);
        b.ground(
                "shock",
                Vec3.ZERO,
                0.5 + reach * 1.05 * Brush.out(b.since(0, 9)),
                0,
                FIRE,
                0.85F * (1.0F - b.since(0, 9)),
                true,
                0.006);
        b.ground("scorch", Vec3.ZERO, reach * 0.62, 0, 0x1A1410, 0.85F * (1.0F - b.since(24, 40)), false, 0.003);
        int tongues = b.many(26);
        for (int i = 0; i < tongues; i++) {
            float round = 11.0F + 13.0F * b.random(i), own = b.since(b.random(i + 40) * 2.0F, round);
            if (own <= 0.0F || own >= 1.0F) {
                continue;
            }
            Vec3 way = new Vec3(b.random(i + 80) - 0.5, 0.75 * b.random(i + 120) - 0.12, b.random(i + 160) - 0.5)
                    .normalize();
            Vec3 at = way.scale(reach * 0.72 * Brush.out(own) * b.random(i + 200, 0.45F, 1.0F))
                    .add(0.0, 0.7 * own * own, 0.0);
            double size = 0.55 * b.random(i + 240, 0.7F, 1.3F);
            if (own < 0.5F) {
                b.sprite("flame", (b.age * 0.8F + i) % 8.0F, at, size * (0.6 + 0.8 * own), i, WHITE, 1.0F - own * 1.2F);
            }
            b.dull(
                    "smoke",
                    1 + own * 6.0F,
                    at.add(0.0, 0.1, 0.0),
                    size * (0.5 + 0.9 * own),
                    i * 0.7F,
                    own < 0.35F ? 0xC87840 : 0x3A3430,
                    0.85F * Mth.sin(Math.min(1.0F, own * 1.15F) * Mth.PI));
        }
        for (int i = 0; i < b.many(13); i++) {
            Vec3 at = b.thrown(
                    new Vec3(0.0, 0.15, 0.0),
                    b.round(
                            b.random(i + 300) * 6.283,
                            0.10 + 0.16 * b.random(i + 320),
                            0.20 + 0.24 * b.random(i + 340)),
                    0.05,
                    b.age);
            boolean band = i % 4 == 0;
            b.box(
                    at,
                    band ? 0.05 : 0.035,
                    0.02,
                    band ? 0.05 : 0.16,
                    b.tumble(i, b.age < 14.0F ? 0.45F : 0.0F),
                    band ? 0x54565E : i % 2 == 0 ? 0x8C3820 : 0x5C2414,
                    1.0F - b.since(26, 38),
                    false);
        }
        for (int i = 0; i < b.many(18); i++) {
            Vec3 at = b.thrown(
                    Vec3.ZERO,
                    b.round(b.random(i + 400) * 6.283, 0.08 + 0.2 * b.random(i + 420), 0.24 * b.random(i + 440)),
                    0.028,
                    b.age);
            b.sprite("ember", i, at, 0.06, 0.0F, WHITE, 1.0F - b.since(8.0F + 10.0F * b.random(i + 460), 30));
        }
    }

    private static void arcaneGather(Brush b, FxEngine.Show s) {
        Vec3 tip = tip(b, s, 0.9F), foot = tip(b, s, -0.6F);
        float full = b.since(0, 6);
        double small = ownEyes(s) ? 0.4 : 1.0;
        for (int i = 0; i < b.many(18); i++) {
            float own = Mth.clamp(b.age / 6.0F * 1.35F - b.random(i) * 0.35F, 0.0F, 1.0F);
            double angle = i * 2.399 + b.age * 0.7, wide = (0.62 * (1.0 - own) + 0.05) * small;
            Vec3 at = foot.lerp(tip, own).add(b.round(angle, wide, 0.0));
            b.box(
                    at,
                    0.02 * small,
                    0.075 * small,
                    0.02 * small,
                    b.tumble(i, 0.2F),
                    i % 3 == 0 ? PALE : ARCANE,
                    Math.min(1.0F, own * 4.0F) * (own >= 1.0F ? 0.0F : 1.0F),
                    true);
        }
        b.sprite("glow", 0, tip, 0.2 + 0.5 * full, 0.0F, ARCANE, 0.8F * full);
        for (int i = 0; i < 2; i++) {
            b.hoop("thinring", tip, across(b, tip, b.age * 0.5F + i * 1.571F), 0.5 - 0.3 * full, PALE, full);
        }
    }

    private static void arcaneBurst(Brush b, FxEngine.Show s) {
        double reach = s.size();
        float run = Brush.out(b.since(0, 9)), gone = b.since(6, 17);
        boolean ownEyes = b.eye.horizontalDistanceSqr() < 0.25;
        b.ground("arcane", Vec3.ZERO, 1.7 + 0.5 * run, 0, ARCANE, 0.9F * (1.0F - b.since(5, 22)), true, 0.004);
        for (int ring = 0; ring < 3; ring++) {
            double now = reach * run * (1.0 - 0.26 * ring) + 0.2,
                    high = ownEyes ? 0.30 + 0.28 * ring : 0.45 + 0.55 * ring,
                    spin = (ring % 2 == 0 ? 1 : -1.5) * b.age * 0.08;
            int brackets = 7 - 2 * ring, parts = 6;
            for (int k = 0; k < brackets; k++) {
                double start = k * 6.2832 / brackets + spin, wide = 6.2832 / brackets * (0.62 - 0.25 * gone);
                for (int lane = 0; lane < 2; lane++) {
                    double lift = high + (lane == 0 ? 0.0 : 0.17), thick = lane == 0 ? 0.11 : 0.035;
                    Vec3[] low = new Vec3[parts + 1], top = new Vec3[parts + 1];
                    float[] alphas = new float[parts + 1];
                    for (int i = 0; i <= parts; i++) {
                        double angle = start + wide * i / parts;
                        low[i] = b.round(angle, now, lift - thick);
                        top[i] = b.round(angle, now + 0.04, lift + thick);
                        alphas[i] = 1.0F - gone;
                    }
                    b.band(lane == 0 ? "slash_violet" : "ray", low, top, alphas, lane == 0 ? WHITE : PALE, 1.0F, 0.0F);
                }
                for (int end = 0; end < 2; end++) {
                    Vec3 at = b.round(start + wide * end, now, high + 0.06);
                    b.strip(
                            "ray",
                            at,
                            b.round(start + wide * end, now - 0.42, high + 0.06),
                            0.07,
                            0.0F,
                            PALE,
                            1.0F - gone,
                            0.0F);
                }
            }
        }
        for (int i = 0; i < b.many(22); i++) {
            double angle = i * 2.399;
            float own = b.since(0, 9.0F + 8.0F * b.random(i));
            Vec3 at = b.round(
                    angle,
                    0.3 + reach * 0.95 * Brush.out(own) * b.random(i + 30, 0.6F, 1.0F),
                    0.5 + 1.2 * b.random(i + 60) + 0.3 * own);
            Vec3 out = b.round(angle, 1.0, 0.1);
            b.box(
                    at,
                    0.03,
                    0.13 * (1.0 - own),
                    0.03,
                    new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) out.x, (float) out.y, (float) out.z),
                    i % 3 == 0 ? PALE : ARCANE,
                    1.0F - own,
                    true);
        }
        Strokes.star(b, new Vec3(0.0, 1.5, 0.0), 1.2, ARCANE, b.since(0, 6));
        Strokes.dust(b, Vec3.ZERO, 0.6, reach, 16, 0.24, 0xC0B4CC, b.since(1, 15), 300);
    }

    private static void pages(Brush b, FxEngine.Show s) {
        Vec3 book = MageFx.hand(b, s, true).add(0.0, 0.2, 0.0);
        boolean own = ownEyes(s);
        float open = b.since(0, 3), gone = b.since(8, 14);
        b.sprite("glow", 0, book, 0.45 * open, 0.0F, INK, 0.7F * (1.0F - gone));
        int leaves = b.many(own ? 7 : 12);
        for (int i = 0; i < leaves; i++) {
            float start = i * 0.42F,
                    up = Brush.out(b.since(start, start + 7.0F)),
                    fall = b.since(10.0F + 4.0F * b.random(i), 32);
            if (up <= 0.0F || fall >= 1.0F) {
                continue;
            }
            double angle = i * 2.399 + b.age * 0.32,
                    wide = (0.25 + 1.0 * up + (own ? 0.7 : 0.0)) * (1.0 + 0.3 * fall),
                    high = 0.1 + (own ? 1.0 : 1.6) * up * b.random(i + 20, 0.55F, 1.1F) - 2.4 * fall * fall;
            Vec3 at = book.add(b.round(angle, wide, high));
            if (at.y < b.floor(at) + 0.03) {
                at = new Vec3(at.x, b.floor(at) + 0.03, at.z);
            }
            b.model(
                    "page",
                    "fly",
                    b.age * 0.9F + i * 2.0F,
                    at,
                    new Quaternionf()
                            .rotationY((float) (-angle + 1.2))
                            .rotateX(0.5F * Mth.sin(b.age * 0.2F + i))
                            .rotateZ(0.6F * Mth.cos(b.age * 0.17F + i)),
                    0.55F + 0.25F * b.random(i + 40),
                    WHITE,
                    1.0F - fall * fall,
                    false);
        }
        for (int i = 0; i < 2; i++) {
            int parts = 14;
            Vec3 last = null;
            for (int k = 0; k <= parts; k++) {
                float share = k / (float) parts;
                Vec3 next = book.add(b.round(share * 5.5 + b.age * 0.4 + i * Math.PI, 0.2 + 1.1 * share, 1.7 * share));
                if (last != null && !own) {
                    b.strip(
                            "wind",
                            last,
                            next,
                            0.07,
                            b.age * 0.1F,
                            INK,
                            0.55F * open * (1.0F - gone) * share,
                            0.55F * open * (1.0F - gone) * share);
                }
                last = next;
            }
        }
    }

    private static void bookCast(Brush b, FxEngine.Show s) {
        Vec3 book = MageFx.hand(b, s, true).add(0.0, 0.16, 0.0), left = b.right.scale(-1.0);
        float turned = b.since(0, 3.4F), up = b.since(0.6F, 3.0F), out = b.since(3, 9);
        double small = ownEyes(s) ? 0.6 : 1.0;
        Quaternionf leaf = b.facing().rotateZ(Mth.lerp(turned, -0.2F, 2.9F));
        b.model(
                "page",
                null,
                0,
                book.add(left.scale(0.10 * Mth.cos(turned * 3.0F) * small))
                        .add(0.0, 0.10 * Mth.sin(turned * Mth.PI) * small, 0.0),
                leaf,
                (float) (0.45 * small),
                WHITE,
                1.0F - b.since(3, 5),
                false);
        b.sprite("glow", 0, book.add(0.0, 0.15, 0.0), 0.4 * small, 0.0F, INK, 0.65F * up * (1.0F - out));
        if (b.age < 3.2F) {
            b.model(
                    "glyph",
                    "fly",
                    b.age * 1.5F,
                    book.add(0.0, (0.05 + 0.35 * up) * small, 0.0).add(b.ahead.scale(0.25 * up * small)),
                    b.facing(),
                    (float) ((0.15 + 0.35 * up) * small),
                    WHITE,
                    up,
                    true);
        }
        for (int i = 0; i < 5; i++) {
            float own = b.since(1 + i * 0.4F, 7 + i * 0.4F);
            b.cube(
                    book.add(b.round(i * 1.26, 0.18 * small, (0.1 + 0.5 * own) * small)),
                    0.022 * small,
                    b.tumble(i, 0.2F),
                    LETTER,
                    (1.0F - own) * Math.min(1.0F, own * 5.0F),
                    true);
        }
    }

    private static void skullCast(Brush b, FxEngine.Show s) {
        Vec3 way = look(b, s), side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize(), skull = tip(b, s, 0.76F);
        float full = b.since(0, 3), out = b.since(3, 9);
        double small = ownEyes(s) ? 0.6 : 1.0;
        for (int k = -1; k <= 1; k += 2) {
            Vec3 eye = skull.add(side.scale(0.075 * k * small))
                    .add(way.scale(0.17 * small))
                    .add(0.0, 0.05 * small, 0.0);
            b.sprite("glow", 0, eye, 0.13 * small * (0.4 + full), 0.0F, SOUL, 1.0F - out);
            b.sprite(
                    "wisp",
                    (b.age * 0.8F + k + 3) % 8.0F,
                    eye.add(0.0, 0.10 * full * small, 0.0),
                    0.11 * full * small,
                    0.0F,
                    GHOST,
                    0.9F * (1.0F - out));
        }
        if (b.age > 2.5F) {
            Vec3 mouth = skull.add(way.scale((0.2 + 0.7 * out) * small)).add(0.0, -0.08 * small, 0.0);
            b.sprite("glow", 0, mouth, (0.25 + 0.2 * out) * small, 0.0F, SOUL, 0.8F * (1.0F - out));
            b.hoop("thinring", mouth, way, (0.06 + 0.3 * Brush.out(out)) * small, GHOST, 1.0F - out);
        }
    }

    private static void drain(Brush b, FxEngine.Show s) {
        if (s.target() == null) {
            return;
        }
        Vec3 skull = tip(b, s, 0.76F).add(look(b, s).scale(0.15)),
                from = s.to().add(0.0, s.target().getBbHeight() * 0.6, 0.0),
                way = skull.subtract(from);
        Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0));
        side = side.lengthSqr() < 1.0E-4 ? b.right : side.normalize();
        boolean own = ownEyes(s);
        for (int i = 0; i < 3; i++) {
            float head = Brush.ease(b.since(i * 0.8F, 6.0F + i * 0.8F)), tail = Brush.ease(b.since(12.0F + i, 21.0F));
            Vec3 bend = from.lerp(skull, 0.45)
                    .add(side.scale((i - 1) * (1.5 + 0.35 * Mth.sin(b.age * 0.6F + i))))
                    .add(0.0, 0.5 * Mth.sin(b.age * 0.45F + i * 2.0F) + (i == 1 ? 1.1 : -0.3), 0.0);
            thread(b, "wind", from, bend, skull, tail, head, 0.20, i == 1 ? GHOST : SOUL, 0.15F, own ? 0.35F : 0.8F);
            thread(b, "streak", from, bend, skull, tail, head, 0.03, GHOST, 0.0F, own ? 0.25F : 0.75F);
            float ride = Brush.ease(b.since(4.0F + i * 2.5F, 15.0F + i * 2.5F));
            if (ride > 0.0F && ride < 0.96F) {
                Vec3 at = curve(from, bend, skull, ride), next = curve(from, bend, skull, ride + 0.03F);
                b.model(
                        "soul_wisp",
                        "fly",
                        b.age + i * 3,
                        at,
                        Brush.along(next.subtract(at).normalize()),
                        0.85F * (1.0F - 0.45F * ride),
                        WHITE,
                        1.0F,
                        true);
            }
        }
        b.sprite("glow", 0, from, 0.7, 0.0F, SOUL, 0.55F * (1.0F - b.since(12, 20)));
        for (int i = 0; i < 5; i++) {
            float sink = Mth.frac(b.age / 11.0F + i / 5.0F);
            Vec3 at = from.add(b.round(i * 1.257 + b.age * 0.1, 0.45 * (1.0 - sink) + 0.05, 0.5 * (b.random(i) - 0.5)));
            b.sprite("mote", 1, at, 0.05, 0.0F, GHOST, sink * (1.0F - b.since(12, 20)));
        }
        double small = own ? 0.55 : 1.0;
        b.sprite("glow", 0, skull, small * (0.3 + 0.25 * b.since(5, 12)), 0.0F, SOUL, 0.75F * (1.0F - b.since(16, 22)));
    }

    private static void mending(Brush b, FxEngine.Show s) {
        if (s.target() == null) {
            return;
        }
        boolean self = s.target() == s.on(), own = ownEyes(s);
        Vec3 tip = tip(b, s, 0.84F),
                palm = MageFx.hand(b, s, false),
                foot = self ? Vec3.ZERO : s.to(),
                heart = foot.add(0.0, s.target().getBbHeight() * 0.62, 0.0);
        float there = Brush.ease(b.since(2, 9)), done = Mth.clamp(b.age / Math.max(1, s.amount()), 0.0F, 1.0F);
        b.sprite("glow", 0, tip, (own ? 0.3 : 0.55) + 0.06 * Mth.sin(b.age * 0.3F), 0.0F, GOLD, 0.7F * there);
        if (!self) {
            Vec3 bend = palm.lerp(heart, 0.5)
                    .add(0.0, -0.35 + 0.12 * Mth.sin(b.age * 0.15F), 0.0)
                    .add(b.right.scale(0.25 * Mth.sin(b.age * 0.11F)));
            thread(b, "light", palm, bend, heart, 0.0F, there, 0.05, DAWN, own ? 0.35F : 0.8F, 0.95F);
            for (int i = 0; i < 4 && there >= 1.0F; i++) {
                float ride = Mth.frac(b.age / 16.0F + i / 4.0F);
                Vec3 at = curve(palm, bend, heart, ride);
                b.sprite("cross", 0, at, 0.10 * Mth.sin(ride * Mth.PI), 0.0F, WHITE, 1.0F);
                b.sprite("glow", 0, at, 0.22 * Mth.sin(ride * Mth.PI), 0.0F, GOLD, 0.6F);
            }
        } else {
            thread(
                    b,
                    "light",
                    tip,
                    tip.lerp(heart, 0.5).add(b.right.scale(0.5)),
                    heart,
                    0.0F,
                    there,
                    0.05,
                    DAWN,
                    own ? 0.3F : 0.9F,
                    own ? 0.2F : 0.6F);
        }
        double wide = s.target().getBbWidth() * 0.5 + 0.55;
        int parts = Math.max(1, Math.round(40 * done));
        Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
        float[] alphas = new float[parts + 1];
        for (int i = 0; i <= parts; i++) {
            double angle = i * 6.2832 / 40.0;
            Vec3 at = foot.add(b.round(angle, wide, 0.0));
            double y = b.floor(at) + 0.04 - foot.y;
            inner[i] = foot.add(b.round(angle, wide - 0.05, y));
            outer[i] = foot.add(b.round(angle, wide + 0.06, y));
            alphas[i] = 0.95F * there;
        }
        b.band("light", inner, outer, alphas, GOLD, 4.0F, 0.0F);
        double level = foot.y + 0.1 + (s.target().getBbHeight() + 0.1) * done;
        Strokes.ring(
                b,
                "light",
                new Vec3(foot.x, level, foot.z),
                wide * 0.86,
                wide * 0.90,
                0.03,
                DAWN,
                0.75F * there * (self && own ? 0.5F : 1.0F),
                4.0F,
                b.age * 0.05F);
        for (int i = 0; i < b.many(6); i++) {
            float rise = Mth.frac(b.age / 24.0F + b.random(i));
            Vec3 at = foot.add(b.round(
                    i * 1.047 + 0.4 * rise,
                    (self && own ? 1.4 : 0.55) * b.random(i + 9, 0.8F, 1.1F),
                    0.2 + 1.6 * rise));
            b.sprite("cross", rise < 0.7F ? 1 : 2, at, 0.07, 0.0F, DAWN, there * Mth.sin(rise * Mth.PI) * 0.9F);
        }
    }

    private static void mended(Brush b, FxEngine.Show s) {
        boolean own = ownEyes(s);
        double high = height(s) + 0.3, wide = width(s) * 0.5 + 0.55;
        for (int i = 0; i < 2; i++) {
            float up = Brush.ease(b.since(i * 3, 13 + i * 3));
            Strokes.ring(
                    b,
                    "light",
                    new Vec3(0.0, high * up, 0.0),
                    wide * (1.0 + 0.35 * up) - 0.05,
                    wide * (1.0 + 0.35 * up) + 0.03,
                    0.05,
                    i == 0 ? WHITE : GOLD,
                    0.95F * (1.0F - b.since(10 + i * 3, 18 + i * 3)),
                    4.0F,
                    0.0F);
        }
        b.sprite("glow", 0, new Vec3(0.0, high * 0.5, 0.0), own ? 0.4 : 1.1, 0.0F, GOLD, 0.6F * (1.0F - b.t));
        b.ground("glow", Vec3.ZERO, 1.6, 0, GOLD, 0.7F * (1.0F - b.t), true, 0.004);
        for (int i = 0; i < b.many(14); i++) {
            float rise = b.since(b.random(i) * 8.0F, 14.0F + b.random(i) * 12.0F);
            if (rise > 0.0F && rise < 1.0F) {
                Vec3 at = b.round(
                        i * 2.399,
                        (own ? 1.5 : 0.65) * b.random(i + 9, 0.7F, 1.1F),
                        0.1 + (high + 0.4) * Brush.out(rise));
                b.sprite(
                        "cross",
                        rise < 0.6F ? 0 : 2,
                        at,
                        own ? 0.06 : 0.11,
                        0.0F,
                        i % 3 == 0 ? WHITE : DAWN,
                        1.0F - rise);
            }
        }
    }

    private static void parry(Brush b, FxEngine.Show s) {
        Vec3 way = s.to().multiply(1.0, 0.0, 1.0);
        way = way.lengthSqr() < 1.0E-4 ? b.ahead : way.normalize();
        Vec3 at = new Vec3(0.0, 1.2, 0.0).add(way.scale(ownEyes(s) ? 1.25 : 0.85)), side = new Vec3(-way.z, 0.0, way.x);
        Strokes.star(b, at, 0.85, SPARK, b.since(0, 6));
        b.hoop("shock", at, way, 0.25 + 0.75 * Brush.out(b.since(0, 8)), 0xFFE8C0, 0.9F * (1.0F - b.since(0, 8)));
        b.hoop(
                "thinring",
                at.add(way.scale(0.2)),
                way,
                0.2 + 1.1 * Brush.out(b.since(0, 11)),
                WHITE,
                0.8F * (1.0F - b.since(0, 11)));
        for (int i = 0; i < b.many(22); i++) {
            float angle = i * 0.2856F;
            Vec3 ray =
                    side.scale(Mth.cos(angle)).add(0.0, Mth.sin(angle), 0.0).add(way.scale(0.15 + 0.5 * b.random(i)));
            float own = b.since(b.random(i + 30) * 2.0F, 7.0F + 7.0F * b.random(i + 30));
            Vec3 tip = at.add(ray.scale(1.35 * Brush.out(own) * b.random(i + 60, 0.5F, 1.1F)))
                    .add(0.0, -0.9 * own * own, 0.0);
            b.strip(
                    "streak",
                    tip.subtract(ray.scale(0.32 * (1.0 - own))),
                    tip,
                    0.03,
                    0.0F,
                    i % 3 == 0 ? WHITE : i % 3 == 1 ? SPARK : 0xFF9C40,
                    0.0F,
                    own <= 0.0F ? 0.0F : 1.0F - own * own);
        }
        Vec3 slide = side.scale(-1.0).add(0.0, 0.5, 0.0).normalize();
        b.strip(
                "slash_steel",
                at.subtract(slide.scale(0.2)),
                at.add(slide.scale(1.5 * Brush.out(b.since(1, 6)))),
                0.14 * (1.0 - b.t),
                0.0F,
                WHITE,
                0.0F,
                1.0F - b.t);
    }

    private static void spellBlunted(Brush b, FxEngine.Show s) {
        Flavor made = Flavor.values()[s.amount()];
        double before = ownEyes(s) ? 1.45 : 0.95, middle = 1.15;
        float runs = Brush.out(b.since(0, 5)), fades = (1.0F - b.since(3, 10)) * (ownEyes(s) ? 0.45F : 1.0F);
        Strokes.pressure(
                b, "slash_steel", before, 0.2 + 0.85 * runs, middle - 0.55, middle + 0.55, WHITE, 0.75F * fades);
        Strokes.pressure(
                b, "wind", before + 0.12, 0.15 + 1.15 * runs, middle - 0.35, middle + 0.45, made.core, 0.9F * fades);
        b.sprite(
                "spark",
                b.t * 4.0F,
                b.at(before + 0.05, middle, 0.0),
                0.42 * (1.0 - b.since(0, 5)),
                0.6F,
                made.core,
                1.0F);
        for (int i = 0; i < b.many(16); i++) {
            int side = i % 2 == 0 ? 1 : -1;
            float own = b.since(b.random(i) * 2.0F, 6.0F + 4.0F * b.random(i + 20));
            double angle = side * (0.25 + 1.5 * Brush.out(own) * b.random(i + 40, 0.5F, 1.0F)),
                    out = before + 0.1 + 0.55 * own * b.random(i + 60),
                    high = middle + (b.random(i + 80) - 0.5) * 0.9 - 0.35 * own * own;
            Vec3 tip = b.round(angle, out, high),
                    tail = b.round(angle - side * 0.3 * (1.0 - own), out - 0.06, high + 0.04);
            b.strip(
                    "streak",
                    tail,
                    tip,
                    0.035,
                    0.0F,
                    i % 3 == 0 ? WHITE : i % 3 == 1 ? made.core : made.edge,
                    0.0F,
                    own <= 0.0F ? 0.0F : 1.0F - own * own);
        }
    }

    private static void swordGuard(Brush b, FxEngine.Show s) {
        int life = s.what().ticks();
        float ends = 1.0F - b.since(life - 3, life), run = b.since(0.5F, 4.5F);
        Vec3 hilt = tip(b, s, 0.12F), point = tip(b, s, 1.0F);
        b.strip("light", hilt, point, 0.05 + 0.02 * Mth.sin(b.age * 1.1F), 0.0F, STEEL, 0.55F * ends, 0.85F * ends);
        if (run > 0.0F && run < 1.0F) {
            b.sprite("spark", 1, hilt.lerp(point, run), 0.30, b.age * 0.2F, WHITE, Mth.sin(run * Mth.PI));
        }
        float ring = b.since(0, 7);
        if (!ownEyes(s)) {
            b.hoop(
                    "thinring",
                    hilt.lerp(point, 0.45),
                    look(b, s),
                    0.20 + 0.55 * Brush.out(ring),
                    STEEL,
                    0.7F * (1.0F - ring));
        }
    }

    private static void swordTurns(Brush b, FxEngine.Show s) {
        Vec3 way = s.to().multiply(1.0, 0.0, 1.0);
        way = way.lengthSqr() < 1.0E-4 ? b.ahead : way.normalize();
        Vec3 off = new Vec3(-way.z, 0.35, way.x).normalize(),
                at = way.scale(ownEyes(s) ? 1.15 : 0.80).add(0.0, 1.45, 0.0);
        Strokes.star(b, at, 0.75, WHITE, b.since(0, 5));
        Strokes.cut(b, at, off, 1.7, 0.07, STEEL, b.since(0, 7));
        for (int i = 0; i < b.many(20); i++) {
            float own = b.since(b.random(i) * 1.5F, 6.0F + 6.0F * b.random(i + 20));
            Vec3 ray = off.scale(1.0 + 0.8 * b.random(i + 40))
                    .add(0.0, 0.9 * (b.random(i + 60) - 0.4), 0.0)
                    .add(way.scale(0.7 * (b.random(i + 80) - 0.5)));
            Vec3 end = at.add(ray.scale(1.2 * Brush.out(own))).add(0.0, -0.9 * own * own, 0.0);
            b.strip(
                    "streak",
                    end.subtract(ray.scale(0.28 * (1.0 - own))),
                    end,
                    0.028,
                    0.0F,
                    i % 3 == 0 ? WHITE : SPARK,
                    0.0F,
                    own <= 0.0F ? 0.0F : 1.0F - own * own);
        }
    }

    private static void swordReady(Brush b, FxEngine.Show s) {
        float left = 1.0F - b.t, comes = b.since(0, 3), beat = 0.75F + 0.25F * Mth.sin(b.age * 0.9F);
        Vec3 hilt = tip(b, s, 0.12F), point = tip(b, s, 1.0F);
        b.strip("light", hilt, point, 0.07 * beat, 0.0F, 0xFFE9A0, 0.75F * comes, 0.95F * comes);
        b.sprite("spark", 1, point, 0.20 * beat, b.age * 0.15F, WHITE, comes);
        for (int i = 0; i < 3; i++) {
            float own = Mth.frac(b.age / 9.0F + i / 3.0F);
            b.sprite("mote", 1, hilt.lerp(point, own), 0.06, 0.0F, 0xFFE9A0, Mth.sin(own * Mth.PI) * comes);
        }
        b.ground(
                "thinring",
                Vec3.ZERO,
                0.45 + 0.65 * left,
                0,
                0xFFE9A0,
                0.8F * comes * Math.min(1.0F, left * 5.0F),
                true,
                0.006);
    }

    private static void swordAnswer(Brush b, FxEngine.Show s) {
        float out = b.since(2.6F, 4.6F), gone = b.since(5, 12);
        Strokes.dust(b, b.at(-0.5, 0.0, 0.0), 0.1, 1.0, 8, 0.18, DUST, b.since(0, 10), 30);
        if (out <= 0.0F) {
            return;
        }
        Vec3 way = look(b, s), from = tip(b, s, 0.25F), to = from.add(way.scale((s.size() - 1.0) * Brush.out(out)));
        b.strip("slash_steel", from, to, 0.16 * (1.0 - gone), 0.0F, WHITE, 0.15F * (1.0F - gone), 1.0F - gone);
        b.strip("light", from, to, 0.05 * (1.0 - gone * 0.6), 0.0F, 0xFFF0C0, 0.4F * (1.0F - gone), 1.0F - gone);
        for (int ring = 0; ring < 3; ring++) {
            float own = b.since(3.2F + ring * 0.6F, 9.0F + ring * 1.2F);
            if (own > 0.0F) {
                b.hoop(
                        "thinring",
                        from.lerp(to, 0.30 + 0.27 * ring),
                        way,
                        0.10 + (0.42 - 0.08 * ring) * Brush.out(own),
                        STEEL,
                        0.85F * (1.0F - own));
            }
        }
    }

    private static void swordAnswered(Brush b, FxEngine.Show s) {
        Vec3 heart = new Vec3(0.0, height(s) * 0.60, 0.0),
                front = heart.subtract(b.ahead.scale(width(s) * 0.5 + 0.05)),
                back = heart.add(b.ahead.scale(width(s) * 0.5 + 0.35));
        Strokes.star(b, front, 0.95, 0xFFF0C0, b.since(0, 6));
        Strokes.cut(b, heart, b.ahead, 1.9, 0.10, WHITE, b.since(0, 8));
        b.hoop(
                "shock",
                front,
                b.ahead,
                0.15 + 0.75 * Brush.out(b.since(0, 8)),
                0xFFE9A0,
                0.9F * (1.0F - b.since(0, 8)));
        Strokes.sparks(b, back, b.ahead.scale(1.3), 14, 1.5, 0.6, SPARK, b.since(0, 12), 40);
        Strokes.sparks(b, front, b.ahead.scale(-0.6), 7, 1.0, 0.9, STEEL, b.since(0, 9), 70);
    }
}
