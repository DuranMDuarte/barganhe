package com.barganhe.haggle;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/**
 * Cópias das vendas com preço em ferro ou ouro. Existem só enquanto a tela de trocas está aberta,
 * para não mexer nas trocas salvas no mundo.
 */
public final class OtherCoins {
    public static void add(Villager villager) {
        remove(villager);
        MerchantOffers offers = villager.getOffers();
        List<MerchantOffer> extra = new ArrayList<>();
        for (MerchantOffer offer : offers) {
            if (!offer.getBaseCostA().is(Items.EMERALD) || offer.getResult().is(Items.EMERALD)) continue;
            Currency price = Currency.of(offer.getBaseCostA().getCount());
            // Com duas moedas, só quando a troca não pede outro item junto.
            if (price == null || price.second() > 0 && offer.getItemCostB().isPresent()) continue;
            Item coin = switch (price.coin()) {
                case PEPITA_OURO -> Items.GOLD_NUGGET;
                case BARRA_FERRO -> Items.IRON_INGOT;
                case BARRA_OURO -> Items.GOLD_INGOT;
            };
            Optional<ItemCost> second = price.second() > 0 ? Optional.of(new ItemCost(coin, price.second()))
                    : offer.getItemCostB();
            extra.add(new MerchantOffer(new ItemCost(coin, price.count()), second, offer.getResult().copy(),
                    offer.getUses(), offer.getMaxUses(), offer.getXp(), offer.getPriceMultiplier()));
        }
        offers.addAll(extra);
    }

    public static void remove(Villager villager) {
        MerchantOffers offers = villager.getOffers();
        List<MerchantOffer> extra = offers.stream().filter(o -> isAlternative(offers, o)).toList();
        offers.removeAll(extra);
    }

    public static boolean isAlternative(MerchantOffers offers, MerchantOffer offer) {
        ItemStack cost = offer.getBaseCostA();
        if (!cost.is(Items.IRON_INGOT) && !cost.is(Items.GOLD_INGOT) && !cost.is(Items.GOLD_NUGGET)) return false;
        return offers.stream().anyMatch(o -> o.getBaseCostA().is(Items.EMERALD) && sameResult(o, offer));
    }

    /** As duas versões dividem o mesmo estoque. */
    public static void shareStock(Villager villager, MerchantOffer traded) {
        MerchantOffers offers = villager.getOffers();
        boolean alternative = isAlternative(offers, traded);
        for (MerchantOffer offer : offers) {
            if (offer != traded && sameResult(offer, traded) && isAlternative(offers, offer) != alternative) {
                offer.increaseUses();
                return;
            }
        }
    }

    private static boolean sameResult(MerchantOffer a, MerchantOffer b) {
        return a.getResult().getCount() == b.getResult().getCount()
                && ItemStack.isSameItemSameComponents(a.getResult(), b.getResult());
    }

    private OtherCoins() {}
}
