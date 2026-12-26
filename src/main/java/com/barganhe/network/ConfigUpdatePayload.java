package com.barganhe.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ConfigUpdatePayload(String json) implements CustomPacketPayload {
    public static final Type<ConfigUpdatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("barganhe", "config_update"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigUpdatePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeUtf(payload.json()),
            buf -> new ConfigUpdatePayload(buf.readUtf()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
