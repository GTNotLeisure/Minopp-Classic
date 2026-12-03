package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.block.TableLobby.Seat;
import com.hfstudio.minopp.config.GameplayConfig;
import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.data.StackData;
import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.CardDecisions;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.CardType.Choice;
import com.hfstudio.minopp.game.DecisionTypes;
import com.hfstudio.minopp.game.DecisionTypes.Option;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.PendingDecision;
import com.hfstudio.minopp.game.PlayContext.PlayChoices;
import com.hfstudio.minopp.game.Teams;
import com.hfstudio.minopp.Mino;

import net.minecraft.nbt.LongTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;

public abstract class TableMenu extends ChestMenu {

    private static final int PAGE_SIZE = 45;
    private final TableEntity table;
    private final Player viewer;
    private final SimpleContainer display;
    private final Runnable[] actions = new Runnable[54];
    private long revision = -1;
    private long view = ThreadLocalRandom.current().nextLong();
    private int page;
    private int colorIndex;
    private boolean shout;
    private boolean flex;
    private boolean overview;
    private UUID inspected;
    private Card selected;
    private PlayChoices choices;
    private long selectionRevision;
    private final List<Integer> batch = new ArrayList<>();
    private PendingDecision batchDecision;
    private int recipientIndex;

    protected TableMenu(int id, Inventory inventory, TableEntity table) {
        this(id, inventory, table, new SimpleContainer(54));
    }

    private TableMenu(int id, Inventory inventory, TableEntity table, SimpleContainer display) {
        super(Mino.TABLE_MENU.get(), id, inventory, display, 6);
        this.table = table;
        this.viewer = inventory.player;
        this.display = display;
        refresh();
    }

    protected abstract void label(ItemStack stack, Component text);

