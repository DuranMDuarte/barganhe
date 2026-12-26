package com.barganhe.voice;

import com.barganhe.Barganhe;
import com.barganhe.audio.Audio;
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
import java.util.ArrayList;
import java.util.List;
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
    private static final int MIN_SAMPLES = Audio.VOICECHAT_RATE * 2 / 5; // 0,4 s
    private static final int MAX_SAMPLES = Audio.VOICECHAT_RATE * 15;
    private static final long SILENCE_MILLIS = 800;

    private static final Map<UUID, Recording> RECORDINGS = new ConcurrentHashMap<>();
    private static volatile VoicechatServerApi api;

    private static final class Recording {
        OpusDecoder decoder;
        final List<short[]> frames = new ArrayList<>();
        int samples;
        long lastPacket;

        synchronized short[] drain() {
            short[] all = new short[samples];
            int pos = 0;
            for (short[] f : frames) {
                System.arraycopy(f, 0, all, pos, f.length);
                pos += f.length;
            }
            frames.clear();
            samples = 0;
            if (decoder != null) decoder.resetState();
            return all;
        }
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
        if (!ConversationManager.isTalking(player)) return;

        byte[] opus = event.getPacket().getOpusEncodedData();
        Recording recording = RECORDINGS.computeIfAbsent(player, id -> new Recording());
        synchronized (recording) {
            if (opus.length == 0) { // o cliente soltou o botão de falar
                if (recording.samples > 0) recording.lastPacket = 0;
                return;
            }
            if (recording.samples >= MAX_SAMPLES) return;
            if (recording.decoder == null) recording.decoder = event.getVoicechat().createDecoder();
            short[] frame = recording.decoder.decode(opus);
            recording.frames.add(frame);
            recording.samples += frame.length;
            recording.lastPacket = System.currentTimeMillis();
        }
    }

    /** Chamado a cada tick: entrega as frases que terminaram. */
    public static void flushFinished(MinecraftServer server) {
        long now = System.currentTimeMillis();
        RECORDINGS.forEach((id, recording) -> {
            short[] pcm;
            synchronized (recording) {
                boolean done = recording.samples >= MAX_SAMPLES || now - recording.lastPacket > SILENCE_MILLIS;
                if (recording.samples == 0 || !done) return;
                pcm = recording.drain();
            }
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || pcm.length < MIN_SAMPLES) return;
            short[] small = Audio.resample(pcm, Audio.VOICECHAT_RATE, 16000);
            ConversationManager.onVoice(player, Audio.toWav(small, 16000));
        });
    }

    public static void reset(UUID player) {
        Recording recording = RECORDINGS.remove(player);
        if (recording == null) return;
        synchronized (recording) {
            if (recording.decoder != null) recording.decoder.close();
            recording.decoder = null;
        }
    }

    public static void play(Villager villager, Audio.Pcm pcm) {
        VoicechatServerApi server = api;
        if (server == null || !villager.isAlive()) return;
        EntityAudioChannel channel = server.createEntityAudioChannel(UUID.randomUUID(), server.fromEntity(villager));
        if (channel == null) return;
        channel.setCategory(CATEGORY);
        channel.setDistance(24);
        short[] audio = Audio.resample(pcm.samples(), pcm.rate(), Audio.VOICECHAT_RATE);
        server.createAudioPlayer(channel, server.createEncoder(), audio).startPlaying();
    }
}
