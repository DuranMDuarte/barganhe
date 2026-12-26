package com.barganhe.honor;

import com.barganhe.Config;
import com.barganhe.conversation.ConversationManager;
import com.barganhe.haggle.HaggleRules;
import com.barganhe.haggle.HaggleStore;
import com.barganhe.speech.Lines;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

/** Fiado: jogador de honra alta leva uma mercadoria e paga depois. Tudo é pedido na conversa. */
public final class CreditService {
    /** situation = fala pronta do villager; message = detalhes para o chat. */
    public record Result(boolean ok, Lines.Situation situation, String message) {}

    private static Result no(Lines.Situation situation, String message) {
        return new Result(false, situation, message);
    }

    /** @param item número da troca (1 em diante); 0 = o jogador não disse qual. */
    public static Result take(ServerPlayer player, Villager villager, int item) {
        if (!Config.HONOR_ENABLED.get()) {
            return no(Lines.Situation.FIADO_SEM_HONRA, "O sistema de honra está desativado.");
        }
        CreditStore.Debt existing = CreditStore.load(villager, player.getUUID());
        if (existing != null) {
            return no(Lines.Situation.FIADO_DIVIDA_ABERTA, "Você já deve " + describe(existing) + " a este villager.");
        }
        if (ConversationManager.region(villager).hostileToOutsiders) {
            return no(Lines.Situation.FIADO_FORASTEIRO, "Esta vila não vende fiado para forasteiros.");
        }
        int honor = HonorStore.get(player);
        int minimum = Config.HONOR_CREDIT_MIN.get();
        if (honor < minimum) {
            return no(Lines.Situation.FIADO_SEM_HONRA, "Fiado precisa de honra " + minimum + " (a sua é " + honor + ").");
        }

        MerchantOffer chosen = null;
        if (item >= 1 && item <= villager.getOffers().size()) {
            if (sellable(villager.getOffers().get(item - 1))) chosen = villager.getOffers().get(item - 1);
        } else {
            List<MerchantOffer> options = villager.getOffers().stream().filter(CreditService::sellable).toList();
            if (options.size() == 1) chosen = options.get(0);
            if (options.size() > 1) {
                List<String> names = new ArrayList<>();
                for (MerchantOffer offer : options) names.add(offer.getResult().getHoverName().getString());
                return no(Lines.Situation.FIADO_QUAL, "Fiado disponível: " + String.join(", ", names) + ".");
            }
        }
        if (chosen == null) return no(Lines.Situation.FIADO_SEM_ESTOQUE, "Isso não está disponível para fiado agora.");

        int percent = Config.rules()
                .current(HaggleStore.load(villager, player.getUUID()), HaggleStore.today(villager)).percent();
        ItemStack first = chosen.getBaseCostA();
        first = first.copyWithCount(Math.max(1, first.getCount() + HaggleRules.priceDiff(first.getCount(), percent)));
        ItemStack second = chosen.getCostB().copy();
        ItemStack result = chosen.assemble();
        String bought = describe(result);

        long due = HaggleStore.today(villager) + Config.CREDIT_DAYS.get();
        CreditStore.Debt debt = new CreditStore.Debt(first, second, due, false);
        chosen.increaseUses();
        CreditStore.save(villager, player.getUUID(), debt);
        if (!player.getInventory().add(result)) player.drop(result, false);
        return new Result(true, Lines.Situation.FIADO_DADO, "Você levou " + bought + " fiado e deve "
                + describe(debt) + ". Prazo: " + Config.CREDIT_DAYS.get() + " dia(s) do jogo.");
    }

    public static Result pay(ServerPlayer player, Villager villager) {
        CreditStore.Debt debt = CreditStore.load(villager, player.getUUID());
        if (debt == null) return no(Lines.Situation.PAGAR_SEM_DIVIDA, "Você não tem fiado com este villager.");

        List<ItemStack> owed = new ArrayList<>();
        owed.add(debt.first().copy());
        if (!debt.second().isEmpty()) {
            if (debt.second().is(debt.first().getItem())) owed.get(0).grow(debt.second().getCount());
            else owed.add(debt.second().copy());
        }
        var inventory = player.getInventory();
        var craft = player.inventoryMenu.getCraftSlots();
        for (ItemStack cost : owed) {
            int have = inventory.clearOrCountMatchingItems(s -> s.is(cost.getItem()), 0, craft);
            if (have < cost.getCount()) {
                return no(Lines.Situation.PAGAR_SEM_ITENS,
                        "Para quitar você precisa de " + describe(debt) + " (falta " + cost.getHoverName().getString() + ").");
            }
        }
        for (ItemStack cost : owed) {
            inventory.clearOrCountMatchingItems(s -> s.is(cost.getItem()), cost.getCount(), craft);
        }
        CreditStore.clear(villager, player.getUUID());
        // Limitado por dia, senão pegar e pagar em sequência encheria a honra.
        int gain = Config.HONOR_PAY_DEBT_GAIN.get();
        HonorService.changeCapped(player, "fiado", gain, gain, "Você pagou o fiado");
        return new Result(true, Lines.Situation.PAGO, "Fiado pago (" + describe(debt) + ").");
    }

    /** Cobra a honra uma única vez quando o prazo estoura. @return true se cobrou agora. */
    public static boolean penalizeIfOverdue(ServerPlayer player, Villager villager) {
        CreditStore.Debt debt = CreditStore.load(villager, player.getUUID());
        if (debt == null || debt.penalized() || !debt.overdue(HaggleStore.today(villager))) return false;
        CreditStore.save(villager, player.getUUID(),
                new CreditStore.Debt(debt.first(), debt.second(), debt.dueDay(), true));
        HonorService.change(player, -Config.HONOR_DEFAULT_LOSS.get(), "Você atrasou o fiado");
        return true;
    }

    public static boolean isOverdue(ServerPlayer player, Villager villager) {
        CreditStore.Debt debt = CreditStore.load(villager, player.getUUID());
        return debt != null && debt.overdue(HaggleStore.today(villager));
    }

    /** Só mercadorias que o villager vende: nas trocas de compra ele entregaria esmeraldas. */
    private static boolean sellable(MerchantOffer offer) {
        return !offer.isOutOfStock() && !offer.getResult().isEmpty() && !offer.getResult().is(Items.EMERALD)
                && !offer.getBaseCostA().isEmpty();
    }

    private static String describe(CreditStore.Debt debt) {
        String text = describe(debt.first());
        return debt.second().isEmpty() ? text : text + " e " + describe(debt.second());
    }

    private static String describe(ItemStack stack) {
        return stack.getCount() + " " + stack.getHoverName().getString();
    }

    private CreditService() {}
}
