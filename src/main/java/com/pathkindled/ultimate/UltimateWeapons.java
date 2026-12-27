package com.pathkindled.ultimate;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.Barriers;
import com.pathkindled.combat.Casts;
import com.pathkindled.combat.CombatHit;
import com.pathkindled.combat.Controls;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.PathkindledAttributes;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.combat.Powers;
import com.pathkindled.combat.Targeting;
import com.pathkindled.combat.UltimateArts;
import com.pathkindled.combat.WeaponAbilities;
import com.pathkindled.combat.WeaponFamily;
import com.pathkindled.config.Balance;
import com.pathkindled.kit.Dots;
import com.pathkindled.kit.Echo;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitState;
import com.pathkindled.progression.Progression;
import com.pathkindled.resource.Resources;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

public final class UltimateWeapons {
    private static final String FURY = "ultimate_fury", ECHO = "ultimate_echo", STUN = "ultimate_stun";

    private UltimateWeapons() {}

    public static Ultimate of(ItemStack stack) {
        return stack.getItem() instanceof PathkindledWeapon weapon ? weapon.ultimate() : null;
    }

    private static double value(ItemStack stack, Boon boon) {
        Ultimate kind = of(stack);
        return kind == null ? 0.0 : kind.value(UltimateData.get(stack), boon);
    }

    private static double held(Player player, Boon boon) {
        return value(player.getMainHandItem(), boon) + value(player.getOffhandItem(), boon);
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        Ultimate kind = of(stack);
        if (kind == null) {
            return;
        }
        UltimateData data = UltimateData.get(stack);
        double raised = kind.raised(stack), haste = kind.value(data, Boon.HASTE);
        EquipmentSlotGroup main = EquipmentSlotGroup.MAINHAND,
                hand = kind.family() == WeaponFamily.SHIELD ? EquipmentSlotGroup.HAND : main;
        switch (kind.family().style()) {
            case MELEE -> {
                event.replaceModifier(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(
                                Item.BASE_ATTACK_DAMAGE_ID,
                                kind.power() * raised - 1.0,
                                AttributeModifier.Operation.ADD_VALUE),
                        main);
                event.replaceModifier(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(
                                Item.BASE_ATTACK_SPEED_ID,
                                kind.attacksPerSecond() * (1.0 + haste) - 4.0,
                                AttributeModifier.Operation.ADD_VALUE),
                        main);
            }
            case CASTING -> {
                grow(event, PathkindledAttributes.SPELL_POWER, "weapon_spell_power", 1.0, raised, main);
                grow(event, PathkindledAttributes.HEALING_POWER, "weapon_healing_power", 1.0, raised, main);
                event.replaceModifier(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(
                                Item.BASE_ATTACK_SPEED_ID,
                                kind.attacksPerSecond() * (1.0 + haste) - 4.0,
                                AttributeModifier.Operation.ADD_VALUE),
                        main);
            }
            case BOW, CROSSBOW -> {
                grow(event, PathkindledAttributes.RANGED_POWER, "ranged_power", 0.0, raised, main);
                add(
                        event,
                        PathkindledAttributes.DRAW_SPEED,
                        "ultimate_haste",
                        haste,
                        AttributeModifier.Operation.ADD_VALUE,
                        main);
            }
            case SHIELD -> {}
        }
        add(
                event,
                PathkindledAttributes.CRITICAL_CHANCE,
                "ultimate_crit",
                kind.value(data, Boon.CRIT),
                AttributeModifier.Operation.ADD_VALUE,
                main);
        add(
                event,
                PathkindledAttributes.CRITICAL_DAMAGE,
                "ultimate_crit_power",
                kind.value(data, Boon.CRIT_POWER),
                AttributeModifier.Operation.ADD_VALUE,
                main);
        add(
                event,
                Attributes.MAX_HEALTH,
                "ultimate_health_" + kind.id(),
                kind.value(data, Boon.HEALTH),
                AttributeModifier.Operation.ADD_VALUE,
                hand);
        add(
                event,
                Attributes.ARMOR,
                "ultimate_armor",
                kind.value(data, Boon.ARMOR),
                AttributeModifier.Operation.ADD_VALUE,
                hand);
        add(
                event,
                Attributes.MOVEMENT_SPEED,
                "ultimate_stride",
                kind.value(data, Boon.STRIDE),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE,
                hand);
        add(
                event,
                Attributes.KNOCKBACK_RESISTANCE,
                "ultimate_steady",
                kind.value(data, Boon.STEADY),
                AttributeModifier.Operation.ADD_VALUE,
                hand);
    }

