package com.hfstudio.minopp.render;

import com.hfstudio.minopp.data.StackData;
import com.hfstudio.minopp.block.TableEntity;
import net.minecraft.core.BlockPos;
import com.hfstudio.minopp.data.TagValues;
import com.hfstudio.minopp.gui.SettingsPanel;
import com.hfstudio.minopp.gui.LobbyPanel;
import com.hfstudio.minopp.gui.PlayPanel;
import com.hfstudio.minopp.gui.BotPanel;
import com.hfstudio.minopp.gui.CoveredScreen;
import com.hfstudio.minopp.gui.PlatformBotNames;
import com.hfstudio.minopp.gui.BotSettings;
import com.hfstudio.minopp.gui.SettingsNetwork;
import com.hfstudio.minopp.gui.PlatformSettingsCanvas;
import com.hfstudio.minopp.data.GameData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import com.hfstudio.minopp.gui.TableClick;
import com.hfstudio.minopp.gui.SettingsClose;
import com.hfstudio.minopp.gui.TableSelection;
import com.hfstudio.minopp.gui.TableDebug;
import com.hfstudio.minopp.gui.TableDoubt;
import com.hfstudio.minopp.gui.DecisionReply;
import com.hfstudio.minopp.gui.TableDecision;
import com.hfstudio.minopp.gui.TableColorHover;
import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.HandAction;

