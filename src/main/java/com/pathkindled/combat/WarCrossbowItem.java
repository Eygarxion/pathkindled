package com.pathkindled.combat;

import com.pathkindled.ultimate.Ultimate;
import com.pathkindled.ultimate.UltimateTier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

public final class WarCrossbowItem extends CrossbowItem implements PathkindledWeapon {
    public static final int MAGAZINE = 5;
    private static final int PAUSE = 6;

    private final WeaponFamily family;
    private final Tier tier;
    private final Ultimate ultimate;

    public WarCrossbowItem(WeaponFamily family, Tier tier, Properties properties) {
        super(properties
                .durability(Math.round(tier.getUses() * 1.5F))
                .component(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
                .attributes(Ranged.attributes(family, tier)));
        this.family = family;
        this.tier = tier;
        this.ultimate = null;
    }

    public WarCrossbowItem(Ultimate ultimate) {
        super(PathkindledWeapon.ultimate(new Properties())
                .durability(UltimateTier.INSTANCE.getUses())
                .component(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
                .attributes(Ranged.attributes(ultimate.family(), UltimateTier.INSTANCE)));
        this.family = ultimate.family();
        this.tier = UltimateTier.INSTANCE;
        this.ultimate = ultimate;
    }

    @Override
    public Ultimate ultimate() {
        return ultimate;
    }

    @Override
    public Component getName(ItemStack stack) {
        return PathkindledWeapon.named(this, super.getName(stack));
    }

    @Override
    public WeaponFamily family() {
        return family;
    }

    @Override
    public Tier tier() {
        return tier;
    }

    private boolean heavy() {
        return family == WeaponFamily.HEAVY_CROSSBOW;
    }

    private float speed() {
        return heavy() ? 3.9F : 2.8F;
    }

    public float loading(ItemStack stack, LivingEntity shooter) {
        return Ranged.fullDraw(shooter, family) * CrossbowItem.getChargeDuration(stack, shooter) / 25.0F;
    }

    // vanilla stops showing the loading pose after 28 ticks, both crossbows take longer
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity shooter) {
        return 72_000;
    }

    private static List<ItemStack> loaded(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
                .getItems();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        List<ItemStack> bolts = loaded(stack);
        if (!bolts.isEmpty()) {
            if (level instanceof ServerLevel server) {
                int together =
                        Math.clamp(EnchantmentHelper.processProjectileCount(server, stack, player, 1), 1, bolts.size());
                shoot(
                        server,
                        player,
                        hand,
                        stack,
                        bolts.subList(0, together),
                        speed(),
                        heavy() ? 0.3F : 1.4F,
                        false,
                        null);
                stack.set(
                        DataComponents.CHARGED_PROJECTILES,
                        bolts.size() == together
                                ? ChargedProjectiles.EMPTY
                                : ChargedProjectiles.of(bolts.subList(together, bolts.size())));
                player.awardStat(Stats.ITEM_USED.get(this));
            }
            level.playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.CROSSBOW_SHOOT,
                    SoundSource.PLAYERS,
                    1.0F,
                    heavy() ? 0.75F : 1.35F);
            player.getCooldowns().addCooldown(this, heavy() ? PAUSE * 2 : PAUSE);
            return InteractionResultHolder.consume(stack);
        }
        if (player.getProjectile(stack).isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity shooter, ItemStack stack, int left) {
        if (!level.isClientSide()) {
            int used = getUseDuration(stack, shooter) - left, full = Math.round(loading(stack, shooter));
            if (used == Math.round(full * 0.2F) || used == Math.round(full * 0.55F)) {
                level.playSound(
                        null,
                        shooter.getX(),
                        shooter.getY(),
                        shooter.getZ(),
                        SoundEvents.CROSSBOW_LOADING_MIDDLE.value(),
                        SoundSource.PLAYERS,
                        0.5F,
                        heavy() ? 0.7F : 1.2F);
            }
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity shooter, int left) {
        if (getUseDuration(stack, shooter) - left < loading(stack, shooter)
                || !loaded(stack).isEmpty()) {
            return;
        }
        List<ItemStack> bolts = new ArrayList<>();
        for (int index = 0; index < (heavy() ? 1 : MAGAZINE); index++) {
            ItemStack ammo = shooter.getProjectile(stack);
            if (ammo.isEmpty()) {
                break;
            }
            bolts.addAll(draw(stack, ammo, shooter));
        }
        if (!bolts.isEmpty()) {
            stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(bolts));
            level.playSound(
                    null,
                    shooter.getX(),
                    shooter.getY(),
                    shooter.getZ(),
                    SoundEvents.CROSSBOW_LOADING_END.value(),
                    SoundSource.PLAYERS,
                    1.0F,
                    heavy() ? 0.8F : 1.2F);
        }
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack ammo, ItemStack weapon) {
        if (!heavy()) {
            BoltSeries.mark(arrow);
        }
        return Ranged.strengthen(arrow, power(weapon) / speed());
    }

    @Override
    protected void shootProjectile(
            LivingEntity shooter,
            Projectile arrow,
            int index,
            float velocity,
            float inaccuracy,
            float angle,
            LivingEntity target) {
        super.shootProjectile(shooter, arrow, index, velocity, inaccuracy, angle, target);
        Ranged.beginOutside(shooter, arrow);
    }

    @Override
    public int getEnchantmentValue() {
        return tier.getEnchantmentValue();
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return tier.getRepairIngredient().test(repair);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        describe(stack, tooltip);
        tooltip.add(Ranged.damageLine(this, stack));
    }
}
