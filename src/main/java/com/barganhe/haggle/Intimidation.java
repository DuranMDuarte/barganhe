package com.barganhe.haggle;

/** O que acontece numa ameaça ou assalto. Sem dependência do Minecraft. */
public record Intimidation(boolean discount, Loot loot, boolean callsGolem) {

    public enum Loot { NADA, METADE, TUDO }

    /**
     * @param fleeRoll  resultado do sorteio de fuga para o golem (arma comum)
     * @param yieldRoll resultado do sorteio de ceder à ameaça (arma fraca ou sem arma)
     */
    public static Intimidation of(Mood mood, Weapon weapon, boolean fleeRoll, boolean yieldRoll) {
        if (mood != Mood.AMEACADO && mood != Mood.ASSALTO) return new Intimidation(false, Loot.NADA, false);
        if (mood == Mood.ASSALTO) { // todo assalto termina chamando o golem
            boolean scared = weapon == Weapon.NORMAL || weapon == Weapon.FORTE;
            Loot loot = weapon == Weapon.FORTE ? Loot.TUDO : weapon == Weapon.NORMAL ? Loot.METADE : Loot.NADA;
            return new Intimidation(scared, loot, true);
        }
        boolean yielded = switch (weapon) {
            case NORMAL, FORTE -> true;
            case FRACA, NENHUMA -> yieldRoll;
        };
        boolean golem = weapon == Weapon.FRACA && !yielded || weapon == Weapon.NORMAL && fleeRoll;
        return new Intimidation(yielded, Loot.NADA, golem);
    }

    /** Compatibilidade: sem sorteio de rendição (arma fraca nunca cede). */
    public static Intimidation of(Mood mood, Weapon weapon, boolean fleeRoll) {
        return of(mood, weapon, fleeRoll, false);
    }

    /** Instruções para a fala combinar com o que o jogo vai fazer. */
    public static String script(Weapon weapon, boolean fleeRoll, boolean yieldRoll) {
        return "O jogador está segurando " + weapon.description + "."
                + "\nSe ele ameaçar (AMEACADO): " + describe(of(Mood.AMEACADO, weapon, fleeRoll, yieldRoll))
                + "\nSe ele anunciar assalto (ASSALTO): " + describe(of(Mood.ASSALTO, weapon, fleeRoll, yieldRoll));
    }

    public static String script(Weapon weapon, boolean fleeRoll) {
        return script(weapon, fleeRoll, false);
    }

    private static String describe(Intimidation i) {
        String text = !i.discount() ? "você NÃO se intimida e recusa qualquer desconto"
                : i.loot() == Loot.TUDO ? "apavorado, você entrega tudo"
                : i.loot() == Loot.METADE ? "com medo, você entrega parte das coisas"
                : "com medo, você cede à ameaça e baixa o preço";
        return text + (i.callsGolem() ? " e sai correndo gritando pelo golem de ferro." : ".");
    }
}
