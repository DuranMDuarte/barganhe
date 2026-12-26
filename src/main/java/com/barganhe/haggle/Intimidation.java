package com.barganhe.haggle;

/** O que acontece numa ameaça ou assalto. Sem dependência do Minecraft. */
public record Intimidation(boolean discount, Loot loot, boolean callsGolem) {

    public enum Loot { NADA, METADE, TUDO }

    /** @param fleeRoll resultado do sorteio de fuga, usado só em ameaça com arma comum. */
    public static Intimidation of(Mood mood, Weapon weapon, boolean fleeRoll) {
        if (mood != Mood.AMEACADO && mood != Mood.ASSALTO) return new Intimidation(false, Loot.NADA, false);
        boolean scared = weapon == Weapon.NORMAL || weapon == Weapon.FORTE;
        if (mood == Mood.ASSALTO) { // todo assalto termina chamando o golem
            Loot loot = weapon == Weapon.FORTE ? Loot.TUDO : weapon == Weapon.NORMAL ? Loot.METADE : Loot.NADA;
            return new Intimidation(scared, loot, true);
        }
        boolean golem = weapon == Weapon.FRACA || weapon == Weapon.NORMAL && fleeRoll;
        return new Intimidation(scared, Loot.NADA, golem);
    }

    /** Instruções para a fala combinar com o que o jogo vai fazer. */
    public static String script(Weapon weapon, boolean fleeRoll) {
        return "O jogador está segurando " + weapon.description + "."
                + "\nSe ele ameaçar (AMEACADO): " + describe(of(Mood.AMEACADO, weapon, fleeRoll))
                + "\nSe ele anunciar assalto (ASSALTO): " + describe(of(Mood.ASSALTO, weapon, fleeRoll));
    }

    private static String describe(Intimidation i) {
        String text = !i.discount() ? "você NÃO se intimida e recusa qualquer desconto"
                : i.loot() == Loot.TUDO ? "apavorado, você entrega tudo"
                : i.loot() == Loot.METADE ? "com medo, você entrega parte das coisas"
                : "com medo, você baixa o preço";
        return text + (i.callsGolem() ? " e sai correndo gritando pelo golem de ferro." : ".");
    }
}
