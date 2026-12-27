package com.pathkindled.kit;

import com.pathkindled.Pathkindled;
import com.pathkindled.combat.Modifiers;
import com.pathkindled.combat.SkillTimers;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;

public final class KitState extends SkillTimers {
    // cap for all damage reduction together
    public static final double MOST_GUARD = 0.6;

    private record Buff(Holder<Attribute> attribute, int until) {}

    private record Share(double share, int until) {}

    private static final ResourceLocation BREATH = Pathkindled.id("hold_breath"),
            LET_GO = Pathkindled.id("new_position");

    private final Map<ResourceLocation, Buff> buffs = new HashMap<>();
    private final Map<String, Share> guards = new HashMap<>();
    private final Map<String, Share> empowers = new HashMap<>();
    private final Map<String, int[]> counters = new HashMap<>();
    private double blessing;
    private int blessedUntil;
    private double quicker;
    private int quickTicks;
    private Entity mount;
    private int mountUntil;
    int lastHurt = -10000;
    int lastCast = -10000;
    public int lastBolt = -10000;
    public int abilityKey = -100;
    public Player healing;

    private record Row(UUID whom, int number, int at, Row before) {}

    private record Heap(int number, int until) {}

    private final Map<String, Row> rows = new HashMap<>();
    private final Map<String, Heap> heaps = new HashMap<>();
    private final Map<String, int[]> uses = new HashMap<>();
    private final Set<UUID> struck = new HashSet<>();
    private int struckAt = -10000;
    private int basicAt = -10000, basicBefore = -10000;
    private Vec3 stood;
    private final double[] steps = new double[40];
    double spent;
    int ribs, ribsUntil;
    private LivingEntity foe;
    private int foeUntil;
    public AbstractArrow loosed;
    boolean lingering;

    public int inRow(String what, LivingEntity whom, int now, int forgetAfter) {
        Row row = rows.get(what);
        if (row != null && row.at() == now && !row.whom().equals(whom.getUUID())) {
            row = row.before();
        }
        return row != null && row.whom().equals(whom.getUUID()) && now - row.at() <= forgetAfter ? row.number() : 0;
    }

    public void addToRow(String what, LivingEntity whom, int now, int forgetAfter, int most) {
        Row row = rows.get(what);
        UUID id = whom.getUUID();
        if (row != null && row.at() == now) {
            Row before = row.before();
            if (!row.whom().equals(id) && before != null && before.whom().equals(id)) {
                rows.put(what, new Row(id, Math.min(most, before.number() + 1), now, before));
            }
            return;
        }
        boolean goesOn = row != null && row.whom().equals(id) && now - row.at() <= forgetAfter;
        rows.put(
                what,
                new Row(
                        id,
                        goesOn ? Math.min(most, row.number() + 1) : 1,
                        now,
                        row == null || now - row.at() > forgetAfter
                                ? null
                                : new Row(row.whom(), row.number(), row.at(), null)));
    }

    public void endRow(String what) {
        rows.remove(what);
    }

    public int gather(String what, int now, int ticks, int most) {
        int number = gathered(what, now);
        if (tryUse("gather/" + what, now, 1)) {
            number = Math.min(most, number + 1);
        }
        heaps.put(what, new Heap(number, now + ticks));
        return number;
    }

    public int gathered(String what, int now) {
        Heap heap = heaps.get(what);
        return heap != null && heap.until() > now ? heap.number() : 0;
    }

    public int letGo(String what, int now) {
        int number = gathered(what, now);
        heaps.remove(what);
        return number;
    }

    boolean onceMore(String what, int most) {
        int[] row = uses.computeIfAbsent(what, key -> new int[] {lastCast, 0});
        if (row[0] != lastCast) {
            row[0] = lastCast;
            row[1] = 0;
        }
        return row[1]++ < most;
    }

    public void struck(LivingEntity whom, boolean basic, int now) {
        if (struckAt != now) {
            struckAt = now;
            struck.clear();
        }
        struck.add(whom.getUUID());
        if (basic && basicAt != now) {
            basicBefore = basicAt;
            basicAt = now;
        }
    }

    int struckNow(int now) {
        return struckAt == now ? struck.size() : 0;
    }

    public Set<UUID> struckLast() {
        return Set.copyOf(struck);
    }

    public LivingEntity foe(int now) {
        return foe != null && foe.isAlive() && foeUntil > now ? foe : null;
    }

    public void chooses(LivingEntity one, int until) {
        foe = one;
        foeUntil = until;
    }

    int sinceBasic(int now) {
        return now - (basicAt == now ? basicBefore : basicAt);
    }

    double walked() {
        double way = 0.0;
        for (double step : steps) {
            way += step;
        }
        return way;
    }

