package com.barganhe.haggle;

/** O que o jogador quer além de mexer no preço. */
public enum Request {
    NENHUM, FIADO, PAGAR, TCHAU,
    /** Resposta à pergunta se quer comprar. */
    QUER, NAO_QUER;

    public static Request parse(String text) {
        for (Request request : values()) {
            if (request.name().equalsIgnoreCase(text == null ? "" : text.trim())) return request;
        }
        return NENHUM;
    }
}
