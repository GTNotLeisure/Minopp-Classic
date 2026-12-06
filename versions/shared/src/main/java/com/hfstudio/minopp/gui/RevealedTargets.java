package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.gui.ui.SettingsDraw;

public class RevealedTargets {
    public record Bounds(int left, int top, int right, int bottom) {
        public boolean contains(int x, int y) {
            return x >= left && x < right && y >= top && y < bottom;
        }
    }

    private final SettingsCanvas canvas;
    private final SettingsDraw ui;
    private final SettingsFont font;
    private final BiFunction<String, Object[], String> text;
    private final List<CardPlayer> players = new ArrayList<>();
    private final Map<UUID, Bounds> heads = new LinkedHashMap<>();
    private CardGame game;
    private UUID viewer, hovered;
    private long expiry, worldTable;
    private int page, pageSize, left, top, panelWidth, panelHeight;

    public RevealedTargets(SettingsCanvas canvas, BiFunction<String, Object[], String> text) {
        this.canvas = canvas;
        this.ui = new SettingsDraw(canvas);
        this.font = new SettingsFont(canvas);
        this.text = text;
    }

    public static boolean visible(CardGame game, UUID viewer, CardPlayer player) {
        CardPlayer member = game.deAmputate(viewer);
        return member != null && !member.eliminated && !player.uuid.equals(viewer) && !player.eliminated
                && !player.hand.isEmpty() && player.handVisibleUntil > System.currentTimeMillis()
                && player.hand.stream().noneMatch(card -> game.face(card).isHidden());
    }

    private void refresh(CardGame snapshot, UUID viewer) {
        if (game == snapshot && viewer.equals(this.viewer) && System.currentTimeMillis() < expiry) return;
        if (game == null || game.id != snapshot.id || !viewer.equals(this.viewer)) page = 0;
        game = snapshot;
        this.viewer = viewer;
        players.clear();
        expiry = Long.MAX_VALUE;
        for (CardPlayer player : game.players) {
            if (!visible(game, viewer, player)) continue;
            players.add(player);
            expiry = Math.min(expiry, player.handVisibleUntil);
        }
        heads.clear();
        hovered = null;
        panelHeight = 0;
    }

    public int height(CardGame snapshot, UUID viewer, int width) {
        refresh(snapshot, viewer);
        int columns = Math.max(1, Math.min(10, (width - 80) / 28));
        return Math.min(2, (players.size() + columns - 1) / columns) * 32;
    }

    public void draw(CardGame snapshot, UUID viewer, int width, int y, int mouseX, int mouseY) {
        draw(snapshot, viewer, width, y, mouseX, mouseY, Long.MIN_VALUE);
    }

    public void draw(CardGame snapshot, UUID viewer, int width, int y, int mouseX, int mouseY, long worldTable) {
        this.worldTable = worldTable;
        refresh(snapshot, viewer);
        heads.clear();
        panelHeight = 0;
        if (players.isEmpty()) {
            hovered = null;
            RevealedWorldTargets.LOCAL.hover(null);
            return;
        }
        int columns = Math.max(1, Math.min(10, (width - 80) / 28));
        pageSize = columns * 2;
        int pages = (players.size() + pageSize - 1) / pageSize;
        page = Math.min(page, pages - 1);
        int from = page * pageSize, count = Math.min(pageSize, players.size() - from);
        panelWidth = Math.min(columns, count) * 28 + 36;
        panelHeight = (count + columns - 1) / columns * 32;
        left = (width - panelWidth) / 2;
        top = y;
        ui.roundRect(left, top - 3, left + panelWidth, top + panelHeight, 4, 0x90000000);
        for (int i = 0; i < count; i++) {
            CardPlayer player = players.get(from + i);
            int inRow = Math.min(columns, count - i / columns * columns);
            int x = (width - inRow * 28) / 2 + i % columns * 28 + 4, hy = top + i / columns * 32;
            Bounds bounds = new Bounds(x - 2, hy - 2, x + 22, hy + 29);
            if (bounds.contains(mouseX, mouseY)) ui.roundRect(x - 2, hy - 2, x + 22, hy + 29, 3, 0xB02A7FD4);
            canvas.head(player.uuid, x, hy, 20);
            ui.fittedCentered(font, Integer.toString(player.hand.size()), x + 10, hy + 21, 26, -1);
            heads.put(player.uuid, bounds);
        }
        if (pages > 1) {
            font.drawStringWithShadow("<", left + 4, top + 6, page > 0 ? -1 : 0xFF666666);
            font.drawStringWithShadow(">", left + panelWidth - 10, top + 6, page + 1 < pages ? -1 : 0xFF666666);
        }
        hovered = mouseX < 0 || mouseY < 0 ? null : hit(mouseX, mouseY);
        if (mouseX >= 0 && mouseY >= 0 && hovered == null && !contains(mouseX, mouseY))
            hovered = RevealedWorldTargets.LOCAL.hit(worldTable, game.id, viewer, mouseX, mouseY);
        RevealedWorldTargets.LOCAL.hover(hovered);
    }

    public UUID hit(int x, int y) {
        for (var entry : heads.entrySet()) if (entry.getValue().contains(x, y)) return entry.getKey();
        return null;
    }

    public boolean contains(int x, int y) {
        return panelHeight > 0 && x >= left && x < left + panelWidth && y >= top - 3 && y < top + panelHeight;
    }

    public void tooltip(int mouseX, int mouseY, int width, int height) {
        if (hovered == null || game == null) return;
        CardPlayer player = game.deAmputate(hovered);
        if (player == null || !visible(game, viewer, player)) return;
        List<String> tip = new ArrayList<>();
        tip.add(text.apply("gui.minopp.reveal.player", new Object[]{player.name, player.hand.size()}));
        tip.add(text.apply("gui.minopp.reveal.click", new Object[0]));
        if (player.handVisibleUntil < Long.MAX_VALUE)
            tip.add(Math.max(0, (player.handVisibleUntil - System.currentTimeMillis() + 999) / 1000) + "s");
        ui.tooltip(font, tip, mouseX, mouseY, width, height);
    }

    public boolean click(int x, int y, int button, Consumer<UUID> open) {
        if (button != 0 || !contains(x, y)) return false;
        UUID target = hit(x, y);
        if (target != null) {
            CardPlayer player = game.deAmputate(target);
            if (player != null && visible(game, viewer, player)) open.accept(target);
        } else if (x < left + 16) scroll(x, y, -1);
        else if (x >= left + panelWidth - 16) scroll(x, y, 1);
        return true;
    }

    public boolean clickWorld(int x, int y, int button, Consumer<UUID> open) {
        if (button != 0) return false;
        UUID target = RevealedWorldTargets.LOCAL.hit(worldTable, game.id, viewer, x, y);
        CardPlayer player = target == null ? null : game.deAmputate(target);
        if (player == null || !visible(game, viewer, player)) return false;
        open.accept(target);
        return true;
    }

    public boolean scroll(int x, int y, int direction) {
        if (!contains(x, y)) return false;
        int pages = (players.size() + pageSize - 1) / pageSize;
        page = Math.max(0, Math.min(pages - 1, page + direction));
        return true;
    }
}
