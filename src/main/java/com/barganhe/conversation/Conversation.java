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

    Conversation(Villager villager) {
        this.villager = villager;
    }

    void remember(String line) {
        history.addLast(line);
        while (history.size() > 8) history.removeFirst();
    }
}
