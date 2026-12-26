package com.barganhe.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ConfigRequestPayload() implements CustomPacketPayload {
    public static final ConfigRequestPayload INSTANCE = new ConfigRequestPayload();
    public static final Type<ConfigRequestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("barganhe", "config_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigRequestPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
