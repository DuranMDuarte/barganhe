package com.barganhe.honor;

import com.barganhe.Config;
import com.barganhe.conversation.ConversationManager;
import com.barganhe.haggle.HaggleRules;
import com.barganhe.haggle.HaggleStore;
import com.barganhe.region.RegionalDialect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

/** Fiado: jogador de honra alta leva uma troca em estoque e paga depois. */
public final class CreditService {
    public record Result(boolean ok, String message) {}

    public static Result take(ServerPlayer player, Villager villager) {
        if (!Config.HONOR_ENABLED.get()) {
            return new Result(false, "O sistema de honra está desativado.");
        }
        RegionalDialect.Region region = ConversationManager.region(villager);
        if (region.hostileToOutsiders) {
            return new Result(false, "Ele não fia para forasteiros (" + region.label + ").");
        }
        int honor = HonorStore.get(player);
        int minimum = Config.HONOR_CREDIT_MIN.get();
        if (honor < minimum) {
            return new Result(false, "Ele não confia em você para fiado (honra " + honor + ", mínima " + minimum + ").");
        }
        ItemStack existing = CreditStore.load(villager, player.getUUID());
        if (!existing.isEmpty()) {
            return new Result(false, "Você já deve " + describe(existing)
                    + " de fiado para este villager. Use /barganhe pagar.");
        }

        MerchantOffer chosen = null;
        for (MerchantOffer offer : villager.getOffers()) {
            if (!offer.isOutOfStock() && !offer.getResult().isEmpty() && !offer.getBaseCostA().isEmpty()) {
                chosen = offer;
                break;
            }
        }
        if (chosen == null) return new Result(false, "Ele não tem nada em estoque para fiar.");

        int percent = Config.rules()
                .current(HaggleStore.load(villager, player.getUUID()), HaggleStore.today(villager)).percent();
        int baseCount = chosen.getBaseCostA().getCount();
        int costCount = Math.max(1, baseCount + HaggleRules.priceDiff(baseCount, percent));
        ItemStack cost = chosen.getBaseCostA().copyWithCount(costCount);
        ItemStack result = chosen.assemble();

        chosen.increaseUses();
        if (!player.getInventory().add(result)) player.drop(result, false);
        CreditStore.save(villager, player.getUUID(), cost);
        return new Result(true, "Você levou " + describe(result) + " fiado. Agora deve " + describe(cost)
                + ". Use /barganhe pagar para quitar.");
    }

    public static Result pay(ServerPlayer player, Villager villager) {
        ItemStack debt = CreditStore.load(villager, player.getUUID());
        if (debt.isEmpty()) return new Result(false, "Você não tem fiado com este villager.");

        var inventory = player.getInventory();
        var craft = player.inventoryMenu.getCraftSlots();
        int have = inventory.clearOrCountMatchingItems(s -> s.is(debt.getItem()), 0, craft);
        if (have < debt.getCount()) {
            return new Result(false, "Falta pagar o fiado: você tem " + have + " de " + debt.getHoverName().getString()
                    + ", precisa de " + describe(debt) + ".");
        }
        inventory.clearOrCountMatchingItems(s -> s.is(debt.getItem()), debt.getCount(), craft);
        CreditStore.clear(villager, player.getUUID());
        int newHonor = HonorService.change(player, Config.HONOR_PAY_DEBT_GAIN.get(), "Você pagou o fiado");
        return new Result(true, "Fiado pago (" + describe(debt) + "). Sua honra agora é " + newHonor
                + " (" + Honor.tier(newHonor).label + ").");
    }

    private static String describe(ItemStack stack) {
        return stack.getCount() + " " + stack.getHoverName().getString();
    }

    private CreditService() {}
}
