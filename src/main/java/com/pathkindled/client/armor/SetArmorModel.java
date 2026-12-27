package com.pathkindled.client.armor;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.Graphics;
import com.pathkindled.client.PaintedFaces;
import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.fx.Ghosts;
import com.pathkindled.client.motion.MotionPlayer;
import com.pathkindled.item.ArmorCoverage;
import com.pathkindled.item.ArmorSet;
import com.pathkindled.item.ClothPlacement;
import com.pathkindled.item.PathkindledItems;
import com.pathkindled.item.SetArmorItem;
import com.pathkindled.item.TailPlacement;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.slf4j.Logger;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class SetArmorModel extends HumanoidModel<LivingEntity> {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ArmorSet, Map<EquipmentSlot, SetArmorModel>> MODELS = new EnumMap<>(ArmorSet.class);

    private record Panel(float x, float y, float z, int leg, boolean front, float[][] faces) {}

    private record Chain(float x, float y, float z, boolean front, float[] lengths, float[][][] faces) {}

    private final Map<String, float[][]> faces = new HashMap<>();
    private final List<Panel> panels = new ArrayList<>();
    private final List<Chain> chains = new ArrayList<>();
    private Map<String, float[]> wrapped = Map.of();
    private boolean closed;
    private boolean slim;
    private float trail, flung, sway, stir, age;
    private float least;
    private boolean cloaked;

    SetArmorModel(JsonObject model, String piece) {
        super(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 32)
                .bakeRoot());
        JsonObject bones = model.getAsJsonObject("pieces").getAsJsonObject(piece);
        if (bones == null) {
            return;
        }
        wrapped = ArmorCoverage.wrapped(bones);
        bones.entrySet()
                .forEach(bone -> faces.put(bone.getKey(), quads(bone.getValue().getAsJsonArray())));
        closed = closed(faces.get("head"));
        for (JsonElement element : model.getAsJsonArray("panels")) {
            JsonObject panel = element.getAsJsonObject();
            float[][] own = faces.remove(panel.get("bone").getAsString());
            if (own != null) {
                JsonArray pivot = panel.getAsJsonArray("pivot");
                String leg = panel.get("leg").getAsString();
                panels.add(new Panel(
                        pivot.get(0).getAsFloat(),
                        pivot.get(1).getAsFloat(),
                        pivot.get(2).getAsFloat(),
                        leg.equals("left") ? 1 : leg.equals("right") ? -1 : 0,
                        panel.get("front").getAsBoolean(),
                        own));
            }
        }
        for (JsonElement element : model.getAsJsonArray("chains")) {
            JsonObject chain = element.getAsJsonObject();
            JsonArray names = chain.getAsJsonArray("bones"),
                    lengths = chain.getAsJsonArray("lengths"),
                    pivot = chain.getAsJsonArray("pivot");
            if (!faces.containsKey(names.get(0).getAsString())) {
                continue;
            }
            float[][][] own = new float[names.size()][][];
            float[] long_ = new float[names.size()];
            for (int index = 0; index < own.length; index++) {
                own[index] = faces.remove(names.get(index).getAsString());
                long_[index] = lengths.get(index).getAsFloat();
            }
            chains.add(new Chain(
                    pivot.get(0).getAsFloat(),
                    pivot.get(1).getAsFloat(),
                    pivot.get(2).getAsFloat(),
                    chain.get("front").getAsBoolean(),
                    long_,
                    own));
        }
    }

    private static float[][] quads(JsonArray list) {
        float[][] quads = new float[list.size()][];
        for (int index = 0; index < quads.length; index++) {
            JsonArray numbers = list.get(index).getAsJsonArray();
            quads[index] = new float[numbers.size()];
            for (int n = 0; n < numbers.size(); n++) {
                quads[index][n] = numbers.get(n).getAsFloat();
            }
        }
        Arrays.sort(quads, Comparator.comparingDouble(quad -> -PaintedFaces.area(quad, 0)));
        return quads;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        draw(pose, buffer, light, overlay, color, head, "head");
        draw(pose, buffer, light, overlay, color, body, "body");
        draw(pose, buffer, light, overlay, color, rightArm, "right_arm", slim ? 0.75F : 1.0F, 1.0F);
        draw(pose, buffer, light, overlay, color, leftArm, "left_arm", slim ? 0.75F : 1.0F, -1.0F);
        draw(pose, buffer, light, overlay, color, rightLeg, "right_leg");
        draw(pose, buffer, light, overlay, color, leftLeg, "left_leg");
        for (Panel panel : panels) {
            boolean left = panel.leg() == 0
                    ? (panel.front() ? leftLeg.xRot < rightLeg.xRot : leftLeg.xRot > rightLeg.xRot)
                    : panel.leg() > 0;
            ModelPart leg = left ? leftLeg : rightLeg;
            float[] placed = TailPlacement.place(
                    panel.y(), panel.z(), panel.front(), leg.xRot, leg.y, leg.z, body.y, body.z, body.xRot);
            pose.pushPose();
            body.translateAndRotate(pose);
            pose.translate(panel.x() / 16.0F, (panel.y() + placed[0]) / 16.0F, (panel.z() + placed[1]) / 16.0F);
            pose.mulPose(Axis.XP.rotation(placed[2]));
            emit(pose, buffer, light, overlay, color, panel.faces());
            pose.popPose();
        }
        for (Chain chain : chains) {
            if (cloaked && !chain.front()) {
                continue;
            }
            float[] flutter = new float[chain.lengths().length];
            for (int index = 0; index < flutter.length; index++) {
                float down = flutter.length == 1 ? 0.6F : index / (float) (flutter.length - 1);
                flutter[index] = 0.045F
                        + 0.055F * down
                        + Mth.sin(age * 0.075F - down * 2.6F + chain.x() * 0.3F) * (0.016F + 0.062F * down)
                        + Mth.sin(age * 0.171F - down * 3.7F + 1.3F) * (0.006F + 0.026F * down)
                        + Mth.sin(age * 0.55F - down * 3.3F) * 0.07F * stir * (0.5F + 1.5F * down);
            }
            float[][] placed = ClothPlacement.hang(
                    chain.front(),
                    chain.y(),
                    chain.z(),
                    chain.lengths(),
                    chain.front() ? flung : trail + flung,
                    flutter,
                    body.y,
                    body.z,
                    body.xRot,
                    new ClothPlacement.Leg(rightLeg.xRot, rightLeg.y, rightLeg.z),
                    new ClothPlacement.Leg(leftLeg.xRot, leftLeg.y, leftLeg.z));
            float aside = chain.x();
            for (int index = 0; index < placed.length; index++) {
                pose.pushPose();
                body.translateAndRotate(pose);
                pose.translate(aside / 16.0F, placed[index][0] / 16.0F, placed[index][1] / 16.0F);
                pose.mulPose(Axis.ZP.rotation(sway));
                pose.mulPose(Axis.XP.rotation(placed[index][2]));
                emit(pose, buffer, light, overlay, color, chain.faces()[index]);
                pose.popPose();
                aside -= Mth.sin(sway) * chain.lengths()[index];
            }
        }
    }

    void follow(HumanoidModel<?> worn, LivingEntity wearer, float pace, float partial, float time) {
        head.copyFrom(worn.head);
        body.copyFrom(worn.body);
        rightArm.copyFrom(worn.rightArm);
        leftArm.copyFrom(worn.leftArm);
        rightLeg.copyFrom(worn.rightLeg);
        leftLeg.copyFrom(worn.leftLeg);
        young = worn.young;
        slim = slim(wearer);
        feel(wearer, pace, partial, time);
        cloaked = false;
    }

    private static boolean slim(LivingEntity wearer) {
        return wearer instanceof AbstractClientPlayer player && player.getSkin().model() == PlayerSkin.Model.SLIM;
    }

    private void feel(LivingEntity wearer, float pace, float partial, float time) {
        int leftOut = Math.max(
                Ghosts.drawing() ? 2 : 0,
                Graphics.leftOut(Minecraft.getInstance()
                        .gameRenderer
                        .getMainCamera()
                        .getPosition()
                        .distanceTo(wearer.position())));
        least = leftOut == 0 ? 0.0F : Graphics.SMALL[leftOut - 1];
        age = time;
        cloaked = !chains.isEmpty() && RelicLooks.cloaked(wearer);
        stir = Math.min(1.0F, pace);
        flung = 0.0F;
        sway = 0.016F * Mth.sin(time * 0.053F) + 0.008F * Mth.sin(time * 0.119F + 0.7F);
        trail = 0.45F * stir;
        if (wearer instanceof AbstractClientPlayer player) {
            double dx = Mth.lerp(partial, player.xCloakO, player.xCloak) - Mth.lerp(partial, player.xo, player.getX()),
                    dy = Mth.lerp(partial, player.yCloakO, player.yCloak) - Mth.lerp(partial, player.yo, player.getY()),
                    dz = Mth.lerp(partial, player.zCloakO, player.zCloak) - Mth.lerp(partial, player.zo, player.getZ());
            float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD,
                    sin = Mth.sin(yaw),
                    cos = -Mth.cos(yaw);
            float along = Mth.clamp((float) (dx * sin + dz * cos) * 50.0F, 0.0F, 62.0F),
                    aside = Mth.clamp((float) (dx * cos - dz * sin) * 50.0F, -12.0F, 12.0F),
                    fall = Mth.clamp((float) dy * 10.0F, -6.0F, 32.0F);
            trail = Math.max(0.0F, along + fall) * Mth.DEG_TO_RAD;
            sway += aside * Mth.DEG_TO_RAD;
            MotionPlayer motion = AbilityAnimations.playing(player);
            if (motion != null) {
                float spin = motion.spin(partial), share = Mth.clamp((Math.abs(spin) - 5.0F) / 20.0F, 0.0F, 1.0F);
                flung = 0.95F * share;
                sway -= Math.signum(spin) * 0.30F * share;
                stir = Math.max(stir, share);
            }
        }
    }

    private void draw(
            PoseStack pose, VertexConsumer buffer, int light, int overlay, int color, ModelPart part, String bone) {
        draw(pose, buffer, light, overlay, color, part, bone, 1.0F, 0.0F);
    }

    private void draw(
            PoseStack pose,
            VertexConsumer buffer,
            int light,
            int overlay,
            int color,
            ModelPart part,
            String bone,
            float widthScale,
            float anchorX) {
        float[][] quads = faces.get(bone);
        if (quads == null) {
            return;
        }
        pose.pushPose();
        part.translateAndRotate(pose);
        if (widthScale != 1.0F) {
            pose.translate(anchorX / 16.0F, 0.0F, 0.0F);
            pose.scale(widthScale, 1.0F, 1.0F);
            pose.translate(-anchorX / 16.0F, 0.0F, 0.0F);
        }
        emit(pose, buffer, light, overlay, color, quads);
        pose.popPose();
    }

    private void emit(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color, float[][] quads) {
        PoseStack.Pose last = pose.last();
        for (float[] quad : quads) {
            if (least > 0.0F && PaintedFaces.area(quad, 0) < least) {
                return;
            }
            PaintedFaces.draw(buffer, last, quad, 0, 1.0F / 16.0F, color, overlay, light);
        }
    }

    public static Map<String, float[]> wrapped(ArmorSet set, EquipmentSlot slot) {
        SetArmorModel model = of(set, slot);
        return model == null ? Map.of() : model.wrapped;
    }

    public static boolean closesFace(ArmorSet set) {
        SetArmorModel model = of(set, EquipmentSlot.HEAD);
        return model != null && model.closed;
    }

    private static boolean closed(float[][] head) {
        if (head == null) {
            return false;
        }
        for (float[] face : head) {
            float left = Float.MAX_VALUE,
                    right = -Float.MAX_VALUE,
                    top = Float.MAX_VALUE,
                    bottom = -Float.MAX_VALUE,
                    deep = 0.0F;
            for (int corner = 0; corner < 4; corner++) {
                float x = face[3 + corner * 5], y = face[4 + corner * 5];
                left = Math.min(left, x);
                right = Math.max(right, x);
                top = Math.min(top, y);
                bottom = Math.max(bottom, y);
                deep += face[5 + corner * 5] / 4.0F;
            }
            if (Math.abs(face[2]) > 0.5F
                    && left <= 0.0F
                    && right >= 0.0F
                    && top <= -2.6F
                    && bottom >= -2.6F
                    && deep < -3.9F
                    && deep > -9.0F) {
                return true;
            }
        }
        return false;
    }

    private static SetArmorModel of(ArmorSet set, EquipmentSlot slot) {
        return MODELS.computeIfAbsent(set, key -> {
                    Map<EquipmentSlot, SetArmorModel> pieces = new EnumMap<>(EquipmentSlot.class);
                    ResourceLocation file = ResourceLocation.fromNamespaceAndPath(
                            Pathkindled.MOD_ID, "armor_models/" + key.id + ".json");
                    try (Reader reader =
                            Minecraft.getInstance().getResourceManager().openAsReader(file)) {
                        JsonObject model = JsonParser.parseReader(reader).getAsJsonObject();
                        pieces.put(EquipmentSlot.HEAD, new SetArmorModel(model, "hood"));
                        pieces.put(EquipmentSlot.CHEST, new SetArmorModel(model, "tunic"));
                        pieces.put(EquipmentSlot.LEGS, new SetArmorModel(model, "leggings"));
                        pieces.put(EquipmentSlot.FEET, new SetArmorModel(model, "boots"));
                    } catch (Exception exception) {
                        LOGGER.error("Could not read armor model {}, using the vanilla shape", file, exception);
                    }
                    return pieces;
                })
                .get(slot);
    }

    @SubscribeEvent
    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        List<Item> items = new ArrayList<>();
        PathkindledItems.ARMOR.values().forEach(pieces -> pieces.forEach(piece -> items.add(piece.get())));
        event.registerItem(
                new IClientItemExtensions() {
                    @Override
                    public HumanoidModel<?> getHumanoidArmorModel(
                            LivingEntity wearer, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                        SetArmorModel model =
                                stack.getItem() instanceof SetArmorItem armor ? of(armor.set(), slot) : null;
                        if (model != null) {
                            model.slim = slim(wearer);
                        }
                        return model != null ? model : original;
                    }

                    @Override
                    public void setupModelAnimations(
                            LivingEntity wearer,
                            ItemStack stack,
                            EquipmentSlot slot,
                            Model model,
                            float walk,
                            float pace,
                            float partial,
                            float age,
                            float yaw,
                            float pitch) {
                        if (model instanceof SetArmorModel worn) {
                            worn.feel(wearer, pace, partial, age);
                        }
                    }
                },
                items.toArray(Item[]::new));
    }

    @SubscribeEvent
    public static void registerReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> MODELS.clear());
    }
}
