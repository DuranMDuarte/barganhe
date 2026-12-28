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
    /** Falas desde o último xingamento; começa liberado. */
    int sinceSwear = 2;
    /** Já pediu para repetir depois de um ruído. */
    boolean missed;
    /** Quando termina o "hmmm" que está tocando. */
    long humUntil;

    Conversation(Villager villager) {
        this.villager = villager;
    }

    /** Honra baixa xinga no máximo uma em cada três falas. @param roll sorteio de 0 a 99 */
    boolean maySwear(int roll) {
        if (sinceSwear >= 2 && roll < 60) {
            sinceSwear = 0;
            return true;
        }
        sinceSwear++;
        return false;
    }

    void remember(String line) {
        history.addLast(line);
        while (history.size() > 8) history.removeFirst();
    }
}
