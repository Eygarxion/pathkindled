package com.pathkindled.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.Arrays;
import java.util.Comparator;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

public final class PaintedFaces {
    public static final int SIZE = 24;
    private static final int SHINES = 23;
    private static final Vector3f NORMAL = new Vector3f(), CORNER = new Vector3f();

    private PaintedFaces() {}

    public static float area(float[] faces, int from) {
        float ax = faces[from + 13] - faces[from + 3],
                ay = faces[from + 14] - faces[from + 4],
                az = faces[from + 15] - faces[from + 5];
        float bx = faces[from + 18] - faces[from + 8],
                by = faces[from + 19] - faces[from + 9],
                bz = faces[from + 20] - faces[from + 10];
        return 0.5F
                * Mth.sqrt(
                        Mth.square(ay * bz - az * by) + Mth.square(az * bx - ax * bz) + Mth.square(ax * by - ay * bx));
    }

    public static int[] sort(float[] faces) {
        Integer[] order = new Integer[faces.length / SIZE];
        for (int face = 0; face < order.length; face++) {
            order[face] = face * SIZE;
        }
        float[] old = faces.clone();
        Arrays.sort(order, Comparator.comparingDouble(from -> -area(old, from)));
        int[] ends = new int[Graphics.SMALL.length + 1];
        for (int face = 0; face < order.length; face++) {
            System.arraycopy(old, order[face], faces, face * SIZE, SIZE);
            for (int step = 0; step < ends.length; step++) {
                if (step == 0 || area(faces, face * SIZE) >= Graphics.SMALL[step - 1]) {
                    ends[step] = (face + 1) * SIZE;
                }
            }
        }
        return ends;
    }

    public static void draw(
            VertexConsumer out,
            PoseStack.Pose pose,
            float[] faces,
            int from,
            float unit,
            int color,
            int overlay,
            int light) {
        boolean shines = faces[from + SHINES] > 0.0F;
        if (shines) {
            // always lit from the front: up in the world, down in a GUI where y is flipped
            NORMAL.set(0.0F, RenderSystem.getVertexSorting() == VertexSorting.ORTHOGRAPHIC_Z ? -1.0F : 1.0F, 0.0F);
        } else {
            pose.transformNormal(faces[from], faces[from + 1], faces[from + 2], NORMAL);
        }
        int lit = shines ? LightTexture.FULL_BRIGHT : light;
        for (int at = from + 3; at < from + SHINES; at += 5) {
            pose.pose().transformPosition(faces[at] * unit, faces[at + 1] * unit, faces[at + 2] * unit, CORNER);
            out.addVertex(
                    CORNER.x,
                    CORNER.y,
                    CORNER.z,
                    color,
                    faces[at + 3],
                    faces[at + 4],
                    overlay,
                    lit,
                    NORMAL.x,
                    NORMAL.y,
                    NORMAL.z);
        }
    }
}
