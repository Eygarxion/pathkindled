package com.pathkindled.client.fx;

import com.pathkindled.Pathkindled;
import com.pathkindled.client.Graphics;
import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.combat.EffectDrawing;
import com.pathkindled.client.motion.Motion;
import com.pathkindled.client.motion.MotionPlayer;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.combat.WeaponFamily;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class Trails {
    private static final EffectDrawing DRAWING = new EffectDrawing("Weapon trails");
    private static final float STAYS = 4.0F, STAYS_SHORT = 1.8F, FADES = 3.0F;
    private static final int PER_TICK = 5;
    private static final Map<WeaponFamily, Float> REACH = new EnumMap<>(Map.ofEntries(
            Map.entry(WeaponFamily.DAGGER, 16.0F),
            Map.entry(WeaponFamily.KATANA, 27.0F),
            Map.entry(WeaponFamily.ARMING_SWORD, 25.0F),
            Map.entry(WeaponFamily.BATTLE_AXE, 15.0F),
            Map.entry(WeaponFamily.GAUNTLET, 7.0F),
            Map.entry(WeaponFamily.GREATSWORD, 32.0F),
            Map.entry(WeaponFamily.GREAT_AXE, 19.0F),
            Map.entry(WeaponFamily.WAR_HAMMER, 15.0F),
            Map.entry(WeaponFamily.SPEAR, 27.0F),
            Map.entry(WeaponFamily.SCYTHE, 18.0F),
            Map.entry(WeaponFamily.SHORT_BOW, 15.0F),
            Map.entry(WeaponFamily.LONG_BOW, 22.0F),
            Map.entry(WeaponFamily.REPEATING_CROSSBOW, 9.0F),
            Map.entry(WeaponFamily.HEAVY_CROSSBOW, 9.0F),
            Map.entry(WeaponFamily.SPELL_STAFF, 21.0F),
            Map.entry(WeaponFamily.SPELL_BOOK, 9.0F),
            Map.entry(WeaponFamily.MAGIC_SKULL, 21.0F),
            Map.entry(WeaponFamily.HOLY_STAFF, 24.0F),
            Map.entry(WeaponFamily.SHIELD, 12.0F)));

    private Trails() {}

    public static float reach(ItemStack held) {
        return held.isEmpty()
                ? 9.0F
                : held.getItem() instanceof PathkindledWeapon weapon
                        ? REACH.getOrDefault(weapon.family(), 18.0F)
                        : 18.0F;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        Graphics.Values set = Graphics.now();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES
                || minecraft.level == null
                || set.trails() == Graphics.Trails.OFF) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        for (AbstractClientPlayer player : minecraft.level.players()) {
            MotionPlayer motion = AbilityAnimations.playing(player);
            if (motion == null
                    || motion.motion.trails.isEmpty()
                    || player.isInvisible()
                    || player.distanceToSqr(camera) > set.distance() * set.distance()
                    || player != minecraft.player && set.others() == Graphics.Share.ESSENTIAL) {
                continue;
            }
            Vec3 at = player.getPosition(partial);
            DRAWING.draw(event.getPoseStack(), at, (pose, buffers) -> {
                pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
                Brush brush = new Brush(
                        pose,
                        buffers,
                        at,
                        camera,
                        new Terrain(minecraft.level, at.y),
                        0.0F,
                        motion.time(partial),
                        1,
                        0,
                        1.0F);
                motion.motion.trails.forEach(trail -> draw(
                        brush,
                        motion,
                        trail,
                        at,
                        partial,
                        reach(player.getItemInHand(
                                trail.right() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND)),
                        brush.age));
            });
        }
    }

    static void draw(
            Brush brush, MotionPlayer motion, Motion.Trail trail, Vec3 at, float partial, float reach, float now) {
        float stays = Graphics.now().trails() == Graphics.Trails.SHORT ? STAYS_SHORT : STAYS;
        float head = Math.min(now, trail.end()),
                tail = Math.max(trail.start(), now - stays),
                left = Mth.clamp(1.0F - (now - trail.end()) / FADES, 0.0F, 1.0F);
        if (head - tail < 0.05F || left <= 0.0F) {
            return;
        }
        int parts = Mth.clamp(Mth.ceil((head - tail) * PER_TICK), 3, 40);
        Vec3[] inner = new Vec3[parts + 1], outer = new Vec3[parts + 1];
        float[] alphas = new float[parts + 1];
        for (int i = 0; i <= parts; i++) {
            float share = i / (float) parts, tick = Mth.lerp(share, tail, head);
            inner[i] = motion.alongWeapon(trail.right(), tick, reach * trail.from(), partial)
                    .subtract(at);
            outer[i] = motion.alongWeapon(trail.right(), tick, reach * trail.to(), partial)
                    .subtract(at);
            alphas[i] = Mth.clamp(1.0F - (now - tick) / stays, 0.0F, 1.0F) * left;
        }
        brush.band(trail.look(), inner, outer, alphas, 0xFFFFFF, 1.0F, 0.0F);
    }
}
