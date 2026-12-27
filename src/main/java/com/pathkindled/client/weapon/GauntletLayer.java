package com.pathkindled.client.weapon;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.PaintedFaces;
import com.pathkindled.combat.PathkindledWeapon;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.slf4j.Logger;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class GauntletLayer
        extends PlayerItemInHandLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final Logger LOGGER = LogUtils.getLogger();

    private record Worn(float[][] right, float[][] left, RenderType paint) {}

    private static final Map<Item, Worn> WORN = new HashMap<>();

    private GauntletLayer(
            RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
            ItemInHandRenderer items) {
        super(parent, items);
    }

    private static boolean isGauntlet(ItemStack stack) {
        return stack.getItem() instanceof PathkindledWeapon weapon
                && weapon.family().isGauntlet();
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new GauntletLayer(renderer, event.getContext().getItemInHandRenderer()));
            }
        }
    }

    @SubscribeEvent
    public static void onReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> WORN.clear());
    }

    @Override
    public void render(
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            AbstractClientPlayer player,
            float walk,
            float pace,
            float partial,
            float age,
            float yaw,
            float pitch) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (isGauntlet(stack)) {
                HumanoidArm arm = hand == InteractionHand.MAIN_HAND
                        ? player.getMainArm()
                        : player.getMainArm().getOpposite();
                draw(
                        pose,
                        buffers,
                        light,
                        getParentModel(),
                        arm,
                        stack,
                        player.getSkin().model() == PlayerSkin.Model.SLIM);
            }
        }
    }

    private static Worn worn(Item item) {
        return WORN.computeIfAbsent(item, key -> {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(key);
            float[][] right = read(id), left = new float[right.length][];
            for (int index = 0; index < right.length; index++) {
                left[index] = turnedOver(right[index]);
            }
            return new Worn(
                    right,
                    left,
                    RenderType.entityCutout(id.withPath(path -> "textures/entity/gauntlet/" + path + ".png")));
        });
    }

    private static float[] turnedOver(float[] face) {
        float[] out = face.clone();
        out[0] = -face[0];
        for (int corner = 0; corner < 4; corner++) {
            System.arraycopy(face, 3 + (3 - corner) * 5, out, 3 + corner * 5, 5);
            out[3 + corner * 5] = -out[3 + corner * 5];
        }
        return out;
    }

    private static void draw(
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            PlayerModel<AbstractClientPlayer> body,
            HumanoidArm arm,
            ItemStack stack,
            boolean slim) {
        Worn worn = worn(stack.getItem());
        ModelPart part = arm == HumanoidArm.RIGHT ? body.rightArm : body.leftArm;
        float side = arm == HumanoidArm.RIGHT ? -1.0F : 1.0F;
        pose.pushPose();
        part.translateAndRotate(pose);
        pose.translate(side * (slim ? 0.5F : 1.0F) / 16.0F, 0.0F, 0.0F);
        if (slim) {
            pose.scale(0.8F, 1.0F, 1.0F);
        }
        VertexConsumer out = buffers.getBuffer(worn.paint());
        PoseStack.Pose last = pose.last();
        for (float[] face : arm == HumanoidArm.RIGHT ? worn.right() : worn.left()) {
            PaintedFaces.draw(out, last, face, 0, 1.0F / 16.0F, -1, OverlayTexture.NO_OVERLAY, light);
        }
        pose.popPose();
    }

    private static float[][] read(ResourceLocation item) {
        try (Reader reader = Minecraft.getInstance()
                .getResourceManager()
                .openAsReader(item.withPath(path -> "gauntlet_models/" + path + ".json"))) {
            JsonArray list = JsonParser.parseReader(reader).getAsJsonArray();
            float[][] faces = new float[list.size()][24];
            for (int index = 0; index < faces.length; index++) {
                JsonArray numbers = list.get(index).getAsJsonArray();
                for (int n = 0; n < 24; n++) {
                    faces[index][n] = numbers.get(n).getAsFloat();
                }
            }
            return faces;
        } catch (Exception exception) {
            LOGGER.error("Could not read the model of {}", item, exception);
            return new float[0][];
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        AbstractClientPlayer player = Minecraft.getInstance().player;
        if (player == null || !isGauntlet(event.getItemStack())) {
            return;
        }
        event.setCanceled(true);
        if (player.isInvisible() || player.isScoping()) {
            return;
        }
        HumanoidArm arm = event.getHand() == InteractionHand.MAIN_HAND
                ? player.getMainArm()
                : player.getMainArm().getOpposite();
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F, swing = event.getSwingProgress(), root = Mth.sqrt(swing);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(
                side * (-0.3F * Mth.sin(root * Mth.PI) + 0.64F),
                0.4F * Mth.sin(root * Mth.TWO_PI) - 0.6F - event.getEquipProgress() * 0.6F,
                -0.4F * Mth.sin(swing * Mth.PI) - 0.72F);
        pose.mulPose(Axis.YP.rotationDegrees(side * 45.0F));
        pose.mulPose(Axis.YP.rotationDegrees(side * Mth.sin(root * Mth.PI) * 70.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(side * Mth.sin(swing * swing * Mth.PI) * -20.0F));
        pose.translate(-side, 3.6F, 3.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(side * 120.0F));
        pose.mulPose(Axis.XP.rotationDegrees(200.0F));
        pose.mulPose(Axis.YP.rotationDegrees(side * -135.0F));
        pose.translate(side * 5.6F, 0.0F, 0.0F);
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player)
                instanceof PlayerRenderer renderer) {
            if (arm == HumanoidArm.RIGHT) {
                renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
            } else {
                renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
            }
            draw(
                    pose,
                    event.getMultiBufferSource(),
                    event.getPackedLight(),
                    renderer.getModel(),
                    arm,
                    event.getItemStack(),
                    player.getSkin().model() == PlayerSkin.Model.SLIM);
        }
        pose.popPose();
    }
}
