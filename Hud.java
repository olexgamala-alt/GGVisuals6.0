package dev.ggvisuals.core;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** HUD widgets. Positions are stored as screen fractions so they survive resizing. */
public final class Hud {
    public static final String[] IDS = {"watermark", "targethud", "potions", "cooldowns", "keycaps", "armorhud", "inventory"};
    private static final float[][] DEFAULTS = {{0.01f, 0.015f}, {0.56f, 0.56f}, {0.01f, 0.12f}, {0.01f, 0.45f},
            {0.01f, 0.72f}, {0.84f, 0.72f}, {0.68f, 0.02f}};
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private final App app;
    /** Last drawn bounds in UI units: x, y, width, height. */
    public final float[][] bounds = new float[IDS.length][4];

    public Hud(App app) { this.app = app; }

    public float x(int i) { return app.cfg.num("hud." + IDS[i] + ".x", DEFAULTS[i][0]); }
    public float y(int i) { return app.cfg.num("hud." + IDS[i] + ".y", DEFAULTS[i][1]); }
    public float size(int i) { return Math.max(0.5f, Math.min(2.5f, app.cfg.num("hud." + IDS[i] + ".s", 1))); }

    public void move(int i, float x, float y) {
        app.cfg.set("hud." + IDS[i] + ".x", Math.max(0, Math.min(0.97f, x)));
        app.cfg.set("hud." + IDS[i] + ".y", Math.max(0, Math.min(0.97f, y)));
    }
    public void resize(int i, float delta) {
        app.cfg.set("hud." + IDS[i] + ".s", Math.max(0.5f, Math.min(2.5f, size(i) + delta)));
    }
    public void reset() { app.cfg.removePrefix("hud."); }

    private void panel(Gfx g, float w, float h) {
        g.rect(0, 0, w, h, 8, 0xC8101820);
        g.rect(0, 7, 3, h - 14, 1.5f, app.theme().accent);
    }

    private static int durabilityColor(float frac) {
        if (frac > 0.6f) return 0xFF4ADE80;
        if (frac > 0.3f) return 0xFFFACC15;
        return 0xFFF87171;
    }

    private static int materialColor(String itemId, int fallback) {
        if (itemId == null) return fallback;
        if (itemId.contains("netherite")) return 0xFF6B5D7B;
        if (itemId.contains("diamond")) return 0xFF4FE3D6;
        if (itemId.contains("gold") || itemId.contains("golden")) return 0xFFF7D154;
        if (itemId.contains("iron")) return 0xFFD8DFE8;
        if (itemId.contains("chainmail")) return 0xFF9EA7B3;
        if (itemId.contains("leather")) return 0xFFB06D3E;
        if (itemId.contains("turtle")) return 0xFF43A047;
        if (itemId.contains("elytra")) return 0xFFA5B4FC;
        if (itemId.contains("ender_pearl")) return 0xFF2DD4BF;
        if (itemId.contains("chorus")) return 0xFFC084FC;
        if (itemId.contains("shield")) return 0xFFD6A86E;
        if (itemId.contains("wind_charge")) return 0xFFCBD5E1;
        return fallback;
    }

    private static String readableId(String itemId) {
        if (itemId == null || itemId.isBlank()) return "Item";
        String[] parts = itemId.split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.toString();
    }

    private void drawArmorIcon(Gfx g, String slot, String itemId, float x, float y) {
        int col = materialColor(itemId, app.theme().accent);
        int dark = Theme.alpha(0x000000, 0.35f);
        if (itemId != null && itemId.contains("elytra")) {
            g.tri(x + 7, y + 2, x + 1, y + 13, x + 6, y + 12, col);
            g.tri(x + 7, y + 2, x + 13, y + 13, x + 8, y + 12, col);
            g.line(x + 7, y + 2, x + 1, y + 13, 1.1f, 0xFFE2E8F0);
            g.line(x + 7, y + 2, x + 13, y + 13, 1.1f, 0xFFE2E8F0);
            return;
        }
        switch (slot) {
            case "HEAD" -> {
                g.rect(x + 2, y + 2, 10, 9, 3, col);
                g.rect(x + 4, y + 7, 6, 4, 1, dark);
                g.rect(x + 6, y + 7, 2, 4, 0.5f, col);
            }
            case "CHEST" -> {
                g.rect(x + 1, y + 2, 12, 4, 1.5f, col);
                g.rect(x + 3, y + 5, 8, 8, 1.5f, col);
                g.rect(x + 5, y + 2, 4, 3, 1, dark);
            }
            case "LEGS" -> {
                g.rect(x + 2, y + 2, 10, 4, 1, col);
                g.rect(x + 2, y + 5, 4, 8, 1, col);
                g.rect(x + 8, y + 5, 4, 8, 1, col);
            }
            default -> {
                g.rect(x + 1, y + 5, 5, 8, 1.2f, col);
                g.rect(x + 8, y + 5, 5, 8, 1.2f, col);
                g.rect(x + 1, y + 11, 5, 2, 0.8f, 0x60FFFFFF);
                g.rect(x + 8, y + 11, 5, 2, 0.8f, 0x60FFFFFF);
            }
        }
    }

