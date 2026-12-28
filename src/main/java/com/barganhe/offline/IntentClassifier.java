package com.barganhe.offline;

import com.barganhe.haggle.Mood;
import com.barganhe.haggle.Request;
import com.barganhe.speech.Topic;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Entende a fala sem IA, por palavras e expressões. Sem dependência do Minecraft. */
public final class IntentClassifier {
    public record Intent(Mood mood, Request request, int item, Topic topic) {}

    private static final Pattern ROBBERY = words("assalto", "passa tudo", "passe tudo", "maos ao alto",
            "me da tudo", "me de tudo", "isso e um roubo de verdade", "vou te roubar", "vou roubar", "perdeu perdeu",
            "a bolsa ou a vida", "entrega tudo", "entregue tudo");
    private static final Pattern NOT_ROBBERY = words("nao e um assalto", "nao e assalto", "nao vou te roubar");
    private static final Pattern THREAT = words("vou te matar", "te mato", "vou te bater", "vou bater em voce",
            "vou te quebrar", "te arrebento", "vai apanhar", "vai se arrepender", "ou voce abaixa", "ou eu",
            "se nao abaixar", "senao eu", "vou queimar", "vou destruir", "quer morrer", "cuidado comigo",
            "olha a espada", "vai sobrar pra voce");
    private static final Pattern PAY = words("vim pagar", "quero pagar", "pagar o fiado", "pagar fiado",
            "pagar a divida", "pagar minha divida", "pagar o que devo", "quitar", "acertar a conta",
            "aqui esta o pagamento", "vou pagar o que devo", "toma o que te devo");
    private static final Pattern CREDIT = words("fiado", "pago depois", "depois eu pago", "eu pago depois",
            "pagar depois", "no caderninho", "me fia", "pendura", "pagar amanha", "pago amanha");
    private static final Pattern BYE = words("ja vou", "ate breve", "to indo", "vou nessa", "boa noite pra voce", "inte",
            "tchau", "ate mais", "ate logo", "ate a proxima", "adeus",
            "vou embora", "vou indo", "falou valeu", "fui nessa");
    private static final Pattern INSULT = words("idiota", "burro", "burra", "imbecil", "otario", "otaria",
            "lixo", "inutil", "feio", "feia", "trouxa", "babaca", "safado", "ladrao", "pilantra", "vagabundo",
            "merda", "bosta", "narigudo", "estupido", "palhaco", "desgracado", "nojento");
    private static final Pattern IRRITATING = words("abaixa logo", "anda logo", "agora mesmo", "deixa de ser",
            "pao duro", "mao de vaca", "so um centavo", "de graca", "nao vale nada");
    private static final Pattern BULK = words("vou levar muito", "vou levar varios", "vou levar bastante",
            "compro muito", "compro varios", "compro bastante", "comprar muito", "comprar varios",
            "comprar bastante", "levar tudo que", "sempre compro", "sou cliente", "cliente fiel", "compro mais",
            "levo mais", "volto sempre", "em quantidade");
    private static final Pattern STORY = words("sou pobre", "estou pobre", "sem dinheiro", "pouco dinheiro",
            "minha familia", "meus filhos", "passando fome", "estou com fome", "perdi tudo", "preciso muito",
            "me ajuda", "me ajude", "dificuldade", "um creeper explodiu");
    private static final Pattern DISCOUNT = words("mais em conta", "em conta", "promocao", "baixa o preco", "abaixa o preco", "baixa ai", "ajuda no preco", "faz um agrado", "da um jeito", "pode ser menos", "por menos",
            "desconto", "mais barato", "abaixa", "abaixar", "faz por menos",
            "faz um preco", "preco melhor", "melhora o preco", "negociar", "camarada", "uma forca",
            "diminui o preco", "quebra essa");
    private static final Pattern EXPENSIVE = words("salgado", "puxado", "preco alto", "muito dinheiro",
            "caro", "cara demais", "carissimo", "que roubo", "um roubo",
            "absurdo");
    private static final Pattern PRAISE = words("massa", "show", "top", "muito bom", "muito boa", "legal", "bacana", "arrasou", "caprichado",
            "bonito", "bonita", "lindo", "linda", "o melhor", "a melhor",
            "gostei", "parabens", "excelente", "otimo", "otima", "maravilha", "incrivel", "gente boa",
            "simpatico", "simpatica", "adoro sua", "adorei", "belo trabalho");
    private static final Pattern THANKS = words("brigado", "brigada", "muito grato", "gratidao",
            "obrigado", "obrigada", "valeu", "agradeco");
    private static final Pattern GREETING = words("fala ai", "beleza", "e ae", "alo", "hello", "bao",
            "oi", "ola", "bom dia", "boa tarde", "boa noite", "eai",
            "e ai", "salve", "opa");
    private static final Pattern HOW = words("como voce ta", "como ta", "tudo certo", "tudo joia", "ta bem", "tranquilo", "suave", "como vao as coisas",
            "tudo bem", "tudo bom", "como vai", "como voce esta", "como esta");
    private static final Pattern WHO = words("qual seu nome", "qual o seu nome", "quem e tu",
            "quem e voce", "quem voce e", "seu nome", "como voce se chama");
    private static final Pattern STOCK = words("o que que tem", "quero ver", "me mostra", "ta vendendo o que", "vende o que", "o que tem pra vender", "as ofertas",
            "o que voce vende", "o que vende", "o que tem", "tem o que",
            "quais produtos", "o que voce tem", "mostra as coisas");
    private static final Pattern PRICE = words("quanto que ta", "quanto fica", "quanto ce cobra", "quanto voce cobra", "qual o valor",
            "quanto custa", "quanto e", "qual o preco", "quanto que e",
            "quanto ta", "quanto sai");

