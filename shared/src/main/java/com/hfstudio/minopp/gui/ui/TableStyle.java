package com.hfstudio.minopp.gui.ui;

import com.hfstudio.minopp.gui.ui.TableLayout.Entry;

public class TableStyle {
    @FunctionalInterface
    public interface RoundedRect {
        void draw(int left, int top, int right, int bottom, int radius, int topColor, int bottomColor);
    }

    private final float[] hover = new float[54];

    public void panel(RoundedRect draw, int width, int height) {
        int right = width - 20 - Math.min(150, width / 3);
        draw.draw(12, 47, right + 2, height - 47, 6, 0x40000000, 0x40000000);
        draw.draw(10, 44, right, height - 50, 6, 0xC05A0C0C, 0xD0380606);
    }

    public int button(RoundedRect draw, Entry e, String panel, boolean hot, boolean enabled, boolean empty) {
        int i = e.slot();
        int x = e.x(), y = e.y(), w = e.width(), h = e.height();
        boolean seat = "seats".equals(panel) && i < 45;
        if (seat && empty) {
            draw.draw(x, y, x + w, y + h, 6, 0x50000000, 0x50000000);
            return y;
        }
        hot &= enabled;
        boolean hand = "hand".equals(panel);
        hover[i] += ((hot ? 1F : 0F) - hover[i]) * 0.35F;
        if (hand) y -= (int) (hover[i] * 2);
        int accent = hand ? switch (i) {
            case 46 -> 0xFF2A7FD4;
            case 47 -> 0xFFE0A21A;
            case 50 -> 0xFF8A2FB0;
            default -> 0;
        } : 0;
        int border = hot ? 0xFFFFC21E : seat ? 0xFF2A2A2A : enabled ? 0xFF5A5A5A : 0xFF3A3A3A;
        int top = seat ? 0xFF3A6AD0 : enabled ? hot ? 0xFF4A4A4A : 0xFF2E2E2E : 0xFF242424;
        int bottom = seat ? 0xFF1A3A90 : 0xFF141414;
        if (accent != 0) {
            top = mix(accent, 0xFFFFFFFF, 0.15F + hover[i] * 0.15F);
            bottom = mix(accent, 0xFF000000, 0.3F);
        }
        int radius = seat ? 6 : hand ? Math.min(8, h / 2) : h / 2;
        int inset = seat ? 1 : 2;
        draw.draw(x, y, x + w, y + h, radius, border, border);
        draw.draw(x + inset, y + inset, x + w - inset, y + h - inset, radius - inset, top, bottom);
        return y;
    }

    public static int mix(int a, int b, float t) {
        int color = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int start = a >>> shift & 255;
            int end = b >>> shift & 255;
            color |= (int) (start + (end - start) * t) << shift;
        }
        return color;
    }
}
