package com.pathkindled.skill;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.character.CharacterData;
import com.pathkindled.item.PathkindledItems;
import com.pathkindled.item.ResetItem;
import com.pathkindled.network.SkillTreesPayload;
import com.pathkindled.resource.Resources;
import com.pathkindled.skill.SkillRules.Outcome;
import com.pathkindled.skill.SkillRules.Result;
import com.pathkindled.start.Deed;
import com.pathkindled.start.Deeds;
import java.util.Map;
import java.util.Optional;
import java.util.function.LongSupplier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

public final class Skills {
    public static final String DIRECTORY = "pathkindled/skill_tree";
    private static final int COMBAT_TICKS = 200;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Component TREE_CHANGED_MESSAGE =
            Component.translatable("message.pathkindled.skill_tree_changed");
    private static final Component LOCKED_MESSAGE = Component.translatable("message.pathkindled.skills_locked");

    private static volatile SkillCatalog catalog = SkillCatalog.EMPTY;
    private static LongSupplier clock = System::currentTimeMillis;

    private Skills() {}

    public static SkillCatalog catalog() {
        return catalog;
    }

    public static void install(SkillCatalog loaded) {
        catalog = loaded;
        loaded.diagnostics().forEach(message -> LOGGER.error("Skill tree problem: {}", message));
        LOGGER.info(
                "Loaded {} skill trees with {} skills",
                loaded.trees().size(),
                loaded.trees().values().stream()
                        .mapToInt(tree -> tree.skills().size())
                        .sum());
    }

    public static void useClock(LongSupplier source) {
        clock = source;
    }

    public static void useSystemClock() {
        clock = System::currentTimeMillis;
    }

    public static int rank(Player player, ResourceLocation skill) {
        return player.getData(CharacterAttachments.CHARACTER).skills().rank(skill);
    }

    private static boolean unboundReported;

