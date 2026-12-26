package com.barganhe.network;

import com.barganhe.client.BarganheClient;
import com.barganhe.config.ConfigSync;
import com.google.gson.JsonParser;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class BarganheNetwork {

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToServer(ConfigRequestPayload.TYPE, ConfigRequestPayload.STREAM_CODEC, BarganheNetwork::onConfigRequest);
        registrar.playToServer(ConfigUpdatePayload.TYPE, ConfigUpdatePayload.STREAM_CODEC, BarganheNetwork::onConfigUpdate);
        registrar.playToClient(ConfigSyncPayload.TYPE, ConfigSyncPayload.STREAM_CODEC, BarganheNetwork::onConfigSync);
        registrar.playToClient(ConfigSaveResultPayload.TYPE, ConfigSaveResultPayload.STREAM_CODEC, BarganheNetwork::onConfigSaveResult);
        registrar.playToClient(OpenConfigPayload.TYPE, OpenConfigPayload.STREAM_CODEC, BarganheNetwork::onOpenConfig);
        registrar.playToClient(HonorNotificationPayload.TYPE, HonorNotificationPayload.STREAM_CODEC, BarganheNetwork::onHonorNotification);
    }

    /** Operadores e o dono do mundo singleplayer/LAN, mesmo sem cheats. */
    public static boolean canEdit(ServerPlayer player) {
        return player.hasPermissions(2) || player.server.isSingleplayerOwner(player.getGameProfile());
    }

    private static void onConfigRequest(ConfigRequestPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        context.reply(new ConfigSyncPayload(ConfigSync.snapshot(canEdit(player)).toString()));
    }

    private static void onConfigUpdate(ConfigUpdatePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        if (!canEdit(player)) {
            context.reply(new ConfigSaveResultPayload(false, "Você precisa ser operador para alterar as configurações."));
            return;
        }
        if (payload.json().length() > 16_384) {
            context.reply(new ConfigSaveResultPayload(false, "Configurações grandes demais."));
            return;
        }
        ConfigSync.Result result;
        try {
            result = ConfigSync.apply(JsonParser.parseString(payload.json()).getAsJsonObject());
        } catch (Exception e) {
            result = new ConfigSync.Result(false, "Configurações inválidas: " + e.getMessage());
        }
        context.reply(new ConfigSaveResultPayload(result.ok(), result.message()));
        if (result.ok()) {
            context.reply(new ConfigSyncPayload(ConfigSync.snapshot(true).toString()));
        }
    }

    private static void onConfigSync(ConfigSyncPayload payload, IPayloadContext context) {
        if (FMLEnvironment.dist == Dist.CLIENT) BarganheClient.handleConfigSync(payload.json());
    }

    private static void onConfigSaveResult(ConfigSaveResultPayload payload, IPayloadContext context) {
        if (FMLEnvironment.dist == Dist.CLIENT) BarganheClient.handleConfigSaveResult(payload.ok(), payload.message());
    }

    private static void onOpenConfig(OpenConfigPayload payload, IPayloadContext context) {
        if (FMLEnvironment.dist == Dist.CLIENT) BarganheClient.handleOpenConfig();
    }

    private static void onHonorNotification(HonorNotificationPayload payload, IPayloadContext context) {
        if (FMLEnvironment.dist == Dist.CLIENT) BarganheClient.handleHonorNotification(payload);
    }

    private BarganheNetwork() {}
}
