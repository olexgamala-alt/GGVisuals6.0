import dev.ggvisuals.core.*;
import java.io.File;
import java.nio.file.*;
import javax.imageio.ImageIO;

public class UiTest {
    static int checks, failures;
    static void check(boolean ok, String what) {
        checks++;
        if (!ok) { failures++; System.out.println("FAIL " + what); }
    }
    static String called = "", session = "";
    static final Platform P = new Platform() {
        public String playerName() { return "Steve"; }
        public void openMultiplayer() { called = "multi"; }
        public void openSingleplayer() { called = "single"; }
        public void openSettings() { called = "settings"; }
        public void quit() { called = "quit"; }
        public void closeUi() { called = "close"; }
        public void openUrl(String u) {}
        public boolean inWorld() { return false; }
        public boolean setSession(String n, String u, String t) { session = n; return true; }
    };
    static final Font FONT = new Font();
    static App app;
    static double time = 1;
    static GameState state = new GameState();

    static SoftGfx draw() {
        SoftGfx g = null;
        for (int i = 0; i < 3; i++) {
            g = new SoftGfx(FONT, 1344, 756);
            app.frame(g, state, 1344, 756, -100, -100, time += 0.5);
        }
        return g;
    }
    static void click(float x, float y) { draw(); app.press(x, y, 0); app.release(); }
    static void type(String s) { s.chars().forEach(app::typed); }
    static void shot(String name) throws Exception { ImageIO.write(draw().image(), "png", new File("shots/" + name + ".png")); }

