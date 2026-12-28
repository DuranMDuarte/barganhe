package com.barganhe.ai;

import com.barganhe.audio.Audio;
import com.barganhe.haggle.Mood;
import com.barganhe.haggle.Request;
import com.barganhe.speech.Topic;
import com.barganhe.region.RegionalDialect;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Quem "pensa" pelo villager. Hoje só existe o Gemini; o modo offline com respostas
 * pré-definidas será outra implementação desta interface.
 */
public interface NegotiationBrain {

    record VillagerContext(String profession, String personality, List<String> trades,
                           int percent, int roundsLeft, List<String> history, String language, boolean robbed,
                           String weaponScript, int honor, boolean creditEligible, boolean lowHonor,
                           RegionalDialect.Region region, boolean cannedLines, AiLevel level, String event) {
        public VillagerContext(String profession, String personality, List<String> trades,
                               int percent, int roundsLeft, List<String> history, String language, boolean robbed,
                               String weaponScript, int honor, boolean creditEligible, boolean lowHonor,
                               RegionalDialect.Region region, boolean cannedLines) {
            this(profession, personality, trades, percent, roundsLeft, history, language, robbed, weaponScript,
                    honor, creditEligible, lowHonor, region, cannedLines, AiLevel.ECONOMICA, null);
        }

        public VillagerContext(String profession, String personality, List<String> trades,
                               int percent, int roundsLeft, List<String> history, String language, boolean robbed,
                               String weaponScript, int honor, boolean creditEligible, boolean lowHonor,
                               RegionalDialect.Region region) {
            this(profession, personality, trades, percent, roundsLeft, history, language, robbed, weaponScript,
                    honor, creditEligible, lowHonor, region, false);
        }

        /** Pedido de uma fala sobre um acontecimento do jogo, sem o jogador ter falado. */
        public VillagerContext about(String what) {
            return new VillagerContext(profession, personality, trades, percent, roundsLeft, history, language,
                    robbed, weaponScript, honor, creditEligible, lowHonor, region, cannedLines, level, what);
        }
    }

    /** Exatamente um entre wav e text vem preenchido. */
    record PlayerLine(byte[] wav, String text) {}

    /** speech vazia = o jogo usa uma fala pronta. item = número da troca pedida fiado (0 = não disse). */
    record Reply(String heard, String speech, Mood mood, Request request, int item, Topic topic) {}

    CompletableFuture<Reply> reply(VillagerContext context, PlayerLine line);

    /** Voz opcional; devolve null quando não há. */
    default CompletableFuture<Audio.Pcm> speak(String text, String voice) {
        return CompletableFuture.completedFuture(null);
    }
}
