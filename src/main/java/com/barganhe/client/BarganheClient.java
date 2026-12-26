package com.barganhe.client;

import com.barganhe.Barganhe;
import com.barganhe.network.HonorNotificationPayload;
import com.barganhe.sound.BarganheSounds;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/** Inicialização e handlers de pacotes do lado do cliente. */
public final class BarganheClient {
    private static final KeyMapping OPEN_CONFIG = new KeyMapping(
            "key.barganhe.config", KeyConflictContext.UNIVERSAL, InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K, "key.categories.barganhe");

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (modContainer, parent) -> new BarganheConfigScreen(parent));
        modBus.addListener(BarganheClient::onRegisterKeys);
        modBus.addListener(BarganheClient::onRegisterGuiLayers);
        NeoForge.EVENT_BUS.addListener(BarganheClient::onClientTick);
    }

    private static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_CONFIG);
    }

    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(Barganhe.ID, "honor_notifications"),
                NotificationHud::render);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (OPEN_CONFIG.consumeClick()) {
            if (mc.screen == null && mc.player != null) mc.setScreen(new BarganheConfigScreen(null));
        }
    }

    public static void handleConfigSync(String json) {
        try {
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            if (Minecraft.getInstance().screen instanceof BarganheConfigScreen screen) {
                screen.applySnapshot(obj);
            }
        } catch (Exception e) {
            Barganhe.LOG.warn("Configuração inválida recebida: {}", e.getMessage());
        }
    }

    public static void handleConfigSaveResult(boolean ok, String message) {
        if (Minecraft.getInstance().screen instanceof BarganheConfigScreen screen) {
            screen.onSaveResult(ok, message);
        }
    }

    public static void handleOpenConfig() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null && mc.player != null) mc.setScreen(new BarganheConfigScreen(null));
    }

    public static void handleHonorNotification(HonorNotificationPayload payload) {
        NotificationHud.add(payload.delta(), payload.newHonor(), payload.reason(), payload.tier(), payload.tierChanged());
        SoundEvent sound = (payload.delta() >= 0 ? BarganheSounds.HIGH_HONOR : BarganheSounds.LOW_HONOR).get();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F, 0.8F));
    }

    private BarganheClient() {}
}