    private void drawSphereIcon(Gfx g, String name, float x, float y) {
        String low = name == null ? "" : name.toLowerCase();
        int cOuter, cInner;
        if (low.contains("андромед") || low.contains("andromed")) { cOuter = 0xFF7C3AED; cInner = 0xFFC084FC; }
        else if (low.contains("пандор") || low.contains("pandor")) { cOuter = 0xFFDB2777; cInner = 0xFFF472B6; }
        else if (low.contains("титан") || low.contains("titan")) { cOuter = 0xFF2563EB; cInner = 0xFF60A5FA; }
        else if (low.contains("афін") || low.contains("афин") || low.contains("athen")) { cOuter = 0xFF0D9488; cInner = 0xFF2DD4BF; }
        else if (low.contains("астре") || low.contains("astr")) { cOuter = 0xFFDC2626; cInner = 0xFFF87171; }
        else if (low.contains("сатир") || low.contains("satyr")) { cOuter = 0xFF16A34A; cInner = 0xFF4ADE80; }
        else if (low.contains("хімер") || low.contains("химер") || low.contains("chimer")) { cOuter = 0xFFD97706; cInner = 0xFFFACC15; }
        else if (low.contains("ерід") || low.contains("эрид") || low.contains("erid")) { cOuter = 0xFF4F46E5; cInner = 0xFFA5B4FC; }
        else { cOuter = app.theme().accent; cInner = 0xFFE2E8F0; }

        // Glowing FunTime sphere orb with ring & specular highlight
        g.glow(x + 1, y + 1, 12, 12, 6, 4.5f, Theme.alpha(cOuter, 0.58f));
        g.circle(x + 7, y + 7, 5.2f, cOuter);
        g.circle(x + 6.4f, y + 6.4f, 3.6f, cInner);
        g.circle(x + 5.2f, y + 5.0f, 1.4f, 0xE0FFFFFF);
        g.ring(x + 7, y + 7, 5.6f, 0.9f, Theme.alpha(0xFFFFFFFF, 0.55f));
    }

    private void drawItemIconWithName(Gfx g, String itemId, String name, float x, float y) {
        String low = name == null ? "" : name.toLowerCase();
        boolean isSphere = "player_head".equals(itemId)
                || low.contains("сфер") || low.contains("sphere")
                || low.contains("талісман") || low.contains("талисман") || low.contains("talisman")
                || low.contains("андромед") || low.contains("пандор") || low.contains("титан")
                || low.contains("афін") || low.contains("афин") || low.contains("астре")
                || low.contains("сатир") || low.contains("хімер") || low.contains("химер")
                || low.contains("ерід") || low.contains("эрид");
        if (isSphere) {
            drawSphereIcon(g, name, x, y);
            return;
        }
        drawItemIcon(g, itemId, x, y);
    }

