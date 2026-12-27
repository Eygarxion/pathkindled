package com.pathkindled.client.skill;

import com.pathkindled.character.CharacterClass;
import com.pathkindled.character.CharacterData;
import com.pathkindled.client.KeyIcons;
import com.pathkindled.combat.Powers;
import com.pathkindled.progression.CharacterStats;
import com.pathkindled.skill.Abilities;
import com.pathkindled.skill.AbilitySlot;
import com.pathkindled.skill.SkillCatalog;
import com.pathkindled.skill.SkillDefinition;
import com.pathkindled.skill.SkillFacts;
import com.pathkindled.skill.SkillLedger;
import com.pathkindled.skill.SkillRules;
import com.pathkindled.skill.SkillTree;
import com.pathkindled.skill.SkillWording;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

final class SkillTooltip {
    private static final int TEXT_WIDTH = 190, LINE = 10, GAP = 5, PADDING = 6;
    private static final int TEXT = 0xFFE6ECFA,
            MUTED = 0xFF93A2C4,
            VALUE = 0xFFFFFFFF,
            GOOD = 0xFF7BE0A2,
            BAD = 0xFFF08A8A,
            AMBER = 0xFFFFD36A;
    private static final String KEY = "screen.pathkindled.skills.tooltip.";
    // the font has no check mark
    private static final String[] CHECK = {"      #", "     ##", "#   ## ", "## ##  ", " ###   ", "  #    "};

    private record Line(FormattedCharSequence text, int color, boolean check) {
        int height() {
            return text == null ? GAP : LINE;
        }

        int width(Font font) {
            return text == null ? 0 : font.width(text) + (check ? CHECK[0].length() + 4 : 0);
        }
    }

    record Context(
            CharacterData data, CharacterClass characterClass, SkillCatalog catalog, SkillTree tree, int accent) {}

    private final Font font;
    private final Context context;
    private final SkillDefinition skill;
    private final SkillLedger ledger;
    private final int textWidth;
    private final List<Line> lines = new ArrayList<>();

    private SkillTooltip(Font font, Context context, SkillDefinition skill, int textWidth) {
        this.font = font;
        this.context = context;
        this.skill = skill;
        this.ledger = context.data().skills();
        this.textWidth = textWidth;
    }

    static void draw(
            GuiGraphics graphics,
            Font font,
            Context context,
            SkillDefinition skill,
            int mouseX,
            int mouseY,
            int width,
            int height) {
        SkillTooltip tooltip = new SkillTooltip(font, context, skill, Math.min(TEXT_WIDTH, width - 24));
        tooltip.compose();
        tooltip.paint(graphics, mouseX, mouseY, width, height);
    }

    private void add(Component text, int color) {
        font.split(text, textWidth).forEach(part -> lines.add(new Line(part, color, false)));
    }

    private void gap() {
        lines.add(new Line(null, 0, false));
    }

    private void compose() {
        boolean learned = ledger.rank(skill.id()) > 0;
        add(title(skill), 0xFF000000 | context.accent());
        String type = "skill.pathkindled.type." + skill.type().id();
        add(
                skill.slot()
                        .map(slot -> Component.translatable(
                                slot == AbilitySlot.ULTIMATE
                                        ? type
                                        : type + "." + slot.name().toLowerCase(Locale.ROOT),
                                KeyIcons.of(SkillKeys.of(slot))))
                        .orElseGet(() -> Component.translatable(type)),
                MUTED);
        gap();

        Minecraft minecraft = Minecraft.getInstance();
        SkillWording wording = new SkillWording(minecraft.getLanguageManager().getSelected());
        Component sentence = skill.bonus()
                .map(bonus -> wording.attributeSentence(bonus, SkillTooltip::present, learned))
                .orElse(null);
        add(sentence != null ? sentence : Component.translatable(skill.descriptionKey()), TEXT);

        String path = skill.id().getPath(), folder = context.characterClass().id() + "/";
        if (path.startsWith(folder) && minecraft.player != null) {
            List<SkillFacts.Fact> facts = SkillFacts.of(
                    context.characterClass(),
                    path.substring(folder.length()),
                    node -> ledger.rank(ResourceLocation.fromNamespaceAndPath(
                                    skill.id().getNamespace(), folder + node))
                            > 0,
                    Abilities.cost(minecraft.player, skill.id()),
                    Abilities.cooldown(minecraft.player, skill.id()));
            if (!facts.isEmpty()) {
                gap();
            }
            for (SkillFacts.Fact fact : facts) {
                SkillWording.Line line = wording.line(fact, SkillTooltip::power);
                add(
                        Component.translatable("screen.pathkindled.fact.line", line.label())
                                .withStyle(Style.EMPTY.withColor(MUTED & 0xFFFFFF))
                                .append(line.value().copy().withStyle(Style.EMPTY.withColor(VALUE & 0xFFFFFF))),
                        TEXT);
            }
        }

        int before = lines.size();
        if (learned) {
            composeLearned();
        } else {
            composeUnlearned();
        }
        if (lines.size() > before) {
            lines.add(before, new Line(null, 0, false));
        }
    }

