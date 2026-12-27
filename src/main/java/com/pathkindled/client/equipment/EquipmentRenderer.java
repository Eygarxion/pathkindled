package com.pathkindled.client.equipment;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.fx.Sculpt;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ShieldModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.ThrownTridentRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

public final class EquipmentRenderer extends BlockEntityWithoutLevelRenderer {
    private static final String TRIDENT = "vanilla_trident",
            SHIELD = "vanilla_shield",
            PAINTED_SHIELD = "vanilla_shield_painted";
    private static final ResourceLocation SHIELD_PICTURE = Pathkindled.id("item/vanilla/shield"),
            FRAME_PICTURE = Pathkindled.id("item/vanilla/shield_frame");
    private static final float PIXEL = 1.0F / 16.0F;
    private static final float FRONT = 8.5F * PIXEL, BEFORE = 1.5F * PIXEL;
    private static final float LOWER = 1.4F * PIXEL;

    private ModelPart board;

    private EquipmentRenderer() {
        super(
                Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        board = new ShieldModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.SHIELD)).plate();
    }

    @Override
    public void renderByItem(
            ItemStack stack,
            ItemDisplayContext place,
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            int overlay) {
        BannerPatternLayers patterns = stack.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY);
        DyeColor color = stack.get(DataComponents.BASE_COLOR);
        boolean shield = stack.is(Items.SHIELD),
                painted = shield && (color != null || !patterns.layers().isEmpty());
        Sculpt sculpt = Sculpt.find(!shield ? TRIDENT : painted ? PAINTED_SHIELD : SHIELD);
        if (sculpt == null) {
            Minecraft.getInstance()
                    .getItemRenderer()
                    .getBlockEntityRenderer()
                    .renderByItem(stack, place, pose, buffers, light, overlay);
            return;
        }
        boolean flat = place == ItemDisplayContext.GUI;
        pose.pushPose();
        if (shield && place.firstPerson()) {
            pose.translate(0.0F, -LOWER, 0.0F);
        }
        if (painted) {
            pose.pushPose();
            if (flat) {
                pose.translate(0.5F, 0.5F, FRONT - BEFORE);
                pose.scale(0.5F, 0.5F, 0.5F);
            }
            pose.scale(1.0F, -1.0F, -1.0F);
            BannerRenderer.renderPatterns(
                    pose,
                    buffers,
                    light,
                    overlay,
                    board,
                    ModelBakery.SHIELD_BASE,
                    false,
                    Objects.requireNonNullElse(color, DyeColor.WHITE),
                    patterns,
                    stack.hasFoil());
            pose.popPose();
        }
        if (flat) {
            picture(pose.last(), buffers, painted ? FRAME_PICTURE : SHIELD_PICTURE, stack.hasFoil(), light, overlay);
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            pose.scale(PIXEL, PIXEL, PIXEL);
            sculpt.draw(pose, buffers, light, overlay, stack.hasFoil());
        }
        pose.popPose();
    }

    private static void picture(
            PoseStack.Pose pose,
            MultiBufferSource buffers,
            ResourceLocation name,
            boolean foil,
            int light,
            int overlay) {
        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(name);
        VertexConsumer out = ItemRenderer.getFoilBufferDirect(buffers, Sheets.cutoutBlockSheet(), true, foil);
        for (int corner = 0; corner < 4; corner++) {
            float x = corner / 2, y = (corner == 1 || corner == 2) ? 0.0F : 1.0F;
            out.addVertex(pose, x, y, FRONT)
                    .setColor(-1)
                    .setUv(sprite.getU(x), sprite.getV(1.0F - y))
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(pose, 0.0F, 0.0F, 1.0F);
        }
    }

    private static final class Thrown extends EntityRenderer<ThrownTrident> {
        private final ThrownTridentRenderer vanilla;

        Thrown(EntityRendererProvider.Context context) {
            super(context);
            vanilla = new ThrownTridentRenderer(context);
        }

        @Override
        public void render(
                ThrownTrident trident, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            Sculpt sculpt = Sculpt.find(TRIDENT);
            if (sculpt == null) {
                vanilla.render(trident, yaw, partial, pose, buffers, light);
                return;
            }
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial, trident.yRotO, trident.getYRot()) - 90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, trident.xRotO, trident.getXRot()) + 90.0F));
            pose.scale(PIXEL, -PIXEL, -PIXEL);
            sculpt.draw(pose, buffers, light, OverlayTexture.NO_OVERLAY, trident.isFoil());
            pose.popPose();
            super.render(trident, yaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(ThrownTrident trident) {
            return vanilla.getTextureLocation(trident);
        }
    }

    @EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
    static final class Registration {
        private static EquipmentRenderer renderer;

        private Registration() {}

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onExtensions(RegisterClientExtensionsEvent event) {
            renderer = new EquipmentRenderer();
            IClientItemExtensions drawn = new IClientItemExtensions() {
                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return renderer;
                }
            };
            for (Item item : new Item[] {Items.SHIELD, Items.TRIDENT}) {
                if (!event.isItemRegistered(item)) {
                    event.registerItem(drawn, item);
                }
            }
        }

        @SubscribeEvent
        public static void onListeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener(renderer);
        }

        @SubscribeEvent
        public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(EntityType.TRIDENT, Thrown::new);
        }
    }
}
