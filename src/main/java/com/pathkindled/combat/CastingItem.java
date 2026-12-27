package com.pathkindled.combat;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.kit.Flavor;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitBolt;
import com.pathkindled.kit.KitBolt.Look;
import com.pathkindled.kit.Vfx;
import com.pathkindled.resource.Resources;
import com.pathkindled.ultimate.Ultimate;
import com.pathkindled.ultimate.UltimateTier;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class CastingItem extends Item implements PathkindledWeapon {
    private static final double BOOK = 0.6, OTHERS = 0.8, SKULL = 0.7, HOLY = 1.0;

    public static final float BOLT_MANA = 3.0F;

    public static final int BOLT_LEAVES = 3;

    private final WeaponFamily family;
    private final Tier tier;
    private final Ultimate ultimate;

    public CastingItem(WeaponFamily family, Tier tier, Properties properties) {
        super(properties.durability(tier.getUses()).attributes(attributes(family, tier)));
        this.family = family;
        this.tier = tier;
        this.ultimate = null;
    }

    public CastingItem(Ultimate ultimate) {
        super(PathkindledWeapon.ultimate(new Properties())
                .durability(UltimateTier.INSTANCE.getUses())
                .attributes(attributes(ultimate.family(), UltimateTier.INSTANCE)));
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

    private static ItemAttributeModifiers attributes(WeaponFamily family, Tier tier) {
        var builder = ItemAttributeModifiers.builder()
                .add(
                        PathkindledAttributes.SPELL_POWER,
                        new AttributeModifier(
                                Pathkindled.id("weapon_spell_power"),
                                family.power(tier) - 1.0,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(
                                BASE_ATTACK_SPEED_ID,
                                family.attacksPerSecond() - 4.0,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND);
        if (family == WeaponFamily.HOLY_STAFF) {
            builder.add(
                    PathkindledAttributes.HEALING_POWER,
                    new AttributeModifier(
                            Pathkindled.id("weapon_healing_power"),
                            4.0 + 1.25 * tier.getAttackDamageBonus(),
                            AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
        }
        if (family == WeaponFamily.MAGIC_SKULL) {
            builder.add(
                    PathkindledAttributes.HELPER_POWER,
                    new AttributeModifier(
                            Pathkindled.id("weapon_helper_power"),
                            0.04 + 0.025 * tier.getAttackDamageBonus(),
                            AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
        }
        return builder.build();
    }

    @Override
    public WeaponFamily family() {
        return family;
    }

    @Override
    public Tier tier() {
        return tier;
    }

    public Flavor flavor() {
        return switch (family) {
            case HOLY_STAFF -> Flavor.HOLY;
            case MAGIC_SKULL -> Flavor.DARK;
            case SPELL_BOOK -> Flavor.SPIRIT;
            default -> Flavor.STORM;
        };
    }

    public double boltShare() {
        return switch (family) {
            case SPELL_BOOK -> BOOK;
            case MAGIC_SKULL -> SKULL;
            case HOLY_STAFF -> HOLY;
            default -> OTHERS;
        };
    }

    public static int pace(Player player) {
        return Math.max(4, (int) Math.round(20.0 / Math.max(0.2, player.getAttributeValue(Attributes.ATTACK_SPEED))));
    }

    public static boolean castBolt(Player player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof CastingItem item)
                || !player.isAlive()
                || player.isSpectator()
                || player.isUsingItem()
                || Controls.isStunned(player)) {
            return false;
        }
        var state = player.getData(CharacterAttachments.KIT);
        if (player.tickCount - state.lastBolt < pace(player) - 1) {
            return false;
        }
        if (!Resources.canAfford(player, BOLT_MANA)) {
            player.displayClientMessage(Component.translatable("message.pathkindled.no_mana"), true);
            return false;
        }
        state.lastBolt = player.tickCount;
        Vfx.animate(
                player,
                switch (item.family) {
                    case SPELL_BOOK -> "book_bolt";
                    case MAGIC_SKULL -> "skull_bolt";
                    case HOLY_STAFF -> "holy_bolt";
                    default -> "staff_bolt";
                });
        if (player.level() instanceof ServerLevel level) {
            (switch (item.family) {
                        case SPELL_BOOK -> Fx.BOOK_CAST;
                        case MAGIC_SKULL -> Fx.SKULL_CAST;
                        case HOLY_STAFF -> Fx.HOLY_CAST;
                        default -> Fx.STAFF_CAST;
                    })
                    .on(level, player, 1.0, BOLT_LEAVES + 6);
        }
        Casts.schedule(player, BOLT_LEAVES, caster -> {
            if (!caster.getMainHandItem().is(item) || !Resources.consume(caster, BOLT_MANA)) {
                return;
            }
            float amount = (float) (Powers.spell(caster) * item.boltShare());
            Look look =
                    switch (item.family) {
                        case SPELL_BOOK -> Look.GLYPH;
                        case MAGIC_SKULL -> Look.WISP;
                        case HOLY_STAFF -> Look.DAWN;
                        default -> Look.ARCANE;
                    };
            Fx lands =
                    switch (item.family) {
                        case SPELL_BOOK -> Fx.GLYPH_HIT;
                        case MAGIC_SKULL -> Fx.WISP_HIT;
                        case HOLY_STAFF -> Fx.DAWN_HIT;
                        default -> Fx.ARCANE_HIT;
                    };
            new KitBolt(caster, look, item.flavor())
                    .size(item.family == WeaponFamily.SPELL_BOOK ? 0.7 : 0.8)
                    .life(24)
                    .onHit((bolt, victim) -> Afflictions.hurt(
                            victim,
                            Powers.source(
                                    (ServerLevel) caster.level(),
                                    Powers.ARCANE_BOLT,
                                    null,
                                    caster,
                                    bolt.cameFrom(victim)),
                            amount))
                    .onEnd((bolt, where) -> lands.at((ServerLevel) caster.level(), where, bolt.getYRot(), 1.0, 12))
                    .shoot(caster, 1.7, 0.0);
        });
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND
                && player.getOffhandItem().getUseAnimation() != UseAnim.NONE
                && player.tickCount - player.getData(CharacterAttachments.KIT).abilityKey > 2) {
            return InteractionResultHolder.pass(stack);
        }
        if (family == WeaponFamily.HOLY_STAFF) {
            return HolyStaffHealing.begin(level, player, hand);
        }
        if (level.isClientSide()) {
            return InteractionResultHolder.consume(stack);
        }
        return useAbility(player, hand) ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    boolean useAbility(Player player, InteractionHand hand) {
        if (family == WeaponFamily.HOLY_STAFF
                || WeaponAbilities.tryUse(player, hand) != WeaponAbilities.Result.ACTIVATED) {
            return false;
        }
        player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        return true;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return family == WeaponFamily.HOLY_STAFF ? HolyStaffHealing.ticks(stack) : 0;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (!level.isClientSide() && user instanceof Player player) {
            HolyStaffHealing.keep(player, left);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
        if (!level.isClientSide() && user instanceof Player player) {
            HolyStaffHealing.cancel(player);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!level.isClientSide() && user instanceof Player player) {
            HolyStaffHealing.finish(player, stack);
        }
        return stack;
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return tier.getEnchantmentValue();
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return tier.getRepairIngredient().test(repair);
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos at, Player player) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        describe(stack, tooltip, (int) BOLT_MANA);
    }
}
