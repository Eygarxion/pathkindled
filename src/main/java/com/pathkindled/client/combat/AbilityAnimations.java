package com.pathkindled.client.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.client.fx.FxSounds;
import com.pathkindled.client.motion.Motion;
import com.pathkindled.client.motion.MotionPlayer;
import com.pathkindled.client.weapon.WeaponMoments;
import dev.kosmx.playerAnim.api.IPlayable;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.bettercombat.logic.WeaponRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

public final class AbilityAnimations {
    // above Better Combat's layers, so an ability shows even in mid swing
    private static final int LAYER_PRIORITY = 3000;
    private static final ResourceLocation LAYER = Pathkindled.id("abilities");

    // Kept on the player object and not in a map by entity id, those are reused after death and dimension changes.
    private static final class Layer extends ModifierLayer<IAnimation> {}

    private AbilityAnimations() {}

    public static void play(int entityId, ResourceLocation animation) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(minecraft.level.getEntity(entityId) instanceof AbstractClientPlayer player)) {
            return;
        }
        if (animation.getPath().startsWith("stop_")) {
            MotionPlayer motion = playing(player);
            if (motion != null && motion.name.equals(animation.getPath().substring(5))) {
                motion.stop();
            }
            return;
        }
        if (animation.getPath().equals("stop")) {
            Layer running = known(player);
            if (running != null && running.getAnimation() instanceof MotionPlayer motion) {
                motion.stop();
            } else if (running != null) {
                running.setAnimation(null);
            }
            return;
        }
        IAnimation playing = motion(player, animation.getPath(), animation);
        if (playing == null) {
            playing = gesture(animation);
            if (playing == null) {
                return;
            }
        }
        layer(player).setAnimation(playing);
        FxSounds.motion(animation.getPath(), player);
        WeaponMoments.cast(player);
    }

    private static IAnimation gesture(ResourceLocation animation) {
        IPlayable playable = PlayerAnimationRegistry.getAnimation(animation);
        IAnimation playing = playable == null ? null : playable.playAnimation();
        if (playing instanceof KeyframeAnimationPlayer keyframes) {
            keyframes
                    .setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL)
                    .setFirstPersonConfiguration(new FirstPersonConfiguration(true, true, true, true));
        }
        return playing;
    }

    private static MotionPlayer motion(AbstractClientPlayer player, String name, ResourceLocation animation) {
        var attributes = WeaponRegistry.getAttributes(player.getMainHandItem());
        Motion two = attributes != null && attributes.isTwoHanded() ? Motion.of(name + "_two") : null,
                motion = two != null ? two : Motion.of(name);
        return motion == null ? null : new MotionPlayer(player, name, motion, playing(player), gesture(animation));
    }

    public static void during(AbstractClientPlayer player, MotionPlayer pose, Runnable draw) {
        Layer layer = layer(player);
        IAnimation own = layer.getAnimation();
        layer.setAnimation(pose);
        try {
            draw.run();
        } finally {
            layer.setAnimation(own);
        }
    }

    private static Layer known(AbstractClientPlayer player) {
        return PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER) instanceof Layer layer ? layer : null;
    }

    private static Layer layer(AbstractClientPlayer player) {
        Layer layer = known(player);
        if (layer == null) {
            layer = new Layer();
            PlayerAnimationAccess.getPlayerAnimLayer(player).addAnimLayer(LAYER_PRIORITY, layer);
            PlayerAnimationAccess.getPlayerAssociatedData(player).set(LAYER, layer);
        }
        return layer;
    }

    public static MotionPlayer playing(AbstractClientPlayer player) {
        Layer layer = known(player);
        return layer != null && layer.getAnimation() instanceof MotionPlayer motion && motion.isActive()
                ? motion
                : null;
    }
}
