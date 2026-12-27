package com.pathkindled.ultimate;

import static com.pathkindled.ultimate.Boon.*;

import com.pathkindled.Pathkindled;
import com.pathkindled.combat.UltimateArts;
import com.pathkindled.combat.WeaponAbility;
import com.pathkindled.combat.WeaponFamily;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public enum Ultimate {
    FIRST_NIGHT(
            WeaponFamily.DAGGER,
            0xB482FF,
            () -> UltimateArts.NIGHT_OF_BLADES,
            n(POWER, .10),
            n(BACKSTAB, .25),
            n(BLEED, 0),
            n(POISON, 0),
            n(HASTE, .10),
            n(ART_COOLDOWN, .15),
            n(ART_COUNT, 4),
            n(ART_POWER, .30),
            n(ART_POWER, .15),
            n(KILL_HASTE, .25),
            n(KILL_RESET, 3),
            n(CRIT, .10),
            n(WONDER, 0),
            n(WONDER, 0)),
    MOONREND(
            WeaponFamily.KATANA,
            0xB8DCFF,
            () -> UltimateArts.MOONRISE,
            n(POWER, .10),
            n(HASTE, .08),
            n(FROST, .25),
            n(SUNDER, .15),
            n(CRIT, .10),
            n(ART_COOLDOWN, .15),
            n(ART_REACH, .35),
            n(ART_POWER, .30),
            n(ART_HEAL, .04),
            n(KILL_HEAL, .06),
            n(KILL_FURY, .20),
            n(LEECH, .04),
            n(WONDER, 0),
            n(WONDER, 0)),
    OATHKEEPER(
            WeaponFamily.ARMING_SWORD,
            0xFFDC7C,
            () -> UltimateArts.JUDGEMENT,
            n(POWER, .10),
            n(GIANT, .15),
            n(LEECH, .05),
            n(EXPOSE, .12),
            n(OPENER, .25),
            n(ART_COOLDOWN, .15),
            n(ART_REACH, .30),
            n(ART_POWER, .35),
            n(ART_SHIELD, .10),
            n(GUARD, .08),
            n(KILL_SHIELD, .10),
            n(HEALTH, 4),
            n(WONDER, 0),
            n(WONDER, 0)),
    STORMSPLITTER(
            WeaponFamily.BATTLE_AXE,
            0x74D0FF,
            () -> UltimateArts.THUNDERFALL,
            n(POWER, .10),
            n(SUNDER, .15),
            n(CHAIN, .30),
            n(STUN, 8),
            n(CRIT_POWER, .25),
            n(ART_COOLDOWN, .15),
            n(ART_COUNT, 3),
            n(ART_POWER, .30),
            n(ART_POWER, .15),
            n(KILL_BLAST, .60),
            n(STRIDE, .08),
            n(HASTE, .08),
            n(WONDER, 0),
            n(WONDER, 0)),
    JADE_TITAN(
            WeaponFamily.GAUNTLET,
            0x74F0B4,
            () -> UltimateArts.TITANS_FIST,
            n(POWER, .10),
            n(HASTE, .08),
            n(STUN, 6),
            n(ECHO, .50),
            n(CROWD, .04),
            n(ART_COOLDOWN, .15),
            n(ART_REACH, .30),
            n(ART_POWER, .30),
            n(ART_SHIELD, .10),
            n(GUARD, .10),
            n(KILL_FURY, .20),
            n(HEALTH, 6),
            n(WONDER, 0),
            n(WONDER, 0)),
    ASHEN_WYRM(
            WeaponFamily.GREATSWORD,
            0xFF9040,
            () -> UltimateArts.WYRMFIRE,
            n(POWER, .10),
            n(CROWD, .04),
            n(BURN, .40),
            n(SUNDER, .20),
            n(CRIT, .08),
            n(ART_COOLDOWN, .12),
            n(ART_REACH, .25),
            n(ART_POWER, .30),
            n(ART_HEAL, .04),
            n(KILL_BLAST, .60),
            n(KILL_HEAL, .08),
            n(GIANT, .15),
            n(WONDER, 0),
            n(WONDER, 0)),
    WORLDCLEAVER(
            WeaponFamily.GREAT_AXE,
            0xFF5058,
            () -> UltimateArts.SUNDERED_EARTH,
            n(POWER, .10),
            n(EXECUTE, .25),
            n(LEECH, .06),
            n(SUNDER, .25),
            n(HASTE, .08),
            n(ART_COOLDOWN, .12),
            n(ART_REACH, .35),
            n(ART_POWER, .35),
            n(ART_POWER, .15),
            n(KILL_FURY, .25),
            n(KILL_RESET, 4),
            n(CRIT_POWER, .30),
            n(WONDER, 0),
            n(WONDER, 0)),
    HEART_OF_THE_FORGE(
            WeaponFamily.WAR_HAMMER,
            0xFFB040,
            () -> UltimateArts.ERUPTION,
            n(POWER, .10),
            n(SUNDER, .15),
            n(BURN, .40),
            n(STUN, 5),
            n(GIANT, .20),
            n(ART_COOLDOWN, .12),
            n(ART_REACH, .25),
            n(ART_POWER, .30),
            n(ART_SHIELD, .12),
            n(GUARD, .10),
            n(KILL_SHIELD, .12),
            n(HEALTH, 6),
            n(WONDER, 0),
            n(WONDER, 0)),
    SKYPIERCER(
            WeaponFamily.SPEAR,
            0x9CE8FF,
            () -> UltimateArts.HEAVENS_LANCE,
            n(POWER, .10),
            n(OPENER, .30),
            n(SUNDER, .18),
            n(ECHO, .50),
            n(HASTE, .08),
            n(ART_COOLDOWN, .15),
            n(ART_COUNT, 2),
            n(ART_POWER, .25),
            n(ART_REACH, .25),
            n(STRIDE, .10),
            n(KILL_RESET, 3),
            n(CRIT, .10),
            n(WONDER, 0),
            n(WONDER, 0)),
    LAST_HARVEST(
            WeaponFamily.SCYTHE,
            0x5CF0D0,
            () -> UltimateArts.HARVEST_OF_SOULS,
            n(POWER, .10),
            n(LEECH, .04),
            n(DECAY, .35),
            n(FROST, .30),
            n(CROWD, .05),
            n(ART_COOLDOWN, .15),
            n(ART_REACH, .25),
            n(ART_POWER, .30),
            n(ART_HEAL, .04),
            n(KILL_HEAL, .08),
            n(KILL_BLAST, .70),
            n(EXECUTE, .20),
            n(WONDER, 0),
            n(WONDER, 0)),
    THORNSONG(
            WeaponFamily.SHORT_BOW,
            0x9CF078,
            () -> UltimateArts.SONG_OF_THORNS,
            n(POWER, .10),
            n(HASTE, .10),
            n(POISON, 0),
            n(BLEED, 0),
            n(CRIT, .10),
            n(ART_COOLDOWN, .15),
            n(ART_COUNT, 4),
            n(ART_POWER, .30),
            n(ART_POWER, .15),
            n(STRIDE, .10),
            n(KILL_HEAL, .07),
            n(OPENER, .25),
            n(WONDER, 0),
            n(WONDER, 0)),
    STARFALL(
            WeaponFamily.LONG_BOW,
            0xFFE898,
            () -> UltimateArts.FALLING_STARS,
            n(POWER, .10),
            n(GIANT, .15),
            n(BURN, .35),
            n(EXPOSE, .12),
            n(CRIT_POWER, .30),
            n(ART_COOLDOWN, .15),
            n(ART_COUNT, 3),
            n(ART_POWER, .30),
            n(ART_REACH, .25),
            n(KILL_RESET, 3),
            n(KILL_FURY, .20),
            n(OPENER, .25),
            n(WONDER, 0),
            n(WONDER, 0)),
    BRASS_SWARM(
            WeaponFamily.REPEATING_CROSSBOW,
            0xF0C060,
            () -> UltimateArts.THE_SWARM,
            n(POWER, .10),
            n(HASTE, .10),
            n(CHAIN, .25),
            n(POISON, 0),
            n(CRIT, .10),
            n(ART_COOLDOWN, .15),
            n(ART_COUNT, 5),
            n(ART_POWER, .25),
            n(ART_POWER, .15),
            n(KILL_BLAST, .60),
            n(KILL_RESET, 2),
            n(SUNDER, .12),
            n(WONDER, 0),
            n(WONDER, 0)),
    WRATH_OF_THE_SIEGE(
            WeaponFamily.HEAVY_CROSSBOW,
            0xFF8848,
            () -> UltimateArts.SIEGE_SHOT,
            n(POWER, .10),
            n(SUNDER, .20),
            n(BURN, .40),
            n(STUN, 4),
            n(GIANT, .20),
            n(ART_COOLDOWN, .12),
            n(ART_REACH, .30),
            n(ART_POWER, .30),
            n(ART_POWER, .15),
            n(GUARD, .08),
            n(KILL_BLAST, .70),
            n(CRIT_POWER, .30),
            n(WONDER, 0),
            n(WONDER, 0)),
    AXIS_OF_ETERNITY(
            WeaponFamily.SPELL_STAFF,
            0xC890FF,
            () -> UltimateArts.TURN_OF_THE_WORLD,
            n(POWER, .10),
            n(HASTE, .10),
            n(CHAIN, .30),
            n(FROST, .30),
            n(CRIT, .08),
            n(ART_COOLDOWN, .15),
            n(ART_REACH, .30),
            n(ART_POWER, .30),
            n(ART_SHIELD, .10),
            n(KILL_MANA, 8),
            n(KILL_RESET, 3),
            n(GIANT, .15),
            n(WONDER, 0),
            n(WONDER, 0)),
    THE_UNWRITTEN(
            WeaponFamily.SPELL_BOOK,
            0x70ECFF,
            () -> UltimateArts.UNWRITTEN_VERDICT,
            n(POWER, .10),
            n(HASTE, .10),
            n(EXPOSE, .12),
            n(DECAY, .35),
            n(CRIT_POWER, .30),
            n(ART_COOLDOWN, .15),
            n(ART_COUNT, 4),
            n(ART_POWER, .30),
            n(ART_POWER, .15),
            n(KILL_MANA, 8),
            n(KILL_HEAL, .06),
            n(OPENER, .25),
            n(WONDER, 0),
            n(WONDER, 0)),
    NAMELESS_KING(
            WeaponFamily.MAGIC_SKULL,
            0x74F0A0,
            () -> UltimateArts.KINGS_TRIBUTE,
            n(POWER, .10),
            n(LEECH, .04),
            n(DECAY, .40),
            n(WEAKEN, .15),
            n(EXECUTE, .20),
            n(ART_COOLDOWN, .15),
            n(ART_COUNT, 3),
            n(ART_POWER, .30),
            n(ART_HEAL, .04),
            n(KILL_SHIELD, .10),
            n(KILL_MANA, 8),
            n(HEALTH, 4),
            n(WONDER, 0),
            n(WONDER, 0)),
    DAWNBRINGER(
            WeaponFamily.HOLY_STAFF,
            0xFFC8A8,
            () -> UltimateArts.DAYBREAK,
            n(POWER, .10),
            n(HASTE, .10),
            n(BURN, .30),
            n(EXPOSE, .12),
            n(CRIT, .08),
            n(ART_COOLDOWN, .15),
            n(ART_REACH, .40),
            n(ART_POWER, .25),
            n(ART_SHIELD, .10),
            n(GUARD, .08),
            n(KILL_MANA, 8),
            n(HEALTH, 4),
            n(WONDER, 0),
            n(WONDER, 0)),
    LAST_WALL(
            WeaponFamily.SHIELD,
            0x80C8FF,
            () -> UltimateArts.THE_GATE_STANDS,
            n(ARMOR, 3),
            n(HEALTH, 4),
            n(GUARD, .10),
            n(THORNS, .35),
            n(STEADY, .40),
            n(ART_COOLDOWN, .20),
            n(ART_REACH, .40),
            n(ART_POWER, .40),
            n(ART_SHIELD, .12),
            n(KILL_SHIELD, .12),
            n(KILL_HEAL, .08),
            n(HEALTH, 4),
            n(WONDER, 0),
            n(WONDER, 0)),
    KINGSLAYER(
            WeaponFamily.ARMING_SWORD,
            0xFFC850,
            () -> UltimateArts.FALL_OF_THE_CROWN,
            n(POWER, .10),
            n(GIANT, .20),
            n(LEECH, .05),
            n(EXPOSE, .12),
            n(HASTE, .08),
            n(ART_COOLDOWN, .15),
            n(ART_REACH, .30),
            n(ART_POWER, .35),
            n(ART_HEAL, .04),
            n(KILL_FURY, .20),
            n(KILL_SHIELD, .10),
            n(CRIT, .10),
            n(WONDER, 0),
            n(WONDER, 0));

    public record Node(Boon boon, double value) {}

    public static final float TIER_BONUS = 8.0F;
    public static final double PER_LEVEL = 0.03;

    private final WeaponFamily family;
    private final int color;
    private final Supplier<WeaponAbility> ability;
    private final Node[] nodes;

    Ultimate(WeaponFamily family, int color, Supplier<WeaponAbility> ability, Node... nodes) {
        this.family = family;
        this.color = color;
        this.ability = ability;
        this.nodes = nodes;
    }

    private static Node n(Boon boon, double value) {
        return new Node(boon, value);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public ResourceLocation item() {
        return Pathkindled.id(id());
    }

    public WeaponFamily family() {
        return family;
    }

    public int color() {
        return color;
    }

    public WeaponAbility ability() {
        return ability.get();
    }

    public Node node(int index) {
        return nodes[index];
    }

    public int nodes() {
        return nodes.length;
    }

    public float power() {
        return family.power(UltimateTier.INSTANCE) + (this == KINGSLAYER ? 1.0F : 0.0F);
    }

    public float attacksPerSecond() {
        return this == KINGSLAYER ? 1.6F : family.attacksPerSecond();
    }

    public Component nodeName(int node) {
        return Component.translatable("ultimate.pathkindled." + id() + "." + node);
    }

    public Component nodeText(int node) {
        return nodes[node].boon() == WONDER
                ? Component.translatable("ultimate.pathkindled." + id() + "." + node + ".text")
                : nodes[node].boon().text(nodes[node].value());
    }

    public double value(UltimateData data, Boon boon) {
        double sum = 0.0;
        for (int index = 0; index < nodes.length; index++) {
            if (nodes[index].boon() == boon && data.has(index)) {
                sum += nodes[index].value();
            }
        }
        return sum;
    }

    public boolean has(UltimateData data, Boon boon) {
        for (int index = 0; index < nodes.length; index++) {
            if (nodes[index].boon() == boon && data.has(index)) {
                return true;
            }
        }
        return false;
    }

    public double raised(ItemStack stack) {
        UltimateData data = UltimateData.get(stack);
        return 1.0 + PER_LEVEL * data.level() + value(data, POWER);
    }
}
