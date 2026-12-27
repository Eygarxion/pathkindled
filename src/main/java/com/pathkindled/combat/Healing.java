package com.pathkindled.combat;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.kit.KitEvents;
import com.pathkindled.race.RaceTraits;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

public final class Healing {
    private Healing() {}

    public static boolean canReceive(Entity target) {
        return target instanceof Player player && player.isAlive() && !player.isSpectator();
    }

    public static float heal(Entity target, float amount) {
        if (!(amount > 0.0F) || !canReceive(target) || target.level().isClientSide()) {
            return 0.0F;
        }
        Player player = (Player) target;
        float before = player.getHealth();
        player.heal((float) (amount * RaceTraits.healed(player)));
        return player.getHealth() - before;
    }

    public static float heal(Player healer, Entity target, double share) {
        float gained = heal(target, (float) (Powers.healing(healer) * share));
        if (gained > 0.0F) {
            KitEvents.onHealed(healer, (Player) target, gained);
        }
        return gained;
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            event.setAmount(event.getAmount() * (1.0F - Afflictions.wound(event.getEntity())));
        }
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            double blessing = player.getExistingData(CharacterAttachments.KIT)
                    .map(state -> state.blessing(player.tickCount))
                    .orElse(0.0);
            if (blessing > 0.0) {
                event.setAmount((float) (event.getAmount() * (1.0 + blessing)));
            }
        }
    }

    public static List<Player> playersIn(ServerLevel level, Vec3 center, double radius) {
        return level.getEntitiesOfClass(
                Player.class,
                AABB.ofSize(center, radius * 2.0, radius * 2.0, radius * 2.0),
                player -> canReceive(player) && player.getBoundingBox().distanceToSqr(center) <= radius * radius);
    }
}
