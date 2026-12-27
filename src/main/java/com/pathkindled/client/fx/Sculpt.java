package com.pathkindled.client.fx;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.Graphics;
import com.pathkindled.client.PaintedFaces;
import com.pathkindled.client.combat.EffectDrawing;
import com.pathkindled.client.combat.ShaderPacks;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

public final class Sculpt {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, Optional<Sculpt>> LOADED = new HashMap<>();
    private static final int FRAME = 10;

    private static final class Bone {
        int parent;
        float x, y, z;
        float[] faces;
        int[] ends;
        final Matrix4f place = new Matrix4f();
        final Matrix3f placeNormal = new Matrix3f();
    }

    private record Clip(int ticks, boolean loop, Map<Integer, float[]> frames) {}

    private final List<Bone> bones = new ArrayList<>();
    private final Map<String, Integer> names = new HashMap<>();
    private final Map<String, Clip> clips = new HashMap<>();
    private final Map<String, Float> strides = new HashMap<>();
    private final ResourceLocation texture;
    private final RenderType solid, clear, bright;
    private final boolean glassy;
    private final Pose own;
    private final Matrix4f ground = new Matrix4f();
    private final Matrix3f groundNormal = new Matrix3f();

    private Sculpt(String name, JsonObject file) {
        texture = Pathkindled.id("textures/sculpt/" + name + ".png");
        solid = RenderType.entityCutoutNoCull(texture);
        clear = RenderType.entityTranslucentCull(texture);
        bright = EffectDrawing.veil(EffectDrawing.Veil.LIGHT, RenderType.entityTranslucentEmissive(texture));
        glassy = file.has("glassy");
        for (JsonElement element : file.getAsJsonArray("bones")) {
            JsonArray one = element.getAsJsonArray();
            Bone bone = new Bone();
            bone.parent = one.get(1).getAsInt();
            bone.x = one.get(2).getAsFloat();
            bone.y = one.get(3).getAsFloat();
            bone.z = one.get(4).getAsFloat();
            bone.faces = numbers(one.get(5).getAsJsonArray(), 1.0F);
            bone.ends = PaintedFaces.sort(bone.faces);
            names.put(one.get(0).getAsString(), bones.size());
            bones.add(bone);
        }
        if (file.has("clips")) {
            file.getAsJsonObject("clips").entrySet().forEach(entry -> {
                JsonObject one = entry.getValue().getAsJsonObject();
                Map<Integer, float[]> frames = new HashMap<>();
                one.getAsJsonObject("frames")
                        .entrySet()
                        .forEach(track -> frames.put(
                                names.get(track.getKey()),
                                numbers(track.getValue().getAsJsonArray(), 0.001F)));
                clips.put(
                        entry.getKey(),
                        new Clip(one.get("ticks").getAsInt(), one.get("loop").getAsBoolean(), frames));
            });
        }
        if (file.has("strides")) {
            file.getAsJsonObject("strides")
                    .entrySet()
                    .forEach(entry ->
                            strides.put(entry.getKey(), entry.getValue().getAsFloat()));
        }
        own = new Pose();
    }

    private static float[] numbers(JsonArray array, float unit) {
        float[] out = new float[array.size()];
        for (int index = 0; index < out.length; index++) {
            out[index] = array.get(index).getAsFloat() * unit;
        }
        return out;
    }

    public static Sculpt of(String name) {
        return LOADED.computeIfAbsent(name, key -> read(key, file(key))).orElse(null);
    }

    public static Sculpt find(String name) {
        return LOADED.computeIfAbsent(name, key -> {
                    Optional<Resource> found = file(key);
                    return found.isPresent() ? read(key, found) : Optional.empty();
                })
                .orElse(null);
    }

    private static Optional<Resource> file(String name) {
        return Minecraft.getInstance().getResourceManager().getResource(Pathkindled.id("sculpts/" + name + ".json"));
    }

    private static Optional<Sculpt> read(String name, Optional<Resource> found) {
        try (Reader reader = found.orElseThrow().openAsReader()) {
            return Optional.of(new Sculpt(name, JsonParser.parseReader(reader).getAsJsonObject()));
        } catch (Exception problem) {
            LOGGER.error("Could not read model {}", name, problem);
            return Optional.empty();
        }
    }

