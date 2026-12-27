package com.pathkindled.client.summon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.combat.EffectDrawing;
import com.pathkindled.client.fx.FxSounds;
import com.pathkindled.client.fx.Sculpt;
import com.pathkindled.combat.PathkindledEntities;
import com.pathkindled.summon.Called;
import com.pathkindled.summon.Helper;
import com.pathkindled.summon.Helper.Act;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Quaternionf;

public final class HelperRenderer extends EntityRenderer<Helper> {
    private static final float SOFT = 3.0F, RISEN_SOFT = 5.0F;
    private static final EffectDrawing DRAWING = new EffectDrawing("Helpers");

    private final Helper.Kind kind;
    private final ResourceLocation texture;
    private Sculpt made;
    private Sculpt.Pose pose;

    private HelperRenderer(EntityRendererProvider.Context context, Helper.Kind kind) {
        super(context);
        this.kind = kind;
        this.texture = Pathkindled.id("textures/sculpt/" + kind.id() + ".png");
        this.shadowRadius = kind.width * 0.62F;
        this.shadowStrength = kind == Helper.Kind.SPIRIT_WOLF ? 0.45F : 1.0F;
    }

    @EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            PathkindledEntities.HELPERS.forEach((kind, type) ->
                    event.registerEntityRenderer(type.get(), context -> new HelperRenderer(context, kind)));
            Called.looksThrough = owner -> Minecraft.getInstance().player != null
                    && Minecraft.getInstance().player.getUUID().equals(owner);
            Helper.heard = (helper, act) -> FxSounds.play(
                    "fx.helper_"
                            + (act == Act.LOOSE
                                    ? act.clip()
                                    : helper.kind().id() + "_"
                                            + (act == Act.HOWL
                                                            || act == Act.TAUNT
                                                            || act == Act.SLAM
                                                            || act == Act.SHOVE
                                                    ? act.clip()
                                                    : "strikes")),
                    helper.position(),
                    helper);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(Helper helper) {
        return texture;
    }

    @Override
    protected float getShadowRadius(Helper helper) {
        return super.getShadowRadius(helper)
                * Mth.clamp(helper.risen(0.0F) / kind.rise, 0.0F, 1.0F)
                * (helper.deathTime > 0 ? Math.max(0.0F, 1.0F - helper.deathTime / 12.0F) : 1.0F);
    }

    @Override
    public void render(Helper helper, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        Sculpt sculpt = Sculpt.of(kind.id());
        float risen = helper.risen(partial);
        if (sculpt != null && risen > 0.0F && !helper.isInvisible()) {
            if (made != sculpt) {
                made = sculpt;
                pose = sculpt.pose();
            }
            float turn = Mth.rotLerp(partial, helper.yBodyRotO, helper.yBodyRot);
            stance(helper, sculpt, risen, turn, partial);
            float gone =
                    helper.deathTime > 0 ? Mth.clamp((helper.deathTime + partial - 6.0F) / 6.0F, 0.0F, 1.0F) : 0.0F;
            if (kind == Helper.Kind.SPIRIT_WOLF) {
                light = LightTexture.pack(Math.max(LightTexture.block(light), 11), LightTexture.sky(light));
            }
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(180.0F - turn));
            stack.scale(0.0625F, 0.0625F, 0.0625F);
            int lit = light,
                    hurt = OverlayTexture.pack(0.0F, helper.hurtTime > 0 && helper.deathTime == 0),
                    color = (int) (255.0F * (1.0F - gone)) << 24 | 0xFFFFFF;
            double far = entityRenderDispatcher.camera.getPosition().distanceTo(helper.position());
            if (EffectDrawing.inWorld(helper, buffers)) {
                DRAWING.draw(
                        stack,
                        helper.getPosition(partial),
                        (own, faces) -> sculpt.draw(own, faces, pose, lit, hurt, color, far));
            } else {
                sculpt.draw(stack, buffers, pose, lit, hurt, color, far);
            }
            stack.popPose();
        }
        super.render(helper, yaw, partial, stack, buffers, light);
    }

    private void stance(Helper helper, Sculpt sculpt, float risen, float turn, float partial) {
        float age = helper.tickCount + partial, going = helper.going(partial), fast = Math.abs(going);
        float walk = sculpt.stride("walk") / sculpt.ticks("walk"), run = sculpt.stride("run") / sculpt.ticks("run");
        float runs = ease((fast - walk * 1.4F) / Math.max(0.02F, run * 0.75F - walk * 1.4F)),
                goes = ease(fast / (walk * 0.8F));
        float step = helper.stride(partial) / Mth.lerp(runs, sculpt.stride("walk"), sculpt.stride("run"));
        pose.rest().play("idle", age + helper.getId() * 7, 1.0F, true);
        pose.play("walk", step * sculpt.ticks("walk"), goes, true)
                .play("run", step * sculpt.ticks("run"), goes * runs, true);

        Act act = helper.act();
        float busy = 0.0F;
        float aimed = helper.aimed(partial);
        if (aimed > 0.0F) {
            busy = Math.min(1.0F, aimed / SOFT);
            pose.play("aim", aimed, busy, false);
        }
        if (act != null && sculpt.has(act.clip())) {
            float at = helper.actAge(partial), length = sculpt.ticks(act.clip());
            float share = Math.min(
                    act == Act.LOOSE ? 1.0F : Math.min(1.0F, (at + 0.5F) / SOFT),
                    Mth.clamp((length - at) / (SOFT + 1.0F), 0.0F, 1.0F));
            if (act == Act.HOWL) {
                share *= 1.0F - goes;
            }
            busy = Math.max(busy, share);
            pose.play(act.clip(), at, share, false);
        }
        if (helper.deathTime > 0) {
            pose.play("vanish", helper.deathTime + partial, Math.min(1.0F, (helper.deathTime + partial) / 2.0F), true);
            return;
        }
        float rises = sculpt.ticks("summon");
        if (risen < rises) {
            float share = Mth.clamp((rises - risen) / RISEN_SOFT, 0.0F, 1.0F);
            busy = Math.max(busy, share);
            pose.play("summon", risen, share, true);
        }
        float free = 1.0F - 0.75F * busy;
        float
                side =
                        Mth.clamp(
                                        Mth.wrapDegrees(Mth.rotLerp(partial, helper.yHeadRotO, helper.yHeadRot) - turn),
                                        -65.0F,
                                        65.0F)
                                * free,
                down = Mth.clamp(Mth.lerp(partial, helper.xRotO, helper.getXRot()), -40.0F, 40.0F) * free;
        for (String bone : new String[] {"neck", "head"}) {
            pose.turn(
                    bone,
                    new Quaternionf().rotationY(-side * 0.5F * Mth.DEG_TO_RAD).rotateX(-down * 0.5F * Mth.DEG_TO_RAD));
        }
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
