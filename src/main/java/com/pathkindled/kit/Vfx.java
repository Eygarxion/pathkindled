package com.pathkindled.kit;

import com.pathkindled.Pathkindled;
import com.pathkindled.network.PlayAnimationPayload;
import com.pathkindled.network.VfxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public final class Vfx {
    public enum Shape {
        RING,
        ARC,
        CIRCLE,
        BURST,
        DOME,
        SPIKES,
        BEAM,
        AURA,
        GATHER,
        TRAIL,
        PUFF
    }

    private static final double SEEN_FROM = 48.0;

    private Vfx() {}

    public static void play(ServerLevel level, Shape shape, Flavor flavor, Vec3 at, float yaw, double size, int ticks) {
        send(level, new VfxPayload(shape, flavor, at, at, yaw, (float) size, ticks, -1));
    }

    public static void line(
            ServerLevel level, Shape shape, Flavor flavor, Vec3 from, Vec3 to, double width, int ticks) {
        send(level, new VfxPayload(shape, flavor, from, to, 0.0F, (float) width, ticks, -1));
    }

    public static void on(ServerLevel level, Shape shape, Flavor flavor, Entity entity, double size, int ticks) {
        send(
                level,
                new VfxPayload(
                        shape,
                        flavor,
                        entity.position(),
                        entity.position(),
                        entity.getYRot(),
                        (float) size,
                        ticks,
                        entity.getId()));
    }

    public static void puff(ServerLevel level, Entity entity, Flavor flavor, int count) {
        send(
                level,
                new VfxPayload(
                        Shape.PUFF,
                        flavor,
                        entity.position().add(0.0, entity.getBbHeight() * 0.55, 0.0),
                        entity.position(),
                        0.0F,
                        entity.getBbWidth(),
                        count,
                        -1));
    }

    private static void send(ServerLevel level, VfxPayload payload) {
        PacketDistributor.sendToPlayersNear(
                level, null, payload.at().x, payload.at().y, payload.at().z, SEEN_FROM, payload);
    }

    public static void animate(Player player, String animation) {
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                    serverPlayer, new PlayAnimationPayload(player.getId(), Pathkindled.id(animation)));
        }
    }

    public static void sound(Entity at, SoundEvent sound, double volume, double pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, (float) volume, (float)
                pitch);
    }
}
