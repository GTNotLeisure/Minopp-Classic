package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.CardType;
import com.hfstudio.minopp.game.CardType.Choice;
import com.hfstudio.minopp.game.GameRules;

public record PlayChoicePlan(boolean useFlex, boolean needsColor, int targetCount, boolean needsNumber,
                             int pickCount) {
    public static PlayChoicePlan capture(CardGame game, CardPlayer player, Card card, boolean flexHeld) {
        CardFace face = game.face(card);
        CardType type = face.type();
        boolean flex = game.currentPlayer().equals(player) && flexHeld && player.powerOn
                && game.config().getBool(GameRules.FLEX_POWER) && (type.hasFlex() || face.flexColor != null);
        Choice choice = type.choiceFor(flex);
        int targets = choice.targetCount();
        if (game.config().getBool(GameRules.SEVEN_ZERO) && face.isNumber() && face.number == 7
                && game.activePlayers().size() > 2) targets = Math.max(targets, 1);
        return new PlayChoicePlan(flex, choice.needsColor(), targets, choice.needsNumber(),
                type.pickCount(player.hand.size() - 1));
    }

    public boolean needsInput() {
        return needsColor || targetCount > 0 || needsNumber || pickCount > 0;
    }
}
