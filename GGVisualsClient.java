package dev.ggvisuals.mc;

import dev.ggvisuals.core.App;
import dev.ggvisuals.core.Feature;
import dev.ggvisuals.core.Font;
import dev.ggvisuals.core.Keys;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

public final class GGVisualsClient implements ClientModInitializer {
    public static App app;
    private static Tools tools;
    private static Snapshot snapshot;
    private static GlGfx gfx;
    private static boolean failed, leftDown, rightDown;
    private static int lastGlint = -1;
    private static final String[] GLINT_PACKS = {"glint_blue", "glint_red", "glint_green", "glint_yellow", "glint_white"};
    private static final Set<Integer> held = new HashSet<>();

    @Override
    public void onInitializeClient() {
        app = new App(FabricLoader.getInstance().getConfigDir().resolve("ggvisuals/settings.properties"), new GamePlatform());
        app.cfg.remove("acc.active"); // the game starts with the launcher account again
        tools = new Tools(app);
        snapshot = new Snapshot();
        HudRenderCallback.EVENT.register((graphics, deltaTracker) -> renderInventoryItems(graphics));

        FabricLoader.getInstance().getModContainer("ggvisuals").ifPresent(mod -> {
            for (String p : new String[]{"glint_blue", "glint_red", "glint_green", "glint_yellow", "glint_white"}) {
                ResourceManagerHelper.registerBuiltinResourcePack(
                        Identifier.fromNamespaceAndPath("ggvisuals", p), mod, ResourcePackActivationType.NORMAL);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.screen instanceof TitleScreen && !failed) mc.setScreen(new GGScreen(App.Screen.MENU));
            tools.tick();
            syncGlintPack(mc);
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && player == Minecraft.getInstance().player && entity instanceof LivingEntity) {
                app.fx.hit(GLFW.glfwGetTime());
                playHitSound();
            }
            return InteractionResult.PASS;
        });
    }


    private static void syncGlintPack(Minecraft mc) {
        if (app == null || mc.options == null || mc.getOverlay() != null) return;
        int want = app.on("hands") ? app.choice("hands", "glint") : 0;
        if (lastGlint == -1) {
            lastGlint = want;
            if (want == 0) return;
        } else if (want == lastGlint) {
            return;
        }
        lastGlint = want;
        try {
            PackRepository repo = mc.getResourcePackRepository();
            repo.reload();
            List<String> selected = new ArrayList<>(repo.getSelectedIds());
            boolean changed = selected.removeIf(id -> id.startsWith("ggvisuals:glint_") || id.equals("glint_blue")
                    || id.equals("glint_red") || id.equals("glint_green") || id.equals("glint_yellow") || id.equals("glint_white"));
            if (want > 0 && want <= GLINT_PACKS.length) {
                String packName = GLINT_PACKS[want - 1];
                String match = null;
                for (String avail : repo.getAvailableIds()) {
                    if (avail.equals("ggvisuals:" + packName) || avail.endsWith(":" + packName) || avail.equals(packName)) {
                        match = avail;
                        break;
                    }
                }
                if (match != null && !selected.contains(match)) {
                    selected.add(match);
                    changed = true;
                }
            }
            if (changed) {
                repo.setSelected(selected);
                mc.options.updateResourcePacks(repo);
            }
        } catch (Throwable ignored) { }
    }

    public static void playHitSound() {
        if (app == null || !app.on("hitsound")) return;
        String[] files = {"hit_bell.wav", "hit_pop.wav", "hit_bass.wav", "hit_click.wav"};
        int st = Math.max(0, Math.min(files.length - 1, app.choice("hitsound", "style")));
        Sounds.play(files[st], app.value("hitsound", "vol") / 100f);
    }

    /** Horizontal projection scale for Stretch feature. */
    public static float stretchFactor() {
        if (app == null || !app.on("stretch")) return 1.0f;
        int preset = app.choice("stretch", "preset");
        return switch (preset) {
            case 1 -> 0.75f;  // 4:3
            case 2 -> 0.70f;  // 5:4
            case 3 -> 0.90f;  // 16:10
            case 4 -> 1.31f;  // 21:9
            default -> Math.max(0.55f, Math.min(1.65f, 100f / Math.max(40f, app.value("stretch", "value"))));
        };
    }


    private static void renderInventoryItems(GuiGraphics graphics) {
        if (app == null || failed || !app.on("inventory")) return;
        if (app.screen != App.Screen.NONE) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        if (mc.screen != null && !(mc.screen instanceof ChatScreen)) return;

        int invIdx = -1;
        for (int i = 0; i < dev.ggvisuals.core.Hud.IDS.length; i++) {
            if ("inventory".equals(dev.ggvisuals.core.Hud.IDS[i])) { invIdx = i; break; }
        }
        if (invIdx < 0) return;

        int fw = mc.getWindow().getWidth();
        int fh = mc.getWindow().getHeight();
        double guiScale = Math.max(1.0, mc.getWindow().getGuiScale());
        float unit = Math.max(0.5f, Math.min(fw / 1344f, fh / 756f));
        float vw = fw / unit;
        float vh = fh / unit;
        float k = app.hud.size(invIdx);
        float pxX = app.hud.x(invIdx) * vw * unit;
        float pxY = app.hud.y(invIdx) * vh * unit;
        float sPx = k * unit;

        float cell = 24f, gap = 3f, pad = 10f;
        // Translucent dark backdrop behind the 9x3 grid slots
        float gx0 = (pxX) / (float) guiScale;
        float gy0 = (pxY + 23f * sPx) / (float) guiScale;
        float gx1 = (pxX + (pad * 2f + 9f * cell + 8f * gap) * sPx) / (float) guiScale;
        float gy1 = (pxY + (26f + 3f * cell + 2f * gap + pad) * sPx) / (float) guiScale;
        graphics.fill(Math.round(gx0), Math.round(gy0), Math.round(gx1), Math.round(gy1), 0xB8080C12);

        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                int slot = 9 + r * 9 + c;
                float cx = pxX + (pad + c * (cell + gap)) * sPx;
                float cy = pxY + (25f + r * (cell + gap)) * sPx;
                float cs = cell * sPx;
                int sx0 = Math.round(cx / (float) guiScale);
                int sy0 = Math.round(cy / (float) guiScale);
                int sx1 = Math.round((cx + cs) / (float) guiScale);
                int sy1 = Math.round((cy + cs) / (float) guiScale);
                graphics.fill(sx0, sy0, sx1, sy1, 0x80101620);

                ItemStack stack = mc.player.getInventory().getItem(slot);
                if (stack.isEmpty()) continue;
                // Center real 16x16 Minecraft item texture (with custom resourcepack / sphere / talisman skins!)
                int ix = Math.round((cx + (cs - 16f * (float) guiScale) / 2f) / (float) guiScale);
                int iy = Math.round((cy + (cs - 16f * (float) guiScale) / 2f) / (float) guiScale);
                graphics.renderItem(stack, ix, iy);
                graphics.renderItemDecorations(mc.font, stack, ix, iy);
            }
        }
    }

    private static int blend(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        int r = Math.round(ar + (br - ar) * t);
        int g = Math.round(ag + (bg - ag) * t);
        int bl = Math.round(ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Sky colour for the Sky feature, or 0 to keep the game's own. */
    public static int skyColor() {
        if (app == null || !app.on("sky")) return 0;
        double t = GLFW.glfwGetTime();
        int st = app.choice("sky", "style");
        return switch (st) {
            case 0 -> blend(0xFFE8734A, 0xFFFFB26B, (float) (Math.sin(t * 0.35) * 0.5 + 0.5));
            case 1 -> {
                float p = (float) (Math.sin(t * 0.45) * 0.5 + 0.5);
                yield p < 0.5f ? blend(0xFF0EA5E9, 0xFF2DD4BF, p * 2f) : blend(0xFF2DD4BF, 0xFF8B5CF6, (p - 0.5f) * 2f);
            }
            case 2 -> blend(0xFF060B24, 0xFF141B4D, (float) (Math.sin(t * 0.25) * 0.5 + 0.5));
            case 3 -> blend(0xFFE879F9, 0xFFF472B6, (float) (Math.sin(t * 0.4) * 0.5 + 0.5));
            case 4 -> blend(0xFF14B8A6, 0xFF38BDF8, (float) (Math.sin(t * 0.35) * 0.5 + 0.5));
            default -> blend(0xFF7F1D1D, 0xFFDC2626, (float) (Math.sin(t * 0.3) * 0.5 + 0.5));
        };
    }

    /** Cursor in framebuffer pixels. */
    static float[] mouse() {
        long window = GLFW.glfwGetCurrentContext();
        double[] x = new double[1], y = new double[1];
        int[] ww = new int[1], wh = new int[1], fw = new int[1], fh = new int[1];
        GLFW.glfwGetCursorPos(window, x, y);
        GLFW.glfwGetWindowSize(window, ww, wh);
        GLFW.glfwGetFramebufferSize(window, fw, fh);
        return new float[]{(float) (x[0] * fw[0] / Math.max(1, ww[0])), (float) (y[0] * fh[0] / Math.max(1, wh[0]))};
    }

    /** Called right before the finished frame is shown. */
    public static void renderFrame() {
        if (app == null || failed) return;
        try {
            frame();
        } catch (RuntimeException e) {
            failed = true;
            org.slf4j.LoggerFactory.getLogger("ggvisuals").error("Overlay disabled after an error", e);
            if (Minecraft.getInstance().screen instanceof GGScreen) Minecraft.getInstance().setScreen(null);
        }
    }

    private static void frame() {
        Minecraft mc = Minecraft.getInstance();
        long window = GLFW.glfwGetCurrentContext();
        input(mc, window);
        if (mc.getOverlay() != null) return;
        boolean ours = mc.screen instanceof GGScreen;
        boolean playing = mc.level != null && (mc.screen == null || mc.screen instanceof ChatScreen) && !mc.options.hideGui;
        if (!ours && !playing) return;
        if (gfx == null) gfx = new GlGfx(new Font());
        int[] w = new int[1], h = new int[1];
        GLFW.glfwGetFramebufferSize(window, w, h);
        if (w[0] <= 0 || h[0] <= 0) return;
        float[] m = mouse();
        app.drag(m[0], m[1]);
        gfx.begin(w[0], h[0]);
        app.frame(gfx, snapshot.take(leftDown, rightDown), w[0], h[0], m[0], m[1], GLFW.glfwGetTime());
        gfx.end();
    }

    private static boolean pressed(long window, int key, boolean active) {
        if (key == Keys.NONE) return false;
        boolean down = GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
        if (!down) {
            held.remove(key);
            return false;
        }
        return held.add(key) && active;
    }

    private static void input(Minecraft mc, long window) {
        boolean l = GLFW.glfwGetMouseButton(window, 0) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(window, 1) == GLFW.GLFW_PRESS;
        if (l && !leftDown && mc.screen == null) snapshot.clicked(true);
        if (r && !rightDown && mc.screen == null) snapshot.clicked(false);
        leftDown = l;
        rightDown = r;

        boolean active = mc.screen == null && mc.player != null && mc.gameMode != null;
        if (pressed(window, app.menuKey(), active)) {
            mc.setScreen(new GGScreen(App.Screen.CLIENT));
            return;
        }
        for (Feature f : app.features) {
            for (Feature.Setting s : f.settings) {
                if (s.kind() != Feature.Kind.KEY || !pressed(window, app.key(f.id, s.key()), active)) continue;
                if (!app.on(f.id)) continue;
                if (s.key().equals("throw")) tools.throwPearl();
                else if (s.key().equals("swap")) tools.toggleElytra();
                else if (s.key().startsWith("k")) tools.send(app.text(f.id, "t" + s.key().substring(1)));
            }
        }
    }
}