    private static double present(String key, boolean maximum) {
        for (CharacterStats.Row row : ClientSkills.stats()) {
            if (row.key().equals(key)) {
                return maximum ? row.maximum() : row.value();
            }
        }
        return Double.NaN;
    }

    private static double power(SkillFacts.Unit unit) {
        if (unit == SkillFacts.Unit.RANGED && !Powers.holdsBow(Minecraft.getInstance().player)) {
            return 0.0;
        }
        double value = present(
                switch (unit) {
                    case SPELL -> "spell_power";
                    case HEALING -> "healing_power";
                    default -> "attack_damage";
                },
                false);
        return Double.isNaN(value) ? 0.0 : value;
    }

    private static Component title(SkillDefinition skill) {
        return Component.translatable(skill.titleKey());
    }

    private void composeLearned() {
        boolean used = skill.slot()
                .map(slot -> skill.id().equals(ledger.slots().get(slot)))
                .orElse(false);
        lines.add(new Line(Component.translatable(KEY + "learned").getVisualOrderText(), GOOD, true));
        if (skill.slot().isPresent() && !used) {
            add(
                    Component.translatable(
                            KEY + "equip",
                            KeyIcons.mouse(0),
                            KeyIcons.of(SkillKeys.of(skill.slot().get()))),
                    MUTED);
        }
        long remaining = ledger.refundDeadline() - System.currentTimeMillis();
        if (remaining > 0L
                && SkillRules.nodeState(
                                context.catalog(),
                                context.characterClass(),
                                ledger,
                                context.data().level(),
                                skill.id(),
                                System.currentTimeMillis())
                        == SkillRules.NodeState.REFUNDABLE) {
            add(Component.translatable(KEY + "refund", KeyIcons.mouse(1), SkillTreeScreen.clock(remaining)), AMBER);
        }
    }

