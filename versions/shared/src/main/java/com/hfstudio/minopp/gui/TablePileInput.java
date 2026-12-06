package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.gui.ColorPickerInput.Bounds;
import com.hfstudio.minopp.render.ColorPickerMesh.Projection;
import com.hfstudio.minopp.render.ColorPickerMesh.ScreenPoint;

public class TablePileInput {
    private static TablePileInput active;
    private long table;
    private Bounds bounds;
    private boolean hovered;

    public boolean highlighted() {
        return active == this && hovered;
    }

    public void hover(float x, float y, boolean allowed) {
        hovered = allowed && contains(x, y);
    }

    public static TablePileInput activeAt(long table) {
        return active != null && active.table == table ? active : null;
    }

    public static void beginWorldFrame() {
        if (active != null) active.bounds = null;
    }

    public void open(long table) {
        if (active != this || this.table != table) {
            bounds = null;
            hovered = false;
        }
        this.table = table;
        active = this;
    }

    public void close() {
        if (active == this) active = null;
        bounds = null;
        hovered = false;
    }

    public boolean contains(float x, float y) {
        return active == this && bounds != null && bounds.contains(x, y);
    }

    public float x(float fallback) {
        return active == this && bounds != null ? bounds.centerX() : fallback;
    }

    public float y(float fallback) {
        return active == this && bounds != null ? bounds.centerY() : fallback;
    }

    public void project(Projection projection) {
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            ScreenPoint point = projection.project((i & 1) == 0 ? .24f : .76f,
                    (i & 2) == 0 ? .94f : .94f + 20f / 36 * .4f + .03f, (i & 4) == 0 ? .24f : .76f);
            if (point == null) {
                bounds = null;
                return;
            }
            minX = Math.min(minX, point.x());
            minY = Math.min(minY, point.y());
            maxX = Math.max(maxX, point.x());
            maxY = Math.max(maxY, point.y());
        }
        bounds = new Bounds(minX, minY, maxX, maxY, (minX + maxX) / 2, (minY + maxY) / 2);
    }
}
