package com.barganhe.honor;

import com.barganhe.Config;
import com.barganhe.haggle.GolemAlarm;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.Vec3;

/** Honra muito baixa: villagers fogem do jogador e alertam os golems de ferro. */
public final class HonorHostility {
    private static final double RADIUS = 16.0;
    private static final int SCAN_INTERVAL = 10;
    private static final long PANIC_MEMORY_TICKS = 60L;
    private static final long ALERT_COOLDOWN = 100L;
    private static final float FLEE_SPEED = 1.25F;

    private static final Map<UUID, Long> LAST_ALERT = new ConcurrentHashMap<>();
    private static int scanCounter;

    public static boolean isHostile(int honor) {
        return Honor.isHostile(honor, Config.HONOR_HOSTILE_AT.get());
    }

    public static boolean isHostile(ServerPlayer player) {
        return Config.HONOR_ENABLED.get() && isHostile(HonorStore.get(player));
    }

    public static void tick(MinecraftServer server) {
        if (!Config.HONOR_ENABLED.get()) return;
        if (++scanCounter < SCAN_INTERVAL) return;
        scanCounter = 0;
        long gameTime = server.overworld().getGameTime();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || !isHostile(player)) continue;
            ServerLevel level = player.serverLevel();
            List<Villager> villagers = level.getEntitiesOfClass(Villager.class,
                    player.getBoundingBox().inflate(RADIUS), Villager::isAlive);
            if (villagers.isEmpty()) continue;

            boolean mayAlert = mayAlert(player.getUUID(), gameTime);
            Villager nearest = null;
            for (Villager villager : villagers) {
                if (villager.getTradingPlayer() != null) {
                    var trading = villager.getTradingPlayer();
                    villager.setTradingPlayer(null);
                    trading.closeContainer();
                }
                flee(villager, player);
                if (mayAlert && (nearest == null || villager.distanceToSqr(player) < nearest.distanceToSqr(player))) {
                    nearest = villager;
                }
            }
            if (mayAlert && nearest != null && GolemAlarm.alert(nearest, player) != null) {
                LAST_ALERT.put(player.getUUID(), gameTime);
            }
        }
    }

    private static boolean mayAlert(UUID player, long gameTime) {
        Long last = LAST_ALERT.get(player);
        return last == null || gameTime - last >= ALERT_COOLDOWN;
    }

    /** Chamado quando um jogador bate num villager: entra em pânico e corre para longe. */
    public static void fleeFromAttack(Villager villager, ServerPlayer player) {
        flee(villager, player, PANIC_MEMORY_TICKS * 2, true);
    }

    private static void flee(Villager villager, ServerPlayer player) {
        flee(villager, player, PANIC_MEMORY_TICKS, false);
    }

    private static void flee(Villager villager, ServerPlayer player, long memoryTicks, boolean forceNewTarget) {
        if (villager.isSleeping()) villager.stopSleeping();
        ServerLevel level = (ServerLevel) villager.level();
        Brain<Villager> brain = villager.getBrain();
        brain.setMemoryWithExpiry(MemoryModuleType.HURT_BY, level.damageSources().playerAttack(player), memoryTicks);
        brain.setMemoryWithExpiry(MemoryModuleType.HURT_BY_ENTITY, player, memoryTicks);
        if (!brain.isActive(Activity.PANIC)) {
            brain.eraseMemory(MemoryModuleType.PATH);
            brain.eraseMemory(MemoryModuleType.WALK_TARGET);
            brain.setActiveActivityIfPossible(Activity.PANIC);
        } else if (forceNewTarget) {
            brain.eraseMemory(MemoryModuleType.PATH);
            brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        }
        if (!brain.hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
            Vec3 away = LandRandomPos.getPosAway(villager, 16, 7, player.position());
            if (away == null) away = radialAway(villager, player);
            brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(away, FLEE_SPEED, 0));
            villager.getNavigation().moveTo(away.x, away.y, away.z, FLEE_SPEED);
        }
    }

    private static Vec3 radialAway(Villager villager, ServerPlayer player) {
        Vec3 diff = villager.position().subtract(player.position());
        if (diff.x * diff.x + diff.z * diff.z < 1.0E-4) {
            double angle = villager.getRandom().nextDouble() * Math.PI * 2.0;
            diff = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
        }
        diff = diff.normalize();
        return villager.position().add(diff.x * 12.0, 0.0, diff.z * 12.0);
    }

    public static void clear() {
        LAST_ALERT.clear();
        scanCounter = 0;
    }

    private HonorHostility() {}
}
