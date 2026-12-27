package com.pathkindled.network;

import com.pathkindled.Pathkindled;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record WeaponSpecialPayload(boolean byKey) implements CustomPacketPayload {
    public static final Type<WeaponSpecialPayload> TYPE = new Type<>(Pathkindled.id("weapon_special"));
    public static final StreamCodec<ByteBuf, WeaponSpecialPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, WeaponSpecialPayload::byKey, WeaponSpecialPayload::new);

    @Override
    public Type<WeaponSpecialPayload> type() {
        return TYPE;
    }
}
