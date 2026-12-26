package com.barganhe.honor;

import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;

/** Guarda o fiado (o que é devido e o prazo) no próprio villager, por jogador. */
public final class CreditStore {
    private static final String ROOT = "barganhe_fiado";

    /** dueDay = último dia do jogo para pagar; penalized = o atraso já custou honra. */
    public record Debt(ItemStack first, ItemStack second, long dueDay, boolean penalized) {
        public boolean overdue(long today) {
            return today > dueDay;
        }
    }

    public static boolean hasDebt(Villager villager, UUID player) {
        return load(villager, player) != null;
    }

    /** @return null se não há dívida. */
    public static Debt load(Villager villager, UUID player) {
        CompoundTag root = villager.getPersistentData().getCompound(ROOT);
        if (!root.contains(player.toString())) return null;
        CompoundTag tag = root.getCompound(player.toString());
        ItemStack first = stack(tag.getString("item"), tag.getInt("count"));
        if (first.isEmpty()) return null;
        // Dívidas da 0.7.0 não tinham prazo.
        long due = tag.contains("due") ? tag.getLong("due") : Long.MAX_VALUE;
        return new Debt(first, stack(tag.getString("item2"), tag.getInt("count2")), due, tag.getBoolean("penalized"));
    }

    public static void save(Villager villager, UUID player, Debt debt) {
        CompoundTag root = villager.getPersistentData().getCompound(ROOT);
        CompoundTag tag = new CompoundTag();
        tag.putString("item", BuiltInRegistries.ITEM.getKey(debt.first().getItem()).toString());
        tag.putInt("count", debt.first().getCount());
        if (!debt.second().isEmpty()) {
            tag.putString("item2", BuiltInRegistries.ITEM.getKey(debt.second().getItem()).toString());
            tag.putInt("count2", debt.second().getCount());
        }
        tag.putLong("due", debt.dueDay());
        tag.putBoolean("penalized", debt.penalized());
        root.put(player.toString(), tag);
        villager.getPersistentData().put(ROOT, root);
    }

    public static void clear(Villager villager, UUID player) {
        CompoundTag root = villager.getPersistentData().getCompound(ROOT);
        root.remove(player.toString());
        villager.getPersistentData().put(ROOT, root);
    }

    private static ItemStack stack(String id, int count) {
        ResourceLocation location = id.isEmpty() || count <= 0 ? null : ResourceLocation.tryParse(id);
        if (location == null) return ItemStack.EMPTY;
        return new ItemStack(BuiltInRegistries.ITEM.get(location), count);
    }

    private CreditStore() {}
}
