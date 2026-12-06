package com.hfstudio.minopp.gui;

import java.util.List;

import com.hfstudio.minopp.gui.ui.UiButton;
import com.hfstudio.minopp.gui.ui.SettingsDraw;


public class ChoiceKeyNavigation {

    private List<UiButton> options = List.of();
    private UiButton focused, hovered;
    private int mouseX = Integer.MIN_VALUE, mouseY;

    public void setOptions(List<UiButton> buttons) {
        options = List.copyOf(buttons);
        focused = hovered = null;
    }

    public Integer focusedId() {
        return focused == null ? null : focused.id;
    }

    public void restoreFocus(Integer id) {
        focused = null;
        if (id == null) return;
        for (UiButton button : options) {
            if (button.id == id && button.enabled && button.visible) {
                focused = button;
                return;
            }
        }
    }

    public void move(int direction) {
        if (options.isEmpty() || direction == 0) return;
        direction = Integer.signum(direction);
        int index = options.indexOf(selected());
        if (index < 0) index = direction > 0 ? -1 : 0;
        for (int count = 0; count < options.size(); count++) {
            index = Math.floorMod(index + direction, options.size());
            UiButton button = options.get(index);
            if (button.enabled && button.visible) {
                focused = button;
                return;
            }
        }
    }

    public void move(int dx, int dy) {
        if (options.isEmpty()) return;
        UiButton from = selected();
        float x = 0, y = 0;
        for (UiButton button : options) {
            x += button.xPosition + button.width / 2f;
            y += button.yPosition + button.height / 2f;
        }
        x /= options.size();
        y /= options.size();
        if (from != null) {
            x = from.xPosition + from.width / 2f;
            y = from.yPosition + from.height / 2f;
        }
        UiButton best = null;
        float score = Float.MAX_VALUE;
        for (UiButton button : options) {
            if (button == from || !button.enabled || !button.visible) continue;
            float offsetX = button.xPosition + button.width / 2f - x;
            float offsetY = button.yPosition + button.height / 2f - y;
            float along = offsetX * dx + offsetY * dy;
            float candidate = along + 2 * Math.abs(offsetX * dy - offsetY * dx);
            if (along > 1 && candidate < score) {
                best = button;
                score = candidate;
            }
        }
        if (best != null) focused = best;
        else move(dx + dy > 0 ? 1 : -1);
    }

    public void updatePointer(int x, int y) {
        if (mouseX != Integer.MIN_VALUE && (mouseX != x || mouseY != y)) focused = null;
        mouseX = x;
        mouseY = y;
        hovered = null;
        for (UiButton button : options) {
            if (button.contains(x, y)) {
                hovered = button;
                break;
            }
        }
    }

    public UiButton selected() {
        UiButton button = focused != null ? focused : hovered;
        return button != null && button.enabled && button.visible ? button : null;
    }

    public void drawFocus(SettingsDraw ui) {
        if (focused == null || !focused.visible || !focused.enabled) return;
        ui.roundRect(
                focused.xPosition - 2,
                focused.yPosition - 3,
                focused.xPosition + focused.width + 2,
                focused.yPosition + focused.height + 2,
                8,
                0xFFFFC21E);
    }
}