    public boolean has(String clip) {
        return clips.containsKey(clip);
    }

    public int ticks(String clip) {
        return clips.get(clip).ticks();
    }

    public float stride(String clip) {
        return strides.getOrDefault(clip, 1.0F);
    }

    public Pose pose() {
        return new Pose();
    }

    public float aside(String bone) {
        Integer index = names.get(bone);
        return index == null ? 0.0F : bones.get(index).x;
    }

    public final class Pose {
        private final Vector3f[] moves = new Vector3f[bones.size()], sizes = new Vector3f[bones.size()];
        private final Quaternionf[] turns = new Quaternionf[bones.size()];
        private final Quaternionf next = new Quaternionf(), after = new Quaternionf();
        private final Vector3f step = new Vector3f();
        private final boolean[] bare = new boolean[bones.size()];

        private Pose() {
            for (int index = 0; index < moves.length; index++) {
                moves[index] = new Vector3f();
                sizes[index] = new Vector3f(1.0F);
                turns[index] = new Quaternionf();
            }
        }

        public Pose rest() {
            for (int index = 0; index < moves.length; index++) {
                moves[index].zero();
                sizes[index].set(1.0F);
                turns[index].identity();
            }
            return this;
        }

        public Pose play(String name, float ticks, float share, boolean whole) {
            Clip clip = clips.get(name);
            if (clip == null || share <= 0.0F) {
                return this;
            }
            float at = clip.loop() ? Mth.positiveModulo(ticks, clip.ticks()) : Mth.clamp(ticks, 0.0F, clip.ticks());
            int a = Math.min((int) at, clip.ticks()), b = Math.min(a + 1, clip.ticks());
            float between = at - a;
            for (int bone = 0; bone < moves.length; bone++) {
                float[] frames = clip.frames().get(bone);
                if (frames == null) {
                    if (whole) {
                        moves[bone].mul(1.0F - share);
                        sizes[bone].lerp(step.set(1.0F), share);
                        turns[bone].slerp(next.identity(), share);
                    }
                    continue;
                }
                int i = a * FRAME, j = b * FRAME;
                moves[bone].lerp(
                        step.set(
                                Mth.lerp(between, frames[i], frames[j]),
                                Mth.lerp(between, frames[i + 1], frames[j + 1]),
                                Mth.lerp(between, frames[i + 2], frames[j + 2])),
                        share);
                sizes[bone].lerp(
                        step.set(
                                Mth.lerp(between, frames[i + 7], frames[j + 7]),
                                Mth.lerp(between, frames[i + 8], frames[j + 8]),
                                Mth.lerp(between, frames[i + 9], frames[j + 9])),
                        share);
                next.set(frames[i + 3], frames[i + 4], frames[i + 5], frames[i + 6])
                        .normalize()
                        .slerp(
                                after.set(frames[j + 3], frames[j + 4], frames[j + 5], frames[j + 6])
                                        .normalize(),
                                between);
                turns[bone].slerp(next, share);
            }
            return this;
        }

        public Matrix4f place(String bone, Matrix4f into) {
            Integer index = names.get(bone);
            into.identity();
            if (index != null) {
                stand(index, into);
                Bone own = bones.get(index);
                into.translate(-own.x, -own.y, -own.z);
            }
            return into;
        }

        public Vector3f joint(String bone) {
            Integer index = names.get(bone);
            Matrix4f into = new Matrix4f();
            if (index != null) {
                stand(index, into);
            }
            return into.getTranslation(new Vector3f());
        }

        private void stand(int index, Matrix4f into) {
            Bone bone = bones.get(index);
            Bone parent = bone.parent < 0 ? null : bones.get(bone.parent);
            if (parent != null) {
                stand(bone.parent, into);
            }
            Vector3f move = moves[index];
            into.translate(
                    bone.x - (parent == null ? 0.0F : parent.x) + move.x,
                    bone.y - (parent == null ? 0.0F : parent.y) + move.y,
                    bone.z - (parent == null ? 0.0F : parent.z) + move.z);
            into.rotate(turns[index])
                    .scale(
                            Math.max(sizes[index].x, 1.0E-3F),
                            Math.max(sizes[index].y, 1.0E-3F),
                            Math.max(sizes[index].z, 1.0E-3F));
        }

