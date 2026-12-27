package com.pathkindled.client.weapon;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.client.skill.SkillKeys;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.combat.WeaponFamily;
import com.pathkindled.network.WeaponSpecialPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class WeaponKey {
    private static boolean wasDown;
    private static boolean holding, standsIn, buttonDown;

    private WeaponKey() {}

    private static boolean isHeld(LocalPlayer player) {
        return player.getMainHandItem().getItem() instanceof PathkindledWeapon weapon
                && (weapon.family() == WeaponFamily.HOLY_STAFF || weapon.family() == WeaponFamily.SHIELD);
    }

    // The same key as a mouse button would trigger everything twice.
    private static boolean isDoubled(Minecraft minecraft) {
        KeyMapping key = SkillKeys.WEAPON;
        return key.same(minecraft.options.keyUse) || key.same(minecraft.options.keyAttack);
    }

    @SubscribeEvent
    public static void onTickStart(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        boolean clicked = false;
        while (SkillKeys.WEAPON.consumeClick()) {
            clicked = true;
        }
        boolean down = SkillKeys.WEAPON.isDown(), pressed = clicked && !wasDown;
        wasDown = down;
        if (player == null
                || minecraft.screen != null
                || player.isSpectator()
                || SkillKeys.WEAPON.isUnbound()
                || isDoubled(minecraft)) {
            holding = false;
            return;
        }
        if (pressed) {
            if (isHeld(player) && !player.isUsingItem()) {
                PacketDistributor.sendToServer(new WeaponSpecialPayload(true));
                player.getData(CharacterAttachments.KIT).abilityKey = player.tickCount;
                minecraft.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                holding = player.isUsingItem();
            } else {
                PacketDistributor.sendToServer(new WeaponSpecialPayload(true));
            }
        }
        holding &= player.isUsingItem();
        if (holding && down) {
            buttonDown = minecraft.options.keyUse.isDown();
            standsIn = true;
            minecraft.options.keyUse.setDown(true);
        }
    }

    @SubscribeEvent
    public static void onTickEnd(ClientTickEvent.Post event) {
        if (standsIn) {
            standsIn = false;
            Minecraft.getInstance().options.keyUse.setDown(buttonDown);
        }
    }
}
