package com.pathkindled.client.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.network.RushPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class RushRunner {
    private static RushPayload run;
    private static int left;
    private static int through;
    private static final int PAST = 5;

    private RushRunner() {}

    public static void receive(RushPayload payload) {
        run = payload;
        left = payload.ticks();
        through = payload.ticks() + PAST;
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (through > 0
                && event.getEntity() != minecraft.player
                && minecraft.options.getCameraType().isFirstPerson()
                && event.getEntity()
                        .getBoundingBox()
                        .inflate(0.25)
                        .contains(minecraft.gameRenderer.getMainCamera().getPosition())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        through = Math.max(0, through - 1);
        if (run == null || player == null || Minecraft.getInstance().isPaused()) {
            run = player == null ? null : run;
            return;
        }
        boolean wall = left < run.ticks() && player.horizontalCollision && !player.minorHorizontalCollision;
        if (left-- > 0 && !wall && player.isAlive() && !player.isPassenger()) {
            Vec3 way = run.direction().scale(run.speed());
            player.setDeltaMovement(way.x, player.getDeltaMovement().y, way.z);
            player.setSprinting(true);
        } else {
            player.setDeltaMovement(player.getDeltaMovement().multiply(0.25, 1.0, 0.25));
            run = null;
        }
    }
}
