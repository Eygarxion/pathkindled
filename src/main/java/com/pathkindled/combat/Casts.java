package com.pathkindled.combat;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.kit.Fx;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class Casts {
    public static final int WINDUP_TICKS = 5;

    public record Pending(int releaseTick, ResourceKey<Level> dimension, Consumer<Player> release) {}

    private Casts() {}

    public static void schedule(Player player, int delayTicks, Consumer<Player> release) {
        player.getData(CharacterAttachments.PENDING_CASTS)
                .add(new Pending(player.tickCount + delayTicks, player.level().dimension(), release));
    }

    public static int pending(Player player) {
        return player.getExistingData(CharacterAttachments.PENDING_CASTS)
                .map(List::size)
                .orElse(0);
    }

    public static void tick(Player player) {
        List<Pending> waiting =
                player.getExistingData(CharacterAttachments.PENDING_CASTS).orElse(null);
        if (waiting == null || waiting.isEmpty()) {
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            waiting.clear();
            return;
        }
        List<Pending> due = new ArrayList<>();
        waiting.removeIf(cast -> {
            if (cast.dimension() != player.level().dimension()) {
                return true;
            }
            if (cast.releaseTick() <= player.tickCount) {
                due.add(cast);
                return true;
            }
            return false;
        });
        // removed first, so a cast can never be released twice
        Fx.by(player, () -> due.forEach(cast -> cast.release().accept(player)));
    }

    public static void cancel(Player player) {
        player.getExistingData(CharacterAttachments.PENDING_CASTS).ifPresent(List::clear);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide()) {
            tick(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player) {
            cancel(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        cancel(event.getEntity());
    }
}
