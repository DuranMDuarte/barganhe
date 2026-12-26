package com.barganhe.gametest;

import com.barganhe.Barganhe;
import com.barganhe.haggle.HaggleRules;
import com.barganhe.haggle.HaggleStore;
import com.barganhe.haggle.Robbery;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Barganhe.ID)
@PrefixGameTestTemplate(false)
public final class BarganheGameTests {

    @GameTest(template = "empty")
    public static void discountAppliesAndResets(GameTestHelper helper) {
        check(helper, -30, 7);
    }

    @GameTest(template = "empty")
    public static void markupApplies(GameTestHelper helper) {
        check(helper, 50, 15);
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty")
    public static void robberyGivesItemsOnce(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER));
        villager.getOffers().clear();
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), new ItemStack(Items.BREAD), 16, 1, 0.05f);
        villager.getOffers().add(offer);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(villager.position());

        helper.assertTrue(Robbery.handOver(villager, player) == 1, "não entregou o item");
        helper.assertTrue(offer.getUses() == 1, "estoque não foi gasto");
        helper.assertTrue(Robbery.handOver(villager, player) == 0, "entregou duas vezes no mesmo dia");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @SuppressWarnings("removal")
    private static void check(GameTestHelper helper, int percent, int expected) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER));
        villager.getOffers().clear();
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), new ItemStack(Items.BREAD), 16, 1, 0.05f);
        villager.getOffers().add(offer);

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(villager.position());
        HaggleStore.save(villager, player.getUUID(), new HaggleRules.Deal(percent, 1, HaggleStore.today(villager)));

        player.interactOn(villager, InteractionHand.MAIN_HAND);
        helper.assertTrue(offer.getCostA().getCount() == expected,
                "preço " + offer.getCostA().getCount() + ", esperado " + expected);
        player.closeContainer();
        helper.assertTrue(offer.getCostA().getCount() == 10, "preço não voltou ao fechar a tela");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }
}
