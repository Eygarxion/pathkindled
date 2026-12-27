package com.pathkindled.race;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.Controls;
import com.pathkindled.combat.Dashes;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.PathkindledAttributes;
import com.pathkindled.combat.Powers;
import com.pathkindled.combat.Targeting;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitBolt;
import com.pathkindled.network.AbilityVisualPayload;
import com.pathkindled.network.WeaponCooldownPayload;
import com.pathkindled.progression.Support;
import com.pathkindled.skill.Abilities;
import com.pathkindled.skill.AbilitySlot;
import com.pathkindled.start.Deed;
import com.pathkindled.start.Deeds;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class RacePowers {
    public enum Power {
        SHADOW_VEIL(Race.DARK_ELF, 600),
        SCAMPER(Race.GOBLIN, 240),
        MANA_SPARK(Race.GNOME, 900),
        EARTHSHAKE(Race.HALF_GIANT, 360),
        ROCK_THROW(Race.TROLL, 280),
        DEMONS_WRATH(Race.DEMON, 1200),
        FAIRY_DUST(Race.FAIRY, 800);

        public final Race race;
        public final int rest;

        Power(Race race, int rest) {
            this.race = race;
            this.rest = rest;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public ResourceLocation key() {
            return Pathkindled.id("race/" + id());
        }

        public Component displayName() {
            return Component.translatable("power.pathkindled." + id());
        }
    }

    public enum Result {
        ACTIVATED,
        NO_POWER,
        RESTING,
        FAILED
    }

    public static final int VEIL_TICKS = 80, SCAMPER_TICKS = 50, WRATH_TICKS = 240, GLIDE_TICKS = 160;
    public static final double SCAMPER_BLOCKS = 6.0,
            SCAMPER_SPEED = 0.25,
            SCAMPER_LOSES = 24.0,
            SHAKE_REACH = 5.0,
            SHAKE_DAMAGE = 0.7,
            ROCK_REACH = 2.4,
            ROCK_DAMAGE = 1.6,
            DUST_REACH = 6.0,
            DUST_HEALS = 0.9;
    private static final float ROCK_LEAST = 8.0F, DUST_LEAST = 4.0F;
    private static final ResourceLocation SPEED = Pathkindled.id("race/scamper"), WRATH = Pathkindled.id("race/wrath");

    private RacePowers() {}

    public static Optional<Power> of(Player player) {
        return Races.of(player).flatMap(RacePowers::of);
    }

    public static Optional<Power> of(Race race) {
        return Stream.of(Power.values()).filter(power -> power.race == race).findFirst();
    }

    public static Result activate(Player player) {
        Optional<Power> own = of(player);
        if (own.isEmpty()) {
            return Result.NO_POWER;
        }
        if (!player.isAlive()
                || player.isSpectator()
                || Controls.isStunned(player)
                || !(player.level() instanceof ServerLevel level)) {
            return Result.FAILED;
        }
        Power power = own.get();
        Map<ResourceLocation, Long> readyAt = player.getData(CharacterAttachments.WEAPON_COOLDOWNS);
        long now = level.getGameTime();
        if (now < readyAt.getOrDefault(power.key(), 0L)) {
            return Result.RESTING;
        }
        if (!Fx.by(player, () -> perform(player, level, power))) {
            return Result.FAILED;
        }
        int rest = Powers.cooldown(player, power.rest);
        readyAt.put(power.key(), now + rest);
        show(player, power, rest, rest);
        Deeds.done(player, Deed.RACE_POWER_USED);
        return Result.ACTIVATED;
    }

    private static boolean perform(Player player, ServerLevel level, Power power) {
        RaceState state = Races.state(player);
        double size = Races.scale(player);
        switch (power) {
            case SHADOW_VEIL -> {
                Fx.SHADOW_VEIL.at(level, player.position(), player.getYRot(), size, 34);
                state.veil = player.tickCount + VEIL_TICKS;
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, VEIL_TICKS, 0, false, false, true));
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                        player, new AbilityVisualPayload(AbilityVisualPayload.HIDE, player.getId(), VEIL_TICKS));
                Fx.HIDDEN.on(level, player, size, VEIL_TICKS);
                loses(player, level, 32.0);
            }
            case SCAMPER -> {
                Vec3 from = player.position(), way = Vec3.directionFromRotation(0.0F, player.getYRot());
                Vec3 to = Dashes.dash(player, way, SCAMPER_BLOCKS);
                Fx.SCAMPER.line(level, from, to, size, 24);
                player.getData(CharacterAttachments.KIT)
                        .buff(player, SPEED, Attributes.MOVEMENT_SPEED, SCAMPER_SPEED, SCAMPER_TICKS);
                loses(player, level, SCAMPER_LOSES);
            }
            case MANA_SPARK -> {
                AbilitySlot longest = null;
                long now = level.getGameTime(), most = 20L;
                for (AbilitySlot slot : AbilitySlot.values()) {
                    long left = Abilities.readyAt(player, slot) - now;
                    if (left > most) {
                        most = left;
                        longest = slot;
                    }
                }
                if (longest == null) {
                    RaceTraits.tell(player, "message.pathkindled.nothing_rests");
                    return false;
                }
                Abilities.reduceCooldown(player, longest, (int) (most / 2L));
                Fx.MANA_SPARK.on(level, player, size, 30);
            }
            case EARTHSHAKE -> {
                Fx.EARTHSHAKE.at(level, player.position(), player.getYRot(), SHAKE_REACH, 46);
                for (LivingEntity enemy : Targeting.enemiesAround(player, player.position(), SHAKE_REACH)) {
                    if (Math.abs(enemy.getY() - player.getY()) > 3.0) {
                        continue;
                    }
                    Afflictions.hurt(enemy, Flavor.EARTH.source(level, player, null), (float)
                            (Powers.attack(player) * SHAKE_DAMAGE));
                    Vec3 away = enemy.position().subtract(player.position());
                    enemy.knockback(1.35, -away.x, -away.z);
                    enemy.hurtMarked = true;
                    Controls.slow(enemy, 0.35, 50);
                }
            }
            case ROCK_THROW -> {
                float damage = Math.max(ROCK_LEAST, (float) (Powers.attack(player) * ROCK_DAMAGE));
                player.swing(InteractionHand.MAIN_HAND, true);
                Fx.ROCK_TORN.at(level, player.position(), player.getYRot(), size, 26);
                new KitBolt(player, KitBolt.Look.ROCK, Flavor.EARTH)
                        .size(1.0)
                        .gravity(0.045)
                        .life(70)
                        .onEnd((rock, where) -> {
                            if (rock.level() instanceof ServerLevel there) {
                                Fx.ROCK_BREAKS.at(there, where, rock.getYRot(), ROCK_REACH, 44);
                                for (LivingEntity enemy : Targeting.enemiesAround(player, where, ROCK_REACH)) {
                                    Afflictions.hurt(enemy, Flavor.EARTH.source(there, player, null), damage);
                                    Controls.slow(enemy, 0.3, 40);
                                }
                            }
                        })
                        .shoot(player, 1.35, 0.0);
            }
            case DEMONS_WRATH -> {
                state.wrath = player.tickCount + WRATH_TICKS;
                player.getData(CharacterAttachments.KIT)
                        .buff(player, WRATH, PathkindledAttributes.SPELL_POWER, RaceTraits.WRATH_SPELL, WRATH_TICKS);
                Fx.WRATH_WAKES.on(level, player, size, 40);
                Fx.DEMONS_WRATH.on(level, player, size, WRATH_TICKS);
            }
            case FAIRY_DUST -> {
                Fx.FAIRY_DUST.at(level, player.position(), player.getYRot(), DUST_REACH, 50);
                for (Player friend : Healing.playersIn(level, player.position(), DUST_REACH)) {
                    Support.given(player, friend, Healing.heal(friend, Math.max(DUST_LEAST, (float)
                            (Powers.healing(player) * DUST_HEALS))));
                    friend.addEffect(
                            new MobEffectInstance(MobEffects.SLOW_FALLING, GLIDE_TICKS, 0, false, false, true));
                    Fx.DUSTED.on(level, friend, Races.scale(friend), GLIDE_TICKS);
                }
            }
        }
        return true;
    }

    private static void loses(Player player, ServerLevel level, double reach) {
        for (Mob hunter : level.getEntitiesOfClass(
                Mob.class, player.getBoundingBox().inflate(reach), mob -> mob.getTarget() == player)) {
            hunter.setTarget(null);
            hunter.setLastHurtByMob(null);
            hunter.getNavigation().stop();
        }
    }

    static void tick(Player player, RaceState state) {
        if (state.veil > -10000 && player.tickCount >= state.veil) {
            state.veil = -10000;
        }
    }

    public static boolean isWrathful(Player player) {
        return player.getExistingData(CharacterAttachments.RACE_STATE)
                .map(state -> state.wrath > player.tickCount)
                .orElse(false);
    }

    static void unveil(Player player) {
        player.getExistingData(CharacterAttachments.RACE_STATE)
                .filter(state -> state.veil > player.tickCount)
                .ifPresent(state -> {
                    state.veil = -10000;
                    player.removeEffect(MobEffects.INVISIBILITY);
                    if (!player.level().isClientSide()) {
                        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                                player, new AbilityVisualPayload(AbilityVisualPayload.HIDE, player.getId(), 0));
                    }
                });
    }

    static void calm(Player player) {
        player.getExistingData(CharacterAttachments.RACE_STATE).ifPresent(state -> state.wrath = -10000);
    }

    static void steam(Player player) {
        if (player.level() instanceof ServerLevel level) {
            Fx.SEARING.on(level, player, Races.scale(player), 22);
        }
    }

    static void bled(Player player, float health) {
        if (player.level() instanceof ServerLevel level) {
            Fx.BLOOD_PRICE.on(level, player, Races.scale(player), 24, Mth.clamp(Mth.ceil(health), 1, 10));
        }
    }

    private static void show(Player player, Power power, int remaining, int total) {
        if (player instanceof ServerPlayer there && there.connection != null) {
            PacketDistributor.sendToPlayer(there, new WeaponCooldownPayload(power.key(), remaining, total));
        }
    }

    public static void showRest(Player player) {
        of(player).ifPresent(power -> {
            int left = (int) Math.max(
                    0L,
                    player.getData(CharacterAttachments.WEAPON_COOLDOWNS).getOrDefault(power.key(), 0L)
                            - player.level().getGameTime());
            show(player, power, left, Math.max(left, Powers.cooldown(player, power.rest)));
        });
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        showRest(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        showRest(event.getEntity());
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        showRest(event.getEntity());
    }
}
