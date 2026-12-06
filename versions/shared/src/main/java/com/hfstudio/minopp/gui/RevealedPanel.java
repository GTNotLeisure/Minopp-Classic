package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;

import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.gui.ui.SettingsDraw;
import com.hfstudio.minopp.gui.ui.UiButton;

public class RevealedPanel {
    private final SettingsCanvas canvas;
    private final SettingsDraw ui;
    private final SettingsFont font;
    private final BiFunction<String, Object[], String> text;
    private final Runnable back;
    private final CardGrid grid = new CardGrid();
    private final List<CardPlayer> players = new ArrayList<>();
    private final List<UiButton> controls = new ArrayList<>();
    private final Map<UUID, Integer> handPages = new HashMap<>();
    private UUID holder, viewer;
    private UUID requestedHolder;
    private CardGame game;
    private long gameId;
    private long nextExpiry, resources = -1;
    private int holderIndex, rosterPage, rosterSize, gridInset, width, height;

    public RevealedPanel(SettingsCanvas canvas, BiFunction<String, Object[], String> text, Runnable back) {
        this.canvas = canvas;
        ui = new SettingsDraw(canvas);
        font = new SettingsFont(canvas);
        this.text = text;
        this.back = back;
    }

    public void init() {
        width = 0;
        controls.clear();
    }

    public void focus(UUID holder) {
        requestedHolder = holder;
        nextExpiry = 0;
    }

    public void clear() {
        grid.setCards(List.of());
        players.clear();
        controls.clear();
        handPages.clear();
        game = null;
        holder = null;
        viewer = null;
        requestedHolder = null;
        rosterPage = 0;
        nextExpiry = 0;
    }

    private String translate(String key, Object... args) {
        return text.apply(key, args);
    }

    private boolean refresh(CardGame snapshot, UUID viewer, int width, int height) {
        long nextResources = font.resourceRevision();
        boolean resized = this.width != width || this.height != height || resources != nextResources;
        resources = nextResources;
        this.width = width;
        this.height = height;
        if (game == snapshot && viewer.equals(this.viewer) && !resized && System.currentTimeMillis() < nextExpiry)
            return !players.isEmpty();
        boolean first = game == null || gameId != snapshot.id || !viewer.equals(this.viewer);
        this.viewer = viewer;
        if (first || resized) controls.clear();
        if (first) {
            handPages.clear();
            holder = null;
            rosterPage = 0;
        }
        if (holder != null) handPages.put(holder, grid.page());
        game = snapshot;
        gameId = game.id;
        players.clear();
        nextExpiry = Long.MAX_VALUE;
        CardPlayer member = game.deAmputate(viewer);
        if (member == null || member.eliminated) return false;
        for (CardPlayer player : game.players) {
            if (!RevealedTargets.visible(game, viewer, player)) continue;
            players.add(player);
            nextExpiry = Math.min(nextExpiry, player.handVisibleUntil);
        }
        if (players.isEmpty()) return false;
        handPages.keySet().removeIf(id -> players.stream().noneMatch(player -> player.uuid.equals(id)));
        holderIndex = 0;
        UUID selected = requestedHolder == null ? holder : requestedHolder;
        for (int i = 0; i < players.size(); i++) if (players.get(i).uuid.equals(selected)) holderIndex = i;
        if (first || requestedHolder != null)
            rosterPage = holderIndex / (2 * Math.max(1, Math.min(5, (width - 80) / 70)));
        requestedHolder = null;
        layout();
        showPlayer();
        return true;
    }

    private void navigation() {
        controls.add(new UiButton(0, 6, 24, 24, 20, "<"));
        controls.add(new UiButton(1, width - 30, 24, 24, 20, ">"));
        controls.add(new UiButton(2, 6, height - 26, 30, 20, "<"));
        controls.add(new UiButton(3, 42, height - 26, 30, 20, ">"));
        controls.add(new UiButton(4, width - 86, height - 26, 80, 20, translate("gui.done")));
    }

