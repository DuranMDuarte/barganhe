package com.barganhe;

import static org.junit.jupiter.api.Assertions.*;

import com.barganhe.ai.FishAudio;
import com.barganhe.ai.GeminiJson;
import com.barganhe.ai.NegotiationBrain;
import com.barganhe.audio.Audio;
import com.barganhe.audio.SpeechBuffer;
import com.barganhe.haggle.HaggleRules;
import com.barganhe.haggle.Insults;
import com.barganhe.haggle.Intimidation;
import com.barganhe.haggle.Weapon;
import com.barganhe.haggle.Mood;
import com.barganhe.haggle.Request;
import com.barganhe.speech.Lines;
import com.barganhe.speech.Topic;
import com.barganhe.offline.IntentClassifier;
import com.barganhe.offline.OfflineBrain;
import com.barganhe.offline.VoiceModel;
import com.barganhe.speech.VoiceCache;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.io.TempDir;
import com.barganhe.honor.Honor;
import com.barganhe.region.RegionalDialect;
import com.google.gson.JsonObject;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;

class CoreTest {
    private final HaggleRules rules = new HaggleRules(30, 50, 10, 5, 50);

    @Test
    void discountIsLimitedAndRoundsRunOut() {
        HaggleRules.Deal deal = HaggleRules.Deal.NONE;
        for (int i = 0; i < 9; i++) deal = rules.apply(deal, Mood.CONVENCIDO, 3);
        assertEquals(-30, deal.percent());
        assertEquals(5, deal.roundsUsed());
        assertEquals(-30, rules.apply(deal, Mood.OFENDIDO, 3).percent());
        assertEquals(0, rules.current(deal, 4).percent());
    }

    @Test
    void offensesRaisePrice() {
        HaggleRules.Deal deal = rules.apply(HaggleRules.Deal.NONE, Mood.OFENDIDO, 1);
        assertEquals(10, deal.percent());
        assertEquals(2, HaggleRules.priceDiff(20, 10));
        assertEquals(-3, HaggleRules.priceDiff(10, -30));
    }

    @Test
    void weaponDecidesThreatsAndRobberies() {
        assertFalse(Intimidation.of(Mood.AMEACADO, Weapon.NENHUMA, true).discount());
        assertFalse(Intimidation.of(Mood.AMEACADO, Weapon.NENHUMA, true).callsGolem());
        assertFalse(Intimidation.of(Mood.AMEACADO, Weapon.FRACA, false).discount());
        assertTrue(Intimidation.of(Mood.AMEACADO, Weapon.FRACA, false).callsGolem());
        assertTrue(Intimidation.of(Mood.AMEACADO, Weapon.NORMAL, true).callsGolem());
        assertFalse(Intimidation.of(Mood.AMEACADO, Weapon.NORMAL, false).callsGolem());
        assertFalse(Intimidation.of(Mood.AMEACADO, Weapon.FORTE, true).callsGolem());
        for (Weapon weapon : Weapon.values()) assertTrue(Intimidation.of(Mood.ASSALTO, weapon, false).callsGolem());
        assertEquals(Intimidation.Loot.METADE, Intimidation.of(Mood.ASSALTO, Weapon.NORMAL, false).loot());
        assertEquals(Intimidation.Loot.TUDO, Intimidation.of(Mood.ASSALTO, Weapon.FORTE, false).loot());
        assertEquals(Intimidation.Loot.NADA, Intimidation.of(Mood.ASSALTO, Weapon.FRACA, false).loot());
        // Rendição por sorteio: armas fracas e sem arma também podem fazer o villager ceder.
        var weakYield = Intimidation.of(Mood.AMEACADO, Weapon.FRACA, false, true);
        assertTrue(weakYield.discount());
        assertFalse(weakYield.callsGolem());
        var weakRefuse = Intimidation.of(Mood.AMEACADO, Weapon.FRACA, false, false);
        assertFalse(weakRefuse.discount());
        assertTrue(weakRefuse.callsGolem());
        var unarmedYield = Intimidation.of(Mood.AMEACADO, Weapon.NENHUMA, false, true);
        assertTrue(unarmedYield.discount());
        assertFalse(unarmedYield.callsGolem());
        var unarmedRefuse = Intimidation.of(Mood.AMEACADO, Weapon.NENHUMA, false, false);
        assertFalse(unarmedRefuse.discount());
        assertFalse(unarmedRefuse.callsGolem());
    }

