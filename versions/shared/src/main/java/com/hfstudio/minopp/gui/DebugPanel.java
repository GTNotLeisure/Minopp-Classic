package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.TableConfig;
import com.hfstudio.minopp.gui.ui.SettingsDraw;
import com.hfstudio.minopp.gui.ui.UiButton;

public class DebugPanel {
    private static final int ROWS = 8;
    private final SettingsCanvas canvas;
    private final SettingsDraw ui;
    private final SettingsFont font;
    private final BiFunction<String, Object[], String> text;
    private final Consumer<String> action;
    private final List<UiButton> buttons = new ArrayList<>();
    private static boolean open = true;
    private static int scroll;
    private boolean dragging;
    private int left, top, width, height, shown, total;
    private TableConfig config;

    public DebugPanel(SettingsCanvas canvas, BiFunction<String, Object[], String> text, Consumer<String> action) {
        this.canvas = canvas;
        ui = new SettingsDraw(canvas);
        font = new SettingsFont(canvas);
        this.text = text;
        this.action = action;
    }

    private String translate(String key) {
        return text.apply(key, new Object[0]);
    }

    private String ruleLabel(TableConfig config, String id) {
        return (config.getBool(id) ? "\u2714 " : "\u2716 ") + translate(GameRules.get(id).langKey());
    }

    public void draw(TableConfig config, int screenWidth, int top, int mouseX, int mouseY) {
        this.config = config;
        this.top = top;
        refreshButtons(screenWidth - 6);
        for (UiButton button : buttons) button.draw(ui, font, mouseX, mouseY);
        if (open && total > shown) {
            int thumb = Math.max(10, height * shown / total);
            int thumbY = top + (height - thumb) * scroll / (total - shown);
            ui.roundRect(left - 6, top, left - 2, top + height, 2, 0x70000000);
            ui.roundRect(left - 6, thumbY, left - 2, thumbY + thumb, 2,
                    dragging || overBar(mouseX, mouseY) ? 0xFFE0B8FF : 0xFFB07AE0);
        }
    }

    private void refreshButtons(int right) {
        int labelWidth = 0;
        for (String id : CardGame.DEBUG_ACTIONS)
            labelWidth = Math.max(labelWidth, font.getStringWidth(translate("gui.minopp.debug.btn." + id)));
        for (String id : CardGame.DEBUG_RULES)
            labelWidth = Math.max(labelWidth, font.getStringWidth(ruleLabel(config, id)));
        String title = translate("gui.minopp.debug.title") + (open ? " [-]" : " [+]");
        width = Math.max(labelWidth + 10, font.getStringWidth(title) + 10);
        left = right - width;
        button(0, -1, top - 14, title, 0xFF8A2FB0);
        total = CardGame.DEBUG_ACTIONS.size() + CardGame.DEBUG_RULES.size();
        shown = Math.min(ROWS, total);
        height = shown * 14 - 2;
        scroll = Math.max(0, Math.min(scroll, total - shown));
        if (open) for (int row = 0; row < shown; row++) {
            int index = scroll + row;
            String label;
            int accent;
            if (index < CardGame.DEBUG_ACTIONS.size()) {
                String id = CardGame.DEBUG_ACTIONS.get(index);
                label = translate("gui.minopp.debug.btn." + id);
                accent = id.equals("win") || id.equals("stop") ? 0xFFB03030 : id.equals("turn") ? 0xFF2A9F4A : 0xFF7A3FB0;
            } else {
                String id = CardGame.DEBUG_RULES.get(index - CardGame.DEBUG_ACTIONS.size());
                label = ruleLabel(config, id);
                accent = config.getBool(id) ? 0xFF2A7FD4 : 0xFF555560;
            }
            button(row + 1, index, top + row * 14, label, accent);
        }
        buttons.subList(open ? shown + 1 : 1, buttons.size()).clear();
    }

    private void button(int row, int id, int y, String label, int accent) {
        UiButton control = row < buttons.size() ? buttons.get(row) : null;
        if (control == null || control.id != id || control.xPosition != left || control.yPosition != y || control.width != width) {
            control = new UiButton(id, left, y, width, 12, label, accent);
            if (row == buttons.size()) buttons.add(control);
            else buttons.set(row, control);
        } else {
            control.displayString = label;
            control.setAccent(accent);
        }
    }

    private boolean overBar(int x, int y) {
        return open && total > shown && x >= left - 8 && x < left && y >= top && y < top + height;
    }

    public boolean click(int x, int y, int button) {
        return pressScrollbar(x, y, button) || pressButton(x, y, button);
    }

    public boolean pressScrollbar(int x, int y, int button) {
        if (button != 0 || !overBar(x, y)) return false;
        dragging = true;
        drag(y);
        return true;
    }

    public boolean pressButton(int x, int y, int button) {
        if (button != 0) return false;
        for (UiButton control : buttons)
            if (control.contains(x, y)) {
                canvas.sound("minecraft:ui.button.click", 1, .25f);
                if (control.id == -1) {
                    open = !open;
                    refreshButtons(left + width);
                } else action.accept(control.id < CardGame.DEBUG_ACTIONS.size() ? CardGame.DEBUG_ACTIONS.get(control.id)
                        : "rule:" + CardGame.DEBUG_RULES.get(control.id - CardGame.DEBUG_ACTIONS.size()));
                return true;
            }
        return false;
    }

    public boolean scroll(int x, int y, int direction) {
        if (!open || x < left - 8 || x >= left + width || y < top || y >= top + height) return false;
        moveScroll(scroll + direction);
        return true;
    }

    public void drag(int mouseY) {
        if (!dragging || total <= shown) return;
        int thumb = Math.max(10, height * shown / total);
        moveScroll(Math.round((mouseY - top - thumb / 2f) * (total - shown) / (height - thumb)));
    }

    private void moveScroll(int next) {
        next = Math.max(0, Math.min(total - shown, next));
        if (next == scroll) return;
        scroll = next;
        refreshButtons(left + width);
    }

    public void release() {
        dragging = false;
    }
}
