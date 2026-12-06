package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.block.TableBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

public class TableScreen extends GuiChest implements CoveredScreen {
    private GameSettingsScreen settings;
    private LobbyPanel lobby;
    private PlayPanel play;
    private PlayPanel savedPlay;
    private BotPanel bot;
    private long displayedView;
    private boolean covered;
    private final SettingsCanvas canvas = new PlatformSettingsCanvas();

    public TableScreen(EntityPlayer player) {
        super(player.inventory, new InventoryBasic("gui.minopp.seats.title", false, 54));
    }

    public boolean isSeatPanel() {
        var tag = stack(49).getTagCompound();
        String panel = tag == null ? "" : tag.getString("panel");
        return panel.equals("seats") || panel.equals("packs") || panel.equals("style") || panel.equals("designs") || panel.equals("gallery");
    }

    public boolean isHandPanel() {
        var tag = stack(49).getTagCompound();
        return tag != null && "hand".equals(tag.getString("panel"));
    }

    public boolean drawsGameHud() {
        var tag = stack(49).getTagCompound();
        String panel = tag == null ? "" : tag.getString("panel");
        return panel.equals("hand") || panel.equals("choice") || panel.equals("overview") || panel.equals("revealed");
    }

    private ItemStack stack(int slot) {
        return inventorySlots.getSlot(slot).getStack();
    }

    @Override
    public void drawScreen(int x, int y, float partialTick) {
        var tag = stack(49).getTagCompound();
        if (tag == null) return;
        String panel = tag.getString("panel");
        displayedView = tag.getLong("menuView");
        if (tag.getBoolean("closeGameView")) {
            mc.player.closeScreen();
            return;
        }
        if ("bot".equals(panel) && tag.hasKey("botConfig")) {
            closePlay();
            closeSettings();
            lobby = null;
            if (bot == null) {
                var config = tag.getCompoundTag("botConfig");
                bot = new BotPanel(canvas, config, PlatformBotNames.source(config), (draft, remove) ->
                        Mino.NETWORK.sendToServer(new BotSettings(inventorySlots.windowId, config.getLong("view"), draft, remove)),
                        () -> mc.player.closeScreen());
            }
            bot.draw(width, height, x, y);
            return;
        }
        if (bot != null) bot.close();
        bot = null;
        if ("seats".equals(panel)) {
            closePlay();
            closeSettings();
            if (lobby == null) lobby = new LobbyPanel(this::stack, (slot, button) -> activate(slot, button));
            lobby.draw(tag, width, height, x, y);
            return;
        }
        lobby = null;
        if ("packs".equals(panel) || "style".equals(panel) || "designs".equals(panel) || "gallery".equals(panel)) {
            suspendPlay();
            if (settings == null) {
                settings = new GameSettingsScreen(this, GameSettingsScreen.Tab.valueOf(panel.toUpperCase(Locale.ROOT)));
                settings.setWorldAndResolution(mc, width, height);
            }
            settings.updateHeader(tag);
            var table = tag.hasKey("gameView") ? TableBlock.get(mc.world, BlockPos.fromLong(tag.getCompoundTag("gameView").getLong("pos"))) : null;
            settings.updateGame(table == null ? null : table.game());
            settings.drawScreen(x, y, partialTick);
            return;
        }
        closeSettings();
        if (tag.hasKey("gameView")) {
            if (play == null && savedPlay != null) {
                play = savedPlay;
                savedPlay = null;
            }
            if (play == null)
                play = new PlayPanel(canvas, this::stack, this::activate, this::select, this::debug, this::doubt, this::answer, this::hoverColor, () -> mc.player.closeScreen());
            play.draw(panel, tag.getCompoundTag("gameView"), width, height, x, y);
            return;
        }
        closePlay();
    }

    public void backToLobby() {
        var tag = stack(49).getTagCompound();
        if (tag != null)
            Mino.NETWORK.sendToServer(new SettingsClose(inventorySlots.windowId, tag.getLong("settingsSession")));
    }

    private void suspendPlay() {
        if (play == null) return;
        play.suspend();
        savedPlay = play;
        play = null;
    }

    @Override
    public void cover() {
        covered = true;
    }

    @Override
    public void uncover() {
        covered = false;
    }

    private void closePlay() {
        if (play != null) play.close();
        if (savedPlay != null) savedPlay.close();
        play = null;
        savedPlay = null;
    }

    private void closeSettings() {
        settings = null;
    }

