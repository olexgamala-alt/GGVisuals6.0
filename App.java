package dev.ggvisuals.core;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Whole client state plus immediate-mode input handling for all screens. */
public final class App {
    public enum Screen { NONE, MENU, ACCOUNTS, CLIENT, HUD_EDITOR, PACKS }

    private record Hit(float x, float y, float w, float h, Consumer<float[]> press, Consumer<float[]> drag) {}
    private record Toast(String text, double born) {}

    public final Config cfg;
    public final Accounts accounts;
    public final Platform platform;
    public final List<Feature> features = Feature.all();
    public final Hud hud = new Hud(this);
    public final WorldFx fx = new WorldFx();
    public final MicrosoftAuth microsoft = new MicrosoftAuth();
    private final Views views = new Views(this);

    public Screen screen = Screen.NONE;
    private Screen editorReturn = Screen.CLIENT;
    private Screen packsReturn = Screen.CLIENT;
    public double now;
    float dt, vw, vh, mx, my, unit = 1;
    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Float> anim = new HashMap<>();
    private final List<Toast> toasts = new ArrayList<>();
    private float[] clip;
    private Consumer<float[]> dragging;
    String focus = "", binding = "";

    public App(Path configFile, Platform platform) {
        this.cfg = new Config(configFile);
        this.accounts = new Accounts(cfg);
        this.platform = platform;
    }

    public Theme theme() { return Theme.values()[index("ui.theme", Theme.values().length)]; }
    public Lang lang() { return Lang.values()[index("ui.lang", Lang.values().length)]; }
    private int index(String key, int n) { return Math.floorMod((int) cfg.num(key, 0), n); }
    public String tr(String ua, String ru, String en) { return lang().tr(ua, ru, en); }

    public Feature feature(String id) {
        for (Feature f : features) if (f.id.equals(id)) return f;
        throw new IllegalArgumentException(id);
    }
    public boolean on(String id) { return cfg.bool("f." + id + ".on", feature(id).defaultOn); }
    public void toggle(String id) {
        cfg.set("f." + id + ".on", !on(id));
        cfg.save();
        if (on("notifications")) toast(feature(id).name + (on(id) ? " ✓" : " ×"));
    }
    private Feature.Setting setting(String id, String key) {
        for (Feature.Setting s : feature(id).settings) if (s.key().equals(key)) return s;
        throw new IllegalArgumentException(id + "." + key);
    }
    public float value(String id, String key) {
        Feature.Setting s = setting(id, key);
        return Math.max(s.min(), Math.min(s.max(), cfg.num("f." + id + "." + key, s.def())));
    }
    public int choice(String id, String key) { return Math.round(value(id, key)); }
    public String text(String id, String key) { return cfg.get("f." + id + "." + key, setting(id, key).defText()); }
    public int key(String id, String key) { return (int) cfg.num("f." + id + "." + key, Keys.NONE); }
    public int menuKey() { return (int) cfg.num("ui.menukey", Keys.RSHIFT); }

    public void toast(String text) {
        toasts.add(new Toast(text, now));
        if (toasts.size() > 4) toasts.remove(0);
    }

    public void open(Screen s) {
        screen = s;
        focus = "";
        binding = "";
        dragging = null;
        hits.clear();
        if (s != Screen.NONE) anim.put("fade", 0f);
        cfg.save();
    }

    public void openEditor() {
        editorReturn = screen;
        open(Screen.HUD_EDITOR);
    }
    public void openPacks() {
        packsReturn = screen;
        open(Screen.PACKS);
    }

    /** Smoothly moves an animated value towards target. */
    float anim(String id, float target) {
        float v = anim.getOrDefault(id, id.equals("fade") ? 0f : target);
        v += (target - v) * Math.min(1, dt * 14);
        if (Math.abs(target - v) < 0.002f) v = target;
        anim.put(id, v);
        return v;
    }
    void seed(String id, float v) { anim.putIfAbsent(id, v); }

    boolean hover(Gfx g, float x, float y, float w, float h) {
        float px = g.px(x), py = g.py(y);
        return inClip(mx, my) && mx >= px && my >= py && mx < px + w * g.scale() && my < py + h * g.scale();
    }
    private boolean inClip(float x, float y) {
        return clip == null || x >= clip[0] && y >= clip[1] && x < clip[0] + clip[2] && y < clip[1] + clip[3];
    }
    void clip(Gfx g, float x, float y, float w, float h) {
        g.clip(x, y, w, h);
        clip = new float[]{g.px(x), g.py(y), w * g.scale(), h * g.scale()};
    }
    void unclip(Gfx g) {
        g.unclip();
        clip = null;
    }

    /** Registers a clickable area. Callbacks get the mouse in the area's UI units. */
    void area(Gfx g, float x, float y, float w, float h, Consumer<float[]> press, Consumer<float[]> drag) {
        float x0 = g.px(x), y0 = g.py(y), x1 = x0 + w * g.scale(), y1 = y0 + h * g.scale();
        if (clip != null) {
            x0 = Math.max(x0, clip[0]); y0 = Math.max(y0, clip[1]);
            x1 = Math.min(x1, clip[0] + clip[2]); y1 = Math.min(y1, clip[1] + clip[3]);
        }
        if (x1 <= x0 || y1 <= y0) return;
        float ox = g.px(0), oy = g.py(0), s = g.scale();
        hits.add(new Hit(x0, y0, x1 - x0, y1 - y0,
                press == null ? null : m -> press.accept(new float[]{(m[0] - ox) / s, (m[1] - oy) / s, m[2]}),
                drag == null ? null : m -> drag.accept(new float[]{(m[0] - ox) / s, (m[1] - oy) / s, m[2]})));
    }
    void click(Gfx g, float x, float y, float w, float h, Runnable r) {
        area(g, x, y, w, h, m -> r.run(), null);
    }

