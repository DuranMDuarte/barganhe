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

    private HonorStore() {}
}