    @Override
    public boolean stillValid(Player player) {
        return player == viewer && table.inReach(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void broadcastChanges() {
        if (table != null && revision != table.revision()) refresh();
        super.broadcastChanges();
    }

    public void press(int slot, long expectedView, boolean control, Player player) {
        if (expectedView != view || !stillValid(player) || slot < 0 || slot >= actions.length) return;
        if (revision == table.revision() && actions[slot] != null) {
            shout = control;
            actions[slot].run();
        }
        refresh();
        super.broadcastChanges();
    }

    private void refresh() {
        revision = table.revision();
        view++;
        if (selectionRevision != revision) selected = null;
        Arrays.fill(actions, null);
        display.clearContent();
        CardGame game = table.game();
        if (game == null) {
            for (Seat seat : table.lobby().occupied()) {
                var name = Component.literal(seat.name());
                if (Teams.enabled(table.config) && seat.team() >= 0) name.append(" ").append(Teams.name(seat.team()));
                show(seat.index(), seat.bot() ? Items.ARMOR_STAND : Items.PLAYER_HEAD, name, () -> table.nextTeam(viewer, seat));
            }
            if (table.mayManageBots(viewer)) {
                show(46, Items.ARMOR_STAND, text("gui.minopp.seats.bot_add"), () -> table.addBot(viewer));
                show(47, Items.BARRIER, text("gui.minopp.seats.bot_clear"), () -> {
                    for (Seat seat : table.lobby().occupied()) if (seat.bot()) table.removeBot(viewer, seat);
                });
            }
            if (table.isHost(viewer)) {
                GameData settings = table.config.toTag();
                settings.putLong("pos", table.getBlockPos().asLong());
                settings.putLong("revision", table.revision());
                ItemStack book = new ItemStack(Items.BOOK);
                StackData.put(book, "tableSettings", settings.tag());
                show(48, book, text("gui.minopp.seats.settings"), null);
                show(49, Items.EMERALD, text("gui.minopp.seats.start_plain"), () -> table.start(viewer));
            }
            return;
        }
        show(49, CardModels.face(game.topFace()), game.topFace().getDisplayName(), null);
        CardPlayer me = game.deAmputate(viewer.getUUID());
        if (me == null || me.eliminated) return;
        PendingDecision decision = game.decisionFor(me.uuid);
        if (batchDecision != decision) {
            batch.clear();
            batchDecision = decision;
            recipientIndex = 0;
        }
        if (decision != null && !decision.isAnswered()) {
            decisions(game, me, decision);
            return;
        }
        if (overview) {
            showOverview(game, me);
            return;
        }
        if (selected != null) {
            choose(game, me);
            return;
        }
        List<Card> hand = new ArrayList<>(me.hand);
        hand.sort((a, b) -> a.compareTo(b, game.darkSide));
        paged(hand, slot -> {
            Card card = hand.get(page * PAGE_SIZE + slot);
            show(slot, CardModels.face(card.face(game.darkSide)), card.getDisplayName(game.darkSide), () -> {
                choices = new PlayChoices();
                choices.color = game.colors().get(Math.floorMod(colorIndex, game.colors().size()));
                choices.shout = shout && me.hand.size() == 2;
                choices.useFlex = flex && me.powerOn && table.config.getBool(GameRules.FLEX_POWER) && card.face(game.darkSide).type().hasFlex();
                selected = card;
                selectionRevision = revision;
                page = 0;
                Choice choice = game.face(card).type().choiceFor(choices.useFlex);
                if (choice.targetCount() == 0 && !choice.needsNumber() && game.face(card).type().pickCount(me.hand.size() - 1) == 0)
                    play(game, me);
            });
        });
        show(46, Mino.HAND.get(), text("gui.minopp.hand.draw"), () -> table.handle(game.playNoCard(me), viewer));
        show(47, Items.BELL, text("gui.minopp.hand.shout"), () -> table.handle(game.shoutMino(me), viewer));
        CardColor color = game.colors().get(Math.floorMod(colorIndex, game.colors().size()));
        show(48, icon(color), text(color.langKey()), () -> colorIndex++);
        show(50, Items.CLOCK, text("gui.minopp.hand.overview"), () -> overview = true);
        if (me.powerOn && table.config.getBool(GameRules.FLEX_POWER)) {
            show(51, flex ? Items.REDSTONE_TORCH : Items.LEVER, text("gui.minopp.rule.flexPower"), () -> flex = !flex);
        }
    }

    private void showOverview(CardGame game, CardPlayer me) {
        show(46, Items.ARROW, text("gui.back"), () -> {
            if (inspected == null) overview = false;
            inspected = null;
            page = 0;
        });
        boolean peek = GameplayConfig.FILE.instance().allowPeeking && table.config.getBool(GameRules.PEEK_HANDS);
        CardPlayer holder = inspected == null ? null : game.deAmputate(inspected);
        if (holder != null && (peek || game.showsHand(me, holder))) {
            paged(holder.hand, slot -> {
                Card card = holder.hand.get(page * PAGE_SIZE + slot);
                show(slot, CardModels.face(game.face(card)), card.getDisplayName(game.darkSide), null);
            });
            return;
        }
        inspected = null;
        for (CardPlayer other : game.players) {
            var name = Component.literal(other.name);
            if (!game.hiddenCounts.contains(other.uuid)) name.append(" (" + other.hand.size() + ")");
            show(other.seat, Items.PLAYER_HEAD, name, peek || game.showsHand(me, other) ? () -> inspected = other.uuid : null);
        }
        if (table.config.getBool(GameRules.COINS) && !me.coinUsed) {
            if (!me.coinLocked) show(51, Items.GOLD_NUGGET, text("gui.minopp.coin.tip_flip"),
                    () -> table.handle(game.useCoin(me, true), viewer));
            show(52, Items.GOLD_INGOT, text(me.coinNoMercy ? "gui.minopp.coin.no_mercy" : "gui.minopp.coin.mercy"),
                    () -> table.handle(game.useCoin(me, false), viewer));
        }
    }

    private void play(CardGame game, CardPlayer me) {
        Card card = selected;
        selected = null;
        table.handle(game.playCard(me, card.uid, choices), viewer);
    }

    private void choose(CardGame game, CardPlayer me) {
        Choice choice = game.face(selected).type().choiceFor(choices.useFlex);
        List<CardPlayer> targets = game.activePlayers();
        targets.remove(me);
        show(46, Items.BARRIER, text("gui.cancel"), () -> selected = null);
        if (choices.targets.size() < Math.min(choice.targetCount(), targets.size())) {
            int slot = 0;
            for (CardPlayer other : targets) {
                if (!choices.targets.contains(other.uuid))
                    show(slot++, Items.PLAYER_HEAD, Component.literal(other.name),
                            () -> choices.targets.add(other.uuid));
            }
        } else if (choice.needsNumber() && choices.number == -1) {
            for (int n = 1; n <= 9; n++) {
                int value = n;
                show(n - 1, Items.PAPER, Component.literal(Integer.toString(n)), () -> choices.number = value);
            }
        } else {
            int count = game.face(selected).type().pickCount(me.hand.size() - 1);
            if (count > 0) {
                List<Card> cards = new ArrayList<>(me.hand);
                cards.remove(selected);
                selectCards(game, cards, choices.picks, count);
            }
            if (choices.picks.size() == count)
                show(52, Items.EMERALD, text("gui.minopp.choice.confirm"), () -> play(game, me));
        }
    }

    private void selectCards(CardGame game, List<Card> cards, List<Integer> picked, int required) {
        paged(cards, slot -> {
            Card card = cards.get(page * PAGE_SIZE + slot);
            ItemStack stack = CardModels.face(game.face(card));
            Component name = picked.contains(card.uid) ? Component.literal("[x] ").append(card.getDisplayName(game.darkSide))
                    : card.getDisplayName(game.darkSide);
            show(slot, stack, name, () -> {
                if (!picked.remove(Integer.valueOf(card.uid)) && picked.size() < required) picked.add(card.uid);
            });
        });
    }

    private void decisions(CardGame game, CardPlayer me, PendingDecision decision) {
        switch (decision.type) {
            case CHALLENGE -> {
                show(0, PlatformCardModel.dye(DyeColor.LIME), text("gui.yes"), () -> table.handle(game.answerDecision(me, decision.id, 1, null), viewer));
                show(1, PlatformCardModel.dye(DyeColor.RED), text("gui.no"), () -> table.handle(game.answerDecision(me, decision.id, 0, null), viewer));
            }
            case ROULETTE_COLOR -> {
                for (CardColor color : game.colors())
                    show(color.ordinal(), icon(color), text(color.langKey()),
                            () -> table.handle(game.answerDecision(me, decision.id, color.ordinal(), null), viewer));
            }
            case POINT_TAKEN -> {
                int slot = 0;
                for (CardPlayer other : game.activePlayers()) {
                    if (!other.equals(me)) show(slot++, Items.PLAYER_HEAD, Component.literal(other.name),
                            () -> table.handle(game.answerDecision(me, decision.id, 0, other.uuid), viewer));
                }
            }
            case CUSTOM -> {
                if (CardDecisions.DISCARD.equals(decision.typeId)) {
                    int need = CardDecisions.count(decision) - decision.data.getIntArray("picked").length;
                    selectCards(game, CardDecisions.cards(game, decision), batch, need);
                    if (batch.size() == need) show(52, Items.EMERALD, text("gui.minopp.choice.confirm"), () ->
                            table.handle(game.answerDecision(me, decision.id, batch.stream().mapToInt(Integer::intValue).toArray(), null), viewer));
                    return;
                }
                boolean recycle = CardDecisions.RECYCLE.equals(decision.typeId);
                if (recycle || CardDecisions.SWAP.equals(decision.typeId) || CardDecisions.REPLAY.equals(decision.typeId)) {
                    List<Card> cards = CardDecisions.cards(game, decision);
                    List<CardPlayer> recipients = game.activePlayers();
                    int self = recipients.indexOf(me);
                    CardPlayer recipient = recipients.get(Math.floorMod(self + recipientIndex, recipients.size()));
                    if (recycle)
                        show(51, Items.PLAYER_HEAD, Component.translatable("gui.minopp.choice.recipient", recipient.name),
                                () -> recipientIndex++);
                    paged(cards, slot -> {
                        Card card = cards.get(page * PAGE_SIZE + slot);
                        show(slot, CardModels.face(game.face(card)), card.getDisplayName(game.darkSide),
                                () -> table.handle(game.answerDecision(me, decision.id, card.uid, recycle ? recipient.uuid : null), viewer));
                    });
                    return;
                }
                List<Option> options = DecisionTypes.get(decision.typeId).handler().options(game, decision);
                paged(options, slot -> {
                    Option option = options.get(page * PAGE_SIZE + slot);
                    show(slot, Items.PAPER, text(option.labelKey()),
                            () -> table.handle(game.answerDecision(me, decision.id, option.value(), null), viewer));
                });
            }
        }
    }

    private void paged(List<?> entries, Consumer<Integer> row) {
        int last = Math.max(0, (entries.size() - 1) / PAGE_SIZE);
        page = Math.min(page, last);
        for (int i = 0; i < Math.min(PAGE_SIZE, entries.size() - page * PAGE_SIZE); i++) row.accept(i);
        if (page > 0) show(45, Items.ARROW, text("spectatorMenu.previous_page"), () -> page--);
        if (page < last) show(53, Items.ARROW, text("spectatorMenu.next_page"), () -> page++);
    }

    private void show(int slot, Item item, Component name, Runnable action) {
        show(slot, new ItemStack(item), name, action);
    }

    private void show(int slot, ItemStack stack, Component name, Runnable action) {
        if (action != null) StackData.put(stack, "view", LongTag.valueOf(view));
        label(stack, name);
        display.setItem(slot, stack);
        actions[slot] = action;
    }

    private static Component text(String key) {
        return Component.translatable(key);
    }

    private static Item icon(CardColor color) {
        return PlatformCardModel.dye(switch (color) {
            case RED, RUBY -> DyeColor.RED;
            case GREEN, PERIDOT -> DyeColor.LIME;
            case YELLOW, TOPAZ -> DyeColor.YELLOW;
            case BLUE, LAPIS -> DyeColor.BLUE;
            case PINK -> DyeColor.PINK;
            case AQUAMARINE, TEAL -> DyeColor.CYAN;
            case ORANGE, COPPER -> DyeColor.ORANGE;
            case PURPLE, FLUORITE -> DyeColor.PURPLE;
            case COLORLESS -> DyeColor.GRAY;
            case QUARTZ -> DyeColor.WHITE;
            case WILD -> DyeColor.BLACK;
        });
    }
}
