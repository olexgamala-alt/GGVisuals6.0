package dev.ggvisuals.core;

import java.util.ArrayDeque;

/** Drawing API of GG Visuals. Coordinates are UI units; backends receive window pixels. */
public abstract class Gfx {
    private float ox, oy, s = 1;
    private final ArrayDeque<float[]> stack = new ArrayDeque<>();
    public final Font font;
    protected Gfx(Font font) { this.font = font; }

    public void push(float x, float y, float scale) {
        stack.push(new float[]{ox, oy, s});
        ox += x * s; oy += y * s; s *= scale;
    }
    public void pop() { float[] a = stack.pop(); ox = a[0]; oy = a[1]; s = a[2]; }
    public float px(float x) { return ox + x * s; }
    public float py(float y) { return oy + y * s; }
    public float scale() { return s; }

    /** Rounded box; soft &gt; 0 draws a glow, border &gt; 0 only the outline. */
    protected abstract void box(float x, float y, float w, float h, float r, float soft, float border, int top, int bottom);
    protected abstract void segPx(float x1, float y1, float x2, float y2, float half, int color);
    protected abstract void triPx(float x1, float y1, float x2, float y2, float x3, float y3, int color);
    protected abstract void glyph(float x, float y, float w, float h, Font.Glyph g, float pxRange, int color);
    protected abstract void clipPx(float x, float y, float w, float h);
    public abstract void unclip();

    public void rect(float x, float y, float w, float h, float r, int c) { grad(x, y, w, h, r, c, c); }
    public void grad(float x, float y, float w, float h, float r, int top, int bottom) {
        box(px(x), py(y), w * s, h * s, r * s, 0, 0, top, bottom);
    }
    public void glow(float x, float y, float w, float h, float r, float size, int c) {
        box(px(x), py(y), w * s, h * s, r * s, size * s, 0, c, c);
    }
    public void border(float x, float y, float w, float h, float r, float t, int c) {
        box(px(x), py(y), w * s, h * s, r * s, 0, Math.max(1, t * s), c, c);
    }
    public void circle(float cx, float cy, float r, int c) { rect(cx - r, cy - r, r * 2, r * 2, r, c); }
    public void ring(float cx, float cy, float r, float t, int c) { border(cx - r, cy - r, r * 2, r * 2, r, t, c); }
    public void tri(float x1, float y1, float x2, float y2, float x3, float y3, int c) {
        triPx(px(x1), py(y1), px(x2), py(y2), px(x3), py(y3), c);
    }
    public void line(float x1, float y1, float x2, float y2, float t, int c) {
        segPx(px(x1), py(y1), px(x2), py(y2), Math.max(0.5f, t * s / 2), c);
    }
    public void clip(float x, float y, float w, float h) { clipPx(px(x), py(y), w * s, h * s); }

    /** y is the top of a line about 1.21 * size tall. Returns the width. */
    public float text(String str, float x, float y, float size, int c, boolean bold) {
        float k = size / Font.SIZE, pen = x;
        for (int i = 0; i < str.length(); i++) {
            Font.Glyph g = font.glyph(str.charAt(i), bold);
            if (g.w() > 0) glyph(px(pen - Font.PAD * k), py(y - Font.PAD * k), g.w() * k * s, g.h() * k * s,
                    g, Font.SPREAD * 2 * k * s, c);
            pen += g.advance() * k;
        }
        return pen - x;
    }
    public float width(String str, float size, boolean bold) {
        float w = 0;
        for (int i = 0; i < str.length(); i++) w += font.glyph(str.charAt(i), bold).advance();
        return w * size / Font.SIZE;
    }
}