    private void drawItemIcon(Gfx g, String itemId, float x, float y) {
        if (itemId == null || itemId.isEmpty()) return;
        int col = materialColor(itemId, app.theme().accent);

        if (itemId.contains("helmet")) { drawArmorIcon(g, "HEAD", itemId, x, y); return; }
        if (itemId.contains("chestplate") || itemId.contains("elytra")) { drawArmorIcon(g, "CHEST", itemId, x, y); return; }
        if (itemId.contains("leggings")) { drawArmorIcon(g, "LEGS", itemId, x, y); return; }
        if (itemId.contains("boots")) { drawArmorIcon(g, "FEET", itemId, x, y); return; }

        if (itemId.contains("totem")) {
            // Totem of Undying
            g.glow(x + 2, y + 1, 10, 12, 4, 3, 0x60FACC15);
            g.rect(x + 4, y + 1, 6, 5, 1.5f, 0xFFFACC15);
            g.rect(x + 1.5f, y + 5.5f, 11, 3, 1.2f, 0xFFEAB308);
            g.rect(x + 4.5f, y + 6, 5, 7, 1.2f, 0xFFCA8A04);
            g.rect(x + 5, y + 3, 1.5f, 1.5f, 0.5f, 0xFF22C55E);
            g.rect(x + 7.5f, y + 3, 1.5f, 1.5f, 0.5f, 0xFF22C55E);
        } else if (itemId.contains("potion") || itemId.contains("honey_bottle") || itemId.contains("experience_bottle")) {
            // Potion / Splash / Lingering
            int liq = itemId.contains("honey") ? 0xFFF59E0B
                    : itemId.contains("experience") ? 0xFF84CC16
                    : itemId.contains("splash") ? 0xFFE879F9
                    : 0xFFEC4899;
            g.rect(x + 5, y + 1, 4, 2.5f, 0.8f, 0xFFD6B98C);
            g.rect(x + 5.5f, y + 3, 3, 3, 0.6f, 0xB0E2E8F0);
            g.circle(x + 7, y + 9.2f, 4.4f, 0xB0CBD5E1);
            g.circle(x + 7, y + 9.6f, 3.5f, liq);
            g.circle(x + 5.6f, y + 8.3f, 1.1f, 0xA0FFFFFF);
        } else if (itemId.contains("sword")) {
            // Sword
            g.line(x + 3, y + 11, x + 12, y + 2, 2.8f, col);
            g.line(x + 2, y + 12, x + 5, y + 9, 2.4f, 0xFF8B5E34);
            g.line(x + 3, y + 8, x + 6.5f, y + 11.5f, 1.8f, 0xFFD6A86E);
        } else if (itemId.contains("axe") || itemId.contains("pickaxe")) {
            // Axe / Pickaxe
            g.line(x + 3, y + 12, x + 10.5f, y + 4.5f, 2.0f, 0xFF8B5E34);
            if (itemId.contains("pickaxe")) {
                g.line(x + 4, y + 2.5f, x + 12, y + 5.5f, 2.4f, col);
                g.line(x + 9.5f, y + 2, x + 12.5f, y + 9, 2.2f, col);
            } else {
                g.rect(x + 7, y + 1.5f, 5.5f, 6, 1.5f, col);
            }
        } else if (itemId.contains("bow") || itemId.contains("crossbow")) {
            // Bow / Crossbow
            g.line(x + 3, y + 12, x + 11, y + 2, 1.2f, 0xFFE2E8F0);
            g.line(x + 3, y + 12, x + 6, y + 5, 2.2f, 0xFF92400E);
            g.line(x + 6, y + 5, x + 11, y + 2, 2.2f, 0xFF92400E);
        } else if (itemId.contains("arrow")) {
            // Arrow
            g.line(x + 2.5f, y + 11.5f, x + 11.5f, y + 2.5f, 1.7f, 0xFFD6B98C);
            g.tri(x + 12.5f, y + 1.5f, x + 8.5f, y + 2.5f, x + 11.5f, y + 5.5f, 0xFFE2E8F0);
            g.line(x + 2, y + 10, x + 4, y + 12, 1.4f, 0xFFFFFFFF);
        } else if (itemId.contains("pearl") || itemId.contains("ender_eye")) {
            g.glow(x + 2, y + 2, 10, 10, 5, 3, 0x602DD4BF);
            g.circle(x + 7, y + 7, 4.8f, 0xFF0F766E);
            g.circle(x + 7, y + 7, 3.6f, 0xFF2DD4BF);
            g.circle(x + 5.5f, y + 5.5f, 1.4f, 0xC0FFFFFF);
        } else if (itemId.contains("apple")) {
            int ac = itemId.contains("golden") ? 0xFFFACC15 : 0xFFEF4444;
            g.circle(x + 7, y + 8, 4.5f, ac);
            g.rect(x + 6.5f, y + 1.8f, 1.5f, 3, 0.6f, 0xFF78350F);
            g.circle(x + 9, y + 3, 1.5f, 0xFF4ADE80);
            g.circle(x + 5.5f, y + 6.6f, 1.2f, 0xA0FFFFFF);
        } else if (itemId.contains("shield")) {
            g.rect(x + 2, y + 2, 10, 10, 2, 0xFF8B5E34);
            g.border(x + 2, y + 2, 10, 10, 2, 1.3f, 0xFFCBD5E1);
            g.rect(x + 6, y + 4, 2, 6, 0.8f, 0x80FFFFFF);
        } else if (itemId.contains("firework")) {
            g.rect(x + 5, y + 3, 4, 9, 1.2f, 0xFFEF4444);
            g.rect(x + 5, y + 6, 4, 2.5f, 0.4f, 0xFFFFFFFF);
            g.tri(x + 7, y + 0.5f, x + 4.5f, y + 3.5f, x + 9.5f, y + 3.5f, 0xFFF8FAFC);
        } else if (itemId.contains("end_crystal")) {
            g.glow(x + 2, y + 2, 10, 10, 5, 3, 0x60E879F9);
            g.tri(x + 7, y + 1, x + 12, y + 7, x + 7, y + 13, 0xFFE879F9);
            g.tri(x + 7, y + 1, x + 2, y + 7, x + 7, y + 13, 0xFFC026D3);
        } else if (itemId.contains("chorus") || itemId.contains("wind")) {
            int cc = itemId.contains("chorus") ? 0xFFC084FC : 0xFFCBD5E1;
            g.glow(x + 2, y + 2, 10, 10, 5, 2.5f, Theme.alpha(cc, 0.45f));
            g.circle(x + 7, y + 7, 4.6f, cc);
            g.circle(x + 5.6f, y + 5.6f, 1.3f, 0xB0FFFFFF);
        } else if (itemId.contains("bucket")) {
            int bc = itemId.contains("water") ? 0xFF38BDF8 : itemId.contains("lava") ? 0xFFF97316 : itemId.contains("milk") ? 0xFFFFFFFF : 0xFF94A3B8;
            g.rect(x + 2.5f, y + 4, 9, 8.5f, 2, 0xFF94A3B8);
            g.rect(x + 3.5f, y + 4, 7, 3.2f, 1, bc);
        } else if (itemId.contains("cobweb")) {
            g.line(x + 2, y + 2, x + 12, y + 12, 1.2f, 0xFFE2E8F0);
            g.line(x + 12, y + 2, x + 2, y + 12, 1.2f, 0xFFE2E8F0);
            g.ring(x + 7, y + 7, 4, 1.1f, 0xFFE2E8F0);
        } else if (itemId.contains("obsidian") || itemId.contains("anchor")) {
            g.rect(x + 2, y + 2, 10, 10, 2, 0xFF2E1065);
            g.border(x + 2, y + 2, 10, 10, 2, 1.2f, itemId.contains("anchor") ? 0xFFFACC15 : 0xFF7E22CE);
        } else {
            // Generic item badge with short initial letter so it's always distinguishable
            g.rect(x + 1.5f, y + 1.5f, 11, 11, 3, Theme.alpha(col, 0.85f));
            g.border(x + 1.5f, y + 1.5f, 11, 11, 3, 1.0f, 0x80FFFFFF);
            String ch = String.valueOf(Character.toUpperCase(itemId.charAt(0)));
            g.text(ch, x + 7 - g.width(ch, 8, true) / 2f, y + 2.5f, 8, 0xFFFFFFFF, true);
        }
    }

