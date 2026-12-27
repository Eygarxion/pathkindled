package com.pathkindled.kit;

import java.util.function.BiPredicate;
import net.minecraft.world.entity.player.Player;

public final class SetKit {
    private static final ClassKit KIT = new ClassKit("set", Flavor.STEEL);

    private SetKit() {}

    public static ClassKit kit() {
        return KIT;
    }

    public static Passive passive(String set, Passive.Trigger trigger) {
        return KIT.passive(set, trigger);
    }

    public static void register(BiPredicate<Player, String> wears) {
        KIT.registerWorn(wears);
    }
}
