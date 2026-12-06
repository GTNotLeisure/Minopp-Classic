package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.List;
import java.util.UUID;
import java.util.HashSet;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.config.MinoConfig;
import com.hfstudio.minopp.gui.ui.LobbyAction;
import com.hfstudio.minopp.util.Chat;
import com.hfstudio.minopp.item.HandItem;
import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.CardDecisions;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.DecisionTypes;
import com.hfstudio.minopp.game.DecisionTypes.Option;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.TableConfig;
import net.minecraft.nbt.NBTTagList;
import com.hfstudio.minopp.game.PendingDecision;
import com.hfstudio.minopp.game.PlayContext.PlayChoices;
import com.hfstudio.minopp.game.Teams;
import com.hfstudio.minopp.platform.RoundSummaryData;
import com.hfstudio.minopp.Mino;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.ClickType;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;

public class TableMenu extends ContainerChest {

    private final BlockEntityMinoTable table;
    private final EntityPlayer viewer;
    private final InventoryBasic display;
    private final Runnable[] actions = new Runnable[54];
    private long revision = -1;
    private long view = ThreadLocalRandom.current().nextLong();
    private boolean frameDirty;
    private String panel;
    private boolean shout;
    private boolean flexModifier;
    private boolean overview;
    private boolean gameScreen, returnToWorld;
    private long screenGame;
    private UUID promptedDecision;
    private String inspectionContext = "";
    private boolean revealed;
    private Card selected;
    private PlayChoicePlan choicePlan;
    private CardGame viewGame;
    private PlayChoices choices;
    private boolean forceColor;
    private boolean deferredChoice;
    private long selectionRevision;
    private boolean selectionDark;
    private final List<Integer> batch = new ArrayList<>();
    private PendingDecision batchDecision;
    private int recipientIndex;
    private List<Card> displayedCards = List.of();
    private final Map<Integer, Runnable> cardActions = new HashMap<>();
    private List<Integer> pickedCards;
    private int pickLimit;
    private int targetLimit;
    private List<CardPlayer> targetOptions = List.of();
    private String choiceStep = "";
    private int colorHover = -1;
    private int colorCard = -1;
    private int focusedCard = -1;
    private long focusSequence;


    private String settings;
    private long settingsSession;
    private boolean settingsOpen;
    private boolean lobbyView;
    private UUID editedBot;
    private long botSession;

    public TableMenu beginPlay(int uid, boolean shout, boolean flex) {
        return begin(uid, shout, flex, false, false);
    }

    public TableMenu beginChoice(int uid, boolean forceColor) {
        return begin(uid, false, false, forceColor, true);
    }

    private TableMenu begin(int uid, boolean shout, boolean flex, boolean forceColor, boolean deferredChoice) {
        CardGame game = table.game();
        if (game == null) return this;
        CardPlayer me = game.deAmputate(viewer.getUniqueID());
        if (me == null || me.eliminated || game.decisionFor(me.uuid) != null) return this;
        Card card = me.hand.stream().filter(value -> value.uid == uid).findFirst().orElse(null);
        if (card == null) return this;
        returnToWorld = true;
        this.shout = shout;
        flexModifier = flex;
        chooseHand(game, me, card, forceColor, deferredChoice);
        refresh();
        return this;
    }

    public TableMenu openLobby() {
        gameScreen = false;
        returnToWorld = false;
        promptedDecision = null;
        lobbyView = true;
        refresh();
        return this;
    }

    public void closeSettings(EntityPlayer player, long session) {
        if (!settingsOpen || settings == null || session != settingsSession || !canInteractWith(player)) return;
        settings = null;
        refresh();
        detectAndSendChanges();
    }

    public TableMenu openBot(UUID bot) {
        gameScreen = false;
        returnToWorld = false;
        promptedDecision = null;
        editedBot = bot;
        botSession = ThreadLocalRandom.current().nextLong();
        refresh();
        return this;
    }

    public void configureBot(EntityPlayer player, long expectedView, NBTTagCompound config, boolean remove) {
        if (editedBot == null || !canInteractWith(player) || expectedView != botSession) return;
        table.configureBot(player, editedBot, config, remove);
        player.closeScreen();
    }

