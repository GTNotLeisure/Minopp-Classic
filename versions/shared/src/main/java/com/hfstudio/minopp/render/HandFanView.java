package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.render.TableHands.Hand;

public record HandFanView(List<Sides> cards, boolean own, boolean visible) {
    public record Sides(CardFace front, CardFace back) {
    }

    public static final HandFanView EMPTY = new HandFanView(List.of(), false, false);

    public HandFanView {
        cards = List.copyOf(cards);
    }

    public static HandFanView capture(TableCards scene, CardGame snapshot, UUID bearer, UUID viewer, long now) {
        if (!scene.active() || HandFanVisibility.LOCAL.hidden(scene.game(), bearer, now)) return EMPTY;
        Hand hand = scene.hands().players().stream().filter(value -> value.player().equals(bearer)).findFirst().orElse(null);
        if (hand == null || hand.count() == 0) return EMPTY;
        CardPlayer holder = snapshot != null && snapshot.id == scene.game() ? snapshot.deAmputate(bearer) : null;
        boolean own = Objects.equals(bearer, viewer), visible = own || holder != null && holder.handVisibleUntil > now;
        boolean current = holder != null && holder.hand.size() == hand.count();
        int count = Math.min(TableHands.FAN_LIMIT, hand.count());
        List<Sides> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Card card = current ? holder.hand.get(holder.hand.size() - count + i) : null;
            CardFace front = visible && card != null ? shown(card.face(scene.dark())) : null;
            CardFace back = card != null ? shown(card.backFace(scene.dark()))
                    : hand.backs().size() == count ? shown(hand.backs().get(i)) : null;
            cards.add(new Sides(front, back));
        }
        return new HandFanView(cards, own, visible);
    }

    private static CardFace shown(CardFace face) {
        return face == null || face.isHidden() ? null : face;
    }
}