    private void walks(Player player) {
        Vec3 now = player.position();
        double step = stood == null ? 0.0 : Math.hypot(now.x - stood.x, now.z - stood.z);
        steps[Math.floorMod(player.tickCount, steps.length)] =
                step > 2.0 || player.hurtTime > 0 || player.isInWater() ? 0.0 : step;
        stood = now;
    }

    int count(String what, int now, int forgetAfter) {
        int[] row = counters.computeIfAbsent(what, key -> new int[] {0, -10000});
        if (row[1] != now) {
            row[0] = now - row[1] > forgetAfter ? 1 : row[0] + 1;
            row[1] = now;
        }
        return row[0];
    }

    int countEach(String what, int now, int forgetAfter) {
        int[] row = counters.computeIfAbsent(what, key -> new int[] {0, -10000});
        row[0] = now - row[1] > forgetAfter ? 1 : row[0] + 1;
        row[1] = now;
        return row[0];
    }

    void resetCount(String what, int now) {
        counters.put(what, new int[] {1, now});
    }

    private static final int MOUNT_SPARED = 120;

    public void leaves(Entity mount, int now) {
        this.mount = mount;
        mountUntil = now + MOUNT_SPARED;
    }

    public boolean hasJustLeft(Entity entity, int now) {
        return entity == mount && now < mountUntil;
    }

    public void buff(Player player, ResourceLocation id, Holder<Attribute> attribute, double amount, int ticks) {
        Modifiers.set(player, attribute, id, amount, KitAttributes.operation(attribute));
        buffs.put(id, new Buff(attribute, player.tickCount + ticks));
    }

    boolean hasBuff(ResourceLocation id) {
        return buffs.containsKey(id);
    }

    public void guard(String id, double share, int until) {
        guards.put(id, new Share(share, until));
    }

    public double guard(int now) {
        return guards.values().stream()
                .filter(guard -> guard.until() > now)
                .mapToDouble(Share::share)
                .sum();
    }

    public void bless(double share, int now, int ticks) {
        blessing = Math.max(blessing(now), share);
        blessedUntil = Math.max(blessedUntil, now + ticks);
    }

    public double blessing(int now) {
        return now < blessedUntil ? blessing : 0.0;
    }

    void empower(String id, double share, int until) {
        empowers.put(id, new Share(share, until));
    }

    public double empower(int now) {
        return empowers.values().stream()
                .filter(bonus -> bonus.until() > now)
                .mapToDouble(Share::share)
                .sum();
    }

    void spendEmpower(Player player) {
        empowers.clear();
        breatheOut(player);
    }

    public void holdBreath(Player player, double slower, int ticks, double quicker, int quickTicks) {
        this.quicker = quicker;
        this.quickTicks = quickTicks;
        Modifiers.set(
                player, Attributes.MOVEMENT_SPEED, BREATH, -slower, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        buffs.put(BREATH, new Buff(Attributes.MOVEMENT_SPEED, player.tickCount + ticks));
    }

    void breatheOut(Player player) {
        if (buffs.remove(BREATH) != null) {
            Modifiers.remove(player, Attributes.MOVEMENT_SPEED, BREATH);
            if (quicker > 0.0) {
                buff(player, LET_GO, Attributes.MOVEMENT_SPEED, quicker, quickTicks);
            }
            if (player.level() instanceof ServerLevel level) {
                Fx.BREATH_SPENT.on(level, player, 1.0, 16);
            }
        }
    }

    void tick(Player player) {
        int now = player.tickCount;
        walks(player);
        if (foe != null && foe(now) == null) {
            foe = null;
        }
        for (Iterator<Map.Entry<ResourceLocation, Buff>> iterator =
                        buffs.entrySet().iterator();
                iterator.hasNext(); ) {
            Map.Entry<ResourceLocation, Buff> entry = iterator.next();
            if (entry.getValue().until() <= now) {
                Modifiers.remove(player, entry.getValue().attribute(), entry.getKey());
                iterator.remove();
            }
        }
        if (mount != null && mountUntil <= now) {
            mount = null;
        }
        guards.values().removeIf(guard -> guard.until() <= now);
        empowers.values().removeIf(bonus -> bonus.until() <= now);
    }

    public void clear(Player player) {
        buffs.forEach((id, buff) -> Modifiers.remove(player, buff.attribute(), id));
        buffs.clear();
        guards.clear();
        empowers.clear();
        counters.clear();
        rows.clear();
        heaps.clear();
        uses.clear();
        ribs = 0;
        foe = null;
        loosed = null;
        spent = 0.0;
        stood = null;
        blessedUntil = 0;
        mount = null;
    }
}
