package com.hfstudio.minopp.game;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

public class TableHistory {
    private final Deque<Entry> entries = new ArrayDeque<>();
    private long revision;

    public record Entry(long sequence, UUID recipient, ActionMessage message) {
        public boolean visibleTo(UUID viewer) {
            return recipient == null || recipient.equals(viewer);
        }
    }

    public void add(ActionMessage message, UUID recipient) {
        if (entries.size() == ActionMessageHistory.CAPACITY) entries.removeFirst();
        entries.addLast(new Entry(++revision, recipient, message));
    }

    public List<Entry> entries(UUID viewer) {
        return entries.stream().filter(entry -> entry.visibleTo(viewer)).toList();
    }

    public long revision() {
        return revision;
    }

    public void clear() {
        entries.clear();
        revision++;
    }
}
