package dev.ggvisuals.mc;

import dev.ggvisuals.core.App;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Input-only screen. All visuals come from our renderer at the end of the frame. */
public final class GGScreen extends Screen {
    private final App.Screen kind;

    GGScreen(App.Screen kind) {
        super(Component.literal("GG Visuals"));
        this.kind = kind;
    }

    @Override
    protected void init() {
        App app = GGVisualsClient.app;
        if (app.screen == App.Screen.NONE) app.open(kind);
    }

    @Override
    public void removed() { GGVisualsClient.app.open(App.Screen.NONE); }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {}

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {}

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        float[] m = GGVisualsClient.mouse();
        GGVisualsClient.app.press(m[0], m[1], event.button());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        GGVisualsClient.app.release();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        float[] m = GGVisualsClient.mouse();
        GGVisualsClient.app.scroll(m[0], m[1], Math.signum(vertical));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        GGVisualsClient.app.keyDown(event.key());
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        GGVisualsClient.app.typed(event.codepoint());
        return true;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
