package dev.ggvisuals.mc;

import dev.ggvisuals.core.Platform;
import dev.ggvisuals.mixin.MinecraftAccessor;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.lwjgl.glfw.GLFW;

final class GamePlatform implements Platform {
    private final Minecraft mc = Minecraft.getInstance();

    public String playerName() { return mc.getUser().getName(); }
    public void openMultiplayer() { mc.setScreen(new JoinMultiplayerScreen(mc.screen)); }
    public void openSingleplayer() { mc.setScreen(new SelectWorldScreen(mc.screen)); }
    public void openSettings() { mc.setScreen(new OptionsScreen(mc.screen, mc.options)); }
    public void quit() { mc.stop(); }
    public void closeUi() { mc.setScreen(null); }
    public boolean inWorld() { return mc.level != null; }

    public void openUrl(String url) {
        GLFW.glfwSetClipboardString(GLFW.glfwGetCurrentContext(), url);
        GGVisualsClient.app.toast(GGVisualsClient.app.tr("Посилання скопійовано", "Ссылка скопирована", "Link copied"));
    }

    public boolean setSession(String name, String uuid, String accessToken) {
        if (mc.level != null) return false;
        UUID id = UUID.fromString(uuid.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
        ((MinecraftAccessor) mc).ggvisuals$setUser(new User(name, id, accessToken, Optional.empty(), Optional.empty()));
        return true;
    }
}
