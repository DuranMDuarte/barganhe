package com.barganhe.haggle;

/** Como o villager reagiu à fala. A IA só escolhe a reação; o número quem calcula é o mod. */
public enum Mood {
    CONVENCIDO(-1.0), AGRADADO(-0.5), NEUTRO(0), IRRITADO(0.5), OFENDIDO(1.0),
    /** Ameaça: desconto grande por medo. */
    AMEACADO(0),
    /** Assalto anunciado: desconto grande e entrega de itens. */
    ASSALTO(0);

    final double weight;

    Mood(double weight) { this.weight = weight; }

    public static Mood parse(String text) {
        for (Mood mood : values()) {
            if (mood.name().equalsIgnoreCase(text == null ? "" : text.trim())) return mood;
        }
        return NEUTRO;
    }
}
