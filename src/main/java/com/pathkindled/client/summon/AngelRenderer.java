package com.pathkindled.client.summon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.combat.EffectDrawing;
import com.pathkindled.client.fx.Sculpt;
import com.pathkindled.combat.PathkindledEntities;
import com.pathkindled.summon.Called;
import com.pathkindled.summon.GuardianAngel;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class AngelRenderer extends EntityRenderer<GuardianAngel> {
    private static final float SOFT = 6.0F;
    private static final int HURT_TICKS = 10;
    private static final float VEILED = 0.16F;
    private static final ResourceLocation TEXTURE = Pathkindled.id("textures/sculpt/guardian_angel.png");
    private static final EffectDrawing DRAWING = new EffectDrawing("The guardian angel");

    private Sculpt made;
    private Sculpt.Pose pose;

    private AngelRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.6F;
        this.shadowStrength = 0.35F;
    }

    @EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(PathkindledEntities.GUARDIAN_ANGEL.get(), AngelRenderer::new);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(GuardianAngel angel) {
        return TEXTURE;
    }

    private float clear(GuardianAngel angel, float partial) {
        Camera camera = entityRenderDispatcher.camera;
        if (!camera.isDetached() || !Called.looksThrough.test(angel.getOwnerUUID())) {
            return 1.0F;
        }
        Vec3 eyes = camera.getPosition();
        double nearer = eyes.distanceTo(camera.getEntity().getEyePosition(partial))
                - eyes.distanceTo(angel.getEyePosition(partial));
        return (float) Mth.clampedLerp(1.0, VEILED, nearer);
    }

    @Override
    public void render(
            GuardianAngel angel, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        Sculpt sculpt = Sculpt.of("guardian_angel");
        float risen = angel.risen(partial);
        if (sculpt != null && risen > 0.0F && angel.deathTime == 0) {
            if (made != sculpt) {
                made = sculpt;
                pose = sculpt.pose();
            }
            float age = angel.tickCount + partial, comes = sculpt.has("summon") ? sculpt.ticks("summon") : 0.0F;
            pose.rest().play("hover", age, 1.0F, true);
            if (risen < comes) {
                pose.play("summon", risen, Mth.clamp((comes - risen) / SOFT, 0.0F, 1.0F), true);
            }
            if (angel.hurtTime > 0) {
                float at = HURT_TICKS - angel.hurtTime + partial;
                pose.play(
                        "flinch",
                        at,
                        Mth.clamp((HURT_TICKS - at) / 4.0F, 0.0F, 1.0F) * Math.min(1.0F, at / 1.5F),
                        false);
            }
            int lit = LightTexture.pack(15, LightTexture.sky(light)),
                    hurt = OverlayTexture.pack(0.0F, angel.hurtTime > 0),
                    color = (int) (255.0F * Math.min(clear(angel, partial), risen / 4.0F)) << 24 | 0xFFFFFF;
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, angel.yBodyRotO, angel.yBodyRot)));
            stack.scale(0.0625F, 0.0625F, 0.0625F);
            double far = entityRenderDispatcher.camera.getPosition().distanceTo(angel.position());
            if (EffectDrawing.inWorld(angel, buffers)) {
                DRAWING.draw(
                        stack,
                        angel.getPosition(partial),
                        (own, faces) -> sculpt.draw(own, faces, pose, lit, hurt, color, far));
            } else {
                sculpt.draw(stack, buffers, pose, lit, hurt, color, far);
            }
            stack.popPose();
        }
        super.render(angel, yaw, partial, stack, buffers, light);
    }
}
