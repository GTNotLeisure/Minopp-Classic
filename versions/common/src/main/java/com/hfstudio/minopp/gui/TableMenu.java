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

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.block.TableLobby.Seat;
import com.hfstudio.minopp.config.GameplayConfig;
import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.data.GameList;
import com.hfstudio.minopp.data.StackData;
import com.hfstudio.minopp.item.HandBinding;
import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.CardDecisions;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.DecisionTypes;
import com.hfstudio.minopp.game.DecisionTypes.Option;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.PendingDecision;
import com.hfstudio.minopp.game.PlayContext.PlayChoices;
import com.hfstudio.minopp.game.Teams;
import com.hfstudio.minopp.platform.RoundSummaryData;
import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.gui.ui.LobbyAction;

import net.minecraft.nbt.LongTag;
import net.minecraft.core.BlockPos;
import com.hfstudio.minopp.game.TableConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;

public abstract class TableMenu extends ChestMenu {

    private final TableEntity table;
    private final Player viewer;
    private final SimpleContainer display;
    private final Runnable[] actions = new Runnable[54];
    private long revision = -1;
    private long view = ThreadLocalRandom.current().nextLong();
    private boolean frameDirty;
    private String panel;
    private String settings;
    private long settingsSession;
    private boolean settingsOpen;
    private boolean lobbyView;
    private UUID editedBot;
    private long botSession;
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

    public TableMenu beginPlay(int uid, boolean shout, boolean flex) {
        return begin(uid, shout, flex, false, false);
    }

    public TableMenu beginChoice(int uid, boolean forceColor) {
        return begin(uid, false, false, forceColor, true);
    }

