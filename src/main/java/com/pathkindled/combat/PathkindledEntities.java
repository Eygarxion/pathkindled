package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.kit.KitBolt;
import com.pathkindled.summon.GuardianAngel;
import com.pathkindled.summon.Helper;
import com.pathkindled.ultimate.LostWeapon;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PathkindledEntities {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Pathkindled.MOD_ID);

    public static final Supplier<EntityType<SpectralDagger>> SPECTRAL_DAGGER = ENTITY_TYPES.register(
            "spectral_dagger", () -> EntityType.Builder.<SpectralDagger>of(SpectralDagger::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .noSave()
                    .noSummon()
                    .build("spectral_dagger"));

    public static final Supplier<EntityType<KitBolt>> KIT_BOLT =
            ENTITY_TYPES.register("ability_bolt", () -> EntityType.Builder.<KitBolt>of(KitBolt::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(4)
                    .updateInterval(2)
                    .noSave()
                    .noSummon()
                    .build("ability_bolt"));

    public static final Map<Helper.Kind, Supplier<EntityType<Helper>>> HELPERS = helpers();

    private static Map<Helper.Kind, Supplier<EntityType<Helper>>> helpers() {
        var types = new EnumMap<Helper.Kind, Supplier<EntityType<Helper>>>(Helper.Kind.class);
        for (var kind : Helper.Kind.values()) {
            types.put(kind, ENTITY_TYPES.register(kind.id(), () -> EntityType.Builder.<Helper>of(
                            (type, level) -> new Helper(type, level, kind), MobCategory.MISC)
                    .sized(kind.width, kind.height)
                    .clientTrackingRange(8)
                    .noSave()
                    .noSummon()
                    .build(kind.id())));
        }
        return types;
    }

    public static final Supplier<EntityType<GuardianAngel>> GUARDIAN_ANGEL = ENTITY_TYPES.register(
            "guardian_angel", () -> EntityType.Builder.<GuardianAngel>of(GuardianAngel::new, MobCategory.MISC)
                    .sized(GuardianAngel.WIDTH, GuardianAngel.HEIGHT)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .build("guardian_angel"));

    public static final Supplier<EntityType<LostWeapon>> LOST_WEAPON = ENTITY_TYPES.register(
            "lost_weapon", () -> EntityType.Builder.<LostWeapon>of(LostWeapon::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .eyeHeight(0.2125F)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .fireImmune()
                    .noSummon()
                    .build("lost_weapon"));

    private PathkindledEntities() {}

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        modBus.addListener(EntityAttributeCreationEvent.class, event -> {
            HELPERS.forEach((kind, type) ->
                    event.put(type.get(), Helper.attributes(kind).build()));
            event.put(GUARDIAN_ANGEL.get(), GuardianAngel.attributes().build());
        });
    }
}
