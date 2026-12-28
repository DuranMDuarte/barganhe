package com.barganhe.conversation;

import com.barganhe.Barganhe;
import com.barganhe.Config;
import com.barganhe.ai.FishAudio;
import com.barganhe.audio.Audio;
import com.barganhe.speech.Recorded;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.loading.FMLPaths;

/** /barganhe gravar: gera no Fish Audio todas as falas pré-prontas, com a voz padrão de villager. */
final class Recorder {
    private static final AtomicBoolean RUNNING = new AtomicBoolean();

    static Path folder() {
        return FMLPaths.CONFIGDIR.get().resolve("barganhe/gravacoes");
    }

    private static Map<String, String> missing() {
        Map<String, String> missing = new LinkedHashMap<>(Recorded.files());
        missing.values().removeIf(name -> Recorded.bundled(name) || Files.isRegularFile(folder().resolve(name)));
        return missing;
    }

    /** O que falta gravar e quanto custa (1 crédito por byte de texto). */
    static boolean has(String text) {
        String name = Recorded.files().get(text);
        return name != null && (Recorded.bundled(name) || Files.isRegularFile(folder().resolve(name)));
    }

    static String summary() {
        Map<String, String> missing = missing();
        return missing.size() + " de " + Recorded.files().size() + " falas por gravar, cerca de " + credits(missing)
                + " créditos do Fish Audio. Pasta: " + folder().toAbsolutePath();
    }

    private static int credits(Map<String, String> lines) {
        return lines.keySet().stream().mapToInt(t -> t.getBytes(StandardCharsets.UTF_8).length).sum();
    }

    /** O que o /barganhe regravar vai refazer, antes de gastar créditos. */
    static List<String> preview(String query) {
        Map<String, String> found = Recorded.matching(query);
        if (found.isEmpty()) return List.of("Nenhuma fala tem esse trecho.");
        List<String> out = new ArrayList<>();
        out.add(found.size() + " falas, cerca de " + credits(found) + " créditos do Fish Audio:");
        found.keySet().stream().limit(10).forEach(text -> out.add("- " + text));
        if (found.size() > 10) out.add("... e mais " + (found.size() - 10) + ".");
        out.add("Para regravar, digite /barganhe regravar confirmar " + query);
        return out;
    }

    static void redo(MinecraftServer server, String query, Consumer<String> report) {
        Map<String, String> found = Recorded.matching(query);
        if (found.isEmpty()) {
            report.accept("Nenhuma fala tem esse trecho.");
            return;
        }
        run(server, found, report);
    }

    static void record(MinecraftServer server, Consumer<String> report) {
        run(server, missing(), report);
    }

    private static void run(MinecraftServer server, Map<String, String> lines, Consumer<String> report) {
        String key = Config.fishApiKey();
        if (key.isEmpty()) {
            report.accept("Falta a chave do Fish Audio. Coloque no menu (tecla K), aba Voz.");
            return;
        }
        if (!RUNNING.compareAndSet(false, true)) {
            report.accept("Já estou gravando.");
            return;
        }
        FishAudio fish = new FishAudio(key, Config.FISH_MODEL.get(), Config.FISH_VOICE.getDefault(), "pt", "normal");
        Path folder = folder();
        report.accept("Gravando " + lines.size() + " falas; pode continuar jogando.");
        Thread thread = new Thread(() -> {
            int done = 0;
            String result;
            try {
                Files.createDirectories(folder);
                for (Map.Entry<String, String> line : lines.entrySet()) {
                    if (!server.isRunning()) return;
                    Audio.Pcm pcm = trim(speak(fish, line.getKey()));
                    // Arquivo temporário: uma gravação interrompida não fica pela metade.
                    Path temp = Files.createTempFile(folder, "fala", ".tmp");
                    Files.write(temp, Audio.toWav(pcm.samples(), pcm.rate()));
                    Files.move(temp, folder.resolve(line.getValue()), StandardCopyOption.REPLACE_EXISTING);
                    if (++done % 25 == 0) {
                        String progress = "Gravadas " + done + " de " + lines.size() + "...";
                        server.execute(() -> report.accept(progress));
                    }
                }
                result = "Pronto: " + done + " falas gravadas em " + folder.toAbsolutePath();
            } catch (Exception e) {
                Barganhe.LOG.warn("Falha ao gravar as falas", e);
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                result = "Parei depois de " + done + " falas: " + cause.getMessage()
                        + ". Rode o comando de novo para terminar.";
            } finally {
                RUNNING.set(false);
            }
            String message = result;
            server.execute(() -> report.accept(message));
        }, "barganhe-gravacao");
        thread.setDaemon(true);
        thread.start();
    }

    private static Audio.Pcm speak(FishAudio fish, String text) throws InterruptedException {
        for (int attempt = 1; ; attempt++) {
            try {
                Audio.Pcm pcm = fish.speak(text, "").join();
                if (pcm.samples().length == 0) throw new IllegalStateException("áudio vazio");
                return pcm;
            } catch (RuntimeException e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                // Sem crédito ou chave errada: não adianta insistir.
                boolean hopeless = cause instanceof FishAudio.ApiException api && api.status >= 400
                        && api.status < 429;
                if (hopeless || attempt == 4) throw e;
                Thread.sleep(5000L * attempt);
            }
        }
    }

    /** Corta o silêncio das pontas: arquivos menores e trechos que se juntam bem. */
    private static Audio.Pcm trim(Audio.Pcm pcm) {
        short[] s = pcm.samples();
        int start = 0, end = s.length, pad = pcm.rate() / 10;
        while (start < end && Math.abs(s[start]) < 300) start++;
        while (end > start && Math.abs(s[end - 1]) < 300) end--;
        return new Audio.Pcm(Arrays.copyOfRange(s, Math.max(0, start - pad), Math.min(s.length, end + pad)),
                pcm.rate());
    }

    private Recorder() {}
}
