package com.pathkindled.client.race;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.armor.SetArmorModel;
import com.pathkindled.client.fx.Sculpt;
import com.pathkindled.item.SetArmorItem;
import com.pathkindled.race.Race;
import com.pathkindled.race.Races;
import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.slf4j.Logger;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class RaceLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private enum Tone {
        OWN,
        SKIN,
        HAIR
    }

    private record Part(String model, String on, Tone tone, boolean wings) {}

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<Race, List<Part>> PARTS = new EnumMap<>(Race.class);
    private static final int WING_CLEAR = 0xD6000000;

    private RaceLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new RaceLayer(renderer));
            }
        }
    }

    @SubscribeEvent
    public static void onReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) RaceLayer::read);
    }

    private static void read(ResourceManager manager) {
        PARTS.clear();
        try (Reader reader = manager.openAsReader(Pathkindled.id("sculpts/looks.json"))) {
            JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(entry -> Race.byId(entry.getKey())
                    .ifPresent(race -> {
                        List<Part> parts = new ArrayList<>();
                        for (JsonElement element : entry.getValue().getAsJsonArray()) {
                            JsonArray one = element.getAsJsonArray();
                            String on = one.get(0).getAsString(),
                                    tone = one.get(1).getAsString();
                            parts.add(new Part(
                                    "look_" + race.id() + "_" + on + "_" + tone,
                                    on,
                                    switch (tone) {
                                        case "skin" -> Tone.SKIN;
                                        case "hair" -> Tone.HAIR;
                                        default -> Tone.OWN;
                                    },
                                    race == Race.FAIRY && on.equals("body")));
                        }
                        PARTS.put(race, parts);
                    }));
        } catch (Exception problem) {
            LOGGER.error("Could not read the race models", problem);
        }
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
        Race race = Races.of(player).orElse(null);
        List<Part> parts = race == null ? null : PARTS.get(race);
        if (parts == null || player.isInvisible() || player.isSpectator()) {
            return;
        }
        PlayerModel<AbstractClientPlayer> body = getParentModel();
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        boolean elytra = chest.getItem() instanceof ElytraItem, covered = !chest.isEmpty() && !elytra;
        boolean masked = player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof SetArmorItem worn
                && SetArmorModel.closesFace(worn.set());
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        double far = Minecraft.getInstance()
                .gameRenderer
                .getMainCamera()
                .getPosition()
                .distanceTo(player.position());
        RaceSkin.Look look = RaceLooks.of(player, race);
        for (Part part : parts) {
            if (part.wings ? elytra : covered && !part.on.equals("head")) {
                continue;
            }
            ModelPart on =
                    switch (part.on) {
                        case "head" -> body.head;
                        case "right_arm" -> body.rightArm;
                        case "left_arm" -> body.leftArm;
                        default -> body.body;
                    };
            Sculpt model = Sculpt.of(part.model);
            if (model == null || !on.visible) {
                continue;
            }
            Sculpt.Pose stands = model.pose();
            if (part.wings) {
                Wings.hold(stands, player, pace, age, covered);
            } else if (masked) {
                stands.without("head")
                        .without("brows")
                        .without("jaw")
                        .shift("plait0", 0.0F, 2.7F, 0.0F)
                        .shift("sideR0", 0.0F, 2.3F, 0.0F)
                        .shift("sideL0", 0.0F, 2.3F, 0.0F);
            }
            pose.pushPose();
            on.translateAndRotate(pose);
            pose.scale(-1.0F / 16.0F, -1.0F / 16.0F, 1.0F / 16.0F);
            if (part.wings) {
                pose.scale(Wings.SIZE, Wings.SIZE, Wings.SIZE);
            }
            model.draw(
                    pose,
                    buffers,
                    stands,
                    light,
                    overlay,
                    (part.wings ? WING_CLEAR : 0xFF000000)
                            | (part.tone == Tone.SKIN ? look.skin() : part.tone == Tone.HAIR ? look.hair() : 0xFFFFFF),
                    far);
            pose.popPose();
        }
    }
}
