package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.kit.Cast;
import com.pathkindled.kit.Dots;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitBolt;
import com.pathkindled.kit.KitBolt.Look;
import com.pathkindled.kit.Vfx;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class WeaponArts implements WeaponAbility {
    private record Use(Player player, ItemStack weapon, float damage, Flavor flavor) {
        ServerLevel level() {
            return (ServerLevel) player.level();
        }

        Vec3 forward() {
            return Vec3.directionFromRotation(0.0F, player.getYRot());
        }

        boolean hit(LivingEntity victim, double factor) {
            return hit(victim, factor, null);
        }

        boolean hit(LivingEntity victim, double factor, Vec3 from) {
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

        void later(int ticks, Runnable what) {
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

        void mark(Fx what, LivingEntity victim, int ticks, int amount) {
            what.on(level(), victim, 1.0, ticks, player.getYRot(), amount);
        }
    }

    private static final double CUT_RUN = 4.5, CUT_SPEED = 1.15;

    public static final WeaponArts CRESCENT_CUT = art("crescent_cut", 7, 1.1, Flavor.STEEL)
            .gesture("crescent_cut", 3)
            .begins(Dashes::leaveSaddle)
            .does(use -> {
                Vec3 forward = use.forward();
                Set<UUID> cut = new HashSet<>();
                use.show(Fx.CRESCENT_CUT, 1.0, 16, 0);
                Rushes.run(
                        use.player(),
                        forward,
                        CUT_RUN,
                        CUT_SPEED,
                        (from, to, tick) -> cut(use, from, to, cut),
                        end -> cut(use, end, end.add(forward.scale(1.5)), cut));
            });

    private static void cut(Use use, Vec3 from, Vec3 to, Set<UUID> cut) {
        Vec3 a = from.add(0.0, 0.9, 0.0), b = to.add(0.0, 0.9, 0.0);
        Targeting.enemiesAround(use.player(), a.lerp(b, 0.5), a.distanceTo(b) / 2.0 + 2.2).stream()
                .filter(enemy -> !cut.contains(enemy.getUUID())
                        && (enemy.getBoundingBox().inflate(1.2).contains(a)
                                || enemy.getBoundingBox()
                                        .inflate(1.2)
                                        .clip(a, b)
                                        .isPresent()))
                .filter(use.player()::hasLineOfSight)
                .forEach(enemy -> {
                    cut.add(enemy.getUUID());
                    if (use.hit(enemy, 1.0)) {
                        use.mark(Fx.CRESCENT_HIT, enemy, 14, 0);
                    }
                });
    }

    private static final int AXE_BACK = 14, AXE_NEAR = 9;

    public static final WeaponArts AXE_THROW = art("axe_throw", 8, 0.9, Flavor.STEEL)
            .gesture("axe_throw", 7)
            .does(use -> {
                use.show(Fx.AXE_THROW, 1.0, 8, 0);
                use.bolt(Look.AXE, 1.0)
                        .carries(use.weapon())
                        .size(1.0)
                        .life(18)
                        .onHit((bolt, victim) -> {
                            if (use.hit(victim, 1.0)) {
                                Dots.sunder(victim, 0.20, 100);
                                use.mark(Fx.AXE_HIT, victim, 18, 0);
                            }
                        })
                        .onEnd((bolt, where) -> {
                            if (bolt.tickCount <= AXE_NEAR) {
                                Fx.AXE_RETURNS.from(
                                        use.level(),
                                        use.player(),
                                        where,
                                        use.player().getYRot(),
                                        1.0,
                                        AXE_BACK - bolt.tickCount);
                            }
                        })
                        .shoot(use.player(), 1.5, 0.0);
            });

    private static final int FIST_RUN = 3, SECOND_FIST = 5;

    public static final WeaponArts RUSHING_FIST = art("rushing_fist", 7, 1.3, Flavor.STEEL)
            .gesture(player -> isPair(player) ? "rushing_fist_pair" : "rushing_fist", 3)
            .begins(Dashes::leaveSaddle)
            .does(use -> {
                boolean pair = isPair(use.player());
                double free = Dashes.toEnemy(use.player(), use.forward(), 3.0);
                use.show(Fx.RUSHING_FIST, 1.0, 9, pair ? 1 : 0);
                Runnable blows = () -> {
                    punch(use, 1.0, pair ? 1 : 0);
                    if (pair) {
                        use.later(SECOND_FIST, () -> punch(use, 0.6, 2));
                    }
                };
                if (free < 0.3) {
                    use.later(FIST_RUN, blows);
                } else {
                    long begun = use.level().getGameTime();
                    Rushes.run(use.player(), use.forward(), free, 1.0, (from, to, tick) -> {}, end -> {
                        int early = FIST_RUN - (int) (use.level().getGameTime() - begun);
                        if (early > 0) {
                            use.later(early, blows);
                        } else {
                            blows.run();
                        }
                    });
                }
            });

    private static void punch(Use use, double factor, int fist) {
        use.show(Fx.FIST_FLIES, 1.0, 9, fist);
        use.front(2.8, 90).stream().limit(1).forEach(enemy -> {
            if (use.hit(enemy, factor)) {
                use.mark(Fx.FIST_HIT, enemy, 14, fist);
                if (factor >= 1.0) {
                    Controls.stun(enemy, 10);
                }
            }
        });
    }

    private static final double[] SWEEP = {117.0, 89.0, 42.0, -8.0, -60.0, -111.0, -163.0, -210.0, -250.0, -271.0};

    public static final WeaponArts GREAT_SWEEP = art("great_sweep", 9, 0.9, Flavor.STEEL)
            .gesture("great_sweep", 6)
            .does(use -> {
                use.show(Fx.GREAT_SWEEP, 4.0, 18, 0);
                sweep(use, 1, use.player().getYRot(), use.player().getYRot() + SWEEP[0], new HashSet<>());
            });

    public static double[] sweepAngles() {
        return SWEEP.clone();
    }

    private static void sweep(Use use, int step, float yawBefore, double bladeBefore, Set<UUID> struck) {
        use.later(1, () -> {
            float yaw = use.player().getYRot();
            double blade = Math.min(
                    bladeBefore, bladeBefore + Mth.wrapDegrees(yaw - yawBefore) + SWEEP[step] - SWEEP[step - 1]);
            for (LivingEntity enemy : use.around(4.0)) {
                if (!struck.contains(enemy.getUUID())
                        && swept(use.player(), enemy, bladeBefore, blade)
                        && struck.add(enemy.getUUID())
                        && use.hit(enemy, 1.0)) {
                    Cast.push(enemy, use.player().position(), 1.5);
                    Fx.SWEEP_HIT.from(
                            use.level(),
                            enemy,
                            use.player().position(),
                            use.player().getYRot(),
                            1.0,
                            12);
                }
            }
            if (step + 1 < SWEEP.length) {
                sweep(use, step + 1, yaw, blade, struck);
            }
        });
    }

    static boolean swept(Player player, LivingEntity enemy, double from, double to) {
        double x = enemy.getX() - player.getX(), z = enemy.getZ() - player.getZ(), far = Math.sqrt(x * x + z * z);
        double middle = Math.toDegrees(Math.atan2(-x, z)),
                half = far < 0.4 ? 90.0 : Math.toDegrees(Math.atan2(enemy.getBbWidth() / 2.0, far));
        double below = from - Mth.positiveModulo(from - (middle - half), 360.0);
        return below + 2.0 * half >= to;
    }

    public static final WeaponArts EXECUTIONER = art("executioner", 10, 1.15, Flavor.STEEL)
            .gesture("executioner", 8)
            .does(use -> {
                use.show(Fx.EXECUTIONER, 3.8, 22, 0);
                use.front(3.8, 80).forEach(enemy -> {
                    boolean low = enemy.getHealth() < enemy.getMaxHealth() * Cast.LOW_HEALTH;
                    if (use.hit(enemy, low ? 1.4 : 1.0)) {
                        use.mark(Fx.EXECUTIONER_HIT, enemy, 16, low ? 1 : 0);
                    }
                });
            });
    public static final WeaponArts GROUND_SLAM = art("ground_slam", 10, 0.85, Flavor.EARTH)
            .gesture("ground_slam", 8)
            .does(use -> {
                Fx.GROUND_SLAM.at(
                        use.level(), use.player().position(), use.player().getYRot(), 4.0, 40);
                use.around(4.0).forEach(enemy -> {
                    if (use.hit(enemy, 1.0)) {
                        Controls.slow(enemy, 0.40, 50);
                    }
                });
            });

    private static final int THRUSTS = 3, THRUST_PAUSE = 4;

    public static final WeaponArts IMPALE = art("impale", 8, 1.1, Flavor.STEEL)
            .gesture("impale", 3)
            .does(use -> {
                Set<UUID> pinned = new HashSet<>();
                for (int index = 0; index < THRUSTS; index++) {
                    int number = index;
                    if (index == 0) {
                        thrust(use, 0, pinned);
                    } else {
                        use.later(index * THRUST_PAUSE, () -> thrust(use, number, pinned));
                    }
                }
            });

    private static void thrust(Use use, int number, Set<UUID> pinned) {
        Vec3 from = use.player().getEyePosition().add(0.0, -0.5, 0.0),
                look = use.player().getLookAngle(),
                to = from.add(look.scale(6.0));
        use.show(Fx.IMPALE_THRUST, 1.0, 8, number);
        Targeting.enemiesAround(use.player(), from.add(to).scale(0.5), 4.2).stream()
                .filter(enemy ->
                        enemy.getBoundingBox().inflate(0.4).clip(from, to).isPresent()
                                || enemy.getBoundingBox().contains(from))
                .filter(use.player()::hasLineOfSight)
                .forEach(enemy -> {
                    if (use.hit(enemy, 1.0 / THRUSTS)) {
                        use.mark(Fx.IMPALE_HIT, enemy, 9, number);
                        if (pinned.add(enemy.getUUID())) {
                            Controls.root(enemy, 12);
                        }
                    }
                });
    }

    public static final WeaponArts REAP = art("reap", 9, 0.85, Flavor.STEEL)
            .gesture("reap", 7)
            .does(use -> {
                use.show(Fx.REAP, 4.6, 20, 0);
                boolean struck = false;
                for (LivingEntity enemy : use.front(4.6, 140)) {
                    if (use.hit(enemy, 1.0)) {
                        Fx.REAP_HIT.between(use.level(), enemy, use.player(), 1.0, 18, 0);
                        Cast.push(enemy, use.player().position(), -2.0);
                        struck = true;
                    }
                }
                if (struck) {
                    Healing.heal(use.player(), use.player().getMaxHealth() * 0.03F);
                }
            });

    public static final WeaponArts FAN_SHOT = art("fan_shot", 7, 0.7, Flavor.HUNT)
            .gesture("fan_shot", 4)
            .does(use -> {
                use.show(Fx.FAN_SHOT, 1.0, 9, 0);
                Set<UUID> struck = new HashSet<>();
                for (int index = -1; index <= 1; index++) {
                    use.bolt(Look.SWIFT_ARROW, 1.0)
                            .size(1.0)
                            .life(16)
                            .sharing(struck)
                            .shoot(use.player(), 2.2, index * 9.0);
                }
            });
    public static final WeaponArts FAR_SHOT = art("far_shot", 9, 1.1, Flavor.HUNT)
            .gesture("far_shot", 8)
            .does(use -> {
                use.show(Fx.FAR_SHOT, 1.0, 12, 0);
                use.bolt(Look.FAR_ARROW, 1.0)
                        .size(1.0)
                        .life(22)
                        .pierce(3)
                        .onHit((bolt, victim) -> {
                            if (use.hit(victim, 1.0)) {
                                use.mark(Fx.FAR_SHOT_HIT, victim, 12, 0);
                            }
                        })
                        .shoot(use.player(), 3.2, 0.0);
            });
    private static final int STORM = 5, STORM_PAUSE = 3;

    public static final WeaponArts BOLT_STORM = art("bolt_storm", 10, 0.6, Flavor.HUNT)
            .gesture("bolt_storm", 2)
            .does(use -> {
                for (int index = 0; index < STORM; index++) {
                    int number = index;
                    Runnable shot = () -> {
                        use.show(Fx.RAPID_SHOT, 1.0, 6, number);
                        use.bolt(Look.RAPID_BOLT, 1.0)
                                .size(0.9)
                                .life(14)
                                .shoot(
                                        use.player(),
                                        2.6,
                                        (use.player().getRandom().nextDouble() - 0.5) * 3.0);
                    };
                    if (index == 0) {
                        shot.run();
                    } else {
                        use.later(index * STORM_PAUSE, shot);
                    }
                }
            });
    public static final WeaponArts BLASTING_BOLT = art("blasting_bolt", 11, 0.8, Flavor.FIRE)
            .gesture("blasting_bolt", 5)
            .does(use -> {
                use.show(Fx.BLASTING_SHOT, 1.0, 16, 0);
                use.bolt(Look.BLAST_BOLT, 1.0)
                        .size(1.0)
                        .life(26)
                        .onHit((bolt, victim) -> {})
                        .onEnd((bolt, where) -> {
                            Fx.BLAST.at(use.level(), where, bolt.getYRot(), 3.0, 40);
                            Targeting.enemiesAround(use.player(), where, 3.0).stream()
                                    .filter(enemy -> Targeting.isVisible(
                                            use.player(), where.add(0.0, 0.2, 0.0), enemy.getEyePosition()))
                                    .forEach(enemy -> use.hit(enemy, 1.0, bolt.cameFrom(enemy)));
                        })
                        .shoot(use.player(), 2.4, 0.0);
            });

    public static final WeaponArts ARCANE_BURST = art("arcane_burst", 9, 0.8, Flavor.STORM)
            .gesture("arcane_burst", 6)
            .begins(player -> Fx.ARCANE_GATHER.on((ServerLevel) player.level(), player, 1.0, 8))
            .does(use -> {
                Vec3 at = use.player().position();
                Fx.ARCANE_BURST.at(use.level(), at, use.player().getYRot(), 4.2, 24);
                use.around(4.2).forEach(enemy -> {
                    if (use.hit(enemy, 1.0)) {
                        Cast.push(enemy, at, 2.5);
                    }
                });
            });
    public static final WeaponArts PAGE_STORM = art("page_storm", 8, 0.45, Flavor.SPIRIT)
            .gesture("page_storm", 6)
            .begins(player -> Fx.PAGE_STORM.on((ServerLevel) player.level(), player, 1.0, 34))
            .does(use -> {
                List<LivingEntity> prey = use.front(18.0, 80);
                for (int index = 0; index < 3; index++) {
                    KitBolt page = use.bolt(Look.PAGE, 1.0).size(1.0).life(34).onHit((bolt, victim) -> {
                        if (use.hit(victim, 1.0, bolt.cameFrom(victim))) {
                            use.mark(Fx.PAGE_HIT, victim, 14, 0);
                        }
                    });
                    if (!prey.isEmpty()) {
                        page.homing(prey.get(index % prey.size()));
                    }
                    page.shoot(use.player(), 0.9, (index - 1) * 20.0);
                }
            });
    public static final WeaponArts SOUL_DRAIN = art("soul_drain", 9, 0.9, Flavor.DARK)
            .gesture("soul_drain", 6)
            .asks(player -> Targeting.enemyInSight(player, 14.0F).isPresent())
            .does(use -> Targeting.enemyInSight(use.player(), 14.0F).ifPresent(enemy -> {
                Fx.SOUL_DRAIN.between(use.level(), use.player(), enemy, 1.0, 22, 0);
                if (use.hit(enemy, 1.0, use.player().position())) {
                    Healing.heal(use.player(), use.player().getMaxHealth() * 0.05F);
                }
            }));

    public static final WeaponArts MENDING_LIGHT =
            art("mending_light", 3, 0.0, Flavor.HOLY).asks(player -> false);
    public static final WeaponArts PARRY =
            art("shield_parry", 8, 0.0, Flavor.STEEL).asks(player -> false);

    private final ResourceLocation id;
    private final int cooldownTicks;
    private final double share;
    private final Flavor flavor;
    private Function<Player, String> motion;
    private int windup;
    private Consumer<Player> begin = player -> {};
    private Consumer<Use> action = use -> {};
    private Predicate<Player> possible = player -> true;

    private WeaponArts(String name, double seconds, double share, Flavor flavor) {
        this.id = Pathkindled.id(name);
        this.cooldownTicks = (int) Math.round(seconds * 20.0);
        this.share = share;
        this.flavor = flavor;
    }

    private static WeaponArts art(String name, double seconds, double share, Flavor flavor) {
        return new WeaponArts(name, seconds, share, flavor);
    }

    private WeaponArts gesture(String motion, int windup) {
        return gesture(player -> motion, windup);
    }

    private WeaponArts gesture(Function<Player, String> motion, int windup) {
        this.motion = motion;
        this.windup = windup;
        return this;
    }

    private WeaponArts begins(Consumer<Player> begin) {
        this.begin = begin;
        return this;
    }

    private WeaponArts asks(Predicate<Player> possible) {
        this.possible = possible;
        return this;
    }

    private WeaponArts does(Consumer<Use> action) {
        this.action = action;
        return this;
    }

    public static boolean isPair(Player player) {
        return player.getMainHandItem().getItem() instanceof PathkindledWeapon main
                && player.getOffhandItem().getItem() instanceof PathkindledWeapon off
                && main.family().isGauntlet()
                && off.family().isGauntlet();
    }

    public double share() {
        return share;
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
        return motion == null;
    }

    @Override
    public AbilityParameters baseParameters(Player player, ItemStack weapon) {
        AbilityParameters parameters = new AbilityParameters();
        parameters.cooldownTicks = cooldownTicks;
        PathkindledWeapon item = (PathkindledWeapon) weapon.getItem();
        parameters.damage = (float) (share
                * (item.family().style() == WeaponFamily.Style.CASTING ? Powers.spell(player) : item.power(weapon)));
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
        Use use = new Use(player, weapon.copy(), parameters.damage, flavor);
        Casts.schedule(player, windup, caster -> action.accept(use));
        return true;
    }
}
