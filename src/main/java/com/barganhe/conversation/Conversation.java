package com.barganhe.conversation;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.world.entity.npc.Villager;

final class Conversation {
    final Villager villager;
    final Deque<String> history = new ArrayDeque<>();
    // volatile: lidos também pelo thread do chat de voz
    volatile boolean thinking;
    volatile long deafUntil;
    long lastActivity = System.currentTimeMillis();
    /** Muda a cada fala de um dos dois; uma abertura atrasada é descartada. */
    int turn;
    boolean playerSpoke;
    /** Quando o villager puxa assunto se o jogador seguir calado (0 = não vai puxar). */
    long promptAt;
    /** Aberta pela tela de trocas: fecha junto com ela. */
    boolean fromTrade;

    Conversation(Villager villager) {
        this.villager = villager;
    }

    void remember(String line) {
        history.addLast(line);
        while (history.size() > 8) history.removeFirst();
    }
}
