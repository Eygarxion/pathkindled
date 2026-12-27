package com.pathkindled.client.motion;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.pathkindled.Pathkindled;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

public final class Motion {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, Optional<Motion>> LOADED = new HashMap<>();
    static final int HEAD = 0,
            TORSO = 1,
            RIGHT_ARM = 2,
            LEFT_ARM = 3,
            RIGHT_LEG = 4,
            LEFT_LEG = 5,
            RIGHT_ITEM = 6,
            LEFT_ITEM = 7;
    private static final String[] NAMES = {
        "head", "torso", "rightArm", "leftArm", "rightLeg", "leftLeg", "rightItem", "leftItem"
    };
    private static final Map<String, Integer> PARTS = new HashMap<>();

    static {
        for (int index = 0; index < NAMES.length; index++) {
            PARTS.put(NAMES[index], index);
        }
    }

    public record Trail(boolean right, float start, float end, float from, float to, String look) {}

    final int ticks, fadeIn, fadeOut;
    final int waits, lands;
    final boolean keepsFirstPerson;
    public final boolean arms;
    final boolean planted;
    private final float[][] places = new float[NAMES.length][], turns = new float[NAMES.length][];
    private final Map<String, float[]> cues = new HashMap<>();
    public final List<Trail> trails = new ArrayList<>();

    private Motion(JsonObject file) {
        ticks = file.get("ticks").getAsInt();
        fadeIn = file.getAsJsonArray("fade").get(0).getAsInt();
        fadeOut = file.getAsJsonArray("fade").get(1).getAsInt();
        arms = !file.get("first").getAsString().equals("hand");
        keepsFirstPerson = file.get("first").getAsString().equals("old");
        waits = file.has("falls") ? file.getAsJsonArray("falls").get(0).getAsInt() : -1;
        lands = file.has("falls") ? file.getAsJsonArray("falls").get(1).getAsInt() : -1;
        planted = file.has("planted");
        file.getAsJsonObject("parts").entrySet().forEach(entry -> {
            int part = PARTS.get(entry.getKey());
            JsonObject one = entry.getValue().getAsJsonObject();
            places[part] = one.has("p") ? numbers(one.getAsJsonArray("p"), 0.01F) : null;
            turns[part] = one.has("r") ? numbers(one.getAsJsonArray("r"), 0.0001F) : null;
        });
        if (file.has("cues")) {
            file.getAsJsonObject("cues")
                    .entrySet()
                    .forEach(entry ->
                            cues.put(entry.getKey(), numbers(entry.getValue().getAsJsonArray(), 0.001F)));
        }
        if (file.has("trails")) {
            for (JsonElement element : file.getAsJsonArray("trails")) {
                JsonArray one = element.getAsJsonArray();
                trails.add(new Trail(
                        one.get(0).getAsString().equals("R"),
                        one.get(1).getAsFloat(),
                        one.get(2).getAsFloat(),
                        one.get(3).getAsFloat(),
                        one.get(4).getAsFloat(),
                        one.get(5).getAsString()));
            }
        }
    }

    private static float[] numbers(JsonArray array, float unit) {
        float[] out = new float[array.size()];
        for (int index = 0; index < out.length; index++) {
            out[index] = array.get(index).getAsInt() * unit;
        }
        return out;
    }

    public static Motion of(String name) {
        return LOADED.computeIfAbsent(name, key -> {
                    Optional<Resource> found = Minecraft.getInstance()
                            .getResourceManager()
                            .getResource(Pathkindled.id("motions/" + key + ".json"));
                    if (found.isEmpty()) {
                        return Optional.empty();
                    }
                    try (Reader reader = found.get().openAsReader()) {
                        return Optional.of(
                                new Motion(JsonParser.parseReader(reader).getAsJsonObject()));
                    } catch (Exception problem) {
                        LOGGER.error("Could not read motion {}", key, problem);
                        return Optional.empty();
                    }
                })
                .orElse(null);
    }

    static Integer part(String name) {
        return PARTS.get(name);
    }

    boolean moves(int part) {
        return places[part] != null;
    }

    boolean turns(int part) {
        return turns[part] != null;
    }

    Vector3f place(int part, float tick, Vector3f out) {
        float[] own = places[part];
        float at = Mth.clamp(tick, 0.0F, ticks), share = at - Mth.floor(at);
        int a = Mth.floor(at) * 3, b = Math.min(a + 3, own.length - 3);
        return out.set(
                Mth.lerp(share, own[a], own[b]),
                Mth.lerp(share, own[a + 1], own[b + 1]),
                Mth.lerp(share, own[a + 2], own[b + 2]));
    }

    Quaternionf turn(int part, float tick, Quaternionf out) {
        float[] own = turns[part];
        float at = Mth.clamp(tick, 0.0F, ticks), share = at - Mth.floor(at);
        int a = Mth.floor(at) * 4, b = Math.min(a + 4, own.length - 4);
        return out.set(own[a], own[a + 1], own[a + 2], own[a + 3])
                .normalize()
                .slerp(new Quaternionf(own[b], own[b + 1], own[b + 2], own[b + 3]).normalize(), share);
    }

    public float cue(String name, float tick, float otherwise) {
        float[] own = cues.get(name);
        if (own == null) {
            return otherwise;
        }
        float at = Mth.clamp(tick, 0.0F, own.length - 1);
        int a = Mth.floor(at);
        return Mth.lerp(at - a, own[a], own[Math.min(a + 1, own.length - 1)]);
    }

    public boolean has(String cue) {
        return cues.containsKey(cue);
    }

    @EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
    static final class Reload {
        private Reload() {}

        @SubscribeEvent
        public static void onListeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) manager -> LOADED.clear());
        }
    }
}