    @Test
    void cheapTradesStillGetDiscount() {
        assertEquals(-1, HaggleRules.priceDiff(3, -5));
        assertEquals(0, HaggleRules.priceDiff(1, 5));
    }

    @Test
    void threatsIgnoreRoundLimit() {
        var closed = new HaggleRules.Deal(-30, 5, 1);
        var threatened = rules.apply(closed, Mood.AMEACADO, 1);
        assertEquals(-50, threatened.percent());
        assertEquals(-50, rules.apply(new HaggleRules.Deal(-50, 1, 1), Mood.AGRADADO, 1).percent());
    }

    @Test
    void silenceIsIgnoredAndSentencesEnd() {
        short[] quiet = new short[960], loud = new short[960];
        java.util.Arrays.fill(loud, (short) 3000);
        SpeechBuffer buffer = new SpeechBuffer();
        for (int i = 0; i < 500; i++) buffer.add(quiet, 350, i * 20L);
        assertNull(buffer.poll(60_000));
        for (int i = 0; i < 40; i++) buffer.add(loud, 350, 60_000 + i * 20L);
        for (int i = 0; i < 100; i++) buffer.add(quiet, 350, 60_800 + i * 20L); // microfone aberto em silêncio
        assertNull(buffer.poll(61_500));
        assertNotNull(buffer.poll(62_800));
        assertNull(buffer.poll(70_000));
    }

    @Test
    void wavRoundTripAndResample() {
        short[] pcm = new short[4800];
        for (int i = 0; i < pcm.length; i++) pcm[i] = (short) (i % 100);
        Audio.Pcm back = Audio.decode(Audio.toWav(pcm, 24000), 8000);
        assertEquals(24000, back.rate());
        assertArrayEquals(pcm, back.samples());
        assertEquals(9600, Audio.resample(pcm, 24000, 48000).length);
        assertEquals(1600, Audio.resample(pcm, 48000, 16000).length);
    }

    @Test
    void chatRequestAndResponse() {
        var context = new NegotiationBrain.VillagerContext("farmer", "alegre", List.of("x"), -10, 2, List.of(), "pt", false, "arma", 50, true, false, RegionalDialect.Region.PLAINS);
        String body = GeminiJson.chatRequest(context, new NegotiationBrain.PlayerLine(new byte[] {1, 2}, null)).toString();
        assertTrue(body.contains("inlineData"));
        assertTrue(body.contains("desconto de 10%"));
        assertTrue(body.contains("fiado"));
        assertTrue(body.contains("Vila das Planícies")); // acentos podem ser escapados no JSON
        var reply = GeminiJson.parseChat("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":"
                + "\"{\\\"ouvido\\\":\\\"oi\\\",\\\"resposta\\\":\\\"Hmm.\\\",\\\"humor\\\":\\\"IRRITADO\\\"}\"}]}}]}");
        assertEquals("Hmm.", reply.speech());
        assertEquals(Mood.IRRITADO, reply.mood());
    }

    @Test
    void regionalDialectsAreChosenByBiome() {
        assertEquals(RegionalDialect.Region.JUNGLE, RegionalDialect.forBiome("sparse_jungle"));
        assertEquals(RegionalDialect.Region.JUNGLE, RegionalDialect.forBiome("bamboo_jungle"));
        assertEquals(RegionalDialect.Region.DESERT, RegionalDialect.forBiome("desert"));
        assertEquals(RegionalDialect.Region.DESERT, RegionalDialect.forBiome("eroded_badlands"));
        assertEquals(RegionalDialect.Region.SAVANNA, RegionalDialect.forBiome("windswept_savanna"));
        assertEquals(RegionalDialect.Region.PLAINS, RegionalDialect.forBiome("plains"));
        assertEquals(RegionalDialect.Region.PLAINS, RegionalDialect.forBiome("meadow"));
        assertEquals(RegionalDialect.Region.TAIGA, RegionalDialect.forBiome("taiga"));
        assertEquals(RegionalDialect.Region.TAIGA, RegionalDialect.forBiome("snowy_taiga"));
        assertEquals(RegionalDialect.Region.TAIGA, RegionalDialect.forBiome("snowy_plains"));
        assertEquals(RegionalDialect.Region.TAIGA, RegionalDialect.forBiome("frozen_peaks"));
        assertEquals(RegionalDialect.Region.OTHER, RegionalDialect.forBiome("mushroom_fields"));

        assertTrue(RegionalDialect.Region.JUNGLE.prompt().contains("Carapanã"));
        assertTrue(RegionalDialect.Region.DESERT.prompt().contains("Oxente"));
        assertTrue(RegionalDialect.Region.SAVANNA.prompt().contains("Bão demais da conta"));
        assertTrue(RegionalDialect.Region.PLAINS.prompt().contains("Padoca"));
        assertTrue(RegionalDialect.Region.TAIGA.prompt().contains("Tchê"));
        assertTrue(RegionalDialect.Region.TAIGA.hostileToOutsiders);
        assertFalse(RegionalDialect.Region.PLAINS.hostileToOutsiders);
        assertTrue(RegionalDialect.Region.OTHER.prompt().isEmpty());
    }

