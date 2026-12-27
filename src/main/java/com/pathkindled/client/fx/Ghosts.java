package com.pathkindled.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pathkindled.client.Graphics;
import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.combat.EffectDrawing;
import com.pathkindled.client.combat.ShaderPacks;
import com.pathkindled.client.motion.MotionPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

public final class Ghosts {
    private static final int FULL = LightTexture.FULL_BRIGHT;
    private static boolean drawing;

    private Ghosts() {}

    static int of(int all) {
        return Graphics.now().images() == Graphics.Images.FULL ? all : 1;
    }

    public static boolean drawing() {
        return drawing;
    }

    static void draw(
            Brush b,
            AbstractClientPlayer player,
            Vec3 at,
            float yaw,
            String motion,
            float moment,
            int dark,
            int light,
            float alpha,
            float gone,
            boolean strikes) {
        draw(b, player, at, yaw, motion, moment, dark, light, alpha, gone, strikes, true);
    }

    static void faint(Brush b, AbstractClientPlayer player, float yaw, int dark, int light, float alpha) {
        draw(b, player, Vec3.ZERO, yaw, null, 0, dark, light, alpha, 0.0F, true, !ShaderPacks.inUse());
    }

    private static void draw(
            Brush b,
            AbstractClientPlayer player,
            Vec3 at,
            float yaw,
            String motion,
            float moment,
            int dark,
            int light,
            float alpha,
            float gone,
            boolean strikes,
            boolean shines) {
        if (!strikes && Graphics.now().images() == Graphics.Images.OFF) {
            return;
        }
        if (alpha <= 0.02F || gone >= 1.0F || player.isSpectator()) {
            return;
        }
        // the figure around the camera would tint the whole view
        double beside = Math.hypot(b.eye.x - at.x, b.eye.z - at.z),
                above = Math.max(0.0, b.eye.y - at.y - player.getBbHeight());
        float near = Brush.ease((float) ((Math.hypot(beside, above) - 0.8) / 1.4));
        if (near <= 0.02F) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        MotionPlayer pose = motion == null ? null : MotionPlayer.moment(player, motion, moment);
        float body = player.yBodyRot,
                bodyOld = player.yBodyRotO,
                head = player.yHeadRot,
                headOld = player.yHeadRotO,
                pitch = player.getXRot(),
                pitchOld = player.xRotO;
        boolean invisible = player.isInvisible();
        player.yBodyRot = player.yBodyRotO = player.yHeadRot = player.yHeadRotO = yaw;
        player.setXRot(0.0F);
        player.xRotO = 0.0F;
        EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
        drawing = true;
        dispatcher.setRenderShadow(false);
        b.stack.pushPose();
        b.stack.translate(at.x, at.y, at.z);
        try {
            if (invisible) {
                player.setInvisible(false);
            }
            VertexConsumer out = b.buffers.getBuffer(shines ? FxSheet.BRIGHT : FxSheet.LIT);
            PoseStack stack = b.stack;
            Shade shade = new Shade(
                    out,
                    dark,
                    light,
                    shines ? FULL : b.light(at.add(0.0, 1.0, 0.0)),
                    alpha * near,
                    gone,
                    stack.last().pose().m31(),
                    b.age);
            AbilityAnimations.during(
                    player,
                    pose,
                    () -> dispatcher.render(
                            player, 0.0, 0.0, 0.0, yaw, 0.0F, stack, EffectDrawing.surfaces(type -> shade), FULL));
        } finally {
            b.stack.popPose();
            if (invisible) {
                player.setInvisible(true);
            }
            dispatcher.setRenderShadow(minecraft.options.entityShadows().get());
            drawing = false;
        }
        if (strikes && pose != null && gone < 0.5F && Graphics.now().trails() != Graphics.Trails.OFF) {
            Vec3 own = player.getPosition(0.0F);
            b.from(
                    at,
                    shifted -> pose.motion.trails.forEach(trail -> Trails.draw(
                            shifted,
                            pose,
                            trail,
                            own,
                            0.0F,
                            Trails.reach(player.getItemInHand(
                                    trail.right() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND)),
                            moment)));
        }
        player.yBodyRot = body;
        player.yBodyRotO = bodyOld;
        player.yHeadRot = head;
        player.yHeadRotO = headOld;
        player.setXRot(pitch);
        player.xRotO = pitchOld;
    }

    private static final class Shade implements VertexConsumer {
        private final VertexConsumer out;
        private final int dark, light, lit;
        private final float alpha, gone, foot, age;
        private final float[] x = new float[4], y = new float[4], z = new float[4];
        private final float u, v;
        private int corner;

