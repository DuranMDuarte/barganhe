package com.barganhe.conversation;

import com.barganhe.Config;
import com.barganhe.audio.Audio;
import com.barganhe.speech.Lines;
import com.barganhe.speech.Recorded;
import com.barganhe.voice.BarganheVoicePlugin;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.raid.Raid;

/** Durante uma invasão os villagers perto dos jogadores gritam; na vitória, comemoram. */
final class RaidAlarm {
    private static final double RADIUS = 48;
    /** Intervalo mínimo entre dois gritos, para as vozes não virarem barulho. */
    private static final int GAP_TICKS = 8;
    private static final Random RANDOM = new Random();

    /** Próximo grito de cada villager. */
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    private static final Set<String> FIGHTING = new HashSet<>();
    private static long tick, lastShout;

    static boolean underAttack(Villager villager) {
        if (!(villager.level() instanceof ServerLevel level)) return false;
        Raid raid = level.getRaidAt(villager.blockPosition());
        return raid != null && raid.isActive() && !raid.isOver();
    }

    static void tick(MinecraftServer server) {
        if (++tick % 10 != 0) return;
        Set<Villager> near = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            near.addAll(player.serverLevel().getEntitiesOfClass(Villager.class,
                    player.getBoundingBox().inflate(RADIUS), Villager::isAlive));
        }
        Set<String> celebrated = new HashSet<>();
        int voices = 0;
        for (Villager villager : near) {
            ServerLevel level = (ServerLevel) villager.level();
            Raid raid = level.getRaidAt(villager.blockPosition());
            if (raid == null) continue;
            String id = level.dimension().location() + " " + raid.getId();
            if (raid.isVictory()) {
                // Só quem viu a luta comemora, e poucos, para dar para ouvir.
                if (FIGHTING.contains(id) && voices < 4 && NEXT.remove(villager.getUUID()) != null) {
                    voices++;
                    celebrated.add(id);
                    shout(villager, Lines.Situation.INVASAO_VITORIA);
                }
            } else if (raid.isActive() && !raid.isOver()) {
                FIGHTING.add(id);
                long next = NEXT.computeIfAbsent(villager.getUUID(), v -> tick + RANDOM.nextInt(60));
                if (tick >= next && tick - lastShout >= GAP_TICKS) {
                    lastShout = tick;
                    NEXT.put(villager.getUUID(), tick + 140 + RANDOM.nextInt(160));
                    shout(villager, Lines.Situation.INVASAO);
                }
            }
        }
        FIGHTING.removeAll(celebrated);
    }

    static void shout(Villager villager, Lines.Situation situation) {
        String line = Lines.pick(situation, ConversationManager.region(villager), RANDOM);
        SpeechBubbles.show(villager, line);
        long duration = 0;
        if (Config.VOICE_REPLY.get() && !"nenhum".equals(Config.voiceProvider()) && !villager.isBaby()) {
            Audio.Pcm pcm = Recorded.load(line, Recorder.folder());
            if (pcm != null) duration = BarganheVoicePlugin.play(villager, pcm);
        }
        if (duration == 0) {
            villager.playSound(situation == Lines.Situation.INVASAO ? SoundEvents.VILLAGER_HURT
                    : SoundEvents.VILLAGER_CELEBRATE, 0.8f, villager.getVoicePitch());
        }
        if (situation == Lines.Situation.INVASAO) {
            ((ServerLevel) villager.level()).sendParticles(ParticleTypes.SPLASH,
                    villager.getX(), villager.getY() + 2, villager.getZ(), 10, 0.3, 0.2, 0.3, 0);
        }
    }

    static void clear() {
        NEXT.clear();
        FIGHTING.clear();
    }

    private RaidAlarm() {}
}
