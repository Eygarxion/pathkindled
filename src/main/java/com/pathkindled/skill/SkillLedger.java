package com.pathkindled.skill;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record SkillLedger(
        Map<ResourceLocation, List<Integer>> paid,
        Map<ResourceLocation, Integer> pending,
        long refundDeadline,
        Map<AbilitySlot, ResourceLocation> slots,
        int treeSchema) {
    public static final SkillLedger EMPTY = new SkillLedger(Map.of(), Map.of(), 0L, Map.of(), 0);
    private static final int MAX_ENTRIES = 1024;
    private static final String OWNED_KEY = "owned";
    private static final String ID_KEY = "id";
    private static final String PAID_KEY = "paid";
    private static final String PENDING_KEY = "pending";
    private static final String DEADLINE_KEY = "refund_deadline";
    private static final String SLOTS_KEY = "slots";
    private static final String SCHEMA_KEY = "tree_schema";

    public SkillLedger {
        Map<ResourceLocation, List<Integer>> paidCopy = new LinkedHashMap<>();
        paid.forEach((id, ranks) -> {
            if (!ranks.isEmpty()) {
                paidCopy.put(id, List.copyOf(ranks));
            }
        });
        paid = Collections.unmodifiableMap(paidCopy);
        Map<ResourceLocation, Integer> pendingCopy = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, Integer> entry : pending.entrySet()) {
            int ranks = Math.min(
                    entry.getValue(),
                    paidCopy.getOrDefault(entry.getKey(), List.of()).size());
            if (ranks > 0) {
                pendingCopy.put(entry.getKey(), ranks);
            }
        }
        pending = Collections.unmodifiableMap(pendingCopy);
        slots = slots.isEmpty() ? Map.of() : Collections.unmodifiableMap(new EnumMap<>(slots));
        refundDeadline = pendingCopy.isEmpty() ? 0L : Math.max(1L, refundDeadline);
    }

    public int rank(ResourceLocation id) {
        List<Integer> ranks = paid.get(id);
        return ranks == null ? 0 : ranks.size();
    }

    public int pendingRanks(ResourceLocation id) {
        return pending.getOrDefault(id, 0);
    }

    public int paidFor(ResourceLocation id) {
        int total = 0;
        for (int amount : paid.getOrDefault(id, List.of())) {
            total += amount;
        }
        return total;
    }

    public int spent() {
        int total = 0;
        for (List<Integer> ranks : paid.values()) {
            for (int amount : ranks) {
                total += amount;
            }
        }
        return total;
    }

    public boolean isEmpty() {
        return paid.isEmpty() && slots.isEmpty();
    }

    SkillLedger withPurchase(ResourceLocation id, int cost, long deadline) {
        Map<ResourceLocation, List<Integer>> newPaid = new LinkedHashMap<>(paid);
        List<Integer> ranks = new ArrayList<>(paid.getOrDefault(id, List.of()));
        ranks.add(cost);
        newPaid.put(id, ranks);
        Map<ResourceLocation, Integer> newPending = new LinkedHashMap<>(pending);
        newPending.merge(id, 1, Integer::sum);
        return new SkillLedger(newPaid, newPending, deadline, slots, treeSchema);
    }

    SkillLedger withRefund(ResourceLocation id, long deadline) {
        Map<ResourceLocation, List<Integer>> newPaid = new LinkedHashMap<>(paid);
        List<Integer> ranks = new ArrayList<>(paid.get(id));
        ranks.remove(ranks.size() - 1);
        newPaid.put(id, ranks);
        Map<ResourceLocation, Integer> newPending = new LinkedHashMap<>(pending);
        newPending.put(id, pendingRanks(id) - 1);
        return new SkillLedger(newPaid, newPending, deadline, slots, treeSchema);
    }

    public SkillLedger committed() {
        return pending.isEmpty() ? this : new SkillLedger(paid, Map.of(), 0L, slots, treeSchema);
    }

    SkillLedger withTreeSchema(int schema) {
        return new SkillLedger(paid, pending, refundDeadline, slots, schema);
    }

    SkillLedger withSlot(AbilitySlot slot, Optional<ResourceLocation> skill) {
        Map<AbilitySlot, ResourceLocation> newSlots = new EnumMap<>(AbilitySlot.class);
        newSlots.putAll(slots);
        skill.ifPresentOrElse(id -> newSlots.put(slot, id), () -> newSlots.remove(slot));
        return new SkillLedger(paid, pending, refundDeadline, newSlots, treeSchema);
    }

    public Tag toSaved() {
        CompoundTag saved = new CompoundTag();
        ListTag owned = new ListTag();
        paid.forEach((id, ranks) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString(ID_KEY, id.toString());
            entry.putIntArray(PAID_KEY, ranks);
            if (pendingRanks(id) > 0) {
                entry.putInt(PENDING_KEY, pendingRanks(id));
            }
            owned.add(entry);
        });
        saved.put(OWNED_KEY, owned);
        if (refundDeadline != 0L) {
            saved.putLong(DEADLINE_KEY, refundDeadline);
        }
        if (!slots.isEmpty()) {
            CompoundTag savedSlots = new CompoundTag();
            slots.forEach((slot, id) -> savedSlots.putString(slot.id(), id.toString()));
            saved.put(SLOTS_KEY, savedSlots);
        }
        if (treeSchema != 0) {
            saved.putInt(SCHEMA_KEY, treeSchema);
        }
        return saved;
    }

    public static Optional<SkillLedger> fromSaved(Tag tag) {
        if (!(tag instanceof CompoundTag saved) || !saved.contains(OWNED_KEY, Tag.TAG_LIST)) {
            return Optional.empty();
        }
        for (String key : saved.getAllKeys()) {
            if (!key.equals(OWNED_KEY)
                    && !key.equals(DEADLINE_KEY)
                    && !key.equals(SLOTS_KEY)
                    && !key.equals(SCHEMA_KEY)) {
                return Optional.empty();
            }
        }
        if (!(saved.get(OWNED_KEY) instanceof ListTag owned)
                || owned.size() > MAX_ENTRIES
                || (!owned.isEmpty() && owned.getElementType() != Tag.TAG_COMPOUND)) {
            return Optional.empty();
        }
        Map<ResourceLocation, List<Integer>> paid = new LinkedHashMap<>();
        Map<ResourceLocation, Integer> pending = new LinkedHashMap<>();
        for (int index = 0; index < owned.size(); index++) {
            CompoundTag entry = owned.getCompound(index);
            ResourceLocation id =
                    entry.contains(ID_KEY, Tag.TAG_STRING) ? ResourceLocation.tryParse(entry.getString(ID_KEY)) : null;
            if (id == null || paid.containsKey(id) || !entry.contains(PAID_KEY, Tag.TAG_INT_ARRAY)) {
                return Optional.empty();
            }
            int[] ranks = entry.getIntArray(PAID_KEY);
            if (ranks.length == 0 || ranks.length > SkillDefinition.MAX_RANK_LIMIT) {
                return Optional.empty();
            }
            List<Integer> amounts = new ArrayList<>();
            for (int amount : ranks) {
                if (amount < 0 || amount > 1000) {
                    return Optional.empty();
                }
                amounts.add(amount);
            }
            int pendingRanks = 0;
            if (entry.contains(PENDING_KEY)) {
                if (!entry.contains(PENDING_KEY, Tag.TAG_INT)
                        || entry.getInt(PENDING_KEY) < 1
                        || entry.getInt(PENDING_KEY) > ranks.length) {
                    return Optional.empty();
                }
                pendingRanks = entry.getInt(PENDING_KEY);
                pending.put(id, pendingRanks);
            }
            paid.put(id, amounts);
        }
        long deadline = 0L;
        if (saved.contains(DEADLINE_KEY)) {
            if (!saved.contains(DEADLINE_KEY, Tag.TAG_LONG) || saved.getLong(DEADLINE_KEY) <= 0L) {
                return Optional.empty();
            }
            deadline = saved.getLong(DEADLINE_KEY);
        }
        if (pending.isEmpty() != (deadline == 0L)) {
            return Optional.empty();
        }
        Map<AbilitySlot, ResourceLocation> slots = new EnumMap<>(AbilitySlot.class);
        if (saved.contains(SLOTS_KEY)) {
            if (!saved.contains(SLOTS_KEY, Tag.TAG_COMPOUND)) {
                return Optional.empty();
            }
            CompoundTag savedSlots = saved.getCompound(SLOTS_KEY);
            for (String key : savedSlots.getAllKeys()) {
                Optional<AbilitySlot> slot = AbilitySlot.byId(key);
                ResourceLocation id = savedSlots.contains(key, Tag.TAG_STRING)
                        ? ResourceLocation.tryParse(savedSlots.getString(key))
                        : null;
                if (slot.isEmpty() || id == null) {
                    return Optional.empty();
                }
                slots.put(slot.get(), id);
            }
        }
        int treeSchema = 0;
        if (saved.contains(SCHEMA_KEY)) {
            if (!saved.contains(SCHEMA_KEY, Tag.TAG_INT) || saved.getInt(SCHEMA_KEY) <= 0) {
                return Optional.empty();
            }
            treeSchema = saved.getInt(SCHEMA_KEY);
        }
        return Optional.of(new SkillLedger(paid, pending, deadline, slots, treeSchema));
    }

    // The deadline is sent as remaining time, the clocks of the two computers may differ.
    public void write(FriendlyByteBuf buffer, long serverNow) {
        buffer.writeVarInt(paid.size());
        paid.forEach((id, ranks) -> {
            buffer.writeResourceLocation(id);
            buffer.writeVarInt(ranks.size());
            ranks.forEach(buffer::writeVarInt);
            buffer.writeVarInt(pendingRanks(id));
        });
        buffer.writeVarLong(
                refundDeadline == 0L
                        ? 0L
                        : Math.max(1L, Math.min(SkillRules.REFUND_WINDOW_MILLIS, refundDeadline - serverNow)));
        buffer.writeVarInt(slots.size());
        slots.forEach((slot, id) -> {
            buffer.writeEnum(slot);
            buffer.writeResourceLocation(id);
        });
        buffer.writeVarInt(treeSchema);
    }

    public static SkillLedger read(FriendlyByteBuf buffer, long clientNow) {
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_ENTRIES) {
            throw new io.netty.handler.codec.DecoderException("Skill ledger of " + count + " entries");
        }
        Map<ResourceLocation, List<Integer>> paid = new LinkedHashMap<>();
        Map<ResourceLocation, Integer> pending = new LinkedHashMap<>();
        for (int index = 0; index < count; index++) {
            ResourceLocation id = buffer.readResourceLocation();
            int ranks = buffer.readVarInt();
            if (ranks < 0 || ranks > SkillDefinition.MAX_RANK_LIMIT) {
                throw new io.netty.handler.codec.DecoderException("Skill of " + ranks + " ranks");
            }
            List<Integer> amounts = new ArrayList<>();
            for (int rank = 0; rank < ranks; rank++) {
                amounts.add(buffer.readVarInt());
            }
            paid.put(id, amounts);
            pending.put(id, buffer.readVarInt());
        }
        long remaining = buffer.readVarLong();
        Map<AbilitySlot, ResourceLocation> slots = new EnumMap<>(AbilitySlot.class);
        int slotCount = Math.min(buffer.readVarInt(), AbilitySlot.values().length);
        for (int index = 0; index < slotCount; index++) {
            slots.put(buffer.readEnum(AbilitySlot.class), buffer.readResourceLocation());
        }
        int treeSchema = buffer.readVarInt();
        return new SkillLedger(paid, pending, remaining == 0L ? 0L : clientNow + remaining, slots, treeSchema);
    }
}
