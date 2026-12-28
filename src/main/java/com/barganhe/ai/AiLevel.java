package com.barganhe.ai;

import java.util.Locale;

/** Quanto das falas vem da IA nos modos com Gemini. */
public enum AiLevel {
    /** "auto" e "ia": falas prontas sempre que der. */
    ECONOMICA,
    /** "ia_mais": só o "oi", a despedida e o "hmmm" são gravados. */
    MAIS,
    /** "ia_total": nenhuma fala pronta; o que o jogo decide também é dito pela IA. */
    TOTAL;

    public static AiLevel of(String mode) {
        return switch (mode.trim().toLowerCase(Locale.ROOT)) {
            case "ia_mais" -> MAIS;
            case "ia_total" -> TOTAL;
            default -> ECONOMICA;
        };
    }

    /** "ia", "ia_mais" e "ia_total" nunca caem no offline por falta de chave. */
    public static boolean offline(String mode, boolean hasKey) {
        String m = mode.trim().toLowerCase(Locale.ROOT);
        return m.equals("offline") || !hasKey && !m.equals("ia") && of(m) == ECONOMICA;
    }
}
