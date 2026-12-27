package com.barganhe.region;

import com.barganhe.haggle.Charm;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O jogador finge ser da região para enganar os villagers da taiga e da neve. */
public final class Disguise {
    public enum Event { NADA, ENGANOU, DESMASCARADO }

    /** O que o villager já ouviu deste jogador hoje. */
    public record State(Set<String> words, boolean fooled, boolean busted) {
        public static final State NONE = new State(Set.of(), false, false);

        public String write() {
            return fooled + ";" + busted + ";" + String.join(",", words);
        }

        public static State read(String text) {
            String[] p = text.split(";", -1);
            if (p.length < 3) return NONE;
            Set<String> words = p[2].isEmpty() ? Set.of() : new LinkedHashSet<>(Arrays.asList(p[2].split(",")));
            return new State(words, Boolean.parseBoolean(p[0]), Boolean.parseBoolean(p[1]));
        }
    }

    public record Result(State state, Event event) {}

    // "che" e "tche": o reconhecimento offline nem sempre ouve o "t".
    private static final Pattern LOCAL = Pattern.compile(
            "\\b(bah|ba meu|tche|che|pia|guri|guria|mas capaz|barbaridade|tri legal|bagual|chimarrao)\\b");
    private static final Pattern DECLARES = Pattern.compile(
            "(?<!nao )\\b(sou gaucho|sou gaucha|sou daqui|sou do sul|sou da regiao|nasci aqui|sou serrano)\\b");
    private static final Pattern OUTSIDER = Pattern.compile("\\b(oxente|oxe|uai|mermao|rensga|arretado|visse)\\b");

    public static Result hear(State state, String speech) {
        if (state.busted()) return new Result(state, Event.NADA);
        String text = Charm.normalize(speech);
        if (OUTSIDER.matcher(text).find()) { // sotaque de fora entrega a farsa
            boolean caught = state.fooled() || !state.words().isEmpty();
            return caught ? new Result(new State(Set.of(), false, true), Event.DESMASCARADO) : new Result(state, Event.NADA);
        }
        Set<String> words = new LinkedHashSet<>(state.words());
        if (DECLARES.matcher(text).find()) { // dizer que é daqui vale por dois
            words.add("declarou");
            words.add("daqui");
        }
        for (Matcher m = LOCAL.matcher(text); m.find(); ) words.add(m.group(1).replace("che", "tche").replace("ttche", "tche"));
        boolean fooled = state.fooled() || words.size() >= 2;
        return new Result(new State(words, fooled, false), fooled && !state.fooled() ? Event.ENGANOU : Event.NADA);
    }

    private Disguise() {}
}
