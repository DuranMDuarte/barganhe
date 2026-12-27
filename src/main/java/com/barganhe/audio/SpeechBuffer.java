package com.barganhe.audio;

import java.util.ArrayList;
import java.util.List;

/**
 * Junta os quadros do microfone em uma frase, ignorando silêncio e ruído baixo.
 * A frase termina quando para de haver VOZ, mesmo que o microfone continue mandando pacotes.
 */
public final class SpeechBuffer {
    private static final int RATE = Audio.VOICECHAT_RATE;
    private static final int PRE_ROLL = RATE / 5; // 0,2 s antes da voz, para não cortar o começo
    private static final int MIN_VOICED = RATE * 3 / 10; // 0,3 s de voz de verdade
    private static final int MAX_SAMPLES = RATE * 15;
    private static final long SILENCE_MILLIS = 1200;

    private final List<short[]> frames = new ArrayList<>();
    private int samples;
    private int voiced;
    private long lastVoice;

    public void add(short[] frame, int threshold, long now) {
        if (samples >= MAX_SAMPLES) return;
        boolean voice = loudness(frame) >= threshold;
        frames.add(frame);
        samples += frame.length;
        if (voice) {
            voiced += frame.length;
            lastVoice = now;
        } else if (voiced == 0) {
            while (samples > PRE_ROLL && !frames.isEmpty()) samples -= frames.remove(0).length;
        }
    }

    /** O jogador soltou o botão de falar. */
    public void release() {
        lastVoice = 0;
    }

    /** Há uma frase sendo dita. */
    public boolean hasVoice() {
        return voiced > 0;
    }

    /** Devolve a frase terminada, ou null se ainda não há uma. */
    public short[] poll(long now) {
        if (voiced == 0 || samples < MAX_SAMPLES && now - lastVoice <= SILENCE_MILLIS) return null;
        short[] all = null;
        if (voiced >= MIN_VOICED) {
            all = new short[samples];
            int pos = 0;
            for (short[] f : frames) {
                System.arraycopy(f, 0, all, pos, f.length);
                pos += f.length;
            }
        }
        clear();
        return all;
    }

    public void clear() {
        frames.clear();
        samples = 0;
        voiced = 0;
    }

    static double loudness(short[] frame) {
        double sum = 0;
        for (short s : frame) sum += (double) s * s;
        return Math.sqrt(sum / Math.max(1, frame.length));
    }
}