    public void debug(String action, long expectedView, EntityPlayerMP player) {
        if (expectedView != view || !canInteractWith(player) || revision != table.revision()) return;
        table.debug(player, action);
        refresh();
        detectAndSendChanges();
    }

    public void answer(DecisionReply reply, long expectedView, EntityPlayerMP player) {
        if (expectedView != view || !canInteractWith(player) || revision != table.revision() || !"choice".equals(panel))
            return;
        CardGame game = table.game();
        if (game == null) return;
        CardPlayer me = game.deAmputate(player.getUniqueID());
        if (me == null || me.eliminated) return;
        PendingDecision decision = game.decisionFor(me.uuid);
        if (decision == null || !decision.id.equals(reply.decision())) return;
        table.handle(game.answerDecision(me, reply.decision(), reply.answers(), reply.target()), player);
        refresh();
        detectAndSendChanges();
    }

    public void doubt(UUID target, long expectedView, EntityPlayerMP player) {
        if (expectedView != view || !canInteractWith(player) || revision != table.revision()) return;
        CardGame game = table.game();
        if (game == null) return;
        CardPlayer me = game.deAmputate(player.getUniqueID());
        if (me == null || me.eliminated) return;
        table.handle(game.doubtMino(me, target), player);
        refresh();
        detectAndSendChanges();
    }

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
        if (frameDirty) {
            frameDirty = false;
            var contents = getInventory();
            for (int i = 0; i < contents.size(); i++) inventoryItemStacks.set(i, contents.get(i).copy());
            for (var listener : listeners) listener.sendAllContents(this, contents);
        }
        super.detectAndSendChanges();
    }

    public void press(int slot, long expectedView, boolean control, EntityPlayer player) {
        press(slot, expectedView, control, player, 0);
    }

    public void press(int slot, long expectedView, boolean control, EntityPlayer player, int button) {
        if (button != 0 && button != 1) return;
        if (expectedView != view || !canInteractWith(player) || slot < 0 || slot >= actions.length) return;
        if ((lobbyView || settings != null || "seats".equals(panel)) && !table.controlsAllowed(player)) return;
        if (revision == table.revision() && actions[slot] != null) {
            if (button == 1) {
                if (!"seats".equals(panel) || table.game() != null || !Teams.enabled(table.config)) return;
                CardPlayer seat = table.occupied().stream().filter(value -> value.seat == slot).findFirst().orElse(null);
                if (seat != null) table.nextTeam(player, seat, -1);
            } else {
                shout = control;
                actions[slot].run();
            }
        }
        refresh();
        detectAndSendChanges();
    }


    public void hoverColor(boolean active, int hovered, long expectedView, EntityPlayer player) {
        if (expectedView != view || !canInteractWith(player) || revision != table.revision()) return;
        if (!active) {
            table.clearColorChoice(player.getUniqueID());
            return;
        }
        CardGame game = table.game();
        if (!"choice".equals(panel) || !"color".equals(choiceStep) || selected == null || game == null) return;
        if (hovered < -1 || hovered >= game.colors().size()) return;
        colorHover = hovered;
        syncColorChoice();
    }

    private void syncColorChoice() {
        CardGame game = table.game();
        CardPlayer me = game == null ? null : game.deAmputate(viewer.getUniqueID());
        if (!"choice".equals(panel) || !"color".equals(choiceStep) || selected == null || me == null
                || me.eliminated || game.whyCannotPlay(me, selected, choices.useFlex) != null || !canInteractWith(viewer)) {
            colorHover = -1;
            colorCard = -1;
            table.clearColorChoice(viewer.getUniqueID());
            return;
        }
        table.colorChoice(new ColorChoice(me.uuid, !game.face(selected).type().isDraw(), colorHover,
                game.colors(), me.seat, table.config.getInt(GameRules.MAX_PLAYERS)));
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        table.clearColorChoice(player.getUniqueID());
        super.onContainerClosed(player);
    }

    private void refresh() {
        panel = "seats";
        buildDisplay();
        boolean open = settings != null && editedBot == null;
        if (open != settingsOpen) {
            settingsSession = ThreadLocalRandom.current().nextLong();
            settingsOpen = open;
        }
        syncColorChoice();
        ItemStack header = display.getStackInSlot(49);
        if (header.isEmpty()) header = new ItemStack(Mino.TABLE);
        NBTTagCompound tag = header.hasTagCompound() ? header.getTagCompound() : new NBTTagCompound();
        tag.setString("panel", panel);
        tag.setLong("menuView", view);
        tag.setBoolean("closeGameView", closeGameView());
        tag.setInteger("seatCount", table.config.getInt(GameRules.MAX_PLAYERS));
        if ("seats".equals(panel) || settings != null) {
            tag.setTag("tableConfig", table.config.toTag());
            tag.setLong("settingsView", view);
            tag.setLong("settingsSession", settingsSession);
            tag.setInteger("occupied", table.occupied().size());
            tag.setString("host", table.hostName());
            tag.setInteger("deck", table.config.effectiveDeckSize());
            tag.setBoolean("teams", Teams.enabled(table.config));
            tag.setBoolean("activeGame", table.game() != null);
            tag.setBoolean("manager", table.canManage(viewer) && table.game() == null);
            tag.setTag("summary", RoundSummaryData.write(table.summary()));
            tag.setString("scores", table.scoreSummary());
            tag.setInteger("scoreTarget", table.config.getInt(GameRules.SCORE_TARGET));
            ITextComponent problem = !tag.getBoolean("activeGame") && Teams.enabled(table.config)
                    ? Teams.problem(table.occupied(), Teams.count(table.config)) : null;
            tag.setString("teamProblem", problem == null ? "" : problem.getFormattedText());
            if (Teams.enabled(table.config))
                tag.setString("teamSummary", PlatformText.encode(Teams.summary(table.occupied(), Teams.count(table.config))));
        }
        header.setTagCompound(tag);
        if ("bot".equals(panel)) {
            NBTTagCompound bot = table.botConfig(editedBot);
            if (bot != null) {
                bot.setLong("view", botSession);
                tag.setTag("botConfig", bot);
            }
        }
        if (table.game() != null) {
            NBTTagCompound snapshot = table.snapshot(viewer.getUniqueID());
            snapshot.setBoolean("revealedAvailable", table.game().players.stream()
                    .anyMatch(other -> !other.uuid.equals(viewer.getUniqueID())
                            && table.game().showsHand(table.game().deAmputate(viewer.getUniqueID()), other))
                    || MinoConfig.gameplay.allowPeeking && table.config.getBool(GameRules.PEEK_HANDS));
            snapshot.setLong("view", view);
            NBTTagList cardList = new NBTTagList();
            for (Card card : displayedCards) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setInteger("uid", card.uid);
                entry.setTag("face", table.game().face(card).toTag());
                entry.setBoolean("enabled", cardActions.containsKey(card.uid));
                cardList.appendTag(entry);
            }
            snapshot.setTag("cards", cardList);
            PendingDecision pending = table.game().decisionFor(viewer.getUniqueID());
            snapshot.setString("selectionKey", (pending == null ? selected == null ? "" : Integer.toString(selected.uid)
                    : pending.id + ":" + pending.data.hasKey("offered")) + ":" + choiceStep);
            snapshot.setBoolean("selecting", pickedCards != null);
            snapshot.setInteger("pickLimit", pickLimit);
            snapshot.setInteger("targetLimit", targetLimit);
            snapshot.setInteger("choiceCard", selected == null ? -1 : selected.uid);
            snapshot.setInteger("focusedCard", focusedCard);
            snapshot.setLong("focusSequence", focusSequence);
            snapshot.setString("choiceStep", choiceStep);
            if ("custom".equals(choiceStep) && pending != null) {
                NBTTagList options = new NBTTagList();
                for (Option option : DecisionTypes.get(pending.typeId).handler().options(table.game(), pending)) {
                    NBTTagCompound entry = new NBTTagCompound();
                    entry.setInteger("value", option.value());
                    entry.setString("label", option.labelKey());
                    options.appendTag(entry);
                }
                snapshot.setTag("decisionOptions", options);
            }
            snapshot.setIntArray("picked", pickedCards == null ? new int[0] : pickedCards.stream().mapToInt(Integer::intValue).toArray());
            snapshot.setBoolean("colorRing", "color".equals(choiceStep) && selected != null && !table.game().face(selected).type().isDraw());
            snapshot.setBoolean("choiceShout", selected != null && choices.shout);
            snapshot.setBoolean("choiceFlex", selected != null && choices.useFlex);
            tag.setTag("gameView", snapshot);
        }
        display.setInventorySlotContents(49, header);
        frameDirty = true;
    }

    private void promptDecision(CardGame game) {
        if (game == null || editedBot != null || lobbyView && settings == null || HandItem.heldTable(viewer) != table)
            return;
        CardPlayer me = game.deAmputate(viewer.getUniqueID());
        PendingDecision decision = me == null || me.eliminated ? null : game.decisionFor(me.uuid);
        if (decision == null) {
            promptedDecision = null;
            return;
        }
        if (decision.id.equals(promptedDecision)) return;
        promptedDecision = decision.id;
        returnToWorld = true;
        lobbyView = false;
        overview = false;
        settings = null;
        revealed = false;
        cancelChoice();
    }

    private boolean closeGameView() {
        if (!gameScreen) return false;
        CardGame game = table.game();
        if (game == null || game.id != screenGame) return true;
        CardPlayer me = game.deAmputate(viewer.getUniqueID());
        if (me == null || me.eliminated) return true;
        return returnToWorld && selected == null && game.decisionFor(me.uuid) == null;
    }

    private void changeGame(CardGame game) {
        if (viewGame == game) return;
        viewGame = game;
        settingsOpen = false;
        cancelChoice();
        choices = null;
        forceColor = false;
        deferredChoice = false;
        shout = false;
        flexModifier = false;
        if (overview) settings = null;
        overview = false;
        revealed = false;
        inspectionContext = "";
        batch.clear();
        batchDecision = null;
        recipientIndex = 0;
        focusedCard = -1;
        colorHover = -1;
        colorCard = -1;
    }

    private void buildDisplay() {
        revision = table.revision();
        view++;
        displayedCards = List.of();
        cardActions.clear();
        pickedCards = null;
        pickLimit = 0;
        targetLimit = 0;
        targetOptions = List.of();
        choiceStep = "";
        Arrays.fill(actions, null);
        display.clear();
        CardGame game = table.game();
        changeGame(game);
        promptDecision(game);
        if (overview && !inspectionContext.equals(inspectionContext(game))) {
            overview = false;
            settings = null;
        }
        if (editedBot != null) {
            panel = "bot";
            return;
        }
        if (settings != null) {
            panel = settings;
            show(46, Items.ARROW, text("gui.back"), () -> settings = null);
            return;
        }
        if (game == null || lobbyView) {
            showLobby();
            return;
        }
        settings = null;
        panel = "overview";
        CardPlayer me = game.deAmputate(viewer.getUniqueID());
        if (me == null || me.eliminated) {
            showLobby();
            return;
        }
        if (!gameScreen) {
            gameScreen = true;
            screenGame = game.id;
        }
        show(49, CardModels.face(game.topFace()), game.topFace().getDisplayName(), null);
        show(47, Items.GOLD_NUGGET, text("gui.minopp.hand.shout"), () -> {
            if (selected != null) choices.shout = true;
            boolean ownTurn = game.currentPlayer().equals(me) && !game.awaitingCutIn && !game.isTurnTransitioning();
            if (!me.hasShoutedMino && (me.hand.size() == 1 || me.hand.size() == 2 && ownTurn))
                table.handle(game.shoutMino(me), viewer);
        });
        if (selected != null && selectionRevision != revision) {
            int uid = selected.uid;
            Card current = me.hand.stream().filter(card -> card.uid == uid).findFirst().orElse(null);
            if (current == null || selectionDark != game.darkSide || game.whyCannotPlay(me, current, choices.useFlex) != null)
                cancelChoice();
            else selected = current;
            selectionRevision = revision;
        }
        PendingDecision decision = game.decisionFor(me.uuid);
        if (batchDecision != decision) {
            batch.clear();
            batchDecision = decision;
            recipientIndex = game.activePlayers().indexOf(me);
        }
        if (overview) {
            panel = "overview";
            showOverview(game, me);
            return;
        }
        if (revealed) {
            panel = "revealed";
            showRevealed(game, me);
            return;
        }
        if (decision != null) {
            panel = "choice";
            choiceStep = "decision";
            decisions(game, me, decision);
            show(50, Items.CLOCK, text("gui.minopp.hand.overview"), () -> openOverview(game));
            return;
        }
        if (selected != null) {
            panel = "choice";
            choose(game, me);
            return;
        }
        panel = "hand";
        List<Card> hand = new ArrayList<>(me.hand);
        hand.sort((a, b) -> a.compareTo(b, game.darkSide));
        offerCards(hand, card -> chooseHand(game, me, card));
        show(46, Mino.HAND, text("gui.minopp.hand.draw"), () -> table.handlePlayerAction(game.playNoCard(me), viewer));
        show(47, Items.GOLD_NUGGET, text("gui.minopp.hand.shout"), () -> table.handle(game.shoutMino(me), viewer));
        show(50, Items.CLOCK, text("gui.minopp.hand.overview"), () -> openOverview(game));
        if (game.players.stream().anyMatch(other -> !other.equals(me) && game.showsHand(me, other))
                || MinoConfig.gameplay.allowPeeking && table.config.getBool(GameRules.PEEK_HANDS))
            show(52, Items.ENDER_EYE, text("gui.minopp.reveal.open"), () -> revealed = true);
        if (table.config.getBool(GameRules.COINS) && (!me.coinUsed || game.isDebugger(me))) {
            show(48, Items.GOLD_NUGGET, text("gui.minopp.coin.tip_flip"), () -> table.handle(game.useCoin(me, true), viewer));
            show(53, Items.GOLD_INGOT, text("gui.minopp.coin.tip_use"), () -> table.handle(game.useCoin(me, false), viewer));
        }
    }

    private void showLobby() {
        List<CardPlayer> seated = table.occupied();

        boolean idle = table.game() == null;
        boolean teams = Teams.enabled(table.config);
        boolean member = seated.stream().anyMatch(p -> p.uuid.equals(viewer.getUniqueID()));
        boolean free = seated.size() < table.config.getInt(GameRules.MAX_PLAYERS);
        for (CardPlayer p : seated) {
            boolean editable = idle && teams;
            show(p.seat, Items.SKULL, Chat.literal(p.name), editable ? () -> table.nextTeam(viewer, p) : null);
            NBTTagCompound seatTag = display.getStackInSlot(p.seat).getTagCompound();
            seatTag.setUniqueId("player", p.uuid);
            seatTag.setInteger("team", p.team);
            if (!idle) {
                CardPlayer active = table.game().deAmputate(p.uuid);
                seatTag.setInteger("team", active == null ? -1 : active.team);
                seatTag.setBoolean("activeGame", active != null);
                seatTag.setBoolean("current", table.game().currentPlayer().uuid.equals(p.uuid));
                seatTag.setString("cards", active == null ? "" : active.eliminated ? "x"
                        : table.game().hiddenCounts.contains(active.uuid) && !active.uuid.equals(viewer.getUniqueID()) ? "?"
                        : Integer.toString(active.hand.size()));
            }
        }
        lobby(LobbyAction.SETTINGS, true, () -> settings = "packs");
        lobby(LobbyAction.STYLE, true, () -> settings = "style");
        lobby(LobbyAction.DESIGNS, true, () -> settings = "designs");
        lobby(LobbyAction.ADD, idle && (free || !seated.isEmpty()), () -> table.addBot(viewer));
        if (idle && (free || !seated.isEmpty()))
            show(LobbyAction.REMOVE_BOT_SLOT, Items.PAPER, text(LobbyAction.ADD.label), () -> table.removeBots(viewer, 1));
        lobby(LobbyAction.FILL, idle && free, () -> table.addBots(viewer, table.config.getInt(GameRules.MAX_PLAYERS)));
        lobby(LobbyAction.CLEAR, idle, () -> table.clearBots(viewer));
        lobby(LobbyAction.LEAVE, idle && member, () -> table.leave(viewer));
        lobby(LobbyAction.RESET, idle && member, () -> {
            table.resetSeats(viewer);
            viewer.closeScreen();
        });
        lobby(LobbyAction.STOP, !idle, () -> {
            table.stop(viewer);
            viewer.closeScreen();
        });
        if (teams) lobby(LobbyAction.TEAMS, idle && member, () -> table.autoTeams(viewer));
        lobby(LobbyAction.START, idle && seated.size() >= 2 && (!teams || Teams.problem(seated, Teams.count(table.config)) == null), () -> {
            table.start(viewer);
            viewer.closeScreen();
        });
    }

    private void lobby(LobbyAction action, boolean enabled, Runnable operation) {
        show(action.slot, Items.PAPER, text(action.label), enabled ? operation : null);
    }

    private void showOverview(CardGame game, CardPlayer me) {
        List<Card> hand = new ArrayList<>(me.hand);
        hand.sort((a, b) -> a.compareTo(b, game.darkSide));
        offerCards(hand, selected == null && game.decisionFor(me.uuid) == null ? card -> {
            focusedCard = card.uid;
            focusSequence++;
            overview = false;
        } : null);
        show(46, Items.ARROW, text("gui.minopp.hand.back"), () -> {
            overview = false;
        });
        show(51, Items.BOOK, text("gui.minopp.hand.encyclopedia"), () -> settings = "gallery");
    }

    private String inspectionContext(CardGame game) {
        if (game == null) return "";
        CardPlayer me = game.deAmputate(viewer.getUniqueID());
        if (me == null || me.eliminated) return "";
        PendingDecision pending = game.decisionFor(me.uuid);
        if (pending != null) return game.id + ":decision:" + pending.id + ":" + pending.isAnswered()
                + ":" + pending.data.hasKey("offered");
        if (selected == null) return game.id + ":hand";
        Card card = me.hand.stream().filter(current -> current.uid == selected.uid).findFirst().orElse(null);
        if (card == null || selectionDark != game.darkSide || game.whyCannotPlay(me, card, choices.useFlex) != null)
            return "";
        return game.id + ":card:" + card.uid;
    }

    private void openOverview(CardGame game) {
        inspectionContext = inspectionContext(game);
        overview = true;
    }

    private void showRevealed(CardGame game, CardPlayer me) {
        show(46, Items.ARROW, text("gui.back"), () -> {
            revealed = false;
        });
    }

    private void chooseHand(CardGame game, CardPlayer me, Card card) {
        chooseHand(game, me, card, false, false);
    }

    private void chooseHand(CardGame game, CardPlayer me, Card card, boolean forceColor, boolean deferredChoice) {
        this.forceColor = forceColor;
        this.deferredChoice = deferredChoice;
        choices = new PlayChoices();
        choices.color = null;
        choices.shout = shout && me.hand.size() == 2;
        PlayChoicePlan choice = PlayChoicePlan.capture(game, me, card, flexModifier);
        choices.useFlex = choice.useFlex();
        if (game.whyCannotPlay(me, card, choices.useFlex) != null) {
            cancelChoice();
            table.handlePlayerAction(game.playCard(me, card.uid, choices), viewer);
            return;
        }
        selected = card;
        choicePlan = choice;
        selectionRevision = revision;
        selectionDark = game.darkSide;
        if (!deferredChoice && !forceColor && !choice.needsInput())
            play(game, me);
    }

    private void offerCards(List<Card> cards, Consumer<Card> action) {
        displayedCards = List.copyOf(cards);
        if (action != null) for (Card card : cards) cardActions.put(card.uid, () -> action.accept(card));
    }

    public void select(int[] ids, long expectedView, boolean control, boolean flexHeld, EntityPlayer player) {
        if (expectedView != view || !canInteractWith(player) || revision != table.revision()) return;
        shout = control;
        flexModifier = flexHeld;
        if ("custom".equals(choiceStep)) {
            CardGame game = table.game();
            CardPlayer me = game.deAmputate(viewer.getUniqueID());
            PendingDecision pending = game.decisionFor(me.uuid);
            if (ids.length != 1 || pending == null || DecisionTypes.get(pending.typeId).handler().options(game, pending)
                    .stream().noneMatch(option -> option.value() == ids[0])) return;
            table.handle(game.answerDecision(me, pending.id, ids[0], null), viewer);
            refresh();
            detectAndSendChanges();
            return;
        }
        if ("targets".equals(choiceStep) && targetLimit == 0 && selected != null) {
            if (ids.length != 0) return;
            CardGame game = table.game();
            play(game, game.deAmputate(viewer.getUniqueID()));
        } else if (targetLimit > 0) {
            if (ids.length != targetLimit) return;
            Set<Integer> unique = new HashSet<>();
            List<UUID> targets = new ArrayList<>();
            for (int id : ids) {
                CardPlayer target = targetOptions.stream().filter(option -> option.seat == id).findFirst().orElse(null);
                if (target == null || !unique.add(id)) return;
                targets.add(target.uuid);
            }
            CardGame game = table.game();
            CardPlayer me = game.deAmputate(viewer.getUniqueID());
            PendingDecision pending = game.decisionFor(me.uuid);
            if (pending != null && pending.type == PendingDecision.Type.POINT_TAKEN)
                table.handle(game.answerDecision(me, pending.id, 0, targets.get(0)), viewer);
            else {
                if (selected == null) return;
                choices.targets.clear();
                choices.targets.addAll(targets);
                advanceChoice(game, me, choicePlan, targetOptions.size());
            }
        } else if (pickedCards == null) {
            if (ids.length != 1) return;
            Runnable action = cardActions.get(ids[0]);
            if (action == null) return;
            action.run();
        } else {
            if (ids.length != pickLimit) return;
            Set<Integer> available = new HashSet<>();
            for (Card card : displayedCards) available.add(card.uid);
            Set<Integer> unique = new HashSet<>();
            for (int id : ids) if (!available.contains(id) || !unique.add(id)) return;
            pickedCards.clear();
            for (int id : ids) pickedCards.add(id);
            refresh();
            if (actions[52] != null) actions[52].run();
        }
        refresh();
        detectAndSendChanges();
    }

    private void cancelChoice() {
        selected = null;
        choicePlan = null;
    }

    private void play(CardGame game, CardPlayer me) {
        Card card = selected;
        cancelChoice();
        choices.shout |= shout && me.hand.size() == 2;
        table.handlePlayerAction(game.playCard(me, card.uid, choices), viewer);
    }

    private void choose(CardGame game, CardPlayer me) {
        PlayChoicePlan choice = choicePlan;
        List<CardPlayer> targets = game.activePlayers();
        targets.remove(me);
        if (game.debug) show(46, Item.getItemFromBlock(Blocks.BARRIER), text("gui.cancel"), this::cancelChoice);
        show(50, Items.CLOCK, text("gui.minopp.hand.overview"), () -> openOverview(game));
        if ((forceColor || choice.needsColor()) && choices.color == null) {
            choiceStep = "color";
            if (colorCard != selected.uid) colorHover = -1;
            colorCard = selected.uid;
            for (CardColor color : game.colors())
                show(color.ordinal(), icon(color), text(color.langKey()), () -> {
                    choices.color = color;
                    advanceChoice(game, me, choice, targets.size());
                });
        } else if (choice.needsNumber() && choices.number == -1) {
            choiceStep = "number";
            for (int n = 1; n <= 9; n++) {
                int value = n;
                show(n - 1, Items.PAPER, Chat.literal(Integer.toString(n)), () -> {
                    choices.number = value;
                    advanceChoice(game, me, choice, targets.size());
                });
            }
        } else if (choices.targets.size() < Math.min(choice.targetCount(), targets.size())) {
            choiceStep = "targets";
            targetLimit = Math.min(choice.targetCount(), targets.size());
            targetOptions = List.copyOf(targets);
            int slot = 0;
            for (CardPlayer other : targets) showPlayer(slot++, other, Chat.literal(other.name), null);
        } else if (deferredChoice && choice.pickCount() == 0) {
            choiceStep = "targets";
            targetOptions = List.copyOf(targets);
            int slot = 0;
            for (CardPlayer other : targets) showPlayer(slot++, other, Chat.literal(other.name), null);
        } else {
            choiceStep = "cards";
            int count = choice.pickCount();
            if (count > 0) {
                List<Card> cards = new ArrayList<>(me.hand);
                cards.remove(selected);
                cards.sort((a, b) -> a.compareTo(b, game.darkSide));
                selectCards(game, cards, choices.picks, count);
            }
            if (choices.picks.size() == count)
                show(52, Items.EMERALD, text("gui.minopp.choice.confirm"), () -> play(game, me));
        }
    }

    private void advanceChoice(CardGame game, CardPlayer me, PlayChoicePlan choice, int targetCount) {
        if ((!forceColor && !choice.needsColor() || choices.color != null)
                && (!choice.needsNumber() || choices.number >= 1)
                && choices.targets.size() >= Math.min(choice.targetCount(), targetCount)
                && choice.pickCount() == 0) play(game, me);
    }

    private void selectCards(CardGame game, List<Card> cards, List<Integer> picked, int required) {
        offerCards(cards, null);
        pickedCards = picked;
        pickLimit = required;
    }

    private void decisions(CardGame game, CardPlayer me, PendingDecision decision) {
        switch (decision.type) {
            case CHALLENGE -> {
                show(0, dye(EnumDyeColor.RED), text("gui.minopp.decision.do_challenge"), () -> table.handle(game.answerDecision(me, decision.id, 1, null), viewer));
                show(1, dye(EnumDyeColor.LIME), text("gui.minopp.decision.accept"), () -> table.handle(game.answerDecision(me, decision.id, 0, null), viewer));
            }
            case ROULETTE_COLOR -> {
                for (CardColor color : game.colors())
                    show(color.ordinal(), icon(color), text(color.langKey()),
                            () -> table.handle(game.answerDecision(me, decision.id, color.ordinal(), null), viewer));
            }
            case POINT_TAKEN -> {
                targetLimit = 1;
                targetOptions = game.activePlayers();
                targetOptions.remove(me);
                int slot = 0;
                for (CardPlayer other : targetOptions) showPlayer(slot++, other, Chat.literal(other.name), null);
            }
            case CUSTOM -> {
                if (CardDecisions.DISCARD.equals(decision.typeId)) {
                    List<Card> cards = CardDecisions.cards(game, decision);
                    int need = Math.min(cards.size(), CardDecisions.count(decision) - decision.data.getIntArray("picked").length);
                    selectCards(game, cards, batch, need);
                    if (batch.size() == need) show(52, Items.EMERALD, text("gui.minopp.choice.confirm"), () ->
                            table.handle(game.answerDecision(me, decision.id, batch.stream().mapToInt(Integer::intValue).toArray(), null), viewer));
                    return;
                }
                boolean recycle = CardDecisions.RECYCLE.equals(decision.typeId);
                if (recycle || CardDecisions.SWAP.equals(decision.typeId)) {
                    List<Card> cards = CardDecisions.cards(game, decision);
                    List<CardPlayer> recipients = game.activePlayers();
                    recipientIndex = Math.min(recipientIndex, recipients.size() - 1);
                    CardPlayer recipient = recipients.get(recipientIndex);
                    if (recycle) show(51, Items.SKULL, Chat.translatable("gui.minopp.choice.recipient", recipient.name),
                            () -> recipientIndex = (recipientIndex + 1) % recipients.size());
                    selectCards(game, cards, batch, 1);
                    if (batch.size() == 1) show(52, Items.EMERALD, text("gui.minopp.choice.confirm"),
                            () -> table.handle(game.answerDecision(me, decision.id, batch.get(0), recycle ? recipient.uuid : null), viewer));
                    return;
                }
                choiceStep = "custom";
            }
        }
    }

    private void show(int slot, Item item, ITextComponent name, Runnable action) {
        show(slot, new ItemStack(item), name, action);
    }

    private void showPlayer(int slot, CardPlayer player, ITextComponent name, Runnable action) {
        show(slot, Items.SKULL, name, action);
        NBTTagCompound data = new NBTTagCompound();
        data.setString("uuid", player.uuid.toString());
        data.setInteger("seat", player.seat);
        data.setString("name", player.name);
        data.setInteger("cards", table.game().hiddenCounts.contains(player.uuid) && !player.uuid.equals(viewer.getUniqueID())
                ? -1 : player.hand.size());
        StackData.put(display.getStackInSlot(slot), "player", data);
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

    public void applySettings(EntityPlayer player, long session, NBTTagCompound config) {
        applySettings(player, session, SettingsEdit.APPLY, config);
    }

    public void applySettings(EntityPlayer player, long session, SettingsEdit edit, NBTTagCompound replacement) {
        if (!settingsOpen || settings == null || session != settingsSession || !canInteractWith(player)
                || !table.controlsAllowed(player)) return;
        if (edit.kind() == SettingsEdit.Kind.APPLY && replacement == null) return;
        table.updateSettings(player, () -> {
            TableConfig applied = null;
            if (edit.kind() == SettingsEdit.Kind.APPLY) {
                applied = new TableConfig();
                applied.fromTag(replacement);
            }
            edit.apply(table.config, applied);
        });
        detectAndSendChanges();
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
