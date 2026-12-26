package com.barganhe;

import com.barganhe.client.BarganheClient;
import com.barganhe.conversation.ConversationManager;
import com.barganhe.honor.HonorEvents;
import com.barganhe.network.BarganheNetwork;
import com.barganhe.sound.BarganheSounds;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(Barganhe.ID)
public final class Barganhe {
    public static final String ID = "barganhe";
    public static final Logger LOG = LoggerFactory.getLogger(ID);

    public Barganhe(IEventBus modBus, ModContainer container) {
        // COMMON (e não SERVER): configs SERVER são enviadas aos clientes, o que vazaria a chave.
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modBus.addListener(BarganheNetwork::register);
        BarganheSounds.register(modBus);
        NeoForge.EVENT_BUS.register(ConversationManager.class);
        NeoForge.EVENT_BUS.register(HonorEvents.class);
        NeoForge.EVENT_BUS.register(com.barganhe.offline.Autoteste.class);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            BarganheClient.init(modBus, container);
        }
    }
}
