package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.PendingDecision;
import com.hfstudio.minopp.game.PlayContext.PlayChoices;
import com.hfstudio.minopp.item.HandBinding;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;

public class WorldHandActions {
    private WorldHandActions() {
    }

    public static void apply(ServerPlayer player, HandRequest request) {
        if (player.containerMenu != player.inventoryMenu) return;
        TableEntity table = HandBinding.heldTable(player);
        if (table == null || table.getBlockPos().asLong() != request.table() || table.game().id != request.game())
            return;
        if (request.action() == HandAction.HAND) {
            if (request.target() != null) {
                PendingDecision decision = table.game().decisionFor(player.getUUID());
                if (decision == null || !decision.id.equals(request.target())) return;
            }
            table.open(player);
            return;
        }
        if (table.revision() != request.revision()) {
            table.watch(player);
            return;
        }
        CardGame game = table.game();
        CardPlayer me = game.deAmputate(player.getUUID());
        PendingDecision pending = game.decisionFor(me.uuid);
        switch (request.action()) {
            case DRAW -> table.handlePlayerAction(game.playNoCard(me), player);
            case SHOUT -> table.handle(game.shoutMino(me), player);
            case DOUBT -> {
                if (pending != null && pending.type == PendingDecision.Type.CHALLENGE)
                    table.handle(game.answerDecision(me, pending.id, 1, null), player);
                else table.handle(game.doubtMino(me, request.target()), player);
            }
            case PLAY -> {
                if (pending != null) {
                    table.open(player);
                    return;
                }
                Card card = me.hand.stream().filter(value -> value.uid == request.card()).findFirst().orElse(null);
                if (card != null) play(table, player, game, me, card, request);
            }
            default -> {
            }
        }
    }

    private static void play(TableEntity table, ServerPlayer player, CardGame game, CardPlayer me, Card card, HandRequest request) {
        PlayChoices choices = new PlayChoices();
        choices.shout = request.shout() && me.hand.size() == 2;
        PlayChoicePlan choice = PlayChoicePlan.capture(game, me, card, request.flex());
        choices.useFlex = choice.useFlex();
        if (game.whyCannotPlay(me, card, choices.useFlex) != null || !choice.needsInput()) {
            table.handlePlayerAction(game.playCard(me, card.uid, choices), player);
        } else {
            player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                    new PlatformTableMenu(id, inventory, table).beginPlay(card.uid, choices.shout, choices.useFlex),
                    Component.translatable("gui.minopp.seats.title")));
        }
    }
}
