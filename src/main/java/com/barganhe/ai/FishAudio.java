package com.barganhe.ai;

import com.barganhe.audio.Audio;
import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/** Voz do villager pelo Fish Audio (POST /v1/tts, saída WAV 24 kHz PCM 16 bits mono). */
public final class FishAudio {
    private static final String URL = "https://api.fish.audio/v1/tts";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public static final class ApiException extends RuntimeException {
        public final int status;

        ApiException(int status, String body) {
            super("Fish Audio HTTP " + status + ": " + body);
            this.status = status;
        }
    }

    private final String key, model, voiceId, language, latency;

    public FishAudio(String key, String model, String voiceId, String language, String latency) {
        this.key = key;
        this.model = model;
        this.voiceId = voiceId;
        this.language = language;
        this.latency = latency;
    }

    /** @param ignoredVoice voz do Gemini; o Fish usa o reference_id configurado. */
    public CompletableFuture<Audio.Pcm> speak(String text, String ignoredVoice) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(URL))
                .timeout(Duration.ofSeconds(45))
                .header("Authorization", "Bearer " + key)
                .header("Content-Type", "application/json")
                .header("model", model)
                .POST(HttpRequest.BodyPublishers.ofString(
                        requestBody(text, voiceId, language, latency).toString(), StandardCharsets.UTF_8))
                .build();
        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray()).thenApply(response -> {
            if (response.statusCode() / 100 != 2) {
                String body = new String(response.body(), StandardCharsets.UTF_8);
                throw new ApiException(response.statusCode(), body.substring(0, Math.min(500, body.length())));
            }
            return parse(response.body());
        });
    }

    public static JsonObject requestBody(String text, String voiceId, String language, String latency) {
        JsonObject body = new JsonObject();
        body.addProperty("text", text);
        if (voiceId != null && !voiceId.isBlank()) body.addProperty("reference_id", voiceId);
        body.addProperty("format", "wav");
        body.addProperty("sample_rate", 24000);
        if (language != null && !language.isBlank()) body.addProperty("language", language);
        if (latency != null && !latency.isBlank()) body.addProperty("latency", latency);
        return body;
    }

    public static Audio.Pcm parse(byte[] audioBytes) {
        return Audio.decode(audioBytes, 24000);
    }
}
