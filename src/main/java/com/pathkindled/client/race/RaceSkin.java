package com.pathkindled.client.race;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.pathkindled.Pathkindled;
import com.pathkindled.race.Race;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;

final class RaceSkin {
    record Look(ResourceLocation texture, int skin, int hair) {}

    private record Key(ResourceLocation own, Race race) {}

    private record Tone(int color, float share) {}

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MOST = 64;
    private static final float SAME = 0.050F, OTHER = 0.078F;
    private static final int DARK_HAIR = 0x5A3C28;

    private static final Map<Key, Look> LOOKS = new LinkedHashMap<>(16, 0.75F, true);
    private static final Set<Key> WANTED = new HashSet<>(), HOPELESS = new HashSet<>();
    private static int made;

    private RaceSkin() {}

    private static Tone tone(Race race) {
        return switch (race) {
            case ORC -> new Tone(0x7E9E52, 0.80F);
            case GOBLIN -> new Tone(0xA0BC48, 0.82F);
            case TROLL -> new Tone(0x7096A0, 0.78F);
            case DEMON -> new Tone(0xB43C30, 0.68F);
            case DARK_ELF -> new Tone(0x7E74A4, 0.76F);
            case HALF_GIANT -> new Tone(0xBC8A62, 0.0F);
            case HIGH_ELF, FAIRY -> new Tone(0xF0D0B8, 0.0F);
            default -> new Tone(0xDCA884, 0.0F);
        };
    }

    static Look of(ResourceLocation own, Race race) {
        Key key = new Key(own, race);
        Look look = LOOKS.get(key);
        if (look == null && !HOPELESS.contains(key)) {
            WANTED.add(key);
        }
        return look;
    }

    static Look plain(ResourceLocation own, Race race) {
        return new Look(own, tone(race).color, DARK_HAIR);
    }

    static void work() {
        if (WANTED.isEmpty()) {
            return;
        }
        Key key = WANTED.iterator().next();
        WANTED.remove(key);
        try {
            NativeImage image = read(key.own());
            if (image != null) {
                LOOKS.put(key, make(key, image));
                if (LOOKS.size() > MOST) {
                    Map.Entry<Key, Look> eldest = LOOKS.entrySet().iterator().next();
                    LOOKS.remove(eldest.getKey());
                    release(eldest);
                }
            }
        } catch (Exception problem) {
            HOPELESS.add(key);
            LOGGER.error("Could not recolor the skin {}", key.own(), problem);
        }
    }

    static void clear() {
        LOOKS.entrySet().forEach(RaceSkin::release);
        LOOKS.clear();
        WANTED.clear();
        HOPELESS.clear();
    }

    private static void release(Map.Entry<Key, Look> one) {
        if (!one.getValue().texture().equals(one.getKey().own())) {
            Minecraft.getInstance().getTextureManager().release(one.getValue().texture());
        }
    }

