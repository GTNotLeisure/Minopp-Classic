package com.hfstudio.minopp.gui.ui;

public enum LobbyAction {
    SETTINGS(48, "settings", "Z"),
    STYLE(35, "style", "C"),
    DESIGNS(36, "designs", "V"),
    RESET(37, "reset_plain", "R"),
    LEAVE(38, "leave", "L"),
    STOP(52, "stop_plain", "S"),
    TEAMS(39, "auto_teams", "T"),
    ADD(46, "bot_add", "B"),
    FILL(40, "bot_fill", "F"),
    CLEAR(47, "bot_clear", "K"),
    START(49, "start_plain", "X");

    public static final int REMOVE_BOT_SLOT = 41;
    public final int slot;
    public final String label;
    public final String key;

    LobbyAction(int slot, String label, String key) {
        this.slot = slot;
        this.label = "gui.minopp.seats." + label;
        this.key = key;
    }

    public record Bounds(int x, int y, int width, int height) {
        public boolean contains(int mx, int my) {
            return mx >= x && mx < x + width && my >= y && my < y + height;
        }
    }

    public Bounds bounds(int width, int height, boolean teams) {
        int side = Math.min(150, width / 3);
        int x = width - 10 - side;
        int half = (side - 4) / 2;
        int third = (side - 8) / 3;
        return switch (this) {
            case SETTINGS -> new Bounds(x, 44, side, 22);
            case STYLE -> new Bounds(x, 72, side, 22);
            case DESIGNS -> new Bounds(x, 100, side, 22);
            case RESET -> new Bounds(x, 128, half, 22);
            case LEAVE -> new Bounds(x + half + 4, 128, half, 22);
            case STOP -> new Bounds(x, 156, teams ? half : side, 22);
            case TEAMS -> new Bounds(x + half + 4, 156, half, 22);
            case ADD -> new Bounds(x, 184, third, 22);
            case FILL -> new Bounds(x + third + 4, 184, third, 22);
            case CLEAR -> new Bounds(x + (third + 4) * 2, 184, third, 22);
            case START -> new Bounds(10, height - 40, Math.min(220, width / 2), 30);
        };
    }
}
