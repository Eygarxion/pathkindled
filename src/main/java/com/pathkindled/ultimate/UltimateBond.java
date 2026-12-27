package com.pathkindled.ultimate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

// An ultimate weapon belongs to whoever made it: nobody else can carry it, and it cannot be lost.
public final class UltimateBond {
    private static final int EVERY = 4, ANY_SLOT = -1;

    private UltimateBond() {}

    public static Optional<UltimateOwner> owner(ItemStack stack) {
        return Optional.ofNullable(stack.get(UltimateData.OWNER.get()));
    }

    private static void bind(ItemStack stack, Player player) {
        if (UltimateWeapons.of(stack) != null && owner(stack).isEmpty()) {
            stack.set(UltimateData.OWNER.get(), UltimateOwner.of(player));
        }
    }

    // Items taken out of the smithing table with shift never hear that they were crafted, so the inventory is looked
    // through.
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % EVERY != 0 || !player.isAlive()) {
            return;
        }
        Inventory all = player.getInventory();
        for (int slot = 0; slot < all.getContainerSize(); slot++) {
            ItemStack stack = all.getItem(slot);
            if (UltimateWeapons.of(stack) == null) {
                continue;
            }
            bind(stack, player);
            UltimateOwner owner = owner(stack).orElseThrow();
            if (!owner.is(player) && !player.hasInfiniteMaterials()) {
                all.setItem(slot, ItemStack.EMPTY);
                player.displayClientMessage(
                        Component.translatable("message.pathkindled.ultimate.not_yours", owner.name())
                                .withStyle(ChatFormatting.RED),
                        true);
                sendHome(player.server, stack);
            }
        }
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (!event.getPlayer().level().isClientSide()) {
            bind(event.getEntity().getItem(), event.getPlayer());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        Inventory all = player.getInventory();
        for (int slot = 0; slot < all.getContainerSize(); slot++) {
            ItemStack stack = all.getItem(slot);
            bind(stack, player);
            if (owner(stack).filter(owner -> owner.is(player)).isPresent()) {
                all.setItem(slot, ItemStack.EMPTY);
                Waiting.of(player.server).add(new Kept(stack, slot));
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        deliver(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        deliver(event.getEntity());
    }

    private static void deliver(Player player) {
        if (player instanceof ServerPlayer owner) {
            for (Kept kept : Waiting.of(owner.server).take(owner)) {
                Inventory all = owner.getInventory();
                if (kept.slot() != ANY_SLOT && all.getItem(kept.slot()).isEmpty()) {
                    all.setItem(kept.slot(), kept.stack());
                } else {
                    give(owner, kept.stack());
                }
            }
        }
    }

    static void sendHome(MinecraftServer server, ItemStack stack) {
        UltimateOwner owner = owner(stack).orElseThrow();
        server.getPlayerList().getPlayers().stream()
                .filter(player -> owner.is(player) && player.isAlive())
                .findFirst()
                .ifPresentOrElse(
                        player -> give(player, stack), () -> Waiting.of(server).add(new Kept(stack, ANY_SLOT)));
    }

    private static void give(ServerPlayer owner, ItemStack stack) {
        owner.displayClientMessage(
                Component.translatable("message.pathkindled.ultimate.returned", stack.getHoverName()), true);
        if (!owner.getInventory().add(stack)) {
            owner.drop(stack, false);
        }
    }

    private record Kept(ItemStack stack, int slot) {
        private static final Codec<Kept> CODEC = RecordCodecBuilder.create(row -> row.group(
                        ItemStack.CODEC.fieldOf("weapon").forGetter(Kept::stack),
                        Codec.INT.fieldOf("slot").forGetter(Kept::slot))
                .apply(row, Kept::new));
    }

    // Weapons whose owner is dead or away.
    private static final class Waiting extends SavedData {
        private static final Codec<List<Kept>> CODEC = Kept.CODEC.listOf();
        private final List<Kept> weapons = new ArrayList<>();

        static Waiting of(MinecraftServer server) {
            return server.overworld()
                    .getDataStorage()
                    .computeIfAbsent(new Factory<>(Waiting::new, Waiting::read), "pathkindled_ultimate_weapons");
        }

        private static Waiting read(CompoundTag tag, HolderLookup.Provider registries) {
            Waiting read = new Waiting();
            CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, registries), tag.get("weapons"))
                    .ifSuccess(read.weapons::addAll);
            return read;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.put(
                    "weapons",
                    CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries), weapons)
                            .getOrThrow());
            return tag;
        }

        void add(Kept kept) {
            weapons.add(kept);
            setDirty();
        }

        List<Kept> take(Player player) {
            List<Kept> own = weapons.stream()
                    .filter(kept -> owner(kept.stack())
                            .filter(owner -> owner.is(player))
                            .isPresent())
                    .toList();
            if (!own.isEmpty()) {
                weapons.removeAll(own);
                setDirty();
            }
            return own;
        }
    }
}
