package com.barganhe.haggle;

import com.barganhe.honor.Honor;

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
        return apply(stored, mood, today, 0);
    }

    /** @param honor honra do jogador; honra baixa reduz descontos e agrava ofensas. */
    public Deal apply(Deal stored, Mood mood, long today, int honor) {
        return apply(stored, mood, today, honor, 1.0, 1.0);
    }

    /**
     * @param honor honra do jogador; honra baixa reduz descontos e agrava ofensas.
     * @param discountScale multiplicador regional dos descontos (ex.: 0.75 na Vila da Taiga).
     * @param offenseScale multiplicador regional das ofensas (ex.: 1.25 na Vila da Taiga).
     */
    public Deal apply(Deal stored, Mood mood, long today, int honor,
                      double discountScale, double offenseScale) {
        Deal deal = current(stored, today);
        // Medo não gasta rodadas e vale mesmo com o preço já fechado.
        if (mood == Mood.AMEACADO || mood == Mood.ASSALTO) {
            return new Deal(Math.min(deal.percent(), -threatDiscount), deal.roundsUsed(), today);
        }
        if (deal.roundsUsed() >= roundsPerDay) return deal;
        double weight = mood.weight;
        if (weight < 0) {
            weight *= Honor.discountMultiplier(honor) * discountScale;
        } else if (weight > 0) {
            weight *= Honor.offenseMultiplier(honor) * offenseScale;
        }
        int percent = deal.percent() + (int) Math.round(weight * step);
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
