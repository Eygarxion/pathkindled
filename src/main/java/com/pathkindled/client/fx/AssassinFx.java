package com.pathkindled.client.fx;

import com.pathkindled.assassin.AssassinAbilities;
import com.pathkindled.client.combat.AbilityVisuals;
import com.pathkindled.kit.Fx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class AssassinFx {
    private static final int WHITE = 0xFFFFFF,
            SHADOW = 0x2C1458,
            VIOLET = 0xA884F0,
            BRIGHT = 0xE4D4FF,
            GLOOM = 0x6A48B8,
            VENOM = 0x86E044,
            ASH = 0x8A8894;
    private static final int[] CUTS = new int[AssassinAbilities.CUTS];

    static {
        for (int cut = 0; cut < CUTS.length; cut++) {
            CUTS[cut] = AssassinAbilities.cutTick(cut + 1);
        }
    }

    private static final float LANDS = AssassinAbilities.WALTZ_LANDS, TURNS = AssassinAbilities.WALTZ_TURNS;

    private AssassinFx() {}

    static void scenes() {
        FxEngine.scene(Fx.SHADOW_STEP, AssassinFx::shadowStep);
        FxEngine.scene(Fx.SHADOW_ARRIVE, (b, s) -> {
            float in = b.since(0, 8);
            for (int i = 0; i < b.many(14); i++) {
                double angle = b.random(i) * 6.283 + in * 2.4;
                Vec3 at = b.round(
                        angle, 1.5 * (1.0 - Brush.ease(in)) + 0.2, 0.15 + 1.5 * b.random(i + 20) * (0.4 + 0.6 * in));
                b.strip(
                        "wind",
                        at,
                        at.add(b.round(angle + 1.3, 0.55 * (1.0 - in), 0.12)),
                        0.10 * (1.0 - in),
                        0.0F,
                        i % 3 == 0 ? VIOLET : GLOOM,
                        0.9F * (1.0F - in),
                        0.0F);
            }
            b.ground("glow", Vec3.ZERO, 1.1 * (1.0 - in * 0.5), 0, SHADOW, 0.85F * (1.0F - in), false, 0.004);
        });
        FxEngine.scene(Fx.SMOKE_CAPSULE, AssassinFx::capsule);
        FxEngine.scene(Fx.SMOKE_CLOUD, AssassinFx::smoke);
        FxEngine.scene(Fx.HIDDEN, (b, s) -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (s.on() instanceof AbstractClientPlayer player
                    && player == minecraft.player
                    && AbilityVisuals.hidden(player)
                    && !(minecraft.getCameraEntity() == player
                            && minecraft.options.getCameraType().isFirstPerson())) {
                Ghosts.faint(
                        b,
                        player,
                        Mth.rotLerp(s.partial(), player.yBodyRotO, player.yBodyRot),
                        0x4A4C58,
                        0xA8ACBC,
                        0.30F);
            }
        });
        FxEngine.begin(Fx.THOUSAND_CUTS, what -> FxEngine.end(Fx.THOUSAND_CUTS, what.entity()));
        FxEngine.scene(Fx.THOUSAND_CUTS, AssassinFx::thousandCuts);
        FxEngine.begin(Fx.CUTS_LOST, what -> FxEngine.end(Fx.THOUSAND_CUTS, what.entity()));
        FxEngine.scene(Fx.CUTS_LOST, (b, s) -> {});
        FxEngine.scene(Fx.CUT, AssassinFx::cut);
        FxEngine.scene(Fx.KUNAI_READY, (b, s) -> {
            Vec3 hand = MageFx.hand(b, s, false);
            Vec3 look = s.on() == null ? b.ahead : s.on().getViewVector(s.partial());
            Quaternionf turn = Brush.along(look).rotateX(b.age < 4.0F ? -1.9F + b.age * 0.25F : -0.4F);
            b.model("kunai", null, 0, hand.add(0.0, 0.05, 0.0), turn, 1.05F, WHITE, Math.min(1.0F, b.age), false);
            if (b.age < 3.0F) {
                b.sprite(
                        "spark",
                        0,
                        hand.add(0.0, 0.2, 0.0),
                        0.28 * Mth.sin(b.age / 3.0F * Mth.PI),
                        0.4F,
                        0xD8FFB0,
                        1.0F);
            }
        });
        FxEngine.scene(Fx.KUNAI_HIT, (b, s) -> {
            Vec3 heart = new Vec3(0.0, s.on() == null ? 1.0 : s.on().getBbHeight() * 0.6, 0.0);
            Strokes.star(b, heart, 0.55, VENOM, b.since(0, 5));
            Strokes.drops(b, heart, b.ahead.scale(-0.3).add(0.0, 0.5, 0.0), 9, 0.14, 1.4, 0x6CD038, b.age, 0);
            double reach = s.size();
            if (reach > 0.5) {
                b.ground(
                        "shock",
                        Vec3.ZERO,
                        reach * Brush.out(b.since(1, 11)),
                        0,
                        0x8CE050,
                        0.8F * (1.0F - b.since(3, 12)),
                        true,
                        0.0);
            }
            for (int i = 0; i < b.many(5); i++) {
                float own = b.since(i, 14 + i);
                b.dull(
                        "smoke",
                        own * 8.0F,
                        heart.add((b.random(i) - 0.5) * 0.7, own * 0.7, (b.random(i + 9) - 0.5) * 0.7),
                        0.2 + 0.2 * own,
                        i,
                        0x7CB848,
                        0.6F * (1.0F - own) * Math.min(1.0F, own * 5.0F));
            }
        });
        FxEngine.scene(Fx.VENOM_COAT, AssassinFx::coat);
        FxEngine.scene(Fx.PLAGUE_CLOUD, AssassinFx::plague);
        FxEngine.scene(Fx.FAN_SPREAD, AssassinFx::fan);
        FxEngine.scene(Fx.FAN_LOOSE, (b, s) -> {
            float open = Brush.out(b.since(0, 5));
            Strokes.crescent(
                    b,
                    "slash_steel",
                    new Vec3(0.0, 1.32, 0.0),
                    0.75,
                    1.25,
                    0.85,
                    Mth.lerp(open, 0.85, -1.15),
                    0.0,
                    0xE8E0FF,
                    0.95F * (1.0F - b.since(3, 8)),
                    true);
            Strokes.sparks(b, b.at(0.8, 1.32, 0.0), b.ahead, 6, 1.4, 1.1, BRIGHT, b.since(0, 7), 0);
        });
        FxEngine.scene(Fx.WALTZ_DASH, AssassinFx::waltzDash);
        FxEngine.scene(Fx.BLADE_WALTZ, AssassinFx::waltz);
        FxEngine.scene(Fx.WALTZ_HIT, (b, s) -> {
            Vec3 heart = new Vec3(0.0, s.on() == null ? 1.0 : s.on().getBbHeight() * 0.58, 0.0);
            Strokes.cut(b, heart, b.right.add(0.0, 0.14, 0.0), 1.15, 0.08, VIOLET, b.since(0, 9));
            Strokes.cut(
                    b,
                    heart.add(0.0, 0.18, 0.0),
                    b.right.scale(-1.0).add(0.0, 0.10, 0.0),
                    0.95,
                    0.06,
                    BRIGHT,
                    b.since(1.5F, 10));
            Strokes.sparks(b, heart, b.right.scale(-0.7), 7, 1.4, 0.9, BRIGHT, b.since(0, 8), 0);
        });
        FxEngine.scene(Fx.BLADE_STRIKE, (b, s) -> {
            int color = s.amount() == 0 ? VIOLET : s.amount() == 1 ? BRIGHT : VENOM;
            Vec3 back = s.to().normalize().scale(-0.7);
            Strokes.star(b, Vec3.ZERO, 0.42, color, b.since(0, 5));
            Strokes.sparks(b, Vec3.ZERO, back, 6, 1.0, 1.3, color, b.t, 0);
        });
        FxEngine.scene(Fx.LOTUS_BLOOM, AssassinFx::lotus);
        FxEngine.scene(Fx.LOTUS_DAGGER, AssassinFx::lotusDagger);
        FxEngine.scene(Fx.LOTUS_HIT, (b, s) -> {
            Vec3 heart = new Vec3(0.0, s.on() == null ? 1.0 : s.on().getBbHeight() * 0.6, 0.0);
            Strokes.star(b, heart, 0.62, VIOLET, b.since(0, 6));
            Strokes.cut(b, heart, b.ahead.add(0.0, 0.1, 0.0), 0.8, 0.055, BRIGHT, b.since(0, 8));
            Strokes.sparks(b, heart, b.ahead.scale(0.6), 6, 1.3, 1.1, BRIGHT, b.since(0, 8), s.amount() * 9);
        });
    }

    private static void shadowStep(Brush b, FxEngine.Show s) {
        if (s.on() instanceof AbstractClientPlayer player) {
            Vec3 old = s.what().to().subtract(player.getPosition(s.partial()));
            Ghosts.draw(
                    b,
                    player,
                    old,
                    s.what().yaw(),
                    "shadow_leave",
                    b.age * 0.8F,
                    SHADOW,
                    VIOLET,
                    0.92F,
                    b.since(5, 15),
                    false);
            float pull = b.since(0, 7);
            Vec3 way = old.scale(-1.0);
            for (int i = 0; i < 5 && pull < 1.0F; i++) {
                Vec3 side = new Vec3(b.random(i) - 0.5, b.random(i + 9) * 1.3, b.random(i + 18) - 0.5).scale(0.7);
                b.strip(
                        "wind",
                        old.add(side).add(way.scale(Brush.in(pull))),
                        old.add(side.scale(0.6)).add(way.scale(Math.min(1.0, pull * 1.8))),
                        0.10,
                        b.age * 0.1F,
                        i % 2 == 0 ? VIOLET : GLOOM,
                        0.0F,
                        0.9F * (1.0F - pull));
            }
            b.from(old, there -> {
                there.ground(
                        "glow",
                        Vec3.ZERO,
                        1.2 * (1.0 - b.since(2, 14) * 0.6),
                        0,
                        SHADOW,
                        0.9F * (1.0F - b.since(6, 15)),
                        false,
                        0.004);
                for (int i = 0; i < b.many(10); i++) {
                    float own = b.since(b.random(i + 30) * 5.0F, 8.0F + b.random(i + 30) * 7.0F);
                    there.dull(
                            "smoke",
                            own * 8.0F,
                            there.round(
                                    b.random(i + 40) * 6.283, 0.25 + 0.35 * own, 0.15 + 0.7 * own * b.random(i + 50)),
                            0.16 + 0.16 * own,
                            i,
                            GLOOM,
                            own > 0.0F ? 0.75F * (1.0F - own) : 0.0F);
                }
            });
        }
    }

    private static void capsule(Brush b, FxEngine.Show s) {
        Vec3 hand = MageFx.hand(b, s, false);
        float fall = b.since(3.4F, 5.0F);
        Vec3 at = fall <= 0.0F ? hand : hand.lerp(b.at(0.55, 0.12, -0.2), Brush.in(fall));
        b.model(
                "smoke_capsule",
                null,
                0,
                at,
                new Quaternionf().rotationXYZ(b.age * 0.9F, 0.4F, b.age * 0.6F),
                0.95F,
                WHITE,
                1.0F,
                false);
        b.sprite("ember", (int) b.age, at.add(0.0, 0.22, 0.0), 0.06, 0.0F, 0xFFC060, 1.0F);
        Strokes.sparks(
                b,
                at.add(0.0, 0.2, 0.0),
                new Vec3(0.0, 0.5, 0.0),
                4,
                0.5,
                1.2,
                0xFFD890,
                Mth.frac(b.age * 0.34F) * 0.98F + 0.01F,
                (int) (b.age / 3.0F) * 40);
    }

    private static void smoke(Brush b, FxEngine.Show s) {
        double reach = s.size();
        int life = s.what().ticks();
        float open = Brush.out(b.since(0, 14)), left = 1.0F - b.since(life - 26, life);
        Strokes.star(b, new Vec3(0.0, 0.25, 0.0), 0.9, 0xE8E4F4, b.since(0, 4));
        int wall = Math.max(b.many(reach * 11.0), (int) (reach * 5.0));
        double wide = Mth.clamp(Math.sqrt(reach * 11.0 / wall), 1.0, 1.35);
        for (int i = 0; i < wall; i++) {
            float layer = b.random(i + 700);
            double angle = i * 2.399 + b.age * 0.006 * (layer - 0.5),
                    far = reach * Math.sqrt((i + 0.5) / wall) * (0.18 + 0.82 * open);
            double high = 0.35 + 1.35 * layer * open + 0.12 * Mth.sin(b.age * 0.07F + i);
            float thin = Mth.clamp(left * 1.5F - (float) (far / reach) * (1.0F - left), 0.0F, 1.0F)
                    * Math.min(1.0F, b.age / 3.0F);
            Vec3 at = b.round(angle, far, 0.0);
            int tone = layer < 0.35F ? 0x5E5C68 : layer < 0.7F ? ASH : 0xB6B4C0;
            b.cloud(
                    "smoke",
                    1 + (i + b.age * 0.05F) % 4,
                    at.add(0.0, b.floor(at) + high, 0.0),
                    (0.62 + 0.55 * b.random(i + 740)) * wide,
                    i * 1.1F,
                    tone,
                    0.62F * thin);
        }
        for (int i = 0; i < b.many(14); i++) {
            float own = b.since(b.random(i) * 2.0F, 13.0F + b.random(i) * 9.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 at = b.round(
                        b.random(i + 40) * 6.283,
                        0.3 + 1.1 * own * b.random(i + 60),
                        0.4 + 2.5 * Mth.sin(own * 2.2F) * b.random(i + 80, 0.5F, 1.0F));
                b.dull("smoke", own * 8.0F, at, 0.45 + 0.6 * own, i, 0xCAC8D4, 0.8F * (1.0F - own));
            }
        }
        b.ground(
                "shock",
                Vec3.ZERO,
                reach * Brush.out(b.since(0, 9)),
                0,
                0xC4C2CE,
                0.7F * (1.0F - b.since(2, 10)),
                false,
                0.0);
    }

    private static void thousandCuts(Brush b, FxEngine.Show s) {
        if (!(s.on() instanceof AbstractClientPlayer player) || s.target() == null) {
            return;
        }
        Vec3 to = s.to(), way = new Vec3(to.x, 0.0, to.z);
        way = way.lengthSqr() < 0.01 ? b.ahead : way.normalize();
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        double stand = s.target().getBbWidth() * 0.5 + 0.95;
        Ultimates.shadowPool(b, to, CUTS[CUTS.length - 1] + 2.0F);
        for (int cut = 0; cut < CUTS.length; cut++) {
            float moment = b.age - CUTS[cut] + 5.0F;
            if (moment < 0.0F || moment > 14.0F) {
                continue;
            }
            float come = Math.min(1.0F, moment / 2.0F), gone = Mth.clamp((moment - 6.0F) / 7.0F, 0.0F, 1.0F);
            boolean all = cut == 8;
            int kind = cut % 4;
            if (kind == 0 || all) {
                shadow(
                        b,
                        player,
                        to.add(side.scale(-stand * 0.95)).add(way.scale(-0.35)),
                        to,
                        "clone_rise",
                        moment,
                        come,
                        gone,
                        false);
            }
            if (kind == 1 || all) {
                shadow(
                        b,
                        player,
                        to.add(side.scale(stand * 0.95)).add(way.scale(-0.35)),
                        to,
                        "clone_fall",
                        moment,
                        come,
                        gone,
                        false);
            }
            if (kind == 2 || all) {
                double run = Mth.lerp(Brush.ease(moment / 10.0F), 1.5, -1.5);
                Vec3 at = to.add(way.scale(stand * 1.05)).add(side.scale(run));
                shadow(b, player, at, to.add(side.scale(run * 0.55)), "clone_pass", moment, come, gone, false);
            }
            boolean far = way.dot(to) > stand + 0.9;
            if ((kind == 3 || cut == 9) && far) {
                shadow(
                        b,
                        player,
                        to.add(way.scale(-stand)),
                        to,
                        cut == 9 ? "thousand_cuts" : "clone_front",
                        cut == 9 ? moment + CUTS[9] - 5.0F : moment,
                        come,
                        cut == 9 ? Mth.clamp((moment - 9.0F) / 5.0F, 0.0F, 1.0F) : gone,
                        true);
            }
        }
    }

    private static void shadow(
            Brush b,
            AbstractClientPlayer player,
            Vec3 at,
            Vec3 target,
            String motion,
            float moment,
            float come,
            float gone,
            boolean clear) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(target.x - at.x), target.z - at.z));
        Ghosts.draw(
                b,
                player,
                at,
                yaw,
                motion,
                moment,
                clear ? 0x5A34A8 : SHADOW,
                clear ? BRIGHT : VIOLET,
                (clear ? 0.95F : 0.82F) * come,
                gone,
                true);
        b.from(
                at,
                there -> there.ground("glow", Vec3.ZERO, 0.75, 0, SHADOW, 0.8F * come * (1.0F - gone), false, 0.004));
    }

    private static void cut(Brush b, FxEngine.Show s) {
        Vec3 heart = new Vec3(0.0, s.on() == null ? 1.0 : s.on().getBbHeight() * 0.58, 0.0);
        int cut = s.amount();
        if (cut == 9) {
            Ultimates.cutsStay(b, heart);
            Strokes.star(b, heart, 1.15, BRIGHT, b.since(0, 7));
            Strokes.sparks(b, heart, new Vec3(0.0, 0.2, 0.0), 20, 2.0, 2.2, BRIGHT, b.since(0, 13), 0);
            return;
        }
        double[][] lines = {{1.0, 0.85}, {-1.0, -0.85}, {1.0, 0.04}, {-0.8, -1.0}};
        for (int line = 0; line < (cut == 8 ? 3 : 1); line++) {
            double[] own = lines[(cut + line) % 4];
            Strokes.cut(
                    b,
                    heart.add(0.0, (line - 0.5) * 0.12, 0.0),
                    b.right.scale(own[0]).add(0.0, own[1], 0.0),
                    1.25,
                    0.075,
                    VIOLET,
                    b.since(line * 0.7F, 9 + line * 0.7F));
        }
        Strokes.sparks(
                b,
                heart,
                b.right.scale(lines[cut % 4][0] * 0.6).add(0.0, lines[cut % 4][1] * 0.6, 0.0),
                5,
                1.2,
                0.9,
                BRIGHT,
                b.since(0, 7),
                cut * 13);
    }

    private static void coat(Brush b, FxEngine.Show s) {
        if (!(s.on() instanceof AbstractClientPlayer player)
                || !AbilityVisuals.coated(player.getId())
                || AbilityVisuals.hidden(player)) {
            return;
        }
        boolean own = Minecraft.getInstance().getCameraEntity() == player
                && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        Vec3 look = player.getViewVector(s.partial()), eye = new Vec3(0.0, player.getEyeHeight(), 0.0);
        float turn = Mth.rotLerp(s.partial(), player.yBodyRotO, player.yBodyRot);
        Vec3 ahead = Vec3.directionFromRotation(0.0F, turn), right = Vec3.directionFromRotation(0.0F, turn + 90.0F);
        if (b.age > 3.0F && b.age < 12.0F) {
            Vec3 hilt = MageFx.hand(b, s, true);
            float up = b.since(3, 11);
            for (int i = 0; i < 6; i++) {
                b.sprite(
                        "drop",
                        i,
                        hilt.add(
                                (b.random(i) - 0.5) * 0.2,
                                0.05 + up * 0.8 * b.random(i + 9, 0.7F, 1.0F),
                                (b.random(i + 18) - 0.5) * 0.2),
                        0.06,
                        0.0F,
                        0xA8F060,
                        Mth.sin(up * Mth.PI));
            }
        }
        for (int hand = 0; hand < 2; hand++) {
            if (hand == 1 && player.getOffhandItem().isEmpty()) {
                continue;
            }
            float beat = b.age / 15.0F + hand * 0.5F, fall = Mth.frac(beat) * 15.0F / 11.0F;
            if (fall >= 1.0F) {
                continue;
            }
            double side = (hand == 0) == (player.getMainArm() == HumanoidArm.RIGHT) ? 1.0 : -1.0;
            float where = b.random(Mth.floor(beat) * 5 + hand);
            Vec3 from = own
                    ? eye.add(look.scale(0.85))
                            .add(right.scale(side * (0.42 + 0.12 * where)))
                            .add(0.0, -0.30, 0.0)
                    : ahead.scale(0.35 + 0.55 * where)
                            .add(right.scale(side * 0.40))
                            .add(0.0, 0.82, 0.0);
            b.sprite(
                    "drop",
                    0,
                    from.add(0.0, -0.75 * fall * fall, 0.0),
                    own ? 0.022 : 0.055,
                    0.0F,
                    VENOM,
                    1.0F - fall * fall);
        }
    }

    private static void plague(Brush b, FxEngine.Show s) {
        double reach = s.size();
        int life = s.what().ticks() - Ultimates.trace(Fx.PLAGUE_CLOUD);
        float creep = Brush.out(b.since(4, 26)),
                left = 1.0F - b.since(life - 22, life),
                shown = Math.min(1.0F, b.age / 6.0F) * left;
        if (b.age < 22.0F && s.on() instanceof AbstractClientPlayer) {
            Vec3 hand = MageFx.hand(b, s, false);
            for (int i = 0; i < 12; i++) {
                float own = Mth.frac(b.age * 0.085F + b.random(i));
                Vec3 at = hand.add(b.right.scale(-own * 0.5))
                        .add(
                                (b.random(i + 20) - 0.5) * 0.4 * own,
                                -own * own * 1.0,
                                (b.random(i + 40) - 0.5) * 0.4 * own);
                b.dull(
                        "smoke",
                        own * 6.0F,
                        at,
                        0.10 + 0.24 * own,
                        i,
                        0xB4C850,
                        0.8F * (1.0F - own) * Math.min(1.0F, (22.0F - b.age) / 6.0F));
            }
        }
        Vec3 start = s.on() == null ? Vec3.ZERO : s.what().to().subtract(s.on().getPosition(s.partial()));
        b.from(start, there -> Ultimates.plagueSkull(there, reach, life));
        if (left <= 0.0F) {
            return;
        }
        b.from(start, there -> {
            there.ground("glow", Vec3.ZERO, reach * 1.1 * creep, 0, 0x7C9C28, 0.75F * shown, false, 0.002);
            there.ground(
                    "thinring",
                    Vec3.ZERO,
                    reach * creep,
                    0,
                    0xC8E058,
                    (0.55F + 0.15F * Mth.sin(b.age * 0.14F)) * shown,
                    true,
                    0.006);
            int low = b.many(reach * 14.0);
            for (int i = 0; i < low; i++) {
                double angle = i * 2.399 + b.age * 0.004 * (i % 2 == 0 ? 1 : -1),
                        far = reach * 0.97 * Math.sqrt((i + 0.5) / low) * creep;
                Vec3 at = there.round(angle, far, 0.0);
                double breath = 0.10 * Mth.sin(b.age * 0.06F + i * 1.3F);
                there.dull(
                        "smoke",
                        1 + (i + b.age * 0.03F) % 4,
                        at.add(0.0, there.floor(at) + 0.28 + 0.30 * b.random(i) + breath, 0.0),
                        0.50 + 0.45 * b.random(i + 200),
                        i,
                        i % 3 == 0 ? 0xA8B83C : i % 3 == 1 ? 0x7E9C30 : 0x5E7A2C,
                        0.66F * shown);
            }
            int hem = b.many(reach * 7.0);
            for (int i = 0; i < hem; i++) {
                double angle = (i + b.random(i + 400)) * 6.283 / hem;
                float roll = Mth.frac(b.age * 0.022F + b.random(i + 420));
                Vec3 at = there.round(angle, reach * creep * (0.90 + 0.10 * roll), 0.0);
                there.dull(
                        "smoke",
                        2 + roll * 5.0F,
                        at.add(0.0, there.floor(at) + 0.18 + 0.28 * Mth.sin(roll * Mth.PI), 0.0),
                        0.34 + 0.12 * roll,
                        i,
                        0xBCD050,
                        0.75F * shown * Mth.sin(roll * Mth.PI));
            }
            for (int i = 0; i < b.many(reach * 4.0); i++) {
                float own = Mth.frac(b.age * 0.02F + b.random(i + 500));
                int turn = Mth.floor(b.age * 0.02F + b.random(i + 500));
                Vec3 at = there.round(
                        b.random(i + turn * 7 + 520) * 6.283,
                        reach * creep * b.random(i + turn * 5 + 540),
                        0.3 + own * 1.3);
                there.sprite(
                        i % 4 == 0 ? "skull" : "mote",
                        i % 4 == 0 ? 0 : 2,
                        at,
                        i % 4 == 0 ? 0.13 : 0.05,
                        0.0F,
                        i % 4 == 0 ? 0xD8F080 : 0xD0E860,
                        0.8F * shown * Mth.sin(own * Mth.PI));
            }
        });
    }

    private static void fan(Brush b, FxEngine.Show s) {
        Vec3 hand = MageFx.hand(b, s, false);
        float open = Brush.out(b.since(1, 3.4F));
        int knives = s.amount();
        Vec3 up = new Vec3(0.0, 1.0, 0.0),
                out = b.right.scale(0.55).add(b.ahead.scale(0.6)).normalize();
        for (int i = 0; i < knives; i++) {
            double angle = (i - (knives - 1) / 2.0) * 0.30 * open;
            Vec3 way = up.scale(Math.cos(angle))
                    .add(b.ahead.scale(Math.sin(angle)))
                    .add(out.scale(0.25))
                    .normalize();
            b.model(
                    "fan_blade",
                    null,
                    0,
                    hand.add(way.scale(0.42)),
                    Brush.along(way).rotateZ(0.9F),
                    0.80F,
                    WHITE,
                    Math.min(1.0F, b.age),
                    false);
        }
        if (open > 0.6F) {
            float glint = (open - 0.6F) / 0.4F;
            double angle = (glint - 0.5) * 0.30 * knives;
            Vec3 way = up.scale(Math.cos(angle))
                    .add(b.ahead.scale(Math.sin(angle)))
                    .add(out.scale(0.25))
                    .normalize();
            b.sprite("spark", 0, hand.add(way.scale(0.95)), 0.26, 0.5F, WHITE, Mth.sin(glint * Mth.PI));
        }
    }

    private static void waltzDash(Brush b, FxEngine.Show s) {
        if (!(s.on() instanceof AbstractClientPlayer player)) {
            return;
        }
        Vec3 old = s.what().to().subtract(player.getPosition(s.partial()));
        double way = Math.max(0.5, s.size()), gone = old.horizontalDistance() / way;
        float runs = s.what().ticks() - 10.0F;
        for (int i = 0; i < Ghosts.of(3); i++) {
            float share = i / 3.0F, since = share * runs;
            if (gone > share + 0.15F) {
                Ghosts.draw(
                        b,
                        player,
                        old.scale(1.0 - share / gone),
                        s.what().yaw(),
                        "blade_waltz",
                        1.0F + i,
                        SHADOW,
                        VIOLET,
                        0.60F,
                        b.since(since + 1.0F, since + 8.0F),
                        false);
            }
        }
        for (int i = 0; i < 5; i++) {
            Vec3 high = new Vec3(0.0, 0.35 + i * 0.3, 0.0).add(b.right.scale((b.random(i) - 0.5) * 0.8));
            float thins = b.since(1.0F + i * 0.5F, runs + 5.0F + i * 0.5F);
            b.strip(
                    "ray",
                    old.scale(1.0 - thins).add(high),
                    high,
                    0.045 * (1.0 - thins),
                    0.0F,
                    i % 2 == 0 ? VIOLET : BRIGHT,
                    0.0F,
                    0.9F * (1.0F - thins));
        }
        Strokes.dust(b, old, 0.2, 1.1, 8, 0.20, 0x9088A0, b.since(0, 11), 40);
    }

    private static void waltz(Brush b, FxEngine.Show s) {
        if (!(s.on() instanceof AbstractClientPlayer player)) {
            return;
        }
        float body = Mth.rotLerp(s.partial(), player.yBodyRotO, player.yBodyRot), end = LANDS + TURNS;
        double reach = s.size(),
                front = Math.toRadians(Mth.wrapDegrees(body - s.what().yaw())),
                hand = player.getMainArm() == HumanoidArm.LEFT ? -1.0 : 1.0;
        Vec3 foot = b.round(front, 0.35, 0.0);
        b.ground(
                "cracks",
                foot,
                0.95 * Brush.out(b.since(1, 4)),
                1,
                0x2A2432,
                0.85F * (1.0F - b.since(end - 4.0F, end + 5.0F)),
                false,
                0.002);
        b.ground(
                "shock",
                foot,
                1.7 * Brush.out(b.since(1, 8)),
                0,
                0xB0A8C0,
                0.8F * (1.0F - b.since(2, 9)),
                false,
                0.003);
        Strokes.dust(b, foot, 0.2, 1.3, 10, 0.20, 0x9088A0, b.since(1, 13), 40);
        for (int behind = Ghosts.of(2); behind > 0; behind--) {
            float moment = b.age - 1.1F * behind;
            if (moment > LANDS && b.age < end + 1.0F) {
                Ghosts.draw(
                        b,
                        player,
                        Vec3.ZERO,
                        body,
                        "waltz_turn",
                        moment,
                        SHADOW,
                        VIOLET,
                        0.42F / behind * (1.0F - b.since(end - 3.0F, end + 1.0F)),
                        0.0F,
                        false);
            }
        }
        float left = 1.0F - b.since(end, end + 5.0F);
        if (b.age > LANDS && left > 0.0F) {
            for (int blade = 0; blade < s.amount(); blade++) {
                double off = front + blade * Math.PI * hand,
                        tilt = blade == 0 ? 0.10 : -0.10,
                        high = 1.04 + blade * 0.07;
                double head = off + hand * lead(b.age);
                Strokes.crescent(
                        b,
                        "slash_violet",
                        new Vec3(0.0, high, 0.0),
                        reach * 0.42,
                        reach,
                        off + hand * lead(b.age - 4.0F),
                        head,
                        tilt,
                        WHITE,
                        left,
                        true);
                Strokes.crescent(
                        b,
                        "slash_steel",
                        new Vec3(0.0, high + 0.02, 0.0),
                        reach * 0.82,
                        reach * 1.02,
                        off + hand * lead(b.age - 1.8F),
                        head,
                        tilt * 1.2,
                        BRIGHT,
                        left,
                        true);
            }
            b.ground("thinring", Vec3.ZERO, reach, 0, VIOLET, 0.75F * left * b.since(LANDS, LANDS + 3.0F), true, 0.004);
        }
        for (int i = 0; i < b.many(16); i++) {
            float born = LANDS + 1.0F + i * TURNS / 16.0F, own = b.since(born, born + 8.0F);
            if (own > 0.0F && own < 1.0F) {
                Vec3 at = b.round(
                        front + hand * lead(born) + (s.amount() > 1 ? i % 2 * Math.PI : 0.0),
                        reach * (0.95 + 0.35 * own),
                        1.0 + own * 0.2);
                b.sprite("petal", i + b.age * 0.3F, at, 0.09, own * 4.0F + i, 0xC8A8FF, 1.0F - own);
            }
        }
    }

    private static double lead(float tick) {
        return Math.toRadians(AssassinAbilities.WALTZ_BEGINS - 360.0 * Mth.clamp((tick - LANDS) / TURNS, 0.0F, 1.0F));
    }

    private static void lotus(Brush b, FxEngine.Show s) {
        Ultimates.lotusScatters(b, s);
        float left = 1.0F - b.since(38, 46);
        for (int row = 0; row < 3; row++) {
            int petals = 6 + row * 2;
            float opened = Brush.ease(b.since(row * 10.0F, 6.0F + row * 10.0F)), closed = Brush.ease(b.since(34, 42));
            if (opened <= 0.0F) {
                continue;
            }
            for (int i = 0; i < petals; i++) {
                double angle = (i + row * 0.5) * 6.283 / petals + b.age * 0.02 * (row % 2 == 0 ? 1 : -1);
                double lean = Mth.lerp(opened * (1.0F - closed), -0.35, 1.18 - row * 0.30);
                Vec3 foot = b.round(angle, 0.42 + 0.16 * row, 0.06 + b.floor(Vec3.ZERO) + 0.10 * row),
                        way = b.round(angle, 1.0, 0.0);
                b.model(
                        "lotus_petal",
                        null,
                        0,
                        foot,
                        Brush.along(way).rotateX((float) -lean),
                        (0.65F + 0.55F * opened) * (0.85F + 0.22F * row),
                        WHITE,
                        Math.min(1.0F, opened * 3.0F) * left,
                        false);
            }
            float flash = b.since(5.0F + row * 10.0F, 12.0F + row * 10.0F);
            if (flash > 0.0F && flash < 1.0F) {
                b.level(
                        "ring",
                        new Vec3(0.0, 0.5 + row * 0.45, 0.0),
                        0.6 + 1.8 * Brush.out(flash),
                        b.age * 0.1F,
                        VIOLET,
                        0.7F * (1.0F - flash));
            }
        }
        b.ground("glow", Vec3.ZERO, 2.0, 0, 0x7848D8, 0.55F * left * Math.min(1.0F, b.age / 6.0F), true, 0.004);
        for (int i = 0; i < b.many(12); i++) {
            float own = Mth.frac(b.age * 0.035F + b.random(i));
            b.sprite(
                    "petal",
                    i + b.age * 0.2F,
                    b.round(b.random(i + 20) * 6.283 + own * 3.0, 0.8 + own * 1.2, 0.2 + own * 1.8),
                    0.08,
                    own * 5.0F,
                    0xC8A8FF,
                    Mth.sin(own * Mth.PI) * left);
        }
    }

    private static void lotusDagger(Brush b, FxEngine.Show s) {
        if (s.target() == null) {
            return;
        }
        Vec3 goal = s.to().add(0.0, s.target().getBbHeight() * 0.6, 0.0), level = new Vec3(goal.x, 0.0, goal.z);
        Vec3 out = level.lengthSqr() < 0.01 ? b.ahead : level.normalize(), side = new Vec3(-out.z, 0.0, out.x);
        Vec3 start = out.scale(0.6).add(0.0, 0.75 + 0.35 * s.amount(), 0.0);
        double swing = (s.amount() % 2 == 0 ? 0.55 : -0.55) * Math.min(1.0, goal.length() / 4.0);
        Vec3 now = course(start, goal, side, swing, b.t),
                soon = course(start, goal, side, swing, Math.min(1.0F, b.t + 0.06F)),
                was = course(start, goal, side, swing, Math.max(0.0F, b.t - 0.45F));
        Vec3 way = soon.subtract(now).lengthSqr() < 1.0E-6
                ? goal.subtract(start).normalize()
                : soon.subtract(now).normalize();
        b.model("fan_blade", null, 0, now, Brush.along(way).rotateZ(b.age * 0.8F), 1.05F, WHITE, 1.0F, false);
        b.strip("ray", was, now, 0.06, 0.0F, VIOLET, 0.0F, 0.95F);
        b.strip("ray", was.lerp(now, 0.4), now, 0.025, 0.0F, WHITE, 0.0F, 1.0F);
    }

    private static Vec3 course(Vec3 from, Vec3 to, Vec3 side, double swing, float t) {
        return from.lerp(to, t)
                .add(side.scale(Math.sin(t * Math.PI) * swing))
                .add(0.0, Math.sin(t * Math.PI) * 0.25, 0.0);
    }
}