    @Test
    void hostileTaigaIsHarsherOnPricesAndPrompt() {
        assertEquals(-7, rules.apply(HaggleRules.Deal.NONE, Mood.CONVENCIDO, 1, 0,
                RegionalDialect.Region.TAIGA.discountScale, RegionalDialect.Region.TAIGA.offenseScale).percent());
        assertEquals(13, rules.apply(HaggleRules.Deal.NONE, Mood.OFENDIDO, 1, 0,
                RegionalDialect.Region.TAIGA.discountScale, RegionalDialect.Region.TAIGA.offenseScale).percent());
        var context = new NegotiationBrain.VillagerContext("farmer", "alegre", List.of("x"), 0, 5, List.of(),
                "pt", false, "arma", 80, false, false, RegionalDialect.Region.TAIGA);
        String prompt = GeminiJson.systemPrompt(context);
        assertTrue(prompt.contains("Vila da Taiga"));
        assertTrue(prompt.contains("forasteiro"));
        assertTrue(prompt.contains("hostil"));
        assertTrue(prompt.contains("nunca use insultos raciais"));
    }

    @Test
    void offendedOrLowHonorVillagersSwear() {
        var low = new NegotiationBrain.VillagerContext("farmer", "alegre", List.of("x"), 0, 5, List.of(),
                "pt", false, "arma", -30, false, true, RegionalDialect.Region.PLAINS);
        String prompt = GeminiJson.systemPrompt(low);
        assertTrue(prompt.contains("xingue-o"));
        assertTrue(prompt.contains("Honra muito baixa"));
        var normal = new NegotiationBrain.VillagerContext("farmer", "alegre", List.of("x"), 0, 5, List.of(),
                "pt", false, "arma", 50, true, false, RegionalDialect.Region.PLAINS);
        assertFalse(GeminiJson.systemPrompt(normal).contains("Honra muito baixa"));

        String insulted = Insults.ensure("Saia daqui.", RegionalDialect.Region.PLAINS);
        assertTrue(insulted.startsWith("Saia daqui. ") && insulted.length() > "Saia daqui. ".length());
        assertEquals("Você é um idiota!", Insults.ensure("Você é um idiota!", RegionalDialect.Region.PLAINS));
        assertTrue(Honor.isLow(-20));
        assertTrue(Honor.isLow(-100));
        assertFalse(Honor.isLow(-19));
        assertFalse(Honor.isLow(0));
    }

    @Test
    void honorTiersAndMultipliers() {
        assertEquals(Honor.Tier.OUTLAW, Honor.tier(-100));
        assertEquals(Honor.Tier.DISHONORED, Honor.tier(-20));
        assertEquals(Honor.Tier.NEUTRAL, Honor.tier(0));
        assertEquals(Honor.Tier.RESPECTED, Honor.tier(20));
        assertEquals(Honor.Tier.HERO, Honor.tier(60));
        assertEquals(100, Honor.clamp(250));
        assertEquals(-100, Honor.clamp(-250));
        assertTrue(Honor.canGetCredit(40, 40));
        assertFalse(Honor.canGetCredit(39, 40));
        assertTrue(Honor.isHostile(-60, -60));
        assertTrue(Honor.isHostile(-100, -60));
        assertFalse(Honor.isHostile(-59, -60));
        assertFalse(Honor.isHostile(0, -60));
        assertTrue(Honor.prompt(70, true).contains("fiado"));
        assertFalse(Honor.prompt(-80, false).contains("pode oferecer fiado"));
    }

