package com.barganhe;

import com.barganhe.ai.AiLevel;
import com.barganhe.haggle.HaggleRules;
import java.util.Locale;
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
    public static final ModConfigSpec.BooleanValue ROBBERY;
    public static final ModConfigSpec.IntValue ATTACK_FLEE_CHANCE;
    public static final ModConfigSpec.IntValue MIC_THRESHOLD;
    public static final ModConfigSpec.ConfigValue<String> VOICE_PROVIDER;
    public static final ModConfigSpec.ConfigValue<String> FISH_API_KEY;
    public static final ModConfigSpec.ConfigValue<String> FISH_MODEL;
    public static final ModConfigSpec.ConfigValue<String> FISH_VOICE;
    public static final ModConfigSpec.ConfigValue<String> FISH_LANGUAGE;
    public static final ModConfigSpec.ConfigValue<String> FISH_LATENCY;
    public static final ModConfigSpec.BooleanValue HONOR_ENABLED;
    public static final ModConfigSpec.IntValue HONOR_CREDIT_MIN;
    public static final ModConfigSpec.IntValue HONOR_RAID_GAIN;
    public static final ModConfigSpec.IntValue HONOR_PAY_DEBT_GAIN;
    public static final ModConfigSpec.IntValue HONOR_TRADE_GAIN;
    public static final ModConfigSpec.IntValue HONOR_HOSTILE_AT;
    public static final ModConfigSpec.IntValue HONOR_HIT_LOSS;
    public static final ModConfigSpec.IntValue HONOR_MONSTER_KILL_GAIN;
    public static final ModConfigSpec.IntValue HONOR_THREAT_LOSS;
    public static final ModConfigSpec.IntValue HONOR_ROBBERY_LOSS;
    public static final ModConfigSpec.IntValue HONOR_VILLAGER_KILL_LOSS;
    public static final ModConfigSpec.IntValue HONOR_TRADE_CAP;
    public static final ModConfigSpec.IntValue HONOR_MONSTER_CAP;
    public static final ModConfigSpec.IntValue HONOR_RAID_CAP;
    public static final ModConfigSpec.IntValue HONOR_PILLAGER_GAIN;
    public static final ModConfigSpec.IntValue HONOR_PILLAGER_CAP;
    public static final ModConfigSpec.IntValue CREDIT_DAYS;
    public static final ModConfigSpec.IntValue HONOR_DEFAULT_LOSS;
    public static final ModConfigSpec.BooleanValue CANNED_LINES;
    public static final ModConfigSpec.ConfigValue<String> MODE;
    public static final ModConfigSpec.BooleanValue CLEAN_CHAT;
    public static final ModConfigSpec.BooleanValue SUBTITLES;
    public static final ModConfigSpec.BooleanValue SHOW_ORIGIN;
    public static final ModConfigSpec.BooleanValue SWEARING;
    public static final ModConfigSpec.BooleanValue TALK_ON_TRADE;
    public static final ModConfigSpec.BooleanValue ROUTINES;
    public static final ModConfigSpec.BooleanValue OTHER_COINS;
    public static final ModConfigSpec.BooleanValue MODEL_DOWNLOAD;
    public static final ModConfigSpec.BooleanValue OFFLINE_MAKE_VOICE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("geral");
        MODE = b.comment("auto = usa a IA se houver chave do Gemini, senão offline; ia = IA com falas prontas para economizar;",
                "ia_mais = quase tudo IA, só oi e despedida gravados; ia_total = 100% IA; offline.").define("modo", "auto");
        CLEAN_CHAT = b.comment("Nada do mod vai para o chat: só conversa iniciada e finalizada,",
                "na barra de ação.").define("chat_limpo", false);
        SUBTITLES = b.comment("Legenda do villager na barra de ação, junto com a voz.").define("legendas", true);
        SHOW_ORIGIN = b.comment("Mostra no chat se cada frase do villager é da IA ou pré-pronta.",
                "Vale mesmo com o chat limpo.").define("mostrar_origem", false);
        SWEARING = b.comment("Villagers falam palavrão com honra baixa ou depois de agressão ou assalto.")
                .define("palavroes", true);
        TALK_ON_TRADE = b.comment("Abrir a tela de trocas já inicia a conversa (o microfone passa a ser ouvido).")
                .define("conversar_ao_trocar", true);
        ROUTINES = b.comment("Villagers trabalham de verdade: lavoura, pesca, tosquia, barraca de vendas e ofício.")
                .define("rotinas", true);
        b.pop().push("offline");
        MODEL_DOWNLOAD = b.comment("Baixa o modelo de reconhecimento de voz (cerca de 31 MB) no primeiro uso.",
                "Para instalar à mão, extraia o modelo em config/barganhe/vosk.").define("baixar_modelo", true);
        OFFLINE_MAKE_VOICE = b.comment("No modo offline, gera uma vez o áudio das falas que faltam (se houver chave",
                "de voz). false = só usa o que já está guardado.").define("gerar_voz", true);
        b.pop().push("gemini");
        API_KEY = b.comment("Chave gratuita criada em https://aistudio.google.com/apikey",
                "Se ficar vazia, o mod usa a variável de ambiente GEMINI_API_KEY.",
                "Não compartilhe este arquivo.").define("chave", "");
        CHAT_MODEL = b.comment("Modelo que ouve e responde.").define("modelo", "gemini-3.5-flash-lite");
        TTS_MODEL = b.comment("Modelo que gera a voz (quando o provedor é gemini).").define("modelo_voz", "gemini-3.8-flash-lite-tts");
        LANGUAGE = b.comment("Idioma das respostas.").define("idioma", "português do Brasil");
        VOICE_REPLY = b.comment("false = só legenda (gasta menos o limite gratuito).").define("resposta_em_voz", true);
        b.pop().push("barganha");
        MAX_DISCOUNT = b.comment("Desconto máximo, em %.").defineInRange("desconto_maximo", 30, 0, 90);
        MAX_MARKUP = b.comment("Aumento máximo, em %.").defineInRange("aumento_maximo", 50, 0, 200);
        STEP = b.comment("Variação máxima por fala, em %.").defineInRange("variacao_por_fala", 10, 0, 100);
        ROUNDS_PER_DAY = b.comment("Falas que podem mudar o preço, por jogador, por villager, por dia do jogo.")
                .defineInRange("rodadas_por_dia", 5, 1, 100);
        OTHER_COINS = b.comment("Mostra as vendas também com preço em ferro, ouro ou pepitas de ouro.")
                .define("outras_moedas", true);
        ROBBERY = b.comment("Num assalto armado o villager pode entregar tudo antes de fugir (1 vez por dia).")
                .define("permitir_assalto", true);
        ATTACK_FLEE_CHANCE = b.comment("Chance, em %, de o villager entrar em pânico e fugir depois de ser atacado por um jogador.")
                .defineInRange("chance_fuga_ataque", 80, 0, 100);
        b.pop().push("microfone");
        MIC_THRESHOLD = b.comment("Volume mínimo para contar como voz. Aumente se o villager ouve ruído;",
                "diminua se ele não te ouve.").defineInRange("volume_minimo", 350, 0, 20000);
        b.pop().push("voz");
        VOICE_PROVIDER = b.comment("Provedor da voz do villager: fish, gemini ou nenhum.",
                "Se fish estiver sem chave, usa o Gemini como reserva.").define("provedor", "fish");
        CANNED_LINES = b.comment("Usa falas prontas nos momentos previsíveis e guarda o áudio delas",
                "em config/barganhe/falas, para gastar menos IA.").define("falas_prontas", true);
        b.push("fish");
        FISH_API_KEY = b.comment("Chave da API do Fish Audio (https://fish.audio).",
                "Se ficar vazia, o mod usa a variável de ambiente FISH_API_KEY.",
                "Não compartilhe este arquivo.").define("chave", "");
        FISH_MODEL = b.comment("Modelo do Fish Audio.").define("modelo", "s2.1-pro");
        FISH_VOICE = b.comment("ID da voz (reference_id) do Fish Audio.")
                .define("voz", "f187d692f3084983b2ba767e5eecaecd");
        FISH_LANGUAGE = b.comment("Idioma para normalização do Fish Audio (ex.: pt). Vazio = automático.")
                .define("idioma", "pt");
        FISH_LATENCY = b.comment("Latência do Fish Audio: low, balanced ou normal.")
                .define("latencia", "balanced");
        b.pop().pop().push("honra");
        HONOR_ENABLED = b.comment("Ativa o sistema de honra (preços, fiado e notificações).")
                .define("ativada", true);
        HONOR_CREDIT_MIN = b.comment("Honra mínima para o villager oferecer fiado.")
                .defineInRange("minima_fiado", 40, -100, 100);
        HONOR_RAID_GAIN = b.comment("Honra ganha ao matar um invasor durante uma raid na vila.")
                .defineInRange("ganho_raid", 5, 1, 50);
        HONOR_PAY_DEBT_GAIN = b.comment("Honra ganha ao pagar um fiado.")
                .defineInRange("ganho_pagar_fiado", 10, 1, 50);
        HONOR_TRADE_GAIN = b.comment("Honra ganha ao concluir uma troca normal com um villager.")
                .defineInRange("ganho_troca", 2, 0, 50);
        HONOR_HOSTILE_AT = b.comment("Com honra menor ou igual a este valor, os villagers fogem do jogador e alertam os golems.")
                .defineInRange("limiar_hostil", -60, -100, 100);
        HONOR_HIT_LOSS = b.comment("Honra perdida ao bater em um villager sem matá-lo.")
                .defineInRange("perda_bater", 5, 0, 50);
        HONOR_MONSTER_KILL_GAIN = b.comment("Honra ganha ao matar um monstro perto de villagers.")
                .defineInRange("ganho_matar_monstro", 2, 0, 50);
        HONOR_THREAT_LOSS = b.comment("Honra perdida ao ameaçar um villager.")
                .defineInRange("perda_ameaca", 8, 0, 50);
        HONOR_ROBBERY_LOSS = b.comment("Honra perdida ao assaltar um villager.")
                .defineInRange("perda_assalto", 25, 0, 100);
        HONOR_VILLAGER_KILL_LOSS = b.comment("Honra perdida ao matar um villager.")
                .defineInRange("perda_matar_villager", 40, 0, 100);
        HONOR_TRADE_CAP = b.comment("Máximo de honra ganha com trocas por dia do jogo.")
                .defineInRange("limite_trocas_dia", 6, 0, 100);
        HONOR_MONSTER_CAP = b.comment("Máximo de honra ganha matando monstros por dia do jogo.")
                .defineInRange("limite_monstros_dia", 10, 0, 100);
        HONOR_RAID_CAP = b.comment("Máximo de honra ganha em raids por dia do jogo.")
                .defineInRange("limite_raid_dia", 30, 0, 200);
        HONOR_PILLAGER_GAIN = b.comment("Honra ganha ao matar um saqueador (pillager ou outro illager).")
                .defineInRange("ganho_saqueador", 3, 0, 50);
        HONOR_PILLAGER_CAP = b.comment("Máximo de honra ganha matando saqueadores por dia do jogo.")
                .defineInRange("limite_saqueador_dia", 15, 0, 100);
        CREDIT_DAYS = b.comment("Dias do jogo para pagar o fiado.")
                .defineInRange("prazo_fiado_dias", 3, 1, 100);
        HONOR_DEFAULT_LOSS = b.comment("Honra perdida (uma vez) ao atrasar o fiado.")
                .defineInRange("perda_calote", 15, 0, 100);
        b.pop();
        SPEC = b.build();
    }

    public static String apiKey() {
        String key = API_KEY.get().trim();
        if (!key.isEmpty()) return key;
        String env = System.getenv("GEMINI_API_KEY");
        return env == null ? "" : env.trim();
    }

    public static boolean offline() {
        return AiLevel.offline(MODE.get(), !apiKey().isEmpty());
    }

    public static AiLevel aiLevel() {
        return offline() ? AiLevel.ECONOMICA : AiLevel.of(MODE.get());
    }

    public static String fishApiKey() {
        String key = FISH_API_KEY.get().trim();
        if (!key.isEmpty()) return key;
        String env = System.getenv("FISH_API_KEY");
        return env == null ? "" : env.trim();
    }

    public static String voiceProvider() {
        return VOICE_PROVIDER.get().trim().toLowerCase(Locale.ROOT);
    }

    public static HaggleRules rules() {
        return new HaggleRules(MAX_DISCOUNT.get(), MAX_MARKUP.get(), STEP.get(), ROUNDS_PER_DAY.get());
    }

    private Config() {}
}
