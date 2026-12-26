package com.barganhe.conversation;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.world.entity.npc.Villager;

final class Conversation {
    final Villager villager;
    final Deque<String> history = new ArrayDeque<>();
    boolean thinking;
    long lastActivity = System.currentTimeMillis();

    Conversation(Villager villager) {
        this.villager = villager;
    }

    void remember(String line) {
        history.addLast(line);
        while (history.size() > 8) history.removeFirst();
    }
}
