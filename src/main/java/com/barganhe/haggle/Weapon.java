package com.barganhe.haggle;

/** Quão assustador é o que o jogador segura. */
public enum Weapon {
    NENHUMA("nenhuma arma"),
    FRACA("uma arma fraca, de madeira ou ouro"),
    NORMAL("uma arma comum"),
    FORTE("uma arma muito poderosa");

    public final String description;

    Weapon(String description) { this.description = description; }
}
