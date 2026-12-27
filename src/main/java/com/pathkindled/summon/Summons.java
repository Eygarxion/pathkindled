package com.pathkindled.summon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.PathkindledAttributes;
import com.pathkindled.combat.PathkindledEntities;
import com.pathkindled.combat.Powers;
import com.pathkindled.kit.Cast;
import com.pathkindled.kit.ClassKit;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitBolt;
import com.pathkindled.kit.KitEvents;
import com.pathkindled.kit.Param;
import com.pathkindled.race.RaceTraits;
import com.pathkindled.skill.Skills;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class Summons {
    public record Companion(String ability, float health) {
        public static final Codec<Companion> CODEC = RecordCodecBuilder.create(codec -> codec.group(
                        Codec.STRING.fieldOf("ability").forGetter(Companion::ability),
                        Codec.FLOAT.fieldOf("health").forGetter(Companion::health))
                .apply(codec, Companion::new));
        public static final Companion NONE = new Companion("", 0.0F);

        public boolean exists() {
            return !ability.isEmpty();
        }
    }

    private record Hunt(LivingEntity victim, long at, LivingEntity before) {}

    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Pathkindled.id("helper"));
    private static final double FAR = 24.0;
    private static final Map<UUID, List<Helper>> CALLED = new HashMap<>();
    private static final Map<UUID, Hunt> HUNTED = new HashMap<>();
    private static final int HUNT = 160;
    private static final Map<String, Helper.Kind> COMPANIONS =
            Map.of("call_wolf", Helper.Kind.SPIRIT_WOLF, "raise_archer", Helper.Kind.BONE_ARCHER);
    private static final double ALPHA = 0.20;
    public static final String RAISED = "lord_of_the_dead";
    public static final int RAISED_TICKS = 200;
    public static final double FEAST_CHANCE = 0.10, FEAST_OWNERS = 0.5, FEAST_BITE = 0.30;
    private static final ResourceLocation SPIRIT_FEAST = Pathkindled.id("summoner/spirit_feast");

    private Summons() {}

    public static List<Helper> of(Player owner) {
        List<Helper> called = CALLED.get(owner.getUUID());
        return called == null
                ? List.of()
                : called.stream()
                        .filter(helper -> helper.isAlive() && !helper.isRemoved() && helper.level() == owner.level())
                        .toList();
    }

    static double alpha(Player owner) {
        ClassKit kit = kit();
        return RaceTraits.command(owner)
                * (1.0 + PathkindledAttributes.value(owner, PathkindledAttributes.HELPER_POWER))
                * (Skills.rank(owner, kit.id("alpha")) > 0 ? 1.0 + ALPHA : 1.0);
    }

    public static double alphaShare() {
        return ALPHA;
    }

    private static ClassKit kit() {
        return ClassKit.of(CharacterClass.SUMMONER).orElseThrow();
    }

    private static String numbers(Helper helper) {
        return helper.ability().equals(RAISED) ? "army_of_the_dead" : helper.ability();
    }

    // Vanilla only remembers the last mob struck by hand or by an arrow, not by an ability.
    public static void hunt(Player owner, LivingEntity victim) {
        if (owner.level().isClientSide()) {
            return;
        }
        long now = owner.level().getGameTime();
        Hunt last = HUNTED.get(owner.getUUID());
        if (last != null && last.at() == now) {
            if (victim == last.before()) {
                HUNTED.put(owner.getUUID(), new Hunt(victim, now, victim));
            }
            return;
        }
        HUNTED.put(owner.getUUID(), new Hunt(victim, now, last == null ? null : last.victim()));
    }

    static LivingEntity hunted(Player owner) {
        Hunt last = HUNTED.get(owner.getUUID());
        long since = last == null ? HUNT : owner.level().getGameTime() - last.at();
        LivingEntity struck = owner.getLastHurtMob();
        if (struck != null && owner.tickCount - owner.getLastHurtMobTimestamp() < Math.min(since, HUNT)) {
            return struck;
        }
        return since < HUNT ? last.victim() : null;
    }

    public static Helper callCompanion(Cast cast) {
        Player owner = cast.player;
        dismissCompanion(owner);
        owner.setData(CharacterAttachments.COMPANION, new Companion(cast.spec.node(), 1.0F));
        return bring(owner, true);
    }

    private static final Map<Helper.Kind, int[]> PLACES = Map.of(
            Helper.Kind.GRAVE_GUARD,
            new int[] {20, -30, 45},
            Helper.Kind.SPIRIT_BEAR,
            new int[] {-28, 40},
            Helper.Kind.SPIRIT_WOLF,
            new int[] {-32, 40},
            Helper.Kind.GHOUL,
            new int[] {-62, 66, -104, 108},
            Helper.Kind.BONE_ARCHER,
            new int[] {152, -152, 180});
    private static final int STEP = 5;

    public static List<Helper> callGroup(Cast cast, List<Helper.Kind> kinds) {
        Player owner = cast.player;
        endGroup(owner);
        List<Helper> called = new ArrayList<>();
        long now = owner.level().getGameTime();
        Map<Helper.Kind, Integer> placed = new HashMap<>();
        for (Helper.Kind kind : kinds) {
            int number = placed.merge(kind, 1, Integer::sum) - 1,
                    row = kind == Helper.Kind.GRAVE_GUARD ? 0 : kind == Helper.Kind.GHOUL ? 1 : 2;
            int[] places = PLACES.get(kind);
            long begins = now + (kinds.size() == 1 ? 0 : (row * 2L + number) * STEP);
            double out = kind == Helper.Kind.SPIRIT_BEAR ? 4.2 : kind == Helper.Kind.GRAVE_GUARD ? 3.7 : 2.9;
            called.add(make(
                    owner,
                    kind,
                    cast.spec.node(),
                    begins + kind.rise + cast.ticks(Param.LIFE),
                    1.0F,
                    places[number % places.length],
                    out + number / places.length * 1.6,
                    begins));
        }
        return called;
    }

    public static void raise(Player owner, LivingEntity dead) {
        List<Helper> raised = of(owner).stream()
                .filter(helper -> helper.ability().equals(RAISED))
                .toList();
        boolean army = of(owner).stream().anyMatch(helper -> helper.ability().equals("army_of_the_dead"));
        if (raised.size() >= (army ? 2 : 1)) {
            remove(owner, helper -> helper == raised.getFirst());
        }
        long now = owner.level().getGameTime();
        Helper helper = make(
                owner,
                Helper.Kind.GHOUL,
                RAISED,
                now + Helper.Kind.GHOUL.rise + RAISED_TICKS,
                1.0F,
                0.0,
                2.0,
                now,
                dead.position());
        LivingEntity next = hunted(owner);
        if (next != null && next != dead && next.isAlive()) {
            helper.order(next, 100);
        }
    }

    private static Helper bring(Player owner, boolean before) {
        Companion companion = owner.getData(CharacterAttachments.COMPANION);
        Helper.Kind kind = COMPANIONS.get(companion.ability());
        return make(
                owner,
                kind,
                companion.ability(),
                0L,
                companion.health(),
                before ? -32.0 : 150.0,
                before ? 2.9 : 2.0,
                owner.level().getGameTime());
    }

    private static Helper make(
            Player owner,
            Helper.Kind kind,
            String ability,
            long until,
            float share,
            double turn,
            double out,
            long begins) {
        return make(owner, kind, ability, until, share, turn, out, begins, null);
    }

    private static Helper make(
            Player owner,
            Helper.Kind kind,
            String ability,
            long until,
            float share,
            double turn,
            double out,
            long begins,
            Vec3 where) {
        ServerLevel level = (ServerLevel) owner.level();
        Helper helper = PathkindledEntities.HELPERS.get(kind).get().create(level);
        helper.belongTo(owner, ability, until);
        helper.riseAt(begins);
        strengthen(helper, owner);
        helper.setHealth(Math.max(1.0F, helper.getMaxHealth() * share));
        Vec3 at = where != null
                        && level.noCollision(
                                helper,
                                helper.getDimensions(helper.getPose())
                                        .makeBoundingBox(where)
                                        .deflate(1.0E-4))
                ? where
                : spot(helper, owner, turn, out);
        helper.moveTo(at.x, at.y, at.z, owner.getYRot(), 0.0F);
        helper.setYHeadRot(owner.getYRot());
        helper.setYBodyRot(owner.getYRot());
        level.addFreshEntity(helper);
        CALLED.computeIfAbsent(owner.getUUID(), id -> new ArrayList<>()).add(helper);
        int wait = (int) (begins - level.getGameTime());
        (kind == Helper.Kind.SPIRIT_WOLF
                        ? Fx.WOLF_FORMS
                        : kind == Helper.Kind.SPIRIT_BEAR ? Fx.BEAR_RISES : Fx.GRAVE_OPENS)
                .before(
                        level,
                        at,
                        owner.position(),
                        owner.getYRot(),
                        helper.getBbWidth(),
                        wait + kind.rise + 24,
                        wait << 4 | kind.ordinal());
        return helper;
    }

    private static void strengthen(Helper helper, Player owner) {
        double full = Math.max(
                4.0,
                owner.getMaxHealth()
                        * kit().cast(numbers(helper), owner, null).get(Param.HEALTH)
                        * helper.kind().health
                        * (1.0 + PathkindledAttributes.value(owner, PathkindledAttributes.HELPER_POWER)));
        var health = helper.getAttribute(Attributes.MAX_HEALTH);
        if (Math.abs(health.getBaseValue() - full) > 0.01) {
            float share = helper.getHealth() / helper.getMaxHealth();
            health.setBaseValue(full);
            helper.setHealth((float) (share * full));
        }
    }

    private static Vec3 spot(Helper helper, Player owner, double turn, double out) {
        for (int attempt = 0; attempt < 24; attempt++) {
            double
                    angle =
                            Math.toRadians(
                                    owner.getYRot() + turn + (attempt % 2 == 0 ? 1 : -1) * ((attempt + 1) / 2) * 17.0),
                    far = Math.max(out, 1.3 + helper.getBbWidth() / 2.0) + 0.06 * attempt;
            Vec3 beside = owner.position().add(-Math.sin(angle) * far, 0.0, Math.cos(angle) * far);
            for (double up : new double[] {0.0, 1.0, -1.0, 2.0, -2.0}) {
                Vec3 at = beside.add(0.0, up, 0.0);
                AABB body = helper.getDimensions(helper.getPose()).makeBoundingBox(at);
                if (owner.level().noCollision(helper, body.deflate(1.0E-4))
                        && !owner.level().noCollision(helper, body.move(0.0, -0.6, 0.0))) {
                    return at;
                }
            }
        }
        return owner.position();
    }

    static boolean comeTo(Helper helper, Player owner) {
        if (!owner.onGround() && !owner.isInWater() && helper.distanceTo(owner) < FAR * 2.0) {
            return false;
        }
        Vec3 at = spot(helper, owner, 150.0 + helper.getId() % 5 * 15.0, 1.6 + helper.getBbWidth() / 2.0);
        helper.moveTo(at.x, at.y, at.z, helper.getYRot(), 0.0F);
        helper.getNavigation().stop();
        helper.setDeltaMovement(Vec3.ZERO);
        return true;
    }

    public static int order(Player owner, LivingEntity target, int ticks) {
        List<Helper> helpers = of(owner);
        helpers.forEach(helper -> helper.order(target, ticks));
        return helpers.size();
    }

    static void strike(Helper helper, Player owner, LivingEntity victim) {
        Cast cast = kit().cast(numbers(helper), owner, victim);
        float amount = (float)
                (cast.amount(Param.DAMAGE) * helper.kind().damage * alpha(owner) * (1.0 + helper.answersCall()));
        boolean critical = helper.kind().isSpirit()
                && Skills.rank(owner, SPIRIT_FEAST) > 0
                && owner.getRandom().nextDouble()
                        < FEAST_CHANCE
                                + FEAST_OWNERS
                                        * PathkindledAttributes.value(owner, PathkindledAttributes.CRITICAL_CHANCE);
        if (critical) {
            amount *= (float) (1.0 + FEAST_BITE);
        }
        float before = victim.getHealth() + victim.getAbsorptionAmount();
        Afflictions.hurt(victim, Powers.source((ServerLevel) helper.level(), DAMAGE, helper, owner, null), amount);
        if (victim.getHealth() + victim.getAbsorptionAmount() < before) {
            if (helper.kind() != Helper.Kind.BONE_ARCHER) {
                Fx.HELPER_HITS.on(
                        (ServerLevel) helper.level(),
                        victim,
                        victim.getBbWidth(),
                        12,
                        helper.getYRot(),
                        helper.kind().ordinal());
            }
            cast.afflict(victim);
            victim.setLastHurtByMob(helper);
            if (victim instanceof Mob mob && mob.getTarget() == null) {
                mob.setTarget(helper);
            }
            KitEvents.onHelperHit(
                    owner, helper, victim, before - victim.getHealth() - victim.getAbsorptionAmount(), critical);
        }
    }

    static void shoot(Helper archer, Player owner, LivingEntity target) {
        KitBolt arrow = new KitBolt(owner, KitBolt.Look.BONE_ARROW, archer.flavor())
                .size(0.9)
                .life(30)
                .onHit((bolt, victim) -> archer.strike(victim));
        Vec3 from = archer.getEyePosition().add(0.0, -0.2, 0.0),
                to = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0);
        arrow.setPos(from.add(to.subtract(from).normalize().scale(0.6)));
        arrow.launch(to.subtract(from).normalize().scale(1.7));
    }

    public static boolean dismissCompanion(Player owner) {
        boolean had = owner.getData(CharacterAttachments.COMPANION).exists();
        owner.setData(CharacterAttachments.COMPANION, Companion.NONE);
        remove(owner, helper -> helper.until() == 0L);
        return had;
    }

    public static boolean sendAway(Player owner) {
        Companion companion = owner.getData(CharacterAttachments.COMPANION);
        if (!owner.isShiftKeyDown() || !companion.exists()) {
            return false;
        }
        dismissCompanion(owner);
        owner.displayClientMessage(Component.translatable("message.pathkindled.helper_dismissed"), true);
        return true;
    }

    private static void endGroup(Player owner) {
        remove(owner, helper -> helper.until() != 0L && !helper.ability().equals(RAISED));
    }

    private static void remove(Player owner, Predicate<Helper> which) {
        List<Helper> called = CALLED.get(owner.getUUID());
        if (called != null) {
            for (Helper helper : List.copyOf(called)) {
                if (which.test(helper)) {
                    vanish(helper);
                    called.remove(helper);
                }
            }
        }
    }

    private static void vanish(Helper helper) {
        if (!helper.isRemoved()) {
            gone(helper, true);
            helper.discard();
        }
    }

    private static void gone(Helper helper, boolean whole) {
        if (helper.risen(0.0F) > 0.0F) {
            Fx.HELPER_GOES.at(
                    (ServerLevel) helper.level(),
                    helper.position(),
                    helper.yBodyRot,
                    helper.getBbWidth(),
                    26,
                    (whole ? 16 : 0) | helper.kind().ordinal());
        }
    }

    static void fell(Helper helper, LivingEntity killer) {
        Player owner = helper.getOwner();
        if (owner != null && killer != null && killer != owner) {
            KitEvents.onHelperKilled(owner, helper, killer);
        }
        if (owner != null) {
            List<Helper> called = CALLED.get(owner.getUUID());
            boolean known = called != null && called.remove(helper);
            if (known && helper.until() == 0L) {
                owner.setData(CharacterAttachments.COMPANION, Companion.NONE);
                owner.displayClientMessage(
                        Component.translatable("message.pathkindled.helper_died", helper.getDisplayName()), true);
            }
        }
        gone(helper, false);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide() && event.getEntity().tickCount % 10 == 0) {
            keep(event.getEntity());
        }
    }

    static void keep(Player owner) {
        Companion companion =
                owner.getExistingData(CharacterAttachments.COMPANION).orElse(Companion.NONE);
        List<Helper> called = CALLED.get(owner.getUUID());
        if (!companion.exists() && (called == null || called.isEmpty()) || !owner.isAlive()) {
            return;
        }
        if (owner.isSpectator()) {
            remove(owner, helper -> true);
            return;
        }
        long now = owner.level().getGameTime();
        remove(
                owner,
                helper -> helper.isRemoved()
                        || helper.level() != owner.level()
                        || helper.until() != 0L && now >= helper.until()
                        || Skills.rank(owner, kit().id(helper.ability())) <= 0);
        if (companion.exists()) {
            if (!COMPANIONS.containsKey(companion.ability())
                    || Skills.rank(owner, kit().id(companion.ability())) <= 0) {
                dismissCompanion(owner);
            } else if (of(owner).stream().noneMatch(helper -> helper.until() == 0L)) {
                bring(owner, false);
            }
        }
        for (Helper helper : new HashSet<>(of(owner))) {
            strengthen(helper, owner);
            if (helper.distanceTo(owner) > FAR) {
                comeTo(helper, owner);
            }
            if (helper.until() == 0L
                    && Math.abs(helper.getHealth() / helper.getMaxHealth() - companion.health()) > 0.001F) {
                owner.setData(
                        CharacterAttachments.COMPANION,
                        new Companion(helper.ability(), helper.getHealth() / helper.getMaxHealth()));
            }
        }
    }

    static void leave(Player owner) {
        remove(owner, helper -> true);
        CALLED.remove(owner.getUUID());
        HUNTED.remove(owner.getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        leave(event.getEntity());
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        leave(event.getEntity());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            leave(player);
        }
    }

    @SubscribeEvent
    public static void onProjectile(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit
                && hit.getEntity() instanceof Called called
                && event.getProjectile().getOwner() != null
                && called.isAlliedTo(event.getProjectile().getOwner())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CALLED.clear();
        HUNTED.clear();
    }
}