    private void composeUnlearned() {
        int before = lines.size();
        Optional<SkillDefinition> blocker = SkillRules.excludedBy(context.tree(), ledger, skill);
        blocker.ifPresent(other -> add(Component.translatable(KEY + "excluded_by", title(other)), BAD));
        if (blocker.isEmpty()) {
            List<ResourceLocation> missing = new ArrayList<>();
            skill.upgradeOf().filter(id -> ledger.rank(id) == 0).ifPresent(missing::add);
            boolean any = !skill.requireAll() && skill.requires().size() > 1;
            if (!any) {
                skill.requires().stream()
                        .filter(id -> ledger.rank(id) == 0 && !missing.contains(id))
                        .forEach(missing::add);
            }
            if (!missing.isEmpty()) {
                add(Component.translatable(KEY + (missing.size() == 1 ? "needs" : "needs_all"), names(missing)), BAD);
            }
            if (any && skill.requires().stream().noneMatch(id -> ledger.rank(id) > 0)) {
                add(Component.translatable(KEY + "needs_any", names(skill.requires())), BAD);
            }
            if (context.data().level() < skill.minLevel()) {
                add(Component.translatable(KEY + "needs_level", skill.minLevel()), BAD);
            }
            if (ledger.spent() < skill.requiredSpent()) {
                add(Component.translatable(KEY + "needs_points_spent", skill.requiredSpent()), BAD);
            }
        }
        if (lines.size() == before) {
            SkillRules.Result result = SkillRules.checkPurchase(
                    context.catalog(),
                    context.characterClass(),
                    ledger,
                    context.data().level(),
                    skill.id());
            if (!SkillRules.connected(context.tree(), ledger, skill)) {
                add(Component.translatable(KEY + "needs_neighbor"), BAD);
            } else if (result == SkillRules.Result.NOT_ENOUGH_POINTS) {
                add(Component.translatable(KEY + "needs_points"), BAD);
            } else if (result == SkillRules.Result.OK) {
                add(Component.translatable(KEY + "learn", KeyIcons.mouse(0)), GOOD);
                List<ResourceLocation> closed = skill.exclusiveGroup()
                        .map(group -> context.tree().skills().values().stream()
                                .filter(other -> !other.equals(skill)
                                        && other.exclusiveGroup().equals(skill.exclusiveGroup()))
                                .map(SkillDefinition::id)
                                .toList())
                        .orElse(List.of());
                if (!closed.isEmpty()) {
                    add(Component.translatable(KEY + "excludes", names(closed)), AMBER);
                }
            }
        }
    }

    private Component names(List<ResourceLocation> skills) {
        MutableComponent names = Component.empty();
        for (ResourceLocation id : skills) {
            SkillDefinition other = context.tree().skills().get(id);
            if (other != null) {
                names = names.getSiblings().isEmpty()
                        ? names.append(title(other))
                        : names.append(", ").append(title(other));
            }
        }
        return names;
    }

    private void paint(GuiGraphics graphics, int mouseX, int mouseY, int width, int height) {
        int boxWidth = lines.stream().mapToInt(line -> line.width(font)).max().orElse(0) + PADDING * 2;
        int boxHeight = lines.stream().mapToInt(Line::height).sum() + PADDING * 2 - 2;
        float scale = Math.min(1.0F, Math.min((height - 8.0F) / boxHeight, (width - 8.0F) / boxWidth));
        float shownWidth = boxWidth * scale, shownHeight = boxHeight * scale;
        float x = mouseX + 14 + shownWidth > width - 4 ? mouseX - 14 - shownWidth : mouseX + 14;
        x = Mth.clamp(x, 4.0F, Math.max(4.0F, width - shownWidth - 4.0F));
        float y = Mth.clamp(mouseY - 8, 4.0F, Math.max(4.0F, height - shownHeight - 4.0F));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 400.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.fill(-1, -1, boxWidth + 1, boxHeight + 1, 0xC0000000 | context.accent());
        graphics.fill(0, 0, boxWidth, boxHeight, 0xFF0C1430);
        int lineY = PADDING;
        boolean ruled = false;
        for (Line line : lines) {
            if (line.text() == null) {
                if (!ruled) {
                    graphics.fill(PADDING, lineY, boxWidth - PADDING, lineY + 1, 0x60000000 | context.accent());
                    ruled = true;
                }
            } else {
                int textX = PADDING;
                if (line.check()) {
                    drawCheck(graphics, textX, lineY + 1, line.color());
                    textX += CHECK[0].length() + 4;
                }
                graphics.drawString(font, line.text(), textX, lineY, line.color(), false);
            }
            lineY += line.height();
        }
        graphics.pose().popPose();
    }

    private static void drawCheck(GuiGraphics graphics, int x, int y, int color) {
        for (int row = 0; row < CHECK.length; row++) {
            for (int column = 0; column < CHECK[row].length(); column++) {
                if (CHECK[row].charAt(column) == '#') {
                    graphics.fill(x + column, y + row, x + column + 1, y + row + 1, color);
                }
            }
        }
    }
}
