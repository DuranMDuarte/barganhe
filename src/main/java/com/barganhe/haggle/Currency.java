package com.barganhe.haggle;

/** Quanto vale um preço em esmeraldas nas outras moedas (mesmas taxas que o jogo usa ao comprar metais). */
public record Currency(Coin coin, int count, int second) {
    public enum Coin { PEPITA_OURO, BARRA_FERRO, BARRA_OURO }

    /** @return null quando o preço não cabe em duas pilhas. */
    public static Currency of(int emeralds) {
        if (emeralds <= 0) return null;
        if (emeralds <= 2) return split(Coin.PEPITA_OURO, emeralds * 27);
        if (emeralds <= 16) return split(Coin.BARRA_FERRO, emeralds * 4);
        if (emeralds <= 21) return split(Coin.BARRA_OURO, emeralds * 3);
        return null;
    }

    private static Currency split(Coin coin, int total) {
        return new Currency(coin, Math.min(64, total), Math.max(0, total - 64));
    }
}
