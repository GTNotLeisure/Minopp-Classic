package com.hfstudio.minopp.preview;

import com.hfstudio.minopp.gui.PlatformSettingsCanvas;
import com.hfstudio.minopp.gui.SettingsPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class SettingsPreviewScreen extends Screen {
    private final Screen parent;
    private final PlatformSettingsCanvas canvas = new PlatformSettingsCanvas();
    private final SettingsPanel settings;

    public SettingsPreviewScreen(Screen parent) {
        super(Component.translatable("gui.minopp.settings.title"));
        this.parent = parent;
        settings = SettingsPanel.preview(canvas, this::onClose);
    }

    @Override
    protected void init() {
        settings.resize(width, height);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        canvas.begin(graphics);
        settings.render(mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        settings.onGuiClosed();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int inputModifiers() {
        return (hasShiftDown() ? GLFW.GLFW_MOD_SHIFT : 0) | (hasControlDown() ? GLFW.GLFW_MOD_CONTROL : 0);
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        settings.keyTyped(character, 0, modifiers);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        settings.keyTyped((char) 0, key, modifiers);
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        settings.releaseKey();
        return super.keyReleased(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        settings.mouseClicked((int) x, (int) y, button, inputModifiers());
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        settings.mouseClickMove((int) x, (int) y, button, 0);
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        settings.mouseReleased((int) x, (int) y, button);
        return true;
    }

    public boolean mouseScrolled(double x, double y, double vertical) {
        settings.scrollMouse(vertical);
        return true;
    }

    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return mouseScrolled(x, y, vertical);
    }
}
