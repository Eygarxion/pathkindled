package com.pathkindled.item;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.Casts;
import com.pathkindled.combat.Controls;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.PathkindledAttributes;
import com.pathkindled.combat.Powers;
import com.pathkindled.combat.Targeting;
import com.pathkindled.item.Relic.Kind;
import com.pathkindled.kit.Echo;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitAttributes;
import com.pathkindled.kit.KitState;
import com.pathkindled.kit.Passive;
import com.pathkindled.kit.Passive.Trigger;
import com.pathkindled.kit.SetKit;
import com.pathkindled.skill.AbilitySlot;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class RelicPowers {
    public static final TagKey<Block> LIVING_GROUND = TagKey.create(Registries.BLOCK, Pathkindled.id("living_ground"));

    static final double BELL_REACH = 6.0,
            BELL_SLOW = 0.40,
            STAR_REACH = 2.5,
            STAR_POWER = 0.80,
            WOOD_HEALS = 0.015,
            WOOD_GUARDS = 0.08,
            SHROUD_LEAVES = 0.30,
            DECREE_REACH = 12.0,
            DECREE_POWER = 0.12;
    static final int BELL_SECONDS = 3,
            STAR_FALLS = 9,
            WOOD_EVERY = 40,
            SHROUD_REST = 600,
            SHROUD_SAFE = 2,
            RIFT_REST = 25,
            DECREE_SECONDS = 10;
    private static final String SAFE = "relic_shroud";

    private static final Map<Kind, Passive> PARTS = new EnumMap<>(Kind.class);
    private static final Map<Kind, List<String>> TOLD = new EnumMap<>(Kind.class);

    private RelicPowers() {}

    public static void register() {
        power(Kind.EMBERFORGED_BRACERS, Trigger.BASIC)
                .every(3)
                .then(Passive.Kind.BURN, 0.20, 4)
                .of(Flavor.FIRE);
        power(Kind.IRONMAWS_COLLAR, Trigger.KILL)
                .buff(KitAttributes.ATTACK_SPEED, 0.15, 5)
                .buff(KitAttributes.MOVEMENT_SPEED, 0.15, 5);
        power(Kind.WARLORDS_MANTLE, Trigger.HURT)
                .blow()
                .heavy(0.15)
                .cooldown(20)
                .then(Passive.Kind.LESS, 0.50);
        power(Kind.CRACKED_HAND_BELL, Trigger.CAST).cooldown(10).does((kit, moment) -> toll(moment));
        power(Kind.RING_OF_THE_DEVOURED, Trigger.KILL)
                .cooldown(1)
                .then(Passive.Kind.MEND, 0.05)
                .then(Passive.Kind.MANA, 8);
        power(Kind.THORNMOTHERS_BAND, Trigger.HURT)
                .blow()
                .then(Passive.Kind.REFLECT, 0.25)
                .then(Passive.Kind.POISON, 1)
                .of(Flavor.HUNT);
        power(Kind.PREDATORS_FANG, Trigger.ANY_HIT).targetBelow(0.40).then(Passive.Kind.DAMAGE, 0.15);
        power(Kind.PRISM_CORE, Trigger.CAST).then(Passive.Kind.EMPOWER, 0.20, 6).then(Passive.Kind.MANA, 6);
        power(Kind.CLOAK_OF_FALLING_STARS, Trigger.ANY_HIT)
                .critical()
                .cooldown(5)
                .does((kit, moment) -> star(moment));
        TOLD.put(Kind.CRACKED_HAND_BELL, List.of(number(BELL_REACH), percent(BELL_SLOW), number(BELL_SECONDS), "10"));
        TOLD.put(
                Kind.SHROUD_OF_THE_UNDYING,
                List.of(percent(SHROUD_LEAVES), number(SHROUD_SAFE), number(SHROUD_REST / 60)));
        TOLD.put(
                Kind.CROWN_OF_LIVING_WOOD,
                List.of(percent(WOOD_HEALS), number(WOOD_EVERY / 20.0), percent(WOOD_GUARDS)));
        TOLD.put(Kind.RIFTGLASS_RING, List.of(number(RIFT_REST)));
        TOLD.put(Kind.CLOAK_OF_FALLING_STARS, List.of(percent(STAR_POWER), "5"));
        TOLD.put(Kind.IMPERIAL_SIGNET, List.of(number(DECREE_REACH), percent(DECREE_POWER), number(DECREE_SECONDS)));
    }

    private static Passive power(Kind kind, Trigger trigger) {
        Passive passive = SetKit.passive(kind.id(), trigger);
        PARTS.put(kind, passive);
        return passive;
    }

    static Boolean wears(Player player, String id) {
        Kind kind = Kind.named(id);
        return kind == null ? null : Relic.isWorn(player, kind);
    }

    public static List<String> numbers(Kind kind) {
        return TOLD.containsKey(kind) ? TOLD.get(kind) : SetBonuses.numbers(PARTS.get(kind));
    }

    private static String number(double value) {
        return SetBonuses.number(value);
    }

    private static String percent(double share) {
        return number(share * 100.0) + "%";
    }

    static float strength(Player player) {
        return Math.max(Powers.attack(player), Powers.spell(player));
    }

    private static boolean ready(Player player, Kind kind, int seconds) {
        Map<ResourceLocation, Long> readyAt = player.getData(CharacterAttachments.WEAPON_COOLDOWNS);
        long now = player.level().getGameTime();
        if (now < readyAt.getOrDefault(key(kind), 0L)) {
            return false;
        }
        readyAt.put(key(kind), now + seconds * 20L);
        return true;
    }

    public static ResourceLocation key(Kind kind) {
        return Pathkindled.id("relic/" + kind.id());
    }

    private static void toll(Passive.Moment moment) {
        Player player = moment.player();
        Fx.BELL_TOLLS.on(moment.level(), player, BELL_REACH, 24, Kind.CRACKED_HAND_BELL.color);
        Targeting.enemiesAround(player, player.position(), BELL_REACH)
                .forEach(enemy -> Controls.slow(enemy, BELL_SLOW, BELL_SECONDS * 20));
    }

    private static void star(Passive.Moment moment) {
        LivingEntity target = moment.other();
        Vec3 at = target.position();
        Fx.STAR_FALL.at(moment.level(), at, moment.player().getYRot(), STAR_REACH, STAR_FALLS + 24, STAR_FALLS);
        Casts.schedule(moment.player(), STAR_FALLS, player -> {
            double power = strength(player) * STAR_POWER;
            Targeting.enemiesAround(player, at, STAR_REACH).forEach(enemy -> Echo.strike(player, enemy, power));
        });
    }

    public static void onCast(Player player, AbilitySlot slot) {
        if (slot != AbilitySlot.ULTIMATE
                || !(player.level() instanceof ServerLevel level)
                || !Relic.isWorn(player, Kind.IMPERIAL_SIGNET)) {
            return;
        }
        Fx.DECREE.on(level, player, DECREE_REACH, 36, Kind.IMPERIAL_SIGNET.color);
        for (Player friend : Healing.playersIn(level, player.position(), DECREE_REACH)) {
            KitState state = friend.getData(CharacterAttachments.KIT);
            int ticks = DECREE_SECONDS * 20;
            state.buff(friend, Pathkindled.id("decree/attack"), Attributes.ATTACK_DAMAGE, DECREE_POWER, ticks);
            state.buff(friend, Pathkindled.id("decree/spell"), PathkindledAttributes.SPELL_POWER, DECREE_POWER, ticks);
            state.buff(
                    friend, Pathkindled.id("decree/ranged"), PathkindledAttributes.RANGED_POWER, DECREE_POWER, ticks);
        }
    }

    private static boolean onLivingGround(Player player) {
        return player.onGround()
                && player.level().getBlockState(player.getOnPos()).is(LIVING_GROUND);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level() instanceof ServerLevel level
                && player.tickCount % WOOD_EVERY == 0
                && player.getHealth() < player.getMaxHealth()
                && onLivingGround(player)
                && Relic.isWorn(player, Kind.CROWN_OF_LIVING_WOOD)) {
            Healing.heal(player, (float) (player.getMaxHealth() * WOOD_HEALS));
            Fx.ROOTS_GIVE.on(level, player, 1.0, 24, Kind.CROWN_OF_LIVING_WOOD.color);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || !(player.level() instanceof ServerLevel level)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (player.getExistingData(CharacterAttachments.KIT)
                .filter(state -> state.active(SAFE, player.tickCount))
                .isPresent()) {
            event.setCanceled(true);
            return;
        }
        if (isBlow(event.getSource(), player)
                && player.invulnerableTime <= 10
                && Relic.isWorn(player, Kind.RIFTGLASS_RING)
                && ready(player, Kind.RIFTGLASS_RING, RIFT_REST)) {
            event.setCanceled(true);
            Fx.SLIPS_AWAY.on(level, player, 1.0, 20, Kind.RIFTGLASS_RING.color);
            return;
        }
        if (onLivingGround(player) && Relic.isWorn(player, Kind.CROWN_OF_LIVING_WOOD)) {
            event.setAmount((float) (event.getAmount() * (1.0 - WOOD_GUARDS)));
        }
    }

    private static boolean isBlow(DamageSource source, Player player) {
        return source.getEntity() instanceof LivingEntity attacker
                && attacker != player
                && source.getDirectEntity() != null;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || !(player.level() instanceof ServerLevel level)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (Relic.isWorn(player, Kind.SHROUD_OF_THE_UNDYING)
                && ready(player, Kind.SHROUD_OF_THE_UNDYING, SHROUD_REST)) {
            event.setCanceled(true);
            player.setHealth((float) (player.getMaxHealth() * SHROUD_LEAVES));
            player.clearFire();
            player.getData(CharacterAttachments.KIT).start(SAFE, player.tickCount, SHROUD_SAFE * 20);
            Fx.NOT_YET.on(level, player, 1.0, 44, Kind.SHROUD_OF_THE_UNDYING.color);
        }
    }
}