    @Test
    void honorChangesHaggleRates() {
        var low = rules.apply(HaggleRules.Deal.NONE, Mood.CONVENCIDO, 1, -80);
        assertEquals(-5, low.percent()); // Fora da lei: metade do desconto normal
        var high = rules.apply(HaggleRules.Deal.NONE, Mood.OFENDIDO, 1, 80);
        assertEquals(5, high.percent()); // Herói: ofensa pesa menos
        var normal = rules.apply(HaggleRules.Deal.NONE, Mood.OFENDIDO, 1, 0);
        assertEquals(10, normal.percent());
        // A sobrecarga sem honra continua igual ao jogador neutro.
        assertEquals(normal.percent(), rules.apply(HaggleRules.Deal.NONE, Mood.OFENDIDO, 1).percent());
        // Ameaça continua igual para qualquer honra.
        assertEquals(-50, rules.apply(HaggleRules.Deal.NONE, Mood.AMEACADO, 1, -100).percent());
    }

    @Test
    void fishRequestAndWavDecoder() {
        JsonObject body = FishAudio.requestBody("Olá", "voz123", "pt", "balanced");
        assertEquals("Olá", body.get("text").getAsString());
        assertEquals("voz123", body.get("reference_id").getAsString());
        assertEquals("wav", body.get("format").getAsString());
        assertEquals(24000, body.get("sample_rate").getAsInt());
        assertEquals("pt", body.get("language").getAsString());
        assertEquals("balanced", body.get("latency").getAsString());
        short[] pcm = {100, -100, 200, -200};
        Audio.Pcm decoded = FishAudio.parse(Audio.toWav(pcm, 24000));
        assertEquals(24000, decoded.rate());
        assertArrayEquals(pcm, decoded.samples());
    }

    @Test
    void speechResponse() {
        String data = Base64.getEncoder().encodeToString(Audio.toWav(new short[] {5, -5}, 24000));
        Audio.Pcm pcm = GeminiJson.parseSpeech("{\"steps\":[{\"type\":\"model_output\",\"content\":"
                + "[{\"type\":\"audio\",\"data\":\"" + data + "\"}]}]}");
        assertArrayEquals(new short[] {5, -5}, pcm.samples());
    }

    @Test
    void cannedReplyMayComeWithoutSpeech() {
        var reply = GeminiJson.parseChat("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":"
                + "\"{\\\"ouvido\\\":\\\"me vende fiado\\\",\\\"resposta\\\":\\\"\\\",\\\"humor\\\":\\\"NEUTRO\\\","
                + "\\\"pedido\\\":\\\"FIADO\\\",\\\"item\\\":2}\"}]}}]}");
        assertEquals("", reply.speech());
        assertEquals(Request.FIADO, reply.request());
        assertEquals(2, reply.item());
        for (Lines.Situation situation : Lines.Situation.values()) {
            assertFalse(Lines.pick(situation, RegionalDialect.Region.DESERT, new Random(1)).isBlank());
        }
    }

    @Test
    void cannedVoiceIsGeneratedOnlyOnce(@TempDir java.nio.file.Path folder) {
        VoiceCache cache = new VoiceCache(folder);
        AtomicInteger calls = new AtomicInteger();
        for (int i = 0; i < 3; i++) {
            Audio.Pcm pcm = cache.get("voz", "Oi", () -> {
                calls.incrementAndGet();
                return CompletableFuture.completedFuture(new Audio.Pcm(new short[] {1, -1}, 24000));
            }).join();
            assertArrayEquals(new short[] {1, -1}, pcm.samples());
        }
        assertEquals(1, calls.get());
    }

    private static IntentClassifier.Intent understand(String text) {
        return IntentClassifier.classify(text, List.of("bread", "iron_sword", "diamond_sword", "enchanted_book"), false, false);
    }

