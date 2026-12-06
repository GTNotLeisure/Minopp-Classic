package com.hfstudio.minopp.preview;

import com.hfstudio.minopp.gui.PlatformSettingsCanvas;
import com.hfstudio.minopp.gui.SettingsField;
import com.hfstudio.minopp.gui.SettingsKeys;
import com.hfstudio.minopp.gui.SettingsPanel;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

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
    public void resize(int width, int height) {
        SettingsField focused = settings.focusedPreference();
        super.resize(width, height);
        if (focused != null && minecraft.gui.screen() == this) focused.setFocused(true);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        canvas.draw(graphics, () -> settings.render(mouseX, mouseY, partialTick));
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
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
        return (InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT) ? InputConstants.MOD_SHIFT : 0)
                | (InputConstants.isKeyDown(InputConstants.KEY_LCONTROL) || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL) ? InputConstants.MOD_CONTROL : 0);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        settings.keyTyped(event.codepoint(), 0, inputModifiers());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        SettingsField.keycode = event.keycode();
        settings.keyTyped((char) 0, event.key(), event.modifiers());
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        settings.releaseKey();
        return super.keyReleased(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        settings.mouseClicked((int) event.x(), (int) event.y(), SettingsKeys.mouseButton(event.button()), event.modifiers());
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        settings.mouseClickMove((int) event.x(), (int) event.y(), SettingsKeys.mouseButton(event.button()), 0);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        settings.mouseReleased((int) event.x(), (int) event.y(), SettingsKeys.mouseButton(event.button()));
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        settings.scrollMouse(vertical);
        return true;
    }
}
