package com.barganhe.gametest;

import com.barganhe.Barganhe;
import com.barganhe.Config;
import com.barganhe.audio.Audio;
import com.barganhe.conversation.ConversationManager;
import com.barganhe.conversation.Routines;
import com.barganhe.offline.VoiceModel;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import com.barganhe.haggle.HaggleRules;
import com.barganhe.haggle.GolemAlarm;
import com.barganhe.haggle.HaggleStore;
import com.barganhe.haggle.Weapon;
import com.barganhe.haggle.Weapons;
import com.barganhe.haggle.Robbery;
import com.barganhe.honor.CreditService;
import com.barganhe.honor.CreditStore;
import com.barganhe.honor.Honor;
import com.barganhe.honor.HonorEvents;
import com.barganhe.honor.HonorHostility;
import com.barganhe.honor.HonorStore;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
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

    @GameTest(template = "empty")
    public static void weaponsAreClassified(GameTestHelper helper) {
        expect(helper, ItemStack.EMPTY, Weapon.NENHUMA);
        expect(helper, new ItemStack(Items.BREAD), Weapon.NENHUMA);
        expect(helper, new ItemStack(Items.IRON_PICKAXE), Weapon.NENHUMA);
        expect(helper, new ItemStack(Items.WOODEN_SWORD), Weapon.FRACA);
        expect(helper, new ItemStack(Items.GOLDEN_AXE), Weapon.FRACA);
        expect(helper, new ItemStack(Items.STONE_SWORD), Weapon.NORMAL);
        expect(helper, new ItemStack(Items.IRON_AXE), Weapon.NORMAL);
        expect(helper, new ItemStack(Items.BOW), Weapon.NORMAL);
        expect(helper, new ItemStack(Items.DIAMOND_SWORD), Weapon.FORTE);
        expect(helper, new ItemStack(Items.TRIDENT), Weapon.FORTE);
        helper.succeed();
    }

    private static void expect(GameTestHelper helper, ItemStack stack, Weapon weapon) {
        helper.assertTrue(Weapons.classify(stack) == weapon, stack + " deveria ser " + weapon);
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void villagerCallsGolem(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(villager.position());
        IronGolem golem = GolemAlarm.start(villager, player);
        helper.assertTrue(golem != null && !golem.isPlayerCreated(), "sem golem");
        helper.succeedWhen(() -> {
            helper.assertTrue(player.getUUID().equals(golem.getPersistentAngerTarget()), "golem não ficou bravo");
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty")
    public static void golemAlertAngersImmediately(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(villager.position());
        IronGolem golem = GolemAlarm.alert(villager, player);
        helper.assertTrue(golem != null, "sem golem");
        helper.assertTrue(player.getUUID().equals(golem.getPersistentAngerTarget()), "golem não ficou bravo");
        helper.assertTrue(golem.getTarget() == player, "golem sem alvo");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty")
    public static void lowHonorMakesVillagersFleeAndAlertGolems(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(villager.position());
        HonorStore.set(player, -100);
        for (int i = 0; i < 10 && !villager.getBrain().isActive(Activity.PANIC); i++) {
            HonorHostility.tick(helper.getLevel().getServer());
        }
        helper.assertTrue(villager.getBrain().isActive(Activity.PANIC), "villager não entrou em pânico");
        helper.assertTrue(villager.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY_ENTITY),
                "villager não marcou o jogador como ameaça");
        helper.assertTrue(villager.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET),
                "villager não recebeu destino de fuga");
        IronGolem golem = helper.getLevel().getEntitiesOfClass(IronGolem.class,
                player.getBoundingBox().inflate(32), g -> player.getUUID().equals(g.getPersistentAngerTarget()))
                .stream().findFirst().orElse(null);
        helper.assertTrue(golem != null, "golem não foi alertado");
        helper.assertTrue(golem.getTarget() == player, "golem alertado não está mirando o jogador");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty")
    public static void tradeRaisesHonor(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER));
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), new ItemStack(Items.BREAD), 16, 1, 0.05f);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        HonorStore.set(player, 10);
        HonorEvents.onTrade(new TradeWithVillagerEvent(player, offer, villager));
        int expected = Math.min(Honor.MAX, 10 + Config.HONOR_TRADE_GAIN.get());
        helper.assertTrue(HonorStore.get(player) == expected,
                "honra " + HonorStore.get(player) + ", esperado " + expected);
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty")
    public static void hittingVillagerLosesHonor(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(villager.position());
        HonorStore.set(player, 20);
        boolean hurt = villager.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(hurt, "villager não levou dano");
        helper.assertTrue(villager.isAlive(), "villager deveria continuar vivo");
        int expected = 20 - Config.HONOR_HIT_LOSS.get();
        helper.assertTrue(HonorStore.get(player) == expected,
                "honra " + HonorStore.get(player) + ", esperado " + expected);
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty")
    public static void killingMonsterNearVillagerGainsHonor(GameTestHelper helper) {
        helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        var zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 2));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(zombie.position());
        HonorStore.set(player, 10);
        boolean killed = zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        helper.assertTrue(killed && !zombie.isAlive(), "zumbi não morreu");
        int expected = 10 + Config.HONOR_MONSTER_KILL_GAIN.get();
        helper.assertTrue(HonorStore.get(player) == expected,
                "honra " + HonorStore.get(player) + ", esperado " + expected);
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty")
    public static void creditAndHonorWork(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER));
        villager.getOffers().clear();
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), new ItemStack(Items.BREAD), 16, 1, 0.05f);
        villager.getOffers().add(offer);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(villager.position());

        int start = Config.HONOR_CREDIT_MIN.get();
        HonorStore.set(player, start);
        CreditService.Result taken = CreditService.take(player, villager, 0);
        helper.assertTrue(taken.ok(), "fiado recusado: " + taken.message());
        helper.assertTrue(offer.getUses() == 1, "estoque não foi gasto no fiado");
        helper.assertTrue(CreditStore.hasDebt(villager, player.getUUID()), "dívida não foi registrada");
        helper.assertTrue(!CreditService.take(player, villager, 0).ok(), "aceitou fiado com dívida em aberto");
        helper.assertTrue(!CreditService.pay(player, villager).ok(), "pagou sem ter os itens");

        player.getInventory().add(new ItemStack(Items.EMERALD, 10));
        CreditService.Result paid = CreditService.pay(player, villager);
        helper.assertTrue(paid.ok(), "não pagou: " + paid.message());
        helper.assertTrue(!CreditStore.hasDebt(villager, player.getUUID()), "dívida não foi limpa");
        int expected = Math.min(Honor.MAX, start + Config.HONOR_PAY_DEBT_GAIN.get());
        helper.assertTrue(HonorStore.get(player) == expected,
                "honra " + HonorStore.get(player) + ", esperado " + expected);

        HonorStore.set(player, start - 1);
        helper.assertTrue(!CreditService.take(player, villager, 0).ok(), "deu fiado abaixo da honra mínima");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty")
    public static void creditSkipsBuyOffersKeepsSecondCostAndExpires(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.LIBRARIAN));
        villager.getOffers().clear();
        MerchantOffer buys = new MerchantOffer(new ItemCost(Items.PAPER, 24), new ItemStack(Items.EMERALD), 16, 1, 0.05f);
        MerchantOffer sells = new MerchantOffer(new ItemCost(Items.EMERALD, 10),
                java.util.Optional.of(new ItemCost(Items.BOOK, 1)), new ItemStack(Items.BOOKSHELF), 16, 1, 0.05f);
        villager.getOffers().add(buys);
        villager.getOffers().add(sells);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(villager.position());
        HonorStore.set(player, 80);

        helper.assertTrue(!CreditService.take(player, villager, 1).ok(), "fiou uma troca de compra");
        CreditService.Result taken = CreditService.take(player, villager, 0);
        helper.assertTrue(taken.ok() && sells.getUses() == 1 && buys.getUses() == 0, "fiou a troca errada");

        player.getInventory().add(new ItemStack(Items.EMERALD, 10));
        helper.assertTrue(!CreditService.pay(player, villager).ok(), "quitou sem o segundo item");

        CreditStore.Debt debt = CreditStore.load(villager, player.getUUID());
        CreditStore.save(villager, player.getUUID(),
                new CreditStore.Debt(debt.first(), debt.second(), HaggleStore.today(villager) - 1, false));
        helper.assertTrue(CreditService.penalizeIfOverdue(player, villager), "não cobrou o atraso");
        helper.assertTrue(!CreditService.penalizeIfOverdue(player, villager), "cobrou o atraso duas vezes");
        helper.assertTrue(HonorStore.get(player) == 80 - Config.HONOR_DEFAULT_LOSS.get(), "honra errada no atraso");

        player.getInventory().add(new ItemStack(Items.BOOK, 1));
        helper.assertTrue(CreditService.pay(player, villager).ok(), "não quitou com tudo em mãos");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty")
    public static void tradeHonorIsCappedPerDay(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 10), new ItemStack(Items.BREAD), 16, 1, 0.05f);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        HonorStore.set(player, 0);
        for (int i = 0; i < 20; i++) HonorEvents.onTrade(new TradeWithVillagerEvent(player, offer, villager));
        helper.assertTrue(HonorStore.get(player) == Config.HONOR_TRADE_CAP.get(), "teto diário ignorado");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    /** Áudio gravado, reconhecimento offline, intenção e preço. Só onde há modelo e áudios (CI). */
    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 200000, batch = "offline")
    public static void offlineConversationFromAudio(GameTestHelper helper) throws Exception {
        String model = System.getenv("BARGANHE_VOSK_TESTE"), audios = System.getenv("BARGANHE_FALAS_TESTE");
        if (model == null || audios == null) {
            helper.succeed();
            return;
        }
        helper.assertTrue(VoiceModel.prepare(java.nio.file.Path.of(model), false).join(), "modelo não carregou");
        String mode = Config.MODE.get();
        Config.MODE.set("offline");
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER));
        villager.setNoAi(true); // sem posto de trabalho ele perderia a profissão enquanto o áudio é reconhecido
        villager.getOffers().clear();
        villager.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, 10), new ItemStack(Items.BREAD), 16, 1, 0.05f));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(villager.position());
        player.setShiftKeyDown(true);
        ConversationManager.onInteract(new PlayerInteractEvent.EntityInteract(player, InteractionHand.MAIN_HAND, villager));
        helper.assertTrue(ConversationManager.isTalking(player.getUUID()), "a conversa não começou");

        Audio.Pcm pcm = Audio.decode(java.nio.file.Files.readAllBytes(java.nio.file.Path.of(audios, "1.wav")), 22050);
        byte[] wav = Audio.toWav(Audio.resample(pcm.samples(), pcm.rate(), 16000), 16000); // "pode fazer um desconto"
        ConversationManager.onVoice(player, wav);
        helper.succeedWhen(() -> {
            int percent = HaggleStore.load(villager, player.getUUID()).percent();
            helper.assertTrue(percent < 0, "o villager não respondeu ao pedido de desconto (profissão=" + villager.getVillagerData().getProfession()
                    + ", conversando="
                    + ConversationManager.isTalking(player.getUUID()) + ", ouvido="
                    + ConversationManager.lastHeard(player.getUUID()) + ")");
            Config.MODE.set(mode);
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty")
    public static void otherCoinsExistOnlyWhileTrading(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER));
        villager.getOffers().clear();
        villager.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, 10), new ItemStack(Items.BREAD), 16, 1, 0.05f));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(villager.position());
        HaggleStore.save(villager, player.getUUID(), new HaggleRules.Deal(-30, 1, HaggleStore.today(villager)));
        boolean talk = Config.TALK_ON_TRADE.get();
        Config.TALK_ON_TRADE.set(false);

        player.interactOn(villager, InteractionHand.MAIN_HAND);
        helper.assertTrue(villager.getOffers().size() == 2, "sem a troca em ferro: " + villager.getOffers().size());
        ItemStack iron = villager.getOffers().get(1).getCostA();
        helper.assertTrue(iron.is(Items.IRON_INGOT) && iron.getCount() == 28, "preço em ferro " + iron);
        player.closeContainer();
        helper.assertTrue(villager.getOffers().size() == 1, "a troca extra ficou salva");
        Config.TALK_ON_TRADE.set(talk);
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void farmerHarvestsAndReplants(GameTestHelper helper) {
        BlockPos crop = new BlockPos(1, 2, 1);
        helper.setBlock(crop.below(), Blocks.FARMLAND);
        helper.setBlock(crop, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        Routines.tendCrop(helper.getLevel(), villager, helper.absolutePos(crop));
        var state = helper.getBlockState(crop);
        helper.assertTrue(state.is(Blocks.WHEAT) && state.getValue(CropBlock.AGE) == 0, "não replantou: " + state);
        helper.assertTrue(villager.getInventory().countItem(Items.WHEAT) > 0, "não guardou o trigo");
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

        boolean talk = Config.TALK_ON_TRADE.get(); // aqui só o preço é testado
        Config.TALK_ON_TRADE.set(false);
        player.interactOn(villager, InteractionHand.MAIN_HAND);
        Config.TALK_ON_TRADE.set(talk);
        helper.assertTrue(offer.getCostA().getCount() == expected,
                "preço " + offer.getCostA().getCount() + ", esperado " + expected);
        player.closeContainer();
        helper.assertTrue(offer.getCostA().getCount() == 10, "preço não voltou ao fechar a tela");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }
}
