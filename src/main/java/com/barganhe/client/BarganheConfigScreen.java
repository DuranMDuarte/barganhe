package com.barganhe.client;

import com.barganhe.config.ConfigSync;
import com.barganhe.network.ConfigRequestPayload;
import com.barganhe.network.ConfigUpdatePayload;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** Menu de configurações do mod dentro do jogo. */
public final class BarganheConfigScreen extends Screen {
    private enum Kind { TEXT, SECRET, INT, BOOL, CYCLE }

    private record FieldDef(String key, String label, Kind kind, int min, int max, List<String> options) {
        static FieldDef text(String key, String label) {
            return new FieldDef(key, label, Kind.TEXT, 0, 0, List.of());
        }

        static FieldDef secret(String key, String label) {
            return new FieldDef(key, label, Kind.SECRET, 0, 0, List.of());
        }

        static FieldDef integer(String key, String label, int min, int max) {
            return new FieldDef(key, label, Kind.INT, min, max, List.of());
        }

        static FieldDef bool(String key, String label) {
            return new FieldDef(key, label, Kind.BOOL, 0, 0, List.of());
        }

        static FieldDef cycle(String key, String label, List<String> options) {
            return new FieldDef(key, label, Kind.CYCLE, 0, 0, options);
        }
    }

    private record Tab(String title, List<FieldDef> fields) {}

    private static final List<Tab> TABS = List.of(
            new Tab("Geral", List.of(
                    FieldDef.cycle("geral.modo", "Modo", List.of("auto", "ia", "ia_mais", "ia_total", "offline")),
                    FieldDef.bool("geral.rotinas", "Rotinas dos villagers"),
                    FieldDef.bool("geral.chat_limpo", "Chat limpo"),
                    FieldDef.bool("geral.palavroes", "Palavrões"),
                    FieldDef.bool("geral.conversar_ao_trocar", "Conversar ao abrir trocas"),
                    FieldDef.bool("geral.legendas", "Legendas com a voz"),
                    FieldDef.bool("geral.mostrar_origem", "Mostrar IA ou pré-pronta"),
                    FieldDef.secret("gemini.chave", "Chave do Gemini"),
                    FieldDef.text("gemini.modelo", "Modelo do chat"),
                    FieldDef.text("gemini.idioma", "Idioma"),
                    FieldDef.bool("gemini.resposta_em_voz", "Resposta em voz"),
                    FieldDef.cycle("voz.provedor", "Provedor de voz", List.of("fish", "gemini", "nenhum"))
            )),
            new Tab("Barganha", List.of(
                    FieldDef.integer("barganha.desconto_maximo", "Desconto máximo (%)", 0, 90),
                    FieldDef.integer("barganha.aumento_maximo", "Aumento máximo (%)", 0, 200),
                    FieldDef.integer("barganha.variacao_por_fala", "Variação por fala (%)", 0, 100),
                    FieldDef.integer("barganha.rodadas_por_dia", "Falas por dia", 1, 100),
                    FieldDef.bool("barganha.permitir_assalto", "Permitir assalto"),
                    FieldDef.bool("barganha.outras_moedas", "Vender por ferro e ouro"),
                    FieldDef.integer("barganha.chance_fuga_ataque", "Fugir após ataque (%)", 0, 100)
            )),
            new Tab("Voz", List.of(
                    FieldDef.bool("voz.falas_prontas", "Falas prontas (economiza)"),
                    FieldDef.bool("offline.gerar_voz", "Offline: gerar voz nova"),
                    FieldDef.text("gemini.modelo_voz", "Modelo de voz Gemini"),
                    FieldDef.integer("microfone.volume_minimo", "Volume mínimo do microfone", 0, 20000),
                    FieldDef.secret("voz.fish.chave", "Chave do Fish Audio"),
                    FieldDef.text("voz.fish.modelo", "Modelo Fish Audio"),
                    FieldDef.text("voz.fish.voz", "Voz Fish Audio (ID)"),
                    FieldDef.text("voz.fish.idioma", "Idioma Fish Audio"),
                    FieldDef.cycle("voz.fish.latencia", "Latência Fish Audio", List.of("low", "balanced", "normal"))
            )),
            new Tab("Honra", List.of(
                    FieldDef.bool("honra.ativada", "Sistema de honra"),
                    FieldDef.integer("honra.minima_fiado", "Honra mínima p/ fiado", -100, 100),
                    FieldDef.integer("honra.ganho_raid", "Honra ao defender raid", 1, 50),
                    FieldDef.integer("honra.ganho_pagar_fiado", "Honra ao pagar fiado", 1, 50),
                    FieldDef.integer("honra.ganho_troca", "Honra por troca", 0, 50),
                    FieldDef.integer("honra.limiar_hostil", "Hostil se honra <= ", -100, 100),
                    FieldDef.integer("honra.perda_ameaca", "Perda ao ameaçar", 0, 50),
                    FieldDef.integer("honra.perda_assalto", "Perda ao assaltar", 0, 100),
                    FieldDef.integer("honra.perda_matar_villager", "Perda ao matar villager", 0, 100)
            )),
            new Tab("Limites", List.of(
                    FieldDef.integer("honra.limite_trocas_dia", "Teto diário: trocas", 0, 100),
                    FieldDef.integer("honra.limite_monstros_dia", "Teto diário: monstros", 0, 100),
                    FieldDef.integer("honra.limite_raid_dia", "Teto diário: raids", 0, 200),
                    FieldDef.integer("honra.ganho_saqueador", "Ganho: saqueador", 0, 50),
                    FieldDef.integer("honra.limite_saqueador_dia", "Teto diário: saqueadores", 0, 100),
                    FieldDef.integer("honra.prazo_fiado_dias", "Prazo do fiado (dias)", 1, 100),
                    FieldDef.integer("honra.perda_calote", "Perda por atraso", 0, 100)
            ))
    );

