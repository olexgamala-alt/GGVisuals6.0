package dev.ggvisuals.core;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Official OAuth device-code sign-in: the password is typed only on microsoft.com.
 * Needs an Azure application (client) id that Mojang has approved for the Minecraft API.
 */
public final class MicrosoftAuth {
    public record Profile(String name, String uuid, String accessToken) {}

    public volatile String userCode, url, error;
    public volatile Profile result;
    public volatile boolean running;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

    public void start(String clientId) {
        if (running) return;
        running = true;
        userCode = url = error = null;
        result = null;
        Thread t = new Thread(() -> {
            try {
                run(clientId.trim());
            } catch (Exception e) {
                error = e.getMessage();
            } finally {
                running = false;
            }
        }, "ggvisuals-auth");
        t.setDaemon(true);
        t.start();
    }

    public void cancel() { running = false; userCode = null; }

    private void run(String id) throws IOException, InterruptedException {
        String base = "https://login.microsoftonline.com/consumers/oauth2/v2.0/";
        String code = post(base + "devicecode", "application/x-www-form-urlencoded",
                "client_id=" + enc(id) + "&scope=" + enc("XboxLive.signin offline_access"));
        String device = need(code, "device_code");
        url = need(code, "verification_uri");
        userCode = need(code, "user_code");
        long end = System.currentTimeMillis() + 900_000;
        String ms = null;
        while (ms == null) {
            if (!running || System.currentTimeMillis() > end) throw new IOException("cancelled or expired");
            Thread.sleep(5000);
            String r = send(HttpRequest.newBuilder(URI.create(base + "token"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("grant_type=urn:ietf:params:oauth:grant-type:device_code"
                            + "&client_id=" + enc(id) + "&device_code=" + enc(device)))).body();
            ms = field(r, "access_token");
            String err = field(r, "error");
            if (ms == null && err != null && !err.equals("authorization_pending") && !err.equals("slow_down"))
                throw new IOException(err);
        }
        String xbl = post("https://user.auth.xboxlive.com/user/authenticate", "application/json",
                "{\"Properties\":{\"AuthMethod\":\"RPS\",\"SiteName\":\"user.auth.xboxlive.com\",\"RpsTicket\":\"d="
                        + ms + "\"},\"RelyingParty\":\"http://auth.xboxlive.com\",\"TokenType\":\"JWT\"}");
        String xsts = post("https://xsts.auth.xboxlive.com/xsts/authorize", "application/json",
                "{\"Properties\":{\"SandboxId\":\"RETAIL\",\"UserTokens\":[\"" + need(xbl, "Token")
                        + "\"]},\"RelyingParty\":\"rp://api.minecraftservices.com/\",\"TokenType\":\"JWT\"}");
        String mc = post("https://api.minecraftservices.com/authentication/login_with_xbox", "application/json",
                "{\"identityToken\":\"XBL3.0 x=" + need(xsts, "uhs") + ";" + need(xsts, "Token") + "\"}");
        String token = need(mc, "access_token");
        HttpResponse<String> prof = send(HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile"))
                .header("Authorization", "Bearer " + token).GET());
        if (prof.statusCode() != 200) throw new IOException("no Minecraft profile (HTTP " + prof.statusCode() + ")");
        if (running) result = new Profile(need(prof.body(), "name"), need(prof.body(), "id"), token);
    }

    private String post(String to, String type, String body) throws IOException, InterruptedException {
        HttpResponse<String> r = send(HttpRequest.newBuilder(URI.create(to)).header("Content-Type", type)
                .header("Accept", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)));
        if (r.statusCode() / 100 != 2)
            throw new IOException("HTTP " + r.statusCode() + " from " + URI.create(to).getHost());
        return r.body();
    }

    private HttpResponse<String> send(HttpRequest.Builder b) throws IOException, InterruptedException {
        return http.send(b.timeout(Duration.ofSeconds(20)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    static String field(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : null;
    }

    private static String need(String json, String key) throws IOException {
        String v = field(json, key);
        if (v == null) throw new IOException("missing " + key);
        return v;
    }
}
