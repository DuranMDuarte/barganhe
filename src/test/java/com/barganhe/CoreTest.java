package com.barganhe;

import static org.junit.jupiter.api.Assertions.*;

import com.barganhe.ai.GeminiJson;
import com.barganhe.ai.NegotiationBrain;
import com.barganhe.audio.Audio;
import com.barganhe.audio.SpeechBuffer;
import com.barganhe.haggle.HaggleRules;
import com.barganhe.haggle.Intimidation;
import com.barganhe.haggle.Weapon;
import com.barganhe.haggle.Mood;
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
        var context = new NegotiationBrain.VillagerContext("farmer", "alegre", List.of("x"), -10, 2, List.of(), "pt", false, "arma");
        String body = GeminiJson.chatRequest(context, new NegotiationBrain.PlayerLine(new byte[] {1, 2}, null)).toString();
        assertTrue(body.contains("inlineData"));
        assertTrue(body.contains("desconto de 10%"));
        var reply = GeminiJson.parseChat("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":"
                + "\"{\\\"ouvido\\\":\\\"oi\\\",\\\"resposta\\\":\\\"Hmm.\\\",\\\"humor\\\":\\\"IRRITADO\\\"}\"}]}}]}");
        assertEquals("Hmm.", reply.speech());
        assertEquals(Mood.IRRITADO, reply.mood());
    }

    @Test
    void speechResponse() {
        String data = Base64.getEncoder().encodeToString(Audio.toWav(new short[] {5, -5}, 24000));
        Audio.Pcm pcm = GeminiJson.parseSpeech("{\"steps\":[{\"type\":\"model_output\",\"content\":"
                + "[{\"type\":\"audio\",\"data\":\"" + data + "\"}]}]}");
        assertArrayEquals(new short[] {5, -5}, pcm.samples());
    }
}
