package com.pathkindled.client.race;

import com.mojang.logging.LogUtils;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.ClientSettings;
import com.pathkindled.race.Race;
import com.pathkindled.race.Races;
import java.lang.reflect.Field;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
final class RaceLooks {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Field LOOKUP = field();

    private RaceLooks() {}

    private static Field field() {
        try {
            return ObfuscationReflectionHelper.findField(PlayerInfo.class, "skinLookup");
        } catch (RuntimeException absent) {
            LOGGER.warn("Could not access player skins, races keep the original skin color", absent);
            return null;
        }
    }

    private static final class Changed implements Supplier<PlayerSkin> {
        private final Supplier<PlayerSkin> own;
        private Race race;
        private PlayerSkin before, after;
        private RaceSkin.Look look;

        private Changed(Supplier<PlayerSkin> own) {
            this.own = own;
        }

        @Override
        public PlayerSkin get() {
            PlayerSkin skin = own.get();
            if (race == null || !ClientSettings.raceSkin()) {
                return skin;
            }
            RaceSkin.Look now = RaceSkin.of(skin.texture(), race);
            if (now == null || now.texture().equals(skin.texture())) {
                return skin;
            }
            if (skin != before || now != look) {
                before = skin;
                look = now;
                after = new PlayerSkin(
                        now.texture(),
                        skin.textureUrl(),
                        skin.capeTexture(),
                        skin.elytraTexture(),
                        skin.model(),
                        skin.secure());
            }
            return after;
        }
    }

    private static PlayerInfo info(AbstractClientPlayer player) {
        return Minecraft.getInstance().getConnection() == null
                ? null
                : Minecraft.getInstance().getConnection().getPlayerInfo(player.getUUID());
    }

    static RaceSkin.Look of(AbstractClientPlayer player, Race race) {
        PlayerInfo info = info(player);
        PlayerSkin own = player.getSkin();
        try {
            if (info != null && LOOKUP != null && LOOKUP.get(info) instanceof Changed changed) {
                own = changed.own.get();
            }
        } catch (IllegalAccessException impossible) {
            throw new IllegalStateException(impossible);
        }
        RaceSkin.Look look = RaceSkin.of(own.texture(), race);
        return look == null ? RaceSkin.plain(own.texture(), race) : look;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        RaceSkin.work();
        if (LOOKUP == null) {
            return;
        }
        for (AbstractClientPlayer player : minecraft.level.players()) {
            PlayerInfo info = info(player);
            if (info != null) {
                try {
                    @SuppressWarnings("unchecked")
                    Supplier<PlayerSkin> now = (Supplier<PlayerSkin>) LOOKUP.get(info);
                    Changed changed = now instanceof Changed already ? already : new Changed(now);
                    if (changed != now) {
                        LOOKUP.set(info, changed);
                    }
                    changed.race = Races.of(player).orElse(null);
                } catch (IllegalAccessException impossible) {
                    throw new IllegalStateException(impossible);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        RaceSkin.clear();
    }
}
