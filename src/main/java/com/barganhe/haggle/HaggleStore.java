package com.barganhe.haggle;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.npc.Villager;

/** Guarda o acordo no próprio villager, para sobreviver ao salvar e carregar o mundo. */
public final class HaggleStore {
    private static final String ROOT = "barganhe";

    public static HaggleRules.Deal load(Villager villager, UUID player) {
        CompoundTag root = villager.getPersistentData().getCompound(ROOT);
        if (!root.contains(player.toString())) return HaggleRules.Deal.NONE;
        CompoundTag tag = root.getCompound(player.toString());
        return new HaggleRules.Deal(tag.getInt("percent"), tag.getInt("rounds"), tag.getLong("day"));
    }

    public static void save(Villager villager, UUID player, HaggleRules.Deal deal) {
        CompoundTag root = villager.getPersistentData().getCompound(ROOT);
        CompoundTag tag = new CompoundTag();
        tag.putInt("percent", deal.percent());
        tag.putInt("rounds", deal.roundsUsed());
        tag.putLong("day", deal.day());
        root.put(player.toString(), tag);
        villager.getPersistentData().put(ROOT, root);
    }

    public static long today(Villager villager) {
        return villager.level().getDayTime() / 24000L;
    }

    private HaggleStore() {}
}
