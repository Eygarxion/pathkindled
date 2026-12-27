package com.pathkindled.race;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.CombatHit;
import com.pathkindled.combat.CombatModifier;
import com.pathkindled.combat.CombatModifiers;
import com.pathkindled.combat.DamageKind;
import com.pathkindled.combat.PathkindledAttributes;
import com.pathkindled.combat.Powers;
import com.pathkindled.kit.Dots;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEnchantItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class RaceTraits {
    public static final double LEARNS = 0.05, PERSEVERANCE = 1.0 / 3.0, FRUGAL = 0.85, BARGAIN = 0.15;
    public static final double DEEP_ARMOR = 2.0, DEEP_DIGGING = 0.20, POISON_SHARE = 0.5, ORE_LUCK = 0.12;
    public static final double FOREST_STEP = 0.12, ARCHERY = 0.08;
    public static final double BLOODTHIRST = 0.10, BLOODTHIRST_BELOW = 0.35, HUNT_SPEED = 0.15;
    public static final int HUNT_TICKS = 80;
    public static final double SHAKES_OFF = 0.7;
    public static final double SUN = -0.25, COMMAND = 0.10;
    public static final double LOOT_LUCK = 0.15, GOLD_LUCK = 0.12;
    public static final double CARE = 0.20, WEAK_ARM = 0.10;
    public static final double HUNGRY = 1.35;
    public static final double MENDS = 0.012, MENDS_TO = 0.75, FEARS_FIRE = 1.5;
    public static final int MENDS_EVERY = 30, BURNT_TICKS = 120;
    private static final float STONE_HAND = 4.0F;
    public static final double ABILITY_PRICE = 1.25, HEALTH_FOR_MANA = 0.1, HOME = 0.5, WRATH_SPELL = 0.15;
    public static final float SEARING = 1.0F;
    public static final float WINGS = 100.0F;
    private static final double TROLL_HEALS = 0.60, DEMON_HEALS = 0.75, SUSPICION = 0.20;

    public static final ResourceKey<DamageType> SEARING_WATER =
            ResourceKey.create(Registries.DAMAGE_TYPE, Pathkindled.id("searing_water"));
    private static final TagKey<Item> GROUNDS_WINGS = TagKey.create(Registries.ITEM, Pathkindled.id("grounds_wings"));
    private static final ResourceLocation PLACE = Pathkindled.id("race/place"),
            HUNT = Pathkindled.id("race/hunt"),
            FLIGHT = Pathkindled.id("race/flight");
    private static final EquipmentSlot[] CARRIED = {
        EquipmentSlot.MAINHAND,
        EquipmentSlot.OFFHAND,
        EquipmentSlot.HEAD,
        EquipmentSlot.CHEST,
        EquipmentSlot.LEGS,
        EquipmentSlot.FEET
    };

    private static final Field DURATION = ObfuscationReflectionHelper.findField(MobEffectInstance.class, "duration");

    private RaceTraits() {}

    public static void register() {
        worn(Race.ORC, new CombatModifier() {
            @Override
            public void modifyDamage(CombatHit hit, int rank) {
                if (hit.kind() == DamageKind.DIRECT
                        && hit.attacker().getHealth() < hit.attacker().getMaxHealth() * BLOODTHIRST_BELOW) {
                    hit.addBonus((float) BLOODTHIRST);
                }
            }
        });
        worn(Race.FOREST_ELF, new CombatModifier() {
            @Override
            public void modifyDamage(CombatHit hit, int rank) {
                if (hit.kind() == DamageKind.PROJECTILE
                        || hit.kind() == DamageKind.ABILITY && Powers.holdsBow(hit.attacker())) {
                    hit.addBonus((float) ARCHERY);
                }
            }
        });
        worn(Race.GNOME, new CombatModifier() {
            @Override
            public void modifyDamage(CombatHit hit, int rank) {
                if (hit.kind() == DamageKind.DIRECT) {
                    hit.addBonus((float) -WEAK_ARM);
                }
            }
        });
        worn(Race.DEMON, new CombatModifier() {
            @Override
            public void afterHit(CombatHit hit, int rank) {
                if (RacePowers.isWrathful(hit.attacker())) {
                    Dots.apply(
                            hit.target(),
                            Dots.Kind.BURN,
                            hit.attacker(),
                            Math.max(
                                    1.0F,
                                    0.25F * Math.max(Powers.spell(hit.attacker()), Powers.attack(hit.attacker()))),
                            60);
                }
            }
        });
        worn(Race.DARK_ELF, new CombatModifier() {
            @Override
            public void afterHit(CombatHit hit, int rank) {
                RacePowers.unveil(hit.attacker());
            }
        });
    }

    private static void worn(Race race, CombatModifier modifier) {
        CombatModifiers.registerWorn(player -> Races.is(player, race), modifier);
    }

    public static double command(Player owner) {
        return Races.is(owner, Race.DARK_ELF) ? 1.0 + COMMAND : 1.0;
    }

    public static double healed(Player player) {
        return Races.of(player)
                .map(race -> race == Race.TROLL ? TROLL_HEALS : race == Race.DEMON ? DEMON_HEALS : 1.0)
                .orElse(1.0);
    }

    public static long learned(Player player, long amount) {
        return Races.is(player, Race.HUMAN) ? amount + rounded(player, amount * LEARNS) : amount;
    }

    private static int rounded(Player player, double amount) {
        return Mth.floor(amount + player.getRandom().nextDouble());
    }

    private static void modify(
            Player player,
            Holder<Attribute> attribute,
            ResourceLocation id,
            double amount,
            Operation operation,
            boolean on) {
        AttributeInstance changed = player.getAttribute(attribute);
        if (changed == null) {
            return;
        }
        AttributeModifier now = changed.getModifier(id);
        if (!on) {
            if (now != null) {
                changed.removeModifier(id);
            }
        } else if (now == null || now.amount() != amount) {
            changed.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    static void leave(Player player) {
        for (Holder<Attribute> attribute : List.of(
                Attributes.ARMOR,
                Attributes.BLOCK_BREAK_SPEED,
                Attributes.MOVEMENT_SPEED,
                PathkindledAttributes.RESOURCE_REGENERATION,
                PathkindledAttributes.SPELL_POWER)) {
            modify(player, attribute, PLACE, 0.0, Operation.ADD_VALUE, false);
            modify(player, attribute, HUNT, 0.0, Operation.ADD_VALUE, false);
        }
        modify(player, NeoForgeMod.CREATIVE_FLIGHT, FLIGHT, 0.0, Operation.ADD_VALUE, false);
        RacePowers.unveil(player);
        RacePowers.calm(player);
        if (sees(player)) {
            player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    @SubscribeEvent
    public static void onTickStart(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (Races.is(player, Race.FOREST_ELF)
                && (player.getInBlockState().is(Blocks.SWEET_BERRY_BUSH)
                        || player.level()
                                .getBlockState(player.blockPosition().above())
                                .is(Blocks.SWEET_BERRY_BUSH))) {
            player.makeStuckInBlock(player.getInBlockState(), Vec3.ZERO);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        Optional<Race> own = Races.of(player);
        if (own.isEmpty() || !player.isAlive() || player.isSpectator()) {
            return;
        }
        Race race = own.get();
        RaceState state = Races.state(player);
        if (race == Race.FAIRY) {
            flies(player, state);
        }
        if (player.level().isClientSide()) {
            return;
        }
        if (race == Race.HUMAN || race == Race.HALF_GIANT) {
            hungers(player, state, race == Race.HUMAN ? FRUGAL : HUNGRY);
        } else if (race == Race.GNOME) {
            cares(player, state);
        } else if (race == Race.TROLL) {
            mends(player, state);
        } else if (race == Race.DEMON) {
            burnsInWater(player, state);
        }
        if (player.tickCount % 10 == 0) {
            BlockPos at = player.blockPosition();
            switch (race) {
                case DWARF -> {
                    boolean deep = at.getY() < player.level().getSeaLevel() - 2
                                    && !player.level().canSeeSky(at)
                            || player.level().dimensionType().hasCeiling();
                    modify(player, Attributes.ARMOR, PLACE, DEEP_ARMOR, Operation.ADD_VALUE, deep);
                    modify(
                            player,
                            Attributes.BLOCK_BREAK_SPEED,
                            PLACE,
                            DEEP_DIGGING,
                            Operation.ADD_MULTIPLIED_BASE,
                            deep);
                }
                case FOREST_ELF -> {
                    var biome = player.level().getBiome(at);
                    modify(
                            player,
                            Attributes.MOVEMENT_SPEED,
                            PLACE,
                            FOREST_STEP,
                            Operation.ADD_MULTIPLIED_BASE,
                            biome.is(BiomeTags.IS_FOREST)
                                    || biome.is(BiomeTags.IS_TAIGA)
                                    || biome.is(BiomeTags.IS_JUNGLE)
                                    || biome.is(Tags.Biomes.IS_DECIDUOUS_TREE)
                                    || biome.is(Tags.Biomes.IS_CONIFEROUS_TREE));
                }
                case DARK_ELF -> {
                    modify(
                            player,
                            PathkindledAttributes.RESOURCE_REGENERATION,
                            PLACE,
                            SUN,
                            Operation.ADD_VALUE,
                            player.level().isDay()
                                    && !player.level().isRaining()
                                    && player.level().canSeeSky(at.above()));
                    seesInTheDark(player);
                }
                case DEMON ->
                    modify(
                            player,
                            PathkindledAttributes.RESOURCE_REGENERATION,
                            PLACE,
                            HOME,
                            Operation.ADD_VALUE,
                            player.level().dimensionType().ultraWarm());
                default -> {}
            }
        }
        RacePowers.tick(player, state);
    }

    private static void hungers(Player player, RaceState state, double share) {
        float now = player.getFoodData().getExhaustionLevel();
        if (state.exhaustion >= 0.0F && now > state.exhaustion) {
            now = (float) (state.exhaustion + (now - state.exhaustion) * share);
            player.getFoodData().setExhaustion(now);
        }
        state.exhaustion = now;
    }

    private static void cares(Player player, RaceState state) {
        for (int index = 0; index < CARRIED.length; index++) {
            ItemStack stack = player.getItemBySlot(CARRIED[index]);
            if (stack == state.carried[index] && stack.isDamageableItem()) {
                for (int point = stack.getDamageValue() - state.wear[index]; point > 0; point--) {
                    if (player.getRandom().nextDouble() < CARE) {
                        stack.setDamageValue(stack.getDamageValue() - 1);
                    }
                }
            }
            state.carried[index] = stack;
            state.wear[index] = stack.isDamageableItem() ? stack.getDamageValue() : 0;
        }
    }

    private static void mends(Player player, RaceState state) {
        if (player.isOnFire()) {
            state.burnt = player.tickCount;
        }
        if (player.tickCount % MENDS_EVERY == 0
                && player.tickCount - state.burnt > BURNT_TICKS
                && player.getHealth() < player.getMaxHealth() * MENDS_TO) {
            player.heal((float) (player.getMaxHealth() * MENDS));
        }
    }

    private static void burnsInWater(Player player, RaceState state) {
        boolean swims = player.isInWater(),
                wet =
                        !swims
                                && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                                && player.level().isRainingAt(BlockPos.containing(player.getEyePosition()));
        if ((swims || wet) && !player.getAbilities().invulnerable && player.tickCount % (swims ? 20 : 40) == 0) {
            player.hurt(player.damageSources().source(SEARING_WATER), SEARING);
            RacePowers.steam(player);
        }
    }

    private static boolean sees(Player player) {
        MobEffectInstance sight = player.getEffect(MobEffects.NIGHT_VISION);
        return sight != null && sight.isAmbient() && !sight.isVisible() && !sight.showIcon();
    }

    private static void seesInTheDark(Player player) {
        int light = player.level().getMaxLocalRawBrightness(BlockPos.containing(player.getEyePosition()));
        boolean own = sees(player);
        if (light <= 6 || own && light <= 10) {
            if (own
                    ? player.getEffect(MobEffects.NIGHT_VISION).getDuration() < 260
                    : !player.hasEffect(MobEffects.NIGHT_VISION)) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, true, false, false));
            }
        } else if (own) {
            player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    public static boolean canSpread(Player player) {
        for (ItemStack worn : player.getArmorSlots()) {
            if (worn.is(GROUNDS_WINGS)) {
                return false;
            }
        }
        return true;
    }

    private static void flies(Player player, RaceState state) {
        boolean free = player.getAbilities().mayfly, spread = canSpread(player);
        if (player.getAbilities().flying && !free) {
            state.wings = Math.max(0.0F, state.wings - (player.isInWaterOrRain() ? 2.0F : 1.0F));
        } else if (player.onGround() || player.isInWater() && !player.level().isClientSide() && player.isPassenger()) {
            state.wings = Math.min(WINGS, state.wings + (player.isInWaterOrRain() ? 0.25F : 0.5F));
            state.tired = state.wings < WINGS * 0.25F && state.tired;
        }
        if (state.wings <= 0.0F) {
            state.tired = true;
        }
        if (!player.level().isClientSide()) {
            modify(player, NeoForgeMod.CREATIVE_FLIGHT, FLIGHT, 1.0, Operation.ADD_VALUE, spread && !state.tired);
            if (player.getAbilities().flying && !free && (!spread || state.tired)) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (Races.is(event.getEntity(), Race.FAIRY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        Races.of(player).ifPresent(race -> {
            if (race == Race.DEMON && event.getSource().is(DamageTypeTags.IS_FIRE)) {
                player.clearFire();
                event.setCanceled(true);
            } else if (race == Race.TROLL && (event.getSource().is(DamageTypeTags.IS_FIRE) || isFlame(event))) {
                Races.state(player).burnt = player.tickCount;
                event.setAmount((float) (event.getAmount() * FEARS_FIRE));
            } else if (race == Race.FOREST_ELF && event.getSource().is(DamageTypes.SWEET_BERRY_BUSH)) {
                event.setCanceled(true);
            }
        });
    }

    private static boolean isFlame(LivingIncomingDamageEvent event) {
        return event.getSource()
                .typeHolder()
                .unwrapKey()
                .map(key -> key.location().getNamespace().equals(Pathkindled.MOD_ID)
                        && (key.location().getPath().equals("ability_fire")
                                || key.location().getPath().equals("burn")))
                .orElse(false);
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance() != null
                && event.getEffectInstance().is(MobEffects.HUNGER)
                && (Races.is(event.getEntity(), Race.ORC)
                        || Races.is(event.getEntity(), Race.TROLL)
                        || Races.is(event.getEntity(), Race.GOBLIN))) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        MobEffectInstance effect = event.getEffectInstance();
        if (effect == null
                || effect.isInfiniteDuration()
                || event.getEntity().level().isClientSide()) {
            return;
        }
        double share = Races.is(event.getEntity(), Race.DWARF) && effect.is(MobEffects.POISON)
                ? POISON_SHARE
                : Races.is(event.getEntity(), Race.HIGH_ELF)
                                && effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                        ? SHAKES_OFF
                        : 1.0;
        if (share < 1.0) {
            try {
                DURATION.setInt(effect, Math.max(1, (int) (effect.getDuration() * share)));
            } catch (IllegalAccessException impossible) {
                throw new IllegalStateException(impossible);
            }
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget(), hunter = event.getEntity();
        if (target instanceof Player
                && hunter.getLastHurtByMob() != target
                && (hunter instanceof Spider && Races.is(target, Race.DARK_ELF)
                        || hunter instanceof AbstractPiglin && Races.is(target, Race.DEMON))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSeen(LivingEvent.LivingVisibilityEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(event.getLookingEntity() instanceof Mob mob)) {
            return;
        }
        if (mob instanceof Animal && mob.getLastHurtByMob() != player && Races.is(player, Race.FOREST_ELF)) {
            event.modifyVisibility(0.0);
        } else if (mob instanceof Enemy && player.level().dimensionType().ultraWarm() && Races.is(player, Race.DEMON)) {
            event.modifyVisibility(0.5);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof IronGolem golem) {
            golem.targetSelector.addGoal(
                    4,
                    new NearestAttackableTargetGoal<>(
                            golem,
                            Player.class,
                            10,
                            true,
                            false,
                            target -> !golem.isPlayerCreated()
                                    && (Races.is(target, Race.GOBLIN) || Races.is(target, Race.DEMON))));
        }
    }

    @SubscribeEvent
    public static void onTrade(PlayerContainerEvent.Open event) {
        Player player = event.getEntity();
        if (!(event.getContainer() instanceof MerchantMenu menu)
                || player.level().isClientSide()
                || player.level()
                        .getEntitiesOfClass(
                                Villager.class,
                                player.getBoundingBox().inflate(16.0),
                                villager -> villager.getTradingPlayer() == player)
                        .isEmpty()) {
            return;
        }
        Races.of(player).ifPresent(race -> {
            double change = race == Race.HUMAN ? -BARGAIN : race == Race.ORC || race == Race.DEMON ? SUSPICION : 0.0;
            if (change != 0.0) {
                menu.getOffers().forEach(offer -> {
                    int count = offer.getBaseCostA().getCount();
                    offer.addToSpecialPriceDiff(
                            change < 0.0
                                    ? (count > 1 ? Math.min(-1, (int) Math.round(count * change)) : 0)
                                    : (int) Math.ceil(count * change));
                });
            }
        });
    }

    @SubscribeEvent
    public static void onExperience(PlayerXpEvent.XpChange event) {
        if (event.getAmount() > 0
                && !event.getEntity().level().isClientSide()
                && Races.is(event.getEntity(), Race.HUMAN)) {
            event.setAmount(event.getAmount() + rounded(event.getEntity(), event.getAmount() * LEARNS));
        }
    }

    @SubscribeEvent
    public static void onEnchant(PlayerEnchantItemEvent event) {
        if (!event.getEntity().level().isClientSide() && Races.is(event.getEntity(), Race.HIGH_ELF)) {
            event.getEntity().giveExperienceLevels(1);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        Player old = event.getOriginal();
        if (event.isWasDeath()
                && Races.is(old, Race.HUMAN)
                && !old.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            event.getEntity().giveExperiencePoints((int) (points(old) * PERSEVERANCE));
        }
    }

    private static double points(Player player) {
        int level = player.experienceLevel;
        double whole = level <= 16
                ? level * level + 6.0 * level
                : level <= 31
                        ? 2.5 * level * level - 40.5 * level + 360.0
                        : 4.5 * level * level - 162.5 * level + 2220.0;
        return whole + player.experienceProgress * player.getXpNeededForNextLevel();
    }

    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof Player player)
                || !Races.is(player, Race.DWARF)
                || !event.getState().is(Tags.Blocks.ORES)
                || event.getDrops().isEmpty()
                || player.getRandom().nextDouble() >= ORE_LUCK) {
            return;
        }
        ItemStack more = event.getDrops()
                .get(player.getRandom().nextInt(event.getDrops().size()))
                .getItem();
        if (!(more.getItem() instanceof BlockItem)) {
            BlockPos at = event.getPos();
            ItemEntity extra = new ItemEntity(
                    event.getLevel(), at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, more.copyWithCount(1));
            extra.setDefaultPickUpDelay();
            event.getDrops().add(extra);
        }
    }

    private static boolean digsBare(Player player, BlockState state) {
        return player.getMainHandItem().isEmpty()
                && state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                && !state.is(BlockTags.NEEDS_IRON_TOOL)
                && !state.is(BlockTags.NEEDS_DIAMOND_TOOL)
                && Races.is(player, Race.TROLL);
    }

    @SubscribeEvent
    public static void onHarvest(PlayerEvent.HarvestCheck event) {
        if (digsBare(event.getEntity(), event.getTargetBlock())) {
            event.setCanHarvest(true);
        }
    }

    @SubscribeEvent
    public static void onDig(PlayerEvent.BreakSpeed event) {
        if (digsBare(event.getEntity(), event.getState())) {
            event.setNewSpeed(event.getNewSpeed() * STONE_HAND);
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof Player killer
                && killer != event.getEntity()
                && !killer.level().isClientSide()
                && Races.is(killer, Race.ORC)) {
            killer.getData(CharacterAttachments.KIT)
                    .buff(killer, HUNT, Attributes.MOVEMENT_SPEED, HUNT_SPEED, HUNT_TICKS);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLoot(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim instanceof Enemy)
                || victim instanceof Player
                || !(event.getSource().getEntity() instanceof Player killer)
                || !Races.is(killer, Race.GOBLIN)) {
            return;
        }
        List<ItemEntity> plenty = event.getDrops().stream()
                .filter(drop -> drop.getItem().getMaxStackSize() > 1)
                .toList();
        if (!plenty.isEmpty() && killer.getRandom().nextDouble() < LOOT_LUCK) {
            drop(
                    event,
                    victim,
                    plenty.get(killer.getRandom().nextInt(plenty.size()))
                            .getItem()
                            .copyWithCount(1));
        }
        if (killer.getRandom().nextDouble() < GOLD_LUCK) {
            drop(
                    event,
                    victim,
                    new ItemStack(Items.GOLD_NUGGET, 1 + killer.getRandom().nextInt(3)));
        }
    }

    private static void drop(LivingDropsEvent event, LivingEntity victim, ItemStack what) {
        ItemEntity extra = new ItemEntity(victim.level(), victim.getX(), victim.getY() + 0.3, victim.getZ(), what);
        extra.setDefaultPickUpDelay();
        event.getDrops().add(extra);
    }

    static void tell(Player player, String key) {
        if (player instanceof ServerPlayer there) {
            there.displayClientMessage(Component.translatable(key), true);
            there.playNotifySound(SoundEvents.DISPENSER_FAIL, there.getSoundSource(), 0.35F, 1.2F);
        }
    }
}
