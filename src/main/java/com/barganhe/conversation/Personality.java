package com.barganhe.conversation;

import java.util.UUID;

/** Personalidade e voz fixas por villager, derivadas do UUID. */
final class Personality {
    private static final String[] TRAITS = {
            "pão-duro e desconfiado", "simpático e falante", "orgulhoso do próprio trabalho",
            "rabugento, mas justo", "sonhador e distraído", "esperto e brincalhão"};
    private static final String[] VOICES = {"Puck", "Charon", "Kore", "Fenrir", "Orus", "Aoede", "Enceladus", "Algieba"};

    static String trait(UUID id) {
        return TRAITS[Math.floorMod(id.hashCode(), TRAITS.length)];
    }

    static String voice(UUID id) {
        return VOICES[Math.floorMod(id.hashCode() >> 8, VOICES.length)];
    }
}
