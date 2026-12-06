package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.gui.ui.SettingsDraw;
import com.hfstudio.minopp.gui.ui.UiButton;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.resources.language.I18n;

public class BotPanel {
    private static final int ROW_HEIGHT = 24;
    private static final int COLUMN_WIDTH = 200;
    private final SettingsCanvas canvas;
    private final SettingsDraw ui;
    private final SettingsFont font;
    private final BiConsumer<GameData, Boolean> save;
    private final Runnable back;
    private final Runnable escape;
    private final Supplier<BotNameFields> names;
    private final GameData config;
    private final List<UiButton> buttons = new ArrayList<>();
    private SettingsField name, skin;
    private int width, height;
    private boolean dragging;

    public BotPanel(SettingsCanvas canvas, GameData config, BiConsumer<GameData, Boolean> save, Runnable back) {
        this(canvas, config, () -> new BotNameFields(config.getString("Name"), config.getString("Skin")), save, back);
    }

    public BotPanel(SettingsCanvas canvas, GameData config, Supplier<BotNameFields> names,
                    BiConsumer<GameData, Boolean> save, Runnable back) {
        this(canvas, config, names, save, back, back);
    }

    public BotPanel(SettingsCanvas canvas, GameData config, Supplier<BotNameFields> names,
                    BiConsumer<GameData, Boolean> save, Runnable back, Runnable escape) {
        this.canvas = canvas;
        this.config = config.copy();
        this.save = save;
        this.names = names;
        this.back = back;
        this.escape = escape;
        ui = new SettingsDraw(canvas);
        font = new SettingsFont(canvas);
    }

    private int left() {
        return width / 2 - COLUMN_WIDTH - 5;
    }

    private int right() {
        return width / 2 + 5;
    }

    private int top() {
        return Math.max(30, height / 2 - 100);
    }

    public void resize(int width, int height) {
        close();
        this.width = width;
        this.height = height;
        int x = left(), rx = right(), y = top() + 12;
        BotNameFields fields = names.get();
        name = new SettingsField(canvas, x + 1, y + ROW_HEIGHT + 11, COLUMN_WIDTH - 2, 16);
        name.setMaxStringLength(32);
        name.setText(fields.name());
        skin = new SettingsField(canvas, x + 1, y + ROW_HEIGHT * 2 + 22, COLUMN_WIDTH - 2, 16);
        skin.setMaxStringLength(64);
        skin.setText(fields.skin());
        buttons.clear();
        buttons.add(new UiButton(0, x, y, COLUMN_WIDTH, 20, ""));
        buttons.add(new UiButton(1, x, y + ROW_HEIGHT * 3 + 22, COLUMN_WIDTH, 20, ""));
        buttons.add(new UiButton(2, rx, y, COLUMN_WIDTH, 20, ""));
        buttons.add(new UiButton(3, rx, y + ROW_HEIGHT, COLUMN_WIDTH, 20, ""));
        buttons.add(new UiButton(4, rx, y + ROW_HEIGHT * 2, COLUMN_WIDTH, 20, ""));
        buttons.add(new UiButton(5, rx, y + ROW_HEIGHT * 3 + 12, COLUMN_WIDTH, 20, ""));
        buttons.add(new UiButton(6, rx, y + ROW_HEIGHT * 4 + 12, COLUMN_WIDTH, 20, ""));
        int by = y + ROW_HEIGHT * 5 + 24;
        buttons.add(new UiButton(7, width / 2 - 155, by, 100, 20, "§c" + I18n.get("gui.minopp.bot_config.remove")));
        buttons.add(new UiButton(8, width / 2 - 50, by, 100, 20, I18n.get("gui.done")));
        buttons.add(new UiButton(9, width / 2 + 55, by, 100, 20, I18n.get("gui.cancel")));
    }

