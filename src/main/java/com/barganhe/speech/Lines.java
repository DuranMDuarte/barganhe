package com.barganhe.speech;

import com.barganhe.region.RegionalDialect;
import java.util.List;
import java.util.Random;

/**
 * Falas prontas para momentos previsíveis. A IA não precisa escrevê-las e o áudio de cada
 * uma é gerado uma vez só e guardado. Os textos não citam itens nem números, para repetirem.
 */
public final class Lines {

    public enum Situation {
        SAUDACAO("Opa, chegue mais. O que vai querer hoje?", "Olá! Dê uma olhada nas minhas mercadorias.",
                "Pois não? Hoje tem coisa boa.", "Bom te ver. Vamos negociar?"),
        SAUDACAO_BAIXA_HONRA("Você de novo? Fala logo e vaza.", "Estou de olho em você. O que quer?",
                "Nem pense em gracinha. Diga.", "Cliente é cliente, mas eu não confio em você."),
        SAUDACAO_FORASTEIRO("Forasteiro. Diga o que quer e siga caminho.", "Não te conheço. Fala.",
                "Gente de fora paga o preço de fora."),
        NEUTRO("Hum. E o que mais?", "Sei. Vai levar alguma coisa?", "Certo. Pode falar.", "Estou ouvindo."),
        AGRADADO("Está bem, faço um precinho melhor.", "Como você pediu com jeito, eu abaixo um pouco.",
                "Fechado, dou um descontinho.", "Vá lá, hoje estou de bom humor."),
        CONVENCIDO("Gostei da conversa. Você ganhou um desconto!", "Essa me convenceu. Abaixo o preço.",
                "Negócio bom para os dois. Feito!", "Você sabe negociar, hein? Fechado."),
        IRRITADO("Assim você me irrita. O preço subiu.", "Chega de insistir. Ficou mais caro.",
                "Não abusa da minha paciência."),
        OFENDIDO("Me respeite! Agora vai pagar mais caro.", "Que boca suja! O preço subiu.",
                "Ofendeu, pagou. Ficou mais caro."),
        FECHADO("Por hoje o preço está fechado.", "Já conversamos demais. Volte amanhã.",
                "Não mexo mais no preço hoje."),
        AMEACA_CEDE("Calma, calma! Eu abaixo o preço!", "Não precisa disso! Faço mais barato!",
                "Tá bom, tá bom! Leva mais em conta!"),
        AMEACA_RECUSA("Você acha que me assusta? Não abaixo nada.", "Com isso aí? Nem vem.",
                "Não tenho medo de você."),
        ASSALTO("Socorro! Não me machuque!", "É um assalto! Socorro!", "Calma! Socorro, alguém me ajude!"),
        FIADO_DADO("Vou confiar em você. Leve agora e pague depois.", "Pode levar fiado, mas não me esqueça.",
                "Anotei no caderninho. Não demore a pagar."),
        FIADO_SEM_HONRA("Fiado? Para você, não.", "Ainda não confio tanto em você.", "Só à vista, meu caro."),
        FIADO_FORASTEIRO("Fiado para forasteiro? Nunca.", "Gente de fora paga na hora."),
        FIADO_DIVIDA_ABERTA("Primeiro pague o que já deve.", "Você ainda está no meu caderninho. Pague antes."),
        FIADO_SEM_ESTOQUE("Disso eu não tenho para fiar agora.", "Estou sem estoque para fiado."),
        FIADO_QUAL("Fiado de quê? Diga o que você quer levar.", "Posso fiar. Qual mercadoria você quer?"),
        PAGO("Conta paga! Gente honesta assim dá gosto.", "Recebido. Risquei do caderninho.",
                "Obrigado por cumprir a palavra."),
        PAGAR_SEM_ITENS("Está faltando coisa aí. Traga tudo.", "Isso não paga a dívida. Volte com o resto."),
        PAGAR_SEM_DIVIDA("Você não me deve nada.", "Não tem nada seu no meu caderninho."),
        COBRANCA("Seu fiado está atrasado! Pague antes de pedir qualquer coisa.",
                "Cadê o meu pagamento? O prazo já passou.", "Sem desconto para caloteiro. Pague o que deve."),
        DESPEDIDA("Até mais. Volte sempre.", "Vai com calma por aí.", "Falou! Até a próxima.");

        public final List<String> variants;

        Situation(String... variants) {
            this.variants = List.of(variants);
        }
    }

    public static String pick(Situation situation, RegionalDialect.Region region, Random random) {
        String line = situation.variants.get(random.nextInt(situation.variants.size()));
        String prefix = region == null ? "" : switch (region) {
            case JUNGLE -> "Égua";
            case DESERT -> "Oxente";
            case SAVANNA -> "Rensga";
            case PLAINS -> "Uai";
            case TAIGA -> "Bah";
            default -> "";
        };
        return prefix.isEmpty() || random.nextBoolean() ? line : prefix + "! " + line;
    }

    private Lines() {}
}
