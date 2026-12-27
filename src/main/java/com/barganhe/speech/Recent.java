package com.barganhe.speech;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/** Sorteia sem repetir o que acabou de sair. */
public final class Recent {
    private static final int MEMORY = 6;
    private final Deque<String> used = new ArrayDeque<>();

    public synchronized String pick(List<String> options, Random random) {
        List<String> fresh = new ArrayList<>(options);
        fresh.removeAll(used);
        String choice = fresh.isEmpty() ? options.get(random.nextInt(options.size()))
                : fresh.get(random.nextInt(fresh.size()));
        used.addLast(choice);
        while (used.size() > Math.min(MEMORY, options.size() - 1)) used.removeFirst();
        return choice;
    }
}
