package com.barganhe.honor;

import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Guarda o fiado (item e quantidade devidos) no próprio villager, por jogador. */
public final class CreditStore {
    private static final String ROOT = "barganhe_fiado";

    public static boolean hasDebt(Villager villager, UUID player) {
        return !load(villager, player).isEmpty();
    }

    public static ItemStack load(Villager villager, UUID player) {
        CompoundTag root = villager.getPersistentData().getCompound(ROOT);
        if (!root.contains(player.toString())) return ItemStack.EMPTY;
        CompoundTag tag = root.getCompound(player.toString());
        String id = tag.getString("item");
        int count = tag.getInt("count");
        if (id.isEmpty() || count <= 0) return ItemStack.EMPTY;
        try {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
            if (item == Items.AIR) return ItemStack.EMPTY;
            return new ItemStack(item, count);
        } catch (Exception e) {
            return ItemStack.EMPTY;
        }
    }

    public static void save(Villager villager, UUID player, ItemStack cost) {
        if (cost.isEmpty()) {
            clear(villager, player);
            return;
        }
        CompoundTag root = villager.getPersistentData().getCompound(ROOT);
        CompoundTag tag = new CompoundTag();
        tag.putString("item", BuiltInRegistries.ITEM.getKey(cost.getItem()).toString());
        tag.putInt("count", cost.getCount());
        root.put(player.toString(), tag);
        villager.getPersistentData().put(ROOT, root);
    }

    public static void clear(Villager villager, UUID player) {
        CompoundTag root = villager.getPersistentData().getCompound(ROOT);
        root.remove(player.toString());
        villager.getPersistentData().put(ROOT, root);
    }

    private CreditStore() {}
}
