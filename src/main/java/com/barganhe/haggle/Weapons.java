package com.barganhe.haggle;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;

/** Classifica o item da mão. Só espadas, machados, tridente, maça, arco e besta contam. */
public final class Weapons {
    public static Weapon classify(ItemStack stack) {
        if (stack.getItem() instanceof TridentItem || stack.getItem() instanceof MaceItem) return Weapon.FORTE;
        if (stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem) return Weapon.NORMAL;
        if (!stack.is(ItemTags.SWORDS) && !stack.is(ItemTags.AXES)) return Weapon.NENHUMA;
        if (stack.getItem() instanceof TieredItem tiered) {
            // madeira e ouro = 0; pedra = 1; ferro = 2; diamante = 3; netherite = 4 (vale para mods também)
            float bonus = tiered.getTier().getAttackDamageBonus();
            if (bonus < 1) return Weapon.FRACA;
            if (bonus >= 3) return Weapon.FORTE;
        }
        return Weapon.NORMAL;
    }

    private Weapons() {}
}
