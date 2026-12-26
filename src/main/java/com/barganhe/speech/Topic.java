package com.barganhe.speech;

/** Assunto da fala do jogador, para escolher uma resposta pronta que combine. */
public enum Topic {
    NENHUM, CUMPRIMENTO, COMO_VAI, QUEM_E, ESTOQUE, PRECO, AGRADECIMENTO, PEDIDO_DESCONTO, ELOGIO,
    COMPRA_GRANDE, HISTORIA, RECLAMACAO, REPETIDO, NAO_ENTENDI;

    public static Topic parse(String text) {
        for (Topic topic : values()) {
            if (topic.name().equalsIgnoreCase(text == null ? "" : text.trim())) return topic;
        }
        return NENHUM;
    }
}