    private final Screen parent;
    private final Map<String, String> values = new LinkedHashMap<>();
    private final Map<String, EditBox> editBoxes = new LinkedHashMap<>();
    private final Set<String> clearedSecrets = new HashSet<>();
    private JsonObject snapshot;
    private boolean editable;
    private boolean hasGeminiKey;
    private boolean hasFishKey;
    private boolean requested;
    private String status = "";
    private boolean statusError;
    private int currentTab;

    public BarganheConfigScreen(Screen parent) {
        super(Component.literal("Configurações do Barganhe"));
        this.parent = parent;
    }

    private boolean connectionHasChannel() {
        return minecraft != null && minecraft.getConnection() != null
                && NetworkRegistry.hasChannel(minecraft.getConnection(), ConfigRequestPayload.TYPE.id());
    }

    @Override
    protected void init() {
        super.init();
        if (snapshot == null) {
            if (minecraft != null && minecraft.getConnection() != null) {
                if (connectionHasChannel()) {
                    if (!requested) {
                        requested = true;
                        status = "Carregando...";
                        PacketDistributor.sendToServer(ConfigRequestPayload.INSTANCE);
                    }
                } else {
                    readSnapshot(ConfigSync.snapshot(false));
                    status = "O servidor não tem o mod Barganhe.";
                    statusError = true;
                }
            } else {
                readSnapshot(ConfigSync.snapshot(true));
            }
        }
        buildWidgets();
    }

    private static List<FieldDef> allFields() {
        List<FieldDef> all = new ArrayList<>();
        for (Tab tab : TABS) all.addAll(tab.fields());
        return all;
    }

    private void readSnapshot(JsonObject json) {
        snapshot = json;
        editable = json.has("pode_editar") && json.get("pode_editar").getAsBoolean();
        hasGeminiKey = json.has("gemini.tem_chave") && json.get("gemini.tem_chave").getAsBoolean();
        hasFishKey = json.has("voz.fish.tem_chave") && json.get("voz.fish.tem_chave").getAsBoolean();
        values.clear();
        clearedSecrets.clear();
        for (FieldDef f : allFields()) {
            if (f.kind() == Kind.SECRET) {
                values.put(f.key(), "");
            } else if (json.has(f.key())) {
                values.put(f.key(), json.get(f.key()).getAsString());
            }
        }
    }

