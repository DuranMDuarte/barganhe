package com.barganhe.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenConfigPayload() implements CustomPacketPayload {
    public static final OpenConfigPayload INSTANCE = new OpenConfigPayload();
    public static final Type<OpenConfigPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("barganhe", "open_config"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenConfigPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