    public static Result tryPurchase(Player player, ResourceLocation skill, int expectedRank) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        Result refused = refusal(data);
        if (refused != Result.OK) {
            return refused;
        }
        data = upToDate(player, data);
        CharacterClass characterClass = data.characterClass().orElseThrow();
        SkillDefinition definition = catalog.tree(characterClass).skills().get(skill);
        if (definition != null
                && player instanceof ServerPlayer
                && !PufferfishBridge.isBound(catalog.tree(characterClass), definition)) {
            // logged once, players cannot fix a category that failed to load
            if (!unboundReported) {
                unboundReported = true;
                LOGGER.warn(
                        "{} cannot be bought, it is missing in the Pufferfish category {}",
                        skill,
                        catalog.tree(characterClass).mirrorCategory());
            }
            return Result.UNAVAILABLE;
        }
        Result bought = store(
                player,
                data,
                SkillRules.purchase(
                        catalog, characterClass, data.skills(), data.level(), skill, expectedRank, clock.getAsLong()));
        if (bought == Result.OK) {
            Deeds.done(player, Deed.POINT_SPENT);
        }
        return bought;
    }

    public static Result tryRefund(Player player, ResourceLocation skill, int expectedRank) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        Result refused = refusal(data);
        if (refused != Result.OK) {
            return refused;
        }
        data = upToDate(player, data);
        return store(
                player,
                data,
                SkillRules.refund(
                        catalog,
                        data.characterClass().orElseThrow(),
                        data.skills(),
                        skill,
                        expectedRank,
                        clock.getAsLong()));
    }

    public static Result tryAssign(Player player, AbilitySlot slot, Optional<ResourceLocation> skill) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        Result refused = refusal(data);
        if (refused != Result.OK) {
            return refused;
        }
        return store(
                player,
                data,
                SkillRules.assign(catalog.tree(data.characterClass().orElseThrow()), data.skills(), slot, skill));
    }

    public static Result resetSkills(Player player) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        Result refused = refusal(data);
        if (refused != Result.OK) {
            return refused;
        }
        if (data.skills().isEmpty()) {
            return Result.NOTHING_TO_RESET;
        }
        return store(player, data, new Outcome(Result.OK, SkillLedger.EMPTY));
    }

    public static Result resetClass(Player player) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        Result refused = refusal(data);
        if (refused != Result.OK) {
            return refused;
        }
        if (player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() < COMBAT_TICKS) {
            return Result.IN_COMBAT;
        }
        Resources.startNextClassEmpty(player);
        return CharacterAttachments.trySetClass(player, Optional.empty()) ? Result.OK : Result.PROTECTED_RECORD;
    }

    public static Result confirmReset(Player player, ResetItem.Kind kind, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(PathkindledItems.of(kind))) {
            return Result.ITEM_MISSING;
        }
        Result result = kind == ResetItem.Kind.ECHO ? resetSkills(player) : resetClass(player);
        if (result == Result.OK && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return result;
    }

    public static void refresh(Player player) {
        CharacterData data = player.getData(CharacterAttachments.CHARACTER);
        if (player.level().isClientSide() || data.protectedRecord()) {
            return;
        }
        data = upToDate(player, data);
        if (data.characterClass().isPresent()) {
            SkillLedger cleaned =
                    SkillRules.sanitizeSlots(catalog.tree(data.characterClass().get()), data.skills());
            if (!cleaned.equals(data.skills())) {
                data = data.withSkills(cleaned);
                player.setData(CharacterAttachments.CHARACTER, data);
            }
        }
        mirror(player, data);
    }

    private static Result refusal(CharacterData data) {
        if (data.protectedRecord()) {
            return Result.PROTECTED_RECORD;
        }
        return data.characterClass().isEmpty() ? Result.NO_CLASS : Result.OK;
    }

    private static Result store(Player player, CharacterData data, Outcome outcome) {
        if (outcome.ok()) {
            CharacterData changed = data.withSkills(outcome.ledger());
            player.setData(CharacterAttachments.CHARACTER, changed);
            mirror(player, changed);
        }
        return outcome.result();
    }

    private static CharacterData upToDate(Player player, CharacterData data) {
        return commitExpired(player, returnOutdated(player, data));
    }

    // Points follow from the level, so clearing the ledger is the whole refund.
    private static CharacterData returnOutdated(Player player, CharacterData data) {
        SkillTree tree = data.characterClass().map(catalog::tree).orElse(null);
        if (tree == null
                || tree.skills().isEmpty()
                || data.skills().isEmpty()
                || data.skills().treeSchema() == tree.schema()) {
            return data;
        }
        LOGGER.info(
                "Returning {} skill points to {}: spent in version {} of the {} tree, current version is {}",
                data.skills().spent(),
                player.getGameProfile().getName(),
                data.skills().treeSchema(),
                tree.characterClass().id(),
                tree.schema());
        CharacterData cleared = data.withSkills(SkillLedger.EMPTY);
        player.setData(CharacterAttachments.CHARACTER, cleared);
        player.sendSystemMessage(TREE_CHANGED_MESSAGE);
        return cleared;
    }

    private static CharacterData commitExpired(Player player, CharacterData data) {
        if (!SkillRules.windowClosed(data.skills(), clock.getAsLong())) {
            return data;
        }
        CharacterData committed = data.withSkills(data.skills().committed());
        player.setData(CharacterAttachments.CHARACTER, committed);
        player.sendSystemMessage(LOCKED_MESSAGE);
        return committed;
    }

    private static void mirror(Player player, CharacterData data) {
        if (player instanceof ServerPlayer serverPlayer) {
            PufferfishBridge.sync(serverPlayer, data, catalog);
            // losing a health reward lowers the maximum at once
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new SimpleJsonResourceReloadListener(new Gson(), DIRECTORY) {
            @Override
            protected void apply(
                    Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
                install(SkillTreeLoader.load(files));
            }
        });
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        SkillTreesPayload payload =
                new SkillTreesPayload(catalog.trees().values().stream().toList());
        event.getRelevantPlayers().forEach(player -> {
            PacketDistributor.sendToPlayer(player, payload);
            refresh(player);
        });
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        refresh(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        refresh(event.getEntity());
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        refresh(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 20 != 0) {
            return;
        }
        Optional<CharacterData> data = player.getExistingData(CharacterAttachments.CHARACTER);
        if (data.isPresent()
                && !data.get().protectedRecord()
                && SkillRules.windowClosed(data.get().skills(), clock.getAsLong())) {
            commitExpired(player, data.get());
        }
    }
}
