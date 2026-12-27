package com.pathkindled.item;

public final class TailPlacement {
    public static final float FOLLOW = 1.0F;
    public static final float DRAG = 0.15F;
    public static final float SLACK = 0.3F;
    public static final float CATCH = 1.6F;

    private TailPlacement() {}

    public static float[] place(
            float tailY,
            float tailZ,
            boolean front,
            float legAngle,
            float hipY,
            float hipZ,
            float bodyY,
            float bodyZ,
            float bodyAngle) {
        float sinBody = (float) Math.sin(bodyAngle), cosBody = (float) Math.cos(bodyAngle);
        float sinLeg = (float) Math.sin(legAngle), cosLeg = (float) Math.cos(legAngle);
        float relY = bodyY + tailY * cosBody - tailZ * sinBody - hipY;
        float relZ = bodyZ + tailY * sinBody + tailZ * cosBody - hipZ;
        float depth = -relY * sinLeg + relZ * cosLeg;
        float push = (front ? depth > tailZ : depth < tailZ) ? tailZ - depth : 0.0F;
        float pushY = -sinLeg * push, pushZ = cosLeg * push;
        boolean towards = front ? legAngle < 0.0F : legAngle > 0.0F;
        float swing = Math.abs(legAngle),
                follows = towards ? swing * FOLLOW : Math.min(swing, Math.max(swing * DRAG, (swing - SLACK) * CATCH));
        return new float[] {
            pushY * cosBody + pushZ * sinBody,
            -pushY * sinBody + pushZ * cosBody,
            Math.copySign(follows, legAngle) - bodyAngle
        };
    }
}
