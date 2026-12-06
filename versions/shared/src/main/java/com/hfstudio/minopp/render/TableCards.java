package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardColor;

public record TableCards(long game, boolean active, boolean dark, CardFace drawBack, CardFace top, UUID owner,
                         List<Played> played, List<Played> discarded, TableHands hands, CardColor currentColor,
                         TableTurn turn, TableRolls rolls, TableFxView effects, UUID lastPlayedBy) {
    public record Played(CardFace face, UUID owner, int index) {
    }

    public static final TableCards EMPTY = new TableCards(0, false, false, null, null, null, List.of(), List.of(), TableHands.EMPTY, CardColor.WILD, TableTurn.EMPTY, TableRolls.EMPTY, TableFxView.EMPTY);

    public TableCards {
        played = List.copyOf(played);
        discarded = List.copyOf(discarded);
    }

    public TableCards(long game, boolean active, boolean dark, CardFace drawBack, CardFace top, UUID owner,
                      List<Played> played, List<Played> discarded, TableHands hands, CardColor currentColor,
                      TableTurn turn, TableRolls rolls, TableFxView effects) {
        this(game, active, dark, drawBack, top, owner, played, discarded, hands, currentColor, turn, rolls, effects, null);
    }

    public static TableCards capture(CardGame game, boolean showBacks) {
        return capture(game, showBacks, EMPTY);
    }

    public static TableCards capture(CardGame game, boolean showBacks, TableCards previous) {
        return capture(game, showBacks, previous, null);
    }

    public static TableCards capture(CardGame game, boolean showBacks, TableCards previous, UUID lastPlayedBy) {
        if (game == null || game.topCard == null) return EMPTY;
        Card shown = game.deck.isEmpty() ? game.topCard : game.deck.get(game.deck.size() - 1);
        boolean sameGame = previous.active() && previous.game() == game.id;
        boolean flipped = sameGame && previous.dark() != game.darkSide;
        CardFace alternate = showBacks || flipped ? game.darkSide ? game.topCard.light : game.topCard.dark
                : sameGame && previous.effects().topUid() == game.topCard.uid ? previous.effects().alternate() : null;
        return new TableCards(game.id, true, game.darkSide, showBacks ? shown.backFace(game.darkSide) : null,
                game.topFace(), game.topCard.owner, visible(game.playedCards(), game),
                game.hasSeparateDiscardPile() ? visible(game.discardDeck, game) : List.of(), TableHands.capture(game, showBacks), game.currentColor, TableTurn.capture(game), TableRolls.capture(game), TableFxView.capture(game, alternate), lastPlayedBy);
    }

    private static List<Played> visible(List<Card> cards, CardGame game) {
        List<Played> result = new ArrayList<>();
        for (int i = Math.max(0, cards.size() - 20); i < cards.size(); i++) {
            Card card = cards.get(i);
            result.add(new Played(game.face(card), card.owner, i));
        }
        return result;
    }
}
