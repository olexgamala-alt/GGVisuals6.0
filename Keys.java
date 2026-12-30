package dev.ggvisuals.core;

/** GLFW key codes used by the UI, without depending on GLFW. */
public final class Keys {
    public static final int NONE = 0, ESC = 256, ENTER = 257, TAB = 258, BACKSPACE = 259, DELETE = 261, RSHIFT = 344;

    public static String name(int k) {
        if (k == NONE) return "—";
        if (k >= 'A' && k <= 'Z' || k >= '0' && k <= '9') return String.valueOf((char) k);
        if (k >= 290 && k <= 314) return "F" + (k - 289);
        if (k >= 320 && k <= 329) return "Num" + (k - 320);
        return switch (k) {
            case 32 -> "Space";
            case 258 -> "Tab";
            case 260 -> "Insert";
            case 266 -> "PgUp";
            case 267 -> "PgDn";
            case 268 -> "Home";
            case 269 -> "End";
            case 280 -> "Caps";
            case 340 -> "LShift";
            case 341 -> "LCtrl";
            case 342 -> "LAlt";
            case 344 -> "RShift";
            case 345 -> "RCtrl";
            case 346 -> "RAlt";
            default -> "#" + k;
        };
    }
}