        Shade(VertexConsumer out, int dark, int light, int lit, float alpha, float gone, float foot, float age) {
            this.out = out;
            this.dark = dark;
            this.light = light;
            this.lit = lit;
            this.alpha = alpha;
            this.gone = gone;
            this.foot = foot;
            this.age = age;
            FxSheet.Spot white = FxSheet.spot("white");
            this.u = white.u() + white.wide() / 2.0F;
            this.v = white.v() + white.high() / 2.0F;
        }

        @Override
        public VertexConsumer addVertex(float ax, float ay, float az) {
            x[corner] = ax;
            y[corner] = ay;
            z[corner] = az;
            return this;
        }

        @Override
        public VertexConsumer setNormal(float nx, float ny, float nz) {
            if (++corner == 4) {
                corner = 0;
                face(nx, ny, nz);
            }
            return this;
        }

        private void face(float nx, float ny, float nz) {
            float wide = length(0, 1), high = length(1, 2);
            boolean whole = gone <= 0.0F || Graphics.now().images() != Graphics.Images.FULL;
            int across = whole ? 1 : Mth.clamp(Math.round(wide / 0.16F), 1, 6),
                    down = whole ? 1 : Mth.clamp(Math.round(high / 0.16F), 1, 8);
            for (int i = 0; i < across; i++) {
                for (int j = 0; j < down; j++) {
                    float a0 = i / (float) across,
                            a1 = (i + 1) / (float) across,
                            b0 = j / (float) down,
                            b1 = (j + 1) / (float) down;
                    float mx = at(x, (a0 + a1) / 2, (b0 + b1) / 2),
                            my = at(y, (a0 + a1) / 2, (b0 + b1) / 2),
                            mz = at(z, (a0 + a1) / 2, (b0 + b1) / 2);
                    float rise = Mth.clamp((my - foot) / 2.0F, 0.0F, 1.0F), chance = hash(mx, my, mz);
                    float own = gone <= 0.0F
                            ? 0.0F
                            : Mth.clamp((gone * 1.7F - rise * 0.45F - chance * 0.35F) / 0.45F, 0.0F, 1.0F);
                    if (own >= 1.0F) {
                        continue;
                    }
                    float drift = own * own * 0.35F, less = own * 0.45F;
                    float tone =
                            Mth.clamp(0.42F + 0.40F * ny + 0.16F * nx - 0.10F * nz + 0.28F * (rise - 0.5F), 0.0F, 1.0F);
                    int color = Math.round(Mth.clamp(alpha * (1.0F - own), 0.0F, 1.0F) * 255.0F) << 24
                            | mix(16, tone) << 16
                            | mix(8, tone) << 8
                            | mix(0, tone);
                    float dx = nx * drift + (chance - 0.5F) * drift,
                            dy = drift * 1.4F,
                            dz = nz * drift + (hash(mz, mx, my) - 0.5F) * drift;
                    put(a0, b0, mx, my, mz, less, dx, dy, dz, color, nx, ny, nz);
                    put(a1, b0, mx, my, mz, less, dx, dy, dz, color, nx, ny, nz);
                    put(a1, b1, mx, my, mz, less, dx, dy, dz, color, nx, ny, nz);
                    put(a0, b1, mx, my, mz, less, dx, dy, dz, color, nx, ny, nz);
                }
            }
        }

        private void put(
                float a,
                float b,
                float mx,
                float my,
                float mz,
                float less,
                float dx,
                float dy,
                float dz,
                int color,
                float nx,
                float ny,
                float nz) {
            out.addVertex(
                    Mth.lerp(less, at(x, a, b), mx) + dx,
                    Mth.lerp(less, at(y, a, b), my) + dy,
                    Mth.lerp(less, at(z, a, b), mz) + dz,
                    color,
                    u,
                    v,
                    OverlayTexture.NO_OVERLAY,
                    lit,
                    nx,
                    ny,
                    nz);
        }

        private static float at(float[] of, float a, float b) {
            return Mth.lerp(b, Mth.lerp(a, of[0], of[1]), Mth.lerp(a, of[3], of[2]));
        }

        private float length(int a, int b) {
            return Mth.sqrt(
                    (x[a] - x[b]) * (x[a] - x[b]) + (y[a] - y[b]) * (y[a] - y[b]) + (z[a] - z[b]) * (z[a] - z[b]));
        }

        private static float hash(float a, float b, float c) {
            float value = Mth.sin(a * 91.7F + b * 47.3F + c * 73.1F) * 4375.85F;
            return value - Mth.floor(value);
        }

        private int mix(int shift, float tone) {
            return Mth.clamp(Math.round(Mth.lerp(tone, dark >> shift & 255, light >> shift & 255)), 0, 255);
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float ignoredU, float ignoredV) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int ignoredU, int ignoredV) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int ignoredU, int ignoredV) {
            return this;
        }
    }
}
