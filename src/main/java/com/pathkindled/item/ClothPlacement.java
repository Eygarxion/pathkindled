package com.pathkindled.item;

public final class ClothPlacement {
    private static final float LEG = 3.5F;
    private static final float WAIST = 11.0F;

    private ClothPlacement() {}

    public record Leg(float angle, float hipY, float hipZ) {}

    public static float[][] hang(
            boolean front,
            float startY,
            float startZ,
            float[] lengths,
            float lean,
            float[] flutter,
            float bodyY,
            float bodyZ,
            float bodyAngle,
            Leg right,
            Leg left) {
        int side = front ? -1 : 1;
        float[][] out = new float[lengths.length][];
        float y = startY, z = startZ * side;
        float[][] points = {points(right, side, bodyY, bodyZ, bodyAngle), points(left, side, bodyY, bodyZ, bodyAngle)};
        for (int index = 0; index < lengths.length; index++) {
            float share = lengths.length == 1 ? 0.8F : 0.3F + 0.85F * index / (lengths.length - 1);
            float upright = -bodyAngle * side,
                    rest = y + lengths[index] * 0.5F > WAIST ? upright : Math.max(0.0F, upright);
            float angle = Math.max(rest, -0.9F) + lean * share + flutter[index];
            boolean last = index == lengths.length - 1;
            for (float[] leg : points) {
                for (int point = 0; point < leg.length; point += 2) {
                    float down = leg[point] - y, away = leg[point + 1] - z;
                    float far = (float) Math.sqrt(down * down + away * away);
                    if (down > 0.2F && far <= lengths[index] + (last ? 0.0F : 1.5F)) {
                        angle = Math.max(angle, (float) Math.atan2(away, down));
                    }
                }
            }
            angle = Math.min(angle, 1.9F);
            out[index] = new float[] {y, z * side, angle * side};
            y += lengths[index] * (float) Math.cos(angle);
            z += lengths[index] * (float) Math.sin(angle);
        }
        return out;
    }

    private static float[] points(Leg leg, int side, float bodyY, float bodyZ, float bodyAngle) {
        float sinLeg = (float) Math.sin(leg.angle()),
                cosLeg = (float) Math.cos(leg.angle()),
                sinBody = (float) Math.sin(bodyAngle),
                cosBody = (float) Math.cos(bodyAngle);
        float[] out = new float[14];
        for (int index = 0; index < 7; index++) {
            float along = index * 2.0F;
            float y = leg.hipY() + along * cosLeg - side * LEG * sinLeg - bodyY,
                    z = leg.hipZ() + along * sinLeg + side * LEG * cosLeg - bodyZ;
            out[index * 2] = y * cosBody + z * sinBody;
            out[index * 2 + 1] = (-y * sinBody + z * cosBody) * side;
        }
        return out;
    }
}
