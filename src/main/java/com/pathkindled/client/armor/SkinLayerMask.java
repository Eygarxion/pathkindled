package com.pathkindled.client.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.combat.EffectDrawing;
import com.pathkindled.client.combat.NullVertices;
import com.pathkindled.item.ArmorCoverage;
import com.pathkindled.item.SetArmorItem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.Logger;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class SkinLayerMask {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final Map<Integer, Map<ModelPart, List<float[]>>> PLANS = new HashMap<>();
    private static final List<ModelPart> HIDDEN = new ArrayList<>();
    private static boolean broken;

    private SkinLayerMask() {}

    static Map<String, ModelPart> outerParts(PlayerModel<?> model) {
        return Map.of(
                "head",
                model.hat,
                "body",
                model.jacket,
                "right_arm",
                model.rightSleeve,
                "left_arm",
                model.leftSleeve,
                "right_leg",
                model.rightPants,
                "left_leg",
                model.leftPants);
    }

    // After vanilla has set the visible parts and before anything is drawn.
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPre(RenderPlayerEvent.Pre event) {
        HIDDEN.clear();
        PLANS.remove(event.getEntity().getId());
        if (broken || !(event.getEntity() instanceof AbstractClientPlayer player)) {
            return;
        }
        try {
            Map<String, List<float[]>> covered = new HashMap<>();
            for (EquipmentSlot slot : SLOTS) {
                ItemStack stack = player.getItemBySlot(slot);
                if (stack.getItem() instanceof SetArmorItem armor) {
                    SetArmorModel.wrapped(armor.set(), slot)
                            .forEach((bone, range) -> covered.computeIfAbsent(bone, key -> new ArrayList<>())
                                    .add(range));
                }
            }
            if (covered.isEmpty()) {
                return;
            }
            Map<ModelPart, List<float[]>> plan = new IdentityHashMap<>();
            Map<String, ModelPart> parts = outerParts(event.getRenderer().getModel());
            covered.forEach((bone, ranges) -> {
                ModelPart part = parts.get(bone);
                if (part == null || !part.visible) {
                    return;
                }
                part.visible = false;
                HIDDEN.add(part);
                List<float[]> rest = ArmorCoverage.uncovered(ranges);
                if (!rest.isEmpty()) {
                    plan.put(part, rest);
                }
            });
            if (!plan.isEmpty()) {
                PLANS.put(player.getId(), plan);
            }
        } catch (Throwable problem) {
            fail(problem);
        }
    }

    @SubscribeEvent
    public static void onPost(RenderPlayerEvent.Post event) {
        HIDDEN.forEach(part -> part.visible = true);
        HIDDEN.clear();
        PLANS.remove(event.getEntity().getId());
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new Layer(renderer));
            }
        }
    }

    private static void fail(Throwable problem) {
        broken = true;
        HIDDEN.forEach(part -> part.visible = true);
        HIDDEN.clear();
        PLANS.clear();
        LOGGER.error("Could not fit the skin layer under set armor", problem);
    }

    static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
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
            Map<ModelPart, List<float[]>> plan = PLANS.get(player.getId());
            if (plan == null || broken || player.isInvisible()) {
                return;
            }
            try {
                PoseStack pose = EffectDrawing.copy(shared);
                VertexConsumer buffer = buffers.getBuffer(
                        RenderType.entityTranslucent(player.getSkin().texture()));
                int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
                plan.forEach((part, ranges) -> {
                    PoseStack probe = new PoseStack();
                    probe.last().pose().set(pose.last().pose());
                    part.translateAndRotate(probe);
                    Matrix4f back = new Matrix4f(probe.last().pose()).invert();
                    part.visible = true;
                    try {
                        for (float[] range : ranges) {
                            part.render(pose, new Rows(buffer, back, range[0], range[1]), light, overlay);
                        }
                    } finally {
                        part.visible = false;
                    }
                });
            } catch (Throwable problem) {
                fail(problem);
            }
        }
    }

    static final class Rows extends NullVertices {
        private final VertexConsumer out;
        private final Matrix4f back;
        private final float low, high;
        private final List<float[]> face = new ArrayList<>(4);

        Rows(VertexConsumer out, Matrix4f back, float low, float high) {
            this.out = out;
            this.back = back;
            this.low = low;
            this.high = high;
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
            float local = back.transformPosition(x, y, z, new Vector3f()).y() * 16.0F;
            face.add(new float[] {x, y, z, u, v, local, color, overlay, light, normalX, normalY, normalZ});
            if (face.size() < 4) {
                return;
            }
            float[] first = face.get(0);
            List<float[]> kept = ArmorCoverage.clip(new ArrayList<>(face), 5, low, high);
            face.clear();
            if (kept.size() < 3) {
                return;
            }
            for (int start = 1; start + 1 < kept.size(); start += 2) {
                float[] a = kept.get(0),
                        b = kept.get(start),
                        c = kept.get(start + 1),
                        d = start + 2 < kept.size() ? kept.get(start + 2) : c;
                for (float[] corner : new float[][] {a, b, c, d}) {
                    out.addVertex(
                            corner[0],
                            corner[1],
                            corner[2],
                            (int) first[6],
                            corner[3],
                            corner[4],
                            (int) first[7],
                            (int) first[8],
                            first[9],
                            first[10],
                            first[11]);
                }
            }
        }
    }
}
