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
import com.hfstudio.minopp.gui.SettingsField;
import com.hfstudio.minopp.gui.SettingsKeys;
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

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.input.CharacterEvent;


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

    @Override
    public void resize(int width, int height) {
        SettingsField focused = settings == null ? null : settings.focusedPreference();
        super.resize(width, height);
        if (focused != null && minecraft.gui.screen() == this) focused.setFocused(true);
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
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float partialTick) {
        // The table panels are drawn over the live world.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int x, int y, float partialTick) {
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
            if (bot == null) {
                GameData config = new GameData(tag);
                bot = new BotPanel(settingsCanvas, config, PlatformBotNames.source(config), (draft, remove) ->
                        SettingsNetwork.send(new BotSettings(menu.containerId, config.getLong("view"), draft.tag(), remove)),
                        () -> minecraft.player.closeContainer());
            }
            settingsCanvas.draw(graphics, () -> bot.draw(width, height, x, y));
            return;
        }
        if (bot != null) bot.close();
        bot = null;
        if ("seats".equals(panel) && StackData.get(header, "settings") instanceof CompoundTag tag) {
            closePlay();
            closeSettings();
            if (lobby == null)
                lobby = new LobbyPanel(settingsCanvas, this::stack, (slot, button) -> activate(slot, button), () -> minecraft.player.closeContainer());
            settingsCanvas.draw(graphics, () -> lobby.draw(new GameData(tag), width, height, x, y));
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
            settings.updateHeader(snapshot);
            var table = minecraft.level.getBlockEntity(BlockPos.of(snapshot.getLong("pos")));
            settings.updateGame(table instanceof TableEntity value ? value.game() : null);
            if (settingsWidth != width || settingsHeight != height) {
                settings.resize(width, height);
                settingsWidth = width;
                settingsHeight = height;
            }
            settingsCanvas.draw(graphics, () -> settings.render(x, y, partialTick));
            return;
        }
        closeSettings();
        if (StackData.get(header, "gameView") instanceof CompoundTag tag) {
            if (play == null && savedPlay != null) {
                play = savedPlay;
                savedPlay = null;
            }
            if (play == null)
                play = new PlayPanel(settingsCanvas, this::stack, this::activate, this::select, this::debug, this::doubt, this::answer, this::hoverColor, () -> minecraft.player.closeContainer());
            settingsCanvas.draw(graphics, () -> play.draw(panel, new GameData(tag), width, height, x, y));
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
        return (InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT) ? InputConstants.MOD_SHIFT : 0)
                | (InputConstants.isKeyDown(InputConstants.KEY_LCONTROL) || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL) ? InputConstants.MOD_CONTROL : 0);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (!inputReady()) return true;
        if (bot != null) {
            bot.key(event.codepoint(), 0, inputModifiers());
            return true;
        }
        if (play != null) {
            play.key(event.codepoint(), 0, inputModifiers());
            return true;
        }
        if (settings == null) return super.charTyped(event);
        settings.keyTyped(event.codepoint(), 0, inputModifiers());
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!inputReady()) return true;
        if (bot != null) {
            bot.drag((int) event.x());
            return true;
        }
        if (play != null) {
            play.drag((int) event.x(), (int) event.y(), SettingsKeys.mouseButton(event.button()));
            return true;
        }
        if (settings == null) return super.mouseDragged(event, dx, dy);
        settings.mouseClickMove((int) event.x(), (int) event.y(), SettingsKeys.mouseButton(event.button()), 0);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (bot != null) {
            bot.release();
            return true;
        }
        if (play != null) {
            PlayPanel released = play;
            if (inputReady())
                released.release((int) event.x(), (int) event.y(), SettingsKeys.mouseButton(event.button()));
            else released.release(SettingsKeys.mouseButton(event.button()));
            return true;
        }
        if (settings == null) return super.mouseReleased(event);
        settings.mouseReleased((int) event.x(), (int) event.y(), SettingsKeys.mouseButton(event.button()));
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (!inputReady()) return true;
        if (play != null) {
            play.scroll((int) x, (int) y, vertical);
            return true;
        }
        if (settings == null) return super.mouseScrolled(x, y, horizontal, vertical);
        settings.scrollMouse(vertical);
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!inputReady()) return true;
        if (bot != null) {
            bot.click((int) event.x(), (int) event.y(), SettingsKeys.mouseButton(event.button()), event.modifiers());
            return true;
        }
        if (settings != null) {
            settings.mouseClicked((int) event.x(), (int) event.y(), SettingsKeys.mouseButton(event.button()), event.modifiers());
            return true;
        }
        if (play != null) {
            play.click((int) event.x(), (int) event.y(), SettingsKeys.mouseButton(event.button()), event.modifiers());
            return true;
        }
        if (lobby != null) {
            lobby.click((int) event.x(), (int) event.y(), SettingsKeys.mouseButton(event.button()));
            return true;
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!inputReady()) return true;
        int key = event.key();
        SettingsField.keycode = event.keycode();
        if (bot != null) {
            bot.key((char) 0, key, event.modifiers());
            return true;
        }
        if (settings != null) {
            settings.keyTyped((char) 0, key, event.modifiers());
            return true;
        }
        if (play != null) {
            play.key((char) 0, key, event.keycode(), event.modifiers());
            return true;
        }
        if (lobby != null) {
            lobby.key(key, event.hasShiftDown());
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (settings != null) settings.releaseKey();
        if (play != null) play.releaseKey(event.key());
        if (savedPlay != null) savedPlay.releaseKey(event.key());
        return super.keyReleased(event);
    }
}
