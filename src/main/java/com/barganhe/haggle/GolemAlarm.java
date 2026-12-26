package com.barganhe.haggle;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.SpawnUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;

/** O villager corre até um golem de ferro, e o golem passa a atacar o jogador. */
public final class GolemAlarm {
    /** Marca os golems criados pelo mod; eles não largam ferro. */
    public static final String SPAWNED_TAG = "barganhe_golem";
    private static final double SEARCH_RADIUS = 32;
    private static final int TIMEOUT_TICKS = 160;

    private static final class Alarm {
        final Villager villager;
        final IronGolem golem;
        final UUID player;
        int ticks;

        Alarm(Villager villager, IronGolem golem, UUID player) {
            this.villager = villager;
            this.golem = golem;
            this.player = player;
        }
    }

    private static final Map<UUID, Alarm> ALARMS = new ConcurrentHashMap<>();

    public static boolean isFleeing(Villager villager) {
        return ALARMS.containsKey(villager.getUUID());
    }

    public static IronGolem start(Villager villager, ServerPlayer player) {
        IronGolem golem = findOrSpawn(villager);
        if (golem == null) return null;
        villager.stopSleeping();
        ALARMS.put(villager.getUUID(), new Alarm(villager, golem, player.getUUID()));
        return golem;
    }

    /** Alerta na hora o golem mais próximo (ou cria um), sem esperar o villager chegar até ele. */
    public static IronGolem alert(Villager villager, ServerPlayer player) {
        IronGolem golem = findOrSpawn(villager);
        if (golem == null) return null;
        alertGolem(golem, player);
        return golem;
    }

    private static void alertGolem(IronGolem golem, ServerPlayer player) {
        golem.setPersistentAngerTarget(player.getUUID());
        golem.startPersistentAngerTimer();
        golem.setTarget(player);
    }

    /** Golems construídos por jogadores não atacam jogadores, por isso são ignorados. */
    public static IronGolem findOrSpawn(Villager villager) {
        ServerLevel level = (ServerLevel) villager.level();
        List<IronGolem> golems = level.getEntitiesOfClass(IronGolem.class,
                villager.getBoundingBox().inflate(SEARCH_RADIUS), g -> g.isAlive() && !g.isPlayerCreated());
        IronGolem nearest = null;
        for (IronGolem golem : golems) {
            if (nearest == null || golem.distanceToSqr(villager) < nearest.distanceToSqr(villager)) nearest = golem;
        }
        if (nearest != null) return nearest;

        IronGolem spawned = SpawnUtil.trySpawnMob(EntityType.IRON_GOLEM, MobSpawnType.MOB_SUMMONED, level,
                villager.blockPosition(), 20, 8, 6, SpawnUtil.Strategy.LEGACY_IRON_GOLEM).orElse(null);
        if (spawned == null) { // lugar apertado: nasce ao lado do villager
            spawned = EntityType.IRON_GOLEM.spawn(level, villager.blockPosition(), MobSpawnType.MOB_SUMMONED);
        }
        if (spawned != null) spawned.getPersistentData().putBoolean(SPAWNED_TAG, true);
        return spawned;
    }

    public static void tick(MinecraftServer server) {
        for (Iterator<Alarm> it = ALARMS.values().iterator(); it.hasNext(); ) {
            Alarm alarm = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(alarm.player);
            if (player == null || !alarm.golem.isAlive()) {
                it.remove();
                continue;
            }
            boolean arrived = alarm.villager.distanceTo(alarm.golem) < 3.5;
            if (arrived || !alarm.villager.isAlive() || ++alarm.ticks >= TIMEOUT_TICKS) {
                alertGolem(alarm.golem, player);
                it.remove();
            } else {
                alarm.villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(alarm.golem, 0.8f, 2));
            }
        }
    }

    public static void clear() {
        ALARMS.clear();
    }

    private GolemAlarm() {}
}
