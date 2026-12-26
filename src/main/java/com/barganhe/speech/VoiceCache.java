package com.barganhe.speech;

import com.barganhe.audio.Audio;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Guarda o áudio das falas prontas em disco, para pagar a voz de cada uma só uma vez. */
public final class VoiceCache {
    private final Path folder;

    public VoiceCache(Path folder) {
        this.folder = folder;
    }

    /** @param voiceId identifica provedor, voz, modelo e idioma: mudou um deles, o áudio é refeito. */
    public CompletableFuture<Audio.Pcm> get(String voiceId, String text, Supplier<CompletableFuture<Audio.Pcm>> generate) {
        Path file = folder.resolve(hash(voiceId + "|" + text) + ".wav");
        try {
            if (Files.isRegularFile(file)) {
                return CompletableFuture.completedFuture(Audio.decode(Files.readAllBytes(file), 24000));
            }
        } catch (IOException | RuntimeException e) {
            // Arquivo estragado: gera de novo.
        }
        return generate.get().thenApply(pcm -> {
            if (pcm != null && pcm.samples().length > 0) save(file, pcm);
            return pcm;
        });
    }

    private void save(Path file, Audio.Pcm pcm) {
        try {
            Files.createDirectories(folder);
            Path temp = Files.createTempFile(folder, "fala", ".tmp");
            Files.write(temp, Audio.toWav(pcm.samples(), pcm.rate()));
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            // Sem cache desta vez; a fala toca do mesmo jeito.
        }
    }

    private static String hash(String text) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)), 0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
