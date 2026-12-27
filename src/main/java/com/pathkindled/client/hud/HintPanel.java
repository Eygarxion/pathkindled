package com.pathkindled.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.client.ClientSettings;
import com.pathkindled.client.KeyIcons;
import com.pathkindled.client.skill.SkillKeys;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.race.RacePowers;
import com.pathkindled.skill.Abilities;
import com.pathkindled.skill.AbilitySlot;
import com.pathkindled.start.FirstSteps;
import com.pathkindled.start.Hint;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

public final class HintPanel {
    private static final long SLIDE_MILLIS = 350L;
    private static final int TEXT_WIDTH = 150, PADDING = 7, MARGIN = 6, LINE = 10;
    private static final int TITLE = 0x86F2E4, TEXT = 0xE8E4DC;

    private static Hint shown;
    private static long since;
    private static long leaving;

    private HintPanel() {}

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            shown = null;
            return;
        }
        Optional<Hint> told = ClientSettings.hints()
                ? player.getExistingData(CharacterAttachments.FIRST_STEPS).flatMap(FirstSteps::hint)
                : Optional.empty();
        long now = Util.getMillis();
        if (shown != null && leaving == 0L && told.filter(hint -> hint == shown).isEmpty()) {
            leaving = now;
        }
        if (shown != null && leaving > 0L && now - leaving > SLIDE_MILLIS) {
            shown = null;
        }
        if (shown == null && told.isPresent()) {
            shown = told.get();
            since = now;
            leaving = 0L;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_IN, 1.1F, 0.6F));
        }
        if (shown == null || minecraft.options.hideGui) {
            return;
        }
        float in = Mth.clamp((now - since) / (float) SLIDE_MILLIS, 0.0F, 1.0F),
                out = leaving == 0L ? 0.0F : Mth.clamp((now - leaving) / (float) SLIDE_MILLIS, 0.0F, 1.0F);
        draw(graphics, minecraft, player, shown, in * (1.0F - out));
    }

    private static void draw(GuiGraphics graphics, Minecraft minecraft, LocalPlayer player, Hint hint, float presence) {
        if (presence < 0.03F) {
            return;
        }
        Font font = minecraft.font;
        List<FormattedCharSequence> title = font.split(title(hint, player), TEXT_WIDTH),
                lines = font.split(text(hint, minecraft, player), TEXT_WIDTH);
        int wide = Stream.concat(title.stream(), lines.stream())
                        .mapToInt(font::width)
                        .max()
                        .orElse(0)
                + 2 * PADDING
                + 3;
        int high = (title.size() + lines.size()) * LINE + 2 * PADDING;
        float eased = 1.0F - (1.0F - presence) * (1.0F - presence);
        int x = graphics.guiWidth()
                - MARGIN
                - wide
                + (ClientSettings.reducedMotion() ? 0 : Math.round((1.0F - eased) * (wide + MARGIN)));
        int y = Math.round(graphics.guiHeight() * 0.3F);
        int alpha = (int) (presence * 255.0F) << 24;
        RenderSystem.enableBlend();
        graphics.setColor(1.0F, 1.0F, 1.0F, presence);
        LevelUpNotice.nineSlice(graphics, x, y, wide, high);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.fill(x + 4, y + 5, x + 6, y + high - 5, alpha | TITLE);
        int at = y + PADDING + 1;
        for (FormattedCharSequence line : title) {
            graphics.drawString(font, line, x + PADDING + 3, at, alpha | TITLE, true);
            at += LINE;
        }
        for (FormattedCharSequence line : lines) {
            graphics.drawString(font, line, x + PADDING + 3, at, alpha | TEXT, true);
            at += LINE;
        }
    }

    private static Component title(Hint hint, LocalPlayer player) {
        String key = "hint.pathkindled." + hint.getSerializedName();
        return hint == Hint.RACE
                ? Component.translatable(
                        key,
                        RacePowers.of(player).map(RacePowers.Power::displayName).orElse(Component.empty()))
                : Component.translatable(key);
    }

    // The quests belong to the story mod, which is always there but not known here.
    private static KeyMapping quests(Minecraft minecraft) {
        return Stream.of(minecraft.options.keyMappings)
                .filter(key -> key.getName().equals("key.undying_crown.quests"))
                .findFirst()
                .orElse(null);
    }

    private static Component text(Hint hint, Minecraft minecraft, LocalPlayer player) {
        KeyMapping key =
                switch (hint) {
                    case TREE -> SkillKeys.OPEN_TREE;
                    case ABILITY ->
                        Stream.of(AbilitySlot.values())
                                .filter(slot -> Abilities.equipped(player, slot).isPresent())
                                .findFirst()
                                .map(SkillKeys::of)
                                .orElse(SkillKeys.of(AbilitySlot.PRIMARY));
                    case WEAPON ->
                        player.getMainHandItem().getItem() instanceof PathkindledWeapon weapon
                                        && weapon.abilityOnAttack()
                                ? minecraft.options.keyAttack
                                : minecraft.options.keyUse;
                    case RACE -> SkillKeys.RACE;
                    case BOOK -> quests(minecraft);
                    case MEAT, PLANTS -> null;
                };
        return Component.translatable(
                "hint.pathkindled." + hint.getSerializedName() + ".text",
                key == null ? Component.empty() : KeyIcons.of(key));
    }
}
