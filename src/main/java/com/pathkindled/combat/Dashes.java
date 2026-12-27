package com.pathkindled.combat;

import com.pathkindled.character.CharacterAttachments;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Dashes {
    private static final double HARMLESS_FALL = 3.0;

    private Dashes() {}

    public static Vec3 start(Player player) {
        return !player.isPassenger() || isFree(player, player.position())
                ? player.position()
                : player.getVehicle().getDismountLocationForPassenger(player);
    }

    public static boolean leaveSaddle(Player player) {
        Entity mount = player.getVehicle();
        if (mount == null) {
            return false;
        }
        Vec3 start = start(player);
        player.getData(CharacterAttachments.KIT).leaves(mount, player.tickCount);
        player.stopRiding();
        player.teleportTo(start.x, start.y, start.z);
        hold(player);
        player.fallDistance = 0.0F;
        return true;
    }

    private static final int LETS_GO = 2;

    public static void leap(Player player, Vec3 speed) {
        onFoot(player, jumper -> {
            jumper.setDeltaMovement(speed);
            jumper.hurtMarked = true;
        });
    }

    public static void onFoot(Player player, Consumer<Player> move) {
        if (leaveSaddle(player)) {
            Casts.schedule(player, LETS_GO, move);
        } else {
            move.accept(player);
        }
    }

    public static Vec3 dash(Player player, Vec3 direction, double distance) {
        leaveSaddle(player);
        Vec3 from = player.position(), best = from;
        for (double step = 0.25; step <= distance + 1.0E-6; step += 0.25) {
            Vec3 next = from.add(direction.scale(step));
            Vec3 place = isFree(player, next)
                    ? next
                    : isFree(player, next.add(0.0, 1.0, 0.0)) ? next.add(0.0, 1.0, 0.0) : null;
            if (place == null) {
                break;
            }
            best = place;
        }
        if (best != from) {
            player.teleportTo(best.x, best.y, best.z);
            hold(player);
            player.fallDistance = 0.0F;
        }
        return best;
    }

    // The game drops position changes made during the player's own tick until the client has confirmed them.
    public static void hold(Player player) {
        if (player instanceof ServerPlayer there && there.connection != null) {
            there.connection.resetPosition();
        }
    }

    public static double toEnemy(Player player, Vec3 direction, double distance) {
        Vec3 from = player.position().add(0.0, 0.9, 0.0);
        double free = distance;
        for (var enemy : Targeting.enemiesAround(player, player.position(), distance + 2.0)) {
            var touched =
                    enemy.getBoundingBox().inflate(0.4, 0.8, 0.4).clip(from, from.add(direction.scale(distance + 1.4)));
            if (touched.isPresent()
                    || enemy.getBoundingBox().inflate(0.4, 0.8, 0.4).contains(from)) {
                free = Math.min(
                        free,
                        touched.map(at -> Math.max(0.0, at.distanceTo(from) - 0.9))
                                .orElse(0.0));
            }
        }
        return free;
    }

    // Built from the position itself, moving the current box adds rounding error far from the origin.
    private static AABB body(Player player, Vec3 position) {
        return player.getDimensions(player.getPose()).makeBoundingBox(position).deflate(1.0E-7);
    }

    public static boolean isFree(Player player, Vec3 position) {
        AABB body = body(player, position);
        return player.level().getWorldBorder().isWithinBounds(body)
                && player.level().noCollision(player, body)
                && position.y > player.level().getMinBuildHeight();
    }

    // Beside the target when a fall or lava waits behind it. A target with nothing around it is followed all the same.
    public static Optional<Vec3> placeBehind(Player player, LivingEntity target) {
        Vec3 back = Vec3.directionFromRotation(0.0F, target.getYRot()).scale(-1.0);
        Vec3 side = new Vec3(-back.z, 0.0, back.x);
        double reach = target.getBbWidth() / 2.0 + 1.0;
        Vec3 unsafe = null;
        for (double[] offset :
                new double[][] {{1.0, 0.0}, {0.7, 0.0}, {0.8, 0.6}, {0.8, -0.6}, {0.3, 1.0}, {0.3, -1.0}}) {
            Vec3 base = target.position().add(back.scale(reach * offset[0])).add(side.scale(reach * offset[1]));
            for (double lift : new double[] {0.0, 0.5, 1.0}) {
                Vec3 place = base.add(0.0, lift, 0.0);
                if (!isFree(player, place)
                        || !Targeting.isVisible(
                                player, target.getEyePosition(), place.add(0.0, player.getEyeHeight(), 0.0))) {
                    continue;
                }
                if (landsSafely(player, place)) {
                    return Optional.of(place);
                }
                unsafe = unsafe == null ? place : unsafe;
            }
        }
        return Optional.ofNullable(unsafe);
    }

    private static boolean landsSafely(Player player, Vec3 place) {
        AABB fall = body(player, place).expandTowards(0.0, -HARMLESS_FALL, 0.0);
        return !player.level().noCollision(player, fall)
                && BlockPos.betweenClosedStream(fall)
                        .noneMatch(pos -> player.level().getFluidState(pos).is(FluidTags.LAVA));
    }
}
