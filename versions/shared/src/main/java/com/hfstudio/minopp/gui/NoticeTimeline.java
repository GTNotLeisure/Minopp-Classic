package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

public class NoticeTimeline {
    public record Event(long sequence, String type, String text) {
    }

    public record Notice(String text, String type, long until) {
    }

    private static final int CAPACITY = 200;
    private final List<Notice> notices = new ArrayList<>();
    private final Deque<Event> history = new ArrayDeque<>(CAPACITY);
    private List<Event> snapshot;
    private long game, stateRevision, revision;
    private boolean active;
    private String state;

    public NoticeTimeline() {
    }

    public NoticeTimeline(String initialState) {
        state = initialState;
    }

    public void observe(long game, boolean active, long stateRevision, String state) {
        if (stateRevision < this.stateRevision) return;
        boolean newGame = active && (!this.active || this.game != game);
        boolean different = !Objects.equals(this.state, state);
        boolean changed = this.stateRevision != stateRevision || different;
        if (newGame) {
            history.clear();
            snapshot = null;
            revision++;
        }
        if (changed || !newGame && active && history.isEmpty()) add("STATE", state);
        if (different) {
            if (!this.active && active) notices.clear();
            else if (this.state != null)
                notices.add(new Notice(this.state, "STATE", System.currentTimeMillis() + 16000));
            notices.removeIf(notice -> notice.type().equals("FAIL"));
        }
        this.game = game;
        this.active = active;
        this.stateRevision = stateRevision;
        this.state = state;
    }

    public void receive(String type, String text) {
        notices.add(new Notice(text, type, System.currentTimeMillis() + 8000));
        add(type, text);
    }

    private void add(String type, String text) {
        if (history.size() == CAPACITY) history.removeFirst();
        history.addLast(new Event(++revision, type, text));
        snapshot = null;
    }

    public long revision() {
        return revision;
    }

    public List<Event> history() {
        if (snapshot == null) snapshot = List.copyOf(history);
        return snapshot;
    }

    public List<Notice> entries() {
        long now = System.currentTimeMillis();
        notices.removeIf(notice -> notice.until() - 200 < now);
        return List.copyOf(notices);
    }
}
