package com.pathkindled.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.Graphics;
import com.pathkindled.client.combat.EffectDrawing;
import com.pathkindled.kit.Fx;
import com.pathkindled.network.FxPayload;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class FxEngine {
    interface Scene {
        void draw(Brush brush, Show show);
    }

    record Show(FxPayload what, Vec3 to, Entity on, Entity target, float partial) {
        float size() {
            return what.size();
        }

        int amount() {
            return what.amount();
        }
    }

    private record Running(FxPayload what, long start, int seed, Ground ground) {}

    private static final class Ground {
        private Terrain terrain;

        Terrain at(double y) {
            if (terrain == null || Math.abs(terrain.base() - y) > 0.01) {
                terrain = new Terrain(Minecraft.getInstance().level, y);
            }
            return terrain;
        }
    }

    private static final int MOST = 96;
    private static final double ASIDE = 10.0, UP = 10.0, DOWN = 7.0;
    private static final Map<Fx, Scene> SCENES = new EnumMap<>(Fx.class);
    private static final Map<Fx, Predicate<FxPayload>> BEGIN = new EnumMap<>(Fx.class);
    private static final Map<Fx, Watch> EACH_TICK = new EnumMap<>(Fx.class);
    private static final List<Running> RUNNING = new ArrayList<>();
    private static final EffectDrawing DRAWING = new EffectDrawing("Ability scenes");
    private static int seeds;

    static {
        ArcherFx.scenes();
        WarriorFx.scenes();
        BarbarianFx.scenes();
        MageFx.scenes();
        AssassinFx.scenes();
        HealerFx.scenes();
        SummonerFx.scenes();
        WeaponFx.scenes();
        PassiveFx.scenes();
        PassiveFx.more();
        Ultimates.scenes();
        RaceFx.scenes();
        UltimateFx.scenes();
        RelicFx.scenes();
    }

    private FxEngine() {}

    static void scene(Fx what, Scene scene) {
        SCENES.put(what, scene);
    }

    static void begin(Fx what, Consumer<FxPayload> once) {
        BEGIN.put(what, payload -> {
            once.accept(payload);
            return true;
        });
    }

    static void ask(Fx what, Predicate<FxPayload> question) {
        BEGIN.put(what, question);
    }

    interface Watch {
        boolean stays(FxPayload what, int age);
    }

    static void eachTick(Fx what, Watch question) {
        EACH_TICK.put(what, question);
    }

    static void end(Fx what, Vec3 near) {
        end(effect -> effect.what().what() == what && effect.what().at().distanceToSqr(near) < 1.0);
    }

    public static void end(Fx what, int entity) {
        end(effect -> effect.what().what() == what && effect.what().entity() == entity);
    }

    static void endOf(Fx what, int author) {
        end(effect -> effect.what().what() == what && effect.what().author() == author);
    }

    private static void end(Predicate<Running> which) {
        RUNNING.removeIf(effect -> {
            if (!which.test(effect)) {
                return false;
            }
            FxSounds.end(effect.what());
            return true;
        });
    }

    public static boolean runs(Fx what, int entity) {
        return RUNNING.stream()
                .anyMatch(
                        effect -> effect.what().what() == what && effect.what().entity() == entity);
    }

    public static void receive(FxPayload payload) {
        if (Minecraft.getInstance().level != null && !Flights.holds(payload)) {
            show(payload);
        }
    }

    static void show(FxPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (RUNNING.size() >= MOST) {
            RUNNING.removeFirst();
        }
        Predicate<FxPayload> question = BEGIN.get(payload.what());
        if (question != null && !question.test(payload)) {
            return;
        }
        RUNNING.add(new Running(payload, minecraft.level.getGameTime(), ++seeds * 7919, new Ground()));
        FxSounds.begin(payload);
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            RUNNING.clear();
            Ultimates.clear();
            FxSounds.clear();
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.isPaused() || RUNNING.isEmpty()) {
            return;
        }
        for (Running effect : List.copyOf(RUNNING)) {
            Watch question = EACH_TICK.get(effect.what().what());
            int age = (int) (minecraft.level.getGameTime() - effect.start());
            if (question != null && age > 0 && !question.stays(effect.what(), age)) {
                RUNNING.remove(effect);
                FxSounds.end(effect.what());
            } else {
                FxSounds.tick(effect.what(), age);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES
                || minecraft.level == null
                || RUNNING.isEmpty()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long now = minecraft.level.getGameTime();
        end(effect -> now - effect.start() > effect.what().ticks() || now < effect.start() - 5);
        Vec3 camera = event.getCamera().getPosition();
        end(effect -> !draw(
                event.getPoseStack(), effect, camera, event.getFrustum(), now - effect.start() + partial, partial));
    }

    private static float share(FxPayload what, double far) {
        Graphics.Values set = Graphics.now();
        int me = Minecraft.getInstance().player.getId();
        boolean mine = what.author() == me || what.author() < 0 && (what.entity() < 0 || what.entity() == me);
        Graphics.Share share = Meaning.OF_HELPERS.contains(what.what()) ? set.helpers() : Graphics.Share.FULL;
        if (!mine && set.others().compareTo(share) < 0) {
            share = set.others();
        }
        boolean needed = Meaning.NEEDED.contains(what.what()) || !mine && (what.entity() == me || what.target() == me);
        return needed || share != Graphics.Share.ESSENTIAL && far <= set.distance() ? share.amount : 0.0F;
    }

    private static boolean outOfView(FxPayload what, Vec3 at, Vec3 to, Frustum view) {
        double aside = ASIDE + what.size() * 1.7;
        return !Meaning.TALL.contains(what.what())
                && !view.isVisible(new AABB(at, at.add(to))
                        .inflate(aside, 0.0, aside)
                        .expandTowards(0.0, UP, 0.0)
                        .expandTowards(0.0, -DOWN, 0.0));
    }

    private static boolean draw(PoseStack shared, Running effect, Vec3 camera, Frustum view, float age, float partial) {
        Minecraft minecraft = Minecraft.getInstance();
        FxPayload what = effect.what();
        Scene scene = SCENES.get(what.what());
        Entity on = what.entity() < 0 ? null : minecraft.level.getEntity(what.entity()),
                target = what.target() < 0 ? null : minecraft.level.getEntity(what.target());
        if (scene == null || what.entity() >= 0 && on == null) {
            return false;
        }
        Vec3 at = on == null ? what.at() : on.getPosition(partial);
        Vec3 to = (target == null ? what.to() : target.getPosition(partial)).subtract(at);
        float share = share(what, Math.min(camera.distanceTo(at), camera.distanceTo(at.add(to))));
        if (share <= 0.0F || outOfView(what, at, to, view)) {
            return !DRAWING.off();
        }
        return DRAWING.draw(shared, at, (pose, buffers) -> {
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            scene.draw(
                    new Brush(
                            pose,
                            buffers,
                            at,
                            camera,
                            effect.ground().at(at.y),
                            what.yaw(),
                            age,
                            what.ticks(),
                            effect.seed(),
                            share),
                    new Show(what, to, on, target, partial));
        });
    }
}
