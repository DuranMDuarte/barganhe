package com.barganhe;

import com.barganhe.conversation.ConversationManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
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
        NeoForge.EVENT_BUS.register(ConversationManager.class);
    }
}
