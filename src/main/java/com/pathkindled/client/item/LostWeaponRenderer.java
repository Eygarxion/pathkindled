package com.pathkindled.client.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pathkindled.Pathkindled;
import com.pathkindled.combat.PathkindledEntities;
import com.pathkindled.ultimate.LostWeapon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class LostWeaponRenderer extends EntityRenderer<LostWeapon> {
    private final ItemRenderer items;

    private LostWeaponRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
        shadowRadius = 0.2F;
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(PathkindledEntities.LOST_WEAPON.get(), LostWeaponRenderer::new);
    }

    @Override
    public void render(
            LostWeapon entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partial;
        pose.pushPose();
        pose.translate(0.0F, 0.35F + 0.08F * Mth.sin(age * 0.1F), 0.0F);
        pose.mulPose(Axis.YP.rotation(age * 0.05F));
        pose.scale(1.5F, 1.5F, 1.5F);
        items.renderStatic(
                entity.weapon(),
                ItemDisplayContext.GROUND,
                light,
                OverlayTexture.NO_OVERLAY,
                pose,
                buffers,
                entity.level(),
                entity.getId());
        pose.popPose();
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(LostWeapon entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
