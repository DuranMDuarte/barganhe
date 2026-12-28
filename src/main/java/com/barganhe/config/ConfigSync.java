package com.barganhe.config;

import com.barganhe.Config;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Locale;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.ConfigValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

/** Converte as configurações para/de JSON (sincronização com o menu no jogo). */
public final class ConfigSync {
    public record Result(boolean ok, String message) {}

    private static final List<String> PROVIDERS = List.of("fish", "gemini", "nenhum");
    private static final List<String> LATENCIES = List.of("low", "balanced", "normal");

    public static JsonObject snapshot(boolean canEdit) {
        JsonObject o = new JsonObject();
        o.addProperty("pode_editar", canEdit);
        o.addProperty("gemini.tem_chave", !Config.apiKey().isEmpty());
        o.addProperty("gemini.modelo", Config.CHAT_MODEL.get());
        o.addProperty("gemini.modelo_voz", Config.TTS_MODEL.get());
        o.addProperty("gemini.idioma", Config.LANGUAGE.get());
        o.addProperty("gemini.resposta_em_voz", Config.VOICE_REPLY.get());

        o.addProperty("barganha.desconto_maximo", Config.MAX_DISCOUNT.get());
        o.addProperty("barganha.aumento_maximo", Config.MAX_MARKUP.get());
        o.addProperty("barganha.variacao_por_fala", Config.STEP.get());
        o.addProperty("barganha.rodadas_por_dia", Config.ROUNDS_PER_DAY.get());
        o.addProperty("barganha.permitir_assalto", Config.ROBBERY.get());
        o.addProperty("barganha.chance_fuga_ataque", Config.ATTACK_FLEE_CHANCE.get());
        o.addProperty("microfone.volume_minimo", Config.MIC_THRESHOLD.get());

        o.addProperty("voz.provedor", Config.VOICE_PROVIDER.get());
        o.addProperty("voz.fish.tem_chave", !Config.fishApiKey().isEmpty());
        o.addProperty("voz.fish.modelo", Config.FISH_MODEL.get());
        o.addProperty("voz.fish.voz", Config.FISH_VOICE.get());
        o.addProperty("voz.fish.idioma", Config.FISH_LANGUAGE.get());
        o.addProperty("voz.fish.latencia", Config.FISH_LATENCY.get());

        o.addProperty("honra.ativada", Config.HONOR_ENABLED.get());
        o.addProperty("honra.minima_fiado", Config.HONOR_CREDIT_MIN.get());
        o.addProperty("honra.ganho_raid", Config.HONOR_RAID_GAIN.get());
        o.addProperty("honra.ganho_pagar_fiado", Config.HONOR_PAY_DEBT_GAIN.get());
        o.addProperty("honra.ganho_troca", Config.HONOR_TRADE_GAIN.get());
        o.addProperty("honra.limiar_hostil", Config.HONOR_HOSTILE_AT.get());
        o.addProperty("honra.perda_bater", Config.HONOR_HIT_LOSS.get());
        o.addProperty("honra.ganho_matar_monstro", Config.HONOR_MONSTER_KILL_GAIN.get());
        o.addProperty("honra.perda_ameaca", Config.HONOR_THREAT_LOSS.get());
        o.addProperty("honra.perda_assalto", Config.HONOR_ROBBERY_LOSS.get());
        o.addProperty("honra.perda_matar_villager", Config.HONOR_VILLAGER_KILL_LOSS.get());
        o.addProperty("geral.modo", Config.MODE.get());
        o.addProperty("geral.rotinas", Config.ROUTINES.get());
        o.addProperty("geral.chat_limpo", Config.CLEAN_CHAT.get());
        o.addProperty("geral.palavroes", Config.SWEARING.get());
        o.addProperty("geral.conversar_ao_trocar", Config.TALK_ON_TRADE.get());
        o.addProperty("barganha.outras_moedas", Config.OTHER_COINS.get());
        o.addProperty("geral.legendas", Config.SUBTITLES.get());
        o.addProperty("geral.mostrar_origem", Config.SHOW_ORIGIN.get());
        o.addProperty("offline.gerar_voz", Config.OFFLINE_MAKE_VOICE.get());
        o.addProperty("voz.falas_prontas", Config.CANNED_LINES.get());
        o.addProperty("honra.limite_trocas_dia", Config.HONOR_TRADE_CAP.get());
        o.addProperty("honra.limite_monstros_dia", Config.HONOR_MONSTER_CAP.get());
        o.addProperty("honra.limite_raid_dia", Config.HONOR_RAID_CAP.get());
        o.addProperty("honra.ganho_saqueador", Config.HONOR_PILLAGER_GAIN.get());
        o.addProperty("honra.limite_saqueador_dia", Config.HONOR_PILLAGER_CAP.get());
        o.addProperty("honra.prazo_fiado_dias", Config.CREDIT_DAYS.get());
        o.addProperty("honra.perda_calote", Config.HONOR_DEFAULT_LOSS.get());
        return o;
    }

