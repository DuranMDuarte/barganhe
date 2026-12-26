package com.barganhe.haggle;

/**
 * Reação do villager a ameaças e assaltos. Nenhuma das duas dá desconto: ameaça ele encara,
 * assalto ele foge (às vezes depois de entregar tudo). Sem dependência do Minecraft.
 */
public enum Intimidation {
    NENHUMA, PEITA, FOGE, ENTREGA_E_FOGE;

    /**
     * @param roll    sorteio de 0 a 99
     * @param canGive há o que entregar (tem estoque, ainda não foi assaltado e o assalto está ligado)
     */
    public static Intimidation of(Mood mood, Weapon weapon, int roll, boolean canGive) {
        if (mood == Mood.AMEACADO) return PEITA;
        if (mood != Mood.ASSALTO) return NENHUMA;
        return canGive && roll < handOverChance(weapon) ? ENTREGA_E_FOGE : FOGE;
    }

    /** Chance, em %, de entregar tudo antes de fugir. */
    public static int handOverChance(Weapon weapon) {
        return switch (weapon) {
            case NENHUMA -> 0;
            case FRACA -> 25;
            case NORMAL -> 60;
            case FORTE -> 90;
        };
    }

    /** Instruções para a fala combinar com o que o jogo vai fazer. */
    public static String script(Weapon weapon, int roll, boolean canGive) {
        return "O jogador está segurando " + weapon.description + "."
                + "\nSe ele ameaçar (AMEACADO): você NÃO tem medo. Peite o jogador, desafie, e não baixe o preço."
                + "\nSe ele anunciar assalto (ASSALTO): não ofereça desconto nem negocie; "
                + (of(Mood.ASSALTO, weapon, roll, canGive) == ENTREGA_E_FOGE
                        ? "apavorado, entregue tudo o que tem e saia correndo."
                        : "não entregue nada: saia correndo gritando por socorro.");
    }
}
