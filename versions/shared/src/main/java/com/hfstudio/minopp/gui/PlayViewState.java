package com.hfstudio.minopp.gui;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PlayViewState {
    public record Saved(String context, String query, int page, boolean searchFocused, List<Integer> cards,
                        List<UUID> targets, int targetPage) {
        public Saved {
            cards = List.copyOf(cards);
            targets = List.copyOf(targets);
        }
    }

    private final Map<String, Saved> pages = new HashMap<>();
    private long game;

    public void game(long id) {
        if (game == id) return;
        game = id;
        pages.clear();
    }

    public void save(String panel, Saved state) {
        pages.put(panel, state);
    }

    public void forget(String panel) {
        pages.remove(panel);
    }

    public Saved restore(String panel, String context) {
        Saved state = pages.get(panel);
        return state != null && state.context().equals(context) ? state
                : new Saved(context, "", 0, false, List.of(), List.of(), 0);
    }
}
