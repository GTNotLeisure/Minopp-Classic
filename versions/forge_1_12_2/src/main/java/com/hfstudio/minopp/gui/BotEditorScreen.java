package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.entity.TableBot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.nbt.NBTTagCompound;
import org.lwjgl.input.Keyboard;

public class BotEditorScreen extends GuiScreen implements CoveredScreen {
    private final GuiScreen parent;
    private final PlatformSettingsCanvas canvas = new PlatformSettingsCanvas();
    private final BotPanel panel;
    private boolean returning, covered;

    private BotEditorScreen(TableBot bot, NBTTagCompound config, GuiScreen parent) {
        this.parent = parent;
        panel = new BotPanel(canvas, config,
                () -> new BotNameFields(bot.hasCustomName() ? bot.getCustomNameTag() : "", bot.getSkin()),
                (draft, remove) -> {
                    if (!remove) bot.updateSettings(draft);
                    Mino.NETWORK.sendToServer(new BotEditorSave(bot.getUniqueID(), draft, remove));
                    if (remove) onClose();
                    else returnToParent();
                }, this::returnToParent, this::onClose);
    }

    public static void open(int entity, NBTTagCompound config) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) return;
        if (!(mc.world.getEntityByID(entity) instanceof TableBot bot)) return;
        bot.updateSettings(config);
        GuiScreen parent = mc.currentScreen;
        if (parent instanceof CoveredScreen covered) covered.cover();
        BotEditorScreen editor = new BotEditorScreen(bot, config, parent);
        try {
            mc.displayGuiScreen(editor);
        } finally {
            if (mc.currentScreen != editor && parent instanceof CoveredScreen covered) {
                covered.uncover();
                if (mc.currentScreen != parent) parent.onGuiClosed();
            }
        }
    }

    @Override
    public void initGui() {
        returning = false;
        Keyboard.enableRepeatEvents(true);
        panel.resize(width, height);
    }

    @Override
    public void drawScreen(int x, int y, float partialTick) {
        panel.draw(width, height, x, y);
    }

    @Override
    public void updateScreen() {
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
            mc.displayGuiScreen(parent);
        } finally {
            if (mc.currentScreen == this) returning = false;
            else if (mc.currentScreen != parent && parent instanceof CoveredScreen) parent.onGuiClosed();
        }
    }

    public void onClose() {
        if (mc.player.openContainer != mc.player.inventoryContainer) mc.player.closeScreen();
        else mc.displayGuiScreen(null);
    }

    @Override
    public void onGuiClosed() {
        panel.close();
        if (covered) return;
        Keyboard.enableRepeatEvents(false);
        if (parent instanceof CoveredScreen covered) {
            covered.uncover();
            if (!returning) parent.onGuiClosed();
        }
        super.onGuiClosed();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    protected void keyTyped(char character, int key) {
        panel.key(character, key, inputModifiers());
    }

    private int inputModifiers() {
        return (isShiftKeyDown() ? 1 : 0) | (isCtrlKeyDown() ? 2 : 0);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        panel.click(x, y, button, inputModifiers());
    }

    @Override
    protected void mouseClickMove(int x, int y, int button, long time) {
        panel.drag(x);
    }

    @Override
    protected void mouseReleased(int x, int y, int button) {
        panel.release();
    }
}
