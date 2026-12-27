package com.pathkindled.assassin;

import com.pathkindled.network.AbilityVisualPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

public final class AssassinEffects {
    private AssassinEffects() {}

    public static void visual(Player player, String kind, int ticks) {
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                    serverPlayer, new AbilityVisualPayload(kind, player.getId(), ticks));
        }
    }
}