        public Pose shift(String bone, float x, float y, float z) {
            Integer index = names.get(bone);
            if (index != null) {
                moves[index].add(x, y, z);
            }
            return this;
        }

        public Pose without(String bone) {
            Integer index = names.get(bone);
            if (index != null) {
                bare[index] = true;
            }
            return this;
        }

        public Pose turn(String bone, Quaternionf turn) {
            Integer index = names.get(bone);
            if (index != null) {
                turns[index].premul(turn);
            }
            return this;
        }
    }

    void draw(
            PoseStack stack,
            MultiBufferSource buffers,
            String clip,
            float ticks,
            int light,
            int overlay,
            int color,
            double far) {
        own.rest();
        if (clip != null) {
            own.play(clip, ticks, 1.0F, false);
        }
        draw(stack, buffers, own, light, overlay, color, far);
    }

    public void draw(PoseStack stack, MultiBufferSource buffers, int light, int overlay, boolean foil) {
        draw(stack, ItemRenderer.getFoilBufferDirect(buffers, solid, false, foil), own.rest(), light, overlay, -1, 0.0);
    }

    public void draw(
            PoseStack stack, MultiBufferSource buffers, Pose pose, int light, int overlay, int color, double far) {
        // with a shader pack fully emissive bodies turn plain white
        boolean shines = light == LightTexture.FULL_BRIGHT && !ShaderPacks.inUse();
        RenderType type = clear;
        if (!glassy && (color >>> 24) >= 252) {
            type = solid;
        } else if (!glassy && shines) {
            type = bright;
        }
        draw(stack, buffers.getBuffer(type), pose, light, overlay, color, far);
    }

    // The parent pose is copied. PoseStack#last() is only valid until the next pop, and Sodium reuses those objects.
    private void draw(PoseStack stack, VertexConsumer out, Pose pose, int light, int overlay, int color, double far) {
        int leftOut = Graphics.leftOut(far);
        stack.pushPose();
        PoseStack.Pose last = stack.last();
        ground.set(last.pose());
        groundNormal.set(last.normal());
        for (int index = 0; index < bones.size(); index++) {
            Bone bone = bones.get(index);
            Vector3f size = pose.sizes[index], move = pose.moves[index];
            if (bone.parent >= 0) {
                Bone parent = bones.get(bone.parent);
                last.pose().set(parent.place);
                last.normal().set(parent.placeNormal);
                stack.translate(bone.x - parent.x + move.x, bone.y - parent.y + move.y, bone.z - parent.z + move.z);
            } else {
                last.pose().set(ground);
                last.normal().set(groundNormal);
                stack.translate(bone.x + move.x, bone.y + move.y, bone.z + move.z);
            }
            stack.mulPose(pose.turns[index]);
            if (size.x != 1.0F || size.y != 1.0F || size.z != 1.0F) {
                stack.scale(Math.max(size.x, 1.0E-3F), Math.max(size.y, 1.0E-3F), Math.max(size.z, 1.0E-3F));
            }
            bone.place.set(last.pose());
            bone.placeNormal.set(last.normal());
            float[] faces = bone.faces;
            if (!pose.bare[index] && Math.min(size.x, Math.min(size.y, size.z)) > 0.02F) {
                for (int face = 0; face < bone.ends[leftOut]; face += PaintedFaces.SIZE) {
                    PaintedFaces.draw(out, last, faces, face, 1.0F, color, overlay, light);
                }
            }
        }
        stack.popPose();
    }

    @EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
    static final class Reload {
        private Reload() {}

        // Has to run before the textures are reloaded.
        @SubscribeEvent
        public static void onListeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener(
                    (stage, manager, preparing, applying, background, game) -> CompletableFuture.runAsync(
                                    () -> {
                                        LOADED.values().stream()
                                                .flatMap(Optional::stream)
                                                .filter(one -> manager.getResource(one.texture)
                                                        .isEmpty())
                                                .forEach(one -> Minecraft.getInstance()
                                                        .getTextureManager()
                                                        .release(one.texture));
                                        LOADED.clear();
                                    },
                                    game)
                            .thenCompose(stage::wait));
        }
    }
}