import java.util.UUID;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class TableScreen extends ContainerScreen implements CoveredScreen {
    private final PlatformSettingsCanvas settingsCanvas = new PlatformSettingsCanvas();
    private SettingsPanel settings;
    private LobbyPanel lobby;
    private PlayPanel play;
    private PlayPanel savedPlay;
    private BotPanel bot;
    private long displayedView;
    private boolean covered;
    private int settingsWidth, settingsHeight;

    public TableScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        settingsWidth = 0;
        if (bot != null) bot.resize(width, height);
        if (lobby != null) lobby.init();
        if (play != null) play.init();
        else if (savedPlay != null) savedPlay.init();
    }

    public boolean isSeatPanel() {
        String panel = TagValues.string(StackData.get(stack(49), "panel"));
        return panel.equals("seats") || panel.equals("settings");
    }

    public boolean isHandPanel() {
        return "hand".equals(TagValues.string(StackData.get(stack(49), "panel")));
    }

    public boolean drawsGameHud() {
        String panel = TagValues.string(StackData.get(stack(49), "panel"));
        return panel.equals("hand") || panel.equals("choice") || panel.equals("overview") || panel.equals("revealed");
    }

    private ItemStack stack(int slot) {
        return menu.getSlot(slot).getItem();
    }

    @Override
    public void render(GuiGraphics graphics, int x, int y, float partialTick) {
        ItemStack header = stack(49);
        String panel = TagValues.string(StackData.get(header, "panel"));
        if (panel.isEmpty()) return;
        displayedView = TagValues.number(StackData.get(header, "menuView")).longValue();
        if (TagValues.getInt(StackData.get(header, "closeGameView")) != 0) {
            minecraft.player.closeContainer();
            return;
        }
        if ("bot".equals(panel) && StackData.get(header, "botConfig") instanceof CompoundTag tag) {
            closePlay();
            closeSettings();
            lobby = null;
            settingsCanvas.begin(graphics);
            if (bot == null) {
                GameData config = new GameData(tag);
                bot = new BotPanel(settingsCanvas, config, PlatformBotNames.source(config), (draft, remove) ->
                        SettingsNetwork.send(new BotSettings(menu.containerId, config.getLong("view"), draft.tag(), remove)),
                        () -> minecraft.player.closeContainer());
            }
            bot.draw(width, height, x, y);
            return;
        }
        if (bot != null) bot.close();
        bot = null;
        if ("seats".equals(panel) && StackData.get(header, "settings") instanceof CompoundTag tag) {
            closePlay();
            closeSettings();
            settingsCanvas.begin(graphics);
            if (lobby == null)
                lobby = new LobbyPanel(settingsCanvas, this::stack, (slot, button) -> activate(slot, button), () -> minecraft.player.closeContainer());
            lobby.draw(new GameData(tag), width, height, x, y);
            return;
        }
        lobby = null;
        if ("settings".equals(panel) && StackData.get(header, "settings") instanceof CompoundTag tag) {
            suspendPlay();
            GameData snapshot = new GameData(tag);
            if (settings == null) {
                settings = new SettingsPanel(settingsCanvas, this::requestSettingsClose, SettingsPanel.Tab.valueOf(snapshot.getString("initialTab")));
                settingsWidth = 0;
            }
            settingsCanvas.begin(graphics);
            settings.updateHeader(snapshot);
            var table = minecraft.level.getBlockEntity(BlockPos.of(snapshot.getLong("pos")));
            settings.updateGame(table instanceof TableEntity value ? value.game() : null);
            if (settingsWidth != width || settingsHeight != height) {
                settings.resize(width, height);
                settingsWidth = width;
                settingsHeight = height;
            }
            settings.render(x, y, partialTick);
            return;
        }
        closeSettings();
        if (StackData.get(header, "gameView") instanceof CompoundTag tag) {
            settingsCanvas.begin(graphics);
            if (play == null && savedPlay != null) {
                play = savedPlay;
                savedPlay = null;
            }
            if (play == null)
                play = new PlayPanel(settingsCanvas, this::stack, this::activate, this::select, this::debug, this::doubt, this::answer, this::hoverColor, () -> minecraft.player.closeContainer());
            play.draw(panel, new GameData(tag), width, height, x, y);
            return;
        }
        closePlay();
    }

    private boolean inputReady() {
        ItemStack header = stack(49);
        if (TagValues.getInt(StackData.get(header, "closeGameView")) != 0) {
            minecraft.player.closeContainer();
            return false;
        }
        return (play != null || settings != null || lobby != null || bot != null)
                && StackData.get(header, "menuView") instanceof LongTag view
                && TagValues.number(view).longValue() == displayedView;
    }

    private void select(int[] ids) {
        SettingsNetwork.send(new TableSelection(menu.containerId, displayedView, ids, ControlBindings.shoutHeld(), ControlBindings.held(HandAction.FLEX_MODIFIER)));
    }

    private void debug(String action) {
        SettingsNetwork.send(new TableDebug(menu.containerId, displayedView, action));
    }

    private void hoverColor(boolean active, int hovered) {
        SettingsNetwork.send(new TableColorHover(menu.containerId, displayedView, active, hovered));
    }

    private void answer(DecisionReply reply) {
        SettingsNetwork.send(new TableDecision(menu.containerId, displayedView, reply));
    }

    private void doubt(UUID target) {
        SettingsNetwork.send(new TableDoubt(menu.containerId, displayedView, target));
    }

    private void activate(int slot) {
        activate(slot, 0);
    }

    private void activate(int slot, int button) {
        if (slot < 0) return;
        SettingsNetwork.send(new TableClick(menu.containerId, slot, displayedView, ControlBindings.shoutHeld(), button));
    }

    private void requestSettingsClose() {
        if (StackData.get(stack(49), "settings") instanceof CompoundTag tag)
            SettingsNetwork.send(new SettingsClose(menu.containerId, new GameData(tag).getLong("settingsSession")));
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
        if (settings == null) return;
        settings.onGuiClosed();
        settings = null;
    }

    @Override
    public void removed() {
        if (bot != null) bot.close();
        if (covered) {
            suspendPlay();
            return;
        }
        closeSettings();
        closePlay();
        super.removed();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (bot != null) bot.tick();
        if (play != null) play.tick();
    }

    private int inputModifiers() {
        return (hasShiftDown() ? GLFW.GLFW_MOD_SHIFT : 0) | (hasControlDown() ? GLFW.GLFW_MOD_CONTROL : 0);
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        if (!inputReady()) return true;
        if (bot != null) {
            bot.key(character, 0, modifiers);
            return true;
        }
        if (play != null) {
            play.key(character, 0, modifiers);
            return true;
        }
        if (settings == null) return super.charTyped(character, modifiers);
        settings.keyTyped(character, 0, modifiers);
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!inputReady()) return true;
        if (bot != null) {
            bot.drag((int) x);
            return true;
        }
        if (play != null) {
            play.drag((int) x, (int) y, button);
            return true;
        }
        if (settings == null) return super.mouseDragged(x, y, button, dx, dy);
        settings.mouseClickMove((int) x, (int) y, button, 0);
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (bot != null) {
            bot.release();
            return true;
        }
        if (play != null) {
            PlayPanel released = play;
            if (inputReady()) released.release((int) x, (int) y, button);
            else released.release(button);
            return true;
        }
        if (settings == null) return super.mouseReleased(x, y, button);
        settings.mouseReleased((int) x, (int) y, button);
        return true;
    }

    public boolean mouseScrolled(double x, double y, double vertical) {
        if (!inputReady()) return true;
        if (play != null) play.scroll((int) x, (int) y, vertical);
        else if (settings != null) settings.scrollMouse(vertical);

        return true;
    }

    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return mouseScrolled(x, y, vertical);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (!inputReady()) return true;
        if (bot != null) {
            bot.click((int) x, (int) y, button, inputModifiers());
            return true;
        }
        if (settings != null) {
            settings.mouseClicked((int) x, (int) y, button, inputModifiers());
            return true;
        }
        if (play != null) {
            play.click((int) x, (int) y, button, inputModifiers());
            return true;
        }
        if (lobby != null) {
            lobby.click((int) x, (int) y, button);
            return true;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (!inputReady()) return true;
        if (bot != null) {
            bot.key((char) 0, key, modifiers);
            return true;
        }
        if (settings != null) {
            settings.keyTyped((char) 0, key, modifiers);
            return true;
        }
        if (play != null) {
            play.key((char) 0, key, scanCode, modifiers);
            return true;
        }
        if (lobby != null) {
            lobby.key(key, (modifiers & GLFW.GLFW_MOD_SHIFT) != 0);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        if (settings != null) settings.releaseKey();
        if (play != null) play.releaseKey(key);
        if (savedPlay != null) savedPlay.releaseKey(key);
        return super.keyReleased(key, scanCode, modifiers);
    }
}
