package com.barganhe;

import com.barganhe.haggle.HaggleRules;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<String> API_KEY;
    public static final ModConfigSpec.ConfigValue<String> CHAT_MODEL;
    public static final ModConfigSpec.ConfigValue<String> TTS_MODEL;
    public static final ModConfigSpec.ConfigValue<String> LANGUAGE;
    public static final ModConfigSpec.BooleanValue VOICE_REPLY;
    public static final ModConfigSpec.IntValue MAX_DISCOUNT;
    public static final ModConfigSpec.IntValue MAX_MARKUP;
    public static final ModConfigSpec.IntValue STEP;
    public static final ModConfigSpec.IntValue ROUNDS_PER_DAY;
    public static final ModConfigSpec.IntValue THREAT_DISCOUNT;
    public static final ModConfigSpec.BooleanValue ROBBERY;
    public static final ModConfigSpec.IntValue GOLEM_CHANCE;
    public static final ModConfigSpec.IntValue MIC_THRESHOLD;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("gemini");
        API_KEY = b.comment("Chave gratuita criada em https://aistudio.google.com/apikey",
                "Se ficar vazia, o mod usa a variável de ambiente GEMINI_API_KEY.",
                "Não compartilhe este arquivo.").define("chave", "");
        CHAT_MODEL = b.comment("Modelo que ouve e responde.").define("modelo", "gemini-3.5-flash-lite");
        TTS_MODEL = b.comment("Modelo que gera a voz.").define("modelo_voz", "gemini-3.8-flash-lite-tts");
        LANGUAGE = b.comment("Idioma das respostas.").define("idioma", "português do Brasil");
        VOICE_REPLY = b.comment("false = só legenda (gasta menos do limite gratuito).").define("resposta_em_voz", true);
        b.pop().push("barganha");
        MAX_DISCOUNT = b.comment("Desconto máximo, em %.").defineInRange("desconto_maximo", 30, 0, 90);
        MAX_MARKUP = b.comment("Aumento máximo, em %.").defineInRange("aumento_maximo", 50, 0, 200);
        STEP = b.comment("Variação máxima por fala, em %.").defineInRange("variacao_por_fala", 10, 0, 100);
        ROUNDS_PER_DAY = b.comment("Falas que podem mudar o preço, por jogador, por villager, por dia do jogo.")
                .defineInRange("rodadas_por_dia", 5, 1, 100);
        THREAT_DISCOUNT = b.comment("Desconto quando o villager é ameaçado, em %.")
                .defineInRange("desconto_por_ameaca", 50, 0, 90);
        ROBBERY = b.comment("Um assalto com arma comum ou forte faz o villager entregar itens (1 vez por dia).")
                .define("permitir_assalto", true);
        GOLEM_CHANCE = b.comment("Chance, em %, de o villager fugir para o golem quando ameaçado com arma comum.")
                .defineInRange("chance_golem_ameaca", 35, 0, 100);
        b.pop().push("microfone");
        MIC_THRESHOLD = b.comment("Volume mínimo para contar como voz. Aumente se o villager ouve ruído;",
                "diminua se ele não te ouve.").defineInRange("volume_minimo", 350, 0, 20000);
        b.pop();
        SPEC = b.build();
    }

    public static String apiKey() {
        String key = API_KEY.get().trim();
        if (!key.isEmpty()) return key;
        String env = System.getenv("GEMINI_API_KEY");
        return env == null ? "" : env.trim();
    }

    public static HaggleRules rules() {
        return new HaggleRules(MAX_DISCOUNT.get(), MAX_MARKUP.get(), STEP.get(), ROUNDS_PER_DAY.get(), THREAT_DISCOUNT.get());
    }

    private Config() {}
}