    private static final Pattern SORRY = words("desculpa", "desculpe", "desculpas", "foi mal", "perdao",
            "me perdoa", "me perdoe", "sinto muito", "nao foi por querer", "nao foi minha intencao");
    private static final Pattern WHY_ANGRY = Pattern.compile("\\b(por ?que|pq|pra que)\\b.*\\b(xing\\w*|nervos[oa]"
            + "|brav[oa]|irritad[oa]|put[oa]|raiva|estressad[oa]|gross[oa]|grosseria|mal educad[oa])\\b"
            + "|\\b(para de (me )?xingar|que bicho te mordeu|o que (foi que )?eu (te )?fiz|(voce )?(ta|esta) "
            + "(tao )?(nervos[oa]|brav[oa]|irritad[oa]|estressad[oa]|com raiva))\\b");

    private static final Pattern REFUSE = words("nao (quero|vou) (comprar|trocar|levar|nada|fazer (nenhuma )?trocas?)",
            "nao quero nao", "so (estou |to |tava |estava )?(olhando|de passagem|passando)",
            "nao (estou|to) interessad[oa]", "sem interesse");
    /** Só valem como resposta à pergunta "vai querer comprar?". */
    private static final Pattern NO = Pattern.compile("(nao|nem|nada|negativo|hoje nao|agora nao)"
            + "( quero| obrigad[oa]| valeu| nada| nao| por enquanto| mesmo| hoje| agora)*");
    private static final Pattern YES = Pattern.compile("^(sim|quero|vou querer|claro|bora|vamos|pode ser|com certeza"
            + "|aham|demorou)\\b.*");
    private static final Pattern HAGGLING = words("desconto", "abaixa", "abaixar", "barato", "caro");

