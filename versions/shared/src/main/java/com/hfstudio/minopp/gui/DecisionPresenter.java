package com.hfstudio.minopp.gui;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.PendingDecision;

public class DecisionPresenter {
    private final Consumer<DecisionReply> answer;
    private final Runnable openHand;
    private DecisionView view;
    private CardGame game;
    private PendingDecision decision;
    private long gameId, resources = -1;
    private UUID decisionId;
    private boolean resolved, active;
    private int width, height;

    public DecisionPresenter(Consumer<DecisionReply> answer, Runnable openHand) {
        this.answer = answer;
        this.openHand = openHand;
    }

    public void update(CardGame game, CardPlayer player, PendingDecision decision, boolean shown,
                       Function<DecisionActions, DecisionView> factory) {
        if (game == null || player == null || player.eliminated || decision == null
                || decision.isAnswered() || System.currentTimeMillis() >= decision.deadline) {
            close();
            return;
        }
        if (gameId != game.id || !decision.id.equals(decisionId)) {
            close();
            gameId = game.id;
            decisionId = decision.id;
        }
        boolean updated = this.game != game;
        this.game = game;
        this.decision = decision;
        if (shown && !resolved) {
            resolved = true;
            long createdGame = gameId;
            UUID createdDecision = decisionId;
            view = factory.apply(new DecisionActions(
                    (answers, target) -> answer(createdGame, createdDecision, answers, target),
                    () -> openHand(createdGame, createdDecision),
                    () -> isActive(createdGame, createdDecision)));
            updated = true;
            resources = -1;
        }
        if (view == null) return;
        if (!shown) suspend();
        if (updated) view.update(game, player, decision);
        setActive(shown);
    }

    private void answer(long game, UUID decision, int[] answers, UUID target) {
        if (isActive(game, decision)) answer.accept(new DecisionReply(decision, answers, target));
    }

    private void openHand(long game, UUID decision) {
        if (isActive(game, decision)) openHand.run();
    }

    private boolean isActive(long game, UUID decision) {
        return gameId == game && decision.equals(decisionId) && isActive();
    }

    private boolean isActive() {
        return active && !decision.isAnswered()
                && System.currentTimeMillis() < decision.deadline;
    }

    private void setActive(boolean active) {
        if (this.active == active) return;
        this.active = active;
        view.setActive(active);
    }

    public void init() {
        resources = -1;
    }

    public void resize(int width, int height, long resources) {
        if (view == null || this.width == width && this.height == height && this.resources == resources) return;
        this.width = width;
        this.height = height;
        this.resources = resources;
        view.resize(width, height);
    }

    public DecisionView current() {
        if (decision != null && System.currentTimeMillis() >= decision.deadline) close();
        return isActive() ? view : null;
    }

    public void releaseKey(int key) {
        if (view != null) view.releaseKey(key);
    }

    public void suspend() {
        setActive(false);
    }

    public void close() {
        setActive(false);
        if (view != null) view.close();
        view = null;
        game = null;
        decision = null;
        decisionId = null;
        gameId = 0;
        resolved = false;
        resources = -1;
    }
}
