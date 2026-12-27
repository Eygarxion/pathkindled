package com.pathkindled.api;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.character.CharacterData;
import com.pathkindled.progression.Leveling;
import com.pathkindled.progression.Progression;
import com.pathkindled.progression.Shares;
import com.pathkindled.race.RaceTraits;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class PathkindledApi {
    private PathkindledApi() {}

    // Also right on the client, for the player there.
    public static int level(Player player) {
        return player.getData(CharacterAttachments.CHARACTER).level();
    }

    public static int maximumLevel() {
        return Leveling.MAX_LEVEL;
    }

    public static Optional<String> characterClass(ServerPlayer player) {
        return player.getData(CharacterAttachments.CHARACTER).characterClass().map(CharacterClass::id);
    }

    // Everybody who fought, healed or stood by in the party when this creature fell, the killer first.
    public static List<ServerPlayer> participants(ServerPlayer killer, LivingEntity fallen) {
        return Shares.participants(killer, fallen);
    }

    public static long grantExperience(ServerPlayer player, long amount) {
        return grantExperience(player, amount, Leveling.MAX_LEVEL);
    }

    public static long grantExperience(ServerPlayer player, long amount, int levelsAtMost) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        if (amount <= 0
                || data.protectedRecord()
                || data.characterClass().isEmpty()
                || data.level() >= Leveling.MAX_LEVEL) {
            return 0L;
        }
        long most = 0L;
        for (int level = data.level();
                level < Math.min(Leveling.MAX_LEVEL, data.level() + Math.max(1, levelsAtMost));
                level++) {
            most += Leveling.experienceForNextLevel(level);
        }
        long given = Math.min(RaceTraits.learned(player, amount), most);
        Progression.grantExperience(player, given);
        return given;
    }
}
