package com.pathkindled.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.Graphics;
import com.pathkindled.client.fx.Terrain;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Vfx.Shape;
import com.pathkindled.network.VfxPayload;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Vector3f;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class VfxRenderer {
    private static final int MOST = 72;

    private record Running(VfxPayload what, Vec3 at, float start, int seed) {}

    private static final List<Running> RUNNING = new ArrayList<>();
    private static final Map<Flavor, Map<String, RenderType>> PAINTS = new EnumMap<>(Flavor.class);
    private static final EffectDrawing DRAWING = new EffectDrawing("Ability effects");
    private static int seeds;

    private VfxRenderer() {}

    public static void receive(VfxPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        if (RUNNING.size() >= MOST) {
            RUNNING.removeFirst();
        }
        RUNNING.add(
                new Running(payload, place(minecraft.level, payload), minecraft.level.getGameTime(), seeds++ * 7919));
    }

    private static Vec3 place(ClientLevel level, VfxPayload what) {
        return switch (what.shape()) {
            case RING, CIRCLE, DOME, SPIKES -> what.at().subtract(0.0, Terrain.drop(level, what.at()), 0.0);
            default -> what.at();
        };
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            RUNNING.clear();
        }
    }

    private static int life(VfxPayload what) {
        return what.shape() == Shape.PUFF ? 12 : Math.max(1, what.ticks());
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (RUNNING.isEmpty()
                || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES
                || minecraft.level == null) {
            return;
        }
        float now = minecraft.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        RUNNING.removeIf(effect -> now - effect.start() >= life(effect.what()) || now < effect.start() - 5.0F);
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        RUNNING.removeIf(effect -> {
            VfxPayload what = effect.what();
            Entity entity = what.entity() < 0 ? null : minecraft.level.getEntity(what.entity());
            if (what.entity() >= 0 && entity == null) {
                return DRAWING.off();
            }
            Vec3 at = entity == null ? effect.at() : entity.getPosition(partial);
            return !DRAWING.draw(event.getPoseStack(), at, (pose, buffers) -> {
                pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
                new Painter(
                                pose,
                                buffers,
                                what.flavor(),
                                camera.subtract(at),
                                effect.seed(),
                                Terrain.lift(minecraft.level, at))
                        .draw(what, Mth.clamp((now - effect.start()) / life(what), 0.0F, 1.0F), now - effect.start());
            });
        });
    }

    static ResourceLocation texture(String kind, Flavor flavor) {
        return Pathkindled.id("textures/vfx/" + kind + "_" + flavor.id() + ".png");
    }

    static RenderType paint(String kind, Flavor flavor) {
        return PAINTS.computeIfAbsent(flavor, key -> new HashMap<>())
                .computeIfAbsent(
                        kind,
                        key -> EffectDrawing.veil(
                                EffectDrawing.Veil.LIGHT, RenderType.entityTranslucentEmissive(texture(key, flavor))));
    }

    static final class Painter {
        private final PoseStack.Pose pose;
        private final MultiBufferSource buffers;
        private final Flavor flavor;
        private final Vec3 eye;
        private final int seed;
        private final Vec3 right, up;
        private final double lift;
        private final Vector3f corner = new Vector3f(), upright = new Vector3f();

        Painter(PoseStack stack, MultiBufferSource buffers, Flavor flavor, Vec3 eye, int seed, double lift) {
            this.pose = stack.last();
            pose.transformNormal(0.0F, 1.0F, 0.0F, upright);
            this.buffers = buffers;
            this.flavor = flavor;
            this.eye = eye;
            this.seed = seed;
            this.lift = lift;
            var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            this.right = new Vec3(camera.getLeftVector()).scale(-1.0);
            this.up = new Vec3(camera.getUpVector());
        }

        private VertexConsumer paint(String kind) {
            return buffers.getBuffer(VfxRenderer.paint(kind, flavor));
        }

        private float random(int index) {
            int value = (seed + index * 374761393) * 668265263;
            value = (value ^ value >>> 13) * 1274126177;
            return ((value ^ value >>> 16) & 0xFFFF) / 65535.0F;
        }

        private void vertex(VertexConsumer out, Vec3 at, float u, float v, float alpha) {
            pose.pose().transformPosition((float) at.x, (float) at.y, (float) at.z, corner);
            int color = (int) (Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | 0xFFFFFF;
            out.addVertex(
                    corner.x,
                    corner.y,
                    corner.z,
                    color,
                    u,
                    v,
                    OverlayTexture.NO_OVERLAY,
                    LightTexture.FULL_BRIGHT,
                    upright.x,
                    upright.y,
                    upright.z);
        }

        private void quad(
                VertexConsumer out,
                Vec3 a,
                Vec3 b,
                Vec3 c,
                Vec3 d,
                float u0,
                float u1,
                float v0,
                float v1,
                float alpha) {
            if (alpha <= 0.01F) {
                return;
            }
            vertex(out, a, u0, v1, alpha);
            vertex(out, b, u1, v1, alpha);
            vertex(out, c, u1, v0, alpha);
            vertex(out, d, u0, v0, alpha);
        }

        private void flat(VertexConsumer out, double over, double half, float turn, float alpha) {
            double height = over + lift, cos = Math.cos(turn) * half, sin = Math.sin(turn) * half;
            quad(
                    out,
                    new Vec3(-cos + sin, height, -sin - cos),
                    new Vec3(cos + sin, height, sin - cos),
                    new Vec3(cos - sin, height, sin + cos),
                    new Vec3(-cos - sin, height, -sin + cos),
                    0.0F,
                    1.0F,
                    0.0F,
                    1.0F,
                    alpha);
        }

        private void facing(VertexConsumer out, Vec3 at, double half, float roll, int frame, int frames, float alpha) {
            float near = EffectDrawing.nearFade(eye.distanceTo(at), half * 0.8, half * 0.8 + 1.2);
            Vec3 x = right.scale(Math.cos(roll) * half).add(up.scale(Math.sin(roll) * half)),
                    y = up.scale(Math.cos(roll) * half).subtract(right.scale(Math.sin(roll) * half));
            quad(
                    out,
                    at.subtract(x).subtract(y),
                    at.add(x).subtract(y),
                    at.add(x).add(y),
                    at.subtract(x).add(y),
                    frame / (float) frames,
                    (frame + 1) / (float) frames,
                    0.0F,
                    1.0F,
                    alpha * near);
        }

        private static float out(float t) {
            return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        }

        void draw(VfxPayload what, float t, float age) {
            float size = what.size();
            Vec3 to = what.to().subtract(what.at());
            Vec3 forward = Vec3.directionFromRotation(0.0F, what.yaw()),
                    side = Vec3.directionFromRotation(0.0F, what.yaw() + 90.0F);
            switch (what.shape()) {
                case RING -> {
                    flat(paint("ring"), 0.08, size * out(t), seed % 6, 1.0F - t * t);
                    flat(paint("ring"), 0.05, size * out(t) * 0.62, seed % 5, 0.6F * (1.0F - t));
                    scatter(
                            10 + (int) (size * 3),
                            t,
                            index -> {
                                double angle = random(index) * Math.PI * 2.0,
                                        reach = size * out(t) * (0.75 + 0.25 * random(index + 50));
                                return new Vec3(
                                        Math.cos(angle) * reach,
                                        0.1 + Math.sin(t * Math.PI) * 0.7 * random(index + 100),
                                        Math.sin(angle) * reach);
                            },
                            0.14);
                }
                case ARC -> sweep(t, size, forward, side, -1.25F, 1.25F);
                case CIRCLE -> {
                    float alpha = Math.min(1.0F, t * 8.0F)
                            * Math.min(1.0F, (1.0F - t) * 5.0F)
                            * (0.8F + 0.2F * Mth.sin(age * 0.25F));
                    flat(paint("circle"), 0.06, size, age * 0.015F, alpha);
                    scatter(
                            (int) (size * 5),
                            t,
                            index -> {
                                float own = (age * 0.03F + random(index)) % 1.0F;
                                double angle = random(index + 40) * Math.PI * 2.0,
                                        reach = size * Math.sqrt(random(index + 80));
                                return new Vec3(Math.cos(angle) * reach, own * 1.3, Math.sin(angle) * reach);
                            },
                            0.11);
                }
                case BURST -> {
                    int frame = Math.min(5, (int) (t * 6.0F));
                    facing(
                            paint("burst"),
                            Vec3.ZERO,
                            size * (0.6 + 0.5 * out(t)),
                            seed % 7,
                            frame,
                            6,
                            1.0F - t * t * 0.5F);
                    scatter(
                            12,
                            t,
                            index -> direction(index).scale(size * out(t) * (0.6 + 0.6 * random(index + 30))),
                            0.13);
                }
                case DOME -> {
                    float alpha = Math.min(1.0F, t * 8.0F) * Math.min(1.0F, (1.0F - t) * 6.0F) * 0.42F;
                    VertexConsumer out = paint("dome");
                    int around = 16, high = 5;
                    for (int i = 0; i < around; i++) {
                        for (int j = 0; j < high; j++) {
                            quad(
                                    out,
                                    dome(size, i, j, around, high),
                                    dome(size, i + 1, j, around, high),
                                    dome(size, i + 1, j + 1, around, high),
                                    dome(size, i, j + 1, around, high),
                                    i % 4 / 4.0F,
                                    (i % 4 + 1) / 4.0F,
                                    1.0F - (j + 1) / (float) high,
                                    1.0F - j / (float) high,
                                    alpha * (1.2F - j / (float) high));
                        }
                    }
                    flat(paint("ring"), 0.06, size, age * 0.02F, alpha * 1.8F);
                }
                case SPIKES -> {
                    int count = 6 + (int) (size * 4);
                    for (int index = 0; index < count; index++) {
                        double angle = index * 2.399, reach = size * Math.sqrt((index + 0.5) / count);
                        spike(
                                new Vec3(Math.cos(angle) * reach, 0.0, Math.sin(angle) * reach),
                                0.7 + random(index) * 0.9,
                                Mth.clamp(t * 6.0F - (float) (reach / size) * 1.5F, 0.0F, 1.0F),
                                t,
                                index);
                    }
                    flat(paint("ring"), 0.05, size, seed % 5, 0.8F * (1.0F - t));
                }
                case BEAM ->
                    strip(
                            paint("beam"),
                            Vec3.ZERO,
                            to,
                            size * (1.0F - t * 0.6F),
                            age * 0.1F,
                            (float) to.length() * 0.5F,
                            1.0F - t);
                case TRAIL -> {
                    strip(
                            paint("beam"),
                            Vec3.ZERO.add(0.0, 0.9, 0.0),
                            to.add(0.0, 0.9, 0.0),
                            size * (1.0F - t),
                            0.0F,
                            (float) to.length() * 0.25F,
                            0.8F * (1.0F - t));
                    scatter(
                            8 + (int) to.length() * 2,
                            t,
                            index -> to.scale(random(index))
                                    .add(
                                            (random(index + 20) - 0.5) * 0.7,
                                            0.2 + random(index + 40) * 1.5 + t * 0.4,
                                            (random(index + 60) - 0.5) * 0.7),
                            0.13);
                }
                case AURA -> {
                    flat(paint("circle"), 0.07, size, age * 0.05F, 0.9F * (1.0F - t));
                    scatter(
                            16,
                            t,
                            index -> {
                                double angle = random(index) * 6.283 + age * 0.14,
                                        reach = size * (0.55 + 0.2 * random(index + 11));
                                return new Vec3(
                                        Math.cos(angle) * reach,
                                        ((random(index + 20) + age * 0.045) % 1.0) * 2.1,
                                        Math.sin(angle) * reach);
                            },
                            0.13);
                }
                case GATHER ->
                    scatter(
                            22,
                            t,
                            index -> direction(index)
                                    .scale(size * (1.0F - out(t)) * (0.7 + 0.3 * random(index + 9)))
                                    .add(0.0, 1.1, 0.0),
                            0.14);
                case PUFF ->
                    scatter(
                            what.ticks(),
                            t,
                            index -> direction(index)
                                    .scale(size * (0.45 + 0.7 * out(t)))
                                    .add(0.0, t * 0.35, 0.0),
                            0.12);
            }
        }

        private Vec3 direction(int index) {
            double z = random(index * 3 + 1) * 2.0 - 1.0,
                    angle = random(index * 3 + 2) * 6.283,
                    flat = Math.sqrt(1.0 - z * z);
            return new Vec3(Math.cos(angle) * flat, z, Math.sin(angle) * flat);
        }

        private void scatter(int count, float t, IntFunction<Vec3> place, double half) {
            VertexConsumer out = paint("mote");
            for (int index = 0; index < Math.min(count, 60) * Graphics.now().particles() / 100; index++) {
                facing(
                        out,
                        place.apply(index),
                        half * (0.7 + 0.6 * random(index + 200)),
                        t * 2.0F,
                        Math.min(3, (int) (t * 4.0F)),
                        4,
                        1.0F - t * t);
            }
        }

        private void sweep(float t, float size, Vec3 forward, Vec3 side, float from, float to) {
            VertexConsumer out = paint("sweep");
            float head = Mth.lerp(out(Math.min(1.0F, t * 1.6F)), from, to),
                    tail = Mth.lerp(out(Math.max(0.0F, t * 1.6F - 0.55F)), from, to);
            int parts = 14;
            for (int part = 0; part < parts; part++) {
                float a = Mth.lerp(part / (float) parts, tail, head),
                        b = Mth.lerp((part + 1) / (float) parts, tail, head);
                Vec3 da = forward.scale(Math.cos(a)).add(side.scale(Math.sin(a))),
                        db = forward.scale(Math.cos(b)).add(side.scale(Math.sin(b)));
                Vec3 innerA = da.scale(size * 0.45).add(0.0, 0.7 + Math.sin(a) * 0.08 * size, 0.0),
                        innerB = db.scale(size * 0.45).add(0.0, 0.7 + Math.sin(b) * 0.08 * size, 0.0);
                Vec3 rimA = da.scale(size).add(0.0, 0.85 + (0.15 + Math.sin(a) * 0.2) * size, 0.0),
                        rimB = db.scale(size).add(0.0, 0.85 + (0.15 + Math.sin(b) * 0.2) * size, 0.0);
                float near = EffectDrawing.nearFade(eye.distanceTo(rimA), 0.5, 1.8);
                quad(
                        out,
                        innerA,
                        innerB,
                        rimB,
                        rimA,
                        part / (float) parts,
                        (part + 1) / (float) parts,
                        0.0F,
                        1.0F,
                        near * (1.0F - t * t));
            }
        }

        private static Vec3 dome(float size, int i, int j, int around, int high) {
            double turn = i * Math.PI * 2.0 / around, rise = j * Math.PI / 2.0 / high;
            return new Vec3(
                    Math.cos(turn) * Math.cos(rise) * size,
                    Math.sin(rise) * size * 0.85,
                    Math.sin(turn) * Math.cos(rise) * size);
        }

        private void spike(Vec3 at, double height, float risen, float t, int index) {
            if (risen <= 0.0F) {
                return;
            }
            float sunk = Mth.clamp((t - 0.7F) / 0.3F, 0.0F, 1.0F);
            double shown = height * out(risen) * (1.0F - sunk), half = height * 0.3;
            VertexConsumer out = paint("spike");
            for (int cross = 0; cross < 2; cross++) {
                double angle = random(index + 70) * 3.0 + cross * Math.PI / 2.0;
                Vec3 wide = new Vec3(Math.cos(angle) * half, 0.0, Math.sin(angle) * half),
                        top =
                                new Vec3(
                                        (random(index + 5) - 0.5) * height * 0.5,
                                        shown,
                                        (random(index + 6) - 0.5) * height * 0.5);
                quad(
                        out,
                        at.subtract(wide),
                        at.add(wide),
                        at.add(wide).add(top),
                        at.subtract(wide).add(top),
                        0.0F,
                        1.0F,
                        0.0F,
                        (float) (shown / height),
                        1.0F);
            }
        }

        private void strip(
                VertexConsumer out, Vec3 from, Vec3 to, float width, float scroll, float repeat, float alpha) {
            Vec3 along = to.subtract(from);
            Vec3 wide = along.cross(eye.subtract(from.add(to).scale(0.5)));
            if (wide.lengthSqr() < 1.0E-6) {
                return;
            }
            wide = wide.normalize().scale(width);
            quad(
                    out,
                    from.subtract(wide),
                    from.add(wide),
                    to.add(wide),
                    to.subtract(wide),
                    0.0F,
                    1.0F,
                    scroll,
                    scroll + repeat,
                    alpha);
        }
    }
}