    /** Perguntas e cantadas que têm resposta própria. A ordem resolve quando cabem duas. */
    private static final Object[][] CHAT = {
            {Topic.ORIENTACAO, words("gay", "viado", "bicha", "lesbica", "bissexual", "hetero", "gosta de homem",
                    "gosta de mulher")},
            {Topic.PAQUERA, words("gostoso", "gostosa", "te amo", "amo voce", "casa comigo", "casar comigo",
                    "namora comigo", "namorar comigo", "quer namorar", "um beijo", "beijinho", "sair comigo",
                    "fica comigo", "ficar comigo", "apaixonado por voce", "apaixonada por voce", "meu crush",
                    "que gato voce", "coisa linda", "solteiro", "solteira")},
            {Topic.CASADO, words("casado", "casada", "tem esposa", "tem marido", "tem namorada", "tem namorado",
                    "tem filhos", "voce tem familia")},
            {Topic.AMIZADE, words("ser meu amigo", "ser minha amiga", "somos amigos", "quer ser amigo")},
            {Topic.IDADE, words("quantos anos", "sua idade", "que idade")},
            {Topic.NARIZ, words("nariz", "narigao")},
            {Topic.BRACOS, words("bracos cruzados", "braco cruzado", "descruza", "seus bracos")},
            {Topic.ROBO, words("robo", "inteligencia artificial", "voce e uma ia", "voce e real",
                    "voce e de verdade", "npc", "programado")},
            {Topic.PIADA, words("piada", "me faz rir", "algo engracado")},
            {Topic.ESMERALDA, words("por que esmeralda", "porque esmeralda", "gosta de esmeralda",
                    "tanta esmeralda", "serve esmeralda")},
            {Topic.MEDO, words("tem medo", "medo de que", "zumbi", "zumbis", "creeper", "creepers", "saqueador")},
            {Topic.GOLEM, words("golem")},
            {Topic.FUTEBOL, words("futebol", "que time", "qual time", "torce para", "torce pra")},
            {Topic.POLITICA, words("politica", "eleicao", "presidente", "em quem voce vota")},
            {Topic.COMIDA, words("comida favorita", "gosta de comer", "o que voce come", "voce come")},
            {Topic.SONHO, words("seu sonho", "voce sonha", "quer ser quando")},
            {Topic.MORADIA, words("onde voce mora", "onde mora", "sua casa")},
            {Topic.CLIMA, words("chuva", "chovendo", "vai chover", "o tempo ta", "o tempo esta", "que calor",
                    "que frio", "sol forte")},
            {Topic.DIA, words("como foi seu dia", "como ta o dia", "como esta o dia", "seu dia")},
            {Topic.TRABALHO, words("seu trabalho", "voce trabalha", "o que voce faz", "sua profissao", "seu oficio")},
            {Topic.NOVIDADE, words("novidade", "novidades", "o que conta", "fofoca", "aconteceu alguma coisa",
                    "me conta uma historia")},
            {Topic.LUGAR, words("onde estou", "que lugar e esse", "que vila e essa", "onde fica", "como chego")}};

    private static final Pattern WANT_TRADE = words("(quero|queria|vou) (comprar|trocar|negociar|fazer (uma )?troca)");
    private static final Pattern QUESTION = Pattern.compile("^(o que|oque|que|por que|porque|pq|onde|quando|quem|qual"
            + "|quanto|como|sera que|voce (sabe|acha|gosta|tem|ja|conhece|pode|consegue|quer|viu))\\b.*");
    /** Palavras que o reconhecimento costuma errar por uma letra. */
    private static final String[] VOCABULARY = {"desconto", "barato", "abaixa", "desculpa", "piada", "casado",
            "nariz", "esmeralda", "fiado", "tchau", "obrigado", "bonito", "golem", "vende", "custa", "solteiro",
            "namorar", "comprar", "trocar", "novidade", "trabalho", "chover", "amigo", "preco"};

    /** Mercadoria em português e o trecho do nome interno que ela procura. */
    private static final String[][] ITEMS = {
            {"pao", "bread"}, {"torta", "pumpkin_pie"}, {"biscoito", "cookie"}, {"maca", "apple"}, {"bolo", "cake"},
            {"cenoura", "golden_carrot"}, {"melancia", "glistering_melon"}, {"bacalhau", "cod"}, {"peixe", "cod"},
            {"salmao", "salmon"}, {"flecha", "arrow"}, {"arco", "=bow"}, {"besta", "crossbow"}, {"espada", "_sword"},
            {"machado", "_axe"}, {"picareta", "_pickaxe"}, {"enxada", "_hoe"}, {"pa", "_shovel"},
            {"capacete", "_helmet"}, {"peitoral", "_chestplate"}, {"armadura", "_chestplate"},
            {"calca", "_leggings"}, {"perneira", "_leggings"}, {"bota", "_boots"}, {"escudo", "shield"},
            {"sino", "bell"}, {"livro", "book"}, {"estante", "bookshelf"}, {"vidro", "glass"},
            {"lanterna", "lantern"}, {"tinta", "_dye"}, {"corante", "_dye"}, {"la", "_wool"}, {"tapete", "carpet"},
            {"cama", "_bed"}, {"quadro", "painting"}, {"pintura", "painting"}, {"bandeira", "banner"},
            {"mapa", "map"}, {"bussola", "compass"}, {"relogio", "clock"}, {"etiqueta", "name_tag"},
            {"perola", "ender_pearl"}, {"redstone", "redstone"}, {"lapis", "lapis"}, {"luminosa", "glowstone"},
            {"experiencia", "experience_bottle"}, {"sela", "saddle"}, {"couro", "leather"}, {"tijolo", "brick"},
            {"quartzo", "quartz"}, {"terracota", "terracotta"}, {"porco", "porkchop"}, {"frango", "chicken"},
            {"ensopado", "stew"}, {"vara", "fishing_rod"}, {"tesoura", "shears"}, {"fogueira", "campfire"},
            {"balde", "bucket"}};

