package dev.ggvisuals.core;

public enum Lang {
    UA, RU, EN;
    public String tr(String ua, String ru, String en) {
        return this == UA ? ua : this == RU ? ru : en;
    }
}
