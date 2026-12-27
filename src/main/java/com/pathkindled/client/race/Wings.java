package com.pathkindled.client.race;

import com.pathkindled.Pathkindled;
import com.pathkindled.client.fx.Sculpt;
import com.pathkindled.race.Race;
import com.pathkindled.race.RaceState;
import com.pathkindled.race.Races;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Quaternionf;

// Angles count from the plane of the back, in radians. A hanging arm is free from 0.14 on for the upper wings and
// from 0.28 on for the lower ones. Swinging arms and legs leave the lower wings no room, so these fold while walking.
@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
final class Wings {
    static final float SIZE = 0.88F;
    private static final float UPPER_LEANS = Mth.DEG_TO_RAD * 24.0F, LOWER_LEANS = Mth.DEG_TO_RAD * 30.0F;
    private static final float OVER_ARMOR = 1.1F, BEAT = 1.35F, BREATH = 0.09F;
    private static final int JUMP = 12;

    private Wings() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        for (AbstractClientPlayer player : minecraft.level.players()) {
            if (!Races.is(player, Race.FAIRY)) {
                continue;
            }
            RaceState state = Races.state(player);
            boolean flies = !player.onGround()
                    && !player.isInWater()
                    && !player.isPassenger()
                    && !player.isSleeping()
                    && !player.onClimbable();
            state.aloft = flies ? state.aloft + 1 : 0;
            state.flutter += ((flies ? 1.0F : 0.0F) - state.flutter) * 0.4F;
            if (flies && (player.getAbilities().flying || state.aloft > JUMP)) {
                player.walkAnimation.setSpeed(player.walkAnimation.speed() * 0.2F);
            }
        }
    }

    static void hold(Sculpt.Pose stands, AbstractClientPlayer player, float pace, float age, boolean armored) {
        float flutter = Races.state(player).flutter;
        float run = player.isVisuallySwimming() ? 1.0F : Math.min(pace, 1.0F), fold = Math.min(run * 3.0F, 1.0F);
        float upper = Mth.lerp(run, 0.63F, 1.25F)
                + Mth.sin(age * BEAT) * 0.46F * flutter * (1.0F - 0.6F * run)
                + Mth.sin(age * BREATH) * 0.07F * (1.0F - flutter);
        float lower = Mth.lerp(fold, 0.64F, 1.5F)
                + Mth.sin(age * BEAT - 0.7F) * 0.34F * flutter * (1.0F - 0.8F * fold)
                + Mth.sin(age * BREATH - 0.6F) * 0.05F * (1.0F - flutter);
        float lift = player.isPassenger() ? 0.5F : 0.4F * run;
        if (player.isSleeping()) {
            upper = lower = lift = 0.0F;
        }
        turn(stands, "wingA", upper - UPPER_LEANS, 0.0F, armored);
        turn(stands, "wingB", lower - LOWER_LEANS, lift, armored);
    }

    private static void turn(Sculpt.Pose stands, String wing, float back, float lift, boolean armored) {
        for (int side = -1; side <= 1; side += 2) {
            String own = wing + (side < 0 ? "R" : "L");
            stands.turn(own, new Quaternionf().rotationY(side * back).rotateZ(-side * lift));
            if (armored) {
                stands.shift(own, 0.0F, 0.0F, OVER_ARMOR);
            }
        }
    }
}