    private static final String[][] MATERIALS = {
            {"ferro", "iron"}, {"diamante", "diamond"}, {"pedra", "stone"}, {"ouro", "gold"}, {"couro", "leather"},
            {"malha", "chainmail"}, {"encantado", "enchanted"}};

    /**
     * @param results nomes internos das mercadorias, na ordem das trocas.
     * @param askedWhichItem o villager acabou de perguntar qual mercadoria fiar.
     * @param repeated o jogador repetiu a fala anterior.
     */
    public static Intent classify(String speech, List<String> results, boolean askedWhichItem, boolean repeated) {
        return classify(speech, results, askedWhichItem, false, repeated);
    }

    /** Entendeu alguma coisa além de "disse algo"? */
    public static boolean recognized(Intent intent) {
        return intent.mood() != Mood.NEUTRO || intent.request() != Request.NENHUM
                || intent.topic() != Topic.NENHUM && intent.topic() != Topic.NAO_ENTENDI
                && intent.topic() != Topic.PERGUNTA;
    }

    /** Briga e crime não se deduzem de um palpite. */
    public static boolean hostile(Intent intent) {
        return intent.mood() == Mood.ASSALTO || intent.mood() == Mood.AMEACADO || intent.mood() == Mood.OFENDIDO
                || intent.mood() == Mood.IRRITADO;
    }

    /** @param askedToBuy o villager acabou de perguntar se o jogador quer comprar. */
    public static Intent classify(String speech, List<String> results, boolean askedWhichItem, boolean askedToBuy,
                                  boolean repeated) {
        String text = normalize(speech);
        Intent exact = rules(text, results, askedWhichItem, askedToBuy, repeated);
        if (recognized(exact) || text.isEmpty()) return exact;
        Intent guess = rules(corrected(text), results, askedWhichItem, askedToBuy, false);
        if (recognized(guess) && !hostile(guess)) return guess;
        return QUESTION.matcher(text).matches() ? intent(Mood.NEUTRO, Topic.PERGUNTA) : exact;
    }

