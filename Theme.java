package dev.ggvisuals.core;

/** Selectable palettes. All colours are ARGB. */
public enum Theme {
    PURPLE(0xFFA855F7, 0xFF151030, 0xFF4A3766, 0xFFF2A878, 0xFF5A4A75, 0xFF151027, "Фіолетова", "Фиолетовая", "Purple"),
    BLUE(0xFF4C9BFF, 0xFF08142E, 0xFF23487C, 0xFF9FD0F0, 0xFF3A5A8A, 0xFF0A1428, "Синя", "Синяя", "Blue"),
    ORANGE(0xFFFF9640, 0xFF2A1220, 0xFF7A3440, 0xFFFFBE6E, 0xFF7C4650, 0xFF1F0E16, "Оранжева", "Оранжевая", "Orange"),
    GREEN(0xFF35D9A4, 0xFF081E22, 0xFF1C5048, 0xFFB9E6A8, 0xFF2F665C, 0xFF07191A, "Зелена", "Зелёная", "Green"),
    RED(0xFFEF4444, 0xFF26080E, 0xFF6B1624, 0xFFFF8A80, 0xFF7F1D2D, 0xFF1A050A, "Червона", "Красная", "Red");

    public final int accent, skyTop, skyMid, skyLow, farHill, nearHill;
    private final String ua, ru, en;

    Theme(int accent, int skyTop, int skyMid, int skyLow, int farHill, int nearHill, String ua, String ru, String en) {
        this.accent = accent; this.skyTop = skyTop; this.skyMid = skyMid; this.skyLow = skyLow;
        this.farHill = farHill; this.nearHill = nearHill; this.ua = ua; this.ru = ru; this.en = en;
    }

    public String label(Lang l) { return l.tr(ua, ru, en); }

    public static int alpha(int color, float a) {
        int v = Math.max(0, Math.min(255, Math.round(a * 255)));
        return v << 24 | color & 0xFFFFFF;
    }

    public static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            float x = a >>> shift & 255, y = b >>> shift & 255;
            out |= Math.round(x + (y - x) * t) << shift;
        }
        return out;
    }
}
