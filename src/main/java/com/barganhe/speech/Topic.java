package com.barganhe.speech;

/** Assunto da fala do jogador, para escolher uma resposta pronta que combine. */
public enum Topic {
    NENHUM, CUMPRIMENTO, COMO_VAI, QUEM_E, ESTOQUE, PRECO, AGRADECIMENTO, PEDIDO_DESCONTO, ELOGIO,
    COMPRA_GRANDE, HISTORIA, RECLAMACAO, REPETIDO, NAO_ENTENDI,
    // papo que não mexe no preço; cada um tem uma Lines.Situation de mesmo nome
    DESCULPA, PORQUE_BRAVO, PAQUERA, ORIENTACAO, CASADO, IDADE, NARIZ, BRACOS, ROBO, PIADA, ESMERALDA, MEDO,
    GOLEM, FUTEBOL, POLITICA, COMIDA, SONHO, MORADIA, CLIMA, DIA, TRABALHO, NOVIDADE, LUGAR, AMIZADE, PERGUNTA;

    public boolean isChat() {
        return ordinal() >= DESCULPA.ordinal();
    }

    public static Topic parse(String text) {
        for (Topic topic : values()) {
            if (topic.name().equalsIgnoreCase(text == null ? "" : text.trim())) return topic;
        }
        return NENHUM;
    }
}
