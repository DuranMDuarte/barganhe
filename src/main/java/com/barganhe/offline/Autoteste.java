package com.barganhe.offline;

import com.barganhe.Barganhe;
import com.barganhe.audio.Audio;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Só para o GitHub Actions: com a variável BARGANHE_AUTOTESTE (pasta com 1.wav, 2.wav...),
 * o servidor instalado reconhece os áudios com o .jar de verdade, registra no log e desliga.
 */
public final class Autoteste {
    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        String folder = System.getenv("BARGANHE_AUTOTESTE");
        if (folder == null) return;
        MinecraftServer server = event.getServer();
        // Como no jogo: o pedido parte do thread do servidor.
        VoiceModel.prepare(FMLPaths.CONFIGDIR.get().resolve("barganhe/vosk"), true).thenAccept(ok -> {
            Barganhe.LOG.info("AUTOTESTE modelo pronto: {}", ok);
            try {
                for (int i = 1; ok && Files.exists(Path.of(folder, i + ".wav")); i++) {
                    Audio.Pcm pcm = Audio.decode(Files.readAllBytes(Path.of(folder, i + ".wav")), 22050);
                    short[] small = Audio.resample(pcm.samples(), pcm.rate(), 16000);
                    int n = i;
                    VoiceModel.transcribe(small).whenComplete((text, error) ->
                            Barganhe.LOG.info("AUTOTESTE {} => {} {}", n, text, error == null ? "" : error.toString()));
                }
                VoiceModel.transcribe(new short[1600]).whenComplete((text, error) -> {
                    Barganhe.LOG.info("AUTOTESTE fim");
                    server.execute(() -> server.halt(false));
                });
            } catch (Exception e) {
                Barganhe.LOG.error("AUTOTESTE falhou", e);
                server.execute(() -> server.halt(false));
            }
            if (!ok) server.execute(() -> server.halt(false));
        });
    }

    private Autoteste() {}
}