    private TableMenu begin(int uid, boolean shout, boolean flex, boolean forceColor, boolean deferredChoice) {
        CardGame game = table.game();
        if (game == null) return this;
        CardPlayer me = game.deAmputate(viewer.getUUID());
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

    public void closeSettings(Player player, long session) {
        if (!settingsOpen || settings == null || session != settingsSession || !stillValid(player)) return;
        settings = null;
        refresh();
        broadcastChanges();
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

    public void configureBot(Player player, long expectedView, CompoundTag config, boolean remove) {
        if (editedBot == null || !stillValid(player) || expectedView != botSession) return;
        table.configureBot(player, editedBot, new GameData(config), remove);
        player.closeContainer();
    }

    public void debug(String action, long expectedView, ServerPlayer player) {
        if (expectedView != view || !stillValid(player) || revision != table.revision()) return;
        table.debug(player, action);
        refresh();
        broadcastChanges();
    }

    public void answer(DecisionReply reply, long expectedView, ServerPlayer player) {
        if (expectedView != view || !stillValid(player) || revision != table.revision() || !"choice".equals(panel))
            return;
        CardGame game = table.game();
        if (game == null) return;
        CardPlayer me = game.deAmputate(player.getUUID());
        if (me == null || me.eliminated) return;
        PendingDecision decision = game.decisionFor(me.uuid);
        if (decision == null || !decision.id.equals(reply.decision())) return;
        table.handle(game.answerDecision(me, reply.decision(), reply.answers(), reply.target()), player);
        refresh();
        broadcastChanges();
    }

    public void doubt(UUID target, long expectedView, ServerPlayer player) {
        if (expectedView != view || !stillValid(player) || revision != table.revision()) return;
        CardGame game = table.game();
        if (game == null) return;
        CardPlayer me = game.deAmputate(player.getUUID());
        if (me == null || me.eliminated) return;
        table.handle(game.doubtMino(me, target), player);
        refresh();
        broadcastChanges();
    }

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
        if (frameDirty) {
            frameDirty = false;
            super.broadcastFullState();
        } else super.broadcastChanges();
    }

    public void press(int slot, long expectedView, boolean control, Player player) {
        press(slot, expectedView, control, player, 0);
    }

    public void press(int slot, long expectedView, boolean control, Player player, int button) {
        if (button != 0 && button != 1) return;
        if (expectedView != view || !stillValid(player) || slot < 0 || slot >= actions.length) return;
        if ((lobbyView || settings != null || "seats".equals(panel)) && !table.controlsAllowed(player)) return;
        if (revision == table.revision() && actions[slot] != null) {
            if (button == 1) {
                if (!"seats".equals(panel) || table.game() != null || !Teams.enabled(table.config)) return;
                Seat seat = table.lobby().occupied().stream().filter(value -> value.index() == slot).findFirst().orElse(null);
                if (seat != null) table.nextTeam(player, seat, -1);
            } else {
                shout = control;
                actions[slot].run();
            }
        }
        refresh();
        broadcastChanges();
    }


    public void hoverColor(boolean active, int hovered, long expectedView, Player player) {
        if (expectedView != view || !stillValid(player) || revision != table.revision()) return;
        if (!active) {
            table.clearColorChoice(player.getUUID());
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
        CardPlayer me = game == null ? null : game.deAmputate(viewer.getUUID());
        if (!"choice".equals(panel) || !"color".equals(choiceStep) || selected == null || me == null
                || me.eliminated || game.whyCannotPlay(me, selected, choices.useFlex) != null || !stillValid(viewer)) {
            colorHover = -1;
            colorCard = -1;
            table.clearColorChoice(viewer.getUUID());
            return;
        }
        table.colorChoice(new ColorChoice(me.uuid, !game.face(selected).type().isDraw(), colorHover,
                game.colors(), me.seat, table.config.getInt(GameRules.MAX_PLAYERS)));
    }

    @Override
    public void removed(Player player) {
        table.clearColorChoice(player.getUUID());
        super.removed(player);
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
        ItemStack header = display.getItem(49);
        if (header.isEmpty()) header = Mino.TABLE_ITEM.get().getDefaultInstance();
        StackData.put(header, "panel", StringTag.valueOf(panel));
        StackData.put(header, "menuView", LongTag.valueOf(view));
        StackData.put(header, "closeGameView", IntTag.valueOf(closeGameView() ? 1 : 0));
        StackData.put(header, "seatCount", IntTag.valueOf(table.config.getInt(GameRules.MAX_PLAYERS)));
        if ("settings".equals(panel) || "seats".equals(panel)) {
            GameData snapshot = new GameData();
            snapshot.putLong("pos", table.getBlockPos().asLong());
            snapshot.putLong("settingsView", table.revision());
            snapshot.putLong("settingsSession", settingsSession);
            snapshot.putBoolean("manager", table.isHost(viewer) && table.game() == null && !table.isDemo());
            snapshot.putInt("occupied", table.lobby().occupied().size());
            snapshot.putInt("seatCount", table.config.getInt(GameRules.MAX_PLAYERS));
            snapshot.putString("initialTab", settings == null ? "PACKS" : settings);
            snapshot.putString("host", table.hostName());
            snapshot.putInt("deck", table.config.effectiveDeckSize());
            snapshot.putBoolean("teams", Teams.enabled(table.config));
            snapshot.putBoolean("activeGame", table.game() != null);
            snapshot.putString("teamSummary", Teams.enabled(table.config) ? PlatformText.encode(Teams.summary(lobbyPlayers(), Teams.count(table.config))) : "");
            Component problem = Teams.enabled(table.config) ? Teams.problem(lobbyPlayers(), Teams.count(table.config)) : null;
            snapshot.putString("teamProblem", problem == null ? "" : problem.getString());
            snapshot.putString("scores", table.scoreSummary());
            snapshot.putInt("scoreTarget", table.config.getInt(GameRules.SCORE_TARGET));
            snapshot.put("summary", RoundSummaryData.write(table.summary()));
            snapshot.put("tableConfig", table.config.toTag());
            StackData.put(header, "settings", snapshot.tag());
        }
        if ("bot".equals(panel)) {
            GameData config = table.botConfig(editedBot);
            if (config != null) {
                config.putLong("view", botSession);
                StackData.put(header, "botConfig", config.tag());
            }
        }
        if (table.game() != null) {
            GameData snapshot = table.snapshot(viewer.getUUID());
            snapshot.putBoolean("revealedAvailable", table.game().players.stream()
                    .anyMatch(other -> !other.uuid.equals(viewer.getUUID())
                            && table.game().showsHand(table.game().deAmputate(viewer.getUUID()), other))
                    || GameplayConfig.FILE.instance().allowPeeking && table.config.getBool(GameRules.PEEK_HANDS));
            snapshot.putLong("view", view);
            GameList cardList = new GameList();
            for (Card card : displayedCards) {
                GameData entry = new GameData();
                entry.putInt("uid", card.uid);
                entry.put("face", table.game().face(card).toTag());
                entry.putBoolean("enabled", cardActions.containsKey(card.uid));
                cardList.add(entry);
            }
            snapshot.put("cards", cardList);
            PendingDecision pending = table.game().decisionFor(viewer.getUUID());
            snapshot.putString("selectionKey", (pending == null ? selected == null ? "" : Integer.toString(selected.uid)
                    : pending.id + ":" + pending.data.contains("offered")) + ":" + choiceStep);
            snapshot.putBoolean("selecting", pickedCards != null);
            snapshot.putInt("pickLimit", pickLimit);
            snapshot.putInt("targetLimit", targetLimit);
            snapshot.putInt("choiceCard", selected == null ? -1 : selected.uid);
            snapshot.putInt("focusedCard", focusedCard);
            snapshot.putLong("focusSequence", focusSequence);
            snapshot.putString("choiceStep", choiceStep);
            if ("custom".equals(choiceStep) && pending != null) {
                GameList options = new GameList();
                for (Option option : DecisionTypes.get(pending.typeId).handler().options(table.game(), pending)) {
                    GameData entry = new GameData();
                    entry.putInt("value", option.value());
                    entry.putString("label", option.labelKey());
                    options.add(entry);
                }
                snapshot.put("decisionOptions", options);
            }
            snapshot.putIntArray("picked", pickedCards == null ? new int[0] : pickedCards.stream().mapToInt(Integer::intValue).toArray());
            snapshot.putBoolean("colorRing", "color".equals(choiceStep) && selected != null && !table.game().face(selected).type().isDraw());
            snapshot.putBoolean("choiceShout", selected != null && choices.shout);
            snapshot.putBoolean("choiceFlex", selected != null && choices.useFlex);
            StackData.put(header, "gameView", snapshot.tag());
        }
        display.setItem(49, header);
        frameDirty = true;
    }

    private void promptDecision(CardGame game) {
        if (game == null || editedBot != null || lobbyView && settings == null
                || !(viewer instanceof ServerPlayer player) || HandBinding.heldTable(player) != table) return;
        CardPlayer me = game.deAmputate(viewer.getUUID());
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
        CardPlayer me = game.deAmputate(viewer.getUUID());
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
        display.clearContent();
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
            panel = "settings";
            show(46, Items.ARROW, text("gui.back"), () -> settings = null);
            return;
        }
        if (game == null || lobbyView) {
            showLobby();
            return;
        }
        settings = null;
        CardPlayer me = game.deAmputate(viewer.getUUID());
        if (me == null || me.eliminated) {
            showLobby();
            return;
        }
        if (!gameScreen) {
            gameScreen = true;
            screenGame = game.id;
        }
        show(49, CardModels.face(game.topFace()), game.topFace().getDisplayName(), null);
        show(47, Items.BELL, text("gui.minopp.hand.shout"), () -> {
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
        show(46, Mino.HAND.get(), text("gui.minopp.hand.draw"), () -> table.handlePlayerAction(game.playNoCard(me), viewer));
        show(47, Items.BELL, text("gui.minopp.hand.shout"), () -> table.handle(game.shoutMino(me), viewer));
        show(50, Items.CLOCK, text("gui.minopp.hand.overview"), () -> openOverview(game));
        if (game.players.stream().anyMatch(other -> !other.equals(me) && game.showsHand(me, other))
                || GameplayConfig.FILE.instance().allowPeeking && table.config.getBool(GameRules.PEEK_HANDS))
            show(52, Items.ENDER_EYE, text("gui.minopp.reveal.open"), () -> revealed = true);
        if (table.config.getBool(GameRules.COINS) && (!me.coinUsed || game.isDebugger(me))) {
            show(48, Items.GOLD_NUGGET, text("gui.minopp.coin.tip_flip"), () -> table.handle(game.useCoin(me, true), viewer));
            show(53, Items.GOLD_INGOT, text("gui.minopp.coin.tip_use"), () -> table.handle(game.useCoin(me, false), viewer));
        }
    }

    private List<CardPlayer> lobbyPlayers() {
        List<CardPlayer> players = new ArrayList<>();
        for (Seat seat : table.lobby().occupied()) {
            CardPlayer player = new CardPlayer(seat.player(), seat.name());
            player.seat = seat.index();
            player.team = seat.team();
            player.bot = seat.bot();
            players.add(player);
        }
        return players;
    }

    private void showLobby() {
        List<Seat> seated = table.lobby().occupied();

        boolean idle = table.game() == null;
        boolean teams = Teams.enabled(table.config);
        boolean member = seated.stream().anyMatch(p -> p.player().equals(viewer.getUUID()));
        boolean free = seated.size() < table.config.getInt(GameRules.MAX_PLAYERS);
        for (Seat seat : seated) {
            boolean editable = idle && teams;
            show(seat.index(), Items.PLAYER_HEAD, Component.literal(seat.name()), editable ? () -> table.nextTeam(viewer, seat) : null);
            GameData data = new GameData();
            data.putString("player", seat.player().toString());
            data.putInt("team", seat.team());
            if (!idle) {
                CardPlayer active = table.game().deAmputate(seat.player());
                data.putInt("team", active == null ? -1 : active.team);
                data.putBoolean("activeGame", active != null);
                data.putBoolean("current", table.game().currentPlayer().uuid.equals(seat.player()));
                data.putString("cards", active == null ? "" : active.eliminated ? "x"
                        : table.game().hiddenCounts.contains(active.uuid) && !active.uuid.equals(viewer.getUUID()) ? "?"
                        : Integer.toString(active.hand.size()));
            }
            StackData.put(display.getItem(seat.index()), "seat", data.tag());
        }
        lobby(LobbyAction.SETTINGS, true, () -> settings = "PACKS");
        lobby(LobbyAction.STYLE, true, () -> settings = "STYLE");
        lobby(LobbyAction.DESIGNS, true, () -> settings = "DESIGNS");
        lobby(LobbyAction.ADD, idle && (free || !seated.isEmpty()), () -> table.addBot(viewer));
        if (idle && (free || !seated.isEmpty()))
            show(LobbyAction.REMOVE_BOT_SLOT, Items.PAPER, text(LobbyAction.ADD.label), () -> table.clearBots(viewer, 1));
        lobby(LobbyAction.FILL, idle && free, () -> table.fillBots(viewer));
        lobby(LobbyAction.CLEAR, idle, () -> table.clearBots(viewer, Integer.MAX_VALUE));
        lobby(LobbyAction.LEAVE, idle && member, () -> table.leave(viewer));
        lobby(LobbyAction.RESET, idle && member, () -> {
            table.resetSeats(viewer);
            viewer.closeContainer();
        });
        lobby(LobbyAction.STOP, !idle, () -> {
            table.stop(viewer);
            viewer.closeContainer();
        });
        if (teams) lobby(LobbyAction.TEAMS, idle && member, () -> table.autoTeams(viewer));
        lobby(LobbyAction.START, idle && seated.size() >= 2 && (!teams || Teams.problem(lobbyPlayers(), Teams.count(table.config)) == null), () -> {
            table.start(viewer);
            viewer.closeContainer();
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
        show(51, Items.BOOK, text("gui.minopp.hand.encyclopedia"), () -> settings = "GALLERY");
    }

    private String inspectionContext(CardGame game) {
        if (game == null) return "";
        CardPlayer me = game.deAmputate(viewer.getUUID());
        if (me == null || me.eliminated) return "";
        PendingDecision pending = game.decisionFor(me.uuid);
        if (pending != null) return game.id + ":decision:" + pending.id + ":" + pending.isAnswered()
                + ":" + pending.data.contains("offered");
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

    public void select(int[] ids, long expectedView, boolean control, boolean flexHeld, Player player) {
        if (expectedView != view || !stillValid(player) || revision != table.revision()) return;
        shout = control;
        flexModifier = flexHeld;
        if ("custom".equals(choiceStep)) {
            CardGame game = table.game();
            CardPlayer me = game.deAmputate(viewer.getUUID());
            PendingDecision pending = game.decisionFor(me.uuid);
            if (ids.length != 1 || pending == null || DecisionTypes.get(pending.typeId).handler().options(game, pending)
                    .stream().noneMatch(option -> option.value() == ids[0])) return;
            table.handle(game.answerDecision(me, pending.id, ids[0], null), viewer);
            refresh();
            broadcastChanges();
            return;
        }
        if ("targets".equals(choiceStep) && targetLimit == 0 && selected != null) {
            if (ids.length != 0) return;
            CardGame game = table.game();
            play(game, game.deAmputate(viewer.getUUID()));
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
            CardPlayer me = game.deAmputate(viewer.getUUID());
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
        broadcastChanges();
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
        if (game.debug) show(46, Items.BARRIER, text("gui.cancel"), this::cancelChoice);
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
                show(n - 1, Items.PAPER, Component.literal(Integer.toString(n)), () -> {
                    choices.number = value;
                    advanceChoice(game, me, choice, targets.size());
                });
            }
        } else if (choices.targets.size() < Math.min(choice.targetCount(), targets.size())) {
            choiceStep = "targets";
            targetLimit = Math.min(choice.targetCount(), targets.size());
            targetOptions = List.copyOf(targets);
            int slot = 0;
            for (CardPlayer other : targets) showPlayer(slot++, other, Component.literal(other.name), null);
        } else if (deferredChoice && choice.pickCount() == 0) {
            choiceStep = "targets";
            targetOptions = List.copyOf(targets);
            int slot = 0;
            for (CardPlayer other : targets) showPlayer(slot++, other, Component.literal(other.name), null);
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
                show(0, PlatformCardModel.dye(DyeColor.RED), text("gui.minopp.decision.do_challenge"), () -> table.handle(game.answerDecision(me, decision.id, 1, null), viewer));
                show(1, PlatformCardModel.dye(DyeColor.LIME), text("gui.minopp.decision.accept"), () -> table.handle(game.answerDecision(me, decision.id, 0, null), viewer));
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
                for (CardPlayer other : targetOptions) showPlayer(slot++, other, Component.literal(other.name), null);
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
                    if (recycle)
                        show(51, Items.PLAYER_HEAD, Component.translatable("gui.minopp.choice.recipient", recipient.name),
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

    private void show(int slot, Item item, Component name, Runnable action) {
        show(slot, new ItemStack(item), name, action);
    }

    private void showPlayer(int slot, CardPlayer player, Component name, Runnable action) {
        show(slot, Items.PLAYER_HEAD, name, action);
        GameData data = new GameData();
        data.putString("uuid", player.uuid.toString());
        data.putInt("seat", player.seat);
        data.putString("name", player.name);
        data.putInt("cards", table.game().hiddenCounts.contains(player.uuid) && !player.uuid.equals(viewer.getUUID())
                ? -1 : player.hand.size());
        StackData.put(display.getItem(slot), "player", data.tag());
    }

    private void show(int slot, ItemStack stack, Component name, Runnable action) {
        if (action != null) StackData.put(stack, "view", LongTag.valueOf(view));
        label(stack, name);
        display.setItem(slot, stack);
        actions[slot] = action;
    }

    public void applySettings(ServerPlayer player, BlockPos pos, long session, SettingsEdit edit, CompoundTag replacement) {
        if (!settingsOpen || settings == null || session != settingsSession || !table.getBlockPos().equals(pos)
                || !stillValid(player) || table.game() != null || !table.controlsAllowed(player)) return;
        if (!table.managementAllowed(player)) return;
        if (edit.kind() == SettingsEdit.Kind.APPLY && replacement == null) return;
        TableConfig draft = table.config.copy();
        TableConfig applied = null;
        if (edit.kind() == SettingsEdit.Kind.APPLY) {
            applied = new TableConfig();
            applied.fromTag(new GameData(replacement));
        }
        edit.apply(draft, applied);
        table.configure(draft.toTag());
        broadcastChanges();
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
