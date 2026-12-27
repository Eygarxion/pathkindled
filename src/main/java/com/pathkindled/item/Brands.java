package com.pathkindled.item;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.CombatHit;
import com.pathkindled.combat.CombatModifier;
import com.pathkindled.combat.CombatModifiers;
import com.pathkindled.combat.Controls;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.combat.Powers;
import com.pathkindled.combat.WeaponFamily;
import com.pathkindled.kit.Dots;
import com.pathkindled.kit.Echo;
import com.pathkindled.kit.Fx;
import com.pathkindled.kit.KitState;
import com.pathkindled.resource.Resources;
import com.pathkindled.start.Deed;
import com.pathkindled.start.Deeds;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class Brands {
    static final double[] POWER = {0.05, 0.10};
    static final double[] BURN = {0.15, 0.25}, LEECH = {0.02, 0.04}, LEECH_MOST = {0.015, 0.03}, STAR = {0.50, 0.80};
    static final int[] VENOM = {1, 2}, EVERY = {4, 3}, MANA = {4, 6};
    static final double SLOW = 0.20;
    static final int SECONDS = 3;
    private static final String COUNT = "brand";

    private Brands() {}

    public static void register() {
        CombatModifiers.registerWorn(player -> Brand.inHand(player) != null, new CombatModifier() {
            @Override
            public void modifyDamage(CombatHit hit, int rank) {
                Brand brand = Brand.of(hit.weapon());
                if (brand != null) {
                    hit.addBonus((float) POWER[grade(brand)]);
                }
            }

            @Override
            public void afterHit(CombatHit hit, int rank) {
                Brand brand = Brand.of(hit.weapon());
                if (brand != null && hit.target().level() instanceof ServerLevel level) {
                    answer(level, hit, brand);
                }
            }
        });
    }

    static int grade(Brand brand) {
        return brand.great() ? 1 : 0;
    }

    private static void answer(ServerLevel level, CombatHit hit, Brand brand) {
        Player player = hit.attacker();
        LivingEntity target = hit.target();
        int grade = grade(brand);
        if (brand.kind() == Brand.Kind.SOUL) {
            Healing.heal(
                    player, (float) Math.min(player.getMaxHealth() * LEECH_MOST[grade], hit.damage() * LEECH[grade]));
        }
        if (!hit.basic() || !target.isAlive()) {
            return;
        }
        KitState state = player.getData(CharacterAttachments.KIT);
        if (state.gather(COUNT, player.tickCount, 200, EVERY[grade]) < EVERY[grade]) {
            return;
        }
        state.letGo(COUNT, player.tickCount);
        Deeds.done(player, Deed.MARK_ANSWERED);
        float strength = strength(player, hit.weapon());
        switch (brand.kind()) {
            case EMBER -> Dots.apply(target, Dots.Kind.BURN, player, (float) (strength * BURN[grade]), SECONDS * 20);
            case VENOM -> {
                Afflictions.applyPoison(target, player, VENOM[grade], 0.0F);
                Controls.slow(target, SLOW, SECONDS * 20);
            }
            case STAR -> {
                Echo.strike(player, target, strength * STAR[grade]);
                Resources.restore(player, MANA[grade]);
            }
            case SOUL -> Healing.heal(player, (float) (player.getMaxHealth() * LEECH_MOST[grade]));
        }
        Fx.BRAND_ANSWERS.on(level, target, 1.0, 16, brand.kind().color);
    }

    private static float strength(Player player, ItemStack weapon) {
        return weapon.getItem() instanceof PathkindledWeapon held
                        && held.family().style() == WeaponFamily.Style.CASTING
                ? Powers.spell(player)
                : Powers.attack(player);
    }

    public static List<String> numbers(Brand brand) {
        int grade = grade(brand);
        return switch (brand.kind()) {
            case EMBER -> List.of(percent(POWER[grade]), text(EVERY[grade]), text(SECONDS), percent(BURN[grade]));
            case SOUL ->
                List.of(percent(POWER[grade]), percent(LEECH[grade]), text(EVERY[grade]), percent(LEECH_MOST[grade]));
            case VENOM ->
                List.of(percent(POWER[grade]), text(EVERY[grade]), text(VENOM[grade]), percent(SLOW), text(SECONDS));
            case STAR -> List.of(percent(POWER[grade]), text(EVERY[grade]), percent(STAR[grade]), text(MANA[grade]));
        };
    }

    private static String text(double number) {
        return SetBonuses.number(number);
    }

    private static String percent(double share) {
        return SetBonuses.number(share * 100.0) + "%";
    }
}
