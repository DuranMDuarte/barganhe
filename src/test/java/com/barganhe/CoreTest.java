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
    private final HaggleRules rules = new HaggleRules(30, 50, 10, 5);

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
    void threatsAreConfrontedAndRobberiesMakeTheVillagerRun() {
        for (Weapon weapon : Weapon.values()) {
            assertEquals(Intimidation.PEITA, Intimidation.of(Mood.AMEACADO, weapon, 0, true));
            // Sorteio alto ou nada para entregar: só corre.
            assertEquals(Intimidation.FOGE, Intimidation.of(Mood.ASSALTO, weapon, 99, true));
            assertEquals(Intimidation.FOGE, Intimidation.of(Mood.ASSALTO, weapon, 0, false));
        }
        assertEquals(Intimidation.FOGE, Intimidation.of(Mood.ASSALTO, Weapon.NENHUMA, 0, true));
        assertEquals(Intimidation.ENTREGA_E_FOGE, Intimidation.of(Mood.ASSALTO, Weapon.FRACA, 24, true));
        assertEquals(Intimidation.FOGE, Intimidation.of(Mood.ASSALTO, Weapon.FRACA, 25, true));
        assertEquals(Intimidation.ENTREGA_E_FOGE, Intimidation.of(Mood.ASSALTO, Weapon.NORMAL, 59, true));
        assertEquals(Intimidation.ENTREGA_E_FOGE, Intimidation.of(Mood.ASSALTO, Weapon.FORTE, 89, true));
        assertEquals(Intimidation.NENHUMA, Intimidation.of(Mood.AGRADADO, Weapon.FORTE, 0, true));
    }

    @Test
    void subtitlesFollowTheVoiceAndGreetingsAreShort() {
        var chunks = com.barganhe.speech.Subtitles.chunks("um dois três quatro cinco seis", 10);
        assertEquals(List.of("um dois", "três", "quatro", "cinco seis"), chunks);
        assertEquals("um dois", com.barganhe.speech.Subtitles.at(chunks, 0, 1000));
        assertEquals("cinco seis", com.barganhe.speech.Subtitles.at(chunks, 999, 1000));
        assertEquals("cinco seis", com.barganhe.speech.Subtitles.at(chunks, 5000, 1000));
        for (var oi : List.of(Lines.Situation.OI, Lines.Situation.OI_SECO)) {
            for (String line : oi.variants) assertTrue(line.length() <= 12);
        }
    }

    @Test
    void friendlyWordsAndFakeAccent() {
        assertTrue(com.barganhe.haggle.Charm.friendly("Ô, patrão! Faz mais barato?"));
        assertFalse(com.barganhe.haggle.Charm.friendly("está caro"));
        assertEquals(Mood.AGRADADO, com.barganhe.haggle.Charm.apply(Mood.NEUTRO, "desconto, amigo", true, 99));
        assertEquals(Mood.CONVENCIDO, com.barganhe.haggle.Charm.apply(Mood.AGRADADO, "chefe", false, 0));
        assertEquals(Mood.OFENDIDO, com.barganhe.haggle.Charm.apply(Mood.OFENDIDO, "amigo burro", false, 0));

        var none = com.barganhe.region.Disguise.State.NONE;
        var one = com.barganhe.region.Disguise.hear(none, "Bah, que frio");
        assertEquals(com.barganhe.region.Disguise.Event.NADA, one.event());
        var two = com.barganhe.region.Disguise.hear(one.state(), "tchê, faz um preço");
        assertEquals(com.barganhe.region.Disguise.Event.ENGANOU, two.event());
        assertEquals(com.barganhe.region.Disguise.Event.ENGANOU,
                com.barganhe.region.Disguise.hear(none, "sou gaúcho").event());
        assertEquals(com.barganhe.region.Disguise.Event.NADA,
                com.barganhe.region.Disguise.hear(none, "não sou gaúcho").event());
        var saved = com.barganhe.region.Disguise.State.read(two.state().write());
        assertTrue(saved.fooled());
        assertEquals(com.barganhe.region.Disguise.Event.DESMASCARADO,
                com.barganhe.region.Disguise.hear(saved, "uai, sô").event());
    }

    @Test
    void emeraldPricesInOtherCoins() {
        assertEquals(27, com.barganhe.haggle.Currency.of(1).count());
        assertEquals(40, com.barganhe.haggle.Currency.of(10).count());
        assertEquals(64, com.barganhe.haggle.Currency.of(16).count());
        assertEquals(63, com.barganhe.haggle.Currency.of(21).count());
        assertNull(com.barganhe.haggle.Currency.of(40));
        assertTrue(Insults.curse("Sai daqui.").length() > "Sai daqui.".length());
    }

    @Test
    void recordedLinesHaveSafeNamesAndArePlayedInParts(@TempDir java.nio.file.Path folder) throws Exception {
        var files = com.barganhe.speech.Recorded.files();
        assertEquals(files.size(), files.values().stream().map(n -> n.toLowerCase()).distinct().count());
        for (String name : files.values()) {
            assertTrue(name.matches("[\\p{L}\\p{N} ,'-]+\\.wav"), name);
        }
        String line = Lines.Situation.AMEACA_RECUSA.variants.get(0);
        String curse = "Vai tomar no cu!";
        String speech = "Uai! " + line + " " + curse;
        assertEquals(List.of("Uai!", line, curse), com.barganhe.speech.Recorded.parts(speech));
        assertTrue(com.barganhe.speech.Recorded.parts("Frase inventada pela IA.").isEmpty());
        assertNull(com.barganhe.speech.Recorded.load("Frase inventada pela IA.", folder));
        // sem nada na pasta, toca a gravação que vem dentro do .jar; um arquivo na pasta vale mais que ela
        assertTrue(com.barganhe.speech.Recorded.load(speech, folder).samples().length > 24000);
        for (String part : com.barganhe.speech.Recorded.parts(speech)) {
            java.nio.file.Files.write(folder.resolve(files.get(part)), Audio.toWav(new short[] {1, 2}, 24000));
        }
        assertEquals(6, com.barganhe.speech.Recorded.load(speech, folder).samples().length);
    }

    @Test
    void questionsApologiesAndFlirtsHaveTheirOwnAnswers() {
        var expected = java.util.Map.ofEntries(
                java.util.Map.entry("por que você está me xingando", Topic.PORQUE_BRAVO),
                java.util.Map.entry("tá nervoso?", Topic.PORQUE_BRAVO),
                java.util.Map.entry("me desculpa, foi sem querer", Topic.DESCULPA),
                java.util.Map.entry("você é gay?", Topic.ORIENTACAO),
                java.util.Map.entry("oi, quer namorar comigo?", Topic.PAQUERA),
                java.util.Map.entry("você é casado?", Topic.CASADO),
                java.util.Map.entry("quantos anos você tem", Topic.IDADE),
                java.util.Map.entry("conta uma piada", Topic.PIADA),
                java.util.Map.entry("que nariz grande", Topic.NARIZ),
                java.util.Map.entry("onde você mora", Topic.MORADIA),
                java.util.Map.entry("me faz um desconto, camarada", Topic.PEDIDO_DESCONTO),
                java.util.Map.entry("como vai", Topic.COMO_VAI));
        expected.forEach((speech, topic) -> assertEquals(topic,
                IntentClassifier.classify(speech, List.of(), false, false).topic(), speech));
        for (Topic topic : Topic.values()) {
            for (boolean angry : new boolean[] {false, true}) {
                assertEquals(topic.isChat(), Lines.chat(topic, angry) != null, topic.name());
            }
        }
    }

    @Test
    void linesAndCursesDoNotRepeatRightAway() {
        var recent = new com.barganhe.speech.Recent();
        var options = Lines.Situation.PIADA.variants;
        var random = new java.util.Random(1);
        String last = "";
        for (int i = 0; i < 50; i++) {
            String now = recent.pick(options, random);
            assertTrue(!now.equals(last), now);
            last = now;
        }
        String greeted = "", insulted = "";
        for (int i = 0; i < 200; i++) {
            String greeting = Lines.greeting("farmer", null, random);
            assertTrue(!greeting.equals(greeted), greeting);
            greeted = greeting;
            String insult = com.barganhe.haggle.Insults.ensure("", null);
            assertTrue(!insult.equals(insulted), insult);
            insulted = insult;
        }
    }

    @Test
    void onlyNewOrChosenLinesAreRecordedAgain() {
        String old = com.barganhe.speech.Recorded.files().get("Vai tomar no cu!");
        assertTrue(com.barganhe.speech.Recorded.bundled(old));
        assertTrue(com.barganhe.speech.Recorded.bundled(com.barganhe.speech.Recorded.files().get("Hmmm.")));
        assertTrue(!com.barganhe.speech.Recorded.bundled("fala que ainda não existe.wav"));
        assertEquals(List.of("Vai tomar no cu!"),
                List.copyOf(com.barganhe.speech.Recorded.matching("tomar no CU").keySet()));
        assertEquals(2, com.barganhe.speech.Recorded.matching("tomar no cu; hmmmm").size());
        assertTrue(com.barganhe.speech.Recorded.matching(" ; ").isEmpty());
    }

    @Test
    void villagersSpeakWithTheirRegionAccent() {
        var random = new java.util.Random(3);
        var region = com.barganhe.region.RegionalDialect.Region.PLAINS;
        int accented = 0;
        for (int i = 0; i < 200; i++) {
            String line = Lines.pick(Lines.Situation.NEUTRO, region, random);
            assertTrue(!com.barganhe.speech.Recorded.parts(line).isEmpty(), line);
            if (!Lines.Situation.NEUTRO.variants.contains(line)) accented++;
        }
        assertTrue(accented > 100, "" + accented);
        String speech = "Ô, Zé! " + Lines.Situation.NEUTRO.variants.get(0) + " Sô! Vai tomar no cu!";
        assertEquals(List.of("Ô, Zé!", Lines.Situation.NEUTRO.variants.get(0), "Sô!", "Vai tomar no cu!"),
                com.barganhe.speech.Recorded.parts(speech));
        // bordão ainda sem gravação: toca o resto
        assertTrue(com.barganhe.speech.Recorded.load(speech, null) != null);
    }

    @Test
    void refusingToBuyIsUnderstood() {
        for (String no : List.of("não", "não, obrigado", "agora não")) {
            assertEquals(Request.NAO_QUER, IntentClassifier.classify(no, List.of(), false, true, false).request(), no);
        }
        assertEquals(Request.NAO_QUER,
                IntentClassifier.classify("não quero comprar nada", List.of(), false, false, false).request());
        assertEquals(Request.QUER, IntentClassifier.classify("quero sim", List.of(), false, true, false).request());
        assertEquals(Request.NENHUM, IntentClassifier.classify("não", List.of(), false, false, false).request());
        assertEquals(Request.NENHUM,
                IntentClassifier.classify("não quero comprar caro assim", List.of(), false, true, false).request());
        assertTrue(Lines.isOffer("Villager: Uai! " + Lines.Situation.OFERTA.variants.get(0)));
    }

    @Test
    void offlineUnderstandsMoreWaysOfSaying() {
        var expected = java.util.Map.ofEntries(
                java.util.Map.entry("faz mais em conta", Topic.PEDIDO_DESCONTO),
                java.util.Map.entry("me dá um descunto", Topic.PEDIDO_DESCONTO),
                java.util.Map.entry("conta uma piado", Topic.PIADA),
                java.util.Map.entry("será que vai chover", Topic.CLIMA),
                java.util.Map.entry("qual a novidade", Topic.NOVIDADE),
                java.util.Map.entry("quer ser meu amigo", Topic.AMIZADE),
                java.util.Map.entry("onde fica o rio", Topic.LUGAR),
                java.util.Map.entry("quem inventou a roda", Topic.PERGUNTA),
                java.util.Map.entry("azul elefante janela", Topic.NENHUM));
        expected.forEach((speech, topic) -> assertEquals(topic,
                IntentClassifier.classify(speech, List.of(), false, false).topic(), speech));
        assertEquals(Request.QUER,
                IntentClassifier.classify("quero comprar", List.of(), false, false).request());
        assertEquals(Request.NAO_QUER,
                IntentClassifier.classify("não quero comprar", List.of(), false, false).request());
    }

    @Test
    void otherVoskGuessesAreUsedOnlyWhenHarmless() {
        assertEquals(List.of("um", "dois"), VoiceModel.texts(
                "{\"alternatives\":[{\"text\":\" um\"},{\"text\":\"\"},{\"text\":\"dois\"}]}"));
        assertEquals(List.of("um"), VoiceModel.texts("{\"text\":\"um\"}"));
    }

    @Test
    void withoutGenerationOnlyRecordedLinesArePicked() {
        var random = new java.util.Random(5);
        String only = Lines.Situation.NEUTRO.variants.get(2);
        try {
            Lines.onlyVoiced(only::equals);
            for (int i = 0; i < 20; i++) assertEquals(only, Lines.pick(Lines.Situation.NEUTRO, null, random));
            assertTrue(!Lines.hasVoice(Lines.Situation.PERGUNTA));
            assertTrue(Lines.Situation.PERGUNTA.variants.contains(Lines.pick(Lines.Situation.PERGUNTA, null, random)));
        } finally {
            Lines.onlyVoiced(line -> true);
        }
    }

    @Test
    void cheapTradesStillGetDiscount() {
        assertEquals(-1, HaggleRules.priceDiff(3, -5));
        assertEquals(0, HaggleRules.priceDiff(1, 5));
    }

    @Test
    void threatsNeverChangeThePrice() {
        var open = new HaggleRules.Deal(10, 1, 1);
        assertEquals(open, rules.apply(open, Mood.AMEACADO, 1));
        assertEquals(open, rules.apply(open, Mood.ASSALTO, 1));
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
        // Ameaça não muda o preço, qualquer que seja a honra.
        assertEquals(0, rules.apply(HaggleRules.Deal.NONE, Mood.AMEACADO, 1, -100).percent());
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

    @Test
    void aiLevelsDecideHowMuchTheGeminiWrites() {
        org.junit.jupiter.api.Assertions.assertTrue(com.barganhe.ai.AiLevel.offline("auto", false));
        org.junit.jupiter.api.Assertions.assertFalse(com.barganhe.ai.AiLevel.offline("ia_mais", false));
        org.junit.jupiter.api.Assertions.assertFalse(com.barganhe.ai.AiLevel.offline("ia_total", false));
        org.junit.jupiter.api.Assertions.assertTrue(com.barganhe.ai.AiLevel.offline("offline", true));
        for (var level : com.barganhe.ai.AiLevel.values()) {
            var context = new NegotiationBrain.VillagerContext("farmer", "alegre", List.of("x"), 0, 5, List.of(), "pt",
                    false, "", 0, false, false, RegionalDialect.Region.PLAINS, true, level, null);
            String prompt = GeminiJson.systemPrompt(context);
            org.junit.jupiter.api.Assertions.assertEquals(level == com.barganhe.ai.AiLevel.ECONOMICA,
                    prompt.contains("Para economizar"));
            org.junit.jupiter.api.Assertions.assertFalse(prompt.contains("AGORA é diferente"));
            org.junit.jupiter.api.Assertions.assertTrue(
                    GeminiJson.systemPrompt(context.about("venda 100% feita")).contains("venda 100% feita"));
        }
    }

    @Test
    void routinesFollowTheProfession() {
        var jobs = new java.util.HashSet<com.barganhe.routine.RoutinePlan.Job>();
        for (long time = 2000; time < 9000; time += 1400) {
            jobs.add(com.barganhe.routine.RoutinePlan.of("fisherman", time, 7));
            assertEquals(com.barganhe.routine.RoutinePlan.Job.NADA,
                    com.barganhe.routine.RoutinePlan.of("nitwit", time, 7));
        }
        assertTrue(jobs.contains(com.barganhe.routine.RoutinePlan.Job.PESCA));
        assertTrue(jobs.contains(com.barganhe.routine.RoutinePlan.Job.BANCA));
    }

    @Test
    void marketStallsAreFoundButNotLampPosts() {
        var world = new java.util.HashMap<String, com.barganhe.routine.Stalls.Cell>();
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) world.put(x + ",0," + z, com.barganhe.routine.Stalls.Cell.CHAO);
        }
        for (int x = 0; x <= 2; x++) {
            for (int z = 0; z <= 2; z++) world.put(x + ",3," + z, com.barganhe.routine.Stalls.Cell.TETO);
        }
        for (int x : new int[] {0, 2}) {
            for (int z : new int[] {0, 2}) {
                world.put(x + ",1," + z, com.barganhe.routine.Stalls.Cell.CERCA);
                world.put(x + ",2," + z, com.barganhe.routine.Stalls.Cell.CERCA);
            }
        }
        // Poste de luz: um bloco de lã sobre uma cerca.
        world.put("-6,1,-6", com.barganhe.routine.Stalls.Cell.CERCA);
        world.put("-6,2,-6", com.barganhe.routine.Stalls.Cell.CERCA);
        world.put("-6,3,-6", com.barganhe.routine.Stalls.Cell.TETO);
        var found = com.barganhe.routine.Stalls.find((x, y, z) -> world.getOrDefault(x + "," + y + "," + z,
                com.barganhe.routine.Stalls.Cell.LIVRE), -10, 10, 0, 6, -10, 10);
        assertEquals(List.of(new com.barganhe.routine.Stalls.Spot(1, 1, 1)), found);
    }
}
