package com.pathkindled.client.motion;

import com.pathkindled.Pathkindled;
import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.fx.Ghosts;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class OwnFigure {
    private static float[] kept;

    private OwnFigure() {}

    static float turned(AbstractClientPlayer player, float angle, float share, float partial) {
        return share <= 0.0F ? angle : Mth.rotLerp(share, angle, player.getViewYRot(partial));
    }

    private static float follows(LocalPlayer player, float partial) {
        if (FirstPersonMode.isFirstPersonPass()) {
            return 1.0F;
        }
        MotionPlayer motion = AbilityAnimations.playing(player);
        return motion == null ? 0.0F : motion.follows(partial);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBefore(RenderPlayerEvent.Pre event) {
        Player drawn = event.getEntity();
        Minecraft minecraft = Minecraft.getInstance();
        if (!(drawn instanceof LocalPlayer player)
                || player != minecraft.player
                || minecraft.getCameraEntity() != player
                || Ghosts.drawing()
                || kept != null) {
            return;
        }
        float partial = event.getPartialTick(), share = follows(player, partial);
        if (share <= 0.0F) {
            return;
        }
        kept = new float[] {player.yBodyRot, player.yBodyRotO, player.yHeadRot, player.yHeadRotO};
        player.yHeadRot = player.yHeadRotO = turned(player, Mth.rotLerp(partial, kept[3], kept[2]), share, partial);
        // the body of a rider follows the mount and is worked out from the head
        player.yBodyRot = player.yBodyRotO = turned(player, Mth.rotLerp(partial, kept[1], kept[0]), share, partial);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAfter(RenderPlayerEvent.Post event) {
        if (kept != null && event.getEntity() == Minecraft.getInstance().player && !Ghosts.drawing()) {
            LocalPlayer player = Minecraft.getInstance().player;
            player.yBodyRot = kept[0];
            player.yBodyRotO = kept[1];
            player.yHeadRot = kept[2];
            player.yHeadRotO = kept[3];
            kept = null;
        }
    }
}
