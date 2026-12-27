package com.barganhe.haggle;

import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;

/** No assalto o villager pode jogar para o jogador uma unidade de cada troca em estoque. */
public final class Robbery {
    private static final String DAY = "barganhe_assalto";

    public static boolean robbedToday(Villager villager) {
        return villager.getPersistentData().contains(DAY)
                && villager.getPersistentData().getLong(DAY) == HaggleStore.today(villager);
    }

    /** Ainda não foi assaltado hoje e tem alguma coisa em estoque. */
    public static boolean hasLoot(Villager villager) {
        return !robbedToday(villager) && villager.getOffers().stream().anyMatch(o -> !o.isOutOfStock());
    }

    /** Devolve quantos itens (pilhas) foram entregues. */
    public static int handOver(Villager villager, Player player) {
        if (robbedToday(villager)) return 0;
        int given = 0;
        for (MerchantOffer offer : villager.getOffers()) {
            if (offer.isOutOfStock() || OtherCoins.isAlternative(villager.getOffers(), offer)) continue;
            BehaviorUtils.throwItem(villager, offer.assemble(), player.position());
            offer.increaseUses(); // gasta o estoque, como em uma troca
            given++;
        }
        if (given > 0) villager.getPersistentData().putLong(DAY, HaggleStore.today(villager));
        return given;
    }

    private Robbery() {}
}
