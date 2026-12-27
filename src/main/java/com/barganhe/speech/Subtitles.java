package com.barganhe.speech;

import java.util.ArrayList;
import java.util.List;

/** A barra de ação tem uma linha só: a fala é dividida em pedaços que acompanham a voz. */
public final class Subtitles {
    public static List<String> chunks(String speech, int max) {
        List<String> chunks = new ArrayList<>();
        StringBuilder chunk = new StringBuilder();
        for (String word : speech.trim().split("\\s+")) {
            if (!chunk.isEmpty() && chunk.length() + 1 + word.length() > max) {
                chunks.add(chunk.toString());
                chunk.setLength(0);
            }
            if (!chunk.isEmpty()) chunk.append(' ');
            chunk.append(word);
        }
        chunks.add(chunk.toString());
        return chunks;
    }

    /** Pedaço que corresponde ao momento da fala, proporcional ao número de letras. */
    public static String at(List<String> chunks, long elapsed, long duration) {
        int total = chunks.stream().mapToInt(String::length).sum();
        long end = 0;
        for (String chunk : chunks) {
            end += chunk.length();
            if (elapsed * total < end * duration) return chunk;
        }
        return chunks.get(chunks.size() - 1);
    }

    private Subtitles() {}
}
