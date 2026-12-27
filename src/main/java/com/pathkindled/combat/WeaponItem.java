package com.pathkindled.combat;

import com.pathkindled.ultimate.Ultimate;
import com.pathkindled.ultimate.UltimateTier;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

public final class WeaponItem extends SwordItem implements PathkindledWeapon {
    private final WeaponFamily family;
    private final float attackDamage;
    private final Ultimate ultimate;

    public WeaponItem(WeaponFamily family, Tier tier, Properties properties) {
        super(
                tier,
                properties.attributes(SwordItem.createAttributes(
                        tier,
                        family.attackDamage(tier) - 1.0F - tier.getAttackDamageBonus(),
                        family.attacksPerSecond() - 4.0F)));
        this.family = family;
        this.attackDamage = family.attackDamage(tier);
        this.ultimate = null;
    }

    public WeaponItem(Ultimate ultimate) {
        super(
                UltimateTier.INSTANCE,
                PathkindledWeapon.ultimate(new Properties())
                        .attributes(SwordItem.createAttributes(
                                UltimateTier.INSTANCE,
                                ultimate.power() - 1.0F - Ultimate.TIER_BONUS,
                                ultimate.attacksPerSecond() - 4.0F)));
        this.family = ultimate.family();
        this.attackDamage = ultimate.power();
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
        return getTier();
    }

    public float attackDamage() {
        return attackDamage;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && player.getOffhandItem().getUseAnimation() != UseAnim.NONE) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide()) {
            return InteractionResultHolder.consume(stack);
        }
        return WeaponAbilities.tryUse(player, hand) == WeaponAbilities.Result.ACTIVATED
                ? InteractionResultHolder.consume(stack)
                : InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        describe(stack, tooltip);
    }
}