    public void frame(Gfx g, GameState state, float width, float height, float mouseX, float mouseY, double time) {
        dt = (float) Math.max(0, Math.min(0.1, time - now));
        now = time;
        mx = mouseX;
        my = mouseY;
        unit = Math.max(0.5f, Math.min(width / 1344f, height / 756f));
        vw = width / unit;
        vh = height / unit;
        hits.clear();

        if (screen == Screen.NONE || screen == Screen.CLIENT || screen == Screen.HUD_EDITOR) {
            fx.draw(g, state, this, now, width, height);
        }
        g.push(0, 0, unit);
        if (screen == Screen.NONE && state.world) hud.draw(g, state, vw, vh, false);
        g.pop();
        if (screen == Screen.NONE) fx.overlay(g, state, this, now, width, height);
        g.push(0, 0, unit);
        switch (screen) {
            case MENU -> views.menu(g);
            case ACCOUNTS -> views.accounts(g);
            case CLIENT -> views.client(g, state);
            case HUD_EDITOR -> views.editor(g, state);
            case PACKS -> views.packs(g);
            default -> { }
        }
        toasts.removeIf(t -> now - t.born() > 2.5);
        float ty = vh - 110;
        for (Toast t : toasts) {
            float a = (float) Math.min(1, Math.min((now - t.born()) * 6, (2.5 - (now - t.born())) * 3));
            float w = g.width(t.text(), 13, false) + 28;
            g.rect(vw - w - 16 + (1 - a) * 30, ty, w, 30, 8, Theme.alpha(0x101820, 0.9f * a));
            g.text(t.text(), vw - w - 2 + (1 - a) * 30, ty + 7, 13, Theme.alpha(0xFFFFFF, a), false);
            ty -= 36;
        }
        g.pop();
    }

    /** button: 0 left, 1 right. */
    public void press(float x, float y, int button) {
        focus = "";
        binding = "";
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (x >= h.x() && y >= h.y() && x < h.x() + h.w() && y < h.y() + h.h()) {
                dragging = h.drag();
                if (h.press() != null) h.press().accept(new float[]{x, y, button});
                return;
            }
        }
    }
    public void drag(float x, float y) {
        if (dragging != null) dragging.accept(new float[]{x, y, 0});
    }
    public void release() {
        if (dragging != null) {
            dragging = null;
            cfg.save();
        }
    }
    public void scroll(float x, float y, double delta) {
        views.scroll(x / unit, y / unit, (float) delta);
    }

    /** Returns true when the key was used by the UI. */
    public boolean keyDown(int code) {
        if (!binding.isEmpty()) {
            bind(binding, code);
            binding = "";
            return true;
        }
        if (!focus.isEmpty()) {
            if (code == Keys.BACKSPACE) {
                String v = views.fieldValue(focus);
                if (!v.isEmpty()) views.fieldChange(focus, v.substring(0, v.length() - 1));
                return true;
            }
            if (code == Keys.ESC || code == Keys.ENTER || code == Keys.TAB) {
                focus = "";
                cfg.save();
                return true;
            }
            return true;
        }
        if (screen == Screen.NONE) return false;
        if (code == Keys.ESC || code == menuKey() && (screen == Screen.CLIENT || screen == Screen.HUD_EDITOR || screen == Screen.PACKS)) {
            switch (screen) {
                case ACCOUNTS -> { microsoft.cancel(); open(Screen.MENU); }
                case HUD_EDITOR -> open(editorReturn);
                case PACKS -> open(packsReturn);
                case CLIENT -> platform.closeUi();
                default -> { }
            }
            return true;
        }
        return false;
    }

    public void typed(int codepoint) {
        if (focus.isEmpty() || codepoint < 32 || codepoint == 127 || codepoint > 0xFFFF) return;
        String v = views.fieldValue(focus);
        if (v.length() < views.fieldLimit(focus)) views.fieldChange(focus, v + (char) codepoint);
    }

    /** Assigns a key unless something else already uses it. Esc cancels, Delete unbinds. */
    public boolean bind(String target, int code) {
        if (code == Keys.ESC) return false;
        if (code == Keys.DELETE || code == Keys.BACKSPACE) {
            if (target.equals("ui.menukey")) return false;
            cfg.remove(target);
            cfg.save();
            return true;
        }
        if (!target.equals("ui.menukey") && code == menuKey()) {
            toast(tr("Клавіша меню зайнята", "Клавиша меню занята", "That is the menu key"));
            return false;
        }
        for (Feature f : features) for (Feature.Setting s : f.settings) {
            String k = "f." + f.id + "." + s.key();
            if (s.kind() == Feature.Kind.KEY && !k.equals(target) && (int) cfg.num(k, 0) == code) {
                toast(tr("Вже зайнято: ", "Уже занято: ", "Already used by ") + f.name);
                return false;
            }
        }
        cfg.set(target, (float) code);
        cfg.save();
        return true;
    }

    public void resetAll() {
        cfg.removePrefix("f.");
        cfg.removePrefix("hud.");
        cfg.remove("ui.menukey");
        cfg.save();
        toast(tr("Налаштування скинуто", "Настройки сброшены", "Settings reset"));
    }
}
