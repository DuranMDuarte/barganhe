package com.barganhe.ai;

import com.barganhe.audio.Audio;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public final class GeminiBrain implements NegotiationBrain {
    private static final String BASE = "https://generativelanguage.googleapis.com/v1beta/";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public static final class ApiException extends RuntimeException {
        public final int status;

        ApiException(int status, String body) {
            super("Gemini HTTP " + status + ": " + body);
            this.status = status;
        }
    }

    private final String key, chatModel, ttsModel;

    public GeminiBrain(String key, String chatModel, String ttsModel) {
        this.key = key;
        this.chatModel = chatModel;
        this.ttsModel = ttsModel;
    }

    @Override
    public CompletableFuture<Reply> reply(VillagerContext context, PlayerLine line) {
        String model = URLEncoder.encode(chatModel, StandardCharsets.UTF_8);
        return post("models/" + model + ":generateContent", GeminiJson.chatRequest(context, line).toString())
                .thenApply(GeminiJson::parseChat);
    }

    @Override
    public CompletableFuture<Audio.Pcm> speak(String text, String voice) {
        return post("interactions", GeminiJson.speechRequest(ttsModel, text, voice).toString())
                .thenApply(GeminiJson::parseSpeech);
    }

    private CompletableFuture<String> post(String path, String body) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(BASE + path))
                .timeout(Duration.ofSeconds(30))
                .header("x-goog-api-key", key)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply(response -> {
            if (response.statusCode() / 100 != 2) {
                String error = response.body();
                throw new ApiException(response.statusCode(), error.substring(0, Math.min(500, error.length())));
            }
            return response.body();
        });
    }
}
