package com.hfstudio.minopp.gui.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

public class TableLayout {
    public record Entry(int slot, int x, int y, int width, int height, float angle, boolean card) {
        public boolean contains(double mx, double my) {
            double dx = mx - x - width / 2.0;
            double dy = my - y - height / 2.0;
            double radians = Math.toRadians(angle);
            return Math.abs(dx * Math.cos(radians) + dy * Math.sin(radians)) <= width / 2.0
                    && Math.abs(dy * Math.cos(radians) - dx * Math.sin(radians)) <= height / 2.0;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private int selected;

    public List<Entry> entries() {
        return entries;
    }

    public int hit(double x, double y) {
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry entry = entries.get(i);
            if (entry.contains(x, y)) return entry.slot();
        }
        return -1;
    }

    public int selected() {
        return selected;
    }

    public void select(int slot) {
        selected = slot;
    }

    public void arrange(String panel, int seats, int width, int height, IntPredicate present) {
        entries.clear();
        int side = Math.min(150, width / 3);
        boolean hand = "hand".equals(panel);
        if (hand) {
            int count = 0;
            while (count < 45 && present.test(count)) count++;
            selected = Math.max(0, Math.min(selected, count - 1));
            int cw = Math.max(40, Math.min(60, width / 9));
            int ch = Math.round(cw * 8.9F / 5.6F);
            float radius = ch * 4.2F;
            float step = count < 2 ? 0 : Math.min(Math.min(cw * 0.62F, (width * .75F - cw) / (count - 1)) / radius,
                    (float) Math.toRadians(40) / (count - 1));
            Entry raised = null;
            for (int i = 0; i < count; i++) {
                float angle = (i - (count - 1) / 2F) * step;
                float r = radius + (i == selected ? 26 : 0);
                int x = Math.round(width / 2F + (float) Math.sin(angle) * r - cw / 2F);
                int y = Math.round(height - ch - 8 + radius - (float) Math.cos(angle) * r);
                Entry entry = new Entry(i, x, y, cw, ch, (float) Math.toDegrees(angle), true);
                if (i == selected) raised = entry;
                else entries.add(entry);
            }
            if (raised != null) entries.add(raised);
        } else if ("seats".equals(panel)) {
            int cx = (width - side - 10) / 2;
            int cy = (height - 6) / 2;
            int rx = Math.max(10, cx - 44);
            int ry = Math.max(8, (height - 94) / 2 - 20);
            int sw = Math.min(72, Math.max(32, cx / 2));
            for (int i = 0; i < seats; i++) {
                double a = 2 * Math.PI * i / seats;
                entries.add(new Entry(i, cx + (int) (Math.sin(a) * rx) - sw / 2,
                        cy - (int) (Math.cos(a) * ry) - 9, sw, 18, 0, false));
            }
        } else {
            int columns = Math.max(3, Math.min(9, (width - side - 18) / 46));
            int cell = (width - side - 18) / columns;
            int count = 0;
            for (int i = 0; i < 45; i++) if (present.test(i)) count++;
            int rows = Math.max(1, (count + columns - 1) / columns);
            int rowHeight = Math.max(10, Math.min(40, (height - 52) / rows));
            int index = 0;
            for (int i = 0; i < 45; i++) {
                if (!present.test(i)) continue;
                entries.add(new Entry(i, 8 + index % columns * cell, 32 + index / columns * rowHeight,
                        cell - 2, rowHeight - 2, 0, false));
                index++;
            }
        }
        int row = 0;
        int handRow = 3;
        int buttonHeight = Math.min(22, (height - 42) / 9);
        SideColumnLayout controls = SideColumnLayout.of(width, height, 9, .18F);
        for (int i = 45; i < 54; i++) {
            if (!present.test(i) || (hand && i == 49)) continue;
            int controlRow = hand ? switch (i) {
                case 46 -> 1;
                case 47 -> 0;
                case 50 -> 2;
                default -> handRow++;
            } : row;
            entries.add(hand ? new Entry(i, controls.left(), controls.buttonTop(controlRow), controls.width(), controls.controlHeight(), 0, false)
                    : new Entry(i, width - side - 10, 36 + row * (buttonHeight + 3), side, buttonHeight, 0, false));
            row++;
        }
    }
}
