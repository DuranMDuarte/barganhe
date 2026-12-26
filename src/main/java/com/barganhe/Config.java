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
        return new HaggleRules(MAX_DISCOUNT.get(), MAX_MARKUP.get(), STEP.get(), ROUNDS_PER_DAY.get());
    }

    private Config() {}
}
