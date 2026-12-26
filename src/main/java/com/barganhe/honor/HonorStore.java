package com.barganhe.honor;

import net.minecraft.world.entity.player.Player;

/** Guarda a honra no próprio jogador, para sobreviver ao salvar e carregar o mundo. */
public final class HonorStore {
    private static final String KEY = "barganhe_honra";

    public static int get(Player player) {
        return Honor.clamp(player.getPersistentData().getInt(KEY));
    }

    public static void set(Player player, int value) {
        player.getPersistentData().putInt(KEY, Honor.clamp(value));
    }

    /** Quanto de um ganho ainda cabe hoje; já desconta o que for concedido. */
    public static int takeAllowance(Player player, String category, int amount, int dailyCap, long today) {
        String dayKey = KEY + "_dia_" + category;
        String usedKey = KEY + "_ganho_" + category;
        var data = player.getPersistentData();
        int used = data.getLong(dayKey) == today ? data.getInt(usedKey) : 0;
        int granted = Math.max(0, Math.min(amount, dailyCap - used));
        data.putLong(dayKey, today);
        data.putInt(usedKey, used + granted);
        return granted;
    }

    /** Leva a honra e os limites do dia para o jogador renascido. */
    public static void copy(Player from, Player to) {
        for (String key : from.getPersistentData().getAllKeys()) {
            if (key.startsWith(KEY)) to.getPersistentData().put(key, from.getPersistentData().get(key).copy());
        }
    }

    private HonorStore() {}
}
