package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.config.MinoConfig;
import com.hfstudio.minopp.game.CardPack;
import com.hfstudio.minopp.util.Chat;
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
import com.hfstudio.minopp.game.TableConfig;
import com.hfstudio.minopp.Mino;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.ClickType;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;

public class TableMenu extends ContainerChest {

    private static final int PAGE_SIZE = 45;
    private final BlockEntityMinoTable table;
    private final EntityPlayer viewer;
    private final InventoryBasic display;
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

    private boolean settings;
    private boolean packs;
    private CardPack editingPack;

    public TableMenu(EntityPlayer player, BlockEntityMinoTable table) {
        this(player, table, new InventoryBasic("gui.minopp.seats.title", false, 54));
    }

    private TableMenu(EntityPlayer player, BlockEntityMinoTable table, InventoryBasic display) {
        super(player.inventory, display, player);
        this.table = table;
        this.viewer = player;
        this.display = display;
        refresh();
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return viewer == player && table.inReach(player);
    }

    @Override
    public ItemStack slotClick(int slot, int button, ClickType type, EntityPlayer player) {
        return ItemStack.EMPTY;
    }

    @Override
    public void detectAndSendChanges() {
        if (table != null && revision != table.revision()) refresh();
        super.detectAndSendChanges();
    }

    public void press(int slot, long expectedView, boolean control, EntityPlayer player) {
        if (expectedView != view || !canInteractWith(player) || slot < 0 || slot >= actions.length) return;
        if (revision == table.revision() && actions[slot] != null) {
            shout = control;
            actions[slot].run();
        }
        refresh();
        super.detectAndSendChanges();
    }

    private void refresh() {
        revision = table.revision();
        view++;
        if (selectionRevision != revision) selected = null;
        Arrays.fill(actions, null);
        display.clear();
        CardGame game = table.game();
        if (game == null) {
            if (settings && table.canManage(viewer)) {
                showSettings();
                return;
            }
            for (CardPlayer seat : table.occupied()) {
                var name = Chat.literal(seat.name);
                if (Teams.enabled(table.config) && seat.team >= 0)
                    name.appendText(" ").appendSibling(Teams.name(seat.team));
                show(seat.seat, seat.bot ? Items.ARMOR_STAND : Items.SKULL, name, () -> table.nextTeam(viewer, seat));
            }
            if (table.mayManageBots(viewer)) {
                show(46, Items.ARMOR_STAND, text("gui.minopp.seats.bot_add"), () -> table.addBot(viewer));
                show(47, Item.getItemFromBlock(Blocks.BARRIER), text("gui.minopp.seats.bot_clear"), () -> {
                    table.clearBots(viewer);
                });
            }
            if (table.canManage(viewer)) {
                show(48, Items.BOOK, text("gui.minopp.seats.settings"), () -> {
                    settings = true;
                    page = 0;
                });
                show(49, Items.EMERALD, text("gui.minopp.seats.start_plain"), () -> table.start(viewer));
            }
            return;
        }
        settings = false;
        if (table.canManage(viewer))
            show(52, Item.getItemFromBlock(Blocks.BARRIER), text("gui.minopp.seats.stop_plain"), () -> table.stop(viewer));
        show(49, CardModels.face(game.topFace()), game.topFace().getDisplayName(), null);
        CardPlayer me = game.deAmputate(viewer.getUniqueID());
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
        show(46, Mino.HAND, text("gui.minopp.hand.draw"), () -> table.handle(game.playNoCard(me), viewer));
        show(47, Items.GOLD_NUGGET, text("gui.minopp.hand.shout"), () -> table.handle(game.shoutMino(me), viewer));
        CardColor color = game.colors().get(Math.floorMod(colorIndex, game.colors().size()));
        show(48, icon(color), text(color.langKey()), () -> colorIndex++);
        show(50, Items.CLOCK, text("gui.minopp.hand.overview"), () -> overview = true);
        if (me.powerOn && table.config.getBool(GameRules.FLEX_POWER)) {
            show(51, flex ? Item.getItemFromBlock(Blocks.REDSTONE_TORCH) : Item.getItemFromBlock(Blocks.LEVER), text("gui.minopp.rule.flexPower"), () -> flex = !flex);
        }
    }

