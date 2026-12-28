package com.barganhe.offline;

import com.barganhe.ai.NegotiationBrain;
import com.barganhe.audio.Audio;
import com.barganhe.haggle.Mood;
import com.barganhe.haggle.Request;
import com.barganhe.speech.Topic;
import com.barganhe.speech.Lines;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O villager sem IA: reconhece a fala no computador e entende por palavras. */
public final class OfflineBrain implements NegotiationBrain {
    private static final Pattern RESULT = Pattern.compile(" por \\d+ (\\S+)$");

    @Override
    public CompletableFuture<Reply> reply(VillagerContext context, PlayerLine line) {
        CompletableFuture<List<String>> heard = line.text() != null
                ? CompletableFuture.completedFuture(line.text().isBlank() ? List.of() : List.of(line.text()))
                : VoiceModel.hypotheses(Audio.decode(line.wav(), 16000).samples());
        // Houve voz (o filtro de volume já passou) mas nenhuma palavra: o villager avisa em vez de ignorar.
        return heard.thenApply(texts -> texts.isEmpty() ? new Reply("...", "", Mood.NEUTRO, Request.NENHUM, 0,
                Topic.NAO_ENTENDI) : best(context, texts));
    }

    /** A primeira hipótese, a não ser que só uma das outras faça sentido (e não seja briga). */
    public static Reply best(VillagerContext context, List<String> texts) {
        Reply first = understand(context, texts.get(0));
        if (recognized(first)) return first;
        for (String other : texts.subList(1, texts.size())) {
            Reply reply = understand(context, other);
            IntentClassifier.Intent intent = intent(reply);
            if (IntentClassifier.recognized(intent) && !IntentClassifier.hostile(intent)
                    && reply.topic() != Topic.REPETIDO) {
                return reply;
            }
        }
        return first;
    }

    private static boolean recognized(Reply reply) {
        return IntentClassifier.recognized(intent(reply));
    }

    private static IntentClassifier.Intent intent(Reply reply) {
        return new IntentClassifier.Intent(reply.mood(), reply.request(), reply.item(), reply.topic());
    }

    public static Reply understand(VillagerContext context, String text) {
        List<String> results = new ArrayList<>();
        for (String trade : context.trades()) {
            Matcher matcher = RESULT.matcher(trade);
            results.add(matcher.find() ? matcher.group(1) : "");
        }
        IntentClassifier.Intent intent = IntentClassifier.classify(text, results,
                askedWhichItem(context.history()), askedToBuy(context.history()),
                repeated(context.history(), text));
        return new Reply(text, "", intent.mood(), intent.request(), intent.item(), intent.topic());
    }

    private static boolean askedWhichItem(List<String> history) {
        if (history.isEmpty()) return false;
        String last = history.get(history.size() - 1);
        return Lines.Situation.FIADO_QUAL.variants.stream().anyMatch(last::contains);
    }

    private static boolean askedToBuy(List<String> history) {
        return !history.isEmpty() && Lines.isOffer(history.get(history.size() - 1));
    }

    private static boolean repeated(List<String> history, String text) {
        String mine = "Jogador: " + text;
        for (int i = history.size() - 1; i >= 0; i--) {
            if (history.get(i).startsWith("Jogador: ")) return history.get(i).equalsIgnoreCase(mine);
        }
        return false;
    }
}