    private static NativeImage read(ResourceLocation texture) {
        GlStateManager._bindTexture(
                Minecraft.getInstance().getTextureManager().getTexture(texture).getId());
        int wide = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH),
                high = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (wide <= 0 || high <= 0) {
            return null;
        }
        if (wide < 64 || wide != high || wide % 64 != 0 || wide > 1024) {
            throw new IllegalArgumentException("Unsupported skin size " + wide + "x" + high);
        }
        NativeImage image = new NativeImage(wide, high, false);
        image.downloadTexture(0, false);
        int k = wide / 64;
        for (int x = 8 * k; x < 16 * k; x++) {
            if (image.getPixelRGBA(x, 12 * k) >>> 24 != 0) {
                return image;
            }
        }
        image.close();
        return null;
    }

    private static float[] color(int pixel) {
        return new float[] {pixel & 255, pixel >> 8 & 255, pixel >> 16 & 255};
    }

    private static float light(float[] c) {
        return 0.30F * c[0] + 0.59F * c[1] + 0.11F * c[2];
    }

    private static float apart(float[] a, float[] b) {
        float all = Math.max(1.0F, a[0] + a[1] + a[2]), other = Math.max(1.0F, b[0] + b[1] + b[2]), sum = 0.0F;
        for (int i = 0; i < 3; i++) {
            float off = a[i] / all - b[i] / other;
            sum += off * off;
        }
        return Mth.sqrt(sum);
    }

    private static boolean couldBeSkin(float[] c) {
        float most = Math.max(c[0], Math.max(c[1], c[2])),
                least = Math.min(c[0], Math.min(c[1], c[2])),
                full = (most - least) / Math.max(1.0F, most);
        return c[0] >= c[1] && c[1] >= c[2] * 0.92F && most > 48.0F && full > 0.10F && full < 0.72F;
    }

    private static int rgb(float[] c) {
        return Mth.clamp(Math.round(c[0]), 0, 255) << 16
                | Mth.clamp(Math.round(c[1]), 0, 255) << 8
                | Mth.clamp(Math.round(c[2]), 0, 255);
    }

    private static List<float[]> area(NativeImage image, int x0, int y0, int x1, int y1) {
        int k = image.getWidth() / 64;
        List<float[]> out = new ArrayList<>();
        for (int y = y0 * k; y < y1 * k; y++) {
            for (int x = x0 * k; x < x1 * k; x++) {
                int pixel = image.getPixelRGBA(x, y);
                if (pixel >>> 24 > 128) {
                    out.add(color(pixel));
                }
            }
        }
        return out;
    }

    private static float[] middle(List<float[]> colors, float from, float to) {
        List<float[]> sorted = colors.stream()
                .sorted((a, b) -> Float.compare(light(a), light(b)))
                .toList();
        float[] sum = new float[3];
        int first = (int) (from * (sorted.size() - 1)), last = Math.max(first, (int) (to * (sorted.size() - 1)));
        for (int i = first; i <= last; i++) {
            for (int c = 0; c < 3; c++) {
                sum[c] += sorted.get(i)[c] / (last - first + 1);
            }
        }
        return sum;
    }

    private static float[] skinOf(NativeImage image) {
        int k = image.getWidth() / 64;
        List<float[]> face =
                area(image, 8, 9, 16, 16).stream().filter(RaceSkin::couldBeSkin).toList();
        float[] best = null;
        int most = 0;
        for (float[] one : face) {
            List<float[]> like = face.stream()
                    .filter(other -> apart(one, other) < SAME * 0.8F)
                    .toList();
            int counts = (int) (like.size() * (0.4F + light(middle(like, 0.4F, 0.6F)) / 255.0F) * 100.0F);
            if (like.size() >= 9 * k * k && counts > most) {
                most = counts;
                best = middle(like, 0.45F, 0.8F);
            }
        }
        return best;
    }

    private static Look make(Key key, NativeImage image) {
        Tone tone = tone(key.race());
        float[] skin = skinOf(image), goal = {tone.color >> 16 & 255, tone.color >> 8 & 255, tone.color & 255};
        List<float[]> top = area(image, 40, 0, 48, 8);
        if (top.size() < 20) {
            top = area(image, 8, 0, 16, 8);
        }
        float[] hair = middle(top, 0.35F, 0.9F);
        int hairColor = skin != null && apart(hair, skin) < SAME && Math.abs(light(hair) / light(skin) - 1.0F) < 0.3F
                ? DARK_HAIR
                : rgb(hair);
        if (skin == null || tone.share <= 0.0F) {
            image.close();
            return new Look(key.own(), skin == null ? tone.color : rgb(skin), hairColor);
        }
        float own = light(skin);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getPixelRGBA(x, y);
                if (pixel >>> 24 == 0) {
                    continue;
                }
                float[] c = color(pixel);
                float shade = light(c) / own,
                        is =
                                Mth.clamp((OTHER - apart(c, skin)) / (OTHER - SAME), 0.0F, 1.0F)
                                        * Mth.clamp((shade - 0.38F) / 0.14F, 0.0F, 1.0F)
                                        * Mth.clamp((1.75F - shade) / 0.25F, 0.0F, 1.0F);
                if (is > 0.0F) {
                    for (int i = 0; i < 3; i++) {
                        c[i] = Mth.lerp(tone.share * is, c[i], Math.min(255.0F, goal[i] * shade));
                    }
                    int out = rgb(c);
                    image.setPixelRGBA(x, y, pixel & 0xFF000000 | (out & 255) << 16 | out & 0xFF00 | out >> 16 & 255);
                }
            }
        }
        ResourceLocation name = Pathkindled.id("race_skin/" + key.race().id() + "_" + made++);
        Minecraft.getInstance().getTextureManager().register(name, new DynamicTexture(image));
        float[] now = {
            Mth.lerp(tone.share, skin[0], goal[0]),
            Mth.lerp(tone.share, skin[1], goal[1]),
            Mth.lerp(tone.share, skin[2], goal[2])
        };
        return new Look(name, rgb(now), hairColor);
    }
}
