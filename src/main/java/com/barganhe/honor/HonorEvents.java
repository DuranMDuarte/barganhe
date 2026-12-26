package com.barganhe.honor;

import com.barganhe.Config;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;

/** Eventos do jogo que mudam a honra: matar villagers, defender raids e morrer. */
public final class HonorEvents {
    private static final double RAID_DEFENSE_RADIUS = 128.0;

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide() || !Config.HONOR_ENABLED.get()) return;
        Entity killerEntity = event.getSource().getEntity();
        if (!(killerEntity instanceof ServerPlayer player)) return;

        if (event.getEntity() instanceof Villager) {
            HonorService.change(player, -Config.HONOR_VILLAGER_KILL_LOSS.get(), "Você matou um villager");
        } else if (event.getEntity() instanceof Raider) {
            if (!(event.getEntity().level() instanceof ServerLevel level)) return;
            Raid raid = level.getRaidAt(event.getEntity().blockPosition());
            if (raid != null && raid.isActive()
                    && player.distanceToSqr(Vec3.atCenterOf(raid.getCenter())) <= RAID_DEFENSE_RADIUS * RAID_DEFENSE_RADIUS) {
                HonorService.change(player, Config.HONOR_RAID_GAIN.get(), "Você defendeu a vila em uma raid");
            }
        }
    }

    /** Trocas normais com villagers (e comerciantes) aumentam um pouco a honra. */
    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent event) {
        if (!Config.HONOR_ENABLED.get() || !(event.getEntity() instanceof ServerPlayer player)) return;
        HonorService.change(player, Config.HONOR_TRADE_GAIN.get(), "Você fez uma troca");
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        // Cópia em qualquer respawn (morte ou volta do End), para nunca perder a honra.
        HonorStore.set(event.getEntity(), HonorStore.get(event.getOriginal()));
    }

    private HonorEvents() {}
}
