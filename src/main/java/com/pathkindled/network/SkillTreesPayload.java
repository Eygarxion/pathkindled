package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import com.pathkindled.skill.SkillTree;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SkillTreesPayload(List<SkillTree> trees) implements CustomPacketPayload {
    public static final Type<SkillTreesPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "skill_trees"));
    public static final StreamCodec<FriendlyByteBuf, SkillTreesPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeCollection(payload.trees, (target, tree) -> tree.write(target)),
            buffer -> new SkillTreesPayload(
                    buffer.readCollection(size -> new ArrayList<>(Math.min(size, 16)), SkillTree::read)));

    @Override
    public Type<SkillTreesPayload> type() {
        return TYPE;
    }
}