    /** vw and vh are the screen size in UI units; sample fills empty widgets in the editor. */
    public void draw(Gfx g, GameState s, float vw, float vh, boolean sample) {
        for (int i = 0; i < IDS.length; i++) {
            if (!app.on(IDS[i])) { bounds[i][2] = 0; continue; }
            float k = size(i), x = x(i) * vw, y = y(i) * vh;
            g.push(x, y, k);
            float[] wh = widget(g, IDS[i], s, sample);
            g.pop();
            bounds[i][0] = x; bounds[i][1] = y; bounds[i][2] = wh[0] * k; bounds[i][3] = wh[1] * k;
        }
    }

    private float[] widget(Gfx g, String id, GameState s, boolean sample) {
        int white = 0xFFF2F4F8, grey = 0xFF9AA6B2, accent = app.theme().accent;
        Lang l = app.lang();
        switch (id) {
            case "watermark" -> {
                String rest = s.name + "  •  " + s.ping + " ms  •  " + s.fps + " FPS  •  " + LocalTime.now().format(TIME);
                float a = g.width("GG Visuals", 13, true), w = a + g.width(rest, 13, false) + 60;
                panel(g, w, 28);
                g.rect(9, 5, 22, 18, 5, Theme.alpha(accent, 0.28f));
                g.border(9, 5, 22, 18, 5, 1.0f, accent);
                g.text("GG", 11.5f, 7, 10, white, true);
                g.text("Visuals", 36, 6, 13, accent, true);
                g.text(rest, a + 48, 6, 13, white, false);
                return new float[]{w, 28};
            }
            case "targethud" -> {
                GameState.Target t = s.target != null ? s.target : sample ? new GameState.Target("Target", 14, 20, 12, 45) : null;
                if (t == null) return new float[]{0, 0};
                panel(g, 172, 58);
                g.text(t.name(), 12, 6, 13, white, true);
                g.text(l.tr("Броня ", "Броня ", "Armor ") + t.armor() + "  •  " + t.ping() + " ms", 12, 24, 11, grey, false);
                float frac = t.maxHealth() <= 0 ? 0 : Math.max(0, Math.min(1, t.health() / t.maxHealth()));
                g.rect(12, 43, 116, 7, 3.5f, 0x40FFFFFF);
                if (frac > 0) g.rect(12, 43, Math.max(7, 116 * frac), 7, 3.5f, accent);
                g.text(Math.round(t.health()) + " HP", 134, 39, 11, white, true);
                return new float[]{172, 58};
            }
            case "armorhud" -> {
                List<GameState.Item> items = s.armor;
                if (items.isEmpty() && sample) {
                    items = List.of(
                            new GameState.Item("Helmet", "diamond_helmet", "HEAD", 0.95f),
                            new GameState.Item("Chestplate", "netherite_chestplate", "CHEST", 1.0f),
                            new GameState.Item("Leggings", "diamond_leggings", "LEGS", 0.72f),
                            new GameState.Item("Boots", "diamond_boots", "FEET", 0.28f));
                }
                if (items.isEmpty()) return new float[]{0, 0};
                float w = 132, rowH = 22, h = 26 + items.size() * rowH + 4;
                panel(g, w, h);
                g.text(l.tr("Броня", "Броня", "Armor"), 12, 5, 12, accent, true);
                for (int i = 0; i < items.size(); i++) {
                    GameState.Item it = items.get(i);
                    float ry = 26 + i * rowH;
                    float frac = Math.max(0, Math.min(1, it.durability()));
                    int dcol = durabilityColor(frac);
                    drawArmorIcon(g, it.slot(), it.itemId(), 12, ry + 2);
                    g.rect(32, ry + 7, 56, 5, 2.5f, 0x35FFFFFF);
                    if (frac > 0) g.rect(32, ry + 7, Math.max(4, 56 * frac), 5, 2.5f, dcol);
                    String pct = Math.round(frac * 100) + "%";
                    g.text(pct, w - 10 - g.width(pct, 11, true), ry + 2, 11, dcol, true);
                }
                return new float[]{w, h};
            }
            case "cooldowns" -> {
                List<GameState.Cooldown> cds = s.cooldowns;
                if (cds.isEmpty() && sample) {
                    cds = List.of(
                            new GameState.Cooldown("Ender Pearl", "ender_pearl", 0.75f),
                            new GameState.Cooldown("Golden Apple", "golden_apple", 0.40f));
                }
                if (cds.isEmpty()) return new float[]{0, 0};
                float w = 160, rowH = 24;
                for (GameState.Cooldown c : cds) {
                    String label = g.font.supports(c.name()) ? c.name() : readableId(c.itemId());
                    String pct = Math.round(c.left() * 100) + "%";
                    w = Math.max(w, 34 + g.width(label, 11, false) + g.width(pct, 11, true) + 20);
                }
                float h = 26 + cds.size() * rowH + 4;
                panel(g, w, h);
                g.text(l.tr("Перезарядки", "Перезарядки", "Cooldowns"), 12, 5, 12, accent, true);
                for (int i = 0; i < cds.size(); i++) {
                    GameState.Cooldown c = cds.get(i);
                    float ry = 26 + i * rowH;
                    float frac = Math.max(0, Math.min(1, c.left()));
                    String label = g.font.supports(c.name()) ? c.name() : readableId(c.itemId());
                    String pct = Math.round(frac * 100) + "%";
                    drawItemIcon(g, c.itemId(), 12, ry + 1);
                    g.text(label, 32, ry + 1, 11, white, false);
                    g.text(pct, w - 10 - g.width(pct, 11, true), ry + 1, 11, grey, true);
                    g.rect(32, ry + 16, w - 42, 3, 1.5f, 0x30FFFFFF);
                    if (frac > 0) g.rect(32, ry + 16, Math.max(3, (w - 42) * frac), 3, 1.5f, accent);
                }
                return new float[]{w, h};
            }
            case "inventory" -> {
                float cell = 24, gap = 3, pad = 10;
                float w = pad * 2 + 9 * cell + 8 * gap;
                float h = 26 + 3 * cell + 2 * gap + pad;
                // Hollow neon frame + title bar only (real Minecraft 16x16 item textures render inside via HudRenderCallback!)
                g.rect(0, 0, w, 23, 8, 0xD8101820);
                g.rect(0, 6, 3, 12, 1.5f, accent);
                g.text(l.tr("Інвентар", "Инвентарь", "Inventory"), 12, 5, 12, accent, true);
                g.border(0, 0, w, h, 8, 1.4f, Theme.alpha(accent, 0.72f));
                if (sample) {
                    // Editor preview slots (no live HudRenderCallback items in editor)
                    g.rect(0, 23, w, h - 23, 6, 0x80080C12);
                    for (int r = 0; r < 3; r++) {
                        for (int colIdx = 0; colIdx < 9; colIdx++) {
                            int idx = r * 9 + colIdx;
                            float sx = pad + colIdx * (cell + gap);
                            float sy = 25 + r * (cell + gap);
                            g.rect(sx, sy, cell, cell, 4.5f, 0x70080C12);
                            g.border(sx, sy, cell, cell, 4.5f, 0.9f, Theme.alpha(0xFFFFFF, 0.12f));
                            if (idx == 0) drawItemIcon(g, "diamond_sword", sx + 5, sy + 5);
                            else if (idx == 1) drawItemIcon(g, "totem_of_undying", sx + 5, sy + 5);
                            else if (idx == 2) drawSphereIcon(g, "Сфера Андромеди", sx + 5, sy + 5);
                            else if (idx == 3) drawItemIcon(g, "ender_pearl", sx + 5, sy + 5);
                        }
                    }
                }
                return new float[]{w, h};
            }
            case "potions" -> {
                List<String[]> rows = new java.util.ArrayList<>();
                for (GameState.Effect e : s.effects)
                    rows.add(new String[]{g.font.supports(e.name()) ? e.name() + (e.level() > 1 ? " " + e.level() : "") : "Effect " + e.level(),
                            e.seconds() < 0 ? "∞" : String.format("%d:%02d", e.seconds() / 60, e.seconds() % 60)});
                if (rows.isEmpty() && sample) rows.add(new String[]{l.tr("Приклад", "Пример", "Sample"), "1:30"});
                if (rows.isEmpty()) return new float[]{0, 0};
                float w = 150;
                for (String[] r : rows) w = Math.max(w, g.width(r[0], 11, false) + g.width(r[1], 11, true) + 36);
                float h = 26 + rows.size() * 17 + 4;
                panel(g, w, h);
                g.text(l.tr("Зілля", "Зелья", "Potions"), 12, 5, 12, accent, true);
                for (int i = 0; i < rows.size(); i++) {
                    g.text(rows.get(i)[0], 12, 26 + i * 17, 11, white, false);
                    g.text(rows.get(i)[1], w - 10 - g.width(rows.get(i)[1], 11, true), 26 + i * 17, 11, grey, true);
                }
                return new float[]{w, h};
            }
            default -> {
                cap(g, "W", 34, 0, 32, s.w);
                cap(g, "A", 0, 34, 32, s.a);
                cap(g, "S", 34, 34, 32, s.s);
                cap(g, "D", 68, 34, 32, s.d);
                cap(g, "LMB " + s.lcps, 0, 68, 49, s.lmb);
                cap(g, "RMB " + s.rcps, 51, 68, 49, s.rmb);
                cap(g, "SPACE", 0, 102, 100, s.space);
                return new float[]{100, 134};
            }
        }
    }

    private void cap(Gfx g, String label, float x, float y, float w, boolean down) {
        g.rect(x, y, w, 32, 6, down ? Theme.alpha(app.theme().accent, 0.85f) : 0xB0101820);
        g.text(label, x + (w - g.width(label, 11, true)) / 2, y + 9, 11, 0xFFF2F4F8, true);
    }
}
