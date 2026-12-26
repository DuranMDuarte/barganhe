package com.barganhe.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Notificações de honra no estilo GTA/RDR: painel deslizante com ícone e símbolo de +/-. */
public final class NotificationHud {
    private static final class Notice {
        final int delta, newHonor;
        final String reason, tier;
        final boolean tierChanged;
        final long start;

        Notice(int delta, int newHonor, String reason, String tier, boolean tierChanged) {
            this.delta = delta;
            this.newHonor = newHonor;
            this.reason = reason;
            this.tier = tier;
            this.tierChanged = tierChanged;
            this.start = System.currentTimeMillis();
        }
    }

    private static final List<Notice> NOTICES = new ArrayList<>();
    private static final long SLIDE_IN = 250L;
    private static final long HOLD = 3200L;
    private static final long SLIDE_OUT = 350L;
    private static final long TOTAL = SLIDE_IN + HOLD + SLIDE_OUT;
    private static final int PANEL_W = 224;
    private static final int PANEL_H = 46;
    private static final int MARGIN = 10;
    private static final int GAP = 4;

    private static final String[] STAR = {
            ".....XX.....",
            ".....XX.....",
            "....XXXX....",
            "XXXXXXXXXXXX",
            ".XXXXXXXXXX.",
            "..XXXXXXXX..",
            "...XXXXXX...",
            "..XXXXXXXX..",
            "..XXX..XXX..",
            ".XXX....XXX.",
            ".X........X."
    };
    private static final String[] SKULL = {
            "..XXXXXXXX..",
            ".XXXXXXXXXX.",
            "XXXXXXXXXXXX",
            "XXXXXXXXXXXX",
            "XX..XXXX..XX",
            "XX..XXXX..XX",
            "XXXXX..XXXXX",
            ".XXXXXXXXXX.",
            "..XX.XX.XX..",
            "..XX.XX.XX..",
            "..XXXXXXXX.."
    };

    public static void add(int delta, int newHonor, String reason, String tier, boolean tierChanged) {
        synchronized (NOTICES) {
            NOTICES.add(0, new Notice(delta, newHonor, reason, tier, tierChanged));
            while (NOTICES.size() > 6) NOTICES.remove(NOTICES.size() - 1);
        }
    }

    public static void render(GuiGraphics graphics, net.minecraft.client.DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        long now = System.currentTimeMillis();
        List<Notice> current;
        synchronized (NOTICES) {
            NOTICES.removeIf(n -> now - n.start >= TOTAL);
            if (NOTICES.isEmpty()) return;
            current = new ArrayList<>(NOTICES);
        }
        int y = MARGIN;
        for (Notice n : current) {
            long age = now - n.start;
            if (age >= TOTAL) continue;
            int offset = 0;
            if (age < SLIDE_IN) {
                float t = age / (float) SLIDE_IN;
                float eased = 1.0f - (1.0f - t) * (1.0f - t) * (1.0f - t);
                offset = (int) ((1.0f - eased) * (PANEL_W + MARGIN + 4));
            } else if (age > SLIDE_IN + HOLD) {
                float t = (age - SLIDE_IN - HOLD) / (float) SLIDE_OUT;
                offset = (int) (t * t * (PANEL_W + MARGIN + 4));
            }
            int x = graphics.guiWidth() - PANEL_W - MARGIN + offset;
            draw(graphics, mc, n, x, y);
            y += PANEL_H + GAP;
        }
    }

    private static void draw(GuiGraphics graphics, Minecraft mc, Notice n, int x, int y) {
        boolean good = n.delta >= 0;
        int accent = good ? 0xFFD4AF37 : 0xFFD0382F;
        int accentBright = good ? 0xFFFFE08A : 0xFFFF6B61;
        graphics.fill(x, y, x + PANEL_W, y + PANEL_H, 0xD80E0E12);
        graphics.fill(x, y, x + 4, y + PANEL_H, accent);
        graphics.fill(x + 4, y, x + PANEL_W, y + 1, 0x55FFFFFF);
        drawIcon(graphics, x + 13, y + (PANEL_H - 22) / 2, good, accentBright);

        String title = "HONRA " + (n.delta > 0 ? "+" : "") + n.delta;
        graphics.drawString(mc.font, title, x + 44, y + 6, accentBright, true);
        String reason = n.reason == null ? "" : mc.font.plainSubstrByWidth(n.reason, PANEL_W - 52);
        graphics.drawString(mc.font, reason, x + 44, y + 18, 0xFFFFFFFF, true);
        String sub = n.tierChanged ? "Nova honra: " + n.tier : "Honra: " + n.newHonor + " (" + n.tier + ")";
        graphics.drawString(mc.font, mc.font.plainSubstrByWidth(sub, PANEL_W - 52), x + 44, y + 30,
                n.tierChanged ? accentBright : 0xFFBFBFBF, true);
    }

    private static void drawIcon(GuiGraphics graphics, int x, int y, boolean good, int color) {
        String[] rows = good ? STAR : SKULL;
        for (int row = 0; row < rows.length; row++) {
            String line = rows[row];
            for (int col = 0; col < line.length(); col++) {
                if (line.charAt(col) == 'X') {
                    int px = x + col * 2;
                    int py = y + row * 2;
                    graphics.fill(px, py, px + 2, py + 2, color);
                }
            }
        }
    }

    private NotificationHud() {}
}
