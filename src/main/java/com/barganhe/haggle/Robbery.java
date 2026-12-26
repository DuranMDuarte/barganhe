package com.barganhe.haggle;

import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;

/** No assalto o villager joga para o jogador uma unidade de metade ou de todas as trocas em estoque. */
public final class Robbery {
    private static final String DAY = "barganhe_assalto";

    public static boolean robbedToday(Villager villager) {
        return villager.getPersistentData().contains(DAY)
                && villager.getPersistentData().getLong(DAY) == HaggleStore.today(villager);
    }

    /** Devolve quantos itens (pilhas) foram entregues. */
    public static int handOver(Villager villager, Player player, Intimidation.Loot loot) {
        if (loot == Intimidation.Loot.NADA || robbedToday(villager)) return 0;
        int inStock = (int) villager.getOffers().stream().filter(o -> !o.isOutOfStock()).count();
        int limit = loot == Intimidation.Loot.TUDO ? inStock : (inStock + 1) / 2;
        int given = 0;
        for (MerchantOffer offer : villager.getOffers()) {
            if (given >= limit) break;
            if (offer.isOutOfStock()) continue;
            BehaviorUtils.throwItem(villager, offer.assemble(), player.position());
            offer.increaseUses(); // gasta o estoque, como em uma troca
            given++;
        }
        if (given > 0) villager.getPersistentData().putLong(DAY, HaggleStore.today(villager));
        return given;
    }

    private Robbery() {}
}