    private static void add(
            ItemAttributeModifierEvent event,
            Holder<Attribute> attribute,
            String id,
            double amount,
            AttributeModifier.Operation operation,
            EquipmentSlotGroup slot) {
        if (amount != 0.0) {
            event.replaceModifier(attribute, new AttributeModifier(Pathkindled.id(id), amount, operation), slot);
        }
    }

    private static void grow(
            ItemAttributeModifierEvent event,
            Holder<Attribute> attribute,
            String id,
            double bare,
            double raised,
            EquipmentSlotGroup slot) {
        ResourceLocation name = Pathkindled.id(id);
        event.getModifiers().stream()
                .filter(entry ->
                        entry.attribute().equals(attribute) && entry.modifier().is(name))
                .map(entry -> entry.modifier().amount())
                .findFirst()
                .ifPresent(amount -> event.replaceModifier(
                        attribute,
                        new AttributeModifier(
                                name, (bare + amount) * raised - bare, AttributeModifier.Operation.ADD_VALUE),
                        slot));
    }

    public static boolean choose(Player player, InteractionHand hand, int node) {
        ItemStack stack = player.getItemInHand(hand);
        if (of(stack) == null) {
            return false;
        }
        UltimateData data = UltimateData.get(stack);
        if (UltimateTree.canTake(data.taken(), data.level(), node)) {
            stack.set(UltimateData.TYPE.get(), data.with(data.taken() | 1 << node));
            return true;
        }
        if (UltimateTree.canGiveBack(data.taken(), node)) {
            stack.set(UltimateData.TYPE.get(), data.with(data.taken() & ~(1 << node)));
            return true;
        }
        return false;
    }

    public static void beforeHit(CombatHit hit) {
        Ultimate kind = of(hit.weapon());
        if (kind == null) {
            return;
        }
        UltimateData data = UltimateData.get(hit.weapon());
        Player player = hit.attacker();
        LivingEntity target = hit.target();
        double more = 0.0;
        if (hit.backAttack()) {
            more += kind.value(data, Boon.BACKSTAB);
        }
        if (target.getHealth() >= target.getMaxHealth()) {
            more += kind.value(data, Boon.OPENER);
        }
        if (target.getHealth() < target.getMaxHealth() * 0.35F) {
            more += kind.value(data, Boon.EXECUTE);
        }
        if (target.getMaxHealth() >= 100.0F || UltimateArts.isBoss(target)) {
            more += kind.value(data, Boon.GIANT);
        }
        double crowd = kind.value(data, Boon.CROWD);
        if (crowd > 0.0) {
            more += crowd
                    * Math.min(
                            6,
                            Targeting.enemiesAround(player, player.position().add(0.0, 0.9, 0.0), 7.0)
                                    .size());
        }
        if (player.getData(CharacterAttachments.KIT).active(FURY, player.tickCount)) {
            more += kind.value(data, Boon.KILL_FURY);
        }
        if (more != 0.0) {
            hit.addBonus((float) more);
        }
    }

