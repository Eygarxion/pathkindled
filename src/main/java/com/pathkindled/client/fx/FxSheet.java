package com.pathkindled.client.fx;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.combat.EffectDrawing;
import com.pathkindled.client.combat.EffectDrawing.Veil;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
final class FxSheet {
    record Spot(float u, float v, float wide, float high, Part[] frames) {
        Part frame(float number) {
            return frames[Mth.clamp((int) number, 0, frames.length - 1)];
        }
    }

    record Part(int number, float left, float top, float right, float bottom, long fields) {
        boolean empty(double fromX, double fromY, double toX, double toY) {
            for (int y = field(fromY + 1.0E-4); y <= field(toY - 1.0E-4); y++) {
                for (int x = field(fromX + 1.0E-4); x <= field(toX - 1.0E-4); x++) {
                    if ((fields >>> y * FIELDS + x & 1L) != 0L) {
                        return false;
                    }
                }
            }
            return true;
        }

        private static int field(double share) {
            return Mth.clamp((int) (share * FIELDS), 0, FIELDS - 1);
        }
    }

    private static final int FIELDS = 8;

    private static final ResourceLocation TEXTURE = Pathkindled.id("textures/vfx/fx.png");
    static final RenderType BRIGHT = EffectDrawing.veil(Veil.LIGHT, RenderType.entityTranslucentEmissive(TEXTURE)),
            LIT = EffectDrawing.veil(Veil.DUST, RenderType.entityNoOutline(TEXTURE)),
            SOLID = RenderType.entityCutoutNoCull(TEXTURE);
    private static final Map<String, Spot> SPOTS = new HashMap<>();

    private FxSheet() {}

    @SubscribeEvent
    public static void onListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) FxSheet::load);
    }

    private static void load(ResourceManager resources) {
        SPOTS.clear();
        try (Reader reader = resources.openAsReader(Pathkindled.id("vfx/fx.json"));
                InputStream picture = resources.open(TEXTURE);
                NativeImage image = NativeImage.read(picture)) {
            JsonParser.parseReader(reader)
                    .getAsJsonObject()
                    .getAsJsonObject("spots")
                    .entrySet()
                    .forEach(entry -> {
                        JsonArray at = entry.getValue().getAsJsonArray();
                        int x = at.get(0).getAsInt(),
                                y = at.get(1).getAsInt(),
                                wide = at.get(2).getAsInt(),
                                high = at.get(3).getAsInt();
                        Part[] frames = new Part[at.get(4).getAsInt()];
                        for (int frame = 0; frame < frames.length; frame++) {
                            frames[frame] = part(image, frame, x + frame * wide, y, wide, high);
                        }
                        SPOTS.put(
                                entry.getKey(),
                                new Spot(
                                        (float) x / image.getWidth(),
                                        (float) y / image.getHeight(),
                                        (float) wide / image.getWidth(),
                                        (float) high / image.getHeight(),
                                        frames));
                    });
        } catch (IOException problem) {
            throw new UncheckedIOException(problem);
        }
    }

    private static Part part(NativeImage image, int frame, int x, int y, int wide, int high) {
        int left = wide, top = high, right = 0, bottom = 0;
        long fields = 0L;
        for (int row = 0; row < high; row++) {
            for (int column = 0; column < wide; column++) {
                if (image.getLuminanceOrAlpha(x + column, y + row) != 0) {
                    left = Math.min(left, column);
                    top = Math.min(top, row);
                    right = Math.max(right, column + 1);
                    bottom = Math.max(bottom, row + 1);
                    for (int fieldY = row * FIELDS / high; fieldY <= ((row + 1) * FIELDS - 1) / high; fieldY++) {
                        for (int fieldX = column * FIELDS / wide;
                                fieldX <= ((column + 1) * FIELDS - 1) / wide;
                                fieldX++) {
                            fields |= 1L << fieldY * FIELDS + fieldX;
                        }
                    }
                }
            }
        }
        return new Part(
                frame, (float) left / wide, (float) top / high, (float) right / wide, (float) bottom / high, fields);
    }

    static Spot spot(String name) {
        Spot spot = SPOTS.get(name);
        if (spot == null) {
            throw new IllegalArgumentException("no effect picture " + name);
        }
        return spot;
    }
}
