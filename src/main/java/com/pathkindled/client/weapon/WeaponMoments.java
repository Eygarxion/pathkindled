package com.pathkindled.client.weapon;

import com.google.common.collect.MapMaker;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.combat.AbilityAnimations;
import com.pathkindled.client.motion.MotionPlayer;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.combat.WarBowItem;
import com.pathkindled.combat.WarCrossbowItem;
import com.pathkindled.combat.WeaponFamily;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class WeaponMoments {
    private static final int LOOSED = 4, CAST = 9;

    private static final class Moment {
        private int loosed = Integer.MIN_VALUE / 2, cast = Integer.MIN_VALUE / 2, bolts;
        private boolean drawn;
        private ItemStack held = ItemStack.EMPTY;
    }

    private static final Map<LivingEntity, Moment> MOMENTS =
            new MapMaker().weakKeys().makeMap();

    private static final Map<Integer, Long> BREATHS = new HashMap<>();

    private WeaponMoments() {}

    public static void cast(LivingEntity caster) {
        if (caster.getMainHandItem().getItem() instanceof PathkindledWeapon weapon
                && weapon.family().style() == WeaponFamily.Style.CASTING) {
            MOMENTS.computeIfAbsent(caster, key -> new Moment()).cast = caster.tickCount;
        }
    }

    static float abilityDraw(LivingEntity holder) {
        MotionPlayer playing = holder instanceof AbstractClientPlayer player ? AbilityAnimations.playing(player) : null;
        return playing == null ? -1.0F : playing.cue("draw", -1.0F);
    }

    static boolean abilityLoosed(LivingEntity holder) {
        MotionPlayer playing = holder instanceof AbstractClientPlayer player ? AbilityAnimations.playing(player) : null;
        return playing != null && playing.cue("loose", 0.0F) > 0.5F;
    }

    static boolean justLoosed(LivingEntity holder, ItemStack stack) {
        if (abilityLoosed(holder)) {
            return true;
        }
        Moment moment = holder == null ? null : MOMENTS.get(holder);
        return moment != null && holder.getMainHandItem() == stack && holder.tickCount - moment.loosed < LOOSED;
    }

    static float kick(LivingEntity holder, ItemStack stack, float partial) {
        if (abilityLoosed(holder)) {
            return 0.6F;
        }
        Moment moment = MOMENTS.get(holder);
        return moment == null || !justLoosed(holder, stack)
                ? 0.0F
                : Math.clamp(1.0F - (holder.tickCount - moment.loosed + partial) / LOOSED, 0.0F, 1.0F);
    }

    public static void breathe(int entity, int ticks) {
        if (Minecraft.getInstance().level != null) {
            BREATHS.put(entity, Minecraft.getInstance().level.getGameTime() + ticks);
        }
    }

    static boolean holdsBreath(LivingEntity holder) {
        Long until = BREATHS.get(holder.getId());
        return until != null && holder.level().getGameTime() <= until;
    }

    static boolean justCast(LivingEntity holder, ItemStack stack) {
        Moment moment = holder == null ? null : MOMENTS.get(holder);
        return moment != null && holder.getMainHandItem() == stack && holder.tickCount - moment.cast < CAST;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            BREATHS.clear();
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        for (Player player : minecraft.level.players()) {
            ItemStack stack = player.getMainHandItem();
            Moment moment = MOMENTS.get(player);
            if (!(stack.getItem() instanceof WarBowItem || stack.getItem() instanceof WarCrossbowItem)) {
                if (moment != null) {
                    moment.drawn = false;
                    moment.bolts = 0;
                    moment.held = ItemStack.EMPTY;
                }
                continue;
            }
            moment = moment == null ? MOMENTS.computeIfAbsent(player, key -> new Moment()) : moment;
            boolean same = moment.held.is(stack.getItem());
            int bolts = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
                    .getItems()
                    .size();
            boolean drawn = stack.getItem() instanceof WarBowItem bow
                    && player.isUsingItem()
                    && player.getUseItem() == stack
                    && bow.drawn(player, player.getTicksUsingItem()) >= 0.1F;
            if (same && (moment.drawn && !player.isUsingItem() || bolts < moment.bolts)) {
                moment.loosed = player.tickCount;
            }
            moment.held = stack;
            moment.drawn = drawn;
            moment.bolts = bolts;
        }
    }
}
