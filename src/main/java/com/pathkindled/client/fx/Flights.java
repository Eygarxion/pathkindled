package com.pathkindled.client.fx;

import com.pathkindled.Pathkindled;
import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.combat.EffectDrawing;
import com.pathkindled.client.motion.MotionPlayer;
import com.pathkindled.combat.AbilityProjectile;
import com.pathkindled.combat.AbilityProjectile.Flight;
import com.pathkindled.combat.SpectralDagger;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitBolt;
import com.pathkindled.network.FxPayload;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class Flights {
    private record Last(AbilityProjectile missile, Vec3 from, Vec3 to, Vec3 way, double start, float lasts) {}

    private record Waiting(FxPayload what, long when) {}

    private static final double JOINS = 5.0;
    private static final float SEEN = 3.0F, LINGERS = 0.7F;
    private static final Set<Fx> STRIKES = EnumSet.of(
            Fx.FIREBALL_BURST,
            Fx.FROST_LANCE_BREAK,
            Fx.CURSE_BREAKS,
            Fx.ARCANE_HIT,
            Fx.GLYPH_HIT,
            Fx.WISP_HIT,
            Fx.DAWN_HIT,
            Fx.BLAST,
            Fx.PAGE_HIT,
            Fx.PIERCING_HIT,
            Fx.FAR_SHOT_HIT,
            Fx.AXE_HIT,
            Fx.KUNAI_HIT,
            Fx.BLADE_STRIKE);
    private static final Set<KitBolt.Look> FROM_THE_OTHER_HAND =
            EnumSet.of(KitBolt.Look.FIREBALL, KitBolt.Look.FROST_LANCE, KitBolt.Look.SKULL);
    private static final EffectDrawing DRAWING = new EffectDrawing("Missiles that struck");
    private static final List<Last> LAST = new ArrayList<>();
    private static final List<Waiting> WAITING = new ArrayList<>();

    private Flights() {}

    private static double now(float partial) {
        return Minecraft.getInstance().level.getGameTime() + partial;
    }

    static Vec3 place(AbilityProjectile missile, Vec3 real, float partial) {
        Flight flight = missile.flight;
        if (flight.since < 0.0) {
            flight.since = now(partial);
        }
        return flight.shown = beside(missile, real);
    }

    static Vec3 beside(AbilityProjectile missile, Vec3 real) {
        Flight flight = missile.flight;
        if (flight.born == null) {
            flight.born = real;
        }
        if (flight.aside == null) {
            flight.aside = leaves(missile, flight.born);
        }
        double left = 1.0 - Mth.smoothstep(Mth.clamp(real.distanceTo(flight.born) / JOINS, 0.0, 1.0));
        return real.add(flight.aside.scale(left));
    }

    // Small at the hand, true size from two blocks on, larger again far away where it would only be a dot.
    static float near(double distance, float size) {
        return (float) (Mth.clamp((distance - 0.1) / (1.3 * Math.max(0.8, size)), 0.16, 1.0)
                * Mth.clamp(distance / 12.0, 1.0, 1.9));
    }

    private static Vec3 leaves(AbilityProjectile missile, Vec3 born) {
        if (!(missile.getOwner() instanceof AbstractClientPlayer player)
                || player.getEyePosition().distanceToSqr(born) > 4.0) {
            return Vec3.ZERO;
        }
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        boolean main = !(missile instanceof SpectralDagger blade
                ? blade.look() != 0
                : missile instanceof KitBolt bolt && FROM_THE_OTHER_HAND.contains(bolt.look()));
        KitBolt.Look look = missile instanceof KitBolt bolt ? bolt.look() : null;
        MotionPlayer motion = AbilityAnimations.playing(player);
        boolean own = player == Minecraft.getInstance().getCameraEntity()
                && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        Vec3 from;
        if (motion != null && (!own || motion.motion.arms)) {
            float along = look == KitBolt.Look.ARCANE || look == KitBolt.Look.DAWN || look == KitBolt.Look.WISP
                    ? Trails.reach(player.getMainHandItem()) * 0.84F
                    : 0.0F;
            from = motion.alongWeapon(main, motion.time(partial), along, partial);
        } else {
            Vec3 view = player.getViewVector(partial);
            double side = main == (player.getMainArm() == HumanoidArm.RIGHT) ? 0.30 : -0.30;
            from = player.getEyePosition(partial)
                    .add(view.scale(0.7))
                    .add(Vec3.directionFromRotation(0.0F, player.getViewYRot(partial) + 90.0F)
                            .scale(side))
                    .add(0.0, -0.25, 0.0);
        }
        Vec3 aside = from.subtract(born);
        return aside.lengthSqr() > 6.25 ? Vec3.ZERO : aside;
    }

    private static float rest(AbilityProjectile missile, Vec3 end) {
        Flight flight = missile.flight;
        Vec3 from = flight.shown != null
                ? flight.shown
                : beside(missile, flight.born != null ? flight.born : missile.position());
        float seen = flight.since < 0.0
                ? 0.0F
                : (float) (now(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true)) - flight.since);
        double speed = Math.max(0.8, missile.getDeltaMovement().length()), far = from.distanceTo(end);
        return far < 0.15 ? 0.0F : (float) Mth.clamp(Math.max(far / speed, SEEN - seen), 0.0, 5.0);
    }

    static boolean holds(FxPayload payload) {
        if (!STRIKES.contains(payload.what())) {
            return false;
        }
        Vec3 at = payload.at();
        AbilityProjectile brings = null;
        double nearest = 9.0;
        for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
            if (entity instanceof AbilityProjectile missile
                    && missile.flight.end == null
                    && (payload.author() < 0
                            || missile.getOwner() == null
                            || missile.getOwner().getId() == payload.author())) {
                Vec3 to = at.subtract(missile.position()), way = missile.getDeltaMovement();
                double along = way.lengthSqr() < 1.0E-6 ? 0.0 : Mth.clamp(to.dot(way) / way.lengthSqr(), -1.0, 4.0),
                        off = to.subtract(way.scale(along)).lengthSqr();
                if (off < nearest) {
                    nearest = off;
                    brings = missile;
                }
            }
        }
        if (brings == null) {
            return false;
        }
        Vec3 end = payload.entity() < 0 ? at : at.add(0.0, 1.0, 0.0);
        brings.flight.end = end;
        int wait = Math.round(rest(brings, end));
        if (wait < 1) {
            return false;
        }
        WAITING.add(new Waiting(payload, Minecraft.getInstance().level.getGameTime() + wait));
        return true;
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide()
                || !(event.getEntity() instanceof AbilityProjectile missile)
                || Minecraft.getInstance().level != event.getLevel()) {
            return;
        }
        Flight flight = missile.flight;
        Vec3 end = flight.end != null ? flight.end : missile.position();
        float lasts = rest(missile, end);
        if (lasts > 0.2F) {
            Vec3
                    from =
                            flight.shown != null
                                    ? flight.shown
                                    : beside(missile, flight.born != null ? flight.born : missile.position()),
                    way = end.subtract(from);
            LAST.add(new Last(
                    missile,
                    from,
                    end,
                    way.lengthSqr() < 0.04 ? Missiles.way(missile, 1.0F) : way.normalize(),
                    now(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true)),
                    lasts));
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || WAITING.isEmpty()) {
            return;
        }
        long now = minecraft.level.getGameTime();
        for (Waiting one : List.copyOf(WAITING)) {
            if (now >= one.when() || one.when() - now > 20) {
                WAITING.remove(one);
                FxEngine.show(one.what());
            }
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            LAST.clear();
            WAITING.clear();
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES
                || LAST.isEmpty()
                || Minecraft.getInstance().level == null) {
            return;
        }
        double now = now(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        LAST.removeIf(one -> now - one.start() > one.lasts() + LINGERS || now < one.start() - 2.0);
        Vec3 camera = event.getCamera().getPosition();
        for (Last one : LAST) {
            Vec3 at = one.from().lerp(one.to(), Mth.clamp((now - one.start()) / one.lasts(), 0.0, 1.0));
            DRAWING.draw(event.getPoseStack(), at, (pose, buffers) -> {
                pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
                Missiles.draw(
                        one.missile(),
                        pose,
                        buffers,
                        at,
                        one.way(),
                        one.missile().tickCount + (float) (now - one.start()));
            });
        }
    }
}
