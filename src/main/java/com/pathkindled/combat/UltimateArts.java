package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.assassin.AssassinAbilities;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.kit.Cast;
import com.pathkindled.kit.Dots;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitBolt;
import com.pathkindled.kit.KitBolt.Look;
import com.pathkindled.kit.KitEvents;
import com.pathkindled.kit.KitState;
import com.pathkindled.kit.Vfx;
import com.pathkindled.progression.Support;
import com.pathkindled.ultimate.Boon;
import com.pathkindled.ultimate.Ultimate;
import com.pathkindled.ultimate.UltimateData;
import com.pathkindled.ultimate.UltimateTree;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class UltimateArts implements WeaponAbility {
    private record Use(
            Player player,
            ItemStack weapon,
            Ultimate kind,
            UltimateData data,
            float damage,
            Flavor flavor,
            double reach,
            int extra) {
        ServerLevel level() {
            return (ServerLevel) player.level();
        }

        Vec3 forward() {
            return Vec3.directionFromRotation(0.0F, player.getYRot());
        }

        boolean first() {
            return data.has(UltimateTree.FIRST_WONDER);
        }

        boolean second() {
            return data.has(UltimateTree.SECOND_WONDER);
        }

        boolean hit(LivingEntity victim, double factor) {
            return hit(victim, factor, null);
        }

        boolean hit(LivingEntity victim, double factor, Vec3 from) {
            if (!victim.isAlive()) {
                return false;
            }
            float before = victim.getHealth() + victim.getAbsorptionAmount();
            Afflictions.hurt(victim, flavor.source(level(), player, from), (float) (damage * factor));
            return victim.getHealth() + victim.getAbsorptionAmount() < before;
        }

        List<LivingEntity> front(double range, double arc) {
            return Targeting.enemiesInCone(player, range, arc).stream()
                    .filter(player::hasLineOfSight)
                    .toList();
        }

        List<LivingEntity> around(double radius) {
            return Targeting.enemiesAround(player, player.position().add(0.0, 0.9, 0.0), radius).stream()
                    .filter(player::hasLineOfSight)
                    .toList();
        }

        List<LivingEntity> near(Vec3 at, double radius) {
            return Targeting.enemiesAround(player, at.add(0.0, 0.6, 0.0), radius).stream()
                    .filter(enemy -> Targeting.isVisible(player, at.add(0.0, 0.7, 0.0), enemy.getEyePosition()))
                    .toList();
        }

        void later(int ticks, Runnable what) {
            if (ticks <= 0) {
                what.run();
                return;
            }
            Casts.schedule(player, ticks, caster -> {
                if (caster.getMainHandItem().is(weapon.getItem())
                        || caster.getOffhandItem().is(weapon.getItem())) {
                    what.run();
                }
            });
        }

        KitBolt bolt(Look look, double factor) {
            return new KitBolt(player, look, flavor)
                    .onHit((bolt, victim) -> hit(victim, factor, bolt.cameFrom(victim)));
        }

        void show(Fx what, double size, int ticks, int amount) {
            what.on(level(), player, size, ticks, amount);
        }

        void healed(double share) {
            Healing.heal(player, (float) (player.getMaxHealth() * share));
        }

        double random(double most) {
            return (player.getRandom().nextDouble() * 2.0 - 1.0) * most;
        }

        Vec3 ground(Vec3 at) {
            var hit = level().clip(new ClipContext(
                    at.add(0.0, 2.5, 0.0),
                    at.add(0.0, -6.0, 0.0),
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    player));
            return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
        }
    }

    private static final TagKey<EntityType<?>> MIGHTY = TagKey.create(Registries.ENTITY_TYPE, Pathkindled.id("mighty"));

    public static boolean isBoss(LivingEntity entity) {
        return entity.getType().is(MIGHTY) || entity.getType().is(Tags.EntityTypes.BOSSES);
    }

    public static final UltimateArts NIGHT_OF_BLADES = art("night_of_blades", 7, 0.9, Flavor.DARK)
            .gesture("blade_volley", Casts.WINDUP_TICKS)
            .begins(player -> Fx.NIGHT_GATHERS.on((ServerLevel) player.level(), player, 1.0, 12))
            .does(use -> {
                int count = 9 + use.extra();
                List<Set<UUID>> struck = List.of(new HashSet<>(), new HashSet<>(), new HashSet<>());
                Set<UUID> again = new HashSet<>();
                boolean[] stepped = {false};
                for (int index = 0; index < count; index++) {
                    KitBolt blade = use.bolt(Look.NIGHT_BLADE, 1.0)
                            .size(1.0)
                            .life(13)
                            .pierce(1)
                            .sharing(struck.get(index % 3))
                            .onHit((bolt, victim) -> {
                                if (use.hit(victim, 1.0) && use.second() && !stepped[0]) {
                                    stepped[0] = true;
                                    use.later(3, () -> stepBehind(use, victim));
                                }
                            });
                    if (use.first()) {
                        blade.onEnd((bolt, where) -> use.later(2, () -> {
                            Vec3 home = use.player()
                                    .getEyePosition()
                                    .add(0.0, -0.4, 0.0)
                                    .subtract(where);
                            KitBolt back = use.bolt(Look.NIGHT_BLADE, 0.6)
                                    .size(0.9)
                                    .life((int) Math.min(20.0, Math.ceil(home.length() / 1.7)))
                                    .pierce(9)
                                    .sharing(again)
                                    .homing(use.player());
                            back.setPos(where.add(home.normalize().scale(0.4)));
                            back.launch(home.normalize().scale(1.7));
                        }));
                    }
                    blade.setPos(AssassinAbilities.handPosition(use.player(), true));
                    blade.launch(Vec3.directionFromRotation(use.player().getXRot(), (float)
                                    (use.player().getYRot() + (index - (count - 1) / 2.0) * 6.5))
                            .scale(1.8));
                }
            });

    private static void stepBehind(Use use, LivingEntity victim) {
        if (!victim.isAlive() || use.player().isPassenger()) {
            return;
        }
        Vec3 from = use.player().position();
        Optional<Vec3> place = Dashes.placeBehind(use.player(), victim);
        if (place.isEmpty() || from.distanceToSqr(place.get()) > 26.0 * 26.0) {
            return;
        }
        Vec3 behind = place.get();
        Fx.NIGHT_STEP.at(use.level(), from, use.player().getYRot(), 1.0, 16);
        use.player().teleportTo(behind.x, behind.y, behind.z);
        use.player().lookAt(EntityAnchorArgument.Anchor.EYES, victim.getEyePosition());
        Fx.NIGHT_STEP.on(use.level(), use.player(), 1.0, 16);
        use.player()
                .getData(CharacterAttachments.KIT)
                .buff(use.player(), Pathkindled.id("night_step"), PathkindledAttributes.CRITICAL_CHANCE, 1.0, 40);
    }

    public static final UltimateArts MOONRISE = art("moonrise", 8, 2.2, Flavor.FROST)
            .gesture("crescent_cut", 3)
            .begins(Dashes::leaveSaddle)
            .does(use -> {
                Vec3 forward = use.forward();
                Set<UUID> cut = new HashSet<>();
                use.show(Fx.MOONRISE, 1.0, 20, 0);
                Rushes.run(
                        use.player(),
                        forward,
                        8.0 * use.reach(),
                        1.35,
                        (from, to, tick) -> cut(use, from, to, cut),
                        end -> {
                            cut(use, end, end.add(forward.scale(2.0)), cut);
                            moon(use, forward, 0.65);
                            if (use.first()) {
                                use.later(5, () -> moon(use, forward, -0.65));
                            }
                            if (use.second()) {
                                for (int index = 1; index < 8; index++) {
                                    moon(
                                            use,
                                            Vec3.directionFromRotation(
                                                    0.0F, use.player().getYRot() + index * 45.0F),
                                            0.45);
                                }
                            }
                        });
            });

    private static void cut(Use use, Vec3 from, Vec3 to, Set<UUID> cut) {
        Targeting.alongLine(use.player(), from.add(0.0, 0.9, 0.0), to.add(0.0, 0.9, 0.0), 1.6).stream()
                .filter(enemy -> cut.add(enemy.getUUID()))
                .forEach(enemy -> {
                    if (use.hit(enemy, 1.0)) {
                        Fx.CRESCENT_HIT.on(
                                use.level(), enemy, 1.0, 14, use.player().getYRot());
                    }
                });
    }

    private static void moon(Use use, Vec3 way, double factor) {
        double big = 1.5 * Math.sqrt(use.reach()), pace = 1.25;
        Vec3 from = use.player().position().add(0.0, 1.0, 0.0).add(way.scale(0.8));
        KitBolt wave = use.bolt(Look.MOON_WAVE, 0.0)
                .size(factor < 0.0 ? -big : big)
                .life(12)
                .pierce(200)
                .onHit((bolt, victim) -> {});
        wave.setPos(from);
        wave.launch(way.scale(pace));
        Set<UUID> cut = new HashSet<>();
        for (int tick = 1; tick <= 12; tick++) {
            Vec3 a = from.add(way.scale(pace * (tick - 1))), b = from.add(way.scale(pace * tick));
            use.later(tick, () -> {
                if (!wave.isRemoved()) {
                    Targeting.alongLine(use.player(), a, b, big * 1.05).stream()
                            .filter(enemy -> cut.add(enemy.getUUID()))
                            .forEach(enemy -> {
                                if (use.hit(enemy, Math.abs(factor))) {
                                    Fx.CRESCENT_HIT.on(
                                            use.level(),
                                            enemy,
                                            1.0,
                                            14,
                                            use.player().getYRot());
                                }
                            });
                }
            });
        }
    }

    private static final String OATH = "oath_guard";
    private static final Map<UUID, Use> OATHS = new HashMap<>();

    public static final UltimateArts JUDGEMENT = art("judgement_of_the_oath", 8, 3.2, Flavor.HOLY)
            .gesture("sword_guard", 0)
            .does(use -> {
                KitState state = use.player().getData(CharacterAttachments.KIT);
                state.start(OATH, use.player().tickCount, 20);
                OATHS.put(use.player().getUUID(), use);
                use.show(Fx.OATH_GUARD, 1.0, 20, 0);
                use.later(20, () -> {
                    if (OATHS.remove(use.player().getUUID(), use)) {
                        Vec3 at = Targeting.enemyInSight(use.player(), (float) (10.0 * use.reach()))
                                .map(LivingEntity::position)
                                .orElseGet(() -> use.ground(use.player()
                                        .position()
                                        .add(use.forward().scale(4.0))));
                        judge(use, at, 0.6);
                    }
                });
            });

    private static void shield(Player giver, Player friend, float strength, int ticks) {
        if (Barriers.grant(friend, strength, ticks, giver)) {
            Support.given(giver, friend, strength);
        }
    }

    private static void judge(Use use, Vec3 at, double factor) {
        Vfx.animate(use.player(), "sword_answer");
        fall(use, at, factor);
        if (use.second()) {
            List<LivingEntity> others = new ArrayList<>(use.around(12.0 * use.reach()));
            others.removeIf(enemy -> enemy.position().distanceToSqr(at) < 2.0);
            for (int index = 0; index < 2; index++) {
                Vec3 next = index < others.size()
                        ? others.get(index).position()
                        : use.ground(at.add(use.random(3.5), 0.0, use.random(3.5)));
                use.later(6 + 6 * index, () -> fall(use, next, factor * 0.6));
            }
        }
        if (use.first()) {
            Healing.playersIn(use.level(), use.player().position(), 9.0).stream()
                    .filter(Healing::canReceive)
                    .forEach(friend -> {
                        Support.given(use.player(), friend, Healing.heal(friend, friend.getMaxHealth() * 0.10F));
                        shield(use.player(), friend, friend.getMaxHealth() * 0.15F, 120);
                    });
        }
    }

    private static void fall(Use use, Vec3 at, double factor) {
        double radius = 3.5 * use.reach();
        Fx.OATH_JUDGEMENT.at(use.level(), at, use.player().getYRot(), radius, 38);
        use.later(8, () -> use.near(at, radius).forEach(enemy -> {
            if (use.hit(enemy, factor)) {
                Controls.stun(enemy, 20, use.player());
            }
        }));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        Use use = OATHS.get(player.getUUID());
        DamageSource source = event.getSource();
        if (use == null
                || use.player() != player
                || !player.getData(CharacterAttachments.KIT).active(OATH, player.tickCount)
                || source.getEntity() == null
                || source.getEntity() == player
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        event.setCanceled(true);
        if (OATHS.remove(player.getUUID(), use)) {
            LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
            Fx.SWORD_TURNS.between(use.level(), player, attacker == null ? player : attacker, 1.0, 12, 0);
            KitEvents.onParry(player, attacker);
            use.later(
                    1,
                    () -> judge(
                            use,
                            attacker != null && attacker.distanceTo(player) < 40.0F
                                    ? attacker.position()
                                    : player.position().add(use.forward().scale(3.0)),
                            1.0));
        }
    }

    public static final UltimateArts THUNDERFALL = art("thunderfall", 8, 2.0, Flavor.STORM)
            .gesture("axe_throw", 7)
            .does(use -> {
                use.show(Fx.AXE_THROW, 1.0, 8, 0);
                boolean[] called = {false};
                use.bolt(Look.AXE, 1.0)
                        .carries(use.weapon())
                        .size(1.15)
                        .life(20)
                        .pierce(2)
                        .onHit((bolt, victim) -> {
                            if (use.hit(victim, 1.0)) {
                                Dots.sunder(victim, 0.25, 100);
                            }
                            if (!called[0]) {
                                called[0] = true;
                                thunder(use, victim);
                            }
                        })
                        .onEnd((bolt, where) -> {
                            if (bolt.tickCount <= 10) {
                                Fx.AXE_RETURNS.from(
                                        use.level(),
                                        use.player(),
                                        where,
                                        use.player().getYRot(),
                                        1.0,
                                        Math.max(4, 14 - bolt.tickCount));
                            }
                        })
                        .shoot(use.player(), 1.7, 0.0);
            });

    private static void thunder(Use use, LivingEntity victim) {
        Fx.THUNDER_STRIKE.at(use.level(), victim.position(), use.player().getYRot(), 1.0, 24);
        LivingEntity last = victim;
        for (LivingEntity next : Targeting.nearest(use.player(), victim, 7.5, 5 + use.extra())) {
            LivingEntity from = last;
            Fx.ULTIMATE_CHAIN.between(
                    use.level(), from, next, 1.0, 12, use.kind().color());
            use.hit(next, 0.5);
            if (use.second()) {
                Controls.stun(next, 20, use.player());
            }
            last = next;
        }
        if (use.second()) {
            Controls.stun(victim, 20, use.player());
        }
        if (use.first()) {
            Vec3 middle = victim.position();
            for (int index = 1; index <= 5; index++) {
                use.later(index * 14, () -> {
                    List<LivingEntity> below = use.near(middle, 7.0);
                    Vec3 at = below.isEmpty()
                            ? use.ground(middle.add(use.random(4.0), 0.0, use.random(4.0)))
                            : below.get(use.player().getRandom().nextInt(below.size()))
                                    .position();
                    Fx.THUNDER_STRIKE.at(use.level(), at, 0.0F, 0.8, 20);
                    use.near(at, 1.8).forEach(enemy -> use.hit(enemy, 0.4));
                });
            }
        }
    }

    private static final String JADE = "jade_skin";

    public static final UltimateArts TITANS_FIST = art("titans_fist", 7, 2.6, Flavor.EARTH)
            .gesture(player -> WeaponArts.isPair(player) ? "rushing_fist_pair" : "rushing_fist", 3)
            .begins(Dashes::leaveSaddle)
            .does(use -> {
                double free = Dashes.toEnemy(use.player(), use.forward(), 5.0);
                use.show(Fx.RUSHING_FIST, 1.0, 9, 0);
                Runnable blow = () -> {
                    double range = 5.5 * use.reach();
                    use.show(Fx.TITAN_FIST, range, 20, 0);
                    use.front(range, 110).forEach(enemy -> {
                        if (use.hit(enemy, 1.0)) {
                            Controls.stun(enemy, 30, use.player());
                            Cast.push(enemy, use.player().position(), 4.0);
                        }
                    });
                    if (use.first()) {
                        use.later(12, () -> {
                            Fx.TITAN_SLAM.at(
                                    use.level(),
                                    use.player().position(),
                                    use.player().getYRot(),
                                    5.0 * use.reach(),
                                    34);
                            use.around(5.0 * use.reach()).forEach(enemy -> use.hit(enemy, 0.7));
                        });
                    }
                    if (use.second()) {
                        use.player().getData(CharacterAttachments.KIT).guard(JADE, 0.35, use.player().tickCount + 80);
                        use.show(Fx.JADE_SKIN, 1.0, 80, 0);
                    }
                };
                if (free < 0.3) {
                    use.later(3, blow);
                } else {
                    Rushes.run(use.player(), use.forward(), free, 1.3, (from, to, tick) -> {}, end -> blow.run());
                }
            });

    public static final UltimateArts WYRMFIRE = art("wyrmfire", 10, 1.6, Flavor.FIRE)
            .gesture("great_sweep", 6)
            .does(use -> {
                double radius = 6.0 * use.reach();
                double[] angles = WeaponArts.sweepAngles();
                use.show(Fx.WYRM_SWEEP, radius, 30, 0);
                Set<UUID> struck = new HashSet<>();
                for (int step = 1; step < angles.length; step++) {
                    double from = angles[step - 1], to = angles[step];
                    use.later(step, () -> use.around(radius).stream()
                            .filter(enemy -> !struck.contains(enemy.getUUID())
                                    && WeaponArts.swept(
                                            use.player(),
                                            enemy,
                                            use.player().getYRot() + from,
                                            use.player().getYRot() + to))
                            .forEach(enemy -> {
                                struck.add(enemy.getUUID());
                                if (use.hit(enemy, 1.0)) {
                                    burn(use, enemy);
                                    Cast.push(enemy, use.player().position(), 1.0);
                                }
                            }));
                }
                use.later(angles.length + 1, () -> breath(use));
                if (use.first()) {
                    use.later(angles.length + 13, () -> breath(use));
                }
                if (use.second()) {
                    Vec3 middle = use.player().position();
                    Fx.WYRM_EMBERS.at(use.level(), middle, use.player().getYRot(), radius * 0.85, 110);
                    for (int index = 1; index <= 5; index++) {
                        use.later(index * 20, () -> use.near(middle, radius * 0.85)
                                .forEach(enemy -> {
                                    use.hit(enemy, 0.15);
                                    burn(use, enemy);
                                }));
                    }
                }
            });

    private static void burn(Use use, LivingEntity enemy) {
        Dots.apply(enemy, Dots.Kind.BURN, use.player(), use.damage() * 0.12F, 80);
    }

    private static void breath(Use use) {
        double range = 9.0 * use.reach();
        use.show(Fx.WYRM_BREATH, range, 24, 0);
        for (int index = 0; index < 3; index++) {
            double near = range * index / 3.0, far = range * (index + 1) / 3.0;
            use.later(2 + 2 * index, () -> use.front(far, 70).stream()
                    .filter(enemy -> enemy.distanceTo(use.player()) >= near - 0.5)
                    .forEach(enemy -> {
                        if (use.hit(enemy, 0.6)) {
                            burn(use, enemy);
                        }
                    }));
        }
    }

    public static final UltimateArts SUNDERED_EARTH = art("sundered_earth", 11, 2.6, Flavor.BLOOD)
            .gesture("executioner", 8)
            .does(use -> {
                Set<UUID> struck = new HashSet<>();
                for (int turn = use.first() ? -1 : 0; turn <= (use.first() ? 1 : 0); turn++) {
                    Vec3 way = Vec3.directionFromRotation(0.0F, use.player().getYRot() + turn * 28.0F),
                            from = use.player().position(),
                            to = from.add(way.scale(12.0 * use.reach()));
                    Fx.WORLD_SPLIT.line(use.level(), from.add(way.scale(0.8)), use.ground(to), 1.6, 52);
                    for (int part = 0; part < 4; part++) {
                        Vec3 a = from.lerp(to, part / 4.0), b = from.lerp(to, (part + 1) / 4.0);
                        use.later(
                                part * 2,
                                () ->
                                        Targeting.alongLine(
                                                        use.player(), a.add(0.0, 0.9, 0.0), b.add(0.0, 0.9, 0.0), 2.0)
                                                .stream()
                                                .filter(enemy -> struck.add(enemy.getUUID()))
                                                .forEach(enemy -> cleave(use, enemy)));
                    }
                }
            });

    private static void cleave(Use use, LivingEntity enemy) {
        float share = enemy.getHealth() / enemy.getMaxHealth();
        if (use.second() && share < 0.20F && !isBoss(enemy) && !(enemy instanceof Player)) {
            use.hit(enemy, 1.0 + 20.0 * enemy.getMaxHealth() / Math.max(1.0F, use.damage()));
        } else if (use.hit(enemy, share < 0.35F ? 1.8 : 1.0)) {
            Controls.stun(enemy, 12, use.player());
        }
        Fx.EXECUTIONER_HIT.on(use.level(), enemy, 1.0, 16, use.player().getYRot(), share < 0.35F ? 1 : 0);
    }

    private static final String MAGMA = "magma_mail";

    public static final UltimateArts ERUPTION = art("eruption", 12, 2.2, Flavor.FIRE)
            .gesture("ground_slam", 8)
            .does(use -> {
                erupt(use, 1.0);
                if (use.first()) {
                    use.later(30, () -> erupt(use, 0.6));
                }
                if (use.second()) {
                    KitState state = use.player().getData(CharacterAttachments.KIT);
                    state.start(MAGMA, use.player().tickCount, 120);
                    state.guard(MAGMA, 0.20, use.player().tickCount + 120);
                    use.show(Fx.MAGMA_MAIL, 1.0, 120, 0);
                }
            });

    private static void erupt(Use use, double factor) {
        double radius = 7.0 * use.reach();
        Vec3 middle = use.player().position();
        Fx.FORGE_ERUPTION.at(use.level(), middle, use.player().getYRot(), radius, 50);
        for (int ring = 0; ring < 3; ring++) {
            double near = radius * ring / 3.0, far = radius * (ring + 1) / 3.0;
            use.later(ring * 4, () -> use.near(middle, far).stream()
                    .filter(enemy -> enemy.position().distanceTo(middle) >= near - 0.4 || near == 0.0)
                    .forEach(enemy -> {
                        if (use.hit(enemy, factor)) {
                            Controls.slow(enemy, 0.60, 60);
                            burn(use, enemy);
                            enemy.push(0.0, 0.42, 0.0);
                            enemy.hurtMarked = true;
                        }
                    }));
        }
    }

    public static void answered(Player bearer, LivingEntity attacker) {
        if (bearer.getData(CharacterAttachments.KIT).active(MAGMA, bearer.tickCount)) {
            Dots.apply(attacker, Dots.Kind.BURN, bearer, 3.0F, 80);
        }
    }

    public static final UltimateArts HEAVENS_LANCE = art("heavens_lance", 9, 1.8, Flavor.WIND)
            .gesture("impale", 3)
            .does(use -> {
                int thrusts = 6 + use.extra();
                for (int index = 0; index < thrusts; index++) {
                    int number = index;
                    use.later(index * 3, () -> {
                        if (number == 4) {
                            Vfx.animate(use.player(), "impale");
                        }
                        Vec3 from = use.player().getEyePosition().add(0.0, -0.5, 0.0),
                                to = from.add(use.player().getLookAngle().scale(7.5 * use.reach()));
                        use.show(Fx.HEAVEN_THRUST, 7.5 * use.reach(), 9, number);
                        Targeting.alongLine(use.player(), from, to, 0.6).stream()
                                .filter(use.player()::hasLineOfSight)
                                .forEach(enemy -> {
                                    if (use.hit(enemy, 0.3)) {
                                        Fx.IMPALE_HIT.on(
                                                use.level(),
                                                enemy,
                                                1.0,
                                                9,
                                                use.player().getYRot(),
                                                number % 3);
                                    }
                                });
                    });
                }
                use.later(thrusts * 3 + 2, () -> {
                    for (int turn = use.first() ? -1 : 0; turn <= (use.first() ? 1 : 0); turn++) {
                        Vec3
                                way =
                                        Vec3.directionFromRotation(
                                                use.player().getXRot(),
                                                use.player().getYRot() + turn * 14.0F),
                                from = use.player().getEyePosition().add(0.0, -0.4, 0.0);
                        Vec3 to = use.level()
                                .clip(new ClipContext(
                                        from,
                                        from.add(way.scale(18.0 * use.reach())),
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        use.player()))
                                .getLocation();
                        Fx.SKY_LANCE.line(use.level(), from.add(way.scale(0.8)), to, 1.0, 22);
                        List<LivingEntity> met = Targeting.alongLine(use.player(), from, to, 1.0);
                        met.forEach(enemy -> use.hit(enemy, 1.0));
                        if (use.second() && turn == 0) {
                            Vec3 below =
                                    use.ground(met.isEmpty() ? to : met.get(0).position());
                            Fx.SKY_FALLS.at(use.level(), below, use.player().getYRot(), 4.0 * use.reach(), 34);
                            use.later(
                                    12, () -> use.near(below, 4.0 * use.reach()).forEach(enemy -> use.hit(enemy, 0.8)));
                        }
                    }
                });
            });

    public static final UltimateArts HARVEST_OF_SOULS = art("harvest_of_souls", 10, 1.9, Flavor.DARK)
            .gesture("reap", 7)
            .does(use -> {
                harvest(use, 1.0);
                if (use.first()) {
                    use.later(22, () -> harvest(use, 0.6));
                }
            });

    private static void harvest(Use use, double factor) {
        double radius = 7.0 * use.reach();
        use.show(Fx.SOUL_HARVEST, radius, 30, 0);
        List<LivingEntity> reaped = new ArrayList<>();
        for (LivingEntity enemy : use.around(radius)) {
            if (use.hit(enemy, factor)) {
                reaped.add(enemy);
                Fx.SOUL_RETURNS.between(use.level(), enemy, use.player(), 1.0, 24, 0);
                Cast.push(enemy, use.player().position(), -3.0);
            }
        }
        use.healed(Math.min(0.20, 0.02 * reaped.size()));
        if (use.second() && !reaped.isEmpty()) {
            Barriers.grant(
                    use.player(),
                    use.player().getMaxHealth() * Math.min(0.30F, 0.03F * reaped.size()),
                    160,
                    use.player());
        }
        use.later(14, () -> reaped.forEach(enemy -> use.hit(enemy, 0.4 * factor)));
    }

    public static final UltimateArts SONG_OF_THORNS = art("song_of_thorns", 8, 1.6, Flavor.HUNT)
            .gesture("fan_shot", 4)
            .does(use -> {
                thorns(use, 1.0);
                if (use.first()) {
                    use.later(8, () -> thorns(use, 0.6));
                }
            });

    private static void thorns(Use use, double factor) {
        use.show(Fx.THORN_SONG, 1.0, 12, 0);
        Set<UUID> struck = new HashSet<>();
        int count = 7 + use.extra();
        for (int index = 0; index < count; index++) {
            use.bolt(Look.THORN_ARROW, factor)
                    .size(1.0)
                    .life(18)
                    .sharing(struck)
                    .onHit((bolt, victim) -> {
                        if (use.hit(victim, factor)) {
                            Controls.root(victim, 30, use.player());
                            Afflictions.applyBleed(victim, use.player());
                            Fx.THORN_ROOTS.on(use.level(), victim, 1.0, 40);
                            if (use.second()) {
                                use.later(20, () -> {
                                    Fx.THORN_BURST.at(use.level(), victim.position(), 0.0F, 3.0, 22);
                                    use.near(victim.position(), 3.0).forEach(enemy -> use.hit(enemy, 0.5));
                                });
                            }
                        }
                    })
                    .shoot(use.player(), 2.3, (index - (count - 1) / 2.0) * 7.5);
        }
    }

    public static final UltimateArts FALLING_STARS = art("falling_stars", 10, 2.0, Flavor.STORM)
            .gesture("far_shot", 8)
            .does(use -> {
                use.show(Fx.FAR_SHOT, 1.0, 12, 0);
                Vec3 start = use.player().position();
                boolean[] called = {false};
                Consumer<Vec3> stars = where -> {
                    if (called[0]) {
                        return;
                    }
                    called[0] = true;
                    Vec3 below = use.ground(where);
                    if (use.second()) {
                        star(use, below, 6.0 * use.reach(), 1.6, 16);
                        return;
                    }
                    int count = 5 + use.extra();
                    for (int index = 0; index < count; index++) {
                        List<LivingEntity> near = use.near(below, 5.0 * use.reach());
                        Vec3 at = index < near.size()
                                ? near.get(index).position()
                                : use.ground(
                                        below.add(use.random(3.5 * use.reach()), 0.0, use.random(3.5 * use.reach())));
                        use.later(index * 3, () -> star(use, at, 2.2, 0.4, 9));
                    }
                    if (use.first()) {
                        Vec3 way = below.subtract(start).multiply(1.0, 0.0, 1.0);
                        for (int index = 1; index <= 5; index++) {
                            Vec3 at = use.ground(
                                    start.add(way.scale(index / 6.0)).add(use.random(1.0), 0.0, use.random(1.0)));
                            use.later(2 + index * 2, () -> star(use, at, 2.2, 0.4, 9));
                        }
                    }
                };
                use.bolt(Look.STAR_ARROW, 1.0)
                        .size(1.1)
                        .life(24)
                        .pierce(8)
                        .onHit((bolt, victim) -> {
                            if (use.hit(victim, 1.0)) {
                                Fx.FAR_SHOT_HIT.on(
                                        use.level(),
                                        victim,
                                        1.0,
                                        12,
                                        use.player().getYRot());
                            }
                            stars.accept(victim.position());
                        })
                        .onEnd((bolt, where) -> stars.accept(where))
                        .shoot(use.player(), 3.4, 0.0);
            });

    private static void star(Use use, Vec3 at, double radius, double factor, int falls) {
        Fx.STAR_FALL.at(use.level(), at, use.player().getYRot(), radius, falls + 26, falls);
        use.later(falls, () -> use.near(at, radius).forEach(enemy -> use.hit(enemy, factor)));
    }

    public static final UltimateArts THE_SWARM = art("the_swarm", 11, 0.55, Flavor.HUNT)
            .gesture("bolt_storm", 2)
            .does(use -> {
                int count = 14 + use.extra();
                for (int index = 0; index < count; index++) {
                    int number = index;
                    use.later(index * 2, () -> {
                        if (number % 7 == 0) {
                            use.show(Fx.SWARM_RISES, 1.0, 16, number);
                        }
                        List<LivingEntity> prey = use.front(22.0, 120);
                        KitBolt scarab = use.bolt(Look.SCARAB, 1.0)
                                .size(0.9)
                                .life(42)
                                .onHit((bolt, victim) -> {
                                    if (use.hit(victim, 1.0, bolt.cameFrom(victim)) && use.second()) {
                                        use.healed(0.006);
                                    }
                                })
                                .onEnd((bolt, where) -> {
                                    if (use.first()) {
                                        Fx.SCARAB_BURSTS.at(use.level(), where, bolt.getYRot(), 2.0, 16);
                                        use.near(where, 2.0).forEach(enemy -> use.hit(enemy, 0.5));
                                    }
                                });
                        if (!prey.isEmpty()) {
                            scarab.homing(prey.get(number % prey.size()));
                        }
                        scarab.shoot(use.player(), 1.15, use.random(26.0));
                    });
                }
            });

    public static final UltimateArts SIEGE_SHOT = art("siege_shot", 12, 2.0, Flavor.FIRE)
            .gesture("blasting_bolt", 5)
            .does(use -> {
                use.show(Fx.SIEGE_SHOT, 1.0, 20, 0);
                use.bolt(Look.SIEGE_BALL, 1.0)
                        .size(1.0)
                        .life(32)
                        .onHit((bolt, victim) -> {})
                        .onEnd((bolt, where) -> {
                            if (use.second()) {
                                Fx.SIEGE_PULL.at(use.level(), where, bolt.getYRot(), 8.0, 12);
                                use.near(where, 8.5).forEach(enemy -> Cast.push(enemy, where, -4.0));
                                use.later(9, () -> siege(use, where));
                            } else {
                                siege(use, where);
                            }
                        })
                        .shoot(use.player(), 2.2, 0.0);
            });

    private static void siege(Use use, Vec3 where) {
        double radius = 5.5 * use.reach();
        Fx.SIEGE_BLAST.at(use.level(), where, use.player().getYRot(), radius, 54);
        use.near(where, radius).forEach(enemy -> {
            if (use.hit(enemy, 1.0)) {
                Controls.stun(enemy, 12, use.player());
                burn(use, enemy);
            }
        });
        int shells = use.first() ? 7 : 3;
        for (int index = 0; index < shells; index++) {
            double angle = index * 2.4;
            Vec3 at = use.ground(where.add(Math.cos(angle) * radius * 0.7, 0.0, Math.sin(angle) * radius * 0.7));
            use.later(9 + index * 4, () -> {
                Fx.BLAST.at(use.level(), at, 0.0F, 2.6, 36);
                use.near(at, 2.6).forEach(enemy -> use.hit(enemy, 0.35));
            });
        }
    }

    public static final UltimateArts TURN_OF_THE_WORLD = art("turn_of_the_world", 10, 2.2, Flavor.STORM)
            .gesture("arcane_burst", 6)
            .does(use -> {
                double radius = 7.0 * use.reach();
                use.show(Fx.WORLD_TURNS, radius, 40, 0);
                for (int index = 0; index < 3; index++) {
                    use.later(index * 4, () -> use.around(radius + 2.0)
                            .forEach(enemy -> Cast.push(enemy, use.player().position(), -1.6)));
                }
                use.later(13, () -> burst(use, radius, 1.0));
                if (use.first()) {
                    use.later(25, () -> {
                        Fx.ARCANE_BURST.at(
                                use.level(),
                                use.player().position(),
                                use.player().getYRot(),
                                radius,
                                24);
                        burst(use, radius, 0.6);
                    });
                }
            });

    private static void burst(Use use, double radius, double factor) {
        use.around(radius).forEach(enemy -> {
            if (use.hit(enemy, factor)) {
                if (use.second()) {
                    Controls.stun(enemy, 40, use.player());
                } else {
                    Cast.push(enemy, use.player().position(), 3.5);
                }
            }
        });
    }

    public static final UltimateArts UNWRITTEN_VERDICT = art("unwritten_verdict", 9, 0.6, Flavor.SPIRIT)
            .gesture("page_storm", 6)
            .does(use -> {
                use.show(Fx.VERDICT_OPENS, 1.0, 30, 0);
                List<LivingEntity> prey = use.front(20.0, 100).stream()
                        .sorted(Comparator.comparingDouble(use.player()::distanceToSqr))
                        .toList();
                int count = 9 + use.extra();
                for (int index = 0; index < count; index++) {
                    int number = index;
                    use.later(index * 2, () -> {
                        KitBolt page =
                                use.bolt(Look.VERDICT_PAGE, 1.0).size(1.0).life(38);
                        if (!prey.isEmpty()) {
                            page.homing(prey.get(number % prey.size()));
                        }
                        page.shoot(use.player(), 1.0, (number % 3 - 1) * 26.0);
                    });
                }
                prey.stream()
                        .limit(use.first() ? 6 : 1)
                        .forEach(target -> use.later(24, () -> {
                            if (!target.isAlive()) {
                                return;
                            }
                            Fx.VERDICT_SEAL.on(use.level(), target, 2.6, 36);
                            use.later(16, () -> {
                                float left = target.getHealth();
                                use.near(target.position(), 2.6).forEach(enemy -> use.hit(enemy, 2.3));
                                if (use.second() && target.isAlive()) {
                                    use.hit(
                                            target,
                                            Math.min(60.0F, left * (isBoss(target) ? 0.02F : 0.08F))
                                                    / Math.max(1.0F, use.damage()));
                                }
                            });
                        }));
            });

    public static final UltimateArts KINGS_TRIBUTE = art("kings_tribute", 10, 1.8, Flavor.DARK)
            .gesture("soul_drain", 6)
            .asks(player -> !Targeting.enemiesInCone(player, 18.0, 100).isEmpty())
            .does(use -> {
                use.show(Fx.KING_RISES, 1.0, 36, 0);
                tribute(use, 1.0);
                if (use.first()) {
                    use.later(18, () -> tribute(use, 0.6));
                }
            });

    private static void tribute(Use use, double factor) {
        use.front(18.0 * use.reach(), 100).stream()
                .sorted(Comparator.comparingDouble(use.player()::distanceToSqr))
                .limit(5 + use.extra())
                .forEach(enemy -> {
                    Fx.TRIBUTE_PAID.between(use.level(), enemy, use.player(), 1.0, 26, 0);
                    if (use.hit(enemy, factor, use.player().position())) {
                        use.healed(0.03);
                        if (use.second()) {
                            Controls.root(enemy, 40, use.player());
                            Afflictions.applyWeakness(enemy, 100, 0.30F, use.player());
                        }
                    }
                });
    }

    public static final UltimateArts DAYBREAK =
            art("daybreak", 5, 0.9, Flavor.HOLY).asks(player -> false);

    static void dawn(Player healer, Player target, ItemStack stack) {
        Use use = DAYBREAK.use(healer, stack);
        double radius = 8.0 * use.reach();
        Fx.DAWN_RISES.at(use.level(), target.position(), healer.getYRot(), radius, 60);
        double share = 3.0 * (1.0 + use.kind().value(use.data(), Boon.ART_POWER)),
                shield = use.kind().value(use.data(), Boon.ART_SHIELD);
        List<Player> friends = Healing.playersIn(use.level(), target.position(), radius).stream()
                .filter(Healing::canReceive)
                .toList();
        for (Player friend : friends) {
            Healing.heal(healer, friend, share);
            if (shield > 0.0) {
                shield(healer, friend, (float) (friend.getMaxHealth() * shield), 160);
            }
            Fx.by(healer, () -> Fx.MENDED.on(use.level(), friend, 1.0, 26));
        }
        if (use.first()) {
            for (int index = 1; index <= 6; index++) {
                use.later(index * 20, () -> friends.stream()
                        .filter(Healing::canReceive)
                        .forEach(friend -> Healing.heal(healer, friend, share * 0.12)));
            }
        }
        use.near(target.position(), radius)
                .forEach(enemy ->
                        use.hit(enemy, (use.second() ? 3.0 : 1.0) * (enemy.isInvertedHealAndHarm() ? 1.5 : 1.0)));
    }

    public static final UltimateArts THE_GATE_STANDS =
            art("the_gate_stands", 8, 14.0, Flavor.STEEL).asks(player -> false);
    static final int GATE_WINDOW = 26;

    static void gate(Player bearer, ItemStack stack, LivingEntity attacker, float blocked) {
        Use use = THE_GATE_STANDS.use(bearer, stack);
        double radius = 5.0 * use.reach();
        AbilityParameters parameters = THE_GATE_STANDS.baseParameters(bearer, stack);
        WeaponAbilities.start(bearer, THE_GATE_STANDS, parameters.cooldownTicks);
        Vfx.animate(
                bearer, bearer.getUsedItemHand() == InteractionHand.MAIN_HAND ? "shield_parry_main" : "shield_parry");
        use.show(Fx.GATE_STANDS, radius, 44, 0);
        use.around(radius).forEach(enemy -> {
            if (use.hit(enemy, 1.0)) {
                Controls.stun(enemy, 30, bearer);
                Cast.push(enemy, bearer.position(), 3.0);
            }
        });
        if (use.second() && attacker != null) {
            use.hit(attacker, 2.0 * blocked / Math.max(1.0F, use.damage()));
        }
        if (use.first()) {
            Healing.playersIn(use.level(), bearer.position(), 9.0).stream()
                    .filter(Healing::canReceive)
                    .forEach(friend -> shield(bearer, friend, friend.getMaxHealth() * 0.20F, 160));
        }
        THE_GATE_STANDS.gives(use);
    }

    public static final UltimateArts FALL_OF_THE_CROWN = art("fall_of_the_crown", 10, 2.8, Flavor.HOLY)
            .gesture("axe_throw", 7)
            .does(use -> {
                List<LivingEntity> sight = new ArrayList<>(use.front(14.0 * use.reach(), 90));
                sight.sort(
                        Comparator.comparingDouble(LivingEntity::getMaxHealth).reversed());
                LivingEntity first = Targeting.enemyInSight(use.player(), (float) (14.0 * use.reach()))
                        .orElse(sight.isEmpty() ? null : sight.get(0));
                crown(
                        use,
                        first == null
                                ? use.ground(use.player()
                                        .position()
                                        .add(use.forward().scale(5.0)))
                                : first.position(),
                        first,
                        1.0);
                if (use.first()) {
                    sight.stream()
                            .filter(enemy -> enemy != first)
                            .limit(2)
                            .forEach(enemy -> crown(use, enemy.position(), enemy, 0.6));
                }
            });

    private static void crown(Use use, Vec3 at, LivingEntity target, double factor) {
        double radius = 3.5 * use.reach();
        if (target == null) {
            Fx.CROWN_FALLS.at(use.level(), at, use.player().getYRot(), radius, 46);
        } else {
            Fx.CROWN_FALLS.on(use.level(), target, radius, 46, use.player().getYRot());
        }
        use.later(13, () -> {
            Vec3 middle = target != null ? target.position() : at;
            use.near(middle, radius).forEach(enemy -> {
                double more = use.second() && enemy == target
                        ? Math.min(80.0, (enemy.getMaxHealth() - enemy.getHealth()) * (isBoss(enemy) ? 0.03 : 0.12))
                                / Math.max(1.0F, use.damage())
                        : 0.0;
                if (use.hit(enemy, factor + more)) {
                    Dots.expose(enemy, 0.15, 100);
                    Controls.stun(enemy, 15, use.player());
                }
            });
        });
    }

    private final ResourceLocation id;
    private final int cooldownTicks;
    private final double share;
    private final Flavor flavor;
    private Function<Player, String> motion;
    private int windup;
    private Consumer<Player> begin = player -> {};
    private Consumer<Use> action = use -> {};
    private Predicate<Player> possible = player -> true;

    private UltimateArts(String name, double seconds, double share, Flavor flavor) {
        this.id = Pathkindled.id(name);
        this.cooldownTicks = (int) Math.round(seconds * 20.0);
        this.share = share;
        this.flavor = flavor;
    }

    private static UltimateArts art(String name, double seconds, double share, Flavor flavor) {
        return new UltimateArts(name, seconds, share, flavor);
    }

    private UltimateArts gesture(String motion, int windup) {
        return gesture(player -> motion, windup);
    }

    private UltimateArts gesture(Function<Player, String> motion, int windup) {
        this.motion = motion;
        this.windup = windup;
        return this;
    }

    private UltimateArts begins(Consumer<Player> begin) {
        this.begin = begin;
        return this;
    }

    private UltimateArts asks(Predicate<Player> possible) {
        this.possible = possible;
        return this;
    }

    private UltimateArts does(Consumer<Use> action) {
        this.action = action;
        return this;
    }

    public int windup() {
        return windup;
    }

    public int cooldownTicks() {
        return cooldownTicks;
    }

    @Override
    public ResourceLocation id() {
        return id;
    }

    @Override
    public boolean swings() {
        return false;
    }

    private Use use(Player player, ItemStack weapon) {
        return use(player, weapon, baseParameters(player, weapon).damage);
    }

    private Use use(Player player, ItemStack weapon, float damage) {
        Ultimate kind = ((PathkindledWeapon) weapon.getItem()).ultimate();
        UltimateData data = UltimateData.get(weapon);
        return new Use(player, weapon.copy(), kind, data, damage, flavor, 1.0 + kind.value(data, Boon.ART_REACH), (int)
                kind.value(data, Boon.ART_COUNT));
    }

    private void gives(Use use) {
        double heals = use.kind().value(use.data(), Boon.ART_HEAL),
                shields = use.kind().value(use.data(), Boon.ART_SHIELD);
        if (heals > 0.0) {
            use.healed(heals);
        }
        if (shields > 0.0) {
            Barriers.grant(use.player(), (float) (use.player().getMaxHealth() * shields), 120, use.player());
        }
    }

    @Override
    public AbilityParameters baseParameters(Player player, ItemStack weapon) {
        AbilityParameters parameters = new AbilityParameters();
        PathkindledWeapon item = (PathkindledWeapon) weapon.getItem();
        Ultimate kind = item.ultimate();
        UltimateData data = UltimateData.get(weapon);
        double strength =
                switch (item.family().style()) {
                    case CASTING -> Powers.spell(player);
                    case SHIELD -> kind.raised(weapon);
                    default -> item.power(weapon);
                };
        parameters.cooldownTicks = (int) Math.round(cooldownTicks * (1.0 - kind.value(data, Boon.ART_COOLDOWN)));
        parameters.damage = (float) (share * strength * (1.0 + kind.value(data, Boon.ART_POWER)));
        return parameters;
    }

    @Override
    public boolean perform(Player player, ItemStack weapon, AbilityParameters parameters) {
        if (!possible.test(player)) {
            return false;
        }
        if (motion != null) {
            Vfx.animate(player, motion.apply(player));
        }
        begin.accept(player);
        Use use = use(player, weapon, parameters.damage);
        gives(use);
        if (windup == 0) {
            action.accept(use);
        } else {
            Casts.schedule(player, windup, caster -> action.accept(use));
        }
        return true;
    }
}
