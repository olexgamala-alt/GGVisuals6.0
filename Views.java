package dev.ggvisuals.core;

import java.util.List;
import java.util.Random;

/** The four screens. */
final class Views {
    private static final int WHITE = 0xFFF2F4F8, GREY = 0xFF9AA6B2, PANEL = 0xE0182229;
    private final App app;
    private final float[][] stars = new float[90][3];
    private final float[] scroll = new float[3], maxScroll = new float[3], columnX = new float[3];
    private final boolean[] collapsed = new boolean[3];
    private final String[] expanded = new String[3];
    private String search = "", nick = "", password = "", selected = "", status = "";
    private float columnsScale = 1;
    private boolean themeOpen, confirmReset;
    private int editing = -1;
    private int packsTab = 0;
    private float grabX, grabY;

    Views(App app) {
        this.app = app;
        Random r = new Random(3);
        for (float[] s : stars) for (int i = 0; i < 3; i++) s[i] = r.nextFloat();
    }

    // ---------------------------------------------------------------- shared

    private void background(Gfx g) {
        Theme t = app.theme();
        float w = app.vw, h = app.vh, time = (float) app.now;
        g.grad(0, 0, w, h * 0.45f, 0, t.skyTop, t.skyMid);
        g.grad(0, h * 0.45f - 1, w, h * 0.55f + 1, 0, t.skyMid, t.skyLow);
        for (float[] s : stars) {
            float a = 0.35f + 0.35f * (float) Math.sin(time * (0.5f + s[2]) + s[2] * 20);
            g.circle((s[0] * w + time * 2 * s[2]) % w, s[1] * h * 0.4f, 0.8f + s[2], Theme.alpha(0xFFFFFF, a));
        }
        float sx = w * 0.72f, sy = h * 0.5f + (float) Math.sin(time * 0.4f) * 4;
        g.glow(sx - 36, sy - 36, 72, 72, 10, 130, 0x90FFC878);
        g.rect(sx - 44, sy - 44, 88, 88, 3, 0xFFFFE2A0);
        g.rect(sx - 33, sy - 33, 66, 66, 2, 0xFFFFF8D8);
        for (int layer = 0; layer < 3; layer++) {
            float base = h * (0.66f + layer * 0.12f), amp = h * (0.14f - layer * 0.02f), step = 12;
            int color = Theme.mix(t.farHill, t.nearHill, layer / 2f);
            float shift = time * (3 + layer * 3);
            for (float x = -(shift % step); x < w; x += step) {
                double u = (x + shift) / (150 + layer * 50) + layer * 2.1;
                double n = Math.abs(Math.sin(u)) * 0.6 + Math.abs(Math.sin(u * 2.3 + 1)) * 0.3 + Math.sin(u * 5.1) * 0.08;
                float top = (float) Math.floor((base - n * amp) / 6) * 6;
                g.grad(x, top, step + 0.6f, h - top, 0, color, Theme.mix(color, t.nearHill, 0.7f));
            }
        }
    }

    private void button(Gfx g, String id, String label, float x, float y, float w, float h, boolean primary, Runnable run) {
        float hv = app.anim("b." + id, app.hover(g, x, y, w, h) ? 1 : 0);
        int accent = app.theme().accent;
        float yy = y - 2 * hv;
        if (hv > 0) g.glow(x, yy, w, h, 8, 12, Theme.alpha(accent, 0.35f * hv));
        g.rect(x, yy, w, h, 8, primary ? Theme.mix(0xC0141A2A, accent, 0.45f + 0.15f * hv) : Theme.mix(0xC0141A2A, accent, 0.18f * hv));
        g.border(x, yy, w, h, 8, 1, Theme.alpha(accent, 0.25f + 0.6f * hv));
        g.text(label, x + (w - g.width(label, 13, true)) / 2, yy + h / 2 - 8, 13, WHITE, true);
        app.click(g, x, y, w, h, run);
    }

    private void field(Gfx g, String id, String hint, float x, float y, float w, float h) {
        String v = fieldValue(id);
        boolean f = app.focus.equals(id);
        g.rect(x, y, w, h, 7, 0xB00A1016);
        g.border(x, y, w, h, 7, 1, f ? app.theme().accent : 0x35FFFFFF);
        String shown = id.equals("password") ? "•".repeat(v.length()) : v;
        float size = 12, max = w - 20;
        while (!shown.isEmpty() && g.width(shown, size, false) > max) shown = shown.substring(1);
        g.text(v.isEmpty() && !f ? hint : shown, x + 9, y + h / 2 - 7.5f, size, v.isEmpty() && !f ? GREY : WHITE, false);
        if (f && (long) (app.now * 2) % 2 == 0)
            g.rect(x + 10 + g.width(shown, size, false), y + 6, 1.2f, h - 12, 0, WHITE);
        app.click(g, x, y, w, h, () -> app.focus = id);
    }

    String fieldValue(String id) {
        return switch (id) {
            case "search" -> search;
            case "nick" -> nick;
            case "password" -> password;
            case "clientid" -> app.cfg.get("ms.clientid", "");
            default -> {
                String[] p = id.split("\\.");
                yield app.text(p[0], p[1]);
            }
        };
    }

    void fieldChange(String id, String v) {
        switch (id) {
            case "search" -> search = v;
            case "nick" -> nick = v;
            case "password" -> password = v;
            case "clientid" -> app.cfg.set("ms.clientid", v);
            default -> app.cfg.set("f." + id, v);
        }
    }

    int fieldLimit(String id) {
        return switch (id) {
            case "nick" -> 16;
            case "password" -> 64;
            case "search" -> 24;
            case "clientid" -> 40;
            default -> 200;
        };
    }

    private void themeDots(Gfx g, float x, float y) {
        Theme[] t = Theme.values();
        for (int i = 0; i < t.length; i++) {
            float cx = x + i * 26 + 9, cy = y + 9;
            float sel = app.anim("dot" + i, app.theme() == t[i] ? 1 : 0);
            g.circle(cx, cy, 8, t[i].accent);
            if (sel > 0) g.ring(cx, cy, 11.5f, 1.5f, Theme.alpha(0xFFFFFF, sel));
            int n = i;
            app.click(g, cx - 12, cy - 12, 24, 24, () -> { app.cfg.set("ui.theme", (float) n); app.cfg.save(); });
        }
    }

