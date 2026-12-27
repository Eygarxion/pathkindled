package com.pathkindled.client.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.client.fx.FxEngine;
import com.pathkindled.client.fx.Ghosts;
import com.pathkindled.kit.Fx;
import com.pathkindled.network.AbilityVisualPayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class AbilityVisuals {
    private static final Map<Integer, Long> COATED = new HashMap<>(), HIDDEN = new HashMap<>();

    private AbilityVisuals() {}

    public static void receive(AbilityVisualPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        switch (payload.kind()) {
            case AbilityVisualPayload.COAT -> set(COATED, payload.entityId(), payload.value());
            case AbilityVisualPayload.HIDE -> set(HIDDEN, payload.entityId(), payload.value());
            case AbilityVisualPayload.CLEAR -> {
                COATED.remove(payload.entityId());
                HIDDEN.remove(payload.entityId());
                for (Fx what : List.of(Fx.PLAGUE_CLOUD, Fx.VENOM_COAT, Fx.HIDDEN, Fx.THOUSAND_CUTS, Fx.LOTUS_BLOOM)) {
                    FxEngine.end(what, payload.entityId());
                }
            }
            default -> {}
        }
    }

    private static void set(Map<Integer, Long> states, int entity, int ticks) {
        if (ticks > 0) {
            states.put(entity, Minecraft.getInstance().level.getGameTime() + ticks);
        } else {
            states.remove(entity);
        }
    }

    private static boolean lasts(Map<Integer, Long> states, int entity) {
        Long until = states.get(entity);
        Minecraft minecraft = Minecraft.getInstance();
        return until != null && minecraft.level != null && minecraft.level.getGameTime() <= until;
    }

    public static boolean coated(int entity) {
        return lasts(COATED, entity);
    }

    public static boolean hidden(LivingEntity player) {
        return player.isInvisible() && lasts(HIDDEN, player.getId());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (!Ghosts.drawing() && hidden(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            COATED.clear();
            HIDDEN.clear();
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            long now = minecraft.level.getGameTime();
            for (Map<Integer, Long> states : List.of(COATED, HIDDEN)) {
                states.entrySet()
                        .removeIf(entry -> now > entry.getValue()
                                || !(minecraft.level.getEntity(entry.getKey()) instanceof LivingEntity living)
                                || !living.isAlive());
            }
        }
    }
}
