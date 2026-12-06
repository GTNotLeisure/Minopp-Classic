package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.entity.TableBotBase;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class BotEditorScreen extends Screen implements CoveredScreen {
    private final Screen parent;
    private final PlatformSettingsCanvas canvas = new PlatformSettingsCanvas();
    private final BotPanel panel;
    private boolean returning, covered;

    private BotEditorScreen(TableBotBase bot, GameData config, Screen parent) {
        super(Component.translatable("gui.minopp.bot_config.title"));
        this.parent = parent;
        panel = new BotPanel(canvas, config,
                () -> new BotNameFields(bot.hasCustomName() ? bot.getCustomName().getString() : "", bot.getSkin()),
                (draft, remove) -> {
                    if (!remove) bot.updateSettings(draft);
                    SettingsNetwork.send(new BotEditorSave(bot.getUUID(), draft.tag(), remove));
                    if (remove) onClose();
                    else returnToParent();
                }, this::returnToParent, this::onClose);
    }

    public static void open(int entity, GameData config) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (!(mc.level.getEntity(entity) instanceof TableBotBase bot)) return;
        bot.updateSettings(config);
        Screen parent = mc.gui.screen();
        if (parent instanceof CoveredScreen covered) covered.cover();
        BotEditorScreen editor = new BotEditorScreen(bot, config, parent);
        try {
            mc.gui.setScreen(editor);
        } finally {
            if (mc.gui.screen() != editor && parent instanceof CoveredScreen covered) {
                covered.uncover();
                if (mc.gui.screen() != parent) parent.removed();
            }
        }
    }

    @Override
    protected void init() {
        returning = false;
        panel.resize(width, height);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float partialTick) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int x, int y, float partialTick) {
        canvas.draw(graphics, () -> panel.draw(width, height, x, y));
    }

    @Override
    public void tick() {
        panel.tick();
    }

    @Override
    public void cover() {
        covered = true;
    }

    @Override
    public void uncover() {
        covered = false;
    }

    private void returnToParent() {
        returning = true;
        try {
            minecraft.gui.setScreen(parent);
        } finally {
            if (minecraft.gui.screen() == this) returning = false;
            else if (minecraft.gui.screen() != parent && parent instanceof CoveredScreen) parent.removed();
        }
    }

    @Override
    public void onClose() {
        if (minecraft.player.containerMenu != minecraft.player.inventoryMenu) minecraft.player.closeContainer();
        else minecraft.gui.setScreen(null);
    }

    @Override
    public void removed() {
        panel.close();
        if (covered) return;
        if (parent instanceof CoveredScreen covered) {
            covered.uncover();
            if (!returning) parent.removed();
        }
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
        panel.key(event.codepoint(), 0, inputModifiers());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        SettingsField.keycode = event.keycode();
        panel.key((char) 0, event.key(), event.modifiers());
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        panel.click((int) event.x(), (int) event.y(), SettingsKeys.mouseButton(event.button()), event.modifiers());
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        panel.drag((int) event.x());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        panel.release();
        return true;
    }
}
