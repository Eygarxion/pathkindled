package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.PercentageAttribute;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PathkindledAttributes {
    private static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, Pathkindled.MOD_ID);

    private static final double LEAST = -0.9;

    public static final Holder<Attribute> CRITICAL_CHANCE = share("critical_chance", 1.0);
    public static final Holder<Attribute> CRITICAL_DAMAGE = share("critical_damage", 10.0);
    public static final Holder<Attribute> MAX_RESOURCE = register("max_resource", 1024.0);
    public static final Holder<Attribute> MAX_RESOURCE_SHARE = share("max_resource_share", LEAST, 10.0);
    public static final Holder<Attribute> RESOURCE_REGENERATION = share("resource_regeneration", LEAST, 10.0);
    public static final Holder<Attribute> POISON_DAMAGE = share("poison_damage", 10.0);
    public static final Holder<Attribute> BLEED_DAMAGE = share("bleed_damage", 10.0);

    public static final Holder<Attribute> SPELL_POWER = register("spell_power", 1.0, 2048.0);
    public static final Holder<Attribute> RANGED_POWER = register("ranged_power", 0.0, 2048.0);
    public static final Holder<Attribute> PROJECTILE_DAMAGE = share("projectile_damage", 10.0);
    public static final Holder<Attribute> HEALING_POWER = register("healing_power", 1.0, 2048.0);
    public static final Holder<Attribute> MAGIC_RESISTANCE = register("magic_resistance", 1024.0);
    public static final Holder<Attribute> COOLDOWN_REDUCTION = share("cooldown_reduction", 0.4);

    public static final Holder<Attribute> DRAW_SPEED = share("draw_speed", 2.0);
    public static final Holder<Attribute> HELPER_POWER = share("helper_power", 10.0);
    public static final Holder<Attribute> DRAWING_SPEED = share("drawing_speed", 0.8);

    private PathkindledAttributes() {}

    private static Holder<Attribute> share(String name, double maximum) {
        return share(name, 0.0, maximum);
    }

    private static Holder<Attribute> share(String name, double minimum, double maximum) {
        return ATTRIBUTES.register(
                name, () -> new PercentageAttribute("attribute.pathkindled." + name, 0.0, minimum, maximum)
                        .setSyncable(true));
    }

    private static Holder<Attribute> register(String name, double maximum) {
        return register(name, 0.0, maximum);
    }

    private static Holder<Attribute> register(String name, double base, double maximum) {
        return ATTRIBUTES.register(
                name, () -> new RangedAttribute("attribute.pathkindled." + name, base, 0.0, maximum).setSyncable(true));
    }

    public static void register(IEventBus modBus) {
        ATTRIBUTES.register(modBus);
        modBus.addListener(EntityAttributeModificationEvent.class, event -> {
            ATTRIBUTES.getEntries().forEach(attribute -> event.add(EntityType.PLAYER, attribute));
            event.getTypes().stream()
                    .filter(type -> type != EntityType.PLAYER)
                    .forEach(type -> event.add(type, MAGIC_RESISTANCE));
        });
    }

    public static float value(Player player, Holder<Attribute> attribute) {
        return (float) player.getAttributeValue(attribute);
    }
}
