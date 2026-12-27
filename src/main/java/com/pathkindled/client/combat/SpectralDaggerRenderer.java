package com.pathkindled.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.fx.Missiles;
import com.pathkindled.combat.PathkindledEntities;
import com.pathkindled.combat.SpectralDagger;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class SpectralDaggerRenderer extends EntityRenderer<SpectralDagger> {
    private static final EffectDrawing DRAWING = new EffectDrawing("Thrown blades");

    private SpectralDaggerRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(PathkindledEntities.SPECTRAL_DAGGER.get(), SpectralDaggerRenderer::new);
        }
    }

    @Override
    public void render(
            SpectralDagger entity,
            float entityYaw,
            float partial,
            PoseStack shared,
            MultiBufferSource buffers,
            int light) {
        if (EffectDrawing.onScreen()) {
            DRAWING.draw(shared, entity.getPosition(partial), (pose, own) -> Missiles.draw(entity, pose, own, partial));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SpectralDagger entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
