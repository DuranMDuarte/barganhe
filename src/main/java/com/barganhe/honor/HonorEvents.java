package com.barganhe.honor;

import com.barganhe.Config;
import com.barganhe.conversation.ConversationManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;

/** Eventos do jogo que mudam a honra: bater/matar villagers, trocas, raids e proteger a vila. */
public final class HonorEvents {
    private static final double RAID_DEFENSE_RADIUS = 128.0;
    private static final double VILLAGER_PROTECT_RADIUS = 16.0;

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide() || !Config.HONOR_ENABLED.get()) return;
        Entity killerEntity = event.getSource().getEntity();
        if (!(killerEntity instanceof ServerPlayer player)) return;
        Entity killed = event.getEntity();

        if (killed instanceof Villager) {
            HonorService.change(player, -Config.HONOR_VILLAGER_KILL_LOSS.get(), "Você matou um villager");
            return;
        }
        if (killed instanceof Raider) {
            if (killed.level() instanceof ServerLevel level) {
                Raid raid = level.getRaidAt(killed.blockPosition());
                if (raid != null && raid.isActive()
                        && player.distanceToSqr(Vec3.atCenterOf(raid.getCenter())) <= RAID_DEFENSE_RADIUS * RAID_DEFENSE_RADIUS) {
                    HonorService.changeCapped(player, "raid", Config.HONOR_RAID_GAIN.get(),
                            Config.HONOR_RAID_CAP.get(), "Você defendeu a vila em uma raid");
                    return;
                }
            }
        }
        // Saqueadores e outros illagers contam em qualquer lugar, não só perto da vila.
        if (killed instanceof AbstractIllager) {
            HonorService.changeCapped(player, "saqueador", Config.HONOR_PILLAGER_GAIN.get(),
                    Config.HONOR_PILLAGER_CAP.get(), "Você derrotou um saqueador");
            return;
        }
        if (killed instanceof Enemy && nearVillager(killed)) {
            HonorService.changeCapped(player, "monstro", Config.HONOR_MONSTER_KILL_GAIN.get(),
                    Config.HONOR_MONSTER_CAP.get(), "Você protegeu os villagers de um monstro");
        }
    }

    /** Bater em um villager (sem matar) tira honra e pode fazê-lo correr. */
    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide() || event.getNewDamage() <= 0) return;
        if (!(event.getEntity() instanceof Villager villager)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;

        if (villager.isAlive() && Config.HONOR_ENABLED.get()) {
            HonorService.change(player, -Config.HONOR_HIT_LOSS.get(), "Você bateu em um villager");
        }
        ConversationManager.onVillagerAttacked(player, villager);
        if (villager.isAlive() && villager.getRandom().nextInt(100) < Config.ATTACK_FLEE_CHANCE.get()) {
            HonorHostility.fleeFromAttack(villager, player);
        }
    }

    /** Trocas normais com villagers (e comerciantes) aumentam um pouco a honra. */
    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent event) {
        if (!Config.HONOR_ENABLED.get() || !(event.getEntity() instanceof ServerPlayer player)) return;
        HonorService.changeCapped(player, "troca", Config.HONOR_TRADE_GAIN.get(),
                Config.HONOR_TRADE_CAP.get(), "Você fez uma troca");
    }

    private static boolean nearVillager(Entity monster) {
        if (!(monster.level() instanceof ServerLevel level)) return false;
        double radiusSq = VILLAGER_PROTECT_RADIUS * VILLAGER_PROTECT_RADIUS;
        return !level.getEntitiesOfClass(Villager.class,
                monster.getBoundingBox().inflate(VILLAGER_PROTECT_RADIUS),
                v -> v.isAlive() && v.distanceToSqr(monster) <= radiusSq).isEmpty();
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        // Cópia em qualquer respawn (morte ou volta do End), para nunca perder a honra.
        HonorStore.copy(event.getOriginal(), event.getEntity());
    }

    private HonorEvents() {}
}
