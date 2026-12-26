package com.barganhe.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record HonorNotificationPayload(int delta, int newHonor, String reason, String tier, boolean tierChanged)
        implements CustomPacketPayload {
    public static final Type<HonorNotificationPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("barganhe", "honor_notification"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HonorNotificationPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeInt(payload.delta());
                        buf.writeInt(payload.newHonor());
                        buf.writeUtf(payload.reason());
                        buf.writeUtf(payload.tier());
                        buf.writeBoolean(payload.tierChanged());
                    },
                    buf -> new HonorNotificationPayload(buf.readInt(), buf.readInt(), buf.readUtf(), buf.readUtf(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
