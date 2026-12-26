package com.barganhe.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ConfigSaveResultPayload(boolean ok, String message) implements CustomPacketPayload {
    public static final Type<ConfigSaveResultPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("barganhe", "config_save_result"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigSaveResultPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBoolean(payload.ok());
                buf.writeUtf(payload.message());
            },
            buf -> new ConfigSaveResultPayload(buf.readBoolean(), buf.readUtf()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