    public static Result apply(JsonObject o) {
        secret(o, "gemini.chave", Config.API_KEY);
        if (parseBool(o, "gemini.limpar_chave", false)) Config.API_KEY.set("");
        text(o, "gemini.modelo", 100, Config.CHAT_MODEL);
        text(o, "gemini.modelo_voz", 100, Config.TTS_MODEL);
        text(o, "gemini.idioma", 60, Config.LANGUAGE);
        applyBool(o, "gemini.resposta_em_voz", Config.VOICE_REPLY);

        intVal(o, "barganha.desconto_maximo", 0, 90, Config.MAX_DISCOUNT);
        intVal(o, "barganha.aumento_maximo", 0, 200, Config.MAX_MARKUP);
        intVal(o, "barganha.variacao_por_fala", 0, 100, Config.STEP);
        intVal(o, "barganha.rodadas_por_dia", 1, 100, Config.ROUNDS_PER_DAY);
        applyBool(o, "barganha.permitir_assalto", Config.ROBBERY);
        intVal(o, "barganha.chance_fuga_ataque", 0, 100, Config.ATTACK_FLEE_CHANCE);
        intVal(o, "microfone.volume_minimo", 0, 20000, Config.MIC_THRESHOLD);

        choice(o, "voz.provedor", PROVIDERS, Config.VOICE_PROVIDER);
        secret(o, "voz.fish.chave", Config.FISH_API_KEY);
        if (parseBool(o, "voz.fish.limpar_chave", false)) Config.FISH_API_KEY.set("");
        text(o, "voz.fish.modelo", 100, Config.FISH_MODEL);
        optionalText(o, "voz.fish.voz", 200, Config.FISH_VOICE);
        optionalText(o, "voz.fish.idioma", 35, Config.FISH_LANGUAGE);
        choice(o, "voz.fish.latencia", LATENCIES, Config.FISH_LATENCY);

        applyBool(o, "honra.ativada", Config.HONOR_ENABLED);
        intVal(o, "honra.minima_fiado", -100, 100, Config.HONOR_CREDIT_MIN);
        intVal(o, "honra.ganho_raid", 1, 50, Config.HONOR_RAID_GAIN);
        intVal(o, "honra.ganho_pagar_fiado", 1, 50, Config.HONOR_PAY_DEBT_GAIN);
        intVal(o, "honra.ganho_troca", 0, 50, Config.HONOR_TRADE_GAIN);
        intVal(o, "honra.limiar_hostil", -100, 100, Config.HONOR_HOSTILE_AT);
        intVal(o, "honra.perda_bater", 0, 50, Config.HONOR_HIT_LOSS);
        intVal(o, "honra.ganho_matar_monstro", 0, 50, Config.HONOR_MONSTER_KILL_GAIN);
        intVal(o, "honra.perda_ameaca", 0, 50, Config.HONOR_THREAT_LOSS);
        intVal(o, "honra.perda_assalto", 0, 100, Config.HONOR_ROBBERY_LOSS);
        intVal(o, "honra.perda_matar_villager", 0, 100, Config.HONOR_VILLAGER_KILL_LOSS);

        choice(o, "geral.modo", List.of("auto", "ia", "ia_mais", "ia_total", "offline"), Config.MODE);
        applyBool(o, "geral.rotinas", Config.ROUTINES);
        applyBool(o, "geral.chat_limpo", Config.CLEAN_CHAT);
        applyBool(o, "geral.palavroes", Config.SWEARING);
        applyBool(o, "geral.conversar_ao_trocar", Config.TALK_ON_TRADE);
        applyBool(o, "barganha.outras_moedas", Config.OTHER_COINS);
        applyBool(o, "geral.legendas", Config.SUBTITLES);
        applyBool(o, "geral.mostrar_origem", Config.SHOW_ORIGIN);
        applyBool(o, "offline.gerar_voz", Config.OFFLINE_MAKE_VOICE);
        applyBool(o, "voz.falas_prontas", Config.CANNED_LINES);
        intVal(o, "honra.limite_trocas_dia", 0, 100, Config.HONOR_TRADE_CAP);
        intVal(o, "honra.limite_monstros_dia", 0, 100, Config.HONOR_MONSTER_CAP);
        intVal(o, "honra.limite_raid_dia", 0, 200, Config.HONOR_RAID_CAP);
        intVal(o, "honra.ganho_saqueador", 0, 50, Config.HONOR_PILLAGER_GAIN);
        intVal(o, "honra.limite_saqueador_dia", 0, 100, Config.HONOR_PILLAGER_CAP);
        intVal(o, "honra.prazo_fiado_dias", 1, 100, Config.CREDIT_DAYS);
        intVal(o, "honra.perda_calote", 0, 100, Config.HONOR_DEFAULT_LOSS);

        Config.SPEC.save();
        return new Result(true, "Configurações salvas.");
    }

