package com.pathkindled.client.classselection;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pathkindled.client.fx.Sculpt;
import com.pathkindled.client.fx.StagePainter;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class ClassFigure {
    private static final float PITCH = 13.0F;
    private static final float YAW = 22.0F;
    private static final float PITCH_SIN = Mth.sin(PITCH * Mth.DEG_TO_RAD);
    private static final float YAW_SIN = Mth.sin(YAW * Mth.DEG_TO_RAD), YAW_COS = Mth.cos(YAW * Mth.DEG_TO_RAD);
    private static final String COMES = "entrance", WAITS = "idle";
    private static final int GL_DEPTH_BUFFER_BIT = 0x100;
    private static final int TICKS = 20;
    private static final float SOLID = 0.985F;
    private static final int NEARLY_FULL = LightTexture.pack(15, 14);
    private static final float FIELD = 80.0F;

    private final Sculpt sculpt;
    private final ClassScene scene;
    private final int comes;
    private final Sculpt.Pose pose, shadow;
    private final Matrix4f place = new Matrix4f();
    private final float[] contactX = new float[2], contactY = new float[2], contactLift = new float[2];
    private float ticks, waited;
    private boolean plain;

    private ClassFigure(Sculpt sculpt, ClassScene scene) {
        this.sculpt = sculpt;
        this.scene = scene;
        this.comes = sculpt.ticks(COMES);
        this.pose = sculpt.pose();
        this.shadow = sculpt.pose();
    }

    static ClassFigure load(ClassVisuals visuals) throws IOException {
        return load("hero_" + visuals.characterClass.id(), ClassScene.of(visuals));
    }

    static ClassFigure load(String name, ClassScene scene) throws IOException {
        Sculpt sculpt = Sculpt.of(name);
        if (sculpt == null || !sculpt.has(COMES) || !sculpt.has(WAITS)) {
            throw new IOException("The character '" + name + "' is incomplete");
        }
        return new ClassFigure(sculpt, scene);
    }

    float height() {
        return scene.height;
    }

    ClassScene scene() {
        return scene;
    }

    void animate(float seconds, boolean plain) {
        this.plain = plain;
        ticks = seconds * TICKS;
        waited = plain ? ticks : ticks - comes;
        pose(pose, ticks);
        for (int foot = 0; foot < 2; foot++) {
            Vector3f sole = StagePainter.point(
                    pose.place(foot == 0 ? "legR2" : "legL2", place),
                    sculpt.aside(foot == 0 ? "legR2" : "legL2"),
                    0.0F,
                    -0.6F);
            contactX[foot] = -(YAW_COS * sole.x + YAW_SIN * sole.z);
            contactY[foot] = -(-YAW_SIN * sole.x + YAW_COS * sole.z) * PITCH_SIN;
            contactLift[foot] = Math.max(0.0F, sole.y);
        }
    }

    private void pose(Sculpt.Pose into, float at) {
        into.rest();
        if (plain) {
            into.play(WAITS, at, 1.0F, false);
        } else if (at < comes) {
            into.play(COMES, at, 1.0F, false);
        } else {
            into.play(WAITS, at - comes, 1.0F, false);
        }
    }

    float contactX(int foot) {
        return contactX[foot];
    }

    float contactY(int foot) {
        return contactY[foot];
    }

    float contactLift(int foot) {
        return contactLift[foot];
    }

    float presence() {
        return plain ? 1.0F : scene.presence(ticks);
    }

    void render(GuiGraphics graphics, float x, float y, float unit, float alpha) {
        float body = alpha * presence();
        PoseStack stack = graphics.pose();
        stack.pushPose();
        stack.translate(x, y, 60.0F * unit + 100.0F);
        stack.scale(-unit, -unit, -unit);
        stack.mulPose(Axis.XP.rotationDegrees(-PITCH));
        stack.mulPose(Axis.YP.rotationDegrees(YAW));

        graphics.flush();
        Lighting.setupForEntityInInventory();
        MultiBufferSource.BufferSource buffers = graphics.bufferSource();
        try {
            StagePainter painter = new StagePainter(stack, buffers, YAW, PITCH, alpha);
            StagePainter.hide(
                    stack,
                    buffers,
                    new Vector3f(0.0F, -0.05F, 0.0F),
                    new Vector3f(FIELD, 0.0F, 0.0F),
                    new Vector3f(0.0F, 0.0F, FIELD));
            if (!plain) {
                scene.before(painter, ticks);
                buffers.endBatch();
                if (scene.door(ticks)) {
                    StagePainter.hide(
                            stack,
                            buffers,
                            new Vector3f(0.0F, FIELD, ClassScene.DOOR),
                            new Vector3f(FIELD, 0.0F, 0.0F),
                            new Vector3f(0.0F, FIELD, 0.0F));
                }
            }
            if (body > SOLID) {
                sculpt.draw(stack, buffers, pose, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1, 0.0);
            } else if (body > 0.02F) {
                // depth first, so the inside does not show through
                RenderSystem.colorMask(false, false, false, false);
                sculpt.draw(stack, buffers, pose, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1, 0.0);
                buffers.endBatch();
                RenderSystem.colorMask(true, true, true, true);
                sculpt.draw(
                        stack,
                        buffers,
                        pose,
                        NEARLY_FULL,
                        OverlayTexture.NO_OVERLAY,
                        Math.round(body * 255.0F) << 24 | 0xFFFFFF,
                        0.0);
            }
            buffers.endBatch();
            for (int ghost = 1; !plain && ghost <= scene.ghosts(ticks); ghost++) {
                pose(shadow, Math.max(0.0F, ticks - ghost * 1.6F));
                int fade = Math.round(255.0F * alpha * 0.34F * (1.0F - ghost / 4.0F));
                sculpt.draw(
                        stack,
                        buffers,
                        shadow,
                        LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY,
                        fade << 24 | scene.ghostColor,
                        0.0);
                buffers.endBatch();
            }
            scene.after(painter, pose, ticks, waited, plain);
        } finally {
            graphics.flush();
            RenderSystem.colorMask(true, true, true, true);
            Lighting.setupFor3DItems();
            stack.popPose();
        }
        // the figure wrote depth in front of the GUI plane and would hide later widgets
        RenderSystem.clear(GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }
}