    private void layout() {
        controls.removeIf(control -> control.id >= 100);
        if (controls.isEmpty()) navigation();
        int columns = Math.max(1, Math.min(5, (width - 80) / 70));
        rosterSize = columns * 2;
        int pages = Math.max(1, (players.size() + rosterSize - 1) / rosterSize);
        rosterPage = Math.min(rosterPage, pages - 1);
        int from = rosterPage * rosterSize, to = Math.min(players.size(), from + rosterSize);
        int rows = Math.max(1, (to - from + columns - 1) / columns);
        gridInset = 24 + rows * 22 + 20;
        int buttonWidth = Math.min(100, (width - 80) / columns - 4);
        for (int i = from; i < to; i++) {
            int index = i - from;
            int inRow = Math.min(columns, to - from - index / columns * columns);
            int x = (width - inRow * (buttonWidth + 4) + 4) / 2 + index % columns * (buttonWidth + 4);
            CardPlayer player = players.get(i);
            controls.add(new UiButton(100 + i, x, 24 + index / columns * 22, buttonWidth, 18,
                    translate("gui.minopp.reveal.player", player.name, player.hand.size()), i == holderIndex ? 0xFF2A7FD4 : 0));
        }
        controls.get(0).enabled = rosterPage > 0;
        controls.get(1).enabled = rosterPage + 1 < pages;
        controls.get(0).visible = controls.get(1).visible = pages > 1;
    }

    private void showPlayer() {
        if (holder != null) handPages.put(holder, grid.page());
        CardPlayer player = players.get(holderIndex);
        holder = player.uuid;
        List<Card> cards = new ArrayList<>(player.hand);
        cards.sort((a, b) -> a.compareTo(b, game.darkSide));
        grid.setCards(cards);
        grid.layoutFromTop(width, height, 24, gridInset, 34);
        grid.scroll(handPages.getOrDefault(holder, 0));
    }

    public void draw(CardGame game, UUID viewer, int width, int height, int mouseX, int mouseY,
                     Function<UUID, String> theme, Function<Card, List<String>> tooltip) {
        if (!refresh(game, viewer, width, height)) {
            back.run();
            return;
        }
        ui.roundRect(0, 0, width, height, 0, 0x90200404, 0xD0200404);
        CardPlayer player = players.get(holderIndex);
        String title = translate("gui.minopp.reveal.title");
        if (player.handVisibleUntil < Long.MAX_VALUE)
            title += " · " + Math.max(0, (player.handVisibleUntil - System.currentTimeMillis() + 999) / 1000) + "s";
        if (players.size() > rosterSize)
            title += " · " + translate("gui.minopp.reveal.players_page", rosterPage + 1, (players.size() + rosterSize - 1) / rosterSize);
        ui.fittedCentered(font, title, width / 2f, 7, width - 20, 0xFFFFE070);
        ui.fittedCentered(font, translate("gui.minopp.reveal.player", player.name, player.hand.size()), width / 2f, grid.top() - 14, width - 20, 0xFFFFFFFF);
        grid.draw(ui, theme.apply(player.uuid), game.darkSide, mouseX, mouseY, uid -> false);
        ui.fittedCentered(font, translate("gui.minopp.hand.page", grid.page() + 1, grid.pages()), width / 2f, height - 20, width - 180, 0xFFE8E8E8);
        controls.get(2).enabled = grid.page() > 0;
        controls.get(3).enabled = grid.page() + 1 < grid.pages();
        for (UiButton control : controls) control.draw(ui, font, mouseX, mouseY);
        Card hover = grid.hit(mouseX, mouseY, uid -> false);
        if (hover != null) ui.tooltip(font, tooltip.apply(hover), mouseX, mouseY, width, height);
        else for (UiButton control : controls)
            if (control.id >= 100 && control.contains(mouseX, mouseY)) {
                ui.tooltip(font, List.of(control.displayString), mouseX, mouseY, width, height);
                break;
            }
    }

    public void click(int x, int y, int button) {
        if (button != 0) return;
        for (UiButton control : controls) {
            if (!control.contains(x, y)) continue;
            canvas.sound("minecraft:ui.button.click", 1, .25f);
            if (!refresh(game, viewer, width, height)) {
                back.run();
                return;
            }
            if (!controls.contains(control)) return;
            if (control.id == 4) back.run();
            else if (control.id < 2) {
                rosterPage += control.id == 0 ? -1 : 1;
                layout();
                grid.layoutFromTop(width, height, 24, gridInset, 34);
            } else if (control.id >= 100) {
                holderIndex = control.id - 100;
                layout();
                showPlayer();
            } else grid.scroll(control.id == 2 ? -1 : 1);
            return;
        }
    }

    public void scroll(int mouseY, int direction) {
        if (players.isEmpty()) return;
        if (!refresh(game, viewer, width, height)) {
            back.run();
            return;
        }
        if (mouseY < gridInset - 18) {
            int pages = Math.max(1, (players.size() + rosterSize - 1) / rosterSize);
            int next = Math.max(0, Math.min(pages - 1, rosterPage + direction));
            rosterPage = next;
            layout();
            grid.layoutFromTop(width, height, 24, gridInset, 34);
        } else grid.scroll(direction);
    }

    public void page(int direction) {
        grid.scroll(direction);
    }
}
