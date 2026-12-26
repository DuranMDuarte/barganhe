package com.barganhe.audio;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/** Conversões entre o áudio do Simple Voice Chat (48 kHz) e o do Gemini. PCM 16 bits mono. */
public final class Audio {
    public static final int VOICECHAT_RATE = 48000;

    public static short[] resample(short[] in, int from, int to) {
        if (from == to) return in;
        short[] out = new short[(int) ((long) in.length * to / from)];
        double ratio = (double) from / to;
        for (int i = 0; i < out.length; i++) {
            double start = i * ratio;
            if (ratio > 1) { // reduzindo: média do trecho, para evitar chiado
                int a = (int) start, b = Math.min(in.length, (int) (start + ratio));
                long sum = 0;
                for (int j = a; j < b; j++) sum += in[j];
                out[i] = (short) (sum / Math.max(1, b - a));
            } else {
                int a = (int) start, b = Math.min(in.length - 1, a + 1);
                out[i] = (short) Math.round(in[a] + (in[b] - in[a]) * (start - a));
            }
        }
        return out;
    }

    public static byte[] toWav(short[] pcm, int rate) {
        ByteBuffer buf = ByteBuffer.allocate(44 + pcm.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        buf.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + pcm.length * 2);
        buf.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
        buf.putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * 2).putShort((short) 2).putShort((short) 16);
        buf.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(pcm.length * 2);
        for (short s : pcm) buf.putShort(s);
        return buf.array();
    }

    public record Pcm(short[] samples, int rate) {}

    /** Aceita WAV ou PCM cru (nesse caso usa a taxa informada). */
    public static Pcm decode(byte[] data, int rawRate) {
        ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int rate = rawRate, offset = 0, length = data.length;
        if (data.length > 12 && data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F') {
            int pos = 12;
            length = 0;
            while (pos + 8 <= data.length) {
                String id = new String(data, pos, 4, StandardCharsets.US_ASCII);
                int size = buf.getInt(pos + 4);
                if (id.equals("fmt ")) rate = buf.getInt(pos + 12);
                if (id.equals("data")) {
                    offset = pos + 8;
                    length = size < 0 ? data.length - offset : Math.min(size, data.length - offset);
                    break;
                }
                if (size < 0) break;
                pos += 8 + size + (size & 1);
            }
        }
        short[] samples = new short[length / 2];
        for (int i = 0; i < samples.length; i++) samples[i] = buf.getShort(offset + i * 2);
        return new Pcm(samples, rate);
    }

    private Audio() {}
}