    private void showOverview(CardGame game, CardPlayer me) {
        show(46, Items.ARROW, text("gui.back"), () -> {
            if (inspected == null) overview = false;
            inspected = null;
            page = 0;
        });
        boolean peek = MinoConfig.gameplay.allowPeeking && table.config.getBool(GameRules.PEEK_HANDS);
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
            var name = Chat.literal(other.name);
            if (!game.hiddenCounts.contains(other.uuid)) name.appendText(" (" + other.hand.size() + ")");
            show(other.seat, Items.SKULL, name, peek || game.showsHand(me, other) ? () -> inspected = other.uuid : null);
        }
        if (table.config.getBool(GameRules.COINS) && !me.coinUsed) {
            if (!me.coinLocked) show(51, Items.GOLD_NUGGET, text("gui.minopp.coin.tip_flip"),
                    () -> table.handle(game.useCoin(me, true), viewer));
            show(50, Items.GOLD_INGOT, text(me.coinNoMercy ? "gui.minopp.coin.no_mercy" : "gui.minopp.coin.mercy"),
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
        show(46, Item.getItemFromBlock(Blocks.BARRIER), text("gui.cancel"), () -> selected = null);
        if (choices.targets.size() < Math.min(choice.targetCount(), targets.size())) {
            int slot = 0;
            for (CardPlayer other : targets) {
                if (!choices.targets.contains(other.uuid)) show(slot++, Items.SKULL, Chat.literal(other.name),
                        () -> choices.targets.add(other.uuid));
            }
        } else if (choice.needsNumber() && choices.number == -1) {
            for (int n = 1; n <= 9; n++) {
                int value = n;
                show(n - 1, Items.PAPER, Chat.literal(Integer.toString(n)), () -> choices.number = value);
            }
        } else {
            int count = game.face(selected).type().pickCount(me.hand.size() - 1);
            if (count > 0) {
                List<Card> cards = new ArrayList<>(me.hand);
                cards.remove(selected);
                selectCards(game, cards, choices.picks, count);
            }
            if (choices.picks.size() == count)
                show(50, Items.EMERALD, text("gui.minopp.choice.confirm"), () -> play(game, me));
        }
    }

    private void selectCards(CardGame game, List<Card> cards, List<Integer> picked, int required) {
        paged(cards, slot -> {
            Card card = cards.get(page * PAGE_SIZE + slot);
            ItemStack stack = CardModels.face(game.face(card));
            ITextComponent name = picked.contains(card.uid) ? Chat.literal("[x] ").appendSibling(card.getDisplayName(game.darkSide))
                    : card.getDisplayName(game.darkSide);
            show(slot, stack, name, () -> {
                if (!picked.remove(Integer.valueOf(card.uid)) && picked.size() < required) picked.add(card.uid);
            });
        });
    }

    private void decisions(CardGame game, CardPlayer me, PendingDecision decision) {
        switch (decision.type) {
            case CHALLENGE -> {
                show(0, dye(EnumDyeColor.LIME), text("gui.yes"), () -> table.handle(game.answerDecision(me, decision.id, 1, null), viewer));
                show(1, dye(EnumDyeColor.RED), text("gui.no"), () -> table.handle(game.answerDecision(me, decision.id, 0, null), viewer));
            }
            case ROULETTE_COLOR -> {
                for (CardColor color : game.colors())
                    show(color.ordinal(), icon(color), text(color.langKey()),
                            () -> table.handle(game.answerDecision(me, decision.id, color.ordinal(), null), viewer));
            }
            case POINT_TAKEN -> {
                int slot = 0;
                for (CardPlayer other : game.activePlayers()) {
                    if (!other.equals(me)) show(slot++, Items.SKULL, Chat.literal(other.name),
                            () -> table.handle(game.answerDecision(me, decision.id, 0, other.uuid), viewer));
                }
            }
            case CUSTOM -> {
                if (CardDecisions.DISCARD.equals(decision.typeId)) {
                    int need = CardDecisions.count(decision) - decision.data.getIntArray("picked").length;
                    selectCards(game, CardDecisions.cards(game, decision), batch, need);
                    if (batch.size() == need) show(50, Items.EMERALD, text("gui.minopp.choice.confirm"), () ->
                            table.handle(game.answerDecision(me, decision.id, batch.stream().mapToInt(Integer::intValue).toArray(), null), viewer));
                    return;
                }
                boolean recycle = CardDecisions.RECYCLE.equals(decision.typeId);
                if (recycle || CardDecisions.SWAP.equals(decision.typeId) || CardDecisions.REPLAY.equals(decision.typeId)) {
                    List<Card> cards = CardDecisions.cards(game, decision);
                    List<CardPlayer> recipients = game.activePlayers();
                    int self = recipients.indexOf(me);
                    CardPlayer recipient = recipients.get(Math.floorMod(self + recipientIndex, recipients.size()));
                    if (recycle) show(51, Items.SKULL, Chat.translatable("gui.minopp.choice.recipient", recipient.name),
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

    private void show(int slot, Item item, ITextComponent name, Runnable action) {
        show(slot, new ItemStack(item), name, action);
    }

    private void show(int slot, ItemStack stack, ITextComponent name, Runnable action) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        if (action != null) tag.setLong("view", view);
        tag.setString("label", Chat.toJson(name));
        stack.setTagCompound(tag);
        stack.setStackDisplayName(name.getFormattedText());
        display.setInventorySlotContents(slot, stack);
        actions[slot] = action;
    }

    private static ITextComponent text(String key) {
        return Chat.translatable(key);
    }

    private void showSettings() {
        show(46, Items.ARROW, text("gui.back"), () -> {
            if (editingPack != null) editingPack = null;
            else settings = false;
            page = 0;
        });
        if (editingPack != null) {
            CardPack pack = editingPack;
            paged(pack.entries, slot -> {
                var entry = pack.entries.get(page * PAGE_SIZE + slot);
                var face = TableConfig.entryFaces(entry).get(0);
                int count = table.config.getCount(pack, entry);
                show(slot, CardModels.face(face), face.getDisplayName().appendText(" x" + count), () ->
                        table.updateSettings(viewer, () -> table.config.setCount(TableConfig.countKey(pack, entry),
                                Math.floorMod(count + (shout ? -1 : 1), 65))));
            });
            return;
        }
        show(48, Items.BOOK, text(packs ? "gui.minopp.settings.tab.rules" : "gui.minopp.settings.tab.packs"), () -> {
            packs = !packs;
            page = 0;
        });
        if (packs) {
            List<CardPack> available = new ArrayList<>(CardPack.all());
            available.removeIf(pack -> pack.backSideOnly);
            paged(available, slot -> {
                CardPack pack = available.get(page * PAGE_SIZE + slot);
                boolean on = table.config.isPackEnabled(pack.id);
                show(slot, on ? Items.EMERALD : Items.PAPER, text(pack.langKey()), () -> {
                    if (shout) {
                        editingPack = pack;
                        page = 0;
                    } else table.updateSettings(viewer, () -> table.config.setPackEnabled(pack.id, !on));
                });
            });
        } else {
            var rules = GameRules.all();
            paged(rules, slot -> {
                var rule = rules.get(page * PAGE_SIZE + slot);
                int value = table.config.getInt(rule.id());
                show(slot, Items.PAPER, text(rule.langKey()).appendText(" " + value), () -> table.updateSettings(viewer, () -> {
                    int next = value >= rule.max() ? rule.min() : value + 1;
                    if (GameRules.presets(rule.id()) != null) next = GameRules.stepPreset(rule.id(), value, 1);
                    table.config.set(rule.id(), next);
                }));
            });
        }
    }

    private static ItemStack dye(EnumDyeColor color) {
        return new ItemStack(Items.DYE, 1, color.getDyeDamage());
    }

    private static ItemStack icon(CardColor color) {
        return dye(switch (color) {
            case RED, RUBY -> EnumDyeColor.RED;
            case GREEN, PERIDOT -> EnumDyeColor.LIME;
            case YELLOW, TOPAZ -> EnumDyeColor.YELLOW;
            case BLUE, LAPIS -> EnumDyeColor.BLUE;
            case PINK -> EnumDyeColor.PINK;
            case AQUAMARINE, TEAL -> EnumDyeColor.CYAN;
            case ORANGE, COPPER -> EnumDyeColor.ORANGE;
            case PURPLE, FLUORITE -> EnumDyeColor.PURPLE;
            case COLORLESS -> EnumDyeColor.GRAY;
            case QUARTZ -> EnumDyeColor.WHITE;
            case WILD -> EnumDyeColor.BLACK;
        });
    }
}
