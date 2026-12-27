package com.pathkindled.combat;

import com.pathkindled.kit.Fx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

public final class Zones {
    @FunctionalInterface
    public interface Effect {
        void run(ServerLevel level, Player owner, Vec3 center);
    }

    private record Zone(
            String kind,
            Player owner,
            ServerLevel level,
            Vec3 center,
            long start,
            int ticks,
            int interval,
            Effect effect) {
        void act() {
            Fx.by(owner, () -> effect.run(level, owner, center));
        }
    }

    private static final List<Zone> ZONES = new ArrayList<>();

    private Zones() {}

    public static void open(String kind, Player owner, Vec3 center, int ticks, int interval, Effect effect) {
        if (owner.level() instanceof ServerLevel level) {
            close(kind, owner);
            Zone zone = new Zone(kind, owner, level, center, level.getGameTime(), ticks, interval, effect);
            ZONES.add(zone);
            zone.act();
        }
    }

    public static void close(String kind, Player owner) {
        ZONES.removeIf(zone -> zone.owner() == owner && zone.kind().equals(kind));
    }

    public static boolean isOpen(String kind, Player owner) {
        return ZONES.stream()
                .anyMatch(zone -> zone.owner() == owner && zone.kind().equals(kind));
    }

    private static boolean over(Zone zone, long now) {
        Player owner = zone.owner();
        return now - zone.start() >= zone.ticks()
                || !owner.isAlive()
                || owner.isRemoved()
                || owner.level() != zone.level()
                || owner instanceof ServerPlayer player && player.hasDisconnected();
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (ZONES.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        ZONES.removeIf(zone -> zone.level() == level && over(zone, now));
        for (Zone zone : List.copyOf(ZONES)) {
            if (zone.level() == level
                    && now > zone.start()
                    && (now - zone.start()) % zone.interval() == 0
                    && ZONES.contains(zone)) {
                zone.act();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ZONES.clear();
    }
}
