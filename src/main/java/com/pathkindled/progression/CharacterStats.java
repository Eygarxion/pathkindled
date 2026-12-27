package com.pathkindled.progression;

import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.combat.CombatEvents;
import com.pathkindled.combat.PathkindledAttributes;
import com.pathkindled.combat.Powers;
import com.pathkindled.config.Balance;
import com.pathkindled.resource.Resources;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public final class CharacterStats {
    public enum Unit {
        NUMBER,
        PER_SECOND,
        PERCENT,
        BONUS_PERCENT
    }

    public record Row(String key, Unit unit, double value, double maximum) {}

    private CharacterStats() {}

    public static List<Row> of(Player player) {
        List<Row> rows = new ArrayList<>();
        rows.add(new Row(
                "level",
                Unit.NUMBER,
                player.getData(CharacterAttachments.CHARACTER).level(),
                Leveling.MAX_LEVEL));
        rows.add(new Row("health", Unit.NUMBER, player.getHealth(), player.getMaxHealth()));
        if (Resources.available(player)) {
            rows.add(new Row("mana", Unit.NUMBER, Resources.current(player), Resources.maximum(player)));
            rows.add(new Row(
                    "mana_regeneration",
                    Unit.PER_SECOND,
                    Balance.manaRegenPerSecond
                            * (1.0 + PathkindledAttributes.value(player, PathkindledAttributes.RESOURCE_REGENERATION)),
                    0.0));
        }
        rows.add(new Row("attack_damage", Unit.NUMBER, Powers.attack(player), 0.0));
        rows.add(new Row("attack_speed", Unit.PER_SECOND, player.getAttributeValue(Attributes.ATTACK_SPEED), 0.0));
        rows.add(new Row(
                "critical_chance",
                Unit.PERCENT,
                PathkindledAttributes.value(player, PathkindledAttributes.CRITICAL_CHANCE),
                0.0));
        rows.add(new Row(
                "critical_damage",
                Unit.PERCENT,
                CombatEvents.CRITICAL_MULTIPLIER
                        + PathkindledAttributes.value(player, PathkindledAttributes.CRITICAL_DAMAGE),
                0.0));
        rows.add(new Row(
                "spell_power",
                Unit.NUMBER,
                PathkindledAttributes.value(player, PathkindledAttributes.SPELL_POWER),
                0.0));
        rows.add(new Row(
                "healing_power",
                Unit.NUMBER,
                PathkindledAttributes.value(player, PathkindledAttributes.HEALING_POWER),
                0.0));
        rows.add(new Row(
                "cooldown_reduction",
                Unit.PERCENT,
                PathkindledAttributes.value(player, PathkindledAttributes.COOLDOWN_REDUCTION),
                0.0));
        rows.add(new Row("armor", Unit.NUMBER, player.getAttributeValue(Attributes.ARMOR), 0.0));
        rows.add(new Row("armor_toughness", Unit.NUMBER, player.getAttributeValue(Attributes.ARMOR_TOUGHNESS), 0.0));
        rows.add(new Row(
                "magic_resistance",
                Unit.NUMBER,
                PathkindledAttributes.value(player, PathkindledAttributes.MAGIC_RESISTANCE),
                0.0));
        rows.add(new Row(
                "movement_speed", Unit.PERCENT, player.getAttributeValue(Attributes.MOVEMENT_SPEED) / 0.1, 0.0));
        rows.add(new Row(
                "poison_damage",
                Unit.BONUS_PERCENT,
                PathkindledAttributes.value(player, PathkindledAttributes.POISON_DAMAGE),
                0.0));
        rows.add(new Row(
                "bleed_damage",
                Unit.BONUS_PERCENT,
                PathkindledAttributes.value(player, PathkindledAttributes.BLEED_DAMAGE),
                0.0));
        return rows;
    }
}