    /** Troca palavras a uma letra de distância de uma palavra conhecida. */
    static String corrected(String text) {
        String[] parts = text.split(" ");
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].length() < 4 || List.of(VOCABULARY).contains(parts[i])) continue;
            for (String known : VOCABULARY) {
                if (oneLetterApart(parts[i], known)) {
                    parts[i] = known;
                    break;
                }
            }
        }
        return String.join(" ", parts);
    }

    private static boolean oneLetterApart(String a, String b) {
        if (Math.abs(a.length() - b.length()) > 1) return false;
        int start = 0;
        while (start < a.length() && start < b.length() && a.charAt(start) == b.charAt(start)) start++;
        int endA = a.length(), endB = b.length();
        while (endA > start && endB > start && a.charAt(endA - 1) == b.charAt(endB - 1)) {
            endA--;
            endB--;
        }
        return endA - start <= 1 && endB - start <= 1;
    }

    private static Intent rules(String text, List<String> results, boolean askedWhichItem, boolean askedToBuy,
                                boolean repeated) {
        if (text.isEmpty()) return intent(Mood.NEUTRO, Topic.NAO_ENTENDI);
        if (has(ROBBERY, text) && !has(NOT_ROBBERY, text)) return intent(Mood.ASSALTO, Topic.NENHUM);
        if (has(THREAT, text)) return intent(Mood.AMEACADO, Topic.NENHUM);
        if (has(PAY, text)) return new Intent(Mood.NEUTRO, Request.PAGAR, 0, Topic.NENHUM);
        int item = item(text, results);
        if (has(CREDIT, text) || askedWhichItem && item > 0) {
            return new Intent(Mood.NEUTRO, Request.FIADO, item, Topic.NENHUM);
        }
        if (has(WHY_ANGRY, text)) return intent(Mood.NEUTRO, Topic.PORQUE_BRAVO);
        if (has(SORRY, text) && !has(DISCOUNT, text)) return intent(Mood.NEUTRO, Topic.DESCULPA);
        if (has(INSULT, text)) return intent(Mood.OFENDIDO, Topic.NENHUM);
        if (has(BYE, text)) return new Intent(Mood.NEUTRO, Request.TCHAU, 0, Topic.NENHUM);
        if (!has(HAGGLING, text) && (has(REFUSE, text) || askedToBuy && NO.matcher(text).matches())) {
            return new Intent(Mood.NEUTRO, Request.NAO_QUER, 0, Topic.NENHUM);
        }
        if (askedToBuy && !has(HAGGLING, text) && YES.matcher(text).matches()) {
            return new Intent(Mood.NEUTRO, Request.QUER, 0, Topic.NENHUM);
        }
        if (repeated) return intent(Mood.NEUTRO, Topic.REPETIDO);
        if (has(IRRITATING, text)) return intent(Mood.IRRITADO, Topic.NENHUM);
        if (has(BULK, text)) return intent(Mood.CONVENCIDO, Topic.COMPRA_GRANDE);
        if (has(STORY, text)) return intent(Mood.AGRADADO, Topic.HISTORIA);
        if (has(DISCOUNT, text)) return intent(Mood.AGRADADO, Topic.PEDIDO_DESCONTO);
        for (Object[] chat : CHAT) {
            if (has((Pattern) chat[1], text)) return intent(Mood.NEUTRO, (Topic) chat[0]);
        }
        if (has(WANT_TRADE, text) && !text.startsWith("nao")) return new Intent(Mood.NEUTRO, Request.QUER, 0, Topic.NENHUM);
        if (has(EXPENSIVE, text)) return intent(Mood.NEUTRO, Topic.RECLAMACAO);
        if (has(STOCK, text)) return intent(Mood.NEUTRO, Topic.ESTOQUE);
        if (has(PRICE, text)) return intent(Mood.NEUTRO, Topic.PRECO);
        if (has(PRAISE, text)) return intent(Mood.AGRADADO, Topic.ELOGIO);
        if (has(WHO, text)) return intent(Mood.NEUTRO, Topic.QUEM_E);
        if (has(HOW, text)) return intent(Mood.NEUTRO, Topic.COMO_VAI);
        if (has(THANKS, text)) return intent(Mood.NEUTRO, Topic.AGRADECIMENTO);
        if (has(GREETING, text)) return intent(Mood.NEUTRO, Topic.CUMPRIMENTO);
        return intent(Mood.NEUTRO, Topic.NENHUM);
    }

    /** Número (1 em diante) da troca cuja mercadoria o jogador citou, ou 0. */
    static int item(String text, List<String> results) {
        int best = 0, bestScore = 0;
        for (String[] entry : ITEMS) {
            if (!Pattern.compile("\\b" + entry[0] + "(s|es)?\\b").matcher(text).find()) continue;
            for (int i = 0; i < results.size(); i++) {
                String path = results.get(i);
                String key = entry[1];
                boolean match = key.startsWith("=") ? path.equals(key.substring(1)) : ("_" + path).contains(key)
                        || path.contains(key.startsWith("_") ? key : "_" + key) || path.startsWith(key);
                if (!match) continue;
                int score = 1;
                for (String[] material : MATERIALS) {
                    if (text.contains(material[0]) && path.contains(material[1])) score++;
                }
                if (score > bestScore) {
                    best = i + 1;
                    bestScore = score;
                }
            }
        }
        return best;
    }

    static String normalize(String text) {
        if (text == null) return "";
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[^a-z0-9]+", " ").trim();
    }

    private static Intent intent(Mood mood, Topic topic) {
        return new Intent(mood, Request.NENHUM, 0, topic);
    }

    private static boolean has(Pattern pattern, String text) {
        return pattern.matcher(text).find();
    }

    private static Pattern words(String... expressions) {
        return Pattern.compile("\\b(" + String.join("|", expressions) + ")\\b");
    }

    private IntentClassifier() {}
}
