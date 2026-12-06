package com.hfstudio.minopp.gui;

import java.util.UUID;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardGame.PlayerActionPhase;

public class TurnAttention {
    public static final TurnAttention LOCAL = new TurnAttention();
    private double elapsed, target, progress, handZoomProgress;
    private float partialTicks;
    private float fov = 1;

    public void frame(CardGame game, UUID player, boolean showStatus, float partialTicks) {
        if (game == null) {
            clear();
            return;
        }
        this.partialTicks = partialTicks;
        handZoomProgress = progress;
        elapsed += partialTicks;
        boolean own = game.currentPlayer().uuid.equals(player);
        if (!own) elapsed = 0;
        if (showStatus && own && !game.awaitingCutIn && !game.isTurnTransitioning()) {
            if (game.currentPlayerPhase == PlayerActionPhase.DISCARD_HAND) target = 1;
            else if (target < 1.01) target = 1.5;
            else if (progress >= 1.5) target = 1.05;
        } else target = 0;
        if (Math.abs(target - progress) < .01) progress = target;
        else progress += (target - progress) * 8 * .05 * partialTicks;
        fov = (float) (1 - Math.max(0, Math.min(1, progress)) * .03);
    }

    public float partialTicks() {
        return partialTicks;
    }

    public double handZoomProgress() {
        return handZoomProgress;
    }

    public void pedal() {
        elapsed = Math.min(0, elapsed);
    }

    public boolean alarm() {
        return elapsed > 8 * 20;
    }

    public float fov() {
        return fov;
    }

    public void outsideGame() {
        elapsed = 0;
        fov = 1;
    }

    public void clear() {
        elapsed = target = progress = handZoomProgress = 0;
        partialTicks = 0;
        fov = 1;
    }
}
