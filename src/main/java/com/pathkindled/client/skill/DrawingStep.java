package com.pathkindled.client.skill;

import com.pathkindled.Pathkindled;
import com.pathkindled.combat.PathkindledAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

// Vanilla cuts the input to a fifth right after this event.
@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
final class DrawingStep {
    private static final float LEFT_BY_THE_GAME = 0.2F;

    private DrawingStep() {}

    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (player.isUsingItem()
                && !player.isPassenger()
                && player.getUseItem().getItem() instanceof ProjectileWeaponItem) {
            float share = Math.min(
                            1.0F,
                            LEFT_BY_THE_GAME + PathkindledAttributes.value(player, PathkindledAttributes.DRAWING_SPEED))
                    / LEFT_BY_THE_GAME;
            event.getInput().leftImpulse *= share;
            event.getInput().forwardImpulse *= share;
        }
    }
}
