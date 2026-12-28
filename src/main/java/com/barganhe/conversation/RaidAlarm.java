package com.barganhe.conversation;

import com.barganhe.Config;
import com.barganhe.ai.AiLevel;
import com.barganhe.audio.Audio;
import com.barganhe.speech.Lines;
import com.barganhe.speech.Recorded;
import com.barganhe.voice.BarganheVoicePlugin;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;

/**
 * Invasão: gritaria no começo; depois quase silêncio, com um ou outro cochicho e a torcida a cada invasor
 * abatido; na vitória, comemoração. Sem balões de texto.
 */
final class RaidAlarm {
    private static final double RADIUS = 48;
    /** Duração da gritaria do começo. */
    private static final int PANIC_TICKS = 20 * 20;
    /** Intervalo mínimo entre dois gritos, para as vozes não virarem barulho. */
    private static final int GAP_TICKS = 8;
    private static final int AI_GAP_TICKS = 4 * 20;
    /** Depois da gritaria, uma fala na vila inteira a cada 20 a 40 s. */
    private static final int QUIET_TICKS = 20 * 20;
    private static final int KILL_GAP_TICKS = 6 * 20;
    private static final Random RANDOM = new Random();

    private static final class State {
        final long start = tick;
        long nextQuiet = tick + PANIC_TICKS + QUIET_TICKS;
        long nextKill;
    }

    private static final Map<String, State> RAIDS = new HashMap<>();
    /** Próximo grito de cada villager durante a gritaria. */
    private static final Map<UUID, Long> NEXT = new HashMap<>();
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
        Map<String, List<Villager>> fighting = new HashMap<>();
        Map<String, List<Villager>> won = new HashMap<>();
        for (Villager villager : near) {
            ServerLevel level = (ServerLevel) villager.level();
            Raid raid = level.getRaidAt(villager.blockPosition());
            if (raid == null) continue;
            if (raid.isVictory()) {
                won.computeIfAbsent(id(level, raid), k -> new ArrayList<>()).add(villager);
            } else if (raid.isActive() && !raid.isOver()) {
                fighting.computeIfAbsent(id(level, raid), k -> new ArrayList<>()).add(villager);
            }
        }
        fighting.forEach((id, villagers) -> {
            State state = RAIDS.computeIfAbsent(id, k -> new State());
            if (tick - state.start < PANIC_TICKS) {
                panic(villagers);
            } else if (tick >= state.nextQuiet) {
                state.nextQuiet = tick + QUIET_TICKS + RANDOM.nextInt(QUIET_TICKS);
                oneOf(villagers, Lines.Situation.INVASAO_CALMA);
            }
        });
        // Só quem viu a luta comemora, uma vez, e poucos, para dar para ouvir.
        won.forEach((id, villagers) -> {
            if (RAIDS.remove(id) == null) return;
            villagers.stream().limit(4).forEach(v -> shout(v, Lines.Situation.INVASAO_VITORIA));
            NEXT.clear();
        });
    }

    private static void panic(List<Villager> villagers) {
        for (Villager villager : villagers) {
            long next = NEXT.computeIfAbsent(villager.getUUID(), v -> tick + RANDOM.nextInt(60));
            // No 100% IA cada grito é um pedido ao Gemini e à voz: bem menos gritos.
            int gap = Config.aiLevel() == AiLevel.TOTAL ? AI_GAP_TICKS : GAP_TICKS;
            if (tick >= next && tick - lastShout >= gap) {
                lastShout = tick;
                NEXT.put(villager.getUUID(), tick + 140 + RANDOM.nextInt(160));
                shout(villager, Lines.Situation.INVASAO);
            }
        }
    }

    /** Um invasor caiu: alguém por perto torce, sem repetir a cada golpe. */
    static void onRaiderKilled(Raider raider) {
        if (!(raider.level() instanceof ServerLevel level)) return;
        Raid raid = level.getRaidAt(raider.blockPosition());
        if (raid == null || !raid.isActive() || raid.isOver()) return;
        State state = RAIDS.computeIfAbsent(id(level, raid), k -> new State());
        if (tick < state.nextKill) return;
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class,
                raider.getBoundingBox().inflate(RADIUS), Villager::isAlive);
        if (oneOf(villagers, Lines.Situation.INVASAO_ABATE)) {
            state.nextKill = tick + KILL_GAP_TICKS;
            // O cochicho não vem logo em cima da torcida.
            state.nextQuiet = Math.max(state.nextQuiet, tick + QUIET_TICKS);
        }
    }

    private static boolean oneOf(List<Villager> villagers, Lines.Situation situation) {
        List<Villager> adults = villagers.stream().filter(v -> !v.isBaby()).toList();
        if (adults.isEmpty()) return false;
        shout(adults.get(RANDOM.nextInt(adults.size())), situation);
        return true;
    }

    private static String id(ServerLevel level, Raid raid) {
        return level.dimension().location() + " " + raid.getId();
    }

    static void shout(Villager villager, Lines.Situation situation) {
        boolean voice = Config.VOICE_REPLY.get() && !"nenhum".equals(Config.voiceProvider()) && !villager.isBaby();
        if (situation == Lines.Situation.INVASAO) {
            ((ServerLevel) villager.level()).sendParticles(ParticleTypes.SPLASH,
                    villager.getX(), villager.getY() + 2, villager.getZ(), 10, 0.3, 0.2, 0.3, 0);
        }
        if (voice && Config.aiLevel() == AiLevel.TOTAL
                && villager.level().getNearestPlayer(villager, RADIUS) instanceof ServerPlayer player) {
            improvisedShout(player, villager, situation);
            return;
        }
        Audio.Pcm pcm = voice
                ? Recorded.load(Lines.pick(situation, ConversationManager.region(villager), RANDOM), Recorder.folder())
                : null;
        if (pcm == null || BarganheVoicePlugin.play(villager, pcm) == 0) murmur(villager, situation);
    }

    private static void improvisedShout(ServerPlayer player, Villager villager, Lines.Situation situation) {
        String event = switch (situation) {
            case INVASAO -> "Saqueadores estão invadindo a vila agora. Grite em pânico, bem curto.";
            case INVASAO_ABATE -> "O jogador ou um golem acabou de abater um invasor. Comemore rapidinho.";
            case INVASAO_VITORIA -> "A invasão acabou e a vila venceu. Comemore.";
            default -> "A invasão continua. Cochiche pedindo silêncio ou comente baixinho, escondido.";
        };
        ConversationManager.improvise(villager, event)
                .thenCompose(text -> text.isBlank() ? CompletableFuture.<Audio.Pcm>completedFuture(null)
                        : ConversationManager.voiceOf(player, villager, text))
                .whenComplete((pcm, error) -> player.server.execute(() -> {
                    if (!villager.isAlive()) return;
                    if (pcm == null || BarganheVoicePlugin.play(villager, pcm) == 0) murmur(villager, situation);
                }));
    }

    private static void murmur(Villager villager, Lines.Situation situation) {
        villager.playSound(switch (situation) {
            case INVASAO -> SoundEvents.VILLAGER_HURT;
            case INVASAO_VITORIA -> SoundEvents.VILLAGER_CELEBRATE;
            case INVASAO_ABATE -> SoundEvents.VILLAGER_YES;
            default -> SoundEvents.VILLAGER_AMBIENT;
        }, 0.8f, villager.getVoicePitch());
    }

    static void clear() {
        NEXT.clear();
        RAIDS.clear();
    }

    private RaidAlarm() {}
}
