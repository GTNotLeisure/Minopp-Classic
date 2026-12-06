package com.hfstudio.minopp.render;

import java.util.Objects;
import java.util.UUID;

import com.hfstudio.minopp.game.TurnTransition;

public class TableTurnMotion {
    public record Frame(TableTurn turn, TurnTransition transition, float progress, long age, float flash) {
    }

    private long game;
    private TableTurn previous;
    private long observedAt, arrivedAt = -1, transitionAt;
    private TurnTransition fallback;

    public Frame update(TableCards cards, long now) {
        return update(cards.game(), cards.turn(), cards.hands().reverse(), now);
    }

    public Frame update(long gameId, TableTurn next, boolean reverse, long now) {
        if (previous == null || gameId != game) {
            game = gameId;
            previous = next;
            observedAt = now;
            arrivedAt = -1;
            fallback = null;
            transitionAt = now;
        } else if (previous.serial() != next.serial() || !Objects.equals(previous.player(), next.player())) {
            fallback = new TurnTransition(previous.seat(), next.seat(), reverse, TurnTransition.DURATION_TICKS);
            observedAt = now;
            transitionAt = now;
            arrivedAt = -1;
        }
        if (!Objects.equals(next.transition(), previous.transition()) || next.paused() != previous.paused())
            transitionAt = now;
        if (next.ready() && (arrivedAt < 0 || !previous.ready())) arrivedAt = now;
        if (!next.ready()) arrivedAt = -1;
        TurnTransition transition = next.transition() != null && next.transition().toSeat() == next.seat() ? next.transition() : fallback;
        float progress = transition == null ? 1 : transition == next.transition()
                ? transition.progress(next.paused() ? 0 : Math.max(0, (now - transitionAt) / 50f))
                : Math.min(1, (now - observedAt) / (TurnTransition.DURATION_TICKS * 50f));
        previous = next;
        return new Frame(next, transition, progress, now - observedAt, arrivedAt < 0 ? 0 : Math.max(0, 1 - (now - arrivedAt) / 1000f));
    }

    public float noticeAlpha(TableTurn turn, long now) {
        if (turn.player() == null || turn.paused() || !turn.ready() && !turn.transitioning()) return 0;
        long elapsed = arrivedAt < 0 ? 0 : now - arrivedAt;
        return Math.max(0, Math.min(1, (2200 - elapsed) / 350f));
    }

    public void clear() {
        previous = null;
        fallback = null;
        game = 0;
        observedAt = transitionAt = 0;
        arrivedAt = -1;
    }

    public String labelKey(TableTurn turn, UUID viewer) {
        return turn.transitioning() ? "gui.minopp.play.turn_handoff" : Objects.equals(viewer, turn.player())
                ? "gui.minopp.play.turn_yours" : "gui.minopp.play.turn_named";
    }
}
