package com.pathkindled.combat;

import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

// What a tooltip says for a key. The client puts its drawn keys here.
public final class WeaponKeys {
    public static Supplier<Component> attack = () -> Component.keybind("key.attack"),
            use = () -> Component.keybind("key.use");
    public static Supplier<Optional<Component>> own = Optional::empty;

    private WeaponKeys() {}

    static Component ability(boolean onAttack) {
        return own.get().orElseGet(onAttack ? attack : use);
    }
}
