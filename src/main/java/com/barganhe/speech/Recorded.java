package com.barganhe.speech;

import com.barganhe.audio.Audio;
import com.barganhe.haggle.Charm;
import com.barganhe.haggle.Insults;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Falas pré-prontas gravadas, um arquivo WAV por trecho com o nome da própria fala. Bordão regional e
 * xingamento são trechos à parte, juntados na hora, para não gravar cada combinação.
 */
public final class Recorded {
    /** Pasta dentro do .jar (src/main/resources). */
    public static final String RESOURCES = "assets/barganhe/falas/";
    private static final int MAX_NAME = 100;
    private static final Map<String, String> FILES = files();

    /** Trecho → nome do arquivo, na ordem de gravação. */
    public static Map<String, String> files() {
        Set<String> texts = new LinkedHashSet<>();
        for (Lines.Situation situation : Lines.Situation.values()) texts.addAll(situation.variants);
        texts.addAll(Lines.professionGreetings());
        texts.addAll(Lines.PREFIXES);
        texts.addAll(Insults.all());
        texts.addAll(Lines.SUFFIXES);
        texts.addAll(Lines.localLines());
        Map<String, String> files = new LinkedHashMap<>();
        Set<String> used = new HashSet<>();
        for (String text : texts) {
            String base = baseName(text), name = base;
            for (int n = 2; !used.add(name.toLowerCase(Locale.ROOT)); n++) name = base + " " + n;
            files.put(text, name + ".wav");
        }
        return files;
    }

    /** Sem pontuação que o Windows ou o .jar não aceitam. */
    private static String baseName(String text) {
        String name = Normalizer.normalize(text, Normalizer.Form.NFC)
                .replaceAll("[^\\p{L}\\p{N} ,'-]+", " ").replaceAll(" +", " ").trim();
        if (name.length() > MAX_NAME) name = name.substring(0, MAX_NAME).trim();
        return name.isEmpty() ? "fala" : name;
    }

    /** O .jar já traz esta gravação? */
    public static boolean bundled(String name) {
        return Recorded.class.getResource("/" + RESOURCES + name) != null;
    }

    /**
     * Falas que contêm algum dos trechos (separados por ";"), sem ligar para acentos, maiúsculas e pontuação.
     */
    public static Map<String, String> matching(String query) {
        Map<String, String> found = new LinkedHashMap<>();
        for (String wanted : query.split(";")) {
            String part = Charm.normalize(wanted);
            if (part.isEmpty()) continue;
            files().forEach((text, name) -> {
                if (Charm.normalize(text).contains(part)) found.put(text, name);
            });
        }
        return found;
    }

    /** Divide a fala nos trechos gravados (bordão, frase, xingamento); vazio se não for pré-pronta. */
    public static List<String> parts(String speech) {
        if (FILES.containsKey(speech)) return List.of(speech);
        for (String prefix : Lines.PREFIXES) {
            if (speech.startsWith(prefix + " ")) {
                List<String> rest = parts(speech.substring(prefix.length() + 1));
                if (!rest.isEmpty()) return join(List.of(prefix), rest);
            }
        }
        for (String tail : tails()) {
            if (speech.endsWith(" " + tail)) {
                List<String> head = parts(speech.substring(0, speech.length() - tail.length() - 1));
                if (!head.isEmpty()) return join(head, List.of(tail));
            }
        }
        return List.of();
    }

    private static List<String> tails() {
        List<String> tails = new ArrayList<>(Lines.SUFFIXES);
        tails.addAll(Insults.all());
        return tails;
    }

    private static List<String> join(List<String> first, List<String> second) {
        List<String> all = new ArrayList<>(first);
        all.addAll(second);
        return all;
    }

    /** @param folder pasta das gravações no computador, que vale mais que o .jar. Null se faltar a frase. */
    public static Audio.Pcm load(String speech, Path folder) {
        List<Audio.Pcm> clips = new ArrayList<>();
        int length = 0, rate = 0;
        List<String> parts = parts(speech);
        for (String part : parts) {
            byte[] data = read(FILES.get(part), folder);
            // Bordão ou xingamento sem gravação não cala a frase.
            if (data == null && parts.size() > 1 && (Lines.PREFIXES.contains(part) || tails().contains(part))) continue;
            if (data == null) return null;
            Audio.Pcm clip;
            try {
                clip = Audio.decode(data, 24000);
            } catch (RuntimeException e) {
                return null; // arquivo estragado
            }
            if (rate == 0) rate = clip.rate();
            short[] samples = Audio.resample(clip.samples(), clip.rate(), rate);
            clips.add(new Audio.Pcm(samples, rate));
            length += samples.length;
        }
        if (length == 0) return null;
        short[] all = new short[length];
        int at = 0;
        for (Audio.Pcm clip : clips) {
            System.arraycopy(clip.samples(), 0, all, at, clip.samples().length);
            at += clip.samples().length;
        }
        return new Audio.Pcm(all, rate);
    }

    private static byte[] read(String name, Path folder) {
        try {
            Path file = folder == null ? null : folder.resolve(name);
            if (file != null && Files.isRegularFile(file)) return Files.readAllBytes(file);
        } catch (IOException | InvalidPathException e) {
            // Tenta o .jar.
        }
        try (InputStream in = Recorded.class.getResourceAsStream("/" + RESOURCES + name)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    private Recorded() {}
}
