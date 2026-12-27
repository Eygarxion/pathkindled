package com.pathkindled.client;

import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.TranslatableEnum;

public final class ClientSettings {
    public enum HudStyle implements TranslatableEnum {
        MODERN,
        VANILLA;

        @Override
        public Component getTranslatedName() {
            return Component.translatable("pathkindled.configuration.style." + name().toLowerCase(Locale.ROOT));
        }
    }

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.EnumValue<HudStyle> HUD_STYLE;
    private static final ModConfigSpec.BooleanValue SHOW_NUMBERS;
    private static final ModConfigSpec.BooleanValue HINTS;
    private static final ModConfigSpec.BooleanValue REDUCED_MOTION;
    private static final ModConfigSpec.BooleanValue RACE_SKIN;
    private static final ModConfigSpec.DoubleValue HUD_SCALE;
    private static final ModConfigSpec.EnumValue<Graphics.Profile> PROFILE;
    private static final ModConfigSpec.IntValue PARTICLES;
    private static final ModConfigSpec.IntValue EFFECT_DISTANCE;
    private static final ModConfigSpec.EnumValue<Graphics.Trails> TRAILS;
    private static final ModConfigSpec.EnumValue<Graphics.Images> AFTERIMAGES;
    private static final ModConfigSpec.EnumValue<Graphics.Share> OTHERS;
    private static final ModConfigSpec.EnumValue<Graphics.Share> HELPERS;
    private static final ModConfigSpec.EnumValue<Graphics.Models> MODELS;
    private static final ModConfigSpec.IntValue VEILS;
    private static final ModConfigSpec.BooleanValue EQUIPMENT_PACK_GIVEN;
    static final String GRAPHICS = "graphics", PROFILE_KEY = "profile";
    public static final String HIDDEN = "equipmentPackGiven";

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("hud");
        HUD_STYLE = builder.comment(
                        "MODERN: Pathkindled health, armor and hunger bars. VANILLA: vanilla hearts, armor and food;"
                                + " the mana bar is still shown.")
                .defineEnum("style", HudStyle.MODERN);
        SHOW_NUMBERS =
                builder.comment("Show current / maximum numbers on the bars.").define("showNumbers", true);
        HINTS = builder.comment("Show short hints that explain the keys to a new character.")
                .define("hints", true);
        HUD_SCALE = builder.comment("Size of the Pathkindled bars relative to the GUI scale.")
                .defineInRange("scale", 1.0, 0.75, 1.25);
        builder.pop();
        Graphics.Values high = Graphics.Profile.HIGH.values;
        builder.push(GRAPHICS);
        PROFILE = builder.comment(
                        "How much of the ability effects is drawn. HIGH is the intended look. The settings below only"
                                + " count with CUSTOM. None of this changes damage, range or timing, and warnings are"
                                + " always drawn.")
                .defineEnum(PROFILE_KEY, Graphics.Profile.HIGH);
        PARTICLES = builder.comment("Sparks, petals, splinters and other small particles, in percent.")
                .defineInRange("particleDensity", high.particles(), 20, 200);
        EFFECT_DISTANCE = builder.comment("Up to how many blocks away ability effects are drawn.")
                .defineInRange("effectDistance", high.distance(), 16, 80);
        TRAILS = builder.comment("Trails behind a swung weapon.").defineEnum("weaponTrails", high.trails());
        AFTERIMAGES = builder.comment("Afterimages of moving bodies.").defineEnum("afterimages", high.images());
        OTHERS = builder.comment(
                        "Effects of abilities that are not your own. ESSENTIAL: areas, warnings, marks and guards.")
                .defineEnum("otherPlayersEffects", high.others());
        HELPERS = builder.comment("Effects around summoned wolves, bears, undead and the guardian angel.")
                .defineEnum("helperEffects", high.helpers());
        MODELS = builder.comment(
                        "Distance from which small parts of armor, helpers and projectiles are left out. FULL: never.")
                .defineEnum("modelDetail", high.models());
        VEILS = builder.comment("How dense smoke, dust and veils of light are, in percent.")
                .defineInRange("translucentEffects", high.veils(), 30, 100);
        builder.pop();
        REDUCED_MOTION = builder.comment(
                        "Replace class entrance animations, bar pulses and sliding notifications with simple fades.")
                .define("reducedMotion", false);
        RACE_SKIN = builder.comment(
                        "Give the skin of Orcs, Goblins, Trolls, Demons and Dark Elves the color of their race. Only"
                            + " what is painted as bare skin changes; ears, tusks, beards and wings are always shown.")
                .define("raceSkin", true);
        EQUIPMENT_PACK_GIVEN = builder.comment(
                        "Set once the resource pack for the vanilla weapons has been enabled automatically. Set it to"
                                + " false to enable the pack again on the next start.")
                .define(HIDDEN, false);
        SPEC = builder.build();
    }

    private static Graphics.Profile followed = Graphics.Profile.HIGH;
    private static Graphics.Values own;

    private ClientSettings() {}

    @SubscribeEvent
    public static void onConfig(ModConfigEvent event) {
        if (event.getConfig().getSpec() == SPEC && !(event instanceof ModConfigEvent.Unloading)) {
            followProfile();
        }
    }

    static void followProfile() {
        followed = PROFILE.get();
        Graphics.set(followed.values != null ? followed.values : single());
    }

    private static Graphics.Values single() {
        return new Graphics.Values(
                PARTICLES.get(),
                EFFECT_DISTANCE.get(),
                TRAILS.get(),
                AFTERIMAGES.get(),
                OTHERS.get(),
                HELPERS.get(),
                MODELS.get(),
                VEILS.get());
    }

    static boolean profileChosen() {
        if (followed == Graphics.Profile.CUSTOM) {
            own = single();
        }
        Graphics.Values set = PROFILE.get().values != null ? PROFILE.get().values : own;
        if (set != null) {
            PARTICLES.set(set.particles());
            EFFECT_DISTANCE.set(set.distance());
            TRAILS.set(set.trails());
            AFTERIMAGES.set(set.images());
            OTHERS.set(set.others());
            HELPERS.set(set.helpers());
            MODELS.set(set.models());
            VEILS.set(set.veils());
        }
        return set != null;
    }

    static boolean settingChanged() {
        Graphics.Values set = single();
        Graphics.Profile before = PROFILE.get();
        PROFILE.set(Stream.of(Graphics.Profile.values())
                .filter(profile -> set.equals(profile.values))
                .findFirst()
                .orElse(Graphics.Profile.CUSTOM));
        return PROFILE.get() != before;
    }

    public static boolean modernHud() {
        return !SPEC.isLoaded() || HUD_STYLE.get() == HudStyle.MODERN;
    }

    public static boolean showNumbers() {
        return !SPEC.isLoaded() || SHOW_NUMBERS.get();
    }

    public static boolean hints() {
        return !SPEC.isLoaded() || HINTS.get();
    }

    public static boolean reducedMotion() {
        return SPEC.isLoaded() && REDUCED_MOTION.get();
    }

    public static boolean raceSkin() {
        return !SPEC.isLoaded() || RACE_SKIN.get();
    }

    public static boolean equipmentPackGiven() {
        return SPEC.isLoaded() && EQUIPMENT_PACK_GIVEN.get();
    }

    public static void setEquipmentPackGiven() {
        EQUIPMENT_PACK_GIVEN.set(true);
        EQUIPMENT_PACK_GIVEN.save();
    }

    public static float hudScale() {
        return SPEC.isLoaded() ? HUD_SCALE.get().floatValue() : 1.0F;
    }
}
