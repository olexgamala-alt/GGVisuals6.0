package dev.ggvisuals.core;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Flat persistent key/value store. A damaged file falls back to defaults. */
public final class Config {
    private final Path file;
    private final Properties p = new Properties();
    private boolean dirty;

    public Config(Path file) {
        this.file = file;
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                p.load(r);
            } catch (IOException | IllegalArgumentException e) {
                p.clear();
            }
        }
    }

    public String get(String k, String def) { return p.getProperty(k, def); }
    public void set(String k, String v) { if (!v.equals(p.setProperty(k, v))) dirty = true; }
    public boolean bool(String k, boolean def) { return Boolean.parseBoolean(get(k, Boolean.toString(def))); }
    public void set(String k, boolean v) { set(k, Boolean.toString(v)); }
    public float num(String k, float def) {
        try {
            float f = Float.parseFloat(get(k, Float.toString(def)));
            return Float.isFinite(f) ? f : def;
        } catch (NumberFormatException e) {
            return def;
        }
    }
    public void set(String k, float v) { set(k, Float.toString(v)); }
    public void remove(String k) { if (p.remove(k) != null) dirty = true; }
    public void removePrefix(String prefix) {
        if (p.keySet().removeIf(k -> ((String) k).startsWith(prefix))) dirty = true;
    }

    public void save() {
        if (!dirty) return;
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                p.store(w, "GG Visuals");
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } catch (IOException e) {
            System.err.println("[GG Visuals] cannot save " + file + ": " + e);
        }
    }
}
