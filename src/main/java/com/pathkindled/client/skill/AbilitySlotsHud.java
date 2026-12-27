package com.pathkindled.client.skill;

import com.mojang.blaze3d.systems.RenderSystem;
import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterData;
import com.pathkindled.client.KeyIcons;
import com.pathkindled.client.fx.FxEngine;
import com.pathkindled.client.hud.ClientResources;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.combat.SwordRiposte;
import com.pathkindled.combat.WeaponKeys;
import com.pathkindled.combat.WeaponReadiness;
import com.pathkindled.kit.Fx;
import com.pathkindled.race.BloodPrice;
import com.pathkindled.race.RacePowers;
import com.pathkindled.race.RaceState;
import com.pathkindled.race.RaceTraits;
import com.pathkindled.race.Races;
import com.pathkindled.skill.Abilities;
import com.pathkindled.skill.AbilitySlot;
import com.pathkindled.skill.SkillDefinition;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public final class AbilitySlotsHud {
    static final ResourceLocation ATLAS =
            ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "textures/gui/skills/nodes.png");
    static final int ATLAS_WIDTH = 128, ATLAS_HEIGHT = 64;
    static final int SLOT_SIZE = 20, SLOT_V = 44;
    private static final int ICON = 32, SLOT_ICON = 16;
    private static final int HOTBAR_GAP = 32;
    private static final int PITCH = 22, ROW = 36;
    private static final int KEY_COVERS = 4;

    private static final long[] COOLDOWN_END = new long[AbilitySlot.values().length];
    private static final int[] COOLDOWN_TOTAL = new int[AbilitySlot.values().length];

    private static final Map<ResourceLocation, long[]> WEAPON_COOLDOWNS = new HashMap<>();

    private AbilitySlotsHud() {}

    public static void onWeaponCooldown(ResourceLocation ability, int remainingTicks, int total) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            WEAPON_COOLDOWNS.put(ability, new long[] {minecraft.level.getGameTime() + remainingTicks, total});
        }
    }

    public static void onCooldown(int slot, int remainingTicks, int total) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || slot < 0 || slot >= COOLDOWN_END.length) {
            return;
        }
        COOLDOWN_END[slot] = minecraft.level.getGameTime() + remainingTicks;
        if (total > 0) {
            COOLDOWN_TOTAL[slot] = total;
        } else if (remainingTicks > COOLDOWN_TOTAL[slot]) {
            COOLDOWN_TOTAL[slot] = remainingTicks;
        }
    }

    @EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onRegisterLayers(RegisterGuiLayersEvent event) {
            event.registerAbove(
                    VanillaGuiLayers.HOTBAR,
                    ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "ability_slots"),
                    AbilitySlotsHud::render);
            WeaponReadiness.client = AbilitySlotsHud::isWeaponReady;
            WeaponReadiness.clientMana = ClientResources::current;
            WeaponKeys.attack = () -> KeyIcons.of(Minecraft.getInstance().options.keyAttack);
            WeaponKeys.use = () -> KeyIcons.of(Minecraft.getInstance().options.keyUse);
            WeaponKeys.own =
                    () -> SkillKeys.WEAPON.isUnbound() ? Optional.empty() : Optional.of(KeyIcons.of(SkillKeys.WEAPON));
        }
    }

    private static boolean isWeaponReady(ResourceLocation ability) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null
                || WEAPON_COOLDOWNS.getOrDefault(ability, new long[2])[0] <= minecraft.level.getGameTime();
    }

    static int[] place(int index, int guiWidth, int guiHeight) {
        int
                places =
                        AbilitySlot.values().length
                                + (power(Minecraft.getInstance().player).isPresent() ? 2 : 1),
                left = guiWidth / 2 + 91 + HOTBAR_GAP;
        int fitting = Mth.clamp((guiWidth - left) / PITCH, 1, places),
                columns = fitting == places ? places : Math.min(fitting, (places + 1) / 2),
                rows = Mth.positiveCeilDiv(places, columns);
        return new int[] {left + index % columns * PITCH, guiHeight - SLOT_SIZE - 1 - (rows - 1 - index / columns) * ROW
        };
    }

    private static Optional<RacePowers.Power> power(Player player) {
        return player == null ? Optional.empty() : RacePowers.of(player);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || minecraft.player.isSpectator()) {
            return;
        }
        Optional<CharacterData> data = minecraft
                .player
                .getExistingData(CharacterAttachments.CHARACTER)
                .filter(character -> !character.protectedRecord()
                        && character.characterClass().isPresent());
        int[] weapon = place(AbilitySlot.values().length, graphics.guiWidth(), graphics.guiHeight());
        drawWeaponSlot(graphics, minecraft, weapon[0], weapon[1]);
        power(minecraft.player).ifPresent(own -> {
            int[] at = place(AbilitySlot.values().length + 1, graphics.guiWidth(), graphics.guiHeight());
            drawRaceSlot(graphics, minecraft, own, at[0], at[1]);
        });
        if (data.isEmpty()) {
            return;
        }
        for (AbilitySlot slot : AbilitySlot.values()) {
            int[] at = place(slot.ordinal(), graphics.guiWidth(), graphics.guiHeight());
            drawSlot(graphics, minecraft.font, data.get(), slot, at[0], at[1]);
        }
    }

    private static void drawRaceSlot(GuiGraphics graphics, Minecraft minecraft, RacePowers.Power power, int x, int y) {
        RenderSystem.enableBlend();
        graphics.blit(ATLAS, x, y, 0.0F, SLOT_V, SLOT_SIZE, SLOT_SIZE, ATLAS_WIDTH, ATLAS_HEIGHT);
        long[] rest = WEAPON_COOLDOWNS.getOrDefault(power.key(), new long[2]);
        long remaining = rest[0] - minecraft.level.getGameTime();
        drawIcon(
                graphics,
                Pathkindled.id("textures/gui/skills/race/" + power.id() + ".png"),
                x + SLOT_SIZE / 2.0F,
                y + SLOT_SIZE / 2.0F,
                SLOT_ICON,
                remaining > 0L ? 0.45F : 1.0F);
        drawCooldown(graphics, minecraft.font, x, y, remaining, (int) rest[1]);
        drawKey(graphics, minecraft.font, SkillKeys.RACE, x, y, true);
        if (power == RacePowers.Power.FAIRY_DUST) {
            RaceState state = Races.state(minecraft.player);
            float left = Mth.clamp(state.wings / RaceTraits.WINGS, 0.0F, 1.0F);
            if (left < 1.0F) {
                int full = Math.round((SLOT_SIZE - 2) * left);
                graphics.fill(x, y - 15, x + SLOT_SIZE, y - 11, 0xC0101828);
                graphics.fill(x + 1, y - 14, x + 1 + full, y - 12, state.tired ? 0xFFE05060 : 0xFF7CF0DC);
            }
        }
    }

    private static void drawWeaponSlot(GuiGraphics graphics, Minecraft minecraft, int x, int y) {
        PathkindledWeapon weapon = minecraft.player.getMainHandItem().getItem() instanceof PathkindledWeapon main
                ? main
                : minecraft.player.getOffhandItem().getItem() instanceof PathkindledWeapon off ? off : null;
        if (weapon == null || minecraft.level == null) {
            return;
        }
        RenderSystem.enableBlend();
        graphics.blit(ATLAS, x, y, 0.0F, SLOT_V, SLOT_SIZE, SLOT_SIZE, ATLAS_WIDTH, ATLAS_HEIGHT);
        ResourceLocation ability = weapon.ability().id();
        long[] cooldown = WEAPON_COOLDOWNS.getOrDefault(ability, new long[2]);
        long remaining = cooldown[0] - minecraft.level.getGameTime();
        drawIcon(
                graphics,
                weapon.ultimate() != null
                        ? weapon.ultimate().item().withPath(path -> "textures/item/" + path + ".png")
                        : ability.withPath(path -> "textures/gui/skills/weapon/" + path + ".png"),
                x + SLOT_SIZE / 2.0F,
                y + SLOT_SIZE / 2.0F,
                SLOT_ICON,
                remaining > 0L ? 0.45F : 1.0F);
        drawCooldown(graphics, minecraft.font, x, y, remaining, (int) cooldown[1]);
        if (FxEngine.runs(Fx.SWORD_READY, minecraft.player.getId())) {
            int glow = 0x80 + (int) (0x7F * Mth.sin(minecraft.level.getGameTime() * 0.9F));
            graphics.renderOutline(x + 1, y + 1, SLOT_SIZE - 2, SLOT_SIZE - 2, glow << 24 | 0xFFE9A0);
        }
        drawKey(
                graphics,
                minecraft.font,
                !SkillKeys.WEAPON.isUnbound()
                        ? SkillKeys.WEAPON
                        : weapon.abilityOnAttack() || SwordRiposte.isBehindShield(minecraft.player)
                                ? minecraft.options.keyAttack
                                : minecraft.options.keyUse,
                x,
                y,
                true);
    }

    private static void drawCooldown(GuiGraphics graphics, Font font, int x, int y, long remaining, int total) {
        if (remaining <= 0L) {
            return;
        }
        int height = (int) Math.ceil((SLOT_SIZE - 4) * Math.min(1.0, remaining / (double) Math.max(1, total)));
        graphics.fill(x + 2, y + SLOT_SIZE - 2 - height, x + SLOT_SIZE - 2, y + SLOT_SIZE - 2, 0xA0101828);
        String seconds = String.valueOf((remaining + 19L) / 20L);
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 200.0F);
        graphics.drawString(font, seconds, x + SLOT_SIZE / 2 - font.width(seconds) / 2, y + 7, 0xFFFFFFFF, true);
        graphics.pose().popPose();
    }

    private static void drawKey(GuiGraphics graphics, Font font, KeyMapping key, int x, int y, boolean lit) {
        KeyIcons.draw(graphics, font, key, x + SLOT_SIZE / 2.0F, y + KEY_COVERS, PITCH - 1, lit);
    }

    static void drawSlot(GuiGraphics graphics, Font font, CharacterData data, AbilitySlot slot, int x, int y) {
        RenderSystem.enableBlend();
        graphics.blit(ATLAS, x, y, 0.0F, SLOT_V, SLOT_SIZE, SLOT_SIZE, ATLAS_WIDTH, ATLAS_HEIGHT);
        ResourceLocation equipped = data.skills().slots().get(slot);
        SkillDefinition skill = equipped == null
                ? null
                : ClientSkills.catalog()
                        .tree(data.characterClass().orElseThrow())
                        .skills()
                        .get(equipped);
        if (skill != null && data.skills().rank(equipped) > 0) {
            Minecraft minecraft = Minecraft.getInstance();
            long remaining =
                    minecraft.level == null ? 0L : COOLDOWN_END[slot.ordinal()] - minecraft.level.getGameTime();
            boolean affordable = minecraft.player == null
                    || BloodPrice.canPay(
                            minecraft.player, Abilities.cost(minecraft.player, equipped), ClientResources.current());
            drawIcon(
                    graphics,
                    skill.icon(),
                    x + SLOT_SIZE / 2.0F,
                    y + SLOT_SIZE / 2.0F,
                    SLOT_ICON,
                    remaining > 0L || !affordable ? 0.45F : 1.0F);
            if (remaining > 0L) {
                drawCooldown(graphics, font, x, y, remaining, COOLDOWN_TOTAL[slot.ordinal()]);
            } else if (!affordable) {
                graphics.fill(x + 2, y + SLOT_SIZE - 4, x + SLOT_SIZE - 2, y + SLOT_SIZE - 2, 0xFFE05060);
            }
        }
        drawKey(graphics, font, SkillKeys.of(slot), x, y, skill != null);
    }

    static void drawIcon(
            GuiGraphics graphics, ResourceLocation icon, float centerX, float centerY, float size, float brightness) {
        float scale = size / ICON;
        graphics.pose().pushPose();
        graphics.pose().translate(centerX - size / 2.0F, centerY - size / 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        Minecraft minecraft = Minecraft.getInstance();
        boolean smaller =
                graphics.pose().last().pose().m00() * minecraft.getWindow().getGuiScale() < 0.99;
        minecraft.getTextureManager().getTexture(icon).setFilter(smaller, false);
        RenderSystem.enableBlend();
        graphics.setColor(brightness, brightness, brightness, 1.0F);
        graphics.blit(icon, 0, 0, 0.0F, 0.0F, ICON, ICON, ICON, ICON);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.pose().popPose();
    }
}