    public static void afterHit(CombatHit hit) {
        Ultimate kind = of(hit.weapon());
        if (kind == null || !(hit.target().level() instanceof ServerLevel level)) {
            return;
        }
        UltimateData data = UltimateData.get(hit.weapon());
        Player player = hit.attacker();
        LivingEntity target = hit.target();
        double leech = kind.value(data, Boon.LEECH);
        if (leech > 0.0) {
            Healing.heal(player, (float) Math.min(player.getMaxHealth() * 0.05, hit.damage() * leech));
        }
        if (!hit.basic() || !target.isAlive()) {
            return;
        }
        float strength = kind.family().style() == WeaponFamily.Style.CASTING
                ? Powers.spell(player)
                : ((PathkindledWeapon) hit.weapon().getItem()).power(hit.weapon());
        double burn = kind.value(data, Boon.BURN),
                decay = kind.value(data, Boon.DECAY),
                frost = kind.value(data, Boon.FROST),
                weaken = kind.value(data, Boon.WEAKEN),
                sunder = kind.value(data, Boon.SUNDER),
                expose = kind.value(data, Boon.EXPOSE),
                chain = kind.value(data, Boon.CHAIN),
                echo = kind.value(data, Boon.ECHO),
                stun = kind.value(data, Boon.STUN);
        if (burn > 0.0) {
            Dots.apply(target, Dots.Kind.BURN, player, (float) (strength * burn / 3.0), 60);
        }
        if (decay > 0.0) {
            Dots.apply(target, Dots.Kind.DECAY, player, (float) (strength * decay / 3.0), 60);
        }
        if (kind.has(data, Boon.POISON)) {
            Afflictions.applyPoison(target, player, 1, 0.0F);
        }
        if (kind.has(data, Boon.BLEED)) {
            Afflictions.applyBleed(target, player);
        }
        if (frost > 0.0) {
            Controls.slow(target, frost, 40);
        }
        if (weaken > 0.0) {
            Afflictions.applyWeakness(target, 60, (float) weaken, player);
        }
        if (sunder > 0.0) {
            Dots.sunder(target, sunder, 80);
        }
        if (expose > 0.0) {
            Dots.expose(target, expose, 60);
        }
        KitState state = player.getData(CharacterAttachments.KIT);
        if (chain > 0.0) {
            for (LivingEntity next : Targeting.nearest(player, target, 5.0, 2)) {
                Fx.ULTIMATE_CHAIN.between(level, target, next, 0.6, 10, kind.color());
                hurt(player, next, hit.damage() * chain);
            }
        }
        if (stun > 0.0 && state.gather(STUN, player.tickCount, 200, (int) stun) >= stun) {
            state.letGo(STUN, player.tickCount);
            Controls.stun(target, 15, player);
        }
        if (echo > 0.0 && state.gather(ECHO, player.tickCount, 200, 4) >= 4) {
            state.letGo(ECHO, player.tickCount);
            Casts.schedule(player, 5, striker -> {
                if (target.isAlive()) {
                    Fx.ULTIMATE_ECHO.on(level, target, 1.0, 14, striker.getYRot(), kind.color());
                    hurt(striker, target, hit.damage() * echo);
                }
            });
        }
    }

