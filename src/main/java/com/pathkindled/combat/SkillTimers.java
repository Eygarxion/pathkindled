package com.pathkindled.combat;

import java.util.HashMap;
import java.util.Map;

public class SkillTimers {
    private final Map<String, Integer> until = new HashMap<>();
    private final Map<String, Integer> readyAt = new HashMap<>();

    public final boolean active(String effect, int now) {
        return until.getOrDefault(effect, 0) > now;
    }

    public final void start(String effect, int now, int ticks) {
        forgetOld(until, now);
        until.put(effect, now + ticks);
    }

    public final void end(String effect) {
        until.remove(effect);
    }

    public final int remaining(String effect, int now) {
        return Math.max(0, until.getOrDefault(effect, 0) - now);
    }

    public final boolean tryUse(String cooldown, int now, int ticks) {
        if (readyAt.getOrDefault(cooldown, 0) > now) {
            return false;
        }
        forgetOld(readyAt, now);
        readyAt.put(cooldown, now + ticks);
        return true;
    }

    private static void forgetOld(Map<String, Integer> times, int now) {
        if (times.size() > 256) {
            times.values().removeIf(time -> time <= now);
        }
    }
}
