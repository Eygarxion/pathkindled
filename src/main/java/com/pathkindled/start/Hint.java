package com.pathkindled.start;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.race.Diet;
import com.pathkindled.race.RacePowers;
import com.pathkindled.race.Races;
import com.pathkindled.skill.Abilities;
import com.pathkindled.skill.AbilitySlot;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;

public enum Hint implements StringRepresentable {
    TREE(Deed.POINT_SPENT, 180, player -> !player.getData(CharacterAttachments.CHARACTER)
            .protectedRecord()),
    ABILITY(Deed.ABILITY_USED, 60, player -> Stream.of(AbilitySlot.values())
            .anyMatch(slot -> Abilities.equipped(player, slot).isPresent())),
    WEAPON(Deed.WEAPON_ABILITY_USED, 60, player -> player.getMainHandItem().getItem() instanceof PathkindledWeapon),
    RACE(Deed.RACE_POWER_USED, 45, player -> RacePowers.of(player).isPresent()),
    MEAT(null, 20, player -> Races.of(player)
            .filter(race -> race.diet == Diet.CARNIVORE)
            .isPresent()),
    PLANTS(null, 20, player -> Races.of(player)
            .filter(race -> race.diet == Diet.HERBIVORE)
            .isPresent()),
    BOOK(null, 20, player -> true);

    final Deed until;
    final int seconds;
    private final Predicate<ServerPlayer> fits;

    Hint(Deed until, int seconds, Predicate<ServerPlayer> fits) {
        this.until = until;
        this.seconds = seconds;
        this.fits = fits;
    }

    boolean fits(ServerPlayer player) {
        return fits.test(player);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
