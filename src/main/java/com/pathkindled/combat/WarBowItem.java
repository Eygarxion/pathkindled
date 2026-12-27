package com.pathkindled.combat;

import com.pathkindled.ultimate.Ultimate;
import com.pathkindled.ultimate.UltimateTier;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;

public final class WarBowItem extends BowItem implements PathkindledWeapon {
    private final WeaponFamily family;
    private final Tier tier;
    private final Ultimate ultimate;

    public WarBowItem(WeaponFamily family, Tier tier, Properties properties) {
        super(properties.durability(Math.round(tier.getUses() * 1.3F)).attributes(Ranged.attributes(family, tier)));
        this.family = family;
        this.tier = tier;
        this.ultimate = null;
    }

    public WarBowItem(Ultimate ultimate) {
        super(PathkindledWeapon.ultimate(new Properties())
                .durability(UltimateTier.INSTANCE.getUses())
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

    private float speed() {
        return family == WeaponFamily.LONG_BOW ? 3.7F : 2.4F;
    }

    public float drawn(LivingEntity shooter, int ticks) {
        float t = Math.min(1.0F, ticks / Ranged.fullDraw(shooter, family));
        return Math.min(1.0F, (t * t + t * 2.0F) / 3.0F);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity shooter, int left) {
        if (!(shooter instanceof Player player)) {
            return;
        }
        ItemStack ammo = player.getProjectile(stack);
        if (ammo.isEmpty()) {
            return;
        }
        int ticks = EventHooks.onArrowLoose(stack, level, player, getUseDuration(stack, shooter) - left, true);
        float power = ticks < 0 ? 0.0F : drawn(shooter, ticks);
        if (power < 0.1F) {
            return;
        }
        List<ItemStack> arrows = draw(stack, ammo, player);
        if (level instanceof ServerLevel server && !arrows.isEmpty()) {
            shoot(
                    server,
                    player,
                    player.getUsedItemHand(),
                    stack,
                    arrows,
                    power * speed(),
                    family == WeaponFamily.LONG_BOW ? 0.4F : 1.2F,
                    false,
                    null);
        }
        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS,
                1.0F,
                (family == WeaponFamily.LONG_BOW ? 0.8F : 1.25F)
                                / (level.getRandom().nextFloat() * 0.3F + 1.0F)
                        + power * 0.3F);
        player.awardStat(Stats.ITEM_USED.get(this));
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack ammo, ItemStack weapon) {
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
