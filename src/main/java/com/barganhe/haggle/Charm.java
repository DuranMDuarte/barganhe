package com.barganhe.haggle;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Chamar o villager de amigo, patrão etc. aumenta a chance de desconto. Sem dependência do Minecraft. */
public final class Charm {
    private static final Pattern FRIENDLY = Pattern.compile("\\b(amig[oa]|amigao|amigona|patrao|patroa|patraozinho|chefe|chefia"
            + "|chefinho|campeao|campea|parceir[oa]|parca|mestre|companheiro|querid[oa]|meu bom|minha boa|meu consagrado)\\b");

    public static boolean friendly(String speech) {
        return FRIENDLY.matcher(normalize(speech)).find();
    }

    /**
     * @param askedDiscount o jogador pediu desconto
     * @param roll          sorteio de 0 a 99
     */
    public static Mood apply(Mood mood, String speech, boolean askedDiscount, int roll) {
        if (!friendly(speech)) return mood;
        if (mood == Mood.NEUTRO && (askedDiscount || roll < 50)) return Mood.AGRADADO;
        if (mood == Mood.AGRADADO && roll < 50) return Mood.CONVENCIDO;
        return mood;
    }

    /** Minúsculas, sem acentos nem pontuação. */
    public static String normalize(String speech) {
        return Normalizer.normalize(speech == null ? "" : speech.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[^a-z0-9]+", " ").trim();
    }

    private Charm() {}
}
