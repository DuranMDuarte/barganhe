package com.barganhe.voice;

import com.barganhe.Barganhe;
import com.barganhe.Config;
import com.barganhe.audio.Audio;
import com.barganhe.audio.SpeechBuffer;
import com.barganhe.conversation.ConversationManager;
import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.VolumeCategory;
import de.maxhenkel.voicechat.api.audiochannel.EntityAudioChannel;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;

/** Ponte com o Simple Voice Chat: junta o microfone em frases e toca a voz no villager. */
@ForgeVoicechatPlugin
public final class BarganheVoicePlugin implements VoicechatPlugin {
    private static final String CATEGORY = "villagers";
    private static final Map<UUID, Recording> RECORDINGS = new ConcurrentHashMap<>();
    private static volatile VoicechatServerApi api;

    private static final class Recording {
        OpusDecoder decoder;
        final SpeechBuffer speech = new SpeechBuffer();
    }

    @Override
    public String getPluginId() {
        return Barganhe.ID;
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, event -> {
            api = event.getVoicechat();
            VolumeCategory category = api.volumeCategoryBuilder().setId(CATEGORY).setName("Villagers").build();
            api.registerVolumeCategory(category);
        });
        registration.registerEvent(VoicechatServerStoppedEvent.class, event -> {
            RECORDINGS.keySet().forEach(BarganheVoicePlugin::reset);
            api = null;
        });
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophone);
    }

    private void onMicrophone(MicrophonePacketEvent event) {
        VoicechatConnection sender = event.getSenderConnection();
        if (sender == null) return;
        UUID player = sender.getPlayer().getUuid();
        // Enquanto o villager pensa ou fala, o microfone é ignorado (evita ouvir o próprio eco).
        if (!ConversationManager.isListening(player)) return;

        byte[] opus = event.getPacket().getOpusEncodedData();
        Recording recording = RECORDINGS.computeIfAbsent(player, id -> new Recording());
        synchronized (recording) {
            if (opus.length == 0) { // o cliente soltou o botão de falar
                recording.speech.release();
                return;
            }
            if (recording.decoder == null) recording.decoder = event.getVoicechat().createDecoder();
            recording.speech.add(recording.decoder.decode(opus), Config.MIC_THRESHOLD.get(), System.currentTimeMillis());
        }
    }

    /** Chamado a cada tick: entrega as frases que terminaram. */
    public static void flushFinished(MinecraftServer server) {
        long now = System.currentTimeMillis();
        RECORDINGS.forEach((id, recording) -> {
            short[] pcm;
            synchronized (recording) {
                pcm = recording.speech.poll(now);
                if (pcm != null && recording.decoder != null) recording.decoder.resetState();
            }
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (pcm == null || player == null) return;
            short[] small = Audio.resample(pcm, Audio.VOICECHAT_RATE, 16000);
            ConversationManager.onVoice(player, Audio.toWav(small, 16000));
        });
    }

    /** O jogador está no meio de uma frase. */
    public static boolean isSpeaking(UUID player) {
        Recording recording = RECORDINGS.get(player);
        if (recording == null) return false;
        synchronized (recording) {
            return recording.speech.hasVoice();
        }
    }

    public static void reset(UUID player) {
        Recording recording = RECORDINGS.remove(player);
        if (recording == null) return;
        synchronized (recording) {
            if (recording.decoder != null) recording.decoder.close();
            recording.decoder = null;
        }
    }

    /** Devolve quanto tempo, em ms, a fala vai durar (0 se não tocou). */
    public static long play(Villager villager, Audio.Pcm pcm) {
        VoicechatServerApi server = api;
        if (server == null || !villager.isAlive()) return 0;
        EntityAudioChannel channel = server.createEntityAudioChannel(UUID.randomUUID(), server.fromEntity(villager));
        if (channel == null) return 0;
        channel.setCategory(CATEGORY);
        channel.setDistance(24);
        short[] audio = Audio.resample(pcm.samples(), pcm.rate(), Audio.VOICECHAT_RATE);
        server.createAudioPlayer(channel, server.createEncoder(), audio).startPlaying();
        return audio.length * 1000L / Audio.VOICECHAT_RATE;
    }
}
