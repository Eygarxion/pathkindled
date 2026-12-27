package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.ClassSelection;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ClassSelectionRejectedPayload(ClassSelection.Result reason) implements CustomPacketPayload {
    public static final Type<ClassSelectionRejectedPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Pathkindled.MOD_ID, "class_selection_rejected"));

    public static final StreamCodec<ByteBuf, ClassSelectionRejectedPayload> STREAM_CODEC = ByteBufCodecs.idMapper(
                    index -> ClassSelection.Result.values()[index], ClassSelection.Result::ordinal)
            .map(ClassSelectionRejectedPayload::new, ClassSelectionRejectedPayload::reason);

    @Override
    public Type<ClassSelectionRejectedPayload> type() {
        return TYPE;
    }
}
