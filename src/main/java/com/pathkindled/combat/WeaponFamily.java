package com.pathkindled.combat;

import com.pathkindled.character.CharacterClass;
import com.pathkindled.kit.Dots;
import java.util.List;
import net.minecraft.world.item.Tier;

public enum WeaponFamily {
    // two attacks a second is exactly what the target's damage immunity lets through
    DAGGER("dagger", Style.MELEE, 2.0F, 0.75F, 2.0F, new BladeVolley(), CharacterClass.ASSASSIN),
    KATANA(
            "katana",
            Style.MELEE,
            3.0F,
            0.75F,
            1.7F,
            WeaponArts.CRESCENT_CUT,
            CharacterClass.ASSASSIN,
            CharacterClass.WARRIOR),
    ARMING_SWORD("arming_sword", Style.MELEE, 3.5F, 0.75F, 1.5F, new SwordRiposte(), CharacterClass.WARRIOR),
    BATTLE_AXE(
            "battle_axe",
            Style.MELEE,
            4.0F,
            1.0F,
            1.2F,
            WeaponArts.AXE_THROW,
            CharacterClass.BARBARIAN,
            CharacterClass.WARRIOR),
    GAUNTLET("gauntlet", Style.MELEE, 1.5F, 0.75F, 2.0F, WeaponArts.RUSHING_FIST, CharacterClass.BARBARIAN),
    GREATSWORD(
            "greatsword",
            Style.MELEE,
            5.5F,
            1.25F,
            1.0F,
            WeaponArts.GREAT_SWEEP,
            CharacterClass.WARRIOR,
            CharacterClass.BARBARIAN),
    GREAT_AXE("great_axe", Style.MELEE, 6.5F, 1.5F, 0.85F, WeaponArts.EXECUTIONER, CharacterClass.BARBARIAN),
    WAR_HAMMER(
            "war_hammer",
            Style.MELEE,
            7.0F,
            1.5F,
            0.8F,
            WeaponArts.GROUND_SLAM,
            CharacterClass.BARBARIAN,
            CharacterClass.WARRIOR),
    SPEAR("spear", Style.MELEE, 3.5F, 1.0F, 1.3F, WeaponArts.IMPALE, CharacterClass.WARRIOR),
    SCYTHE("scythe", Style.MELEE, 4.5F, 1.0F, 1.1F, WeaponArts.REAP, CharacterClass.ASSASSIN, CharacterClass.BARBARIAN),
    SHORT_BOW("short_bow", Style.BOW, 3.0F, 1.0F, 1.65F, WeaponArts.FAN_SHOT, CharacterClass.ARCHER),
    LONG_BOW("long_bow", Style.BOW, 7.0F, 1.5F, 0.65F, WeaponArts.FAR_SHOT, CharacterClass.ARCHER),
    REPEATING_CROSSBOW(
            "repeating_crossbow", Style.CROSSBOW, 2.0F, 0.75F, 0.57F, WeaponArts.BOLT_STORM, CharacterClass.ARCHER),
    HEAVY_CROSSBOW(
            "heavy_crossbow", Style.CROSSBOW, 9.0F, 2.0F, 0.44F, WeaponArts.BLASTING_BOLT, CharacterClass.ARCHER),
    SPELL_STAFF("spell_staff", Style.CASTING, 4.0F, 1.25F, 1.2F, WeaponArts.ARCANE_BURST, CharacterClass.MAGE),
    SPELL_BOOK(
            "spell_book",
            Style.CASTING,
            3.5F,
            1.0F,
            1.6F,
            WeaponArts.PAGE_STORM,
            CharacterClass.MAGE,
            CharacterClass.SUMMONER),
    MAGIC_SKULL("magic_skull", Style.CASTING, 4.0F, 1.1F, 1.3F, WeaponArts.SOUL_DRAIN, CharacterClass.SUMMONER),
    HOLY_STAFF("holy_staff", Style.CASTING, 2.5F, 0.75F, 1.2F, WeaponArts.MENDING_LIGHT, CharacterClass.HEALER),
    SHIELD("shield", Style.SHIELD, 0.0F, 0.0F, 4.0F, WeaponArts.PARRY, CharacterClass.WARRIOR, CharacterClass.HEALER);

    public enum Style {
        MELEE,
        BOW,
        CROSSBOW,
        CASTING,
        SHIELD
    }

    public static final float DAGGER_BACKSTAB_MULTIPLIER = 1.25F;
    public static final double AXE_SUNDER = 0.10;
    public static final int AXE_SUNDER_TICKS = 60;

    private final String id;
    private final Style style;
    private final float baseDamage;
    private final float damagePerTier;
    private final float attacksPerSecond;
    private final WeaponAbility ability;
    private final List<CharacterClass> suits;

    WeaponFamily(
            String id,
            Style style,
            float baseDamage,
            float damagePerTier,
            float attacksPerSecond,
            WeaponAbility ability,
            CharacterClass... suits) {
        this.id = id;
        this.style = style;
        this.baseDamage = baseDamage;
        this.damagePerTier = damagePerTier;
        this.attacksPerSecond = attacksPerSecond;
        this.ability = ability;
        this.suits = List.of(suits);
    }

    public List<CharacterClass> suits() {
        return suits;
    }

    public Style style() {
        return style;
    }

    public float power(Tier tier) {
        return attackDamage(tier);
    }

    public boolean isStaff() {
        return this == SPELL_STAFF || this == HOLY_STAFF || this == MAGIC_SKULL;
    }

    public boolean isGauntlet() {
        return this == GAUNTLET;
    }

    public String id() {
        return id;
    }

    public WeaponAbility ability() {
        return ability;
    }

    public float attackDamage(Tier tier) {
        return 1.0F + baseDamage + damagePerTier * tier.getAttackDamageBonus();
    }

    public float attacksPerSecond() {
        return attacksPerSecond;
    }

    void modifyDirectHit(CombatHit hit) {
        if (this == DAGGER && hit.backAttack()) {
            hit.multiplyDamage(DAGGER_BACKSTAB_MULTIPLIER);
        }
        if (this == BATTLE_AXE) {
            Dots.sunder(hit.target(), AXE_SUNDER, AXE_SUNDER_TICKS);
        }
    }
}
