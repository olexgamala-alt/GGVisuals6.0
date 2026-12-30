package dev.ggvisuals.core;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Local profiles. A password protects a profile inside this client only and is
 * stored as a salted PBKDF2 hash. Microsoft tokens are never written to disk.
 */
public final class Accounts {
    public enum Result { OK, BAD_NAME, EXISTS, SHORT_PASSWORD, WRONG_PASSWORD, NOT_FOUND }

    private final Config cfg;
    public Accounts(Config cfg) { this.cfg = cfg; }

    public List<String> names() {
        List<String> out = new ArrayList<>();
        for (String n : cfg.get("acc.list", "").split(",")) if (!n.isEmpty()) out.add(n);
        return out;
    }

    private String find(String name) {
        for (String n : names()) if (n.equalsIgnoreCase(name)) return n;
        return null;
    }

    public boolean hasPassword(String name) { return !cfg.get("acc." + name + ".hash", "").isEmpty(); }

    /** An empty password creates an offline profile without protection. */
    public Result register(String name, String password) {
        if (!name.matches("[A-Za-z0-9_]{3,16}")) return Result.BAD_NAME;
        if (find(name) != null) return Result.EXISTS;
        if (!password.isEmpty() && password.length() < 6) return Result.SHORT_PASSWORD;
        if (!password.isEmpty()) {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            cfg.set("acc." + name + ".salt", Base64.getEncoder().encodeToString(salt));
            cfg.set("acc." + name + ".hash", Base64.getEncoder().encodeToString(hash(password, salt)));
        }
        List<String> list = names();
        list.add(name);
        cfg.set("acc.list", String.join(",", list));
        cfg.save();
        return Result.OK;
    }

    public Result check(String name, String password) {
        String n = find(name);
        if (n == null) return Result.NOT_FOUND;
        if (!hasPassword(n)) return Result.OK;
        byte[] salt = Base64.getDecoder().decode(cfg.get("acc." + n + ".salt", ""));
        byte[] want = Base64.getDecoder().decode(cfg.get("acc." + n + ".hash", ""));
        return MessageDigest.isEqual(want, hash(password, salt)) ? Result.OK : Result.WRONG_PASSWORD;
    }

    /** The stored spelling of a name, or null. */
    public String canonical(String name) { return find(name); }

    public Result delete(String name, String password) {
        Result r = check(name, password);
        if (r != Result.OK) return r;
        String n = find(name);
        List<String> list = names();
        list.remove(n);
        cfg.set("acc.list", String.join(",", list));
        cfg.remove("acc." + n + ".salt");
        cfg.remove("acc." + n + ".hash");
        cfg.save();
        return Result.OK;
    }

    /** Same UUID that offline-mode servers derive from a nickname. */
    public static UUID offlineUuid(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] hash(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 120_000, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