    private void flag(Gfx g, Lang l, float x, float y) {
        if (l == Lang.UA) {
            g.rect(x, y, 20, 7, 0, 0xFF2A70D8);
            g.rect(x, y + 7, 20, 7, 0, 0xFFFFD640);
        } else if (l == Lang.RU) {
            g.rect(x, y, 20, 5, 0, 0xFFF4F4F4);
            g.rect(x, y + 5, 20, 4, 0, 0xFF2A58B8);
            g.rect(x, y + 9, 20, 5, 0, 0xFFD83440);
        } else {
            g.rect(x, y, 20, 14, 0, 0xFF22408C);
            g.line(x + 1, y + 1, x + 19, y + 13, 2, 0xFFF4F4F4);
            g.line(x + 19, y + 1, x + 1, y + 13, 2, 0xFFF4F4F4);
            g.rect(x + 8, y, 4, 14, 0, 0xFFF4F4F4);
            g.rect(x, y + 5, 20, 4, 0, 0xFFF4F4F4);
            g.rect(x + 9, y, 2, 14, 0, 0xFFD02030);
            g.rect(x, y + 6, 20, 2, 0, 0xFFD02030);
        }
    }

    private void languages(Gfx g, float x, float y) {
        g.rect(x, y, 210, 34, 8, 0x90101420);
        for (Lang l : Lang.values()) {
            float bx = x + l.ordinal() * 70;
            float sel = app.anim("lang" + l, app.lang() == l ? 1 : 0);
            if (sel > 0) {
                g.glow(bx + 1, y + 1, 68, 32, 7, 8, Theme.alpha(app.theme().accent, 0.4f * sel));
                g.rect(bx + 1, y + 1, 68, 32, 7, Theme.alpha(app.theme().accent, 0.3f * sel));
            }
            flag(g, l, bx + 12, y + 10);
            g.text(l.name(), bx + 40, y + 9, 12, WHITE, app.lang() == l);
            app.click(g, bx, y, 70, 34, () -> { app.cfg.set("ui.lang", (float) l.ordinal()); app.cfg.save(); });
        }
    }

