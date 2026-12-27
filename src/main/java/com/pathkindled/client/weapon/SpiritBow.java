package com.pathkindled.client.weapon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.combat.EffectDrawing;
import com.pathkindled.client.fx.Sculpt;
import com.pathkindled.client.motion.MotionPlayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
final class SpiritBow {
    private static final int DRAWN = 20;
    private static final EffectDrawing DRAWING = new EffectDrawing("The bow of light");

    private SpiritBow() {}

    static void draw(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer archer, MotionPlayer playing) {
        Sculpt bow = Sculpt.of("spirit_bow");
        if (bow == null) {
            return;
        }
        boolean loosed = playing.cue("loose", 0.0F) > 0.5F;
        Sculpt.Pose drawn = bow.pose()
                .play(loosed ? "loosed" : "draw", Math.max(0.0F, playing.cue("draw", 0.0F)) * DRAWN, 1.0F, false);
        pose.pushPose();
        pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
        if (EffectDrawing.inWorld(archer, buffers)) {
            DRAWING.draw(
                    pose,
                    archer.position(),
                    (own, faces) -> bow.draw(
                            own, faces, drawn, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xE8FFFFFF, 0.0));
        } else {
            bow.draw(pose, buffers, drawn, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xE8FFFFFF, 0.0);
        }
        pose.popPose();
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new Layer(renderer, event.getContext().getItemInHandRenderer()));
            }
        }
    }

    // A held item layer, because playerAnimator only draws those in first person.
    private static final class Layer
            extends PlayerItemInHandLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Layer(
                RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                ItemInHandRenderer items) {
            super(parent, items);
        }

        @Override
        public void render(
                PoseStack pose,
                MultiBufferSource buffers,
                int light,
                AbstractClientPlayer player,
                float limbSwing,
                float limbSwingAmount,
                float partial,
                float age,
                float yaw,
                float pitch) {
            MotionPlayer playing = AbilityAnimations.playing(player);
            if (playing == null || !playing.wantsBow() || player.isInvisible()) {
                return;
            }
            boolean right = player.getMainArm() == HumanoidArm.RIGHT;
            pose.pushPose();
            getParentModel().translateToHand(player.getMainArm(), pose);
            pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            pose.translate((right ? 1.0F : -1.0F) / 16.0F, 0.125F, -0.625F);
            playing.holdItem(pose, right, partial);
            pose.translate(0.0F, -2.0F / 16.0F, 1.8F / 16.0F);
            draw(pose, buffers, player, playing);
            pose.popPose();
        }
    }
}
