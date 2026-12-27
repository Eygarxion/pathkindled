package com.pathkindled.client.fx;

import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.motion.MotionPlayer;
import com.pathkindled.kit.Fx;
import com.pathkindled.network.FxPayload;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

final class Leaps {
    private static final Map<Integer, Leap> LEAPS = new HashMap<>();
    private static final int PATIENCE = 8;
    private static final double CLOSE = 0.5;

    private static final class Leap {
        private long touched = -1;
        private FxPayload word;
        private long told;
        private boolean shown;
    }

    private Leaps() {}

    static void register(Fx leaping, Fx land, String motion, int pushesOff, int ticks, Consumer<FxPayload> also) {
        FxEngine.begin(leaping, what -> LEAPS.put(what.entity(), new Leap()));
        FxEngine.ask(land, what -> {
            if (what.entity() < 0) {
                also.accept(what);
                return true;
            }
            Leap leap = LEAPS.get(what.entity());
            if (leap != null && FxEngine.runs(leaping, what.entity())) {
                leap.word = what;
                leap.told = now();
            } else if (leap == null || !leap.shown) {
                show(what, ticks);
            }
            return false;
        });
        FxEngine.eachTick(leaping, (what, age) -> {
            Entity on = Minecraft.getInstance().level.getEntity(what.entity());
            Leap leap = LEAPS.get(what.entity());
            if (leap == null) {
                return false;
            }
            if (on == null && leap.word == null) {
                return true;
            }
            if (leap.touched >= 0 && now() > leap.touched
                    || leap.word != null && (on == null || on.isPassenger() || now() - leap.told >= PATIENCE)) {
                leap.shown = true;
                show(
                        leap.word != null
                                ? leap.word
                                : new FxPayload(
                                        land,
                                        on.position(),
                                        on.position(),
                                        on.getYRot(),
                                        what.size(),
                                        ticks,
                                        0,
                                        -1,
                                        -1,
                                        what.author()),
                        ticks);
                return false;
            }
            if (leap.touched < 0
                    && on instanceof AbstractClientPlayer player
                    && isDown(player, leap, motion, pushesOff)) {
                leap.touched = now();
            }
            return true;
        });
    }

    private static boolean isDown(AbstractClientPlayer player, Leap leap, String motion, int pushesOff) {
        if (leap.word != null) {
            return player.getY() - leap.word.at().y < CLOSE;
        }
        if (!player.onGround() || player.isPassenger() || player.getY() - player.lerpTargetY() >= CLOSE) {
            return false;
        }
        MotionPlayer playing = AbilityAnimations.playing(player);
        return playing == null || !playing.name.equals(motion) || playing.time(0.0F) >= pushesOff;
    }

    private static void show(FxPayload landing, int ticks) {
        FxEngine.receive(new FxPayload(
                landing.what(),
                landing.at(),
                landing.at(),
                landing.yaw(),
                landing.size(),
                ticks,
                landing.amount(),
                -1,
                -1,
                landing.author()));
    }

    private static long now() {
        return Minecraft.getInstance().level.getGameTime();
    }
}