    @Test
    void offlineUnderstandsCommonSpeech() {
        assertEquals(Mood.ASSALTO, understand("Isso é um assalto!").mood());
        assertEquals(Mood.AMEACADO, understand("abaixa o preço senão eu te mato").mood());
        assertEquals(Mood.OFENDIDO, understand("seu idiota").mood());
        assertEquals(Mood.AGRADADO, understand("faz um desconto pra mim").mood());
        assertEquals(Mood.CONVENCIDO, understand("vou levar vários, sou cliente fiel").mood());
        assertEquals(Topic.RECLAMACAO, understand("que roubo, muito caro").topic());
        assertEquals(Topic.CUMPRIMENTO, understand("bom dia").topic());
        assertEquals(Request.PAGAR, understand("vim pagar o fiado").request());
        assertEquals(Request.TCHAU, understand("tchau, até mais").request());
        IntentClassifier.Intent bread = understand("me vende um pão fiado");
        assertEquals(Request.FIADO, bread.request());
        assertEquals(1, bread.item());
        assertEquals(3, understand("quero a espada de diamante fiado").item());
        assertEquals(2, IntentClassifier.classify("a de ferro, a espada",
                List.of("bread", "iron_sword"), true, false).item());
        assertEquals(Mood.NEUTRO, IntentClassifier.classify("faz um desconto", List.of(), false, true).mood());
    }

    @Test
    void offlineBrainReadsTradesFromContext() {
        var context = new NegotiationBrain.VillagerContext("farmer", "alegre",
                List.of("1) cobra 20 wheat por 1 emerald", "2) cobra 1 emerald por 6 bread"), 0, 5,
                List.of("Villager: " + Lines.Situation.FIADO_QUAL.variants.get(0)), "pt", false, "arma", 50, true,
                false, RegionalDialect.Region.PLAINS);
        var reply = OfflineBrain.understand(context, "o pão");
        assertEquals(Request.FIADO, reply.request());
        assertEquals(2, reply.item());
        assertEquals("", reply.speech());
    }

    /** Roda só onde o modelo foi baixado (GitHub Actions); os áudios são de voz sintética. */
    @Test
    void offlineSpeechRecognitionRuns() throws Exception {
        String model = System.getenv("BARGANHE_VOSK_TESTE"), audios = System.getenv("BARGANHE_FALAS_TESTE");
        org.junit.jupiter.api.Assumptions.assumeTrue(model != null && audios != null);
        assertTrue(VoiceModel.prepare(java.nio.file.Path.of(model), false).join(), "modelo não carregou");
        List<String> results = List.of("bread");
        int total = 0, right = 0;
        for (int i = 1; java.nio.file.Files.exists(java.nio.file.Path.of(audios, i + ".wav")); i++) {
            String said = java.nio.file.Files.readString(java.nio.file.Path.of(audios, i + ".txt")).trim();
            Audio.Pcm pcm = Audio.decode(java.nio.file.Files.readAllBytes(java.nio.file.Path.of(audios, i + ".wav")), 22050);
            // Mesmo caminho do jogo: 48 kHz do chat de voz e depois 16 kHz.
            short[] mic = Audio.resample(pcm.samples(), pcm.rate(), 48000);
            String heard = VoiceModel.transcribe(Audio.resample(mic, 48000, 16000)).join();
            var expected = IntentClassifier.classify(said, results, false, false);
            var got = IntentClassifier.classify(heard, results, false, false);
            boolean same = expected.mood() == got.mood() && expected.request() == got.request();
            total++;
            if (same) right++;
            System.out.println("VOZ-TESTE " + (same ? "ok   " : "erro ") + said + " => " + heard);
        }
        System.out.println("VOZ-TESTE entendidas " + right + " de " + total);
        assertTrue(total > 0 && right * 2 >= total, "reconhecimento fraco: " + right + " de " + total);
    }

    @Test
    void joblessVillagersNeverTalkAboutSales() {
        assertTrue(Lines.isJobless("none"));
        assertTrue(Lines.isJobless("nitwit"));
        assertFalse(Lines.isJobless("farmer"));
        for (Lines.Situation situation : Lines.Situation.values()) {
            if (!situation.name().startsWith("SEM_OFICIO") || situation == Lines.Situation.SEM_OFICIO_PEDIDO) continue;
            for (String line : situation.variants) {
                assertFalse(line.toLowerCase().matches(".*(desconto|preço|fiado|esmeralda|mercadoria|compras|comprar|vender|venda|trocas).*"), line);
            }
        }
    }
}
