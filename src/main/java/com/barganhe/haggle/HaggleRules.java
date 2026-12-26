package com.barganhe.haggle;

/** Regras de preço, sem dependência do Minecraft. percent negativo = desconto. */
public record HaggleRules(int maxDiscount, int maxMarkup, int step, int roundsPerDay, int threatDiscount) {

    public record Deal(int percent, int roundsUsed, long day) {
        public static final Deal NONE = new Deal(0, 0, Long.MIN_VALUE);
    }

    /** O acordo vale só no dia do jogo em que foi feito. */
    public Deal current(Deal stored, long today) {
        return stored.day() == today ? stored : new Deal(0, 0, today);
    }

    public Deal apply(Deal stored, Mood mood, long today) {
        Deal deal = current(stored, today);
        // Medo não gasta rodadas e vale mesmo com o preço já fechado.
        if (mood == Mood.AMEACADO || mood == Mood.ASSALTO) {
            return new Deal(Math.min(deal.percent(), -threatDiscount), deal.roundsUsed(), today);
        }
        if (deal.roundsUsed() >= roundsPerDay) return deal;
        int percent = deal.percent() + (int) Math.round(mood.weight * step);
        // Um desconto conseguido por ameaça não encolhe por causa do limite da conversa normal.
        int floor = Math.min(-maxDiscount, deal.percent());
        percent = Math.max(floor, Math.min(maxMarkup, percent));
        return new Deal(percent, deal.roundsUsed() + 1, today);
    }

    public static int priceDiff(int baseCount, int percent) {
        // Desconto arredonda a favor do jogador, senão some nas trocas baratas.
        if (percent < 0) return -((baseCount * -percent + 99) / 100);
        return (int) Math.round(baseCount * percent / 100.0);
    }
}