    private static void hurt(Player player, LivingEntity target, double amount) {
        Afflictions.hurt(target, Powers.source((ServerLevel) player.level(), Echo.TYPE, player), (float) amount);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player
                && !player.level().isClientSide()
                && !event.getSource().is(Powers.TRUE_DAMAGE)) {
            double guard = held(player, Boon.GUARD);
            if (guard > 0.0) {
                event.setAmount((float) (event.getAmount() * (1.0 - guard)));
            }
        }
    }

    private static final String TRAPPED = "pathkindled_hurt_by_others";
    private static final String KEPT = "pathkindled_feeds_nothing";

    @SubscribeEvent
    public static void afterDamage(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getNewDamage() <= 0.0F) {
            return;
        }
        Entity by = event.getSource().getEntity();
        if (victim instanceof Player player) {
            if (by instanceof LivingEntity attacker
                    && attacker != player
                    && event.getSource().getDirectEntity() == attacker) {
                double thorns = held(player, Boon.THORNS);
                if (thorns > 0.0) {
                    hurt(player, attacker, event.getNewDamage() * thorns);
                }
                UltimateArts.answered(player, attacker);
            }
        } else if (!(by instanceof Player)) {
            victim.getPersistentData()
                    .putFloat(TRAPPED, victim.getPersistentData().getFloat(TRAPPED) + event.getNewDamage());
        }
    }

    @SubscribeEvent
    public static void onSpawn(FinalizeSpawnEvent event) {
        MobSpawnType how = event.getSpawnType();
        if (how == MobSpawnType.SPAWNER
                || how == MobSpawnType.TRIAL_SPAWNER
                || how == MobSpawnType.SPAWN_EGG
                || how == MobSpawnType.DISPENSER
                || how == MobSpawnType.BREEDING) {
            event.getEntity().getPersistentData().putBoolean(KEPT, true);
        }
    }

    private record Taken(boolean boss, List<ItemStack> kept) {}

    private static final Map<Entity, Taken> TAKEN = new WeakHashMap<>();

    private static List<ItemStack> striking(Player player, DamageSource source) {
        List<ItemStack> weapons = new ArrayList<>();
        if (source.getDirectEntity() instanceof LivingEntity being && being != player) {
            return weapons;
        }
        ItemStack from = source.getDirectEntity() instanceof AbstractArrow arrow ? arrow.getWeaponItem() : null;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (of(stack) != null && (from == null || from.isEmpty() || stack.is(from.getItem()))) {
                weapons.add(stack);
            }
        }
        return weapons;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)
                || victim instanceof Player
                || !(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        List<ItemStack> weapons = striking(player, event.getSource());
        if (weapons.isEmpty()
                || victim instanceof OwnableEntity owned && owned.getOwnerUUID() != null
                || victim instanceof AbstractHorse horse && horse.isTamed()) {
            return;
        }
        boolean boss = UltimateArts.isBoss(victim);
        TAKEN.put(victim, new Taken(boss, belongings(victim)));
        long food = Math.round(worth(player, victim, boss) * Balance.ultimateXpMultiplier);
        for (ItemStack weapon : weapons) {
            feed(level, player, victim, weapon, food / weapons.size());
        }
        weapons.forEach(weapon -> killed(level, player, victim, weapon));
    }

    private static void feed(ServerLevel level, Player player, LivingEntity victim, ItemStack weapon, long food) {
        Ultimate kind = of(weapon);
        UltimateData before = UltimateData.get(weapon), after = before.fed(food);
        Fx.ULTIMATE_FEEDS.between(
                level, victim, player, Math.clamp(victim.getBbHeight() / 1.8, 0.6, 2.5), 22, kind.color());
        if (after.experience() != before.experience()) {
            weapon.set(UltimateData.TYPE.get(), after);
        }
        if (after.level() > before.level()) {
            Fx.ULTIMATE_GROWS.on(level, player, 1.0, 40, kind.color());
        }
    }

    private static final Method CHANCE =
            ObfuscationReflectionHelper.findMethod(Mob.class, "getEquipmentDropChance", EquipmentSlot.class);

    private static float chance(Mob mob, EquipmentSlot slot) {
        try {
            return (float) CHANCE.invoke(mob, slot);
        } catch (ReflectiveOperationException unreachable) {
            return 0.0F;
        }
    }

    private static List<ItemStack> belongings(LivingEntity victim) {
        List<ItemStack> kept = new ArrayList<>();
        if (victim instanceof Mob mob) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                // the game marks picked up items as certain drops
                float chance = chance(mob, slot);
                if (chance > 1.0F && !mob.getItemBySlot(slot).isEmpty()) {
                    kept.add(mob.getItemBySlot(slot).copy());
                }
            }
        }
        if (victim instanceof InventoryCarrier carrier) {
            carrier.getInventory().getItems().stream()
                    .filter(stack -> !stack.isEmpty())
                    .map(ItemStack::copy)
                    .forEach(kept::add);
        }
        return kept;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        Taken taken = TAKEN.get(event.getEntity());
        if (taken != null && !taken.boss()) {
            event.getDrops().removeIf(drop -> taken.kept().stream()
                    .noneMatch(kept -> ItemStack.isSameItemSameComponents(kept, drop.getItem())));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExperience(LivingExperienceDropEvent event) {
        if (TAKEN.containsKey(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private record Kill(EntityType<?> type, ResourceKey<Level> where, Vec3 at, long when) {}

    private static final Map<UUID, Deque<Kill>> LATELY = new HashMap<>();
    private static final int MEMORY = 12_000, OF_A_KIND = 15, IN_A_PLACE = 25;
    private static final double PLACE = 16.0;
    private static final double LEAST = 0.10, LESS_EACH = 0.045;

    private static double worth(Player player, LivingEntity victim, boolean boss) {
        if (victim.getPersistentData().getBoolean(KEPT)) {
            return 0.0;
        }
        double worth = Progression.killReward(victim) * full(victim);
        long now = player.level().getGameTime();
        Deque<Kill> lately = LATELY.computeIfAbsent(player.getUUID(), key -> new ArrayDeque<>());
        lately.removeIf(kill -> now - kill.when() > MEMORY || kill.when() > now);
        long
                same =
                        lately.stream()
                                .filter(kill -> kill.type() == victim.getType())
                                .count(),
                here =
                        lately.stream()
                                .filter(kill -> kill.where() == victim.level().dimension()
                                        && kill.at().distanceToSqr(victim.position()) < PLACE * PLACE)
                                .count();
        lately.addLast(new Kill(victim.getType(), victim.level().dimension(), victim.position(), now));
        return worth * (boss ? 1.0 : Math.min(tired(same - OF_A_KIND), tired(here - IN_A_PLACE)));
    }

    private static double tired(long more) {
        return more < 0 ? 1.0 : Math.max(LEAST, 1.0 - LESS_EACH * (more + 1));
    }

    private static double full(LivingEntity victim) {
        double share = 1.0 - victim.getPersistentData().getFloat(TRAPPED) / Math.max(1.0F, victim.getMaxHealth());
        return share < 0.35 ? 0.0 : Math.min(1.0, share);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LATELY.clear();
        TAKEN.clear();
    }

    private static void killed(ServerLevel level, Player player, LivingEntity victim, ItemStack weapon) {
        Ultimate kind = of(weapon);
        UltimateData data = UltimateData.get(weapon);
        KitState state = player.getData(CharacterAttachments.KIT);
        double heal = kind.value(data, Boon.KILL_HEAL),
                shield = kind.value(data, Boon.KILL_SHIELD),
                haste = kind.value(data, Boon.KILL_HASTE),
                reset = kind.value(data, Boon.KILL_RESET),
                mana = kind.value(data, Boon.KILL_MANA),
                blast = kind.value(data, Boon.KILL_BLAST);
        if (heal > 0.0) {
            Healing.heal(player, (float) (player.getMaxHealth() * heal));
        }
        if (shield > 0.0) {
            Barriers.grant(player, (float) (player.getMaxHealth() * shield), 120, player);
        }
        if (haste > 0.0) {
            state.buff(player, Pathkindled.id("ultimate_kill_haste"), Attributes.MOVEMENT_SPEED, haste, 80);
        }
        if (kind.value(data, Boon.KILL_FURY) > 0.0) {
            state.start(FURY, player.tickCount, 100);
        }
        if (reset > 0.0) {
            WeaponAbilities.hasten(player, kind.ability(), (int) (reset * 20.0));
        }
        if (mana > 0.0) {
            Resources.restore(player, (float) mana);
        }
        if (blast > 0.0) {
            Vec3 at = victim.position();
            double amount = blast
                    * (kind.family().style() == WeaponFamily.Style.CASTING
                            ? Powers.spell(player)
                            : ((PathkindledWeapon) weapon.getItem()).power(weapon));
            Casts.schedule(player, 3, bearer -> {
                Fx.ULTIMATE_BURST.at(level, at, bearer.getYRot(), 3.0, 18, kind.color());
                Targeting.enemiesAround(bearer, at.add(0.0, 0.6, 0.0), 3.0)
                        .forEach(enemy -> hurt(bearer, enemy, amount));
            });
        }
    }
}
