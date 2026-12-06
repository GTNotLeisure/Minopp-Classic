package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

import com.hfstudio.minopp.config.Prefs;
import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.PendingDecision;

public class WorldHandControls {
    public record Context(long table, long revision, CardGame game, CardPlayer me, UUID aimed,
                          boolean overTable, boolean sameTable, boolean overPile, UUID lastPlayedBy) {
    }

    private final Consumer<HandRequest> send;
    private final BiConsumer<String, Object[]> notice;
    private final Function<HandAction, String> names;
    private final Runnable selectionSound;

    public WorldHandControls(Consumer<HandRequest> send, BiConsumer<String, Object[]> notice, Function<HandAction, String> names, Runnable selectionSound) {
        this.send = send;
        this.notice = notice;
        this.names = names;
        this.selectionSound = selectionSound;
    }

    public boolean action(Context context, HandAction action, boolean repeat, boolean shift, boolean shout, boolean flex) {
        if (context == null || action == null || action.modifier()) return false;
        if (repeat && action != HandAction.PREVIOUS && action != HandAction.NEXT) return true;
        switch (action) {
            case PREVIOUS, NEXT -> {
                List<Card> cards = sorted(context);
                HandLayout layout = HandSession.LOCAL.layout();
                layout.cards(context.game().id, cards.stream().map(card -> card.uid).toList());
                int previous = layout.selected();
                layout.select(previous + (action == HandAction.PREVIOUS ? -1 : 1));
                if (previous != layout.selected()) {
                    selectionSound.run();
                    TurnAttention.LOCAL.pedal();
                }
            }
            case PLAY, STACK -> {
                if (action == HandAction.STACK && context.game().pendingDraw <= 0) return false;
                List<Card> cards = sorted(context);
                HandLayout layout = HandSession.LOCAL.layout();
                layout.cards(context.game().id, cards.stream().map(card -> card.uid).toList());
                if (!cards.isEmpty()) {
                    TurnAttention.LOCAL.pedal();
                    Card card = cards.get(layout.selected());
                    PlayChoicePlan choice = PlayChoicePlan.capture(context.game(), context.me(), card, flex);
                    String reason = context.game().whyCannotPlay(context.me(), card, choice.useFlex());
                    if (reason != null) notice.accept(reason, new Object[0]);
                    else send(context, HandAction.PLAY, card.uid, null, shout, flex);
                }
            }
            case DRAW -> {
                if (ownTurn(context)) send(context, action, -1, null, false, false);
            }
            case SHOUT -> {
                if (!context.me().hasShoutedMino && (context.me().hand.size() == 1 || context.me().hand.size() == 2 && ownTurn(context)))
                    send(context, action, -1, null, false, false);
            }
            case HAND -> send(context, action, -1, null, false, false);
            case DOUBT -> doubt(context);
            default -> {
                return false;
            }
        }
        return true;
    }

    public boolean rightClick(Context context) {
        if (context == null || Prefs.get("classicInteraction").value() != 0 && context.overTable()) return false;
        return action(context, HandAction.HAND, false, false, false, false);
    }

    public void openDecision(Context context, UUID id) {
        send(context, HandAction.HAND, -1, id, false, false);
    }

    public boolean use(Context context, boolean shout, boolean flex) {
        if (context == null) return false;
        if (Prefs.get("classicInteraction").value() != 0 && context.overTable()) {
            if (!context.sameTable()) return false;
            TurnAttention.LOCAL.pedal();
            return action(context, context.overPile() ? HandAction.DRAW : HandAction.PLAY, false, false, shout, flex);
        }
        return action(context, HandAction.HAND, false, false, false, false);
    }

    public boolean scroll(Context context, double amount) {
        if (context == null || amount == 0) return false;
        TurnAttention.LOCAL.pedal();
        List<Card> cards = sorted(context);
        HandLayout layout = HandSession.LOCAL.layout();
        layout.cards(context.game().id, cards.stream().map(card -> card.uid).toList());
        layout.select(Math.max(0, Math.min(cards.size() - 1, layout.selected() - (int) Math.signum(amount))));
        return true;
    }

    private static List<Card> sorted(Context context) {
        List<Card> cards = new ArrayList<>(context.me().hand);
        cards.sort((a, b) -> a.compareTo(b, context.game().darkSide));
        return cards;
    }

    private static boolean ownTurn(Context context) {
        return context.game().currentPlayer().equals(context.me()) && !context.game().awaitingCutIn && !context.game().isTurnTransitioning();
    }

    private boolean canDoubt(Context context, CardPlayer target) {
        return target != null && !target.eliminated && !target.equals(context.me()) && !target.equals(context.game().currentPlayer())
                && !target.hasShoutedMino && target.hand.size() == 1;
    }

    private void doubt(Context context) {
        PendingDecision decision = context.game().decisionFor(context.me().uuid);
        if (decision != null && decision.type == PendingDecision.Type.CHALLENGE) {
            if (System.currentTimeMillis() < decision.deadline)
                send(context, HandAction.DOUBT, -1, null, false, false);
            return;
        }
        CardPlayer target = context.aimed() == null ? null : context.game().deAmputate(context.aimed());
        if (!canDoubt(context, target)) target = context.game().deAmputate(context.lastPlayedBy());
        if (!canDoubt(context, target)) {
            target = null;
            for (CardPlayer candidate : context.game().players)
                if (canDoubt(context, candidate)) {
                    if (target != null) {
                        notice.accept("gui.minopp.controls.doubt_target", new Object[]{names.apply(HandAction.DOUBT)});
                        return;
                    }
                    target = candidate;
                }
        }
        if (target == null) notice.accept("gui.minopp.controls.no_doubt_target", new Object[0]);
        else send(context, HandAction.DOUBT, -1, target.uuid, false, false);
    }

    private void send(Context context, HandAction action, int card, UUID target, boolean shout, boolean flex) {
        if (action == HandAction.DRAW) TurnAttention.LOCAL.pedal();
        send.accept(new HandRequest(context.table(), context.game().id, context.revision(), action, card, target, shout, flex));
    }
}
