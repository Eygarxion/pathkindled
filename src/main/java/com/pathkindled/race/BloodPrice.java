package com.pathkindled.race;

import com.pathkindled.resource.Resources;
import net.minecraft.world.entity.player.Player;

public final class BloodPrice {
    private static final float LAST = 1.0F;

    private BloodPrice() {}

    public static float cost(Player player, float cost) {
        return Races.is(player, Race.DEMON) ? (float) (cost * RaceTraits.ABILITY_PRICE) : cost;
    }

    public static float health(Player player, float cost, float mana) {
        return Races.is(player, Race.DEMON) ? (float) (Math.max(0.0F, cost - mana) * RaceTraits.HEALTH_FOR_MANA) : 0.0F;
    }

    public static boolean canPay(Player player, float cost, float mana) {
        return mana >= cost || Races.is(player, Race.DEMON) && player.getHealth() - health(player, cost, mana) >= LAST;
    }

    public static boolean canPay(Player player, float cost) {
        return cost >= 0.0F
                && (cost == 0.0F || Resources.available(player))
                && canPay(player, cost, Resources.current(player));
    }

    public static void pay(Player player, float cost) {
        float mana = Resources.current(player), blood = health(player, cost, mana);
        Resources.consume(player, Math.min(cost, mana));
        if (blood > 0.0F) {
            player.setHealth(Math.max(LAST, player.getHealth() - blood));
            RacePowers.bled(player, blood);
        }
    }
}