    public void draw(int width, int height, int mx, int my) {
        if (this.width != width || this.height != height) resize(width, height);
        drag(mx);
        ui.roundRect(0, 0, width, height, 0, 0xC0101010, 0xD0101010);
        String title = I18n.get("gui.minopp.bot_config.title");
        font.drawStringWithShadow(title, width / 2 - font.getStringWidth(title) / 2, top() - 18, -1);
        font.drawStringWithShadow("§n" + I18n.get("gui.minopp.bot_config.category.entity"), left(), top(), 0xFFFFFFAA);
        font.drawStringWithShadow("§n" + I18n.get("gui.minopp.bot_config.category.difficulty"), right(), top(), 0xFFFFFFAA);
        int y = top() + 12;
        font.drawStringWithShadow(I18n.get("gui.minopp.bot_config.custom_name"), left(), y + ROW_HEIGHT, 0xFFAAAAAA);
        font.drawStringWithShadow(I18n.get("gui.minopp.bot_config.skin"), left(), y + ROW_HEIGHT * 2 + 11, 0xFFAAAAAA);
        font.drawStringWithShadow("§n" + I18n.get("gui.minopp.bot_config.category.behavior"), right(), y + ROW_HEIGHT * 3, 0xFFFFFFAA);
        name.drawTextBox();
        skin.drawTextBox();
        String hover = null;
        for (UiButton button : buttons) {
            button.displayString = label(button);
            boolean hovered = button.contains(mx, my);
            canvas.button(button.xPosition, button.yPosition, button.width, button.height, button.id == 4 ? 0 : hovered ? 2 : 1);
            if (button.id == 4) {
                int knob = button.xPosition + (int) (config.getFloat("ForgetChance") * (button.width - 8));
                canvas.button(knob, button.yPosition, 8, 20, 1);
            }
            font.drawStringWithShadow(button.displayString, button.xPosition + button.width / 2 - font.getStringWidth(button.displayString) / 2,
                    button.yPosition + (button.height - 8) / 2, hovered ? 0xFFFFFFA0 : 0xFFE0E0E0);
            if (button.contains(mx, my)) hover = switch (button.id) {
                case 1 -> "no_push";
                case 2 -> "no_win";
                case 3 -> "no_player_draw";
                case 4 -> "forget_chance";
                case 6 -> "start_game";
                default -> null;
            };
        }
        if (mx >= skin.x && mx < skin.x + skin.width && my >= skin.y && my < skin.y + skin.height) hover = "skin";
        if (hover != null) {
            String text = I18n.get("gui.minopp.bot_config." + hover + ".summary");
            int wrap = Math.min(300, width - 24);
            List<String> lines = font.listFormattedStringToWidth(text, wrap);
            int w = Math.min(font.getStringWidth(text), wrap), h = lines.size() * 10;
            ui.roundRect(width / 2 - w / 2 - 4, height - h - 12, width / 2 + w / 2 + 4, height - 4, 0, 0xC0000000);
            int lineY = height - h - 8;
            for (String line : lines) {
                font.drawString(line, width / 2 - w / 2, lineY, -1);
                lineY += font.lineHeight();
            }
        }
    }

    private String label(UiButton button) {
        String id = switch (button.id) {
            case 0 -> "active";
            case 1 -> "no_push";
            case 2 -> "no_win";
            case 3 -> "no_player_draw";
            case 4 -> "forget_chance";
            case 5 -> "no_delay";
            case 6 -> "start_game";
            default -> null;
        };
        if (id == null) return button.displayString;
        String value = switch (button.id) {
            case 0 -> onOff(config.getBoolean("Active"));
            case 1 -> yesNo(config.getBoolean("NoPush"));
            case 2 -> yesNo(config.getBoolean("NoWin"));
            case 3 -> yesNo(config.getBoolean("NoPlayerDraw"));
            case 4 -> (int) (config.getFloat("ForgetChance") * 100) + "%";
            case 5 -> I18n.get("gui.minopp.bot_config.no_delay." + config.getByte("NoDelay"));
            case 6 -> yesNo(config.getBoolean("StartGame"));
            default -> "";
        };
        return I18n.get("gui.minopp.bot_config." + id) + ": " + value;
    }

    private String yesNo(boolean value) {
        return (value ? "§a" : "§c") + I18n.get(value ? "gui.yes" : "gui.no");
    }

    private String onOff(boolean value) {
        return (value ? "§a" : "§c") + I18n.get(value ? "options.on" : "options.off");
    }

    public void click(int x, int y, int button, int modifiers) {
        SettingsField.modifiers = modifiers;
        name.mouseClicked(x, y, button);
        skin.mouseClicked(x, y, button);
        if (button != 0) return;
        for (UiButton control : buttons)
            if (control.contains(x, y)) {
                canvas.sound("minecraft:ui.button.click", 1, .25f);
                String key = switch (control.id) {
                    case 0 -> "Active";
                    case 1 -> "NoPush";
                    case 2 -> "NoWin";
                    case 3 -> "NoPlayerDraw";
                    case 6 -> "StartGame";
                    default -> null;
                };
                if (key != null) config.putBoolean(key, !config.getBoolean(key));
                else if (control.id == 4) {
                    dragging = true;
                    drag(x);
                } else if (control.id == 5) config.putByte("NoDelay", (byte) ((config.getByte("NoDelay") + 1) % 3));
                else if (control.id == 7 || control.id == 8) {
                    config.putString("Name", name.getText());
                    config.putString("Skin", skin.getText().trim());
                    save.accept(config, control.id == 7);
                } else if (control.id == 9) back.run();
                return;
            }
    }

    public void drag(int x) {
        if (!dragging) return;
        float value = Math.max(0, Math.min(1, (x - (right() + 4f)) / (COLUMN_WIDTH - 8)));
        config.putFloat("ForgetChance", Math.round(value * 20) / 20f);
    }

    public void tick() {
        if (name == null) return;
        canvas.tickField(name);
        canvas.tickField(skin);
    }

    public void release() {
        dragging = false;
    }

    public void close() {
        release();
        if (name == null) return;
        name.setFocused(false);
        skin.setFocused(false);
    }

    public void key(char c, int key, int modifiers) {
        key((int) c, key, modifiers);
    }

    public void key(int c, int key, int modifiers) {
        SettingsField.modifiers = modifiers;
        if (name.textboxKeyTyped(c, key) || skin.textboxKeyTyped(c, key)) return;
        if (key == InputConstants.KEY_ESCAPE) escape.run();
    }
}
