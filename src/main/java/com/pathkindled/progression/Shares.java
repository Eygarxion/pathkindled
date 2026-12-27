package com.pathkindled.progression;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterData;
import com.pathkindled.config.Balance;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

public final class Shares {
    public static final int LASTS = 400;
    public static final double REACH = 48.0;
    public static final float LEAST = 0.05F;

    private static final class Deed {
        float damage;
        long when;
    }

    private static final Map<LivingEntity, Map<UUID, Deed>> DEEDS = new WeakHashMap<>();
    private static final Map<UUID, Map<UUID, Long>> HELPED = new HashMap<>();
    private static final Map<UUID, Long> ACTIVE = new HashMap<>();
    private static BiPredicate<ServerPlayer, ServerPlayer> party =
            (one, other) -> one.getTeam() != null && one.isAlliedTo(other);

    private Shares() {}

    public static void know(BiPredicate<ServerPlayer, ServerPlayer> parties) {
        party = party.or(parties);
    }

    static void helped(ServerPlayer supporter, LivingEntity receiver) {
        long now = supporter.serverLevel().getGameTime();
        HELPED.computeIfAbsent(supporter.getUUID(), key -> new HashMap<>()).put(receiver.getUUID(), now);
        if (active(receiver.getUUID(), now)) {
            ACTIVE.put(supporter.getUUID(), now);
        }
    }

    private static boolean active(UUID player, long now) {
        Long when = ACTIVE.get(player);
        return when != null && now - when <= LASTS;
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) {
            return;
        }
        if (event.getSource().getEntity() instanceof ServerPlayer player && Progression.isHostile(victim)) {
            note(player, victim, Math.min(event.getNewDamage(), victim.getMaxHealth()));
        } else if (victim instanceof ServerPlayer player
                && event.getSource().getEntity() instanceof LivingEntity attacker
                && Progression.isHostile(attacker)) {
            note(player, attacker, attacker.getMaxHealth());
        }
    }

    private static void note(ServerPlayer player, LivingEntity creature, float damage) {
        long now = player.serverLevel().getGameTime();
        Deed deed = DEEDS.computeIfAbsent(creature, key -> new HashMap<>())
                .computeIfAbsent(player.getUUID(), key -> new Deed());
        if (now - deed.when > LASTS) {
            deed.damage = 0.0F;
        }
        deed.damage += damage;
        deed.when = now;
        ACTIVE.put(player.getUUID(), now);
    }

    // Whoever had a part in this kill, the killer first.
    public static List<ServerPlayer> participants(ServerPlayer killer, LivingEntity victim) {
        List<ServerPlayer> sharers = new ArrayList<>();
        sharers.add(killer);
        if (!(victim.level() instanceof ServerLevel level)) {
            return sharers;
        }
        long now = level.getGameTime();
        List<ServerPlayer> others = level.players().stream()
                .filter(player -> player != killer
                        && player.isAlive()
                        && !player.isSpectator()
                        && player.distanceToSqr(victim) <= REACH * REACH)
                .toList();
        Map<UUID, Deed> deeds = DEEDS.getOrDefault(victim, Map.of());
        for (ServerPlayer player : others) {
            Deed deed = deeds.get(player.getUUID());
            if (deed != null && now - deed.when <= LASTS && deed.damage >= victim.getMaxHealth() * LEAST) {
                sharers.add(player);
            }
        }
        List<ServerPlayer> fighters = List.copyOf(sharers);
        for (ServerPlayer player : others) {
            if (!sharers.contains(player)
                    && (fighters.stream().anyMatch(fighter -> helps(player, fighter, now))
                            || active(player.getUUID(), now) && party.test(killer, player))) {
                sharers.add(player);
            }
        }
        return sharers;
    }

    // Those of them who can still learn from it. Nobody learns in the place of a killer who was alone.
    public static List<ServerPlayer> of(ServerPlayer killer, LivingEntity victim) {
        List<ServerPlayer> learners =
                participants(killer, victim).stream().filter(Shares::grows).toList();
        return learners.isEmpty() ? List.of(killer) : learners;
    }

    private static boolean helps(ServerPlayer supporter, ServerPlayer fighter, long now) {
        Long when = HELPED.getOrDefault(supporter.getUUID(), Map.of()).get(fighter.getUUID());
        return when != null && now - when <= LASTS;
    }

    private static boolean grows(ServerPlayer player) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        return !data.protectedRecord() && data.characterClass().isPresent() && data.level() < Leveling.MAX_LEVEL;
    }

    public static double each(int sharers) {
        return (1.0 + Balance.sharedXpBonus * (sharers - 1)) / sharers;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HELPED.remove(event.getEntity().getUUID());
        ACTIVE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        DEEDS.clear();
        HELPED.clear();
        ACTIVE.clear();
    }
}
