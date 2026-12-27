package com.pathkindled.combat;

import com.pathkindled.character.CharacterAttachments;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class CombatMarks {
    public record Mark(long until, int ticks, int renewed) {}

    private CombatMarks() {}

    public static void mark(LivingEntity target, Player owner, int ticks) {
        target.getData(CharacterAttachments.COMBAT_MARKS)
                .put(owner.getUUID(), new Mark(target.level().getGameTime() + ticks, ticks, 0));
    }

    public static int renew(LivingEntity target, Player owner, int most) {
        if (!isMarked(target, owner)) {
            return 0;
        }
        var marks = target.getData(CharacterAttachments.COMBAT_MARKS);
        Mark old = marks.get(owner.getUUID());
        if (old.renewed() >= most) {
            return 0;
        }
        marks.put(
                owner.getUUID(), new Mark(target.level().getGameTime() + old.ticks(), old.ticks(), old.renewed() + 1));
        return old.ticks();
    }

    public static boolean isMarked(LivingEntity target, Player owner) {
        return target.getExistingData(CharacterAttachments.COMBAT_MARKS)
                .map(marks -> marks.containsKey(owner.getUUID())
                        && marks.get(owner.getUUID()).until() > target.level().getGameTime())
                .orElse(false);
    }

    public static void clear(LivingEntity target, Player owner) {
        target.getExistingData(CharacterAttachments.COMBAT_MARKS).ifPresent(marks -> marks.remove(owner.getUUID()));
    }
}
