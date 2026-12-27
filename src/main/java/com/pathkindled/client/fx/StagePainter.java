package com.pathkindled.client.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class StagePainter {
    private static final int FULL = LightTexture.FULL_BRIGHT;
    private static final int STEPS = 14;

    private final PoseStack.Pose pose;
    private final MultiBufferSource buffers;
    private final Vector3f right = new Vector3f(), up = new Vector3f();
    private final Vector3f a = new Vector3f(), b = new Vector3f(), corner = new Vector3f();
    private final float shown;

    public StagePainter(PoseStack stack, MultiBufferSource buffers, float yaw, float pitch, float shown) {
        this.pose = stack.last();
        this.buffers = buffers;
        this.shown = shown;
        Quaternionf back = new Quaternionf()
                .rotateX(-pitch * Mth.DEG_TO_RAD)
                .rotateY(yaw * Mth.DEG_TO_RAD)
                .conjugate();
        back.transform(right.set(-1.0F, 0.0F, 0.0F));
        back.transform(up.set(0.0F, 1.0F, 0.0F));
    }

    public enum Kind {
        BRIGHT,
        LIT;

        private RenderType type() {
            return this == BRIGHT ? FxSheet.BRIGHT : FxSheet.LIT;
        }
    }

    private int color(int rgb, float alpha) {
        return Math.round(Mth.clamp(alpha * shown, 0.0F, 1.0F) * 255.0F) << 24 | rgb;
    }

    private void put(VertexConsumer out, float x, float y, float z, int color, float u, float v) {
        pose.pose().transformPosition(x, y, z, corner);
        out.addVertex(corner.x, corner.y, corner.z, color, u, v, OverlayTexture.NO_OVERLAY, FULL, 0.0F, -1.0F, 0.0F);
    }

    private void quad(
            Kind kind,
            String picture,
            float frame,
            float x,
            float y,
            float z,
            Vector3f half,
            Vector3f high,
            int rgb,
            float alpha) {
        int color = color(rgb, alpha);
        if (color >>> 24 < 5) {
            return;
        }
        FxSheet.Spot spot = FxSheet.spot(picture);
        float u0 = spot.u() + spot.wide() * Mth.clamp((int) frame, 0, spot.frames().length - 1),
                u1 = u0 + spot.wide(),
                v0 = spot.v(),
                v1 = v0 + spot.high();
        VertexConsumer out = buffers.getBuffer(kind.type());
        put(out, x - half.x + high.x, y - half.y + high.y, z - half.z + high.z, color, u0, v0);
        put(out, x - half.x - high.x, y - half.y - high.y, z - half.z - high.z, color, u0, v1);
        put(out, x + half.x - high.x, y + half.y - high.y, z + half.z - high.z, color, u1, v1);
        put(out, x + half.x + high.x, y + half.y + high.y, z + half.z + high.z, color, u1, v0);
    }

    public static void hide(
            PoseStack stack, MultiBufferSource.BufferSource buffers, Vector3f middle, Vector3f half, Vector3f high) {
        FxSheet.Spot spot = FxSheet.spot("white");
        float u = spot.u() + spot.wide() / 2.0F, v = spot.v() + spot.high() / 2.0F;
        VertexConsumer out = buffers.getBuffer(FxSheet.SOLID);
        PoseStack.Pose pose = stack.last();
        for (int corner = 0; corner < 4; corner++) {
            float a = corner < 2 ? -1.0F : 1.0F, b = corner == 0 || corner == 3 ? 1.0F : -1.0F;
            out.addVertex(
                            pose,
                            middle.x + a * half.x + b * high.x,
                            middle.y + a * half.y + b * high.y,
                            middle.z + a * half.z + b * high.z)
                    .setColor(-1)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(FULL)
                    .setNormal(0.0F, -1.0F, 0.0F);
        }
        RenderSystem.colorMask(false, false, false, false);
        buffers.endBatch();
        RenderSystem.colorMask(true, true, true, true);
    }

    public void ground(
            Kind kind,
            String picture,
            float frame,
            float x,
            float y,
            float z,
            float radius,
            float turn,
            int rgb,
            float alpha) {
        float c = Mth.cos(turn * Mth.DEG_TO_RAD) * radius, s = Mth.sin(turn * Mth.DEG_TO_RAD) * radius;
        quad(kind, picture, frame, x, y, z, a.set(-c, 0.0F, -s), b.set(-s, 0.0F, c), rgb, alpha);
    }

    public void toward(
            Kind kind,
            String picture,
            float frame,
            float x,
            float y,
            float z,
            float wide,
            float high,
            float turn,
            int rgb,
            float alpha) {
        float c = Mth.cos(turn * Mth.DEG_TO_RAD), s = Mth.sin(turn * Mth.DEG_TO_RAD);
        quad(
                kind,
                picture,
                frame,
                x,
                y,
                z,
                a.set(right).mul(c * wide).add(corner.set(up).mul(-s * wide)),
                b.set(right).mul(s * high).add(corner.set(up).mul(c * high)),
                rgb,
                alpha);
    }

    public void toward(
            Kind kind, String picture, float frame, Vector3f at, float size, float turn, int rgb, float alpha) {
        toward(kind, picture, frame, at.x, at.y, at.z, size, size, turn, rgb, alpha);
    }

    public void door(
            Kind kind,
            String picture,
            float frame,
            float x,
            float y,
            float z,
            float wide,
            float high,
            float turn,
            int rgb,
            float alpha) {
        float c = Mth.cos(turn * Mth.DEG_TO_RAD), s = Mth.sin(turn * Mth.DEG_TO_RAD);
        quad(
                kind,
                picture,
                frame,
                x,
                y,
                z,
                a.set(-c * wide, -s * high, 0.0F),
                b.set(-s * wide, c * high, 0.0F),
                rgb,
                alpha);
    }

    public void column(
            Kind kind, String picture, float x, float y0, float y1, float z, float wide, int rgb, float alpha) {
        quad(
                kind,
                picture,
                0,
                x,
                (y0 + y1) / 2.0F,
                z,
                a.set(0.0F, (y0 - y1) / 2.0F, 0.0F),
                b.set(right).mul(wide),
                rgb,
                alpha);
    }

    public void arc(
            String picture,
            float x,
            float y,
            float z,
            float inner,
            float outer,
            float from,
            float to,
            float rise,
            int rgb,
            float alpha) {
        FxSheet.Spot spot = FxSheet.spot(picture);
        VertexConsumer out = buffers.getBuffer(FxSheet.BRIGHT);
        for (int step = 0; step < STEPS; step++) {
            float s0 = (float) step / STEPS, s1 = (float) (step + 1) / STEPS;
            int c0 = color(rgb, alpha * s0 * s0), c1 = color(rgb, alpha * s1 * s1);
            if (c1 >>> 24 < 5) {
                continue;
            }
            float a0 = Mth.lerp(s0, from, to) * Mth.DEG_TO_RAD, a1 = Mth.lerp(s1, from, to) * Mth.DEG_TO_RAD;
            float in0 = Mth.lerp(s0, outer, inner), in1 = Mth.lerp(s1, outer, inner);
            float u0 = spot.u() + spot.wide() * s0,
                    u1 = spot.u() + spot.wide() * s1,
                    v0 = spot.v(),
                    v1 = v0 + spot.high();
            float y0 = y + rise * (s0 - 0.5F), y1 = y + rise * (s1 - 0.5F);
            put(out, x + Mth.sin(a0) * outer, y0, z - Mth.cos(a0) * outer, c0, u0, v0);
            put(out, x + Mth.sin(a0) * in0, y0, z - Mth.cos(a0) * in0, c0, u0, v1);
            put(out, x + Mth.sin(a1) * in1, y1, z - Mth.cos(a1) * in1, c1, u1, v1);
            put(out, x + Mth.sin(a1) * outer, y1, z - Mth.cos(a1) * outer, c1, u1, v0);
        }
    }

    public static Vector3f point(Matrix4f place, float x, float y, float z) {
        return place.transformPosition(new Vector3f(x, y, z));
    }
}
