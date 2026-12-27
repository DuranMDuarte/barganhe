package com.barganhe.haggle;

import com.barganhe.region.RegionalDialect;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/** Xingamentos leves usados quando o jogador ofende o villager ou tem honra baixa. */
public final class Insults {
    private static final List<String> GENERIC = List.of(
            "Seu boca-aberta!", "Seu folgado!", "Seu sem-vergonha!", "Some daqui, seu pé-rapado!",
            "Você é um baita de um cafajeste!", "Seu pilantra!", "Não enche, seu trouxa!");

    private static final List<String> MARKERS = List.of(
            "idiota", "imbecil", "burro", "burra", "otario", "otaria", "bosta", "merda", "droga",
            "porcaria", "folgado", "folgada", "sem-vergonha", "cafajeste", "moleque", "moleca",
            "abestado", "abestada", "tanso", "tansa", "boco", "babaca", "palhaco", "pilantra",
            "safado", "safada", "canalha", "vagabundo", "vagabunda", "preguicoso", "preguicosa",
            "lesado", "lesada", "panaca", "trouxa", "mane", "boboca", "anta", "jumento",
            "boca-aberta", "pe-rapado", "encher o saco", "lixo", "verme", "coruja");

    /** Garante pelo menos um xingamento na fala, sem duplicar se a IA já xingou. */
    public static String ensure(String speech, RegionalDialect.Region region) {
        String clean = speech == null ? "" : speech.trim();
        if (containsInsult(clean)) return clean;
        String insult = pick(region);
        return clean.isEmpty() ? insult : clean + " " + insult;
    }

    private static final List<String> CURSES = List.of(
            "Vai se foder!", "Vai tomar no cu!", "Filho da puta!", "Vai à merda!", "Seu arrombado!",
            "Seu desgraçado, vai se foder!", "Some daqui, porra!", "Vai pra puta que pariu!");
    private static final Pattern CURSED = Pattern.compile("\\b(foder|cu|puta|merda|porra|arrombado|caralho)\\b");

    /** Garante um palavrão na fala. */
    public static String curse(String speech) {
        String clean = speech == null ? "" : speech.trim();
        if (CURSED.matcher(clean.toLowerCase(Locale.ROOT)).find()) return clean;
        String curse = CURSES.get(ThreadLocalRandom.current().nextInt(CURSES.size()));
        return clean.isEmpty() ? curse : clean + " " + curse;
    }

    static boolean containsInsult(String speech) {
        if (speech == null || speech.isBlank()) return false;
        String normalized = Normalizer.normalize(speech.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        for (String marker : MARKERS) {
            if (Pattern.compile("\\b" + Pattern.quote(marker) + "\\b").matcher(normalized).find()) return true;
        }
        return false;
    }

    static String pick(RegionalDialect.Region region) {
        List<String> pool = new ArrayList<>(GENERIC);
        if (region != null) {
            switch (region) {
                case JUNGLE -> { pool.add("Arrecho, seu abestado!"); pool.add("Égua, seu moleque folgado!"); }
                case DESERT -> { pool.add("Oxente, seu abestado!"); pool.add("Arriégua, seu sem-vergonha!"); }
                case SAVANNA -> { pool.add("Seu bocó de fivela!"); pool.add("Vai pastar, seu trouxa!"); }
                case PLAINS -> { pool.add("Mermão, você é muito folgado!"); pool.add("Mano, não enche o saco!"); }
                case TAIGA, GAUCHO -> { pool.add("Bah, tchê, tu é um baita de um tanso!"); pool.add("Capaz, seu piá folgado!"); }
                default -> { }
            }
        }
        return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }

    private Insults() {}
}
