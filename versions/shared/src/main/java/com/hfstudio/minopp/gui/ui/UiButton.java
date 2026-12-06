package com.hfstudio.minopp.gui.ui;

import com.hfstudio.minopp.gui.SettingsFont;

import java.util.List;

public class UiButton {
    public final int id;
    public int xPosition, yPosition, width, height;
    public String displayString;
    public boolean visible = true;
    public boolean enabled = true;
    private int accent;
    private float hoverAnim;

    public UiButton(int id, int x, int y, int width, int height, String text) {
        this(id, x, y, width, height, text, 0);
    }

    public UiButton(int id, int x, int y, int width, int height, String text, int accent) {
        this.id = id;
        this.xPosition = x;
        this.yPosition = y;
        this.width = width;
        this.height = height;
        this.displayString = text;
        this.accent = accent;
    }

    public static void restoreHover(List<UiButton> previous, List<UiButton> current) {
        for (UiButton button : current) {
            for (UiButton old : previous) {
                if (button.id == old.id && button.getClass() == old.getClass() && button.xPosition == old.xPosition
                        && button.yPosition == old.yPosition && button.width == old.width && button.height == old.height) {
                    button.hoverAnim = old.hoverAnim;
                    break;
                }
            }
        }
    }

    public void setAccent(int accent) {
        this.accent = accent;
    }

    public boolean contains(int x, int y) {
        return visible && enabled && x >= xPosition && x < xPosition + width && y >= yPosition && y < yPosition + height;
    }

    public void draw(SettingsDraw ui, SettingsFont font, int mouseX, int mouseY) {
        if (!visible) return;
        boolean hover = contains(mouseX, mouseY);
        hoverAnim += ((hover ? 1f : 0f) - hoverAnim) * .35f;
        int y = yPosition - (int) (hoverAnim * 2);
        int border = hover ? ui.GLOW : enabled ? 0xFF5A5A5A : 0xFF3A3A3A;
        int top = accent == 0 ? enabled ? hover ? 0xFF4A4A4A : 0xFF2E2E2E : 0xFF242424
                : ui.lerpColor(accent | 0xFF000000, -1, .15f + hoverAnim * .15f);
        int bottom = accent == 0 ? 0xFF141414 : ui.lerpColor(accent | 0xFF000000, 0xFF000000, .3f);
        ui.roundFrame(xPosition, y, xPosition + width, y + height, Math.min(8, height / 2), 2, border, top, bottom);
        drawLabel(ui, font, y, enabled ? -1 : 0xFF777777);
    }

    protected void drawLabel(SettingsDraw ui, SettingsFont font, int y, int color) {
        int room = width - 10;
        int textWidth = font.getStringWidth(displayString);
        ui.marquee(font, displayString, textWidth <= room ? xPosition + width / 2 - textWidth / 2 : xPosition + 5,
                y + (height - 8) / 2, room, 1, color);
    }
}
