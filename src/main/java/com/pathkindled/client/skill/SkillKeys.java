package com.pathkindled.client.skill;

import com.mojang.blaze3d.platform.InputConstants;
import com.pathkindled.Pathkindled;
import com.pathkindled.network.RacePowerPayload;
import com.pathkindled.network.SkillRequestPayload;
import com.pathkindled.skill.AbilitySlot;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

// J, because K already opens Pufferfish's own screen.
public final class SkillKeys {
    private static final String CATEGORY = "key.categories.pathkindled";
    public static final KeyMapping OPEN_TREE = key("skill_tree", InputConstants.KEY_J);
    private static final KeyMapping[] ABILITIES = {
        key("ability.primary", InputConstants.KEY_G),
        key("ability.secondary", InputConstants.KEY_H),
        key("ability.ultimate", InputConstants.KEY_X)
    };
    public static final KeyMapping WEAPON = key("ability.weapon", InputConstants.UNKNOWN.getValue());

    public static final KeyMapping RACE = key("race_power", InputConstants.KEY_V);

    private SkillKeys() {}

    private static KeyMapping key(String name, int keyCode) {
        return new KeyMapping(
                "key.pathkindled." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, keyCode, CATEGORY);
    }

    public static KeyMapping of(AbilitySlot slot) {
        return ABILITIES[slot.ordinal()];
    }

    public static boolean uses(InputConstants.Key key) {
        return Stream.of(ABILITIES).anyMatch(ability -> ability.getKey().equals(key));
    }

    @EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(OPEN_TREE);
            for (KeyMapping ability : ABILITIES) {
                event.register(ability);
            }
            event.register(WEAPON);
            event.register(RACE);
        }
    }

    @EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
    public static final class Input {
        private Input() {}

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null) {
                return;
            }
            while (OPEN_TREE.consumeClick()) {
                if (minecraft.screen == null) {
                    minecraft.setScreen(new SkillTreeScreen());
                }
            }
            while (RACE.consumeClick()) {
                PacketDistributor.sendToServer(new RacePowerPayload());
            }
            for (AbilitySlot slot : AbilitySlot.values()) {
                while (of(slot).consumeClick()) {
                    PacketDistributor.sendToServer(new SkillRequestPayload(
                            SkillRequestPayload.Action.ACTIVATE, Optional.empty(), slot.ordinal()));
                }
            }
        }
    }
}
