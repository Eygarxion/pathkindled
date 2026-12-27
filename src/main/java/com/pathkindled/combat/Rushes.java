package com.pathkindled.combat;

import com.pathkindled.network.RushPayload;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public final class Rushes {
    public static final double SPEED = 0.8;
    private static final int LATE = 6;

    @FunctionalInterface
    public interface Step {
        void run(Vec3 from, Vec3 to, int tick);
    }

    private Rushes() {}

    public static void run(Player player, Vec3 direction, double distance, Step step, Consumer<Vec3> end) {
        run(player, direction, distance, SPEED, step, end);
    }

    public static void run(Player player, Vec3 direction, double distance, double pace, Step step, Consumer<Vec3> end) {
        int ticks = Math.max(1, Mth.ceil(distance / pace - 1.0E-6));
        if (player instanceof ServerPlayer runner && !(runner instanceof FakePlayer)) {
            PacketDistributor.sendToPlayer(runner, new RushPayload(direction, distance / ticks, ticks));
        }
        follow(
                player,
                direction,
                distance,
                distance / ticks,
                ticks,
                player.position(),
                player.position(),
                0,
                0,
                step,
                end);
    }

    private static void follow(
            Player player,
            Vec3 direction,
            double distance,
            double speed,
            int ticks,
            Vec3 start,
            Vec3 last,
            int tick,
            int still,
            Step step,
            Consumer<Vec3> end) {
        Casts.schedule(player, 1, runner -> {
            boolean held = Controls.isRooted(player) || Controls.isStunned(player);
            if (!(player instanceof ServerPlayer) && !held) {
                player.move(
                        MoverType.SELF,
                        direction
                                .scale(Math.min(
                                        speed,
                                        distance
                                                - player.position()
                                                        .subtract(start)
                                                        .horizontalDistance()))
                                .add(0.0, -0.08, 0.0));
            }
            Vec3 now = player.position();
            double moved = now.subtract(last).horizontalDistance();
            if (moved > 1.0E-3) {
                step.run(last, now, tick);
            }
            int waits = moved < 0.05 ? still + 1 : 0;
            boolean stuck = waits > (tick < LATE ? LATE : 2);
            if (held || stuck || tick >= ticks + LATE || now.subtract(start).horizontalDistance() >= distance - 0.15) {
                if (held && player instanceof ServerPlayer runningPlayer && !(runningPlayer instanceof FakePlayer)) {
                    PacketDistributor.sendToPlayer(runningPlayer, new RushPayload(direction, 0.0, 0));
                }
                end.accept(now);
                return;
            }
            follow(player, direction, distance, speed, ticks, start, now, tick + 1, waits, step, end);
        });
    }
}