    /** Small vector icons drawn in a 16 x 16 box. */
    private void icon(Gfx g, String id, float x, float y, float k, int c) {
        g.push(x, y, k);
        switch (id) {
            case "multiplayer" -> { g.line(2, 2, 14, 14, 2.4f, c); g.line(14, 2, 2, 14, 2.4f, c); g.line(2, 10, 6, 14, 2, c); g.line(14, 10, 10, 14, 2, c); }
            case "singleplayer" -> { g.rect(1, 4, 14, 9, 4.5f, c); g.rect(3, 7.6f, 5, 1.6f, 0, PANEL); g.rect(4.7f, 6, 1.6f, 5, 0, PANEL); g.circle(11, 8.4f, 1.3f, PANEL); }
            case "settings" -> { for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; g.line(8, 8, 8 + 7 * (float) Math.cos(a), 8 + 7 * (float) Math.sin(a), 2.6f, c); } g.circle(8, 8, 5, c); g.circle(8, 8, 2, PANEL); }
            case "accounts" -> { g.circle(6, 5, 3, c); g.rect(1, 9, 10, 6, 3, c); g.circle(12, 6, 2.2f, c); g.rect(11, 9.5f, 5, 5, 2.5f, c); }
            case "exit" -> { g.border(2, 1, 8, 14, 2, 1.8f, c); g.line(7, 8, 15, 8, 2, c); g.line(12, 5, 15, 8, 2, c); g.line(12, 11, 15, 8, 2, c); }
            case "VISUALS" -> { g.ring(8, 8, 6, 1.6f, c); g.circle(8, 8, 2.5f, c); }
            case "TOOLS" -> { g.line(3, 13, 10, 6, 2.6f, c); g.ring(11.5f, 4.5f, 3.5f, 2, c); }
            case "HUD", "watermark" -> { g.border(2, 2, 12, 12, 2.5f, 1.6f, c); g.line(2, 6, 14, 6, 1.4f, c); g.line(6, 6, 6, 14, 1.4f, c); }
            case "SOUNDS", "hitsound", "keysound", "consumesound" -> { g.rect(2, 5, 4, 6, 1, c); g.tri(5, 5, 10, 2, 10, 14, c); g.line(12.5f, 5.5f, 12.5f, 10.5f, 1.4f, c); g.line(15, 3.5f, 15, 12.5f, 1.4f, c); }
            case "capes" -> { g.rect(4, 2, 8, 12, 1.5f, c); g.line(6, 5, 10, 5, 1.2f, PANEL); g.line(6, 8, 10, 8, 1.2f, PANEL); }
            case "packs" -> { g.rect(2, 3, 12, 10, 2, c); g.line(2, 6.5f, 14, 6.5f, 1.4f, PANEL); g.rect(6, 5.5f, 4, 2, 0.8f, c); }
            case "zoom" -> { g.ring(7, 7, 4.5f, 1.7f, c); g.line(10.2f, 10.2f, 14.5f, 14.5f, 2.0f, c); }
            case "stretch" -> { g.border(1, 3, 14, 10, 2, 1.5f, c); g.line(4, 8, 12, 8, 1.5f, c); g.line(4, 8, 6, 6, 1.3f, c); g.line(12, 8, 10, 6, 1.3f, c); }
            case "lume" -> { g.circle(8, 8, 3, c); for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; g.circle(8 + 6 * (float) Math.cos(a), 8 + 6 * (float) Math.sin(a), 1, c); } }
            case "hitcolor" -> { g.circle(8, 8, 5.5f, c); g.line(5, 5, 11, 11, 1.5f, PANEL); g.line(11, 5, 5, 11, 1.5f, PANEL); }
            case "targetesp" -> { g.ring(8, 8, 5, 1.4f, c); g.line(8, 0, 8, 4, 1.4f, c); g.line(8, 12, 8, 16, 1.4f, c); g.line(0, 8, 4, 8, 1.4f, c); g.line(12, 8, 16, 8, 1.4f, c); }
            case "jumpcircle" -> { g.line(2, 13, 14, 13, 1.6f, c); g.line(8, 2, 8, 9, 1.8f, c); g.line(5, 5, 8, 2, 1.8f, c); g.line(11, 5, 8, 2, 1.8f, c); }
            case "arrows" -> g.tri(8, 1, 14, 15, 2, 15, c);
            case "trail" -> { g.line(1, 11, 5, 6, 1.6f, c); g.line(5, 6, 10, 11, 1.6f, c); g.line(10, 11, 15, 5, 1.6f, c); }
            case "hitmarker" -> { for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) g.line(8 + 3 * i, 8 + 3 * j, 8 + 6 * i, 8 + 6 * j, 1.8f, c); }
            case "crosshair" -> { g.line(8, 2, 8, 14, 1.5f, c); g.line(2, 8, 14, 8, 1.5f, c); }
            case "wings" -> { g.tri(7, 9, 1, 2, 2, 12, c); g.tri(9, 9, 15, 2, 14, 12, c); }
            case "sky" -> { g.circle(6, 9, 4, c); g.circle(11, 10, 3, c); g.rect(5, 10, 8, 3, 1.5f, c); }
            case "hands" -> { g.rect(4, 7, 9, 8, 3, c); for (int i = 0; i < 4; i++) g.rect(4 + i * 2.4f, 2 + (i == 0 || i == 3 ? 2 : 0), 1.8f, 7, 0.9f, c); }
            case "autosprint" -> { for (int i = 0; i < 2; i++) { g.line(2 + i * 6, 3, 7 + i * 6, 8, 1.8f, c); g.line(7 + i * 6, 8, 2 + i * 6, 13, 1.8f, c); } }
            case "elytraswap" -> { g.tri(7, 2, 1, 14, 7, 12, c); g.tri(9, 2, 15, 14, 9, 12, c); }
            case "clickpearl" -> { g.ring(8, 8, 6, 2, c); g.circle(8, 8, 2, c); }
            case "bow" -> { g.line(3, 2, 10, 5, 1.6f, c); g.line(10, 5, 13, 13, 1.6f, c); g.line(3, 2, 13, 13, 1, c); g.line(2, 14, 11, 5, 1.6f, c); }
            case "killmsg", "buttonmsg" -> { g.border(1, 2, 14, 10, 3, 1.6f, c); g.tri(4, 12, 9, 12, 4, 15, c); g.line(4, 7, 12, 7, 1.4f, c); }
            case "targethud" -> { g.border(1, 3, 14, 10, 2, 1.6f, c); g.circle(5, 8, 2, c); g.line(9, 7, 13, 7, 1.4f, c); g.line(9, 10, 12, 10, 1.4f, c); }
            case "potions" -> { g.rect(6, 1, 4, 5, 1, c); g.circle(8, 10, 5, c); }
            case "cooldowns" -> { g.ring(8, 9, 6, 1.6f, c); g.line(8, 9, 8, 5, 1.6f, c); g.line(6, 1, 10, 1, 1.6f, c); }
            case "keycaps" -> { g.border(5, 1, 6, 6, 1.5f, 1.4f, c); g.border(1, 9, 6, 6, 1.5f, 1.4f, c); g.border(9, 9, 6, 6, 1.5f, 1.4f, c); }
            case "inventory" -> { g.border(1, 3, 14, 10, 2, 1.5f, c); g.line(5.6f, 3, 5.6f, 13, 1.2f, c); g.line(10.3f, 3, 10.3f, 13, 1.2f, c); g.line(1, 8, 15, 8, 1.2f, c); }
            case "glint" -> { g.tri(8, 1, 10, 6, 15, 8, c); g.tri(15, 8, 10, 10, 8, 15, c); g.tri(8, 15, 6, 10, 1, 8, c); g.tri(1, 8, 6, 6, 8, 1, c); }
            case "armorhud" -> { g.rect(4, 3, 8, 11, 2, c); g.rect(1, 3, 4, 5, 1.5f, c); g.rect(11, 3, 4, 5, 1.5f, c); }
            case "notifications" -> { g.rect(4, 3, 8, 9, 4, c); g.line(2, 12, 14, 12, 1.8f, c); g.circle(8, 15, 1.5f, c); }
            default -> g.circle(8, 8, 4, c);
        }
        g.pop();
    }

    private void chevron(Gfx g, float cx, float cy, float open, int c) {
        // 0 points down, 1 points up.
        float d = 3 - 6 * open;
        g.line(cx - 4, cy - d / 2, cx, cy + d / 2, 1.5f, c);
        g.line(cx, cy + d / 2, cx + 4, cy - d / 2, 1.5f, c);
    }

    // ---------------------------------------------------------------- main menu

    void menu(Gfx g) {
        background(g);
        Theme t = app.theme();
        float a = app.anim("fade", 1), w = app.vw, h = app.vh;

        // Logo: original GG mark with an orbit ring.
        float lx = 90, ly = 120 + (1 - a) * 20;
        float prevX = 0, prevY = 0;
        for (int i = 0; i <= 48; i++) {
            double an = i / 48.0 * Math.PI * 2;
            float ex = lx + 100 + (float) (Math.cos(an) * 114), ey = ly + 50 + (float) (Math.sin(an) * 34 - Math.cos(an) * 30);
            if (i > 0) g.line(prevX, prevY, ex, ey, 3, Theme.alpha(t.accent, 0.85f));
            prevX = ex;
            prevY = ey;
        }
        g.text("GG", lx + 42, ly - 2, 92, Theme.mix(t.accent, 0xFF000000, 0.45f), true);
        g.text("GG", lx + 38, ly - 7, 92, WHITE, true);
        g.rect(lx + 238, ly + 6, 3, 90, 1.5f, t.accent);
        g.text("GG", lx + 266, ly + 14, 36, WHITE, true);
        g.text("V I S U A L", lx + 266, ly + 56, 26, Theme.mix(t.accent, WHITE, 0.35f), true);

        String[] ids = {"multiplayer", "singleplayer", "settings", "accounts", "exit"};
        String[] labels = {app.tr("Мультиплеєр", "Мультиплеер", "Multiplayer"), app.tr("Одиночна гра", "Одиночная игра", "Singleplayer"),
                app.tr("Налаштування", "Настройки", "Settings"), app.tr("Акаунти", "Аккаунты", "Accounts"),
                app.tr("Вихід", "Выход", "Exit")};
        Runnable[] actions = {app.platform::openMultiplayer, app.platform::openSingleplayer, app.platform::openSettings,
                () -> app.open(App.Screen.ACCOUNTS), app.platform::quit};
        for (int i = 0; i < ids.length; i++) {
            float x = 118, y = 288 + i * 60, bw = 298, bh = 53;
            float hv = app.anim("m" + i, app.hover(g, x, y, bw, bh) ? 1 : 0);
            float slide = (1 - a) * (30 + i * 16), yy = y - 3 * hv + slide;
            if (hv > 0) g.glow(x, yy, bw, bh, 10, 18, Theme.alpha(t.accent, 0.55f * hv));
            g.rect(x, yy, bw, bh, 10, Theme.mix(0x9C141228, t.accent & 0xFFFFFF | 0xC0000000, 0.45f * hv));
            g.border(x, yy, bw, bh, 10, 1.3f, Theme.mix(0x45C8C0F0, t.accent, hv));
            icon(g, ids[i], x + 26, yy + 13, 1.7f, Theme.mix(0xFFCBC4E4, WHITE, hv));
            g.text(labels[i], x + 94, yy + 17, 15.5f, WHITE, false);
            float cx = x + bw - 24 + 3 * hv, cy = yy + bh / 2;
            g.line(cx - 4, cy - 7, cx + 3, cy, 2, WHITE);
            g.line(cx + 3, cy, cx - 4, cy + 7, 2, WHITE);
            app.click(g, x, y, bw, bh, actions[i]);
        }

        languages(g, w - 384, 33);
        float tx = w - 158, ty = 33;
        g.rect(tx, ty, 128, 34, 8, 0x90101420);
        g.circle(tx + 19, ty + 17, 7, t.accent);
        g.text(t.label(app.lang()), tx + 33, ty + 10, 11.5f, WHITE, false);
        chevron(g, tx + 113, ty + 17, themeOpen ? 1 : 0, WHITE);
        app.click(g, tx, ty, 128, 34, () -> themeOpen = !themeOpen);
        float open = app.anim("themes", themeOpen ? 1 : 0);
        if (open > 0.01f) {
            Theme[] all = Theme.values();
            float ph = 8 + all.length * 30 * open;
            g.rect(tx, ty + 40, 128, ph, 8, 0xE8101420);
            app.clip(g, tx, ty + 40, 128, ph);
            for (int i = 0; i < all.length; i++) {
                float y = ty + 44 + i * 30;
                if (app.hover(g, tx + 4, y, 120, 28)) g.rect(tx + 4, y, 120, 28, 6, 0x30FFFFFF);
                g.circle(tx + 19, y + 14, 7, all[i].accent);
                g.text(all[i].label(app.lang()), tx + 33, y + 7, 11.5f, WHITE, t == all[i]);
                int n = i;
                app.click(g, tx + 4, y, 120, 28, () -> { app.cfg.set("ui.theme", (float) n); app.cfg.save(); themeOpen = false; });
            }
            app.unclip(g);
        }

        // Version line.
        g.tri(43, h - 52, 46, h - 42, 40, h - 42, t.accent);
        g.tri(40, h - 42, 46, h - 42, 43, h - 32, t.accent);
        g.tri(33, h - 42, 43, h - 45, 43, h - 39, t.accent);
        g.tri(53, h - 42, 43, h - 45, 43, h - 39, t.accent);
        g.text("GG Visuals v1.0.0   •   Minecraft 1.21.11", 64, h - 50, 14, 0xFFC8C4DC, false);

        // Account card.
        float ax = w - 248, ay = h - 118;
        g.rect(ax, ay, 218, 88, 12, 0xB4141228);
        g.border(ax, ay, 218, 88, 12, 1, 0x40C8C0F0);
        icon(g, "accounts", ax + 24, ay + 18, 1.4f, WHITE);
        String who = app.cfg.get("acc.active", "");
        g.text(who.isEmpty() ? app.tr("Увійти в акаунт", "Войти в аккаунт", "Sign in") : who, ax + 66, ay + 20, 14, WHITE, false);
        String reg = "+ " + app.tr("Зареєструватись", "Зарегистрироваться", "Register");
        g.text(reg, ax + (218 - g.width(reg, 12, false)) / 2, ay + 58, 12, Theme.mix(t.accent, WHITE, 0.25f), false);
        app.click(g, ax, ay, 218, 88, () -> app.open(App.Screen.ACCOUNTS));
    }

    // ---------------------------------------------------------------- accounts

    private String message(Accounts.Result r) {
        return switch (r) {
            case OK -> app.tr("Готово", "Готово", "Done");
            case BAD_NAME -> app.tr("Нік: 3–16 символів A-Z, 0-9, _", "Ник: 3–16 символов A-Z, 0-9, _", "Name: 3–16 of A-Z, 0-9, _");
            case EXISTS -> app.tr("Такий профіль вже є", "Такой профиль уже есть", "Profile already exists");
            case SHORT_PASSWORD -> app.tr("Пароль від 6 символів", "Пароль от 6 символов", "Password: 6+ characters");
            case WRONG_PASSWORD -> app.tr("Неправильний пароль", "Неверный пароль", "Wrong password");
            case NOT_FOUND -> app.tr("Профіль не знайдено", "Профиль не найден", "No such profile");
        };
    }

    private void use(String name) {
        Accounts.Result r = app.accounts.check(name, password);
        if (r != Accounts.Result.OK) { status = message(r); return; }
        String n = app.accounts.canonical(name);
        String uuid = Accounts.offlineUuid(n).toString().replace("-", "");
        if (app.platform.setSession(n, uuid, "0")) {
            app.cfg.set("acc.active", n);
            app.cfg.save();
            password = "";
            status = app.tr("Активний профіль: ", "Активный профиль: ", "Active profile: ") + n;
        } else {
            status = app.tr("Спочатку вийди зі світу", "Сначала выйди из мира", "Leave the world first");
        }
    }

    void accounts(Gfx g) {
        background(g);
        g.rect(0, 0, app.vw, app.vh, 0, 0x55000000);
        float x = app.vw / 2 - 370, y = app.vh / 2 - 270 + (1 - app.anim("fade", 1)) * 20;
        g.rect(x, y, 740, 540, 14, PANEL);
        g.text(app.tr("Керування акаунтами", "Управление аккаунтами", "Account manager"), x + 28, y + 22, 22, WHITE, true);

        float fy = y + 76;
        field(g, "nick", app.tr("Нікнейм", "Никнейм", "Nickname"), x + 28, fy, 300, 36);
        field(g, "password", app.tr("Пароль (для реєстрації)", "Пароль (для регистрации)", "Password (to register)"), x + 28, fy + 46, 300, 36);
        button(g, "reg", app.tr("Зареєструватись", "Регистрация", "Register"), x + 28, fy + 94, 145, 36, true, () -> {
            if (password.isEmpty()) { status = message(Accounts.Result.SHORT_PASSWORD); return; }
            Accounts.Result r = app.accounts.register(nick, password);
            status = message(r);
            if (r == Accounts.Result.OK) use(nick);
        });
        button(g, "login", app.tr("Увійти", "Войти", "Log in"), x + 183, fy + 94, 145, 36, true, () -> use(nick));
        button(g, "offline", app.tr("Offline-профіль без пароля", "Offline-профиль без пароля", "Offline profile, no password"),
                x + 28, fy + 140, 300, 36, false, () -> {
                    Accounts.Result r = app.accounts.register(nick, "");
                    status = message(r);
                    if (r == Accounts.Result.OK) use(nick);
                });
        g.text(status, x + 28, fy + 188, 12, app.theme().accent, false);

        float my = fy + 220;
        g.text("Microsoft (OAuth)", x + 28, my, 14, WHITE, true);
        field(g, "clientid", "Azure Client ID", x + 28, my + 24, 300, 32);
        button(g, "ms", app.tr("Увійти через Microsoft", "Войти через Microsoft", "Sign in with Microsoft"),
                x + 28, my + 64, 300, 36, false, () -> {
                    if (app.cfg.get("ms.clientid", "").isBlank())
                        status = app.tr("Потрібен Azure Client ID (див. README)", "Нужен Azure Client ID (см. README)", "Azure Client ID required (see README)");
                    else app.microsoft.start(app.cfg.get("ms.clientid", ""));
                });
        MicrosoftAuth m = app.microsoft;
        if (m.userCode != null && m.result == null && m.running) {
            g.text(app.tr("Введи код: ", "Введи код: ", "Enter code: ") + m.userCode, x + 28, my + 108, 14, WHITE, true);
            button(g, "open", "microsoft.com/link", x + 28, my + 132, 190, 30, false, () -> app.platform.openUrl(m.url));
        } else if (m.error != null) {
            g.text(m.error, x + 28, my + 108, 11, 0xFFFF8080, false);
        }
        if (m.result != null) {
            MicrosoftAuth.Profile p = m.result;
            m.result = null;
            if (app.platform.setSession(p.name(), p.uuid(), p.accessToken())) {
                app.cfg.set("acc.active", p.name());
                status = "Microsoft: " + p.name();
            }
        }

        g.text(app.tr("Збережені профілі", "Сохранённые профили", "Saved profiles"), x + 372, y + 70, 13, GREY, false);
        List<String> names = app.accounts.names();
        if (names.isEmpty()) g.text(app.tr("Ще немає профілів", "Пока нет профилей", "No profiles yet"), x + 372, y + 100, 12, GREY, false);
        int page = Math.max(0, Math.min((int) scroll[0] / 40, Math.max(0, names.size() - 8)));
        for (int i = page; i < Math.min(names.size(), page + 8); i++) {
            String n = names.get(i);
            float ry = y + 96 + (i - page) * 44;
            boolean active = n.equals(app.cfg.get("acc.active", ""));
            g.rect(x + 372, ry, 340, 38, 8, active ? Theme.alpha(app.theme().accent, 0.35f) : 0x50000000);
            if (selected.equals(n)) g.border(x + 372, ry, 340, 38, 8, 1.2f, app.theme().accent);
            g.text(n, x + 386, ry + 11, 13, WHITE, active);
            if (app.accounts.hasPassword(n)) g.text("•••", x + 530, ry + 10, 13, GREY, false);
            app.click(g, x + 372, ry, 340, 38, () -> { selected = n; nick = n; password = ""; status = ""; });
            button(g, "sw" + n, app.tr("Обрати", "Выбрать", "Use"), x + 558, ry + 5, 72, 28, false, () -> { nick = n; use(n); });
            button(g, "del" + n, app.tr("Видал.", "Удал.", "Delete"), x + 636, ry + 5, 70, 28, false, () -> {
                if (!selected.equals("delete:" + n)) {
                    selected = "delete:" + n;
                    status = app.tr("Натисни ще раз, щоб видалити ", "Нажми ещё раз, чтобы удалить ", "Click again to delete ") + n;
                    return;
                }
                Accounts.Result r = app.accounts.delete(n, password);
                status = message(r);
                if (r == Accounts.Result.OK && n.equals(app.cfg.get("acc.active", ""))) app.cfg.remove("acc.active");
            });
        }
        button(g, "back", app.tr("Назад", "Назад", "Back"), x + 592, y + 484, 120, 36, false, () -> { app.microsoft.cancel(); app.open(App.Screen.MENU); });
    }

    // ---------------------------------------------------------------- client GUI

    private float settingHeight(Feature f) {
        float h = 8;
        for (Feature.Setting s : f.settings) h += s.kind() == Feature.Kind.SLIDER ? 34 : s.kind() == Feature.Kind.NOTE ? 18 : 30;
        return h;
    }

    private int menuStyle() { return Math.floorMod((int) app.cfg.num("ui.style", 0), 3); }
    private void cycleMenuStyle() {
        app.cfg.set("ui.style", (float) ((menuStyle() + 1) % 3));
        app.cfg.save();
    }
    private String menuStyleLabel() {
        return switch (menuStyle()) {
            case 1 -> app.tr("Стиль: Темний", "Стиль: Тёмный", "Style: Solid");
            case 2 -> app.tr("Стиль: Неон", "Стиль: Неон", "Style: Neon");
            default -> app.tr("Стиль: Скло", "Стиль: Стекло", "Style: Glass");
        };
    }
    private int panelColor() {
        return switch (menuStyle()) {
            case 1 -> 0xF511161E;
            case 2 -> 0xDC0E111E;
            default -> PANEL;
        };
    }

    void client(Gfx g, GameState state) {
        float fade = app.anim("fade", 1);
        if (!state.world) background(g);
        g.rect(0, 0, app.vw, app.vh, 0, Theme.alpha(0x05080C, 0.45f * fade));
        float total = 3 * 250 + 2 * 18, x0 = app.vw / 2 - total / 2, y0 = 60 + (1 - fade) * 16;
        // GG Logo Badge + Menu Style switcher at top
        int acc = app.theme().accent;
        g.glow(x0, 12, 34, 30, 8, 12, Theme.alpha(acc, menuStyle() == 2 ? 0.65f : 0.30f));
        g.rect(x0, 12, 34, 30, 8, Theme.alpha(acc, 0.25f));
        g.border(x0, 12, 34, 30, 8, 1.4f, acc);
        g.text("GG", x0 + 6.5f, 19, 12.5f, WHITE, true);
        g.text("GG Visuals", x0 + 44, 17, 16, WHITE, true);
        button(g, "mstyle", menuStyleLabel(), x0 + total - 134, 11, 134, 32, false, this::cycleMenuStyle);
        Feature.Column[] cols = Feature.Column.values();
        for (int c = 0; c < 3; c++) column(g, c, cols[c], x0 + c * 268, y0);

        // Bottom bar.
        float by = app.vh - 62, bx = app.vw / 2 - 532;
        g.rect(bx, by - 8, 1064, 50, 12, PANEL);
        field(g, "search", app.tr("Пошук функцій…", "Поиск функций…", "Search…"), bx + 10, by, 168, 34);
        themeDots(g, bx + 190, by + 8);
        languages(g, bx + 332, by);
        button(g, "packs", app.tr("Каталог", "Каталог", "Catalog"), bx + 550, by, 106, 34, false, app::openPacks);
        button(g, "hud", app.tr("Редактор HUD", "Редактор HUD", "HUD editor"), bx + 664, by, 130, 34, false, app::openEditor);
        String mk = app.binding.equals("ui.menukey") ? "…" : Keys.name(app.menuKey());
        button(g, "menukey", app.tr("Меню: ", "Меню: ", "Menu: ") + mk, bx + 802, by, 124, 34, false, () -> app.binding = "ui.menukey");
        button(g, "reset", confirmReset ? app.tr("Точно?", "Точно?", "Sure?") : app.tr("Скинути", "Сбросить", "Reset"),
                bx + 934, by, 118, 34, false, () -> {
                    if (confirmReset) app.resetAll();
                    confirmReset = !confirmReset;
                });
    }

    private void column(Gfx g, int c, Feature.Column col, float x, float y) {
        int accent = app.theme().accent;
        List<Feature> list = app.features.stream()
                .filter(f -> f.column == col && f.name.toLowerCase().contains(search.toLowerCase())).toList();
        columnX[c] = x;
        columnsScale = 1;
        float content = 0;
        for (Feature f : list) content += 34 + app.anim("x." + f.id, f.id.equals(expanded[c]) ? 1 : 0) * settingHeight(f);
        float open = app.anim("col" + c, collapsed[c] ? 0 : 1);
        float maxH = app.vh - y - 46 - 84;
        float view = Math.min(content + 6, maxH) * open;
        maxScroll[c] = Math.max(0, content + 6 - maxH);
        scroll[c] = Math.max(0, Math.min(scroll[c], maxScroll[c]));

        if (menuStyle() == 2) g.glow(x, y, 250, 44 + view, 12, 14, Theme.alpha(accent, 0.30f));
        g.rect(x, y, 250, 44 + view, 12, panelColor());
        if (menuStyle() == 2) g.border(x, y, 250, 44 + view, 12, 1.2f, Theme.alpha(accent, 0.65f));
        icon(g, col.name(), x + 14, y + 14, 1, accent);
        String title = switch (col) { case VISUALS -> "Visuals"; case HUD -> "HUD"; case SOUNDS -> "Sounds"; };
        g.text(title, x + 40, y + 13, 14, WHITE, true);
        g.text(String.valueOf(list.size()), x + 206, y + 14, 12, GREY, false);
        chevron(g, x + 232, y + 22, open, GREY);
        app.click(g, x, y, 250, 44, () -> collapsed[c] = !collapsed[c]);
        if (view < 1) return;

        app.clip(g, x, y + 42, 250, view);
        float ry = y + 44 - scroll[c];
        for (Feature f : list) {
            float on = app.anim("on." + f.id, app.on(f.id) ? 1 : 0);
            float ex = app.anim("x." + f.id, f.id.equals(expanded[c]) ? 1 : 0);
            float hv = app.anim("h." + f.id, app.hover(g, x + 6, ry, 238, 31) ? 1 : 0);
            g.rect(x + 6, ry, 238, 31, 7, Theme.mix(Theme.mix(0x28000000, 0x30FFFFFF, hv), Theme.alpha(accent, 0.28f), on));
            if (on > 0.01f) {
                g.glow(x + 6, ry + 4, 3, 23, 1.5f, 8, Theme.alpha(accent, 0.6f * on));
                g.rect(x + 6, ry + 4, 3, 23, 1.5f, Theme.alpha(accent, on));
            }
            int text = Theme.mix(0xFF78848E, WHITE, on);
            icon(g, f.id, x + 18, ry + 8, 0.92f, Theme.mix(0xFF78848E, Theme.mix(accent, WHITE, 0.3f), on));
            g.text(f.name, x + 42, ry + 7, 13, text, true);
            chevron(g, x + 229, ry + 16, ex, text);
            app.click(g, x + 6, ry, 208, 31, () -> app.toggle(f.id));
            app.click(g, x + 214, ry, 30, 31, () -> expanded[c] = f.id.equals(expanded[c]) ? null : f.id);
            ry += 34;
            if (ex > 0.01f) {
                float h = settingHeight(f) * ex;
                float top = Math.max(ry, y + 42), bottom = Math.min(ry + h, y + 42 + view);
                if (bottom > top) {
                    app.clip(g, x, top, 250, bottom - top);
                    settings(g, f, x + 14, ry + 2, 222);
                    app.clip(g, x, y + 42, 250, view);
                }
                ry += h;
            }
        }
        app.unclip(g);
    }

    private void settings(Gfx g, Feature f, float x, float y, float w) {
        int accent = app.theme().accent;
        int li = app.lang().ordinal();
        for (Feature.Setting s : f.settings) {
            String path = "f." + f.id + "." + s.key();
            String label = s.label()[li];
            switch (s.kind()) {
                case SLIDER -> {
                    float v = app.value(f.id, s.key()), t = (v - s.min()) / (s.max() - s.min());
                    String shown = String.valueOf(Math.round(v));
                    g.text(label, x, y, 11.5f, GREY, false);
                    g.text(shown, x + w - g.width(shown, 11.5f, true), y, 11.5f, WHITE, true);
                    g.rect(x, y + 21, w, 4, 2, 0x35FFFFFF);
                    g.rect(x, y + 21, Math.max(4, w * t), 4, 2, accent);
                    g.circle(x + w * t, y + 23, 5.5f, WHITE);
                    java.util.function.Consumer<float[]> set = m -> {
                        float k = Math.max(0, Math.min(1, (m[0] - x) / w));
                        app.cfg.set(path, (float) Math.round(s.min() + k * (s.max() - s.min())));
                    };
                    app.area(g, x - 6, y + 13, w + 12, 18, set, set);
                    y += 34;
                }
                case CHOICE -> {
                    int i = app.choice(f.id, s.key()), n = s.options().length;
                    g.text(label, x, y + 6, 11.5f, GREY, false);
                    g.rect(x + 76, y + 2, w - 76, 24, 6, 0x50000000);
                    String opt = s.options()[i][li];
                    g.text(opt, x + 76 + (w - 76 - g.width(opt, 11.5f, true)) / 2, y + 7, 11.5f, WHITE, true);
                    for (int side = 0; side < 2; side++) {
                        float ax = side == 0 ? x + 86 : x + w - 10, d = side == 0 ? 3.5f : -3.5f;
                        g.line(ax, y + 10, ax - d, y + 14, 1.6f, accent);
                        g.line(ax - d, y + 14, ax, y + 18, 1.6f, accent);
                    }
                    app.click(g, x + 76, y + 2, 28, 24, () -> app.cfg.set(path, (float) Math.floorMod(i - 1, n)));
                    app.click(g, x + 104, y + 2, w - 104, 24, () -> app.cfg.set(path, (float) ((i + 1) % n)));
                    y += 30;
                }
                case TEXT -> {
                    g.text(label, x, y + 6, 11.5f, GREY, false);
                    field(g, f.id + "." + s.key(), "…", x + 56, y + 2, w - 56, 24);
                    y += 30;
                }
                case KEY -> {
                    boolean waiting = app.binding.equals(path);
                    g.text(label, x, y + 6, 11.5f, GREY, false);
                    String k = waiting ? "…" : Keys.name(app.key(f.id, s.key()));
                    float bw = Math.max(48, g.width(k, 11.5f, true) + 18);
                    g.rect(x + w - bw, y + 2, bw, 24, 6, waiting ? Theme.alpha(accent, 0.5f) : 0x50000000);
                    g.text(k, x + w - bw / 2 - g.width(k, 11.5f, true) / 2, y + 7, 11.5f, WHITE, true);
                    app.click(g, x + w - bw, y + 2, bw, 24, () -> app.binding = path);
                    y += 30;
                }
                case NOTE -> {
                    g.text(label, x, y + 2, 10.5f, 0xFF78848E, false);
                    y += 18;
                }
            }
        }
    }

    void scroll(float x, float y, float delta) {
        if (app.screen == App.Screen.CLIENT) {
            for (int c = 0; c < 3; c++)
                if (x >= columnX[c] && x < columnX[c] + 250 * columnsScale)
                    scroll[c] = Math.max(0, Math.min(maxScroll[c], scroll[c] - delta * 34));
        } else if (app.screen == App.Screen.ACCOUNTS) {
            scroll[0] = Math.max(0, Math.min(Math.max(0, app.accounts.names().size() - 8) * 40, scroll[0] - delta * 40));
        } else if (app.screen == App.Screen.HUD_EDITOR) {
            int i = widgetAt(x, y);
            if (i >= 0) {
                app.hud.resize(i, delta > 0 ? 0.1f : -0.1f);
                editing = i;
                app.cfg.save();
            }
        }
    }

    // ---------------------------------------------------------------- HUD editor

    private int widgetAt(float x, float y) {
        for (int i = Hud.IDS.length - 1; i >= 0; i--) {
            float[] b = app.hud.bounds[i];
            if (b[2] > 0 && x >= b[0] && y >= b[1] && x < b[0] + b[2] && y < b[1] + b[3]) return i;
        }
        return -1;
    }

    void editor(Gfx g, GameState state) {
        if (!state.world) background(g);
        g.rect(0, 0, app.vw, app.vh, 0, 0x50000000);
        app.area(g, 0, 0, app.vw, app.vh, m -> {
            editing = widgetAt(m[0], m[1]);
            if (editing >= 0) {
                grabX = m[0] - app.hud.bounds[editing][0];
                grabY = m[1] - app.hud.bounds[editing][1];
            }
        }, m -> {
            if (editing >= 0) app.hud.move(editing, (m[0] - grabX) / app.vw, (m[1] - grabY) / app.vh);
        });
        app.hud.draw(g, state, app.vw, app.vh, true);
        for (int i = 0; i < Hud.IDS.length; i++) {
            float[] b = app.hud.bounds[i];
            if (b[2] > 0) g.border(b[0] - 4, b[1] - 4, b[2] + 8, b[3] + 8, 9, i == editing ? 2 : 1,
                    i == editing ? app.theme().accent : 0x60FFFFFF);
        }
        String hint = app.tr("Тягни мишкою • Коліщатко — розмір • Esc — назад", "Тяни мышкой • Колёсико — размер • Esc — назад",
                "Drag to move • Wheel to resize • Esc to go back");
        float w = g.width(hint, 13, false) + 32;
        g.rect(app.vw / 2 - w / 2, 14, w, 32, 9, PANEL);
        g.text(hint, app.vw / 2 - w / 2 + 16, 22, 13, WHITE, false);
        button(g, "hudreset", app.tr("Стандартні позиції", "Стандартные позиции", "Reset positions"),
                app.vw / 2 - 90, 56, 180, 34, false, () -> { app.hud.reset(); app.cfg.save(); });
    }

    // ---------------------------------------------------------------- Catalog prototype (Modpacks / Resource Packs / Mods)

    void packs(Gfx g) {
        float w = app.vw, h = app.vh;
        background(g);
        g.rect(0, 0, w, h, 0, Theme.alpha(0x05080C, 0.55f));
        int accent = app.theme().accent;

        float pw = Math.min(920, w - 80), ph = Math.min(540, h - 100);
        float px = (w - pw) / 2f, py = (h - ph) / 2f;

        // Left sidebar
        float sw = 220;
        g.rect(px, py, sw, ph, 14, PANEL);
        g.text("GG Visuals", px + 20, py + 20, 16, accent, true);
        g.text(app.tr("Прототип", "Прототип", "Prototype"), px + 20, py + 42, 11, GREY, false);

        String[] tabTitles = {
                app.tr("Збірки", "Сборки", "Modpacks"),
                app.tr("Ресурс паки", "Ресурс паки", "Resource Packs"),
                app.tr("Моди", "Моды", "Mods")
        };
        for (int i = 0; i < tabTitles.length; i++) {
            float ty = py + 78 + i * 48;
            boolean active = (packsTab == i);
            float hv = app.anim("ptab" + i, app.hover(g, px + 14, ty, sw - 28, 38) ? 1 : 0);
            int bg = active ? Theme.alpha(accent, 0.28f) : Theme.alpha(0xFFFFFF, 0.06f * hv);
            g.rect(px + 14, ty, sw - 28, 38, 9, bg);
            if (active) g.rect(px + 14, ty + 8, 3.5f, 22, 1.5f, accent);
            g.text(tabTitles[i], px + 30, ty + 10, 13.5f, active ? WHITE : GREY, active);
            int idx = i;
            app.click(g, px + 14, ty, sw - 28, 38, () -> packsTab = idx);
        }

        button(g, "packs_back", app.tr("← Назад", "← Назад", "← Back"), px + 16, py + ph - 52, sw - 32, 36, false,
                () -> app.open(App.Screen.CLIENT));

        // Right content area (empty prototype placeholder)
        float cx = px + sw + 18, cw = pw - sw - 18;
        g.rect(cx, py, cw, ph, 14, PANEL);
        g.text(tabTitles[packsTab], cx + 26, py + 22, 18, WHITE, true);
        g.rect(cx + 26, py + 54, cw - 52, 2, 1, Theme.alpha(0xFFFFFF, 0.08f));

        // Empty prototype card grid (3 clean placeholder slots)
        float cardW = (cw - 52 - 24) / 3f, cardH = 148, cardY = py + 80;
        for (int i = 0; i < 3; i++) {
            float rx = cx + 26 + i * (cardW + 12);
            g.rect(rx, cardY, cardW, cardH, 10, Theme.alpha(0x0A1016, 0.55f));
            g.border(rx, cardY, cardW, cardH, 10, 1.2f, Theme.alpha(0xFFFFFF, 0.08f));
            g.circle(rx + cardW / 2f, cardY + 54, 18, Theme.alpha(accent, 0.18f));
            g.border(rx + cardW / 2f - 18, cardY + 36, 36, 36, 18, 1.2f, Theme.alpha(accent, 0.45f));
            String soon = app.tr("Скоро", "Скоро", "Soon");
            g.text(soon, rx + (cardW - g.width(soon, 12, true)) / 2f, cardY + 92, 12, GREY, true);
            String slot = "#" + (i + 1);
            g.text(slot, rx + (cardW - g.width(slot, 11, false)) / 2f, cardY + 114, 11, Theme.alpha(GREY, 0.65f), false);
        }

        String desc = switch (packsTab) {
            case 0 -> app.tr("Тут будуть готові збірки модів у 1 клік (прототип).",
                    "Здесь будут готовые сборки модов в 1 клик (прототип).",
                    "One-click modpacks will appear here (prototype).");
            case 1 -> app.tr("Тут будуть ресурс паки (прототип).",
                    "Здесь будут ресурс паки (прототип).",
                    "Resource packs will appear here (prototype).");
            default -> app.tr("Тут будуть окремі моди (прототип).",
                    "Здесь будут отдельные моды (прототип).",
                    "Individual mods will appear here (prototype).");
        };
        g.text(desc, cx + 26, py + ph - 48, 12.5f, GREY, false);
    }

}
