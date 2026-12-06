package com.hfstudio.minopp.gui;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.hfstudio.minopp.game.CardColor;

public class ColorPickerInput {
    public record Bounds(float minX, float minY, float maxX, float maxY, float centerX, float centerY) {
        public boolean contains(float x, float y) {
            return x >= minX && x <= maxX && y >= minY && y <= maxY;
        }
    }

    private static ColorPickerInput active;
    private long table, game;
    private String selection;
    private List<CardColor> colors = List.of();
    private boolean ring;
    private int seat, seats;
    private long openedAt;
    private int hovered = -1;
    private Bounds[] bounds = new Bounds[0];

    public static ColorPickerInput activeAt(long table) {
        return active != null && active.table == table ? active : null;
    }

    public static void beginWorldFrame() {
        if (active != null) active.beginFrame();
    }

    public void open(long table, long game, String selection, List<CardColor> colors, boolean ring, int seat, int seats) {
        if (active != this || this.table != table || this.game != game || !Objects.equals(this.selection, selection)
                || this.ring != ring || !this.colors.equals(colors)) {
            openedAt = System.currentTimeMillis();
            bounds = new Bounds[colors.size()];
            hovered = -1;
            this.colors = List.copyOf(colors);
        }
        this.table = table;
        this.game = game;
        this.selection = selection;
        this.ring = ring;
        this.seat = seat;
        this.seats = seats;
        active = this;
    }

    public void close() {
        if (active == this) active = null;
        beginFrame();
        hovered = -1;
    }

    // Called at the beginning of each world frame, including frames where the table is culled.
    public void beginFrame() {
        Arrays.fill(bounds, null);
    }

    public void project(int index, Bounds region) {
        bounds[index] = region;
    }

    public int hitTest(float x, float y) {
        if (active != this) return -1;
        float best = Float.MAX_VALUE;
        int hit = -1;
        for (int i = 0; i < bounds.length; i++) {
            Bounds region = bounds[i];
            if (region == null || !region.contains(x, y)) continue;
            float dx = x - region.centerX(), dy = y - region.centerY();
            float distance = dx * dx + dy * dy;
            if (distance < best) {
                best = distance;
                hit = i;
            }
        }
        return hit;
    }

    public void hover(int index) {
        hovered = index;
    }

    public int hovered() {
        return hovered;
    }

    public List<CardColor> colors() {
        return colors;
    }

    public ColorChoice choice(UUID player) {
        return new ColorChoice(player, ring, hovered, colors, seat, seats);
    }

    public long openedAt() {
        return openedAt;
    }

    public boolean ring() {
        return ring;
    }
}
