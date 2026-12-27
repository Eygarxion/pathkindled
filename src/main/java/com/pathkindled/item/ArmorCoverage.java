package com.pathkindled.item;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ArmorCoverage {
    public static final Map<String, float[]> PARTS = Map.of(
            "head",
            new float[] {-4, -8, -4, 4, 0, 4},
            "body",
            new float[] {-4, 0, -2, 4, 12, 2},
            "right_arm",
            new float[] {-3, -2, -2, 1, 10, 2},
            "left_arm",
            new float[] {-1, -2, -2, 3, 10, 2},
            "right_leg",
            new float[] {-2, 0, -2, 2, 12, 2},
            "left_leg",
            new float[] {-2, 0, -2, 2, 12, 2});
    private static final float STEP = 0.5F;

    private ArmorCoverage() {}

    public static Map<String, float[]> wrapped(JsonObject bones) {
        Map<String, float[]> out = new HashMap<>();
        for (Map.Entry<String, JsonElement> bone : bones.entrySet()) {
            float[] part = PARTS.get(bone.getKey());
            if (part == null) {
                continue;
            }
            List<float[]> quads = new ArrayList<>();
            for (JsonElement element : bone.getValue().getAsJsonArray()) {
                JsonArray numbers = element.getAsJsonArray();
                float[] quad = new float[numbers.size()];
                for (int index = 0; index < quad.length; index++) {
                    quad[index] = numbers.get(index).getAsFloat();
                }
                quads.add(quad);
            }
            float first = Float.NaN, last = Float.NaN;
            for (float y = part[1] + STEP / 2; y < part[4]; y += STEP) {
                if (aroundRow(quads, part, y)) {
                    first = Float.isNaN(first) ? y : first;
                    last = y;
                }
            }
            if (!Float.isNaN(first)) {
                float top = first - STEP / 2, bottom = last + STEP / 2;
                out.put(bone.getKey(), new float[] {
                    top <= part[1] + 0.01F ? Float.NEGATIVE_INFINITY : top,
                    bottom >= part[4] - 0.01F ? Float.POSITIVE_INFINITY : bottom
                });
            }
        }
        return out;
    }

    private static boolean aroundRow(List<float[]> quads, float[] part, float y) {
        int[][] sides = {{0, -1}, {0, 1}, {2, -1}, {2, 1}};
        for (int[] side : sides) {
            int axis = side[0], sign = side[1];
            float limit = sign < 0 ? -part[axis] : part[axis + 3];
            boolean found = false;
            for (float[] quad : quads) {
                if (Math.abs(quad[axis] - sign) > 0.1F) {
                    continue;
                }
                float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
                for (int corner = 0; corner < 4; corner++) {
                    low = Math.min(low, quad[4 + corner * 5]);
                    high = Math.max(high, quad[4 + corner * 5]);
                }
                if (low <= y && y <= high && quad[3 + axis] * sign >= limit - 0.01F) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    public static List<float[]> uncovered(List<float[]> covered) {
        List<float[]> sorted = new ArrayList<>(covered);
        sorted.sort((a, b) -> Float.compare(a[0], b[0]));
        List<float[]> out = new ArrayList<>();
        float from = Float.NEGATIVE_INFINITY;
        for (float[] range : sorted) {
            if (range[0] > from) {
                out.add(new float[] {from, range[0]});
            }
            from = Math.max(from, range[1]);
        }
        if (from < Float.POSITIVE_INFINITY) {
            out.add(new float[] {from, Float.POSITIVE_INFINITY});
        }
        return out;
    }

    public static List<float[]> clip(List<float[]> polygon, int key, float low, float high) {
        return cut(cut(polygon, key, low, true), key, high, false);
    }

    private static List<float[]> cut(List<float[]> polygon, int key, float limit, boolean keepAbove) {
        List<float[]> out = new ArrayList<>();
        if (Float.isInfinite(limit)) {
            return polygon;
        }
        for (int index = 0; index < polygon.size(); index++) {
            float[] current = polygon.get(index), next = polygon.get((index + 1) % polygon.size());
            boolean inCurrent = keepAbove ? current[key] >= limit : current[key] <= limit;
            boolean inNext = keepAbove ? next[key] >= limit : next[key] <= limit;
            if (inCurrent) {
                out.add(current);
            }
            if (inCurrent != inNext) {
                float share = (limit - current[key]) / (next[key] - current[key]);
                float[] between = new float[current.length];
                for (int attribute = 0; attribute < current.length; attribute++) {
                    between[attribute] = current[attribute] + (next[attribute] - current[attribute]) * share;
                }
                out.add(between);
            }
        }
        return out;
    }
}
