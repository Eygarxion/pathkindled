package com.pathkindled.client.combat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.fx.Ghosts;
import com.pathkindled.combat.WeaponItem;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Vector3f;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class WeaponCoating {
    static final float[][] SHELLS = {{0.012F, 190.0F}, {0.032F, 105.0F}};
    private static final float[][] RIM = {{0.014F, 100.0F}, {0.034F, 45.0F}};
    private static final int AROUND = 8;
    private static Method firstPersonArm;
    private static final EffectDrawing DRAWING = new EffectDrawing("The weapon glow of Venomous Weapons");

    private WeaponCoating() {}

    static boolean glows(ItemStack stack, LivingEntity holder, boolean mainHand) {
        if (stack.isEmpty()
                || !(stack.getItem() instanceof WeaponItem weapon
                                && !weapon.family().isGauntlet()
                        || (mainHand
                                && (stack.getItem() instanceof SwordItem
                                        || stack.getItem() instanceof AxeItem
                                        || stack.getItem() instanceof MaceItem)))) {
            return false;
        }
        // items with their own renderer use other textures, the shell only reads the item atlas
        return !Minecraft.getInstance()
                .getItemRenderer()
                .getModel(stack, holder.level(), holder, 0)
                .isCustomRenderer();
    }

    static float pulse(float time) {
        return 0.825F + 0.175F * Mth.sin(time * 0.25F);
    }

    static MultiBufferSource shell(MultiBufferSource real, float distance, int alpha) {
        int color = FastColor.ARGB32.color(alpha, 110, 255, 90);
        return EffectDrawing.surfaces(type -> new Shell(
                real.getBuffer(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS)), distance, color));
    }

    private static MultiBufferSource mask(MultiBufferSource real) {
        return EffectDrawing.surfaces(type -> new Nearer(real.getBuffer(MASK)));
    }

    private static MultiBufferSource rim(MultiBufferSource real, float pulse, double far) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        float wide = far < 1.0 ? 0.5F : Mth.clamp((float) far / 6.0F, 1.0F, 2.5F);
        Vector3f[] ways = new Vector3f[RIM.length * AROUND];
        int[] colors = new int[ways.length];
        for (int index = 0; index < ways.length; index++) {
            float[] ring = RIM[index / AROUND];
            float angle = (index % AROUND + 0.5F * (index / AROUND)) * Mth.TWO_PI / AROUND;
            ways[index] = new Vector3f(camera.getLeftVector())
                    .mul(Mth.cos(angle) * ring[0] * wide)
                    .add(new Vector3f(camera.getUpVector()).mul(Mth.sin(angle) * ring[0] * wide));
            colors[index] = FastColor.ARGB32.color(Math.round(ring[1] * pulse), 110, 255, 90);
        }
        return EffectDrawing.surfaces(type ->
                new Rim(real.getBuffer(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS)), ways, colors));
    }

    private static final RenderType MASK = new Mask(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));

    private static final class Mask extends RenderType {
        Mask(RenderType like) {
            super(
                    "pathkindled_weapon_mask",
                    like.format(),
                    like.mode(),
                    like.bufferSize(),
                    false,
                    true,
                    () -> {
                        like.setupRenderState();
                        RenderSystem.colorMask(false, false, false, false);
                    },
                    () -> {
                        RenderSystem.colorMask(true, true, true, true);
                        like.clearRenderState();
                    });
        }
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new Layer(renderer, event.getContext().getItemInHandRenderer()));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (DRAWING.off()
                || minecraft.player == null
                || !AbilityVisuals.coated(minecraft.player.getId())
                || !glows(event.getItemStack(), minecraft.player, event.getHand() == InteractionHand.MAIN_HAND)) {
            return;
        }
        try {
            if (firstPersonArm == null) {
                firstPersonArm = ObfuscationReflectionHelper.findMethod(
                        ItemInHandRenderer.class,
                        "renderArmWithItem",
                        AbstractClientPlayer.class,
                        float.class,
                        float.class,
                        InteractionHand.class,
                        float.class,
                        ItemStack.class,
                        float.class,
                        PoseStack.class,
                        MultiBufferSource.class,
                        int.class);
            }
            // a copy, so a failure in the hand pass cannot leave pushes on the shared stack
            PoseStack pose = EffectDrawing.copy(event.getPoseStack());
            float pulse = pulse(minecraft.player.tickCount + event.getPartialTick());
            for (float[] shell : SHELLS) {
                firstPersonArm.invoke(
                        minecraft.getEntityRenderDispatcher().getItemInHandRenderer(),
                        minecraft.player,
                        event.getPartialTick(),
                        event.getInterpolatedPitch(),
                        event.getHand(),
                        event.getSwingProgress(),
                        event.getItemStack(),
                        event.getEquipProgress(),
                        pose,
                        shell(event.getMultiBufferSource(), shell[0] * 0.5F, Math.round(shell[1] * pulse)),
                        LightTexture.FULL_BRIGHT);
            }
        } catch (Throwable problem) {
            DRAWING.failed(problem);
        }
    }

    static final class Layer extends PlayerItemInHandLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Layer(
                RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                ItemInHandRenderer items) {
            super(parent, items);
        }

        @Override
        public void render(
                PoseStack shared,
                MultiBufferSource buffers,
                int light,
                AbstractClientPlayer player,
                float limbSwing,
                float limbSwingAmount,
                float partialTick,
                float ageInTicks,
                float netHeadYaw,
                float headPitch) {
            if (DRAWING.off() || Ghosts.drawing() || !AbilityVisuals.coated(player.getId())) {
                return;
            }
            try {
                float pulse = pulse(ageInTicks);
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (!glows(stack, player, hand == InteractionHand.MAIN_HAND)) {
                        continue;
                    }
                    HumanoidArm arm = hand == InteractionHand.MAIN_HAND
                            ? player.getMainArm()
                            : player.getMainArm().getOpposite();
                    ItemDisplayContext place = arm == HumanoidArm.LEFT
                            ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                            : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
                    if (EffectDrawing.inWorld(player, buffers)) {
                        double far = Minecraft.getInstance()
                                .gameRenderer
                                .getMainCamera()
                                .getPosition()
                                .distanceTo(player.getEyePosition());
                        DRAWING.draw(shared, player.position(), (pose, own) -> {
                            renderArmWithItem(player, stack, place, arm, pose, mask(own), LightTexture.FULL_BRIGHT);
                            renderArmWithItem(
                                    player, stack, place, arm, pose, rim(own, pulse, far), LightTexture.FULL_BRIGHT);
                        });
                        continue;
                    }
                    for (float[] shell : SHELLS) {
                        renderArmWithItem(
                                player,
                                stack,
                                place,
                                arm,
                                EffectDrawing.copy(shared),
                                shell(buffers, shell[0], Math.round(shell[1] * pulse)),
                                LightTexture.FULL_BRIGHT);
                    }
                }
            } catch (Throwable problem) {
                DRAWING.failed(problem);
            }
        }
    }

    record Shell(VertexConsumer out, float distance, int color) implements VertexConsumer {
        @Override
        public void addVertex(
                float x,
                float y,
                float z,
                int ignoredColor,
                float u,
                float v,
                int overlay,
                int light,
                float normalX,
                float normalY,
                float normalZ) {
            out.addVertex(
                    x + normalX * distance,
                    y + normalY * distance,
                    z + normalZ * distance,
                    color,
                    u,
                    v,
                    OverlayTexture.NO_OVERLAY,
                    LightTexture.FULL_BRIGHT,
                    normalX,
                    normalY,
                    normalZ);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            out.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            out.setColor(color);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            out.setOverlay(OverlayTexture.NO_OVERLAY);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            out.setLight(LightTexture.FULL_BRIGHT);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            out.setNormal(x, y, z);
            return this;
        }
    }

    private static final class Nearer extends NullVertices {
        private static final float BY = 0.05F;
        private final VertexConsumer out;

        Nearer(VertexConsumer out) {
            this.out = out;
        }

        @Override
        public void addVertex(
                float x,
                float y,
                float z,
                int color,
                float u,
                float v,
                int overlay,
                int light,
                float normalX,
                float normalY,
                float normalZ) {
            float share = 1.0F - BY / Math.max(4.0F * BY, Mth.sqrt(x * x + y * y + z * z));
            out.addVertex(
                    x * share,
                    y * share,
                    z * share,
                    color,
                    u,
                    v,
                    OverlayTexture.NO_OVERLAY,
                    light,
                    normalX,
                    normalY,
                    normalZ);
        }
    }

    private static final class Rim extends NullVertices {
        private final VertexConsumer out;
        private final Vector3f[] ways;
        private final int[] colors;
        private final float[] face = new float[20];
        private int corner;

        Rim(VertexConsumer out, Vector3f[] ways, int[] colors) {
            this.out = out;
            this.ways = ways;
            this.colors = colors;
        }

        @Override
        public void addVertex(
                float x,
                float y,
                float z,
                int color,
                float u,
                float v,
                int overlay,
                int light,
                float normalX,
                float normalY,
                float normalZ) {
            int at = corner * 5;
            face[at] = x;
            face[at + 1] = y;
            face[at + 2] = z;
            face[at + 3] = u;
            face[at + 4] = v;
            if (++corner < 4) {
                return;
            }
            corner = 0;
            for (int way = 0; way < ways.length; way++) {
                for (int from = 0; from < face.length; from += 5) {
                    out.addVertex(
                            face[from] + ways[way].x,
                            face[from + 1] + ways[way].y,
                            face[from + 2] + ways[way].z,
                            colors[way],
                            face[from + 3],
                            face[from + 4],
                            OverlayTexture.NO_OVERLAY,
                            LightTexture.FULL_BRIGHT,
                            0.0F,
                            1.0F,
                            0.0F);
                }
            }
        }
    }
}