    private static String str(JsonObject o, String key) {
        if (!o.has(key) || !o.get(key).isJsonPrimitive()) return null;
        return o.get(key).getAsString().trim();
    }

    private static void secret(JsonObject o, String key, ConfigValue<String> target) {
        String value = str(o, key);
        if (value != null && !value.isEmpty() && value.length() <= 512) target.set(value);
    }

    private static void text(JsonObject o, String key, int maxLength, ConfigValue<String> target) {
        String value = str(o, key);
        if (value != null && !value.isEmpty()) target.set(value.length() > maxLength ? value.substring(0, maxLength) : value);
    }

    /** Igual a text, mas aceita string vazia (ex.: idioma automático do Fish Audio). */
    private static void optionalText(JsonObject o, String key, int maxLength, ConfigValue<String> target) {
        String value = str(o, key);
        if (value == null) return;
        target.set(value.length() > maxLength ? value.substring(0, maxLength) : value);
    }

    private static void choice(JsonObject o, String key, List<String> allowed, ConfigValue<String> target) {
        String value = str(o, key);
        if (value == null) return;
        value = value.toLowerCase(Locale.ROOT);
        if (allowed.contains(value)) target.set(value);
    }

    private static void applyBool(JsonObject o, String key, BooleanValue target) {
        Boolean value = parseBool(o, key, null);
        if (value != null) target.set(value);
    }

    private static boolean parseBool(JsonObject o, String key, boolean fallback) {
        Boolean value = parseBool(o, key, (Boolean) null);
        return value == null ? fallback : value;
    }

    private static Boolean parseBool(JsonObject o, String key, Boolean fallback) {
        String value = str(o, key);
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        return fallback;
    }

    private static void intVal(JsonObject o, String key, int min, int max, IntValue target) {
        String value = str(o, key);
        if (value == null || value.isEmpty()) return;
        try {
            int parsed = Integer.parseInt(value);
            target.set(Math.max(min, Math.min(max, parsed)));
        } catch (NumberFormatException ignored) {}
    }

    private ConfigSync() {}
}