    /** Chamado quando o servidor envia a configuração atual. */
    public void applySnapshot(JsonObject json) {
        readSnapshot(json);
        status = "";
        statusError = false;
        rebuildView();
    }

    public void onSaveResult(boolean ok, String message) {
        status = message;
        statusError = !ok;
        if (ok) {
            if (minecraft != null) minecraft.setScreen(parent);
        }
    }

    private void rebuildView() {
        if (minecraft == null) return;
        this.clearWidgets();
        this.editBoxes.clear();
        buildWidgets();
    }

    private int bottomY() {
        return this.height - 26;
    }

    private int panelWidth() {
        return Math.min(360, this.width - 16);
    }

    private int panelLeft() {
        return (this.width - panelWidth()) / 2;
    }

    private int labelWidth() {
        return Math.min(150, panelWidth() / 2 - 4);
    }

    private int rowSpacing(int rows) {
        if (rows <= 0) return 21;
        return Math.min(21, Math.max(16, (bottomY() - 54) / rows));
    }

    private int rowStart(int rows) {
        return Math.max(50, Math.min(56, bottomY() - 6 - rows * rowSpacing(rows)));
    }

    private void buildWidgets() {
        int bottom = bottomY();
        if (snapshot == null) {
            addRenderableWidget(Button.builder(Component.literal("Voltar"), b -> onClose())
                    .bounds(width / 2 - 40, bottom, 80, 20).build());
            return;
        }
        int left = panelLeft();
        int tabW = Math.max(40, (panelWidth() - 6) / TABS.size());
        for (int i = 0; i < TABS.size(); i++) {
            final int index = i;
            String title = TABS.get(i).title();
            addRenderableWidget(Button.builder(Component.literal(title)
                    .withStyle(i == currentTab ? net.minecraft.ChatFormatting.YELLOW : net.minecraft.ChatFormatting.WHITE), b -> {
                currentTab = index;
                rebuildView();
            }).bounds(left + i * (tabW + 2), 28, tabW, 20).build());
        }

        Tab tab = TABS.get(currentTab);
        int spacing = rowSpacing(tab.fields().size());
        int startY = rowStart(tab.fields().size());
        int widgetX = left + labelWidth() + 8;
        int widgetW = panelWidth() - labelWidth() - 8;
        for (int i = 0; i < tab.fields().size(); i++) {
            FieldDef f = tab.fields().get(i);
            int y = startY + i * spacing;
            String value = values.getOrDefault(f.key(), "");
            switch (f.kind()) {
                case TEXT, SECRET, INT -> {
                    boolean secret = f.kind() == Kind.SECRET;
                    EditBox box = new EditBox(this.font, widgetX, y, secret ? widgetW - 54 : widgetW, 18,
                            Component.literal(f.label()));
                    box.setMaxLength(secret ? 512 : f.kind() == Kind.INT ? 6 : 200);
                    if (f.kind() == Kind.INT) {
                        box.setFilter(s -> s.isEmpty() || s.matches("-?\\d{0,5}"));
                    }
                    if (secret) {
                        boolean has = f.key().startsWith("gemini.") ? hasGeminiKey : hasFishKey;
                        box.setHint(Component.literal(has ? "Definida (digite para trocar)" : "Não definida"));
                    }
                    box.setValue(value);
                    box.setResponder(v -> {
                        values.put(f.key(), v);
                        if (secret && !v.trim().isEmpty()) clearedSecrets.remove(f.key());
                    });
                    box.setEditable(editable);
                    editBoxes.put(f.key(), box);
                    addRenderableWidget(box);
                    if (secret) {
                        Button clear = Button.builder(Component.literal("Limpar"), btn -> {
                            box.setValue("");
                            values.put(f.key(), "");
                            clearedSecrets.add(f.key());
                        }).bounds(widgetX + widgetW - 50, y, 50, 18).build();
                        clear.active = editable;
                        addRenderableWidget(clear);
                    }
                }
                case BOOL -> {
                    Button b = Button.builder(Component.literal(Boolean.parseBoolean(value) ? "Sim" : "Não"), btn -> {
                        boolean now = !Boolean.parseBoolean(values.getOrDefault(f.key(), "false"));
                        values.put(f.key(), String.valueOf(now));
                        btn.setMessage(Component.literal(now ? "Sim" : "Não"));
                    }).bounds(widgetX, y, 70, 18).build();
                    b.active = editable;
                    addRenderableWidget(b);
                }
                case CYCLE -> {
                    List<String> options = f.options();
                    Button b = Button.builder(Component.literal(value.isEmpty() ? options.get(0) : value), btn -> {
                        String cur = values.getOrDefault(f.key(), options.get(0));
                        int index = options.indexOf(cur);
                        String next = options.get((index + 1) % options.size());
                        values.put(f.key(), next);
                        btn.setMessage(Component.literal(next));
                    }).bounds(widgetX, y, 100, 18).build();
                    b.active = editable;
                    addRenderableWidget(b);
                }
            }
        }

        Button save = Button.builder(Component.literal("Salvar"), b -> save()).bounds(width / 2 - 88, bottom, 84, 20).build();
        save.active = editable;
        addRenderableWidget(save);
        addRenderableWidget(Button.builder(Component.literal("Voltar"), b -> onClose())
                .bounds(width / 2 + 4, bottom, 84, 20).build());
    }

