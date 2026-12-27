package com.barganhe.region;

import java.util.List;
import java.util.Locale;

/**
 * Variação linguística regional dos villagers, escolhida pelo bioma da vila.
 * A classe é pura (sem dependência do Minecraft) para poder ser testada isoladamente.
 */
public final class RegionalDialect {

    public enum Region {
        JUNGLE("Vila da Selva", List.of(
                "Arrecho", "Égua", "Carapanã", "De bubuia", "De rocha", "Égua mana",
                "Tedoidé", "Marrapaz", "Armaria"), 1.0, 1.0, false),
        DESERT("Vila do Deserto", List.of(
                "Caba de peia", "Oxente", "Barril", "Meu rei", "Mangar", "Arriégua", "Éguas",
                "Esparroso", "Aziado", "Abibolado", "Oxe", "Aperreado", "Visse?",
                "Botar catinga", "Abestado", "Eita preula", "Voti"), 1.0, 1.0, false),
        SAVANNA("Vila da Savana", List.of(
                "Balão", "Pegar o beco", "Rensga", "Bão demais da conta", "Carcá",
                "Bocó de fivela", "Agora quando?", "Alas", "Dar um pião", "Goma"),
                1.0, 1.0, false),
        PLAINS("Vila das Planícies", List.of(
                "Pocar", "Gastura", "Uai", "Trem", "Sô", "Caô", "Mermão", "Já é",
                "Mano", "Rolê", "Padoca", "Parceiro", "Zé", "Tio", "Tá ligado"), 1.0, 1.0, false),
        TAIGA("Vila da Taiga", List.of(
                "Piá", "Baita", "Tchê", "Bah", "Capaz", "Égua", "Tanso"),
                0.75, 1.25, true),
        /** Vila da taiga que acredita que o jogador é conterrâneo. */
        GAUCHO("Vila da Taiga", List.of("Piá", "Baita", "Tchê", "Bah", "Capaz", "Tanso"), 1.0, 1.0, false),
        OTHER("Vila", List.of(), 1.0, 1.0, false);

        public final String label;
        public final List<String> slang;
        /** Multiplicador dos humores que dão desconto; menor = mais difícil conseguir desconto. */
        public final double discountScale;
        /** Multiplicador dos humores que aumentam o preço; maior = ofensas pesam mais. */
        public final double offenseScale;
        /** Vilas fechadas, hostis e desconfiadas com forasteiros. */
        public final boolean hostileToOutsiders;

        Region(String label, List<String> slang, double discountScale, double offenseScale,
               boolean hostileToOutsiders) {
            this.label = label;
            this.slang = slang;
            this.discountScale = discountScale;
            this.offenseScale = offenseScale;
            this.hostileToOutsiders = hostileToOutsiders;
        }

        /** Instrução de fala e comportamento regional para o prompt do villager. */
        public String prompt() {
            if (slang.isEmpty()) return "";
            String expressions = "Use com naturalidade, no máximo uma ou duas por resposta, expressões como: "
                    + String.join(", ", slang) + ". Não explique as expressões.";
            if (!hostileToOutsiders) {
                return "Você é da " + label + " e fala português brasileiro com forte sotaque regional. "
                        + expressions + " Mantenha as respostas curtas e no personagem.";
            }
            return "Você é da " + label + ", uma vila fechada e desconfiada com forasteiros. "
                    + "Independentemente da honra, trate o jogador como forasteiro: seja frio, seco e hostil, "
                    + "desconfie das propostas, dificulte descontos e nunca ofereça fiado. "
                    + "Fale com sotaque do Sul do Brasil. " + expressions
                    + " A hostilidade é por ele ser de fora; nunca use insultos raciais ou étnicos.";
        }
    }

    /** Identifica a região pelo caminho do bioma (ex.: "snowy_taiga", "sunflower_plains"). */
    public static Region forBiome(String biomePath) {
        String path = biomePath == null ? "" : biomePath.toLowerCase(Locale.ROOT);
        if (path.contains("jungle") || path.contains("bamboo")) return Region.JUNGLE;
        if (path.contains("desert") || path.contains("badlands")) return Region.DESERT;
        if (path.contains("savanna")) return Region.SAVANNA;
        if (path.contains("taiga") || path.contains("snowy") || path.contains("frozen")
                || path.contains("ice_spikes") || path.contains("grove")) return Region.TAIGA;
        if (path.contains("plains") || path.contains("meadow") || path.contains("sunflower")) return Region.PLAINS;
        return Region.OTHER;
    }

    private RegionalDialect() {}
}
