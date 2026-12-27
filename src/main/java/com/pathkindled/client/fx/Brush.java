package com.pathkindled.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pathkindled.client.Graphics;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class Brush {
    private static final int FULL = LightTexture.FULL_BRIGHT;
    private static final double SOFT = 0.3;
    private static final double WIDE = 0.35;

    final PoseStack stack;
    final MultiBufferSource buffers;
    final Vec3 origin;
    final Terrain terrain;
    final Vec3 ahead, right;
    final float age, t;
    final Vec3 eye;
    final float detail;
    private final float share, veils;
    boolean whole;
    private int soft;
    private final int seed;
    final int life;
    private final float yaw;
    private final Vec3 across, upward;
    private final Vector3f corner = new Vector3f(), upright = new Vector3f();
    private PoseStack.Pose pose;

    Brush(
            PoseStack stack,
            MultiBufferSource buffers,
            Vec3 origin,
            Vec3 camera,
            Terrain terrain,
            float yaw,
            float age,
            int life,
            int seed,
            float share) {
        this.stack = stack;
        this.buffers = buffers;
        this.origin = origin;
        this.terrain = terrain;
        this.ahead = Vec3.directionFromRotation(0.0F, yaw);
        this.right = Vec3.directionFromRotation(0.0F, yaw + 90.0F);
        this.age = age;
        this.t = Mth.clamp(age / Math.max(1, life), 0.0F, 1.0F);
        this.eye = camera.subtract(origin);
        this.seed = seed;
        this.life = life;
        this.yaw = yaw;
        this.pose = stack.last();
        pose.transformNormal(0.0F, 1.0F, 0.0F, upright);
        var view = Minecraft.getInstance().gameRenderer.getMainCamera();
        this.across = new Vec3(view.getLeftVector()).scale(-1.0);
        this.upward = new Vec3(view.getUpVector());
        double far = eye.length();
        float wanted =
                switch (Minecraft.getInstance().options.particles().get()) {
                    case ALL -> 1.0F;
                    case DECREASED -> 0.6F;
                    case MINIMAL -> 0.3F;
                };
        Graphics.Values set = Graphics.now();
        this.share = share;
        this.detail = wanted * share * set.particles() / 100.0F * (far < 16.0 ? 1.0F : far < 32.0 ? 0.65F : 0.35F);
        this.veils = set.veils() / 100.0F;
    }

    float random(int index) {
        int value = (seed + index * 374761393) * 668265263;
        value = (value ^ value >>> 13) * 1274126177;
        return ((value ^ value >>> 16) & 0xFFFF) / 65535.0F;
    }

    float random(int index, float from, float to) {
        return from + (to - from) * random(index);
    }

    int many(double count) {
        return Math.max(1, (int) Math.round(count * detail));
    }

    static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    static float out(float t) {
        t = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - t * t * t;
    }

    static float in(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t;
    }

    float since(float from, float to) {
        return Mth.clamp((age - from) / Math.max(1.0E-3F, to - from), 0.0F, 1.0F);
    }

    float shown(float from, float to, float soft) {
        return Math.min(Mth.clamp((t - from) / soft, 0.0F, 1.0F), Mth.clamp((to - t) / soft, 0.0F, 1.0F));
    }

    float shownFrom(float from, float to, float soft) {
        return Math.min(Mth.clamp((age - from) / soft, 0.0F, 1.0F), Mth.clamp((to - age) / soft, 0.0F, 1.0F));
    }

    Vec3 at(double forward, double up, double sideways) {
        return ahead.scale(forward).add(right.scale(sideways)).add(0.0, up, 0.0);
    }

    Vec3 round(double angle, double reach, double up) {
        return at(Math.cos(angle) * reach, up, Math.sin(angle) * reach);
    }

    float floor(Vec3 at) {
        float height = terrain.height(origin.x + at.x, origin.z + at.z);
        return Float.isNaN(height) ? 0.0F : height;
    }

    int light(Vec3 at) {
        return LevelRenderer.getLightColor(
                terrain.level(),
                BlockPos.containing(origin.x + at.x, origin.y + Math.max(at.y, floor(at)) + 0.3, origin.z + at.z));
    }

    Vec3 thrown(Vec3 from, Vec3 speed, double gravity, float ticks) {
        double y = from.y + speed.y * ticks - gravity * ticks * ticks / 2.0;
        Vec3 at = new Vec3(from.x + speed.x * ticks, y, from.z + speed.z * ticks);
        double ground = floor(at) + 0.04;
        if (y < ground && speed.y - gravity * ticks < 0.0) {
            double drop = Math.max(0.0, from.y - ground),
                    landed = (speed.y + Math.sqrt(Math.max(0.0, speed.y * speed.y + 2.0 * gravity * drop))) / gravity;
            double over = Math.max(0.0, ticks - landed), hop = Math.max(0.0, 0.3 * gravity * landed * 0.5);
            double lift = Math.max(0.0, hop * over - gravity * over * over / 2.0),
                    slide = landed + Math.min(over, 2.0 * hop / gravity) * 0.4;
            return new Vec3(from.x + speed.x * slide, ground + lift, from.z + speed.z * slide);
        }
        return at;
    }

    private static int alpha(int color, float alpha) {
        return Mth.clamp(Math.round((color >>> 24) * alpha), 0, 255) << 24 | color & 0xFFFFFF;
    }

    private void corner(VertexConsumer out, double x, double y, double z, float u, float v, int color, int light) {
        pose.pose().transformPosition((float) x, (float) y, (float) z, corner);
        out.addVertex(
                corner.x,
                corner.y,
                corner.z,
                color,
                u,
                v,
                OverlayTexture.NO_OVERLAY,
                light,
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
            float v0,
            float u1,
            float v1,
            int first,
            int second) {
        corner(out, a.x, a.y, a.z, u0, v1, first, FULL);
        corner(out, b.x, b.y, b.z, u1, v1, second, FULL);
        corner(out, c.x, c.y, c.z, u1, v0, second, FULL);
        corner(out, d.x, d.y, d.z, u0, v0, first, FULL);
    }

    private void plane(
            RenderType type,
            FxSheet.Spot spot,
            float frame,
            Vec3 at,
            double xx,
            double xy,
            double xz,
            double yx,
            double yy,
            double yz,
            int color,
            int light) {
        FxSheet.Part part = spot.frame(frame);
        double left = part.left() * 2.0 - 1.0,
                right = part.right() * 2.0 - 1.0,
                top = 1.0 - part.top() * 2.0,
                bottom = 1.0 - part.bottom() * 2.0;
        float u0 = spot.u() + spot.wide() * (part.number() + part.left()),
                u1 = spot.u() + spot.wide() * (part.number() + part.right()),
                v0 = spot.v() + spot.high() * part.top(),
                v1 = spot.v() + spot.high() * part.bottom();
        VertexConsumer out = buffers.getBuffer(type);
        corner(
                out,
                at.x + xx * left + yx * bottom,
                at.y + xy * left + yy * bottom,
                at.z + xz * left + yz * bottom,
                u0,
                v1,
                color,
                light);
        corner(
                out,
                at.x + xx * right + yx * bottom,
                at.y + xy * right + yy * bottom,
                at.z + xz * right + yz * bottom,
                u1,
                v1,
                color,
                light);
        corner(
                out,
                at.x + xx * right + yx * top,
                at.y + xy * right + yy * top,
                at.z + xz * right + yz * top,
                u1,
                v0,
                color,
                light);
        corner(
                out,
                at.x + xx * left + yx * top,
                at.y + xy * left + yy * top,
                at.z + xz * left + yz * top,
                u0,
                v0,
                color,
                light);
    }

    private float near(Vec3 at, double size) {
        return Brush.ease((float) ((eye.distanceTo(at) - size * 0.7) / 1.1));
    }

    private boolean spare(double half) {
        return veils < 1.0F && half >= WIDE && Mth.ceil((soft + 1) * veils) == Mth.ceil(soft++ * veils);
    }

    void sprite(String name, float frame, Vec3 at, double half, float roll, int color, float alpha) {
        if (!spare(half)) {
            sprite(FxSheet.BRIGHT, name, frame, at, half, roll, color, alpha, FULL);
        }
    }

    void dull(String name, float frame, Vec3 at, double half, float roll, int color, float alpha) {
        if (!spare(half)) {
            cloud(name, frame, at, half, roll, color, alpha);
        }
    }

    void cloud(String name, float frame, Vec3 at, double half, float roll, int color, float alpha) {
        sprite(FxSheet.LIT, name, frame, at, half, roll, color, alpha, light(at));
    }

    private void sprite(
            RenderType type,
            String name,
            float frame,
            Vec3 at,
            double half,
            float roll,
            int color,
            float alpha,
            int light) {
        alpha *= near(at, half);
        if (alpha <= 0.02F || half <= 0.0) {
            return;
        }
        FxSheet.Spot spot = FxSheet.spot(name);
        double cos = Math.cos(roll) * half, sin = Math.sin(roll) * half, wide = (double) spot.wide() / spot.high();
        plane(
                type,
                spot,
                frame,
                at,
                (across.x * cos + upward.x * sin) * wide,
                (across.y * cos + upward.y * sin) * wide,
                (across.z * cos + upward.z * sin) * wide,
                upward.x * cos - across.x * sin,
                upward.y * cos - across.y * sin,
                upward.z * cos - across.z * sin,
                alpha(0xFF000000 | color, alpha),
                light);
    }

    void standing(String name, float frame, Vec3 foot, Vec3 wide, Vec3 high, int color, float alpha) {
        plane(
                FxSheet.BRIGHT,
                FxSheet.spot(name),
                frame,
                foot.add(high.scale(0.5)),
                wide.x * 0.5,
                wide.y * 0.5,
                wide.z * 0.5,
                high.x * 0.5,
                high.y * 0.5,
                high.z * 0.5,
                alpha(0xFF000000 | color, alpha),
                FULL);
    }

    void plate(String name, float frame, Vec3 middle, Vec3 x, Vec3 y, int color, float alpha) {
        if (alpha <= 0.02F) {
            return;
        }
        plane(
                FxSheet.BRIGHT,
                FxSheet.spot(name),
                frame,
                middle,
                x.x,
                x.y,
                x.z,
                y.x,
                y.y,
                y.z,
                alpha(0xFF000000 | color, alpha * near(middle, x.length() * 0.5)),
                FULL);
    }

    void hoop(String name, Vec3 middle, Vec3 way, double radius, int color, float alpha) {
        Vec3
                side =
                        Math.abs(way.y) > 0.95
                                ? new Vec3(1.0, 0.0, 0.0)
                                : way.cross(new Vec3(0.0, 1.0, 0.0)).normalize(),
                up = side.cross(way).normalize();
        plate(name, 0, middle, side.scale(radius), up.scale(radius), color, alpha);
    }

    void ground(
            String name, Vec3 middle, double radius, int quarter, int color, float alpha, boolean bright, double lift) {
        if (alpha <= 0.02F || radius <= 0.05) {
            return;
        }
        FxSheet.Spot spot = FxSheet.spot(name);
        double x0 = origin.x + middle.x - radius, z0 = origin.z + middle.z - radius, size = radius * 2.0;
        int shade = alpha(0xFF000000 | color, alpha);
        VertexConsumer out = buffers.getBuffer(bright ? FxSheet.BRIGHT : FxSheet.LIT);
        FxSheet.Part part = spot.frame(0);
        tiles(
                x0,
                z0,
                x0 + size,
                z0 + size,
                (ax, az, bx, bz) ->
                        painted(part, (ax - x0) / size, (az - z0) / size, (bx - x0) / size, (bz - z0) / size, quarter),
                (ax, az, bx, bz, height) -> {
                    double y = height + 0.012 + lift;
                    int light = bright
                            ? FULL
                            : LevelRenderer.getLightColor(
                                    terrain.level(),
                                    BlockPos.containing(ax + 0.01, origin.y + height + 0.3, az + 0.01));
                    laid(out, spot, ax, y, bz, (ax - x0) / size, (bz - z0) / size, quarter, shade, light);
                    laid(out, spot, bx, y, bz, (bx - x0) / size, (bz - z0) / size, quarter, shade, light);
                    laid(out, spot, bx, y, az, (bx - x0) / size, (az - z0) / size, quarter, shade, light);
                    laid(out, spot, ax, y, az, (ax - x0) / size, (az - z0) / size, quarter, shade, light);
                });
    }

    void rose(String name, Vec3 middle, double radius, float shown, int color, float alpha, double lift) {
        if (alpha <= 0.02F || shown <= 0.0F) {
            return;
        }
        FxSheet.Spot spot = FxSheet.spot(name);
        double x = origin.x + middle.x, z = origin.z + middle.z;
        VertexConsumer out = buffers.getBuffer(FxSheet.BRIGHT);
        FxSheet.Part part = spot.frame(0);
        for (int quarter = 0; quarter < 4; quarter++) {
            double x0 = quarter % 2 == 0 ? x : x - radius, z0 = quarter < 2 ? z : z - radius;
            tiles(
                    x0,
                    z0,
                    x0 + radius,
                    z0 + radius,
                    (ax, az, bx, bz) -> {
                        double a = Math.abs(ax - x) / radius,
                                b = Math.abs(bx - x) / radius,
                                c = Math.abs(az - z) / radius,
                                d = Math.abs(bz - z) / radius;
                        return Math.hypot(Math.min(a, b), Math.min(c, d)) < shown * (1.0 + SOFT)
                                && painted(part, Math.min(a, b), Math.min(c, d), Math.max(a, b), Math.max(c, d), 0);
                    },
                    (ax, az, bx, bz, height) -> {
                        double y = height + 0.012 + lift,
                                a = Math.abs(ax - x) / radius,
                                b = Math.abs(bx - x) / radius,
                                c = Math.abs(az - z) / radius,
                                d = Math.abs(bz - z) / radius;
                        laid(out, spot, ax, y, bz, a, d, 0, reached(color, alpha, shown, a, d), FULL);
                        laid(out, spot, bx, y, bz, b, d, 0, reached(color, alpha, shown, b, d), FULL);
                        laid(out, spot, bx, y, az, b, c, 0, reached(color, alpha, shown, b, c), FULL);
                        laid(out, spot, ax, y, az, a, c, 0, reached(color, alpha, shown, a, c), FULL);
                    });
        }
    }

    private static int reached(int color, float alpha, float shown, double across, double down) {
        return alpha(
                0xFF000000 | color,
                alpha * (float) Mth.clamp((shown * (1.0 + SOFT) - Math.hypot(across, down)) / SOFT, 0.0, 1.0));
    }

    private interface Tile {
        void lay(double ax, double az, double bx, double bz, float height);
    }

    private interface Wanted {
        boolean is(double ax, double az, double bx, double bz);
    }

    private void tiles(double x0, double z0, double x1, double z1, Wanted wanted, Tile tile) {
        for (int blockX = Mth.floor(x0); blockX <= Mth.floor(x1); blockX++) {
            for (int blockZ = Mth.floor(z0); blockZ <= Mth.floor(z1); blockZ++) {
                double ax = Math.max(x0, blockX),
                        bx = Math.min(x1, blockX + 1),
                        az = Math.max(z0, blockZ),
                        bz = Math.min(z1, blockZ + 1);
                if (bx - ax >= 1.0E-3 && bz - az >= 1.0E-3 && wanted.is(ax, az, bx, bz)) {
                    float height = terrain.height(blockX + 0.5, blockZ + 0.5);
                    if (!Float.isNaN(height)) {
                        tile.lay(ax, az, bx, bz, height);
                    }
                }
            }
        }
    }

    private static boolean painted(
            FxSheet.Part part, double fromAcross, double fromDown, double toAcross, double toDown, int quarter) {
        return !switch (quarter & 3) {
            case 1 -> part.empty(1.0 - toDown, fromAcross, 1.0 - fromDown, toAcross);
            case 2 -> part.empty(1.0 - toAcross, 1.0 - toDown, 1.0 - fromAcross, 1.0 - fromDown);
            case 3 -> part.empty(fromDown, 1.0 - toAcross, toDown, 1.0 - fromAcross);
            default -> part.empty(fromAcross, fromDown, toAcross, toDown);
        };
    }

    private void laid(
            VertexConsumer out,
            FxSheet.Spot spot,
            double x,
            double y,
            double z,
            double across,
            double down,
            int quarter,
            int color,
            int light) {
        double u =
                switch (quarter & 3) {
                    case 1 -> 1.0 - down;
                    case 2 -> 1.0 - across;
                    case 3 -> down;
                    default -> across;
                };
        double v =
                switch (quarter & 3) {
                    case 1 -> across;
                    case 2 -> 1.0 - down;
                    case 3 -> 1.0 - across;
                    default -> down;
                };
        corner(
                out,
                x - origin.x,
                y,
                z - origin.z,
                spot.u() + (float) u * spot.wide(),
                spot.v() + (float) v * spot.high(),
                color,
                light);
    }

    void level(String name, Vec3 middle, double radius, float turn, int color, float alpha) {
        double cos = Math.cos(turn) * radius, sin = Math.sin(turn) * radius;
        plane(
                FxSheet.BRIGHT,
                FxSheet.spot(name),
                0,
                middle,
                cos,
                0.0,
                sin,
                -sin,
                0.0,
                cos,
                alpha(0xFF000000 | color, alpha),
                FULL);
    }

    void band(String name, Vec3[] inner, Vec3[] outer, float[] alphas, int color, float repeat, float scroll) {
        FxSheet.Spot spot = FxSheet.spot(name);
        VertexConsumer out = buffers.getBuffer(FxSheet.BRIGHT);
        int parts = inner.length - 1;
        for (int part = 0; part < parts; part++) {
            float near = near(inner[part].add(outer[part]).scale(0.5), 0.1),
                    a = alphas[part] * near,
                    b = alphas[part + 1] * near;
            if (a <= 0.02F && b <= 0.02F) {
                continue;
            }
            float u0 = Mth.frac(part / (float) parts * repeat + scroll), u1 = u0 + repeat / parts;
            if (u1 > 1.0F) {
                u0 = Math.max(0.0F, u0 - (u1 - 1.0F));
                u1 = 1.0F;
            }
            quad(
                    out,
                    inner[part],
                    inner[part + 1],
                    outer[part + 1],
                    outer[part],
                    spot.u() + u0 * spot.wide(),
                    spot.v(),
                    spot.u() + u1 * spot.wide(),
                    spot.v() + spot.high(),
                    alpha(0xFF000000 | color, a),
                    alpha(0xFF000000 | color, b));
        }
    }

    void strip(String name, Vec3 from, Vec3 to, double half, float scroll, int color, float alphaFrom, float alphaTo) {
        if (spare(half)) {
            return;
        }
        Vec3 along = to.subtract(from);
        double length = along.length();
        Vec3 wide = along.cross(eye.subtract(from.add(to).scale(0.5)));
        if (length < 1.0E-3 || wide.lengthSqr() < 1.0E-6 || half <= 0.0) {
            return;
        }
        wide = wide.normalize().scale(half);
        FxSheet.Spot spot = FxSheet.spot(name);
        float u0 = spot.u(), u1 = u0 + spot.wide(), v0 = spot.v(), v1 = v0 + spot.high();
        int parts = Mth.clamp((int) Math.ceil(length / Math.max(0.5, half * 2.0 * spot.wide() / spot.high())), 1, 24);
        VertexConsumer out = buffers.getBuffer(FxSheet.BRIGHT);
        for (int part = 0; part < parts; part++) {
            float a = part / (float) parts, b = (part + 1) / (float) parts;
            double px = from.x + along.x * a,
                    py = from.y + along.y * a,
                    pz = from.z + along.z * a,
                    qx = from.x + along.x * b,
                    qy = from.y + along.y * b,
                    qz = from.z + along.z * b;
            int first = alpha(0xFF000000 | color, Mth.lerp(a, alphaFrom, alphaTo)),
                    second = alpha(0xFF000000 | color, Mth.lerp(b, alphaFrom, alphaTo));
            corner(out, px - wide.x, py - wide.y, pz - wide.z, u0, v1, first, FULL);
            corner(out, qx - wide.x, qy - wide.y, qz - wide.z, u1, v1, second, FULL);
            corner(out, qx + wide.x, qy + wide.y, qz + wide.z, u1, v0, second, FULL);
            corner(out, px + wide.x, py + wide.y, pz + wide.z, u0, v0, first, FULL);
        }
    }

    private static final int[][] FACES = {
        {1, 1, 0, 2}, {1, -1, 0, 2}, {2, -1, 0, 1}, {2, 1, 0, 1}, {0, 1, 1, 2}, {0, -1, 1, 2}
    };
    private static final int[][] SIGNS = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
    private final Vector3f[] edges = {new Vector3f(), new Vector3f(), new Vector3f()};

    void box(Vec3 middle, double x, double y, double z, Quaternionf turn, int color, float alpha, boolean bright) {
        if (alpha <= 0.02F) {
            return;
        }
        FxSheet.Spot white = FxSheet.spot("white");
        float u = white.u() + white.wide() / 2.0F, v = white.v() + white.high() / 2.0F;
        VertexConsumer out = buffers.getBuffer(alpha >= 0.99F ? FxSheet.SOLID : bright ? FxSheet.BRIGHT : FxSheet.LIT);
        int light = bright ? FULL : light(middle);
        turn.transform(edges[0].set(1.0F, 0.0F, 0.0F));
        turn.transform(edges[1].set(0.0F, 1.0F, 0.0F));
        turn.transform(edges[2].set(0.0F, 0.0F, 1.0F));
        double[] half = {x, y, z};
        int opacity = Math.round(Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24;
        for (int[] face : FACES) {
            Vector3f way = edges[face[0]], one = edges[face[2]], other = edges[face[3]];
            float shade = bright
                    ? 0.86F + 0.14F * way.y * face[1]
                    : 0.72F + 0.28F * way.y * face[1] - 0.12F * Math.abs(way.x);
            int tint = opacity | tone(color >> 16, shade) << 16 | tone(color >> 8, shade) << 8 | tone(color, shade);
            double out0 = half[face[0]] * face[1];
            for (int[] sign : SIGNS) {
                double a = half[face[2]] * sign[0], b = half[face[3]] * sign[1];
                corner(
                        out,
                        middle.x + way.x * out0 + one.x * a + other.x * b,
                        middle.y + way.y * out0 + one.y * a + other.y * b,
                        middle.z + way.z * out0 + one.z * a + other.z * b,
                        u,
                        v,
                        tint,
                        light);
            }
        }
    }

    private static int tone(int color, float shade) {
        return Mth.clamp(Math.round((color & 255) * shade), 0, 255);
    }

    void cube(Vec3 middle, double half, Quaternionf turn, int color, float alpha, boolean bright) {
        if (middle.closerThan(eye, 0.35 + 3.0 * half)) {
            return;
        }
        box(middle, half, half, half, turn, color, alpha, bright);
    }

    Quaternionf tumble(int index, float speed) {
        return new Quaternionf()
                .rotationXYZ(
                        random(index + 901) * 6.3F + age * speed * random(index + 902, 0.6F, 1.4F),
                        random(index + 903) * 6.3F,
                        random(index + 904) * 6.3F + age * speed * random(index + 905, -1.0F, 1.0F));
    }

    void piece(BlockState state, Vec3 middle, float size, Quaternionf turn) {
        if (middle.closerThan(eye, 0.75 + size)) {
            // a clod right in front of the camera would hide everything
            return;
        }
        if (state == null || state.getRenderShape() != RenderShape.MODEL || size <= 0.01F) {
            return;
        }
        stack.pushPose();
        stack.translate(middle.x, middle.y, middle.z);
        stack.mulPose(turn);
        stack.scale(size, size, size);
        stack.translate(-0.5F, -0.5F, -0.5F);
        Minecraft.getInstance()
                .getBlockRenderer()
                .renderSingleBlock(
                        state, stack, buffers, light(middle), OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        stack.popPose();
        pose = stack.last();
    }

    BlockState soil(Vec3 at) {
        return terrain.block(origin.x + at.x, origin.z + at.z);
    }

    void beam(Vec3 from, Vec3 to, double half, int core, int rim, float alpha) {
        rod(from, to, half, rim, alpha * 0.35F);
        rod(from, to, half * 0.62, rim, alpha * 0.55F);
        rod(from, to, half * 0.3, core, Math.min(0.98F, alpha));
    }

    void rod(Vec3 from, Vec3 to, double half, int color, float alpha) {
        Vec3 along = to.subtract(from);
        double length = along.length();
        if (length < 1.0E-3) {
            return;
        }
        Quaternionf turn = new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), along.toVector3f());
        box(from.add(along.scale(0.5)), half, length / 2.0, half, turn, color, Math.min(alpha, 0.98F), true);
    }

    void bolt(Vec3 from, Vec3 to, double half, float jag, int branches, int salt, int core, int rim, float alpha) {
        int flicker = salt + (int) (age / 2.0F) * 131;
        Vec3 way = to.subtract(from);
        int parts = Mth.clamp((int) (way.length() * 1.3), 3, 16);
        Vec3 last = from;
        for (int part = 1; part <= parts; part++) {
            Vec3 next = from.add(way.scale(part / (double) parts));
            if (part < parts) {
                next = next.add(
                        (random(part * 3 + flicker) - 0.5) * jag,
                        (random(part * 3 + 1 + flicker) - 0.5) * jag,
                        (random(part * 3 + 2 + flicker) - 0.5) * jag);
            }
            double thin = half * Mth.clamp(Math.min(last.distanceTo(eye), next.distanceTo(eye)) / 3.5, 0.12, 1.0);
            rod(last, next, thin * 1.9, rim, alpha * 0.4F);
            rod(last, next, thin, core, alpha);
            if (branches > 0 && part < parts && random(part + 71 + flicker) < 0.45F) {
                Vec3 off = way.normalize()
                        .scale(0.6 + random(part + 72 + flicker))
                        .add(
                                (random(part + 73 + flicker) - 0.5) * 2.4,
                                (random(part + 74 + flicker) - 0.5) * 2.4,
                                (random(part + 75 + flicker) - 0.5) * 2.4);
                bolt(next, next.add(off), half * 0.55, jag * 0.6F, 0, flicker + part * 17, core, rim, alpha * 0.8F);
            }
            last = next;
        }
    }

    void from(Vec3 place, Consumer<Brush> draw) {
        stack.pushPose();
        stack.translate(place.x, place.y, place.z);
        draw.accept(
                new Brush(stack, buffers, origin.add(place), origin.add(eye), terrain, yaw, age, life, seed, share));
        stack.popPose();
        pose = stack.last();
    }

    void over(Terrain ground, Consumer<Brush> draw) {
        double down = ground.base() - origin.y;
        stack.pushPose();
        stack.translate(0.0, down, 0.0);
        draw.accept(new Brush(
                stack, buffers, origin.add(0.0, down, 0.0), origin.add(eye), ground, yaw, age, life, seed, share));
        stack.popPose();
        pose = stack.last();
    }

    void model(
            String name,
            String clip,
            float ticks,
            Vec3 at,
            Quaternionf turn,
            float scale,
            int color,
            float alpha,
            boolean bright) {
        Sculpt sculpt = Sculpt.of(name);
        if (sculpt == null || alpha <= 0.02F || scale <= 0.001F) {
            return;
        }
        stack.pushPose();
        stack.translate(at.x, at.y, at.z);
        stack.mulPose(turn);
        stack.scale(scale / 16.0F, scale / 16.0F, scale / 16.0F);
        sculpt.draw(
                stack,
                buffers,
                clip,
                ticks,
                bright ? FULL : light(at),
                OverlayTexture.NO_OVERLAY,
                alpha(0xFF000000 | color, alpha),
                whole ? 0.0 : at.distanceTo(eye) / Math.max(0.5, scale));
        stack.popPose();
        pose = stack.last();
    }

    void thing(ItemStack thing, Vec3 at, Quaternionf turn, float roll, float balance, float scale) {
        if (thing.isEmpty() || scale <= 0.01F) {
            return;
        }
        stack.pushPose();
        stack.translate(at.x, at.y, at.z);
        stack.mulPose(turn);
        stack.mulPose(new Quaternionf().rotationX(roll));
        stack.mulPose(new Quaternionf().rotationY(Mth.HALF_PI));
        stack.scale(scale, scale, scale);
        stack.translate(0.0F, -balance / 16.0F, 0.0F);
        Minecraft.getInstance()
                .getItemRenderer()
                .renderStatic(
                        thing,
                        ItemDisplayContext.NONE,
                        light(at),
                        OverlayTexture.NO_OVERLAY,
                        stack,
                        buffers,
                        terrain.level(),
                        0);
        stack.popPose();
        pose = stack.last();
    }

    Vec3 across(Quaternionf turn, double angle, double reach) {
        Vector3f off = turn.transform(
                new Vector3f((float) (Math.sin(angle) * reach), (float) (Math.cos(angle) * reach), 0.0F));
        return new Vec3(off);
    }

    Quaternionf facing() {
        return new Quaternionf().rotationY((float) Math.atan2(-ahead.x, -ahead.z));
    }

    static Quaternionf along(Vec3 way) {
        double level = Math.sqrt(way.x * way.x + way.z * way.z);
        return new Quaternionf().rotationY((float) Math.atan2(-way.x, -way.z)).rotateX((float)
                Math.atan2(way.y, level));
    }
}