    private void save() {
        if (snapshot == null) return;
        JsonObject request = new JsonObject();
        for (FieldDef f : allFields()) {
            String value = values.getOrDefault(f.key(), "");
            if (f.kind() == Kind.SECRET) {
                if (!value.trim().isEmpty()) {
                    request.addProperty(f.key(), value.trim());
                } else if (clearedSecrets.contains(f.key())) {
                    request.addProperty(f.key().substring(0, f.key().lastIndexOf('.')) + ".limpar_chave", "true");
                }
            } else {
                request.addProperty(f.key(), value);
            }
        }
        if (connectionHasChannel()) {
            status = "Salvando...";
            statusError = false;
            PacketDistributor.sendToServer(new ConfigUpdatePayload(request.toString()));
        } else if (minecraft != null && minecraft.getConnection() != null) {
            status = "O servidor não tem o mod Barganhe.";
            statusError = true;
        } else {
            ConfigSync.Result result = ConfigSync.apply(request);
            if (result.ok()) {
                if (minecraft != null) minecraft.setScreen(parent);
            } else {
                status = result.message();
                statusError = true;
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int center = this.width / 2;
        graphics.drawCenteredString(this.font, this.title, center, 10, 0xFFFFFFFF);
        if (snapshot != null) {
            int left = panelLeft();
            int labelWidth = labelWidth();
            Tab tab = TABS.get(currentTab);
            int spacing = rowSpacing(tab.fields().size());
            int startY = rowStart(tab.fields().size());
            for (int i = 0; i < tab.fields().size(); i++) {
                FieldDef f = tab.fields().get(i);
                String label = this.font.plainSubstrByWidth(f.label(), labelWidth - 4);
                graphics.drawString(this.font, label, left, startY + i * spacing + 5, 0xFFE0E0E0, false);
            }
            if (!editable && status.isEmpty()) {
                graphics.drawCenteredString(this.font, "Somente leitura (precisa ser operador)", center, bottomY() - 12, 0xFFFFAA00);
            } else if (!status.isEmpty()) {
                graphics.drawCenteredString(this.font, status, center, bottomY() - 12,
                        statusError ? 0xFFFF6666 : 0xFFCCCCCC);
            }
        } else if (!status.isEmpty()) {
            graphics.drawCenteredString(this.font, status, center, bottomY() - 12, 0xFFCCCCCC);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}
