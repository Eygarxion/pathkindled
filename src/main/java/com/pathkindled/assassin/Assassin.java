package com.pathkindled.assassin;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.CombatEvents;
import com.pathkindled.combat.CombatHit;
import com.pathkindled.combat.CombatModifier;
import com.pathkindled.combat.CombatModifiers;
import com.pathkindled.combat.DamageKind;
import com.pathkindled.combat.Modifiers;
import com.pathkindled.combat.Targeting;
import com.pathkindled.kit.Fx;
import com.pathkindled.network.AbilityVisualPayload;
import com.pathkindled.resource.Resources;
import com.pathkindled.skill.Abilities;
import com.pathkindled.skill.AbilitySlot;
import com.pathkindled.skill.SkillFacts;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class Assassin {
    public static final float STEP_BONUS = 0.50F;
    public static final float THIRD_STRIKE_BONUS = 0.25F;
    public static final float TEMPEST_BONUS = 0.55F;
    public static final int RHYTHM_MAX_STACKS = 5;
    public static final float CROSS_CUT_SHARE = 0.30F;
    public static final float LOW_HEALTH = 0.30F;
    public static final ResourceKey<DamageType> CROSS_CUT_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Pathkindled.id("cross_cut"));
    private static final ResourceLocation RHYTHM_SPEED = Pathkindled.id("deadly_rhythm");
    private static final ResourceLocation TRAIL_SPEED = Pathkindled.id("vanishing_trail");

    private Assassin() {}

    public static ResourceLocation id(String name) {
        return Pathkindled.id("assassin/" + name);
    }

    private interface Before {
        void run(CombatHit hit, AssassinState state, int now);
    }

    private static AssassinState state(Player player) {
        return player.getData(CharacterAttachments.ASSASSIN);
    }

    private static boolean lowHealth(LivingEntity target) {
        return target.getHealth() < target.getMaxHealth() * LOW_HEALTH;
    }

    private static void before(String skill, Before effect) {
        CombatModifiers.register(id(skill), new CombatModifier() {
            @Override
            public void modifyDamage(CombatHit hit, int rank) {
                if (hit.kind() == DamageKind.DIRECT) {
                    effect.run(hit, state(hit.attacker()), hit.attacker().tickCount);
                }
            }
        });
    }

    private static void after(String skill, Before effect) {
        CombatModifiers.register(id(skill), new CombatModifier() {
            @Override
            public void afterHit(CombatHit hit, int rank) {
                if (hit.kind() == DamageKind.DIRECT) {
                    effect.run(hit, state(hit.attacker()), hit.attacker().tickCount);
                }
            }
        });
    }

    public static void register() {
        AssassinAbilities.register();
        SkillFacts.register(CharacterClass.ASSASSIN, AssassinFacts::describe);
        CombatEvents.setComboWindowBonus(player -> AssassinNumbers.comboBonusTicks(AssassinNumbers.of(player)));
        Afflictions.setBleedBonus((target, owner) -> owner != null
                        && AssassinAbilities.owns(owner, "distillation")
                        && Afflictions.poisonStacks(target) >= Afflictions.MAX_POISON_STACKS
                ? AssassinNumbers.DISTILLATION_BONUS
                : 0.0F);

        CombatModifiers.register(id("shadow_step"), new CombatModifier() {
            @Override
            public void modifyDamage(CombatHit hit, int rank) {
                if (hit.kind() == DamageKind.DIRECT
                        && state(hit.attacker()).active("step_bonus", hit.attacker().tickCount)) {
                    hit.addBonus(STEP_BONUS);
                }
            }

            @Override
            public void afterHit(CombatHit hit, int rank) {
                if (hit.kind() == DamageKind.DIRECT) {
                    state(hit.attacker()).end("step_bonus");
                }
            }
        });
        before("silent_arrival", (hit, state, now) -> {
            if (state.active("step_bonus", now)) {
                hit.addCriticalChance(AssassinNumbers.STEP_CRITICAL);
            }
        });
        before("executioner", (hit, state, now) -> {
            if (state.active("step_bonus", now) && lowHealth(hit.target())) {
                hit.addBonus(AssassinNumbers.EXECUTIONER_BONUS);
            }
        });

        CombatModifier breaksStealth = new CombatModifier() {
            @Override
            public void afterHit(CombatHit hit, int rank) {
                AssassinAbilities.leaveStealth(hit.attacker(), state(hit.attacker()));
            }
        };
        CombatModifiers.register(id("smoke_bomb"), breaksStealth);
        CombatModifiers.register(id("vanish"), breaksStealth);

        after("venomous_weapons", (hit, state, now) -> {
            if (state.active("coating", now)) {
                Player player = hit.attacker();
                int stacks = state.coatingFresh ? AssassinNumbers.coatingFirstStacks(AssassinNumbers.of(player)) : 1;
                state.coatingFresh = false;
                Afflictions.applyPoison(
                        hit.target(), player, stacks, AssassinNumbers.coatingPoisonBonus(AssassinNumbers.of(player)));
            }
        });

        before("ambush", (hit, state, now) -> {
            if (hit.backAttack()
                    && state.tryUse("ambush:" + hit.target().getUUID(), now, AssassinNumbers.AMBUSH_TICKS)) {
                hit.addBonus(AssassinNumbers.AMBUSH_BONUS);
            }
        });
        before("exposed_target", (hit, state, now) -> {
            if (lowHealth(hit.target())) {
                hit.addCriticalChance(AssassinNumbers.EXPOSED_CRITICAL);
            }
        });
        before("venomous_shadow", (hit, state, now) -> {
            if (state.active("stealth", now)) {
                Afflictions.applyPoison(hit.target(), hit.attacker(), AssassinNumbers.VENOMOUS_SHADOW_STACKS, 0.0F);
            }
        });
        before("silent_death", (hit, state, now) -> {
            if (hit.backAttack() && Afflictions.isPoisoned(hit.target())) {
                hit.addBonus(AssassinNumbers.SILENT_DEATH_BONUS);
            }
        });
        CombatModifiers.register(id("night_hunter"), new CombatModifier() {
            @Override
            public void modifyDamage(CombatHit hit, int rank) {
                AssassinState state = state(hit.attacker());
                if (hit.kind() == DamageKind.DIRECT
                        && state.active("night_hunter", hit.attacker().tickCount)
                        && state.remaining("night_hunter", hit.attacker().tickCount)
                                < AssassinNumbers.NIGHT_HUNTER_TICKS) {
                    hit.addBonus(AssassinNumbers.NIGHT_HUNTER_BONUS);
                    state.end("night_hunter");
                }
            }

            @Override
            public void afterHit(CombatHit hit, int rank) {
                int now = hit.attacker().tickCount;
                AssassinState state = state(hit.attacker());
                if (hit.kind() == DamageKind.DIRECT
                        && hit.critical()
                        && hit.backAttack()
                        && state.tryUse("night_hunter", now, AssassinNumbers.NIGHT_HUNTER_COOLDOWN)) {
                    state.start("night_hunter", now, AssassinNumbers.NIGHT_HUNTER_TICKS);
                }
            }
        });

        after("venom_tip", (hit, state, now) -> {
            if (hit.streak() % 2 == 0) {
                Afflictions.applyPoison(hit.target(), hit.attacker(), 1, 0.0F);
            }
        });
        after("venomous_rhythm", (hit, state, now) -> {
            if (hit.everyThird()) {
                Afflictions.applyPoison(hit.target(), hit.attacker(), 1, 0.0F);
            }
        });
        after("bleeding_cut", (hit, state, now) -> {
            if (hit.critical()
                    && state.tryUse(
                            "bleeding_cut:" + hit.target().getUUID(), now, AssassinNumbers.BLEEDING_CUT_TICKS)) {
                Afflictions.applyBleed(hit.target(), hit.attacker());
            }
        });
        after("blood_dance", (hit, state, now) -> {
            if (Afflictions.isBleeding(hit.target())
                    && state.tryUse("blood_dance", now, AssassinNumbers.BLOOD_DANCE_COOLDOWN)) {
                Resources.restore(hit.attacker(), AssassinNumbers.BLOOD_DANCE_MANA);
            }
        });

        before("third_strike", (hit, state, now) -> {
            if (hit.everyThird()) {
                hit.addBonus(AssassinNumbers.thirdStrikeBonus(
                        AssassinNumbers.of(hit.attacker()), rhythmStacks(hit.attacker()) >= RHYTHM_MAX_STACKS));
            }
        });
        after(
                "deadly_rhythm",
                (hit, state, now) -> Modifiers.set(
                        hit.attacker(),
                        Attributes.ATTACK_SPEED,
                        RHYTHM_SPEED,
                        AssassinNumbers.RHYTHM_SPEED * Math.min(RHYTHM_MAX_STACKS, hit.streak())));
        after("flow", (hit, state, now) -> {
            if (hit.streak() % 5 == 0 && state.tryUse("flow", now, AssassinNumbers.FLOW_COOLDOWN)) {
                Resources.restore(hit.attacker(), AssassinNumbers.FLOW_MANA);
            }
        });
        after("shadow_dance", (hit, state, now) -> {
            if (hit.streak() % 5 == 0
                    && id("shadow_step")
                            .equals(Abilities.equipped(hit.attacker(), AbilitySlot.PRIMARY)
                                    .orElse(null))
                    && state.tryUse("shadow_dance", now, AssassinNumbers.SHADOW_DANCE_COOLDOWN)) {
                Abilities.reduceCooldown(hit.attacker(), AbilitySlot.PRIMARY, AssassinNumbers.SHADOW_DANCE_TICKS);
            }
        });
        after("cross_cut", (hit, state, now) -> {
            if (hit.everyThird()
                    && state.tryUse("cross_cut", now, 1)
                    && hit.attacker().level() instanceof ServerLevel level) {
                Player player = hit.attacker();
                int targets = AssassinNumbers.crossCutTargets(AssassinNumbers.of(player));
                Targeting.nearest(player, hit.target(), AssassinNumbers.CROSS_CUT_RANGE, targets)
                        .forEach(other -> Afflictions.hurt(
                                level, other, CROSS_CUT_DAMAGE, player, hit.damage() * CROSS_CUT_SHARE));
            }
        });
    }

    public static int rhythmStacks(Player player) {
        return AssassinAbilities.owns(player, "deadly_rhythm")
                ? Math.min(RHYTHM_MAX_STACKS, CombatEvents.combo(player))
                : 0;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        player.getExistingData(CharacterAttachments.ASSASSIN).ifPresent(state -> {
            Fx.by(player, () -> AssassinAbilities.tick(player, state));
            if (CombatEvents.combo(player) == 0) {
                Modifiers.remove(player, Attributes.ATTACK_SPEED, RHYTHM_SPEED);
            }
            if (!state.active("vanishing_trail", player.tickCount)) {
                Modifiers.remove(player, Attributes.MOVEMENT_SPEED, TRAIL_SPEED);
            }
        });
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()
                || !(event.getSource().getEntity() instanceof Player player)
                || player == victim
                || player.getData(CharacterAttachments.CHARACTER)
                        .characterClass()
                        .filter(CharacterClass.ASSASSIN::equals)
                        .isEmpty()) {
            return;
        }
        AssassinState state = state(player);
        int now = player.tickCount;
        if (AssassinAbilities.owns(player, "vanishing_trail")) {
            state.start("vanishing_trail", now, AssassinNumbers.TRAIL_TICKS);
            Modifiers.set(player, Attributes.MOVEMENT_SPEED, TRAIL_SPEED, AssassinNumbers.TRAIL_SPEED);
        }
        if (!Afflictions.isPoisonedBy(victim, player)) {
            return;
        }
        if (AssassinAbilities.owns(player, "venom_harvest")
                && state.tryUse("venom_harvest", now, AssassinNumbers.VENOM_HARVEST_COOLDOWN)) {
            Resources.restore(player, AssassinNumbers.VENOM_HARVEST_MANA);
        }
        if (AssassinAbilities.owns(player, "epidemic")) {
            int targets = AssassinNumbers.epidemicTargets(AssassinNumbers.of(player));
            Targeting.nearest(player, victim, AssassinNumbers.EPIDEMIC_RANGE, targets)
                    .forEach(other -> Afflictions.applyPoison(other, player, AssassinNumbers.EPIDEMIC_STACKS, 0.0F));
        }
        if (AssassinAbilities.owns(player, "vanish") && state.tryUse("vanish", now, AssassinNumbers.VANISH_COOLDOWN)) {
            AssassinAbilities.enterStealth(player, state, AssassinNumbers.VANISH_TICKS, 0.0);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player seen && event.getEntity() instanceof ServerPlayer watcher) {
            int coated = AssassinAbilities.coatingLeft(seen), hidden = AssassinAbilities.hiddenLeft(seen);
            if (coated > 0) {
                PacketDistributor.sendToPlayer(
                        watcher, new AbilityVisualPayload(AbilityVisualPayload.COAT, seen.getId(), coated));
            }
            if (hidden > 0) {
                PacketDistributor.sendToPlayer(
                        watcher, new AbilityVisualPayload(AbilityVisualPayload.HIDE, seen.getId(), hidden));
            }
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        Player player = event.getEntity();
        player.getExistingData(CharacterAttachments.ASSASSIN)
                .ifPresent(state -> AssassinAbilities.clearEffects(player, state));
        Modifiers.remove(player, Attributes.ATTACK_SPEED, RHYTHM_SPEED);
        Modifiers.remove(player, Attributes.MOVEMENT_SPEED, TRAIL_SPEED);
        player.removeData(CharacterAttachments.ASSASSIN);
    }
}