    @Override
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        if (settings != null) settings.setWorldAndResolution(mc, width, height);
        if (bot != null) bot.resize(width, height);
        if (lobby != null) lobby.init();
        if (play != null) play.init();
        else if (savedPlay != null) savedPlay.init();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (bot != null) bot.tick();
        if (play != null) play.tick();
    }

    @Override
    public void onGuiClosed() {
        if (bot != null) bot.close();
        if (covered) {
            suspendPlay();
            return;
        }
        Keyboard.enableRepeatEvents(false);
        closeSettings();
        closePlay();
        super.onGuiClosed();
    }

    @Override
    protected void mouseClickMove(int x, int y, int button, long time) {
        if (bot != null) {
            bot.drag(x);
            return;
        }
        if (play != null) play.drag(x, y, button);
        else if (settings != null) settings.mouseClickMove(x, y, button, time);
    }

    @Override
    protected void mouseReleased(int x, int y, int button) {
        if (bot != null) {
            bot.release();
            return;
        }
        if (play != null) {
            PlayPanel released = play;
            if (inputReady()) released.release(x, y, button);
            else released.release(button);
        } else if (settings != null) settings.mouseReleased(x, y, button);
    }

    private boolean inputReady() {
        var header = stack(49).getTagCompound();
        if (header == null) return false;
        if (header.getBoolean("closeGameView")) {
            mc.player.closeScreen();
            return false;
        }
        return (play != null || settings != null || lobby != null || bot != null)
                && header.hasKey("menuView") && header.getLong("menuView") == displayedView;
    }

    private void select(int[] ids) {
        Mino.NETWORK.sendToServer(new TableSelection(inventorySlots.windowId, displayedView, ids, ControlBindings.shoutHeld(), ControlBindings.held(HandAction.FLEX_MODIFIER)));
    }

    private void debug(String action) {
        Mino.NETWORK.sendToServer(new TableDebug(inventorySlots.windowId, displayedView, action));
    }

    private void hoverColor(boolean active, int hovered) {
        Mino.NETWORK.sendToServer(new TableColorHover(inventorySlots.windowId, displayedView, active, hovered));
    }

    private void answer(DecisionReply reply) {
        Mino.NETWORK.sendToServer(new TableDecision(inventorySlots.windowId, displayedView, reply));
    }

    private void doubt(UUID target) {
        Mino.NETWORK.sendToServer(new TableDoubt(inventorySlots.windowId, displayedView, target));
    }

    private void activate(int slot) {
        activate(slot, 0);
    }

    private void activate(int slot, int button) {
        if (slot < 0) return;
        Mino.NETWORK.sendToServer(new TableClick(inventorySlots.windowId, slot, displayedView, ControlBindings.shoutHeld(), button));
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        if (!inputReady()) return;
        if (bot != null) bot.click(x, y, button, (isShiftKeyDown() ? 1 : 0) | (isCtrlKeyDown() ? 2 : 0));
        else if (settings != null) settings.mouseClicked(x, y, button);
        else if (play != null) play.click(x, y, button, (isShiftKeyDown() ? 1 : 0) | (isCtrlKeyDown() ? 2 : 0));
        else if (lobby != null) lobby.click(x, y, button);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        if (!inputReady()) return;
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && settings != null) settings.scrollMouse();
        else if (wheel != 0 && play != null)
            play.scroll(Mouse.getEventX() * width / mc.displayWidth, height - Mouse.getEventY() * height / mc.displayHeight - 1, wheel);
    }

    @Override
    public void handleKeyboardInput() throws IOException {
        super.handleKeyboardInput();
        if (play != null && !Keyboard.getEventKeyState()) play.releaseKey(Keyboard.getEventKey());
        if (savedPlay != null && !Keyboard.getEventKeyState()) savedPlay.releaseKey(Keyboard.getEventKey());
    }

    @Override
    protected void keyTyped(char character, int key) throws IOException {
        if (!inputReady()) return;
        if (bot != null) bot.key(character, key, (isShiftKeyDown() ? 1 : 0) | (isCtrlKeyDown() ? 2 : 0));
        else if (settings != null) settings.keyTyped(character, key);
        else if (play != null) play.key(character, key, (isShiftKeyDown() ? 1 : 0) | (isCtrlKeyDown() ? 2 : 0));
        else if (key == Keyboard.KEY_ESCAPE)
            mc.player.closeScreen();
        else if (lobby != null) lobby.key(key, isShiftKeyDown());
        else super.keyTyped(character, key);
    }
}
