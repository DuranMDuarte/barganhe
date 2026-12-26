package com.barganhe.honor;

/** Regras de honra, sem dependência do Minecraft. */
public final class Honor {
    public static final int MIN = -100;
    public static final int MAX = 100;

    public enum Tier {
        OUTLAW("Fora da lei", 0.5, 1.5),
        DISHONORED("Desonrado", 0.7, 1.25),
        NEUTRAL("Neutro", 1.0, 1.0),
        RESPECTED("Respeitado", 1.0, 0.75),
        HERO("Herói", 1.0, 0.5);

        public final String label;
        /** Multiplicador dos humores que dão desconto (CONVENCIDO/AGRADADO). */
        public final double discountMultiplier;
        /** Multiplicador dos humores que aumentam o preço (IRRITADO/OFENDIDO). */
        public final double offenseMultiplier;

        Tier(String label, double discountMultiplier, double offenseMultiplier) {
            this.label = label;
            this.discountMultiplier = discountMultiplier;
            this.offenseMultiplier = offenseMultiplier;
        }
    }

    public static int clamp(int value) {
        return Math.max(MIN, Math.min(MAX, value));
    }

    public static Tier tier(int honor) {
        if (honor <= -60) return Tier.OUTLAW;
        if (honor <= -20) return Tier.DISHONORED;
        if (honor < 20) return Tier.NEUTRAL;
        if (honor < 60) return Tier.RESPECTED;
        return Tier.HERO;
    }

    public static double discountMultiplier(int honor) {
        return tier(honor).discountMultiplier;
    }

    public static double offenseMultiplier(int honor) {
        return tier(honor).offenseMultiplier;
    }

    public static boolean canGetCredit(int honor, int minimum) {
        return honor >= clamp(minimum);
    }

    /** Honra baixa o bastante para os villagers fugirem e alertarem os golems. */
    public static boolean isHostile(int honor, int threshold) {
        return honor <= clamp(threshold);
    }

    /** Honra baixa (Desonrado ou Fora da lei): villagers tratam o jogador com grosseria e xingamentos. */
    public static boolean isLow(int honor) {
        Tier t = tier(honor);
        return t == Tier.OUTLAW || t == Tier.DISHONORED;
    }

    /** Instrução de comportamento para o villager na conversa. */
    public static String prompt(int honor, boolean creditEligible) {
        Tier t = tier(honor);
        String tone = switch (t) {
            case OUTLAW -> "Trate o jogador com desprezo e grosseria; desconfie de tudo, quase nunca aceite desconto e não ofereça fiado.";
            case DISHONORED -> "Seja seco e desconfiado; dificilmente aceite desconto e não ofereça fiado.";
            case NEUTRAL -> "Trate o jogador de forma neutra, como um cliente comum.";
            case RESPECTED -> "Seja simpático e prestativo; trate o jogador com respeito.";
            case HERO -> "Seja muito amigável, elogie o jogador como pessoa de confiança e seja generoso no tom.";
        };
        String credit = creditEligible
                ? " Você confia nele e pode oferecer fiado (ele usa /barganhe fiado para pegar e /barganhe pagar para quitar)."
                : " Você não oferece fiado.";
        return tone + credit + " Honra do jogador: " + honor + " de " + MIN + " a " + MAX + " (" + t.label + ").";
    }

    private Honor() {}
}
