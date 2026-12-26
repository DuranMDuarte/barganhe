package com.barganhe.offline;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

/** Reconhecimento de fala em português no próprio computador (Vosk). */
public final class VoiceModel {
    public static final String URL = "https://alphacephei.com/vosk/models/vosk-model-small-pt-0.3.zip";
    public enum State { PARADO, PREPARANDO, PRONTO, FALHOU }

    private static final Logger LOG = LoggerFactory.getLogger("barganhe");
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "barganhe-reconhecimento");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile State state = State.PARADO;
    private static Model model;

    public static State state() {
        return state;
    }

    /** Carrega o modelo da pasta, baixando antes se preciso. Chamar de novo depois de falhar tenta outra vez. */
    public static synchronized CompletableFuture<Boolean> prepare(Path folder, boolean download) {
        if (state == State.PRONTO) return CompletableFuture.completedFuture(true);
        if (state != State.PREPARANDO) state = State.PREPARANDO;
        return CompletableFuture.supplyAsync(() -> {
            if (state == State.PRONTO) return true;
            try {
                Path found = find(folder);
                if (found == null && download) {
                    download(folder);
                    found = find(folder);
                }
                if (found == null) throw new IOException("modelo não encontrado em " + folder);
                LibVosk.setLogLevel(LogLevel.WARNINGS);
                model = new Model(found.toAbsolutePath().toString());
                state = State.PRONTO;
                return true;
            } catch (Throwable e) { // inclui falta da biblioteca nativa no sistema
                LOG.warn("Reconhecimento de voz offline indisponível: {}", e.toString());
                state = State.FALHOU;
                return false;
            }
        }, WORKER);
    }

    /** @param pcm áudio mono de 16 kHz. */
    public static CompletableFuture<String> transcribe(short[] pcm) {
        return CompletableFuture.supplyAsync(() -> {
            if (state != State.PRONTO) throw new IllegalStateException("reconhecimento de voz não está pronto");
            try (Recognizer recognizer = new Recognizer(model, 16000f)) {
                recognizer.acceptWaveForm(pcm, pcm.length);
                return com.google.gson.JsonParser.parseString(recognizer.getFinalResult())
                        .getAsJsonObject().get("text").getAsString();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }, WORKER);
    }

    private static Path find(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) return null;
        try (Stream<Path> paths = Files.walk(folder, 2)) {
            return paths.filter(VoiceModel::isModel)
                    .findFirst().orElse(null);
        }
    }

    /** Os modelos grandes têm am/ e conf/; os pequenos, como o de português, têm os arquivos soltos. */
    static boolean isModel(Path folder) {
        return Files.isRegularFile(folder.resolve("am/final.mdl")) || Files.isRegularFile(folder.resolve("final.mdl"));
    }

    private static void download(Path folder) throws IOException, InterruptedException {
        Files.createDirectories(folder);
        Path zip = Files.createTempFile(folder, "modelo", ".zip");
        Path temp = Files.createTempDirectory(folder, ".baixando");
        try {
            HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
                    .followRedirects(HttpClient.Redirect.NORMAL).build();
            HttpResponse<Path> response = http.send(HttpRequest.newBuilder(URI.create(URL))
                    .timeout(Duration.ofMinutes(10)).build(), HttpResponse.BodyHandlers.ofFile(zip));
            if (response.statusCode() != 200) throw new IOException("download falhou: HTTP " + response.statusCode());
            try (InputStream in = Files.newInputStream(zip)) {
                unzip(in, temp);
            }
            // Só aparece na pasta final depois de extraído por inteiro.
            try (Stream<Path> children = Files.list(temp)) {
                for (Path child : children.toList()) {
                    Files.move(child, folder.resolve(child.getFileName()), StandardCopyOption.ATOMIC_MOVE);
                }
            }
        } finally {
            Files.deleteIfExists(zip);
            Files.deleteIfExists(temp);
        }
    }

    static void unzip(InputStream in, Path target) throws IOException {
        Path root = target.toAbsolutePath().normalize();
        try (ZipInputStream zip = new ZipInputStream(in)) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                Path out = root.resolve(entry.getName()).normalize();
                if (!out.startsWith(root)) throw new IOException("arquivo fora da pasta: " + entry.getName());
                if (entry.isDirectory()) {
                    Files.createDirectories(out);
                } else {
                    Files.createDirectories(out.getParent());
                    Files.copy(zip, out);
                }
            }
        }
    }

    private VoiceModel() {}
}
