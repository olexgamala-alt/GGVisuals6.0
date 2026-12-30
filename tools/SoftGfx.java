import dev.ggvisuals.core.Font;
import dev.ggvisuals.core.Gfx;
import java.awt.image.BufferedImage;

/** Test-only CPU copy of the mod's shader, used to take screenshots without the game. */
class SoftGfx extends Gfx {
    final int w, h;
    final float[] rgb;
    private int[] clip;
    SoftGfx(Font f, int w, int h) { super(f); this.w = w; this.h = h; rgb = new float[w * h * 3]; }

    private void blend(int x, int y, int c, float a) {
        a *= (c >>> 24) / 255f;
        if (a <= 0 || clip != null && (x < clip[0] || y < clip[1] || x >= clip[0] + clip[2] || y >= clip[1] + clip[3])) return;
        int i = (y * w + x) * 3;
        for (int k = 0; k < 3; k++) rgb[i + k] += ((c >> (16 - 8 * k) & 255) - rgb[i + k]) * a;
    }
    private static float cl(float v) { return Math.max(0, Math.min(1, v)); }
    private static float sdf(float u, float v, float hw, float hh, float r) {
        float qx = Math.abs(u) - hw + r, qy = Math.abs(v) - hh + r;
        return (float) Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - r;
    }
    @Override protected void box(float x, float y, float bw, float bh, float r, float soft, float border, int top, int bottom) {
        if (bw <= 0 || bh <= 0) return;
        float hw = bw / 2, hh = bh / 2, e = soft + 1;
        r = Math.min(r, Math.min(hw, hh));
        for (int py = Math.max(0, (int) (y - e)); py < Math.min(h, y + bh + e + 1); py++) {
            float t = cl((py + 0.5f - (y - e)) / (bh + 2 * e));
            int c = dev.ggvisuals.core.Theme.mix(top, bottom, t);
            for (int px = Math.max(0, (int) (x - e)); px < Math.min(w, x + bw + e + 1); px++) {
                float d = sdf(px + 0.5f - x - hw, py + 0.5f - y - hh, hw, hh, r), a;
                if (soft > 0) { float f = 1 - cl(d / soft); a = f * f * cl(d + 1); }
                else if (border > 0) a = cl(0.5f - d) * cl(d + border + 0.5f);
                else a = cl(0.5f - d);
                if (a > 0) blend(px, py, c, a);
            }
        }
    }
    @Override protected void segPx(float x1, float y1, float x2, float y2, float half, int color) {
        float dx = x2 - x1, dy = y2 - y1, len = (float) Math.hypot(dx, dy);
        if (len < 0.001f) return;
        float ux = dx / len, uy = dy / len, hw = len / 2 + half, cx = (x1 + x2) / 2, cy = (y1 + y2) / 2, m = hw + 2;
        for (int py = Math.max(0, (int) (cy - m)); py < Math.min(h, cy + m); py++)
            for (int px = Math.max(0, (int) (cx - m)); px < Math.min(w, cx + m); px++) {
                float rx = px + 0.5f - cx, ry = py + 0.5f - cy;
                float a = cl(0.5f - sdf(rx * ux + ry * uy, -rx * uy + ry * ux, hw, half, half));
                if (a > 0) blend(px, py, color, a);
            }
    }
    @Override protected void triPx(float x1, float y1, float x2, float y2, float x3, float y3, int c) {
        float area = (x2 - x1) * (y3 - y1) - (x3 - x1) * (y2 - y1);
        if (area == 0) return;
        for (int py = Math.max(0, (int) Math.min(y1, Math.min(y2, y3))); py <= Math.min(h - 1, (int) Math.max(y1, Math.max(y2, y3))); py++)
            for (int px = Math.max(0, (int) Math.min(x1, Math.min(x2, x3))); px <= Math.min(w - 1, (int) Math.max(x1, Math.max(x2, x3))); px++) {
                float x = px + 0.5f, y = py + 0.5f;
                float a = ((x2 - x) * (y3 - y) - (x3 - x) * (y2 - y)) / area;
                float b = ((x3 - x) * (y1 - y) - (x1 - x) * (y3 - y)) / area;
                if (a >= 0 && b >= 0 && a + b <= 1) blend(px, py, c, 1);
            }
    }
    @Override protected void glyph(float x, float y, float gw, float gh, Font.Glyph g, float range, int c) {
        for (int py = Math.max(0, (int) y); py < Math.min(h, y + gh); py++)
            for (int px = Math.max(0, (int) x); px < Math.min(w, x + gw); px++) {
                float u = g.x() + (px + 0.5f - x) / gw * g.w() - 0.5f, v = g.y() + (py + 0.5f - y) / gh * g.h() - 0.5f;
                int iu = (int) Math.floor(u), iv = (int) Math.floor(v);
                float fu = u - iu, fv = v - iv;
                float s = (at(iu, iv) * (1 - fu) + at(iu + 1, iv) * fu) * (1 - fv) + (at(iu, iv + 1) * (1 - fu) + at(iu + 1, iv + 1) * fu) * fv;
                float a = cl((s - 0.5f) * range + 0.5f);
                if (a > 0) blend(px, py, c, a);
            }
    }
    private float at(int x, int y) {
        x = Math.max(0, Math.min(font.width - 1, x)); y = Math.max(0, Math.min(font.height - 1, y));
        return (font.alpha[y * font.width + x] & 255) / 255f;
    }
    @Override protected void clipPx(float x, float y, float cw, float ch) { clip = new int[]{(int) x, (int) y, (int) cw, (int) ch}; }
    @Override public void unclip() { clip = null; }

    BufferedImage image() {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int i = (y * w + x) * 3;
            img.setRGB(x, y, (int) rgb[i] << 16 | (int) rgb[i + 1] << 8 | (int) rgb[i + 2]);
        }
        return img;
    }
}
