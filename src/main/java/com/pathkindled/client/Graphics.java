package com.pathkindled.client;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.TranslatableEnum;

public final class Graphics {
    private interface Word extends TranslatableEnum {
        String name();

        @Override
        default Component getTranslatedName() {
            return Component.translatable("pathkindled.configuration.graphics." + name().toLowerCase(Locale.ROOT));
        }
    }

    public enum Trails implements Word {
        OFF,
        SHORT,
        FULL
    }

    public enum Images implements Word {
        OFF,
        FEW,
        FULL
    }

    public enum Share implements Word {
        ESSENTIAL(0.35F),
        REDUCED(0.6F),
        FULL(1.0F);

        public final float amount;

        Share(float amount) {
            this.amount = amount;
        }
    }

    public enum Models implements Word {
        LOW(5, 11, 18, 28),
        MEDIUM(14, 24, 36, 48),
        HIGH(40, 56, 80, 110),
        FULL;

        private final int[] from;

        Models(int... from) {
            this.from = from;
        }
    }

    public static final float[] SMALL = {0.6F, 1.5F, 3.0F, 7.0F};

    public record Values(
            int particles,
            int distance,
            Trails trails,
            Images images,
            Share others,
            Share helpers,
            Models models,
            int veils) {}

    public enum Profile implements Word {
        LOW(new Values(35, 32, Trails.OFF, Images.OFF, Share.ESSENTIAL, Share.ESSENTIAL, Models.LOW, 45)),
        MEDIUM(new Values(65, 48, Trails.SHORT, Images.FEW, Share.REDUCED, Share.REDUCED, Models.MEDIUM, 70)),
        HIGH(new Values(100, 56, Trails.FULL, Images.FULL, Share.FULL, Share.FULL, Models.HIGH, 100)),
        ULTRA(new Values(150, 80, Trails.FULL, Images.FULL, Share.FULL, Share.FULL, Models.FULL, 100)),
        CUSTOM(null);

        public final Values values;

        Profile(Values values) {
            this.values = values;
        }
    }

    private static Values now = Profile.HIGH.values;

    private Graphics() {}

    public static Values now() {
        return now;
    }

    static void set(Values values) {
        now = values;
    }

    public static int leftOut(double distance) {
        int[] from = now.models.from;
        int step = 0;
        while (step < from.length && distance >= from[step]) {
            step++;
        }
        return step;
    }
}