    public static void main(String[] args) throws Exception {
        new File("shots").mkdirs();
        Path cfg = Files.createTempDirectory("gg").resolve("settings.properties");
        for (File src : new File("src/main/java/dev/ggvisuals/core").listFiles())
            for (char ch : Files.readString(src.toPath()).toCharArray())
                if (ch > 126) check(ch == '?' || FONT.glyph(ch, false) != FONT.glyph('?', false), "no glyph for " + ch + " in " + src.getName());
        app = new App(cfg, P);
        app.open(App.Screen.MENU);
        shot("1-menu");

        click(200, 314); check(called.equals("multi"), "multiplayer button");
        click(200, 374); check(called.equals("single"), "singleplayer button");
        click(200, 434); check(called.equals("settings"), "settings button");
        click(200, 554); check(called.equals("quit"), "exit button");
        click(1250, 50);                    // theme dropdown
        shot("2-themes");
        click(1250, 122); check(app.theme() == Theme.BLUE, "theme from dropdown " + app.theme());
        click(1135, 50); check(app.lang() == Lang.EN, "language EN " + app.lang());
        click(995, 50); check(app.lang() == Lang.UA, "language UA " + app.lang());

        click(200, 494); check(app.screen == App.Screen.ACCOUNTS, "accounts button");
        click(400, 202); type("GG_Player");
        click(400, 248); type("123");
        click(400, 296); check(app.accounts.names().isEmpty(), "short password rejected");
        click(400, 248); type("456");
        click(400, 296); check(app.accounts.names().contains("GG_Player"), "registration");
        check(session.equals("GG_Player"), "session switched after registration");
        String saved = Files.readString(cfg);
        check(!saved.contains("123456"), "password not stored in plain text");
        check(app.accounts.check("gg_player", "123456") == Accounts.Result.OK, "login");
        check(app.accounts.check("GG_Player", "654321") == Accounts.Result.WRONG_PASSWORD, "wrong password");
        check(app.accounts.register("gg_PLAYER", "abcdef") == Accounts.Result.EXISTS, "duplicate name");
        check(app.accounts.register("x y", "") == Accounts.Result.BAD_NAME, "bad name");
        check(app.accounts.register("Offline1", "") == Accounts.Result.OK, "offline profile");
        check(app.accounts.delete("GG_Player", "nope") == Accounts.Result.WRONG_PASSWORD, "delete needs password");
        shot("3-accounts");
        app.keyDown(Keys.ESC); check(app.screen == App.Screen.MENU, "esc to menu");

        click(1250, 50); click(1250, 92); check(app.theme() == Theme.GREEN || app.theme() == Theme.PURPLE, "theme");
        app.open(App.Screen.CLIENT);
        boolean before = app.on("lume");
        click(350, 115); check(app.on("lume") != before, "row toggles feature");
        click(508, 115);                    // arrow expands Lume
        check(app.on("lume") != before, "arrow does not toggle");
        draw();
        click(440, 180); check(app.choice("lume", "style") == 1, "style choice " + app.choice("lume", "style"));
        click(508, 115);
        for (int i = 0; i < 4; i++) {
            click(212 + 204 + i * 26 + 9, 711);
            check(app.theme() == Theme.values()[i], "theme dot " + i);
        }
        click(212 + 204 + 3 * 26 + 9, 711); // green, like the reference
        click(250, 711); type("tar");
        app.keyDown(Keys.ENTER);
        click(350, 115); check(app.on("targetesp"), "search filters to TargetESP");
        click(250, 711); for (int i = 0; i < 3; i++) app.keyDown(Keys.BACKSPACE); app.keyDown(Keys.ENTER);

        check(app.bind("f.lume.key", 'J'), "bind key");
        check(!app.bind("f.trail.key", 'J'), "conflict refused");
        check(!app.bind("f.trail.key", Keys.RSHIFT), "menu key refused");
        check(app.bind("f.lume.key", Keys.DELETE) && app.key("lume", "key") == Keys.NONE, "unbind");
        app.cfg.set("f.crosshair.size", 500f); check(app.value("crosshair", "size") == 90, "slider clamped");

        app.cfg.removePrefix("f.");
        for (String id : new String[]{"lume", "jumpcircle", "elytraswap", "targetesp"}) app.cfg.set("f." + id + ".on", true);
        app.open(App.Screen.CLIENT);
        time += 3;
        shot("4-client");
        click(279 + 214 + 15, 56 + 44 + 6 * 34 + 15);   // expand Crosshair
        shot("5-client-settings");
        click(279 + 214 + 15, 56 + 44 + 6 * 34 + 15);

        state.world = true;
        state.name = "Steve"; state.ping = 42; state.fps = 240; state.w = true; state.lmb = true; state.lcps = 7;
        state.armor.add(new GameState.Item("Diamond Helmet", "diamond_helmet", "HEAD", 0.9f));
        state.armor.add(new GameState.Item("Elytra", "elytra", "CHEST", 0.55f));
        state.effects.add(new GameState.Effect("Speed", 2, 95));
        state.cooldowns.add(new GameState.Cooldown("Ender Pearl", "ender_pearl", 0.6f));
        state.target = new GameState.Target("Enemy", 13, 20, 16, 61);
        state.self = new GameState.Body(0, 0, 0, 1.8f, 0.6f, 0);
        app.open(App.Screen.HUD_EDITOR);
        time += 3;
        draw();
        float[] b = app.hud.bounds[2].clone();
        app.press(b[0] + 5, b[1] + 5, 0); app.drag(605, 405); app.release();
        draw();
        check(Math.abs(app.hud.bounds[2][0] - 600) < 1.5 && Math.abs(app.hud.bounds[2][1] - 400) < 1.5, "HUD drag");
        app.scroll(610, 410, 1);
        check(app.hud.size(2) > 1.05f, "wheel resize");
        shot("6-hud-editor");
        App again = new App(cfg, P);
        check(Math.abs(again.hud.x(2) - 600f / 1344) < 0.002 && again.hud.size(2) > 1.05f, "HUD survives restart");
        check(again.theme() == app.theme() && again.on("lume"), "settings survive restart");
        check(again.accounts.names().size() == 2, "profiles survive restart");
        click(672, 73); check(app.hud.size(2) == 1, "reset HUD positions");
        app.keyDown(Keys.ESC); check(app.screen == App.Screen.CLIENT, "esc leaves editor");
        app.keyDown(Keys.RSHIFT); check(called.equals("close"), "menu key closes");

        WorldFx fx = new WorldFx();
        GameState cam = new GameState();
        cam.camY = 0; cam.camYaw = 0; cam.fov = 70;     // looking towards +Z
        fx.camera(cam, 1000, 500);
        float[] c = fx.project(0, 0, 10), r = fx.project(-2, 0, 10), u = fx.project(0, 2, 10);
        check(Math.abs(c[0] - 500) < 0.1 && Math.abs(c[1] - 250) < 0.1, "projection centre");
        check(r[0] > 500 && u[1] < 250, "projection right/up");
        check(fx.project(0, 0, -5) == null, "behind camera");
        cam.camPitch = 90; fx.camera(cam, 1000, 500);
        float[] down = fx.project(0, -5, 0);
        check(down != null && Math.abs(down[1] - 250) < 0.1, "look down");

        app.open(App.Screen.MENU);
        for (int i = 0; i < 4; i++) {
            app.cfg.set("ui.theme", (float) i);
            shot("theme-" + Theme.values()[i].name().toLowerCase());
        }
        System.out.println(checks + " checks, " + failures + " failures");
        if (failures > 0) System.exit(1);
    }
}
