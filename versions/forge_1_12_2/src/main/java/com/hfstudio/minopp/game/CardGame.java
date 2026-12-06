package com.hfstudio.minopp.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.ResourceLocation;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.effect.GrantRewardEffectEvent;
import com.hfstudio.minopp.effect.PlayerFireworkEffectEvent;
import com.hfstudio.minopp.effect.PlayerGlowEffectEvent;
import com.hfstudio.minopp.platform.TurnTransitionNbt;
import com.hfstudio.minopp.util.Chat;
import com.hfstudio.minopp.util.NbtUtil;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;

public class CardGame {

    private static final long DECISION_TIMEOUT_MS = 15000;

    public List<CardPlayer> players;
    public int currentPlayerIndex;

    public int pendingDraw;
    public int lastDrawValue;
    public UUID pendingDrawSource;
    public PlayerActionPhase currentPlayerPhase = PlayerActionPhase.DISCARD_HAND;
    public int drawnCardUid = -1;
    public int chainNumber = -1;

    public boolean isAntiClockwise;
    public boolean awaitingCutIn;

    public UUID lastSwapFromUuid;
    public UUID lastSwapToUuid;
    public int handMoveCounter;
    public int handMoveKind;

    public List<Card> deck = new ArrayList<>();
    public List<Card> discardDeck = new ArrayList<>();
    public final List<Card> playedDeck = new ArrayList<>();
    private boolean separateDiscardPile;

    public boolean hasSeparateDiscardPile() {
        return separateDiscardPile;
    }

    public List<Card> playedCards() {
        return separateDiscardPile ? playedDeck : discardDeck;
    }

    public Card topCard;
    public CardColor currentColor = CardColor.WILD;
    public boolean darkSide;

    public UUID challengeable;
    public boolean challengeableHadColor;
    public final List<PendingDecision> decisions = new ArrayList<>();
    private NBTTagCompound extensionData = new NBTTagCompound();
    private DecisionTypes.Continuation decisionContinuation = DecisionTypes.Continuation.ADVANCE_TURN;
    private boolean decisionRepeatsTurn;
    private int cutInTicks = -1;
    private int hurryTicks = -1;
    private int turnTimeTicks = -1;
    private long turnTimeSnapshot = System.nanoTime();
    private UUID automaticDrawPlayer;
    private static final AutoPlayer TIMEOUT_PLAYER = timeoutPlayer();
    private ResumePoint resumePoint = ResumePoint.NONE;
    private DrawProgress suspendedDraw;
    private TurnTransition turnTransition;
    private ResumePoint transitionResume = ResumePoint.NONE;

    public TurnTransition turnTransition() {
        return turnTransition;
    }

    public boolean isTurnTransitioning() {
        return transitionResume != ResumePoint.NONE;
    }

    public float turnTransitionProgress() {
        if (turnTransition == null) return 1;
        float elapsed = tableEntity != null && tableEntity.getWorld() != null
                && tableEntity.getWorld().isRemote
                && decisions.isEmpty() ? Math.max(0, (System.nanoTime() - turnTimeSnapshot) / 50_000_000f) : 0;
        return turnTransition.progress(elapsed);
    }

    private void beginTurnTransition(int fromSeat, ResumePoint continuation) {
        turnTransition = new TurnTransition(
                fromSeat,
                currentPlayer().seat,
                isAntiClockwise,
                TurnTransition.DURATION_TICKS);
        transitionResume = continuation;
        turnTimeSnapshot = System.nanoTime();
    }

    private enum ResumePoint {
        NONE,
        INITIAL_TURN,
        TURN_START,
        TURN_READY,
        PENALTY_NEXT,
        TURN_NOTICE,
        DRAW,
        ADVANCE,
        HOLD
    }

    private record DrawProgress(UUID player, int count, int attempts, int lastUid, boolean toMatch) {
    }

    public final Map<UUID, UUID> links = new HashMap<>();
    public UUID danceOwner;
    public UUID balloonHolder;
    public int balloonFuse;
    public UUID forcedNext;

    private int skipCount;
    private boolean extraTurn;
    private boolean deferAdvance;
    private CardColor colorBeforePlay;

    public BlockEntityMinoTable tableEntity;
    private final Random random = new Random();

    /**
     * Stays the same for the whole game, also on clients that rebuild the game object on every update.
     */
    public long id = new Random().nextLong();

    public CardGame(List<CardPlayer> players) {
        this.players = players;
    }

    public boolean debug;
    public boolean debugHold;
    public int debugNext = -1;
    public UUID debugger;
    public int debugDrawSeq;
    public final List<Card> debugDrawn = new ArrayList<>();
    private final List<Card> debugHand = new ArrayList<>();
    private int debugUid = 2_000_000;
    private boolean debugSide;
    private long debugCatalogRevision = -1;
    private boolean debugCatalogFlip;
    private boolean debugCatalogExpanded;

    private List<Card> debugCards(boolean dark) {
        return debugCards(dark, Map.of());
    }

    private List<Card> debugCards(boolean dark, Map<CardFace, Card> existing) {
        boolean flip = rule(GameRules.FLIP_MODE);
        boolean expanded = rule(GameRules.EIGHT_COLORS);
        Set<CardFace> light = new LinkedHashSet<>(), darkFaces = new LinkedHashSet<>();
        for (CardFace[] pair : debugCatalog(expanded)) {
            light.add(pair[0]);
            if (pair[1] != null) darkFaces.add(pair[1]);
        }
        Set<CardFace> active = new LinkedHashSet<>(dark ? darkFaces : light);
        if (flip) active.addAll(dark ? light : darkFaces);
        List<Card> out = new ArrayList<>(active.size());
        for (CardFace f : active) {
            boolean fromDark = !light.contains(f);
            Set<CardFace> other = fromDark ? light : darkFaces;
            CardFace back = other.isEmpty() || !dark && !flip ? null : counterpart(f, other, !fromDark);
            CardFace front = dark ? back == null ? f : back : f;
            CardFace reverse = dark ? f : back;
            Card previous = existing.get(f);
            out.add(
                    previous != null && previous.light.equals(front) && Objects.equals(previous.dark, reverse) ? previous
                            : new Card(debugUid++, front, reverse));
        }
        debugCatalogRevision = CardPack.revision();
        debugCatalogFlip = flip;
        debugCatalogExpanded = expanded;
        return out;
    }

    /**
     * Refreshes a debug catalog on the game thread and reports whether its hand needs synchronization.
     */
    public boolean refreshDebugCatalog() {
        if (!debug || debugCatalogRevision == CardPack.revision() && debugCatalogFlip == rule(GameRules.FLIP_MODE)
                && debugCatalogExpanded == rule(GameRules.EIGHT_COLORS)
                && debugSide == darkSide) return false;
        CardPlayer me = deAmputate(debugger);
        if (me == null) return false;
        Map<CardFace, Card> existing = new HashMap<>();
        IntSet previousUids = new IntOpenHashSet(debugHand.size());
        for (Card card : debugHand) {
            existing.put(card.face(darkSide), card);
            previousUids.add(card.uid);
        }
        List<Card> catalog = debugCards(darkSide, existing);
        debugSide = darkSide;
        if (catalog.size() == debugHand.size() && catalog.stream()
                .allMatch(card -> previousUids.contains(card.uid))) return false;
        for (Card card : catalog) previousUids.remove(card.uid);
        me.hand.removeIf(card -> previousUids.contains(card.uid));
        debugHand.clear();
        debugHand.addAll(catalog);
        restoreDebugHand();
        return true;
    }

    private static CardFace counterpart(CardFace f, Set<CardFace> other, boolean toDark) {
        CardColor color = f.color.side == (toDark ? CardColor.Side.DARK : CardColor.Side.LIGHT) ? f.color
                : f.color.flipPartner();
        CardFace same = new CardFace(f.type().id, color, f.number);
        if (other.contains(same)) return same;
        for (CardFace o : other) if (o.color == color && o.isNumber() && o.number == Math.max(0, f.number)) return o;
        for (CardFace o : other) if (o.color == color) return o;
        return other.iterator()
                .next();
    }

    public int debugShoutSeq;
    public UUID debugShoutBy;
    private int debugShoutCursor;

    /**
     * Registered boolean rules exposed by the debug toolbar, including later registrations.
     */
    public static final List<String> DEBUG_RULES = GameRules.booleanIds();

    public static final List<String> DEBUG_ACTIONS = Arrays.asList(
            "turn",
            "next",
            "hold",
            "flip",
            "reverse",
            "color",
            "penalty",
            "others_draw",
            "draw",
            "shout",
            "clear",
            "refill",
            "win",
            "stop");

    public ActionReport debugAction(String action) {
        CardPlayer me = deAmputate(debugger);
        ActionReport report = ActionReport.builder(this, me);
        if (!debug || me == null) return report.fail(Chat.translatable("game.minopp.debug.not_debug"));
        boolean hadDecisions = !decisions.isEmpty();
        int mine = players.indexOf(me);
        int next = nextActiveIndex(mine);
        switch (action) {
            case "turn" -> {
                resetTurnWaits();
                currentPlayerIndex = mine;
            }
            case "next" -> {
                if (next == mine) return report.fail(Chat.translatable("game.minopp.debug.no_others"));
                resetTurnWaits();
                currentPlayerIndex = next;
                debugNext = -1;
            }
            case "hold" -> debugHold = !debugHold;
            case "flip" -> {
                darkSide = !darkSide;
                CardFace top = topCard == null ? null : topFace();
                currentColor = top != null && !top.isWild() ? top.color : colors().get(0);
            }
            case "reverse" -> isAntiClockwise = !isAntiClockwise;
            case "color" -> {
                List<CardColor> colors = colors();
                currentColor = colors.get((colors.indexOf(currentColor) + 1) % colors.size());
            }
            case "penalty" -> {
                pendingDraw = addCardCounts(pendingDraw, 2);
                lastDrawValue = 2;
                pendingDrawSource = null;
            }
            case "others_draw" -> {
                if (next == mine) return report.fail(Chat.translatable("game.minopp.debug.no_others"));
                drawCards(players.get(next), 2, report);
            }
            case "draw" -> drawCards(me, 3, report);
            case "shout" -> {
                debugShoutBy = players.get(debugShoutCursor++ % players.size()).uuid;
                debugShoutSeq++;
            }
            case "clear" -> {
                pendingDraw = 0;
                lastDrawValue = 0;
                pendingDrawSource = null;
                challengeable = null;
                resetTurnWaits();
                speedLevel = 1;
                pendingSpeed = 0;
                balloonHolder = null;
                danceOwner = null;
                forcedNext = null;
                links.clear();
            }
            case "refill" -> {
                debugHand.clear();
                debugHand.addAll(debugCards(darkSide));
                debugSide = darkSide;
                me.hand.clear();
                me.hand.addAll(debugHand);
            }
            case "win" -> {
                return win(me, report);
            }
            default -> {
                GameRules.Rule r = action.startsWith("rule:") ? GameRules.get(action.substring(5)) : null;
                if (r == null || !r.bool()) return report.fail(Chat.translatable("game.minopp.debug.unknown", action));
                setDebugRule(r, !rule(r.id()));
                restoreDebugHand();
                return report.state(
                        Chat.translatable(
                                rule(r.id()) ? "game.minopp.debug.rule_on" : "game.minopp.debug.rule_off",
                                Chat.translatable(r.langKey())));
            }
        }
        restoreDebugHand();
        if (report.shouldDestroyGame) return report;
        if (!hadDecisions) pauseForDecision(ResumePoint.HOLD);
        return report
                .state(Chat.translatable("game.minopp.debug.applied", Chat.translatable("gui.minopp.debug.btn." + action)));
    }

    private void setDebugRule(GameRules.Rule rule, boolean enabled) {
        TableConfig config = config();
        boolean flip = config.getBool(GameRules.FLIP_MODE);
        boolean expandedColors = config.getBool(GameRules.EIGHT_COLORS);
        boolean teams = Teams.enabled(config);
        config.set(rule.id(), enabled ? 1 : 0);
        if (flip != config.getBool(GameRules.FLIP_MODE)) applyFlipMode(config.getBool(GameRules.FLIP_MODE));
        if (expandedColors != config.getBool(GameRules.EIGHT_COLORS)) {
            invalidateDebugHand();
            List<CardColor> colors = colors();
            if (currentColor.side != CardColor.Side.ANY && !colors.contains(currentColor)) currentColor = colors.get(0);
        }
        if (teams != Teams.enabled(config)) {
            if (Teams.enabled(config)) Teams.normalize(players, Teams.count(config));
            else for (CardPlayer player : players) player.team = -1;
        }
        boolean separate = config.getBool(GameRules.DISCARD_PILE);
        if (separateDiscardPile != separate) {
            List<Card> source = separate ? discardDeck : playedDeck;
            List<Card> destination = separate ? playedDeck : discardDeck;
            destination.addAll(source);
            source.clear();
            separateDiscardPile = separate;
        }
    }

    private void invalidateDebugHand() {
        CardPlayer me = deAmputate(debugger);
        if (me != null) me.hand.removeIf(c -> c.uid >= 2_000_000);
        debugHand.clear();
    }

    // Apply the Flip setting to cards already in play.
    private void applyFlipMode(boolean on) {
        if (!on && darkSide) {
            darkSide = false;
            CardFace top = topCard == null ? null : topFace();
            currentColor = top != null && !top.isWild() ? top.color
                    : config().colors(false)
                    .get(0);
        }
        List<CardFace> pool = on ? new ArrayList<>(config().darkFaces()) : null;
        if (pool != null) Collections.shuffle(pool, random);
        int[] next = {0};
        UnaryOperator<Card> fix = c -> {
            if (c == null || (on ? c.dark != null : c.dark == null)) return c;
            return new Card(c.uid, c.light, on ? pool.get(next[0]++ % pool.size()) : null);
        };
        deck.replaceAll(fix);
        discardDeck.replaceAll(fix);
        playedDeck.replaceAll(fix);
        topCard = fix.apply(topCard);
        for (CardPlayer p : players) p.hand.replaceAll(fix);
        invalidateDebugHand();
    }

    public boolean isDebugger(CardPlayer p) {
        return debug && p != null && p.uuid.equals(debugger);
    }

    public static List<CardFace[]> debugCatalog() {
        return debugCatalog(false);
    }

    public static List<CardFace[]> debugCatalog(boolean expandedColors) {
        Set<CardFace> light = new LinkedHashSet<>(), dark = new LinkedHashSet<>();
        for (CardPack pack : CardPack.all()) {
            for (CardPack.Entry entry : pack.entries) {
                (entry.dark() || pack.backSideOnly ? dark : light).addAll(pack.faces(entry.key(), expandedColors));
            }
        }
        List<CardFace> l = new ArrayList<>(light), d = new ArrayList<>(dark);
        Comparator<CardFace> order = Comparator.comparingInt((CardFace f) -> f.type().sortOrder)
                .thenComparingInt(f -> f.color.ordinal())
                .thenComparingInt(f -> f.number);
        l.sort(order);
        d.sort(order);
        List<CardFace[]> out = new ArrayList<>();
        int n = Math.max(l.size(), d.size());
        for (int i = 0; i < n; i++) {
            out.add(new CardFace[]{l.get(i % l.size()), d.isEmpty() ? null : d.get(i % d.size())});
        }
        return out;
    }

    private void dealDebugHand() {
        CardPlayer me = deAmputate(debugger);
        if (me == null) return;
        deck.addAll(0, me.hand);
        me.hand.clear();
        debugHand.clear();
        debugHand.addAll(debugCards(darkSide));
        debugSide = darkSide;
        me.hand.addAll(debugHand);
        currentPlayerIndex = players.indexOf(me);
    }

    // Restore discarded debug cards and return incoming cards to the deck.
    private void restoreDebugHand() {
        if (!debug) return;
        CardPlayer me = deAmputate(debugger);
        if (me == null) return;
        if (debugHand.isEmpty()) {
            debugHand.addAll(debugCards(darkSide));
            debugSide = darkSide;
        }
        if (debugSide != darkSide) {
            IntSet previous = new IntOpenHashSet(debugHand.size());
            for (Card card : debugHand) previous.add(card.uid);
            returnOtherCards(me.hand, previous);
            me.hand.clear();
            debugHand.clear();
            debugHand.addAll(debugCards(darkSide));
            debugSide = darkSide;
        }
        IntSet held = new IntOpenHashSet(me.hand.size());
        for (Card c : me.hand) held.add(c.uid);
        IntSet own = new IntOpenHashSet(debugHand.size());
        for (int i = 0; i < debugHand.size(); i++) {
            Card c = debugHand.get(i);
            if (!held.contains(c.uid)) debugHand.set(i, c = new Card(debugUid++, c.light, c.dark));
            own.add(c.uid);
        }
        returnOtherCards(me.hand, own);
        me.hand.clear();
        me.hand.addAll(debugHand);
        for (Card card : me.hand) card.owner = me.uuid;
        me.eliminated = false;
        // Replace transferred debug cards with a normal hand of at most seven cards.
        for (CardPlayer p : players) {
            if (p.uuid.equals(debugger)) continue;
            int taken = 0;
            for (Iterator<Card> it = p.hand.iterator(); it.hasNext(); ) {
                if (it.next().uid >= 2_000_000) {
                    it.remove();
                    taken++;
                }
            }
            for (int i = 0; i < Math.min(taken, 7) && !deck.isEmpty(); i++) {
                Card c = deck.remove(deck.size() - 1);
                c.owner = p.uuid;
                p.hand.add(c);
            }
        }
    }

    private ActionReport debugged(ActionReport report) {
        restoreDebugHand();
        return report;
    }

    private void returnOtherCards(List<Card> cards, IntSet retained) {
        List<Card> returned = new ArrayList<>();
        for (int i = cards.size() - 1; i >= 0; i--) {
            Card card = cards.get(i);
            if (!retained.contains(card.uid)) {
                card.owner = null;
                returned.add(card);
            }
        }
        if (!returned.isEmpty()) deck.addAll(0, returned);
    }

    private void resetTurnWaits() {
        turnTransition = null;
        transitionResume = ResumePoint.NONE;
        resetTurnTimer();
        decisions.clear();
        extensionData("minopp:targeted_effects").removeTag("pending");
        decisionContinuation = DecisionTypes.Continuation.ADVANCE_TURN;
        decisionRepeatsTurn = false;
        resumePoint = ResumePoint.NONE;
        suspendedDraw = null;
        deferAdvance = false;
        awaitingCutIn = false;
        cutInTicks = -1;
        hurryTicks = -1;
        currentPlayerPhase = PlayerActionPhase.DISCARD_HAND;
        drawnCardUid = -1;
        chainNumber = -1;
    }

    public ActionReport playCard(CardPlayer cardPlayer, int cardUid, PlayContext.PlayChoices choices) {
        ActionReport report = debugged(playCardInner(cardPlayer, cardUid, choices));
        if (!report.isFail) resetTurnTimer();
        return report;
    }

    public ActionReport playNoCard(CardPlayer cardPlayer) {
        ActionReport report = debugged(playNoCardInner(cardPlayer));
        if (!report.isFail) resetTurnTimer();
        return report;
    }

    public ActionReport answerDecision(CardPlayer player, int answer, UUID target) {
        PendingDecision decision = decisionFor(player.uuid);
        return answerDecision(player, decision == null ? null : decision.id, answer, target);
    }

    /**
     * Answers exactly one pending request. Expired or stale replies leave the current decision unchanged.
     */
    public ActionReport answerDecision(CardPlayer player, UUID decisionId, int answer, UUID target) {
        return answerDecision(player, decisionId, new int[]{answer}, target);
    }

    /**
     * Submits an atomic batch of answers to one pending decision and resolves it at most once.
     */
    public ActionReport answerDecision(CardPlayer player, UUID decisionId, int[] answers, UUID target) {
        return debugged(answerDecisionInner(player, decisionId, answers, target));
    }

    public ActionReport tickDecisions(long now, Predicate<UUID> isHuman) {
        return debugged(tickDecisionsInner(now, isHuman));
    }

    public TableConfig detachedConfig;

    /**
     * Returns this game's persistent, synchronized data for an extension id. Mutate only on the game thread.
     */
    public NBTTagCompound extensionData(String id) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Extension id cannot be blank");
        if (!extensionData.hasKey(id, 10)) extensionData.setTag(id, new NBTTagCompound());
        return extensionData.getCompoundTag(id);
    }

    public TableConfig config() {
        if (tableEntity != null) return tableEntity.config;
        if (detachedConfig == null) detachedConfig = new TableConfig();
        return detachedConfig;
    }

    private boolean rule(String id) {
        return config().getBool(id);
    }

    public CardFace topFace() {
        return topCard.face(darkSide);
    }

    /**
     * What the top card matches by symbol: the number a Number Sign named, else its own symbol.
     */
    public String topSymbolKey() {
        return signNumber >= 0 ? "n" + signNumber : topFace().symbolKey();
    }

    public CardFace face(Card card) {
        return card.face(darkSide);
    }

    public CardPlayer currentPlayer() {
        return players.get(currentPlayerIndex);
    }

    public List<CardPlayer> activePlayers() {
        List<CardPlayer> active = new ArrayList<>(players.size());
        for (CardPlayer player : players) if (!player.eliminated) active.add(player);
        return active;
    }

    private int activePlayerCount() {
        int count = 0;
        for (CardPlayer player : players) if (!player.eliminated) count++;
        return count;
    }

    private int step() {
        return isAntiClockwise ? -1 : 1;
    }

    private int nextActiveIndex(int from) {
        int size = players.size();
        int idx = from;
        for (int i = 0; i < size; i++) {
            idx = ((idx + step()) % size + size) % size;
            if (!players.get(idx).eliminated) return idx;
        }
        return from;
    }

    public CardPlayer nextPlayer() {
        return players.get(nextActiveIndex(currentPlayerIndex));
    }

    public ActionReport initiate(CardPlayer cardPlayer, int initialCardCount) {
        if (initialCardCount <= 0) throw new IllegalArgumentException("Initial hand size must be positive");
        if (topCard != null) throw new IllegalStateException("Game is already initialized");
        if (players.size() < (debug ? 1 : 2)) return ActionReport.NO_GAME;
        Set<UUID> participants = new HashSet<>();
        for (CardPlayer player : players) {
            if (player == null || player.uuid == null || !participants.add(player.uuid)) {
                throw new IllegalArgumentException("Players must have distinct UUIDs");
            }
            if (!player.hand.isEmpty()) throw new IllegalStateException("Initial hands must be empty");
        }
        TableConfig config = config();
        players.sort(Comparator.comparingInt(p -> p.seat));
        currentPlayerIndex = random.nextInt(players.size());
        pendingDraw = 0;
        currentPlayerPhase = PlayerActionPhase.DISCARD_HAND;
        isAntiClockwise = false;
        darkSide = false;

        if (!Teams.enabled(config)) {
            for (CardPlayer p : players) p.team = -1;
        } else {
            Teams.normalize(players, Teams.count(config));
        }

        separateDiscardPile = config.getBool(GameRules.DISCARD_PILE);
        deck = config.buildDeck(players.size(), random);
        long required = (long) players.size() * Math.max(0, initialCardCount) + 1;
        if (deck.size() < required) {
            return ActionReport.builder(this, cardPlayer)
                    .panic(Chat.translatable("game.minopp.play.deck_too_small", deck.size(), required));
        }
        for (int i = 0; i < initialCardCount; i++) {
            for (CardPlayer player : players) {
                if (deck.isEmpty()) break;
                Card card = deck.remove(BotStrategy.openingCardIndex(this, player));
                card.owner = player.uuid;
                player.hand.add(card);
            }
        }
        boolean official = !separateDiscardPile && config.getBool(GameRules.OFFICIAL_START);
        topCard = takeOpeningCard(official);
        currentColor = topFace().color;
        if (official) applyOpening(topCard.light);
        if (debug) dealDebugHand();
        resetTurnTimer();
        ActionReport report = ActionReport.builder(this, cardPlayer);
        GameSounds.deal(report, initialCardCount + 3);
        report.sound(GameSounds.PLAY, report.soundTail() + 250);
        GameSounds.turn(report, players.get(currentPlayerIndex), false, report.soundTail() + 500);
        GameHooks.started(this, report);
        if (!report.shouldDestroyGame && !pauseForDecision(ResumePoint.INITIAL_TURN)) {
            beginTurnTransition(-1, ResumePoint.INITIAL_TURN);
        }
        return report.state == null ? report.gameStarted() : report;
    }

    private Card takeOpeningCard(boolean official) {
        int selected = deck.size() - 1;
        for (int i = selected; i >= 0; i--) {
            if (acceptableOpening(deck.get(i).light, official)) {
                selected = i;
                break;
            }
        }
        Card card = deck.remove(selected);
        int rejected = deck.size() - selected;
        if (separateDiscardPile) {
            for (int i = deck.size() - 1; i >= selected; i--) discardDeck.add(deck.get(i));
            deck.subList(selected, deck.size())
                    .clear();
        } else if (rejected > 0) {
            Collections.rotate(deck, rejected);
        }
        return card;
    }

    private void startInitialTurn(ActionReport report) {
        if (checkEndConditions(currentPlayer(), report) != null || pauseForDecision(ResumePoint.INITIAL_TURN)) return;
        if (currentPlayer().eliminated) {
            advanceTurn(report);
            return;
        }
        GameHooks.turnStarted(this, currentPlayer(), report);
        if (report.shouldDestroyGame || pauseForDecision(ResumePoint.HOLD)) return;
        if (checkEndConditions(currentPlayer(), report) != null) return;
        if (currentPlayer().eliminated) advanceTurn(report);
        else pauseForDecision(ResumePoint.HOLD);
    }

    private static boolean acceptableOpening(CardFace face, boolean official) {
        if (face.isNumber() && !face.isWild()) return true;
        if (!official) return false;
        CardType type = face.type();
        return type.opening != null || type == CardTypes.SKIP
                || type == CardTypes.REVERSE
                || type == CardTypes.DRAW2
                || type == CardTypes.WILD;
    }

    void applyOpening(CardFace face) {
        CardType type = face.type();
        if (type.opening != null) {
            type.opening.accept(this, face);
            return;
        }
        CardPlayer first = players.get(currentPlayerIndex);
        if (type == CardTypes.SKIP) {
            currentPlayerIndex = nextActiveIndex(currentPlayerIndex);
        } else if (type == CardTypes.REVERSE) {
            if (activePlayerCount() == 2) currentPlayerIndex = nextActiveIndex(currentPlayerIndex);
            else isAntiClockwise = true;
        } else if (type == CardTypes.DRAW2) {
            drawCardsRaw(first, 2, null);
            currentPlayerIndex = nextActiveIndex(currentPlayerIndex);
        } else if (type == CardTypes.WILD) {
            currentColor = CardColor.WILD;
        }
    }

    public String checkPlayable(CardPlayer player, Card card, boolean useFlex) {
        if (isDebugger(player)) return null;
        String extensionReason = checkCardRestrictions(player, card, useFlex);
        if (extensionReason != null) return extensionReason;
        CardFace face = face(card);
        CardType type = face.type();
        if (currentPlayerPhase == PlayerActionPhase.DISCARD_DRAWN && card.uid != drawnCardUid) {
            return "game.minopp.play.only_drawn_card";
        }
        if (currentPlayerPhase == PlayerActionPhase.CHAIN) {
            return face.isNumber() && !face.isWild() && face.number == chainNumber && !useFlex ? null
                    : "game.minopp.play.chain_only";
        }
        if (currentPlayerPhase == PlayerActionPhase.BRING) {
            return !face.isWild() && face.color == currentColor && !useFlex ? null : "game.minopp.play.bring_only";
        }
        if (useFlex) {
            if (!rule(GameRules.FLEX_POWER) || !player.powerOn || (!type.hasFlex() && face.flexColor == null)) {
                return "game.minopp.play.no_flex";
            }
        }
        if (pendingDraw > 0) {
            if (type.answersDraw) return null;
            if (rule(GameRules.DEFLECT_DRAW) && !useFlex
                    && (type.matchKey.equals("skip") || type.matchKey.equals("reverse"))
                    && (face.color == currentColor || face.isWild()
                    || face.symbolKey()
                    .equals(topSymbolKey()))) {
                return null;
            }
            if (!type.isDraw() || useFlex) return "game.minopp.play.must_stack_or_draw";
            if (!rule(GameRules.STACKING)) return "game.minopp.play.must_stack_or_draw";
            boolean canStack;
            if (rule(GameRules.STACK_ANY_DRAW)) {
                canStack = type.drawValue >= lastDrawValue;
            } else if (rule(GameRules.STACK_DRAW4_ON_DRAW2)) {
                canStack = type.drawValue >= lastDrawValue;
            } else {
                canStack = type.drawValue == lastDrawValue;
            }
            return canStack ? null : "game.minopp.play.must_stack_or_draw";
        }
        if (face.isWild()) {
            if (rule(GameRules.NO_BLUFFING) && type.matchKey.equals("wild_draw4") && !useFlex) {
                boolean hasColor = player.hand.stream()
                        .anyMatch(c -> c != card && face(c).color == currentColor && currentColor != CardColor.WILD);
                if (hasColor) return "game.minopp.play.rule_forbid";
            }
            return null;
        }
        CardColor matchColor = useFlex && face.flexColor != null ? face.flexColor : face.color;
        if (currentColor == CardColor.WILD || matchColor == currentColor) return null;
        CardFace top = topFace();
        if (!top.isWild() || top.type().keepsColor || !top.type().matchAliases.isEmpty() || signNumber >= 0) {
            if (signNumber >= 0 ? face.symbolKey()
                    .equals(topSymbolKey()) : face.sharesSymbol(top)) return null;
        }
        return "game.minopp.play.invalid_card";
    }

    private String checkCardRestrictions(CardPlayer player, Card card, boolean useFlex) {
        if (isDebugger(player)) return null;
        String reason = GameHooks.checkPlayable(this, player, card, useFlex);
        if (reason != null) return reason;
        CardFace face = face(card);
        if (rule(GameRules.NUMBER_FINISH) && player.hand.size() == 1 && !face.isNumber()) {
            return "game.minopp.play.number_finish";
        }
        CardType.Condition condition = face.type().condition;
        return condition != null && !condition.test(this, player, face) ? "game.minopp.play.invalid_card" : null;
    }

    /**
     * Checks ownership and common restrictions for a response card, independently of the current turn phase.
     */
    public String checkResponse(CardPlayer player, Card card) {
        CardPlayer member = deAmputate(player);
        if (member == null || member.eliminated) return "game.minopp.play.no_player";
        Card held = heldCard(member, card.uid);
        return held == null ? "game.minopp.play.not_your_card" : checkCardRestrictions(member, held, false);
    }

    /**
     * Every check {@link #playCard} makes before playing, without side effects: null when the card can be played
     * right now (on its turn or as a jump-in), else the lang key of the reason. Used by clients so they never open a
     * color/target choice for a card the server would refuse.
     */
    public String whyCannotPlay(CardPlayer player, Card card, boolean useFlex) {
        int idx = players.indexOf(player);
        if (idx == -1 || players.get(idx).eliminated) return "game.minopp.play.no_player";
        CardPlayer real = players.get(idx);
        Card held = heldCard(real, card.uid);
        if (held == null) return "game.minopp.play.not_your_card";
        return checkPlayTurn(real, held, useFlex, idx);
    }

    private static Card heldCard(CardPlayer player, int uid) {
        for (Card card : player.hand) if (card.uid == uid) return card;
        return null;
    }

    private String checkPlayTurn(CardPlayer player, Card card, boolean useFlex, int playerIndex) {
        if (isTurnTransitioning()) return "game.minopp.play.turn_transition";
        if (!decisions.isEmpty()) return "game.minopp.play.waiting_decision";
        boolean identical = isIdenticalToTop(card);
        if (awaitingCutIn && !(identical && rule(GameRules.JUMP_IN))) return "game.minopp.play.not_match_cut";
        if (awaitingCutIn || playerIndex != currentPlayerIndex) {
            boolean jumpIn = rule(GameRules.JUMP_IN) && pendingDraw == 0
                    && identical
                    && playerIndex != currentPlayerIndex;
            return jumpIn ? checkCardRestrictions(player, card, false) : "game.minopp.play.not_your_turn";
        }
        return checkPlayable(player, card, useFlex);
    }

    public boolean canPlay(CardPlayer player, Card card) {
        return checkPlayable(player, card, false) == null
                || (rule(GameRules.FLEX_POWER) && player.powerOn && checkPlayable(player, card, true) == null);
    }

    public boolean isIdenticalToTop(Card card) {
        return face(card).equals(topFace());
    }

    public boolean anyOtherPlayerCanCutIn() {
        if (!rule(GameRules.JUMP_IN) || pendingDraw > 0 || !decisions.isEmpty()) return false;
        for (int i = 0; i < players.size(); i++) {
            if (i == currentPlayerIndex || players.get(i).eliminated) continue;
            CardPlayer player = players.get(i);
            for (Card card : player.hand) {
                if (isIdenticalToTop(card) && checkCardRestrictions(player, card, false) == null) return true;
            }
        }
        return false;
    }

    private ActionReport playCardInner(CardPlayer requestedPlayer, int cardUid, PlayContext.PlayChoices submitted) {
        ActionReport report = ActionReport.builder(this, requestedPlayer);
        int playerIndex = players.indexOf(requestedPlayer);
        if (playerIndex == -1 || players.get(playerIndex).eliminated)
            return report.fail(Chat.translatable("game.minopp.play.no_player"));
        CardPlayer cardPlayer = players.get(playerIndex);
        Card card = heldCard(cardPlayer, cardUid);
        if (card == null) return report.fail(Chat.translatable("game.minopp.play.not_your_card"));
        PlayContext.PlayChoices choices = submitted == null ? new PlayContext.PlayChoices() : submitted;
        String reason = checkPlayTurn(cardPlayer, card, choices.useFlex, playerIndex);
        if (reason != null) return report.fail(Chat.translatable(reason));
        boolean isCut = playerIndex != currentPlayerIndex;
        cardPlayer.coinLocked = true;
        if (isCut) {
            turnTransition = null;
            transitionResume = ResumePoint.NONE;
            currentPlayerIndex = playerIndex;
            awaitingCutIn = false;
            cutInTicks = -1;
            currentPlayerPhase = PlayerActionPhase.DISCARD_HAND;
        }

        CardFace face = face(card);
        CardType type = face.type();
        boolean useFlex = choices.useFlex && !isCut;
        choices.useFlex = useFlex;
        CardType.Choice choice = type.choiceFor(useFlex);
        if (choice.needsColor()) {
            if (choices.color == null || !colors().contains(choices.color)) {
                choices.color = mostCommonColor(cardPlayer);
            }
        }
        if (choice.targetCount() > 0) {
            List<CardPlayer> others = activePlayers();
            others.remove(cardPlayer);
            Set<UUID> selected = new HashSet<>();
            choices.targets.removeIf(
                    u -> !selected.add(u) || others.stream()
                            .noneMatch(p -> p.uuid.equals(u)));
            if (choices.targets.size() > choice.targetCount()) {
                choices.targets.subList(choice.targetCount(), choices.targets.size())
                        .clear();
            }
            while (choices.targets.size() < choice.targetCount() && !others.isEmpty()) {
                CardPlayer pick = others.stream()
                        .filter(p -> !choices.targets.contains(p.uuid))
                        .min(Comparator.comparingInt(p -> p.hand.size()))
                        .orElse(null);
                if (pick == null) break;
                choices.targets.add(pick.uuid);
            }
        }

        if (choice.needsNumber() && (choices.number < 1 || choices.number > 9)) {
            choices.number = commonNumber(cardPlayer, card);
        }
        if (!isCut && currentPlayerPhase == PlayerActionPhase.FAST) currentPlayerPhase = PlayerActionPhase.DISCARD_HAND;
        boolean brought = currentPlayerPhase == PlayerActionPhase.BRING && !isCut;
        int keptSkip = skipCount;
        boolean keptExtra = extraTurn;
        colorBeforePlay = currentColor;
        skipCount = 0;
        extraTurn = false;
        deferAdvance = false;
        if (brought) {
            // the action card that opened the bring still takes effect when the turn moves on
            skipCount = keptSkip;
            extraTurn = keptExtra;
            currentPlayerPhase = PlayerActionPhase.DISCARD_HAND;
        }
        doDiscardCard(cardPlayer, card, report);
        GameSounds.cardPlayed(report, type, useFlex);
        if (choices.shout && cardPlayer.hand.size() == 1 && !cardPlayer.hasShoutedMino) {
            announceMino(cardPlayer, report);
        }

        if (!type.keepsColor) {
            if (face.isWild()) {
                if (choice.needsColor()) currentColor = choices.color;
            } else {
                currentColor = useFlex && face.flexColor != null ? face.flexColor : face.color;
            }
        }
        if (useFlex) {
            cardPlayer.powerOn = false;
            normalizePower();
        }
        if (type.isDraw() || pendingDraw == 0) challengeable = null;

        if (cardPlayer.hand.isEmpty() && !relay(cardPlayer, report)) {
            if (type.isDraw() && !useFlex && config().getInt(GameRules.SCORE_TARGET) > 0) {
                CardPlayer next = nextPlayer();
                if (!next.equals(cardPlayer)) drawCards(next, addCardCounts(pendingDraw, type.drawValue), report);
            }
            GameHooks.played(new PlayContext(this, cardPlayer, card, face, choices, report));
            if (report.shouldDestroyGame) return report;
            return win(cardPlayer, report);
        }

        PlayContext ctx = new PlayContext(this, cardPlayer, card, face, choices, report);
        CardType.Effect effect = useFlex && type.hasFlex() ? type.flexEffect : type.effect;
        if (effect != null) effect.apply(ctx);
        if (report.shouldDestroyGame) return report;
        GameHooks.played(ctx);
        if (report.shouldDestroyGame) return report;
        if (cardPlayer.coinArmed && type.isDraw() && !useFlex) {
            cardPlayer.coinArmed = false;
            pendingDraw = addCardCounts(pendingDraw, type.drawValue);
            lastDrawValue = Math.max(lastDrawValue, addCardCounts(type.drawValue, type.drawValue));
            report.messageAll(Chat.translatable("game.minopp.coin.doubled", cardPlayer.name, pendingDraw));
        }

        if (danceOwner != null && !cardPlayer.uuid.equals(danceOwner) && !face.isNumber()) {
            drawCards(cardPlayer, 2, report);
            report.messageAll(Chat.translatable("game.minopp.play.dance_penalty", cardPlayer.name));
        }

        if (rule(GameRules.SEVEN_ZERO) && face.isNumber() && !cardPlayer.hand.isEmpty()) {
            if (face.number == 0) {
                for (CardPlayer p : players) report.sound(Mino.id("game.hand_change"), 500, p);
                rotateHands(report);
            } else if (face.number == 7) {
                CardPlayer target = choices.targets.isEmpty() ? null : deAmputate(choices.targets.get(0));
                if (target == null || target.equals(cardPlayer) || target.eliminated) {
                    List<CardPlayer> others = activePlayers();
                    others.remove(cardPlayer);
                    target = others.stream()
                            .min(Comparator.comparingInt(p -> p.hand.size()))
                            .orElse(null);
                }
                if (target != null) {
                    for (CardPlayer p : players) report.sound(Mino.id("game.hand_change"), 500, p);
                    swapHands(cardPlayer, target, report);
                }
            }
        }

        ActionReport end = checkEndConditions(cardPlayer, report);
        if (end != null) return end;
        if (currentPlayer().eliminated) {
            advanceTurn(report);
            return report.shouldDestroyGame ? report : report.played();
        }

        if (!deferAdvance) {
            if (!isCut && speedLevel > 1 && pendingDraw == 0 && decisions.isEmpty()) {
                playedThisTurn++;
                if (playedThisTurn < speedLevel) {
                    currentPlayerPhase = PlayerActionPhase.SPEED;
                    return report.speed(speedLevel - playedThisTurn, speedLevel);
                }
                advanceTurn(report);
                return report.shouldDestroyGame ? report : report.played();
            }
            if (!isCut && type.fast
                    && !useFlex
                    && speedLevel <= 1
                    && pendingDraw == 0
                    && decisions.isEmpty()
                    && !cardPlayer.hand.isEmpty()) {
                currentPlayerPhase = PlayerActionPhase.FAST;
                return report.state(Chat.translatable("game.minopp.play.fast", cardPlayer.name));
            }
            if (!isCut && !brought
                    && speedLevel <= 1
                    && rule(GameRules.BRING_CARD)
                    && !face.isNumber()
                    && !face.isWild()
                    && !useFlex
                    && decisions.isEmpty()
                    && hasColor(cardPlayer, currentColor)) {
                currentPlayerPhase = PlayerActionPhase.BRING;
                return report.bring();
            }
            if (!isCut && rule(GameRules.MULTI_PLAY)
                    && face.isNumber()
                    && !face.isWild()
                    && pendingDraw == 0
                    && hasNumber(cardPlayer, face.number)) {
                currentPlayerPhase = PlayerActionPhase.CHAIN;
                chainNumber = face.number;
                return report.chain(face.number);
            }
            advanceTurn(report);
        }
        return report.shouldDestroyGame ? report : isCut ? report.cut() : report.played();
    }

    private ActionReport checkEndConditions(CardPlayer actor, ActionReport report) {
        if (report.shouldDestroyGame) return report;
        for (CardPlayer p : players) {
            if (!p.eliminated && p.hand.isEmpty() && !isDebugger(p) && !relay(p, report)) return win(p, report);
            if (report.shouldDestroyGame) return report;
        }
        applyMercy(report);
        if (report.shouldDestroyGame) return report;
        CardPlayer survivor = null;
        int active = 0;
        for (CardPlayer player : players)
            if (!player.eliminated) {
                survivor = player;
                active++;
            }
        if (active == 1 && !debug) return win(survivor, report);
        if (active == 0) return report.panic(Chat.translatable("game.minopp.play.deck_depleted"));
        return null;
    }

    private ActionReport win(CardPlayer winner, ActionReport report) {
        List<CardPlayer> winners = new ArrayList<>();
        winners.add(winner);
        if (winner.team >= 0) {
            for (CardPlayer p : players) if (p.team == winner.team && !p.equals(winner)) winners.add(p);
        }
        for (CardPlayer w : winners) {
            report.effect(new PlayerGlowEffectEvent(w.uuid, 6 * 20));
            report.effect(new GrantRewardEffectEvent(w.uuid));
            for (int i = 0; i < 5; i++) report.effect(new PlayerFireworkEffectEvent(i * 1000 + 500, w.uuid));
        }
        report.sound(Mino.id("game.win"), 0);
        report.gameWon(winner, winners);
        GameHooks.finished(this, winners, report);
        return report;
    }

    private ActionReport playNoCardInner(CardPlayer requestedPlayer) {
        ActionReport report = ActionReport.builder(this, requestedPlayer);
        if (isTurnTransitioning()) return report.fail(Chat.translatable("game.minopp.play.turn_transition"));
        int playerIndex = players.indexOf(requestedPlayer);
        if (playerIndex == -1 || players.get(playerIndex).eliminated)
            return report.fail(Chat.translatable("game.minopp.play.no_player"));
        CardPlayer cardPlayer = players.get(playerIndex);
        if (playerIndex != currentPlayerIndex || awaitingCutIn)
            return report.fail(Chat.translatable("game.minopp.play.not_your_turn"));
        if (!decisions.isEmpty()) return report.fail(Chat.translatable("game.minopp.play.waiting_decision"));
        cardPlayer.coinLocked = true;

        if (currentPlayerPhase == PlayerActionPhase.SPEED
                || speedLevel > 1 && pendingDraw == 0 && currentPlayerPhase == PlayerActionPhase.DISCARD_HAND) {
            int amount = speedLevel;
            speedLevel = 1;
            drawCards(cardPlayer, amount, report);
            report.sound(GameSounds.PASS, 0);
            ActionReport end = checkEndConditions(cardPlayer, report);
            if (end != null) return end;
            advanceTurn(report);
            return report.shouldDestroyGame ? report
                    : report.state(Chat.translatable("game.minopp.play.crash", cardPlayer.name, amount));
        }
        if (currentPlayerPhase == PlayerActionPhase.CHAIN || currentPlayerPhase == PlayerActionPhase.BRING
                || currentPlayerPhase == PlayerActionPhase.FAST) {
            report.sound(GameSounds.PASS, 0);
            advanceTurn(report);
            return report.shouldDestroyGame ? report
                    : report.state(Chat.translatable("game.minopp.play.chain_end", cardPlayer.name));
        }
        if (currentPlayerPhase == PlayerActionPhase.DISCARD_DRAWN) {
            report.sound(GameSounds.PASS, 0);
            advanceTurn(report);
            return report.shouldDestroyGame ? report : report.playedNoCard(true);
        }

        if (pendingDraw > 0) {
            int amount = takePendingDraw(cardPlayer, report);
            ActionReport end = checkEndConditions(cardPlayer, report);
            if (end != null) return end;
            advanceTurn(report);
            return report.shouldDestroyGame ? report : report.drew(amount);
        }

        return continueDraw(cardPlayer, 0, 0, null, rule(GameRules.DRAW_TO_MATCH), report);
    }

    private ActionReport continueDraw(CardPlayer cardPlayer, int drawn, int attempts, Card last, boolean toMatch,
                                      ActionReport report) {
        int limit = toMatch ? 40 : 1;
        while (attempts < limit && (attempts == 0 || last != null && !canPlay(cardPlayer, last))) {
            List<Card> got = drawCards(cardPlayer, 1, report);
            if (report.shouldDestroyGame) return report;
            if (got.isEmpty()) break;
            attempts++;
            drawn = addCardCounts(drawn, got.size());
            last = got.get(0);
            if (pauseForDecision(ResumePoint.DRAW)) {
                suspendedDraw = new DrawProgress(cardPlayer.uuid, drawn, attempts, last.uid, toMatch);
                return report.state(Chat.translatable("game.minopp.play.waiting_decision"));
            }
        }
        if (drawn == 0 && deck.isEmpty() && discardDeck.isEmpty() && playedDeck.isEmpty()) {
            report.messageAll(Chat.translatable("game.minopp.play.deck_empty"));
        }
        ActionReport end = checkEndConditions(cardPlayer, report);
        if (end != null) return end;

        if (cardPlayer.eliminated) {
            advanceTurn(report);
            return report.shouldDestroyGame ? report : report.drew(drawn);
        }
        if (pauseForDecision(ResumePoint.DRAW)) {
            suspendedDraw = new DrawProgress(cardPlayer.uuid, drawn, attempts, last == null ? -1 : last.uid, toMatch);
            return report.state(Chat.translatable("game.minopp.play.waiting_decision"));
        }
        boolean playable = last != null && !isDebugger(cardPlayer) && canPlay(cardPlayer, last);
        if (playable && rule(GameRules.FORCED_PLAY)) {
            PlayContext.PlayChoices choices = AutoPlayer
                    .defaultChoices(this, cardPlayer, last, checkPlayable(cardPlayer, last, false) != null);
            currentPlayerPhase = PlayerActionPhase.DISCARD_DRAWN;
            drawnCardUid = last.uid;
            ActionReport playReport = playCard(cardPlayer, last.uid, choices);
            if (!playReport.isFail) {
                report.combineWith(playReport);
                report.state = playReport.state;
                return report;
            }
        }
        if (playable && (rule(GameRules.PLAY_DRAWN) || rule(GameRules.DRAW_TO_MATCH))) {
            currentPlayerPhase = PlayerActionPhase.DISCARD_DRAWN;
            drawnCardUid = last.uid;
            return report.drew(drawn);
        }
        advanceTurn(report);
        return report.shouldDestroyGame ? report : report.drew(drawn);
    }

    public ActionReport shoutMino(CardPlayer player) {
        ActionReport report = ActionReport.builder(this, player);
        CardPlayer realPlayer = deAmputate(player);
        if (realPlayer == null || realPlayer.eliminated)
            return report.fail(Chat.translatable("game.minopp.play.no_player"));
        if (realPlayer.hasShoutedMino) return null;
        if (realPlayer.hand.size() != 1) {
            if (isTurnTransitioning()) return report.fail(Chat.translatable("game.minopp.play.turn_transition"));
            if (!realPlayer.equals(currentPlayer()) || awaitingCutIn) {
                return report.fail(Chat.translatable("game.minopp.play.mino_shout_not_turn"));
            }
            if (realPlayer.hand.size() != 2) {
                return report.fail(Chat.translatable("game.minopp.play.mino_shout_too_early"));
            }
        }
        announceMino(realPlayer, report);
        return report;
    }

    private void announceMino(CardPlayer player, ActionReport report) {
        player.hasShoutedMino = true;
        report.sound(Mino.id("game.mino_shout"), 0);
        report.messageAll(Chat.translatable("game.minopp.play.mino_shout", player.name));
    }

    public ActionReport doubtMino(CardPlayer player, UUID targetPlayerWithoutHand) {
        ActionReport report = ActionReport.builder(this, player);
        CardPlayer srcPlayer = deAmputate(player);
        CardPlayer targetPlayer = deAmputate(targetPlayerWithoutHand);
        if (srcPlayer == null || srcPlayer.eliminated || targetPlayer == null || targetPlayer.eliminated)
            return report.fail(Chat.translatable("game.minopp.play.no_player"));
        if (players.get(currentPlayerIndex)
                .equals(targetPlayer)) {
            return report.fail(Chat.translatable("game.minopp.play.doubt_target_playing"));
        } else if (srcPlayer.equals(targetPlayer)) {
            return report.fail(Chat.translatable("game.minopp.play.doubt_target_self"));
        } else if (targetPlayer.hasShoutedMino) {
            return report.fail(Chat.translatable("game.minopp.play.doubt_target_shouted"));
        } else if (targetPlayer.hand.size() != 1) {
            return report.fail(Chat.translatable("game.minopp.play.doubt_target_hand"));
        } else {
            boolean hadDecisions = !decisions.isEmpty();
            drawCards(targetPlayer, config().getInt(GameRules.SHOUT_PENALTY), report);
            if (report.shouldDestroyGame) return report;
            if (!hadDecisions) pauseForDecision(ResumePoint.HOLD);
            targetPlayer.hasShoutedMino = true;
            report.sound(Mino.id("game.doubt_success"), 0);
            return report
                    .messageAll(Chat.translatable("game.minopp.play.doubt_success", srcPlayer.name, targetPlayer.name));
        }
    }

    private ActionReport answerDecisionInner(CardPlayer player, UUID decisionId, int[] answers, UUID target) {
        ActionReport report = ActionReport.builder(this, player);
        PendingDecision d = decisionFor(player.uuid);
        CardPlayer participant = deAmputate(player.uuid);
        if (d == null || !d.id.equals(decisionId)
                || participant == null
                || participant.eliminated
                || System.currentTimeMillis() >= d.deadline) {
            return report.fail(Chat.translatable("game.minopp.play.no_decision"));
        }
        if (answers == null || answers.length == 0 || d.type != PendingDecision.Type.CUSTOM && answers.length != 1) {
            return report.fail(Chat.translatable("game.minopp.play.invalid_target"));
        }
        int answer = answers[0];
        if (d.type == PendingDecision.Type.CUSTOM) {
            int oldAnswer = d.answer;
            UUID oldTarget = d.answerTarget;
            boolean accepted = DecisionTypes.get(d.typeId)
                    .handler()
                    .answerAll(this, d, answers, target);
            if (!accepted) {
                d.answer = oldAnswer;
                d.answerTarget = oldTarget;
                return report.fail(Chat.translatable("game.minopp.play.invalid_target"));
            }
        } else if (d.type == PendingDecision.Type.POINT_TAKEN) {
            CardPlayer selected = target == null ? null : deAmputate(target);
            if (selected == null || selected.equals(participant) || selected.eliminated) {
                return report.fail(Chat.translatable("game.minopp.play.invalid_target"));
            }
            d.answerTarget = target;
        } else if (d.type == PendingDecision.Type.ROULETTE_COLOR) {
            if (answer < 0 || answer >= CardColor.values().length || !colors().contains(CardColor.values()[answer])) {
                return report.fail(Chat.translatable("game.minopp.play.invalid_target"));
            }
            d.answer = answer;
        } else {
            if (answer != 0 && answer != 1) return report.fail(Chat.translatable("game.minopp.play.invalid_target"));
            d.answer = answer;
        }
        return resolveDecisionsIfDone(report);
    }

    private ActionReport tickDecisionsInner(long now, Predicate<UUID> isHuman) {
        if (decisions.isEmpty()) return null;
        boolean changed = false;
        for (PendingDecision d : decisions) {
            if (d.isAnswered()) continue;
            if (now >= d.deadline || !isHuman.test(d.player) && d.canAnswerAutomatically(now)) {
                answerAutomatically(d);
                changed = true;
            }
        }
        if (!changed) return null;
        return resolveDecisionsIfDone(ActionReport.builder(this, currentPlayer()));
    }

    private void answerAutomatically(PendingDecision d) {
        CardPlayer p = deAmputate(d.player);
        switch (d.type) {
            case CUSTOM -> {
                DecisionTypes.get(d.typeId)
                        .handler()
                        .answerAutomatically(this, d);
                if (!d.isAnswered())
                    throw new IllegalStateException("Automatic answer did not complete decision: " + d.typeId);
            }
            case CHALLENGE -> d.answer = BotDifficulty.forPlayer(this, p) == BotDifficulty.HIGH
                    ? challengeableHadColor ? 1 : 0
                    : p != null && p.hand.size() > 6 && random.nextFloat() < 0.35f ? 1 : 0;
            case ROULETTE_COLOR -> d.answer = (p != null ? mostCommonColor(p) : colors().get(0)).ordinal();
            case POINT_TAKEN -> {
                List<CardPlayer> others = activePlayers();
                others.removeIf(o -> o.uuid.equals(d.player));
                d.answerTarget = others.isEmpty() ? d.player
                        : others.stream()
                        .min(Comparator.comparingInt(o -> o.hand.size()))
                        .get().uuid;
            }
        }
    }

    private ActionReport resolveDecisionsIfDone(ActionReport report) {
        for (PendingDecision decision : decisions) {
            if (!decision.isAnswered()) return report.state(Chat.translatable("game.minopp.play.waiting_decision"));
        }
        List<PendingDecision> done = List.copyOf(decisions);
        DecisionTypes.Continuation continuation = decisionContinuation;
        boolean again = decisionRepeatsTurn;
        decisions.clear();
        PendingDecision first = done.get(0);
        switch (first.type) {
            case CUSTOM -> {
                DecisionTypes.get(first.typeId)
                        .handler()
                        .resolve(this, done, report);
                TargetedEffects.resume(this, report);
                if (report.shouldDestroyGame) return report;
                ActionReport end = checkEndConditions(currentPlayer(), report);
                if (end != null) return end;
                if (decisions.isEmpty()) {
                    resumeAfterDecision(report, continuation, again);
                }
            }
            case CHALLENGE -> {
                ActionReport end = resolveChallenge(first, report);
                if (end != null) return end;
            }
            case ROULETTE_COLOR -> {
                CardPlayer victim = deAmputate(first.player);
                CardColor color = CardColor.values()[Math.min(first.answer, CardColor.values().length - 1)];
                if (!colors().contains(color)) color = mostCommonColor(victim);
                int count = drawUntilColor(victim, color, report);
                currentColor = color;
                report.messageAll(
                        Chat.translatable(
                                "game.minopp.play.roulette",
                                victim.name,
                                Chat.translatable(color.langKey()),
                                count));
                currentPlayerIndex = players.indexOf(victim);
                ActionReport end = checkEndConditions(victim, report);
                if (end != null) return end;
                advanceTurn(report);
            }
            case POINT_TAKEN -> {
                Map<UUID, Integer> votes = new HashMap<>();
                for (PendingDecision d : done) {
                    if (d.answerTarget != null) votes.merge(d.answerTarget, 1, Integer::sum);
                }
                for (Map.Entry<UUID, Integer> e : votes.entrySet()) {
                    CardPlayer p = deAmputate(e.getKey());
                    if (p == null || p.eliminated) continue;
                    drawCards(p, e.getValue(), report);
                    report.messageAll(Chat.translatable("game.minopp.play.point_taken", p.name, e.getValue()));
                }
                links.clear();
                ActionReport end = checkEndConditions(currentPlayer(), report);
                if (end != null) return end;
                advanceTurn(report);
            }
        }
        if (report.state == null) report.state(Chat.translatable("game.minopp.play.decision_resolved"));
        return report;
    }

    private ActionReport resolveChallenge(PendingDecision d, ActionReport report) {
        CardPlayer victim = deAmputate(d.player);
        CardPlayer source = deAmputate(d.source);
        challengeable = null;
        if (d.answer == 1 && source != null) {
            if (challengeableHadColor) {
                report.messageAll(Chat.translatable("game.minopp.play.challenge_success", victim.name, source.name));
                int amount = pendingDraw;
                pendingDraw = 0;
                lastDrawValue = 0;
                pendingDrawSource = null;
                currentPlayerPhase = PlayerActionPhase.DISCARD_HAND;
                drawCards(source, amount, report);
                ActionReport end = checkEndConditions(victim, report);
                if (end != null) return end;
                if (currentPlayer().eliminated) advanceTurn(report);
                else pauseForDecision(ResumePoint.HOLD);
                return null;
            } else {
                report.messageAll(Chat.translatable("game.minopp.play.challenge_fail", victim.name));
                pendingDraw = addCardCounts(pendingDraw, 2);
            }
        }
        takePendingDraw(victim, report);
        ActionReport end = checkEndConditions(victim, report);
        if (end != null) return end;
        advanceTurn(report);
        return null;
    }

    public void advanceTurn(ActionReport report) {
        if (report.shouldDestroyGame || pauseForDecision(ResumePoint.ADVANCE)) return;
        resetTurnTimer();
        turnSerial++;
        awaitingCutIn = false;
        cutInTicks = -1;
        hurryTicks = -1;
        currentPlayerPhase = PlayerActionPhase.DISCARD_HAND;
        drawnCardUid = -1;
        chainNumber = -1;
        playedThisTurn = 0;
        if (pendingSpeed > 0) {
            speedLevel = Math.min(5, speedLevel + pendingSpeed);
            pendingSpeed = 0;
        }
        if (revealTurns > 0) revealTurns--;
        if (revealOneTurns > 0 && --revealOneTurns == 0) revealedOne = null;
        int previousIndex = currentPlayerIndex;
        if (forcedNext != null) {
            CardPlayer target = deAmputate(forcedNext);
            forcedNext = null;
            if (target != null && !target.eliminated) currentPlayerIndex = players.indexOf(target);
            else currentPlayerIndex = nextActiveIndex(currentPlayerIndex);
        } else if (extraTurn) {
            extraTurn = false;
            if (currentPlayer().eliminated) currentPlayerIndex = nextActiveIndex(currentPlayerIndex);
        } else {
            int active = activePlayerCount();
            int skips = active == 0 ? 0 : skipCount % active;
            for (int i = 0; i <= skips; i++) currentPlayerIndex = nextActiveIndex(currentPlayerIndex);
        }
        extraTurn = false;
        skipCount = 0;
        debugNext = -1;
        if (debug && debugHold) {
            CardPlayer me = deAmputate(debugger);
            if (me != null && !me.eliminated && players.indexOf(me) != currentPlayerIndex) {
                debugNext = currentPlayerIndex;
                // the penalty still lands on whoever would have played, so their draw can be watched
                if (pendingDraw > 0) takePendingDraw(players.get(debugNext), report);
                currentPlayerIndex = players.indexOf(me);
            }
        }
        CardPlayer current = players.get(currentPlayerIndex);

        hiddenCounts.remove(current.uuid);
        if (hurryTurns > 0) {
            hurryTurns--;
            hurryTicks = HURRY_TICKS;
        }
        if (danceOwner != null && danceOwner.equals(current.uuid)) {
            danceOwner = null;
            report.messageAll(Chat.translatable("game.minopp.play.dance_end"));
        }
        if (balloonHolder != null) {
            balloonHolder = current.uuid;
            balloonFuse--;
            if (balloonFuse <= 0) {
                balloonHolder = null;
                int penalty = config().getInt(GameRules.BALLOON_PENALTY);
                drawCards(current, penalty, report);
                GameSounds.balloonPop(report);
                report.messageAll(Chat.translatable("game.minopp.play.balloon_pop", current.name, penalty));
            }
        }

        decisionRepeatsTurn = currentPlayerIndex == previousIndex;
        beginTurnTransition(players.get(previousIndex).seat, ResumePoint.TURN_START);
        if (pauseForDecision(ResumePoint.TURN_START)) return;
    }

    private void startTurnHooks(ActionReport report, boolean again) {
        if (checkEndConditions(currentPlayer(), report) != null) return;
        if (currentPlayer().eliminated) {
            advanceTurn(report);
            return;
        }
        if (pauseForDecision(ResumePoint.TURN_START)) return;
        CardPlayer current = currentPlayer();
        GameHooks.turnStarted(this, current, report);
        if (report.shouldDestroyGame || pauseForDecision(ResumePoint.TURN_READY)) return;
        resumeTurn(report, again);
    }

    private boolean pauseForDecision(ResumePoint point) {
        if (decisions.isEmpty()) return false;
        resumePoint = point;
        return true;
    }

    private void resumeAfterDecision(ActionReport report, DecisionTypes.Continuation continuation, boolean again) {
        ResumePoint point = resumePoint;
        resumePoint = ResumePoint.NONE;
        if (currentPlayer().eliminated) {
            suspendedDraw = null;
            advanceTurn(report);
            return;
        }
        switch (point) {
            case INITIAL_TURN -> beginTurnTransition(-1, ResumePoint.INITIAL_TURN);
            case TURN_START -> {
                if (!isTurnTransitioning()) startTurnHooks(report, again);
            }
            case TURN_READY -> resumeTurn(report, again);
            case PENALTY_NEXT -> finishPenaltyTurn(report);
            case TURN_NOTICE -> announcePenaltyTurn(report);
            case DRAW -> {
                DrawProgress progress = suspendedDraw;
                suspendedDraw = null;
                CardPlayer player = progress == null ? null : deAmputate(progress.player);
                if (player == null || player.eliminated || !player.equals(currentPlayer())) {
                    startTurnHooks(report, false);
                    return;
                }
                Card last = null;
                for (Card held : player.hand)
                    if (held.uid == progress.lastUid) {
                        last = held;
                        break;
                    }
                continueDraw(player, progress.count, progress.attempts, last, progress.toMatch, report);
            }
            case ADVANCE -> advanceTurn(report);
            case HOLD -> {
            }
            case NONE -> {
                if (continuation == DecisionTypes.Continuation.RESUME_TURN) resumeTurn(report, again);
                else advanceTurn(report);
            }
        }
    }

    private void resumeTurn(ActionReport report, boolean again) {
        if (checkEndConditions(currentPlayer(), report) != null) return;
        if (currentPlayer().eliminated) {
            advanceTurn(report);
            return;
        }
        if (pauseForDecision(ResumePoint.TURN_READY)) return;
        CardPlayer current = currentPlayer();
        if (anyOtherPlayerCanCutIn()) {
            awaitingCutIn = true;
            cutInTicks = config().getInt(GameRules.JUMP_IN_SECONDS) * 20;
            return;
        }

        current.hasShoutedMino = false;
        GameSounds.turn(report, current, again, Math.max(450, report.soundTail() + 300));
        resolvePenaltyFor(current, report);
    }

    public ActionReport resolveStuckPenalty() {
        awaitingCutIn = false;
        cutInTicks = -1;
        ActionReport report = ActionReport.builder(this, currentPlayer());
        CardPlayer current = currentPlayer();
        current.hasShoutedMino = false;
        if (pendingDraw <= 0) GameSounds.turn(report, current, false, 0);
        resolvePenaltyFor(current, report);
        return report;
    }

    private void resolvePenaltyFor(CardPlayer current, ActionReport report) {
        if (pendingDraw <= 0) return;
        boolean canAnswer = current.hand.stream()
                .anyMatch(c -> canPlay(current, c));
        if (canAnswer) return;
        if (rule(GameRules.CHALLENGE) && challengeable != null && !challengeable.equals(current.uuid)) {
            decisions.add(
                    new PendingDecision(
                            PendingDecision.Type.CHALLENGE,
                            current.uuid,
                            challengeable,
                            System.currentTimeMillis() + DECISION_TIMEOUT_MS));
            return;
        }
        int penalty = takePendingDraw(current, report);
        if (checkEndConditions(current, report) != null) return;
        report.state(Chat.translatable("game.minopp.play.drew", current.name, penalty));
        finishPenaltyTurn(report);
    }

    private void finishPenaltyTurn(ActionReport report) {
        advanceTurn(report);
    }

    private void announcePenaltyTurn(ActionReport report) {
        CardPlayer current = currentPlayer();
        current.hasShoutedMino = false;
        GameSounds.turn(report, current, false, Math.max(900, report.soundTail() + 300));
    }

    private int takePendingDraw(CardPlayer victim, ActionReport report) {
        int amount = pendingDraw;
        UUID source = pendingDrawSource;
        if (source != null && victim.uuid.equals(nemesis.get(source))) {
            amount = addCardCounts(amount, 2);
            report.messageAll(Chat.translatable("game.minopp.play.nemesis_hit", victim.name));
        }
        pendingDraw = 0;
        lastDrawValue = 0;
        pendingDrawSource = null;
        challengeable = null;
        return drawCards(victim, amount, report).size();
    }

    public void skipNext(int count) {
        if (count > 0) skipCount = (int) Math.min(Integer.MAX_VALUE, (long) skipCount + count);
    }

    public void reverse() {
        if (activePlayerCount() == 2) {
            skipNext(1);
        } else {
            isAntiClockwise = !isAntiClockwise;
        }
    }

    // reveal the hand: the next player draws one card per action and wild card in it and loses the turn; seven or
    // more makes it 25 for them and 5 for everyone else
    public void finalAttack(CardPlayer player, ActionReport report) {
        player = deAmputate(player);
        if (player == null || player.eliminated) return;
        int actions = (int) player.hand.stream()
                .filter(c -> !face(c).isNumber() || face(c).isWild())
                .count();
        int from = players.indexOf(player);
        CardPlayer next = players.get(nextActiveIndex(from < 0 ? currentPlayerIndex : from));
        shownUntil.put(player.uuid, System.currentTimeMillis() + HAND_REVEAL_MS);
        report.messageAll(Chat.translatable("game.minopp.play.final_attack", player.name, actions, next.name));
        if (next.equals(player)) return;
        if (actions >= 7) {
            drawCards(next, 25, report);
            for (CardPlayer p : activePlayers()) if (!p.equals(player) && !p.equals(next)) drawCards(p, 5, report);
        } else {
            drawCards(next, actions, report);
        }
        skipNext(1);
    }

    // everyone, the player included, draws up to 24 cards
    public void suddenDeath(ActionReport report) {
        for (CardPlayer p : activePlayers()) {
            if (p.hand.size() < 24) drawCards(p, 24 - p.hand.size(), report);
        }
        report.messageAll(Chat.translatable("game.minopp.play.sudden_death"));
    }

    /**
     * The coin: {@code flip} turns it to the other side while it is still undeclared (before the holder's first
     * action); otherwise it is spent. Mercy swaps the whole hand for 7 fresh cards; No Mercy doubles the next draw
     * card played.
     */
    public ActionReport useCoin(CardPlayer player, boolean flip) {
        CardPlayer member = player == null ? null : deAmputate(player.uuid);
        if (member == null || member.eliminated) return ActionReport.builder(this, player)
                .fail(Chat.translatable("game.minopp.play.no_player"));
        try {
            return useCoinInner(member, flip);
        } finally {
            restoreDebugHand();
        }
    }

    private ActionReport useCoinInner(CardPlayer player, boolean flip) {
        ActionReport report = ActionReport.builder(this, player);
        if (!flip && isTurnTransitioning()) return report.fail(Chat.translatable("game.minopp.play.turn_transition"));
        if (!decisions.isEmpty()) return report.fail(Chat.translatable("game.minopp.play.waiting_decision"));
        if (!rule(GameRules.COINS)) return report.fail(Chat.translatable("game.minopp.coin.off"));
        boolean preview = isDebugger(player);
        if (player.coinUsed && !preview) return report.fail(Chat.translatable("game.minopp.coin.used"));
        if (flip) {
            if (player.coinLocked && !preview) return report.fail(Chat.translatable("game.minopp.coin.locked"));
            player.coinNoMercy = !player.coinNoMercy;
            report.sound(new ResourceLocation("minecraft", "random.click"), 0, 0.6f, 1.6f);
            return report.state(
                    Chat.translatable(
                            player.coinNoMercy ? "game.minopp.coin.side_no_mercy" : "game.minopp.coin.side_mercy"));
        }
        if (players.indexOf(player) != currentPlayerIndex || awaitingCutIn) {
            return report.fail(Chat.translatable("game.minopp.play.not_your_turn"));
        }
        player.coinUsed = true;
        player.coinUseSeq++;
        player.coinLocked = true;
        if (player.coinNoMercy) {
            player.coinArmed = true;
            report.sound(new ResourceLocation("minecraft", "mob.wither.shoot"), 0, 0.5f, 1.4f);
            report.messageAll(Chat.translatable("game.minopp.coin.no_mercy", player.name));
        } else {
            mercySwap(player, report);
            if (report.shouldDestroyGame) return report;
            pauseForDecision(ResumePoint.HOLD);
            report.messageAll(Chat.translatable("game.minopp.coin.mercy", player.name));
        }
        return report.state(Chat.translatable("game.minopp.coin.spent", player.name));
    }

    private void mercySwap(CardPlayer player, ActionReport report) {
        // Display the replacement hand without changing the debug hand.
        if (isDebugger(player)) {
            drawCards(player, 7, report);
            report.sound(new ResourceLocation("minecraft", "random.levelup"), 0, 0.6f, 1.2f);
            return;
        }
        discardDeck.addAll(0, player.hand);
        player.hand.clear();
        drawCards(player, 7, report);
        report.sound(new ResourceLocation("minecraft", "random.levelup"), 0, 0.6f, 1.2f);
    }

    public void giveExtraTurn() {
        extraTurn = true;
    }

    public int turnSerial;
    public boolean trapArmed;
    public int hurryTurns;
    public final Set<UUID> hiddenCounts = new HashSet<>();
    private final Map<UUID, Long> peekUntil = new HashMap<>();
    private final Map<UUID, Long> shownUntil = new HashMap<>();
    private final Object2LongMap<HandPeek> targetedPeeks = new Object2LongOpenHashMap<>();
    private long revealUntil;
    private static final long HAND_REVEAL_MS = 15_000;

    private record HandPeek(UUID viewer, UUID target) {
    }

    public boolean showsHand(CardPlayer viewer, CardPlayer holder) {
        if (viewer == null || viewer.eliminated || holder.eliminated) return false;
        long now = System.currentTimeMillis();
        return viewer.equals(holder) || isPeeking(viewer.uuid)
                || revealOneTurns > 0 && holder.uuid.equals(revealedOne)
                || shownUntil.getOrDefault(holder.uuid, 0L) > now
                || targetedPeeks.getLong(new HandPeek(viewer.uuid, holder.uuid)) > now;
    }

    public boolean isPeeking(UUID viewer) {
        if (revealTurns > 0 || revealUntil > System.currentTimeMillis()) return true;
        Long until = peekUntil.get(viewer);
        return until != null && until > System.currentTimeMillis();
    }

    private CardPlayer randomOpponent(CardPlayer player) {
        List<CardPlayer> others = activePlayers();
        others.remove(player);
        return others.isEmpty() ? null : others.get(random.nextInt(others.size()));
    }

    private void toDeckBottom(Card c) {
        c.owner = null;
        deck.add(0, c);
    }

    private boolean relay(CardPlayer player, ActionReport report) {
        if (!rule(GameRules.TEAM_RELAY) || !config().getBool(GameRules.TEAM_MODE) || player.team < 0) return false;
        CardPlayer partner = null;
        for (CardPlayer p : players) {
            if (p != player && !p.eliminated
                    && p.team == player.team
                    && p.hand.size() >= 2
                    && (partner == null || p.hand.size() > partner.hand.size())) partner = p;
        }
        if (partner == null) return false;
        int n = partner.hand.size() / 2;
        for (int i = 0; i < n; i++) {
            Card c = partner.hand.remove(random.nextInt(partner.hand.size()));
            c.owner = player.uuid;
            player.hand.add(c);
        }
        player.hasShoutedMino = false;
        partner.hasShoutedMino = false;
        report.messageAll(Chat.translatable("game.minopp.play.relay", player.name, partner.name, n));
        return true;
    }

    public void smoke(CardPlayer player, ActionReport report) {
        hiddenCounts.add(player.uuid);
        peekUntil.put(player.uuid, System.currentTimeMillis() + 8000);
        report.messageAll(Chat.translatable("game.minopp.play.smoke", player.name));
    }

    public void echo(PlayContext ctx) {
        List<Card> played = playedCards();
        if (played.isEmpty()) return;
        Card below = played.get(played.size() - 1);
        CardFace face = face(below);
        CardType type = face.type();
        if (type == CardTypes.WILD_ECHO || type.effect == null) return;
        PlayContext.PlayChoices choices = AutoPlayer.defaultChoices(this, ctx.player, below);
        if (ctx.choices.color != null) choices.color = ctx.choices.color;
        type.effect.apply(new PlayContext(this, ctx.player, below, face, choices, ctx.report));
        ctx.report.messageAll(Chat.translatable("game.minopp.play.echo", ctx.player.name, face.getDisplayName()));
    }

    public void crossfade(ActionReport report) {
        List<CardPlayer> active = activePlayers();
        int n = active.size();
        if (n < 2) return;
        int offset = n / 2;
        List<List<Card>> hands = new ArrayList<>();
        for (CardPlayer p : active) hands.add(new ArrayList<>(p.hand));
        for (int i = 0; i < n; i++) {
            CardPlayer to = active.get((i + offset) % n);
            to.hand.clear();
        }
        for (int i = 0; i < n; i++) {
            CardPlayer to = active.get((i + offset) % n);
            for (Card c : hands.get(i)) c.owner = to.uuid;
            to.hand.addAll(hands.get(i));
            to.hasShoutedMino = false;
        }
        handMoveKind = 0;
        handMoveCounter++;
        report.messageAll(Chat.translatable("game.minopp.play.crossfade"));
    }

    public void evenOut(ActionReport report) {
        List<CardPlayer> active = activePlayers();
        int min = Integer.MAX_VALUE;
        for (CardPlayer p : active) if (!p.hand.isEmpty()) min = Math.min(min, p.hand.size());
        if (min == Integer.MAX_VALUE) return;
        List<Card> returned = new ArrayList<>();
        for (CardPlayer p : active) {
            while (p.hand.size() > min) {
                Card card = p.hand.remove(random.nextInt(p.hand.size()));
                card.owner = null;
                returned.add(card);
            }
        }
        Collections.reverse(returned);
        deck.addAll(0, returned);
        report.messageAll(Chat.translatable("game.minopp.play.even_out", min));
    }

    public void surprise(CardPlayer player, ActionReport report) {
        player = deAmputate(player);
        if (player == null || player.eliminated) return;
        String key;
        switch (random.nextInt(6)) {
            case 0 -> {
                skipNext(1);
                key = "skip";
            }
            case 1 -> {
                reverse();
                key = "reverse";
            }
            case 2 -> {
                addPendingDraw(2, player);
                key = "draw2";
            }
            case 3 -> {
                for (CardPlayer p : activePlayers()) if (!p.equals(player)) drawCards(p, 1, report);
                key = "all_draw";
            }
            case 4 -> {
                CardPlayer other = randomOpponent(player);
                if (other != null) swapHands(player, other, report);
                key = "swap";
            }
            default -> {
                if (!player.hand.isEmpty()) toDeckBottom(player.hand.remove(random.nextInt(player.hand.size())));
                key = "discard";
            }
        }
        report.messageAll(
                Chat.translatable(
                        "game.minopp.play.surprise",
                        player.name,
                        Chat.translatable("game.minopp.play.surprise." + key)));
    }

    public void cardStorm(CardPlayer player, ActionReport report) {
        List<CardPlayer> others = activePlayers();
        others.remove(player);
        if (others.isEmpty()) return;
        for (int i = 0; i < 5; i++) drawCards(others.get(random.nextInt(others.size())), 1, report);
        List<CardPlayer> everyone = activePlayers();
        for (int i = 0; i < 5; i++) drawCards(everyone.get(random.nextInt(everyone.size())), 1, report);
        report.messageAll(Chat.translatable("game.minopp.play.card_storm", player.name));
    }

    public void armTrap(CardPlayer player, ActionReport report) {
        trapArmed = true;
        report.messageAll(Chat.translatable("game.minopp.play.trap_armed", player.name));
    }

    public void hurryUp(CardPlayer player, ActionReport report) {
        hurryTurns = 3;
        report.messageAll(Chat.translatable("game.minopp.play.hurry", player.name));
    }

    public void shield(CardPlayer player, ActionReport report) {
        if (pendingDraw <= 0) return;
        int blocked = pendingDraw;
        pendingDraw = 0;
        lastDrawValue = 0;
        pendingDrawSource = null;
        challengeable = null;
        giveExtraTurn();
        report.messageAll(Chat.translatable("game.minopp.play.shield", player.name, blocked));
    }

    public void trickster(CardPlayer player, CardPlayer target, ActionReport report) {
        player = deAmputate(player);
        target = deAmputate(target);
        if (player == null || target == null || player.eliminated || target.eliminated || target.equals(player)) return;
        drawCards(target, 4, report);
        if (report.shouldDestroyGame || target.eliminated) return;
        for (int i = 0; i < 2 && !target.hand.isEmpty(); i++) {
            toDeckBottom(target.hand.remove(random.nextInt(target.hand.size())));
        }
        report.messageAll(Chat.translatable("game.minopp.play.trickster", player.name, target.name));
    }

    public void surge(CardPlayer player, ActionReport report) {
        player = deAmputate(player);
        if (player == null || player.eliminated) return;
        player.hand.sort((a, b) -> Integer.compare(cardPoints(b), cardPoints(a)));
        int n = Math.min(2, player.hand.size());
        List<Card> discarded = player.hand.subList(0, n);
        discardDeck.addAll(discarded);
        discarded.clear();
        if (player.hand.size() == 1) player.hasShoutedMino = true;
        report.messageAll(Chat.translatable("game.minopp.play.surge", player.name, n));
    }

    public void teamPlay(CardPlayer player, ActionReport report) {
        if (!config().getBool(GameRules.TEAM_MODE) || player.team < 0) return;
        int idx = players.indexOf(player);
        for (int i = 1; i < players.size(); i++) {
            int j = ((idx + (isAntiClockwise ? -i : i)) % players.size() + players.size()) % players.size();
            CardPlayer p = players.get(j);
            if (!p.eliminated && p.team == player.team) {
                forcedNext = p.uuid;
                report.messageAll(Chat.translatable("game.minopp.play.team_play", player.name, p.name));
                return;
            }
        }
    }

    public void teamDraw(CardPlayer player, int amount, ActionReport report) {
        boolean teams = config().getBool(GameRules.TEAM_MODE) && player.team >= 0;
        int idx = players.indexOf(player);
        int hit = 0;
        for (int i = 1; i < players.size() && hit < 2; i++) {
            int j = ((idx + (isAntiClockwise ? -i : i)) % players.size() + players.size()) % players.size();
            CardPlayer p = players.get(j);
            if (p.eliminated || teams && p.team == player.team) continue;
            drawCards(p, amount, report);
            hit++;
        }
        CardPlayer next = nextPlayer();
        if (!teams || next.team != player.team) skipNext(1);
        report.messageAll(Chat.translatable("game.minopp.play.team_draw", player.name, amount));
    }

    private boolean hasColor(CardPlayer player, CardColor color) {
        for (Card c : player.hand) {
            CardFace f = face(c);
            if (!f.isWild() && f.color == color) return true;
        }
        return false;
    }

    private boolean hasNumber(CardPlayer player, int number) {
        for (Card c : player.hand) {
            CardFace f = face(c);
            if (f.isNumber() && !f.isWild() && f.number == number) return true;
        }
        return false;
    }

    private static final int[] BLAST = {0, 0, 0, 0, 1, 1, 2, 3, 4, 6};
    private static final int[] BLAST_ALL = {0, 0, 0, 1, 1, 2, 3};

    public void blaster(CardPlayer player, ActionReport report) {
        CardPlayer victim = nextPlayer();
        int n = BLAST[random.nextInt(BLAST.length)];
        drawCards(victim, n, report);
        skipNext(1);
        report.messageAll(Chat.translatable("game.minopp.play.blaster", victim.name, n));
    }

    public void blastAll(CardPlayer player, ActionReport report) {
        for (CardPlayer p : activePlayers()) {
            if (p.equals(player)) continue;
            int n = BLAST_ALL[random.nextInt(BLAST_ALL.length)];
            if (n > 0) drawCards(p, n, report);
            report.messageAll(Chat.translatable("game.minopp.play.blaster", p.name, n));
        }
    }

    public void gift(CardPlayer player, ActionReport report) {
        player = deAmputate(player);
        if (player == null || player.eliminated || player.hand.isEmpty()) return;
        CardPlayer receiver = nextPlayer();
        Card c = player.hand.remove(random.nextInt(player.hand.size()));
        c.owner = receiver.uuid;
        receiver.hand.add(c);
        if (receiver.hand.size() > 1) receiver.hasShoutedMino = false;
        report.messageAll(Chat.translatable("game.minopp.play.gift", player.name, receiver.name));
    }

    public void cyclone(ActionReport report) {
        List<CardPlayer> active = activePlayers();
        int size = active.size();
        if (size < 2) return;
        Card[] passed = new Card[size];
        for (int i = 0; i < size; i++) {
            List<Card> hand = active.get(i).hand;
            if (!hand.isEmpty()) passed[i] = hand.remove(random.nextInt(hand.size()));
        }
        for (int i = 0; i < size; i++) {
            if (passed[i] == null) continue;
            int to = isAntiClockwise ? (i - 1 + size) % size : (i + 1) % size;
            passed[i].owner = active.get(to).uuid;
            active.get(to).hand.add(passed[i]);
        }
        handMoveKind = 0;
        handMoveCounter++;
        report.messageAll(Chat.translatable("game.minopp.play.cyclone"));
    }

    public void steal(CardPlayer player, CardPlayer target, ActionReport report) {
        player = deAmputate(player);
        target = deAmputate(target);
        if (player == null || target == null
                || player.eliminated
                || target.eliminated
                || target.equals(player)
                || target.hand.isEmpty()) return;
        Card c = target.hand.remove(random.nextInt(target.hand.size()));
        c.owner = player.uuid;
        player.hand.add(c);
        if (player.hand.size() > 1) player.hasShoutedMino = false;
        target.hasShoutedMino = false;
        report.messageAll(Chat.translatable("game.minopp.play.thief", player.name, target.name));
    }

    public int speedLevel = 1, pendingSpeed, playedThisTurn;
    public int revealTurns;
    public final Map<UUID, UUID> nemesis = new HashMap<>();

    public void speedUp(int amount, ActionReport report) {
        pendingSpeed += amount;
        report.messageAll(Chat.translatable("game.minopp.play.speed_up", Math.min(5, speedLevel + pendingSpeed)));
    }

    public void stackNumber(CardPlayer player, ActionReport report) {
        int n = 0;
        int revealedCount = 0;
        for (int guard = 0; guard < 60 && guard < deck.size(); guard++) {
            Card c = deck.get(deck.size() - 1 - guard);
            c.owner = null;
            revealedCount++;
            CardFace f = face(c);
            if (f.isNumber() && !f.isWild()) {
                n = Math.max(0, f.number);
                break;
            }
        }
        List<Card> revealed = deck.subList(deck.size() - revealedCount, deck.size());
        discardDeck.addAll(0, revealed);
        revealed.clear();
        if (n > 0) addPendingDraw(n, player);
        report.messageAll(Chat.translatable("game.minopp.play.stack_number", player.name, n));
    }

    public void swapOne(CardPlayer player, CardPlayer target, ActionReport report) {
        player = deAmputate(player);
        target = deAmputate(target);
        if (player == null || target == null
                || player.eliminated
                || target.eliminated
                || target.equals(player)
                || target.hand.isEmpty()) return;
        Card taken = target.hand.remove(random.nextInt(target.hand.size()));
        Card give = player.hand.stream()
                .max(Comparator.comparingInt(this::cardPoints))
                .orElse(null);
        taken.owner = player.uuid;
        player.hand.add(taken);
        if (give != null) {
            player.hand.remove(give);
            give.owner = target.uuid;
            target.hand.add(give);
        }
        player.hasShoutedMino = false;
        target.hasShoutedMino = false;
        report.messageAll(Chat.translatable("game.minopp.play.swap_one", player.name, target.name));
    }

    public void refreshHand(CardPlayer player, ActionReport report) {
        player = deAmputate(player);
        if (player == null || player.eliminated) return;
        int n = player.hand.size();
        if (n == 0) return;
        List<Card> returned = new ArrayList<>(player.hand);
        for (Card card : returned) card.owner = null;
        Collections.reverse(returned);
        deck.addAll(0, returned);
        player.hand.clear();
        player.hasShoutedMino = false;
        drawCards(player, n, report);
        report.messageAll(Chat.translatable("game.minopp.play.refresh_hand", player.name, n));
    }

    public void forceTrade(CardPlayer a, CardPlayer b, ActionReport report) {
        a = deAmputate(a);
        b = deAmputate(b);
        if (a == null || b == null || a.eliminated || b.eliminated || a.equals(b)) return;
        swapHands(a, b, report);
        report.messageAll(Chat.translatable("game.minopp.play.force_trade", a.name, b.name));
    }

    public void passHands(ActionReport report) {
        rotateHands(report);
        for (CardPlayer p : players) p.hasShoutedMino = false;
        report.messageAll(Chat.translatable("game.minopp.play.pass_hands"));
    }

    private boolean turnReverses() {
        if (activePlayerCount() <= 2) return false;
        isAntiClockwise = !isAntiClockwise;
        return true;
    }

    public void reverseSkip() {
        turnReverses();
        skipNext(1);
    }

    public void reverseDraw2(CardPlayer player) {
        turnReverses();
        addPendingDraw(2, player);
    }

    public void powerReverse() {
        turnReverses();
        giveExtraTurn();
    }

    private CardPlayer drawSource(CardPlayer player) {
        if (pendingDraw <= 0 || pendingDrawSource == null || pendingDrawSource.equals(player.uuid)) return null;
        CardPlayer source = deAmputate(pendingDrawSource);
        return source == null || source.eliminated ? null : source;
    }

    public void noU(CardPlayer player, ActionReport report) {
        CardPlayer source = drawSource(player);
        if (source == null) {
            reverse();
            return;
        }
        int amount = pendingDraw;
        takePendingDraw(source, report);
        report.messageAll(Chat.translatable("game.minopp.play.no_u", player.name, source.name, amount));
    }

    public void reflectDraw(CardPlayer player, ActionReport report) {
        CardPlayer source = drawSource(player);
        if (source == null) return;
        int amount = pendingDraw;
        takePendingDraw(source, report);
        giveExtraTurn();
        report.messageAll(Chat.translatable("game.minopp.play.no_u", player.name, source.name, amount));
    }

    public void block(CardPlayer player, ActionReport report) {
        if (pendingDraw <= 0) return;
        int amount = pendingDraw;
        pendingDraw = 0;
        lastDrawValue = 0;
        pendingDrawSource = null;
        challengeable = null;
        report.messageAll(Chat.translatable("game.minopp.play.block", player.name, amount));
    }

    public void blockRebound(CardPlayer player, ActionReport report) {
        CardPlayer source = drawSource(player);
        if (source == null) return;
        int amount = addCardCounts(pendingDraw, 1);
        pendingDraw = amount;
        takePendingDraw(source, report);
        report.messageAll(Chat.translatable("game.minopp.play.no_u", player.name, source.name, amount));
    }

    public void blockDeflect(CardPlayer player, ActionReport report) {
        if (pendingDraw > 0)
            report.messageAll(Chat.translatable("game.minopp.play.deflect_on", player.name, nextPlayer().name));
    }

    public void redirect(CardPlayer player, CardPlayer target, ActionReport report) {
        if (pendingDraw <= 0 || target == null || target.equals(player)) return;
        int amount = pendingDraw;
        takePendingDraw(target, report);
        report.messageAll(Chat.translatable("game.minopp.play.redirect", player.name, target.name, amount));
    }

    public void eliminator(CardPlayer player, ActionReport report) {
        List<Card> discarded = new ArrayList<>();
        for (CardPlayer p : activePlayers()) {
            if (p.equals(player)) continue;
            p.hand.removeIf(card -> {
                if (!face(card).isWild()) return false;
                card.owner = null;
                discarded.add(card);
                return true;
            });
        }
        Collections.reverse(discarded);
        discardDeck.addAll(0, discarded);
        report.messageAll(Chat.translatable("game.minopp.play.eliminator", player.name, discarded.size()));
    }

    public void markNemesis(CardPlayer player, CardPlayer target, ActionReport report) {
        if (target == null || target.equals(player)) return;
        nemesis.put(player.uuid, target.uuid);
        report.messageAll(Chat.translatable("game.minopp.play.nemesis", player.name, target.name));
    }

    private int largestHand() {
        int max = 0;
        for (CardPlayer p : activePlayers()) max = Math.max(max, p.hand.size());
        return max;
    }

    public void matchTheMax(CardPlayer target, ActionReport report) {
        target = deAmputate(target);
        if (target == null || target.eliminated) return;
        int n = largestHand() - target.hand.size();
        if (n > 0) drawCards(target, n, report);
        report.messageAll(Chat.translatable("game.minopp.play.match_max", target.name, Math.max(0, n)));
    }

    public void misery(CardPlayer player, ActionReport report) {
        int max = largestHand();
        for (CardPlayer p : activePlayers()) {
            if (!p.equals(player) && p.hand.size() < max) drawCards(p, max - p.hand.size(), report);
        }
        report.messageAll(Chat.translatable("game.minopp.play.misery", player.name, max));
    }

    public void pullForChat(CardPlayer player, CardPlayer target, ActionReport report) {
        player = deAmputate(player);
        target = deAmputate(target);
        if (player == null || player.eliminated || target == null || target.eliminated || target.equals(player)) return;
        targetedPeeks.put(new HandPeek(player.uuid, target.uuid), System.currentTimeMillis() + 6000);
        swapOne(player, target, report);
    }

    public void gotAText(CardPlayer player, CardColor color, ActionReport report) {
        int twist = random.nextInt(4);
        report.messageAll(Chat.translatable("game.minopp.play.text." + twist, player.name));
        switch (twist) {
            case 0 -> everyoneElseDraws(player, 1, report);
            case 1 -> {
                CardPlayer other = randomOpponent(player);
                if (other != null) swapHands(player, other, report);
            }
            case 2 -> passHands(report);
            default -> colorChallenge(player, color, report);
        }
    }

    public void passColor(CardColor color, ActionReport report) {
        List<CardPlayer> active = activePlayers();
        int size = active.size();
        if (size < 2 || color == null) return;
        List<List<Card>> passed = new ArrayList<>();
        for (CardPlayer p : active) {
            List<Card> out = new ArrayList<>();
            p.hand.removeIf(card -> {
                CardFace face = face(card);
                if (face.isWild() || face.color != color) return false;
                out.add(card);
                return true;
            });
            passed.add(out);
        }
        for (int i = 0; i < size; i++) {
            CardPlayer to = active.get(isAntiClockwise ? (i - 1 + size) % size : (i + 1) % size);
            for (Card c : passed.get(i)) c.owner = to.uuid;
            to.hand.addAll(passed.get(i));
            to.hasShoutedMino = false;
        }
        handMoveKind = 0;
        handMoveCounter++;
        report.messageAll(Chat.translatable("game.minopp.play.pass_color", Chat.translatable(color.langKey())));
    }

    private boolean holdsColor(CardPlayer p, CardColor color) {
        return p.hand.stream()
                .anyMatch(c -> !face(c).isWild() && face(c).color == color);
    }

    public void trickWild(CardPlayer player, CardColor color, ActionReport report) {
        CardPlayer next = nextPlayer();
        if (color == null || next == null || next.equals(player) || holdsColor(next, color)) return;
        giveExtraTurn();
        report.messageAll(Chat.translatable("game.minopp.play.trick_wild", player.name, next.name));
    }

    public void colorChallenge(CardPlayer player, CardColor color, ActionReport report) {
        if (color == null) return;
        int others = 0, shown = 0;
        for (CardPlayer p : activePlayers()) {
            if (p.equals(player)) continue;
            others++;
            if (holdsColor(p, color)) shown++;
            else drawCards(p, 2, report);
        }
        if (others > 0 && shown == others) {
            drawCards(player, 3, report);
            report.messageAll(Chat.translatable("game.minopp.play.challenge_backfire", player.name));
        } else {
            report.messageAll(Chat.translatable("game.minopp.play.color_challenge", player.name, others - shown));
        }
    }

    public void revealHands(CardPlayer player, ActionReport report) {
        revealUntil = System.currentTimeMillis() + HAND_REVEAL_MS;
        report.messageAll(Chat.translatable("game.minopp.play.reveal_hands", player.name));
    }

    public int cardPoints(Card c) {
        CardFace f = face(c);
        return f.isNumber() && !f.isWild() ? Math.max(0, f.number) : f.type().points;
    }

    public static String formatPoints(int points) {
        return points == CardType.INFINITE_POINTS ? "∞" : Integer.toString(points);
    }

    public int handPoints(Collection<CardPlayer> losers) {
        int total = 0;
        for (CardPlayer p : losers)
            for (Card c : p.hand) {
                total = (int) Math.min(CardType.INFINITE_POINTS, (long) total + cardPoints(c));
            }
        return total;
    }

    public void addPendingDraw(int amount, CardPlayer source) {
        source = deAmputate(source);
        if (amount <= 0 || source == null || source.eliminated) return;
        pendingDraw = addCardCounts(pendingDraw, amount);
        lastDrawValue = amount;
        pendingDrawSource = source.uuid;
    }

    private static int addCardCounts(int first, int second) {
        return (int) Math.min(Integer.MAX_VALUE, (long) Math.max(0, first) + Math.max(0, second));
    }

    public void markChallengeable(CardPlayer player) {
        if (!rule(GameRules.CHALLENGE)) return;
        player = deAmputate(player);
        if (player == null || player.eliminated) return;
        challengeable = player.uuid;
        CardColor before = colorBeforePlay;
        challengeableHadColor = before != null && before != CardColor.WILD
                && player.hand.stream()
                .anyMatch(c -> face(c).color == before);
    }

    public void targetDraws(CardPlayer target, int amount, ActionReport report) {
        if (target == null) return;
        drawCards(target, amount, report);
        report.messageAll(Chat.translatable("game.minopp.play.target_draw", target.name, amount));
    }

    public void everyoneElseDraws(CardPlayer player, int amount, ActionReport report) {
        for (CardPlayer p : activePlayers()) {
            if (!p.equals(player)) drawCards(p, amount, report);
        }
    }

    public void discardAllOfColor(CardPlayer requestedPlayer, CardColor color, ActionReport report) {
        CardPlayer player = deAmputate(requestedPlayer);
        if (player == null || player.eliminated || color == null) return;
        int before = player.hand.size();
        player.hand.removeIf(card -> {
            if (face(card).color != color) return false;
            card.owner = player.uuid;
            discardDeck.add(card);
            return true;
        });
        int discarded = before - player.hand.size();
        if (discarded == 0) return;
        report.messageAll(
                Chat.translatable(
                        "game.minopp.play.discard_all",
                        player.name,
                        discarded,
                        Chat.translatable(color.langKey())));
    }

    public void startColorRoulette(CardPlayer player) {
        CardPlayer victim = nextPlayer();
        decisions.add(
                new PendingDecision(
                        PendingDecision.Type.ROULETTE_COLOR,
                        victim.uuid,
                        player.uuid,
                        System.currentTimeMillis() + DECISION_TIMEOUT_MS));
        currentPlayerIndex = players.indexOf(victim);
        deferAdvance = true;
    }

    public void nextDrawsUntilColor(CardColor color, ActionReport report) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("color", color.id());
        TargetedEffects.apply(this, currentPlayer(), List.of(nextPlayer()), "draw_color", data, report);
    }

    public int drawUntilColor(CardPlayer victim, CardColor color, ActionReport report) {
        victim = deAmputate(victim);
        if (victim == null || victim.eliminated || color == null || color.isWild()) return 0;
        int count = 0;
        long available = (long) deck.size() + playedDeck.size() + discardDeck.size();
        while (count < available && !victim.eliminated) {
            List<Card> got = drawCards(victim, 1, report);
            if (got.isEmpty()) break;
            count = addCardCounts(count, got.size());
            if (report != null && report.shouldDestroyGame) break;
            if (face(got.get(0)).color == color) break;
        }
        return count;
    }

    public void flipSides(CardPlayer player, ActionReport report) {
        if (topCard.dark == null) return;
        darkSide = !darkSide;
        Collections.reverse(deck);
        CardFace top = topFace();
        currentColor = top.isWild() ? mostCommonColor(player) : top.color;
        // A dark/light side draw card on top does not carry over a penalty
        report.messageAll(Chat.translatable(darkSide ? "game.minopp.play.flip_dark" : "game.minopp.play.flip_light"));
        handMoveKind = 2;
        handMoveCounter++;
    }

    public void togglePower(CardPlayer player, ActionReport report) {
        if (!rule(GameRules.FLEX_POWER)) return;
        player.powerOn = !player.powerOn;
        normalizePower();
    }

    public void toggleAllPower(ActionReport report) {
        if (!rule(GameRules.FLEX_POWER)) return;
        for (CardPlayer p : players) p.powerOn = !p.powerOn;
        normalizePower();
        report.messageAll(Chat.translatable("game.minopp.play.all_flip"));
    }

    private void normalizePower() {
        if (activePlayers().stream()
                .noneMatch(p -> p.powerOn)) {
            for (CardPlayer p : players) p.powerOn = true;
        }
    }

    public void startPointTaken(CardPlayer player) {
        long deadline = System.currentTimeMillis() + DECISION_TIMEOUT_MS;
        for (CardPlayer p : activePlayers()) {
            if (p.equals(player)) continue;
            decisions.add(new PendingDecision(PendingDecision.Type.POINT_TAKEN, p.uuid, player.uuid, deadline));
        }
        if (!decisions.isEmpty()) deferAdvance = true;
    }

    public void linkPlayers(CardPlayer a, CardPlayer b, ActionReport report) {
        if (a == null || b == null || a.equals(b)) return;
        links.remove(a.uuid);
        links.remove(b.uuid);
        links.values()
                .removeIf(u -> u.equals(a.uuid) || u.equals(b.uuid));
        links.put(a.uuid, b.uuid);
        links.put(b.uuid, a.uuid);
        report.messageAll(Chat.translatable("game.minopp.play.linked", a.name, b.name));
    }

    public void pileUp(CardPlayer player, ActionReport report) {
        for (int i = 0; i < 20; i++) {
            if (deck.isEmpty()) reshuffle();
            if (deck.isEmpty()) break;
            Card revealed = deck.remove(deck.size() - 1);
            revealed.owner = player.uuid;
            discardDeck.add(revealed);
            CardFace f = face(revealed);
            if (!f.isWild()) {
                currentColor = f.color;
                report.messageAll(Chat.translatable("game.minopp.play.pile_up", f.getDisplayName()));
                return;
            }
        }
    }

    public void rebound(CardPlayer player, ActionReport report) {
        if (pendingDrawSource == null || pendingDrawSource.equals(player.uuid)) return;
        CardPlayer source = deAmputate(pendingDrawSource);
        if (source == null || source.eliminated) return;
        pendingDraw = addCardCounts(pendingDraw, pendingDraw);
        pendingDrawSource = player.uuid;
        forcedNext = source.uuid;
        report.messageAll(Chat.translatable("game.minopp.play.rebound", player.name, source.name, pendingDraw));
    }

    public void startDanceFloor(CardPlayer player, ActionReport report) {
        danceOwner = player.uuid;
        report.messageAll(Chat.translatable("game.minopp.play.dance_start", player.name));
    }

    public void shuffleHands(CardPlayer player, ActionReport report) {
        List<CardPlayer> active = activePlayers();
        List<Card> pool = new ArrayList<>();
        int[] sizes = new int[active.size()];
        for (int i = 0; i < active.size(); i++) {
            sizes[i] = active.get(i).hand.size();
            pool.addAll(active.get(i).hand);
            active.get(i).hand.clear();
        }
        Collections.shuffle(pool, random);
        int k = 0;
        for (int i = 0; i < active.size(); i++) {
            CardPlayer recipient = active.get(i);
            for (int j = 0; j < sizes[i]; j++) recipient.hand.add(pool.get(k++));
            handTransferred(recipient);
        }
        handMoveKind = 1;
        handMoveCounter++;
        for (CardPlayer p : players) report.sound(Mino.id("game.hand_change"), 500, p);
        report.messageAll(Chat.translatable("game.minopp.play.hand_shuffle", player.name));
    }

    public void trial(CardPlayer player, CardColor color, ActionReport report) {
        if (color == null || color.isWild()) return;
        for (CardPlayer p : activePlayers()) {
            if (p.equals(player)) continue;
            Card match = p.hand.stream()
                    .filter(c -> face(c).color == color)
                    .findFirst()
                    .orElse(null);
            if (match != null) {
                p.hand.remove(match);
                match.owner = p.uuid;
                discardDeck.add(match);
            } else {
                drawCards(p, 1, report);
            }
        }
        report.messageAll(Chat.translatable("game.minopp.play.trial", player.name, Chat.translatable(color.langKey())));
    }

    /**
     * The last 50/50 toss, for the table animation: who took heads and tails, which face came up, and a counter.
     */
    public UUID tossHeads, tossTails;
    public boolean tossHeadsUp;
    public int tossSeq;

    public void fiftyFifty(CardPlayer player, CardPlayer first, CardPlayer second, int amount, ActionReport report) {
        if (first == null) first = nextPlayer();
        if (second == null || second.equals(first)) second = player;
        boolean headsUp = random.nextBoolean();
        // heads up means the tails player draws
        CardPlayer loser = headsUp ? second : first;
        tossHeads = first.uuid;
        tossTails = second.uuid;
        tossHeadsUp = headsUp;
        tossSeq++;
        drawCards(loser, amount, report);
        report.messageAll(Chat.translatable("game.minopp.play.fifty_fifty", loser.name, amount));
    }

    /**
     * The number a Number Sign stands for until the next card is played, or -1.
     */
    public int signNumber = -1;
    /**
     * The last die rolled, for the table animation and the HUD.
     */
    public int diceSides, diceResult, diceSeq;
    public UUID diceRoller;
    /**
     * The last Lucky Seven: whose it was and how the coin landed (or the three sevens shown).
     */
    public UUID luckyPlayer;
    public int luckyResult, luckySeq;
    public static final int LUCKY_TAILS = 0, LUCKY_HEADS = 1, LUCKY_SEVENS = 2;
    /**
     * A hand shown to everyone until play comes back around to whoever revealed it.
     */
    public UUID revealedOne;
    public int revealOneTurns;

    private int commonNumber(CardPlayer player, Card played) {
        int[] counts = new int[10];
        for (Card c : player.hand) {
            CardFace f = face(c);
            if (c != played && f.isNumber() && f.number >= 1 && f.number <= 9) counts[f.number]++;
        }
        int best = 1 + random.nextInt(9);
        for (int n = 1; n <= 9; n++) if (counts[n] > counts[best]) best = n;
        return best;
    }

    /**
     * Discards the cards the player picked; missing or invalid picks are made up with their highest-scoring cards.
     */
    public void discardPicked(CardPlayer player, CardType type, PlayContext.PlayChoices choices, ActionReport report) {
        player = deAmputate(player);
        if (player == null || player.eliminated) return;
        int need = type.pickCount(player.hand.size());
        if (need == 0) return;
        Int2ObjectOpenHashMap<Card> held = new Int2ObjectOpenHashMap<>(player.hand.size());
        for (Card card : player.hand) held.put(card.uid, card);
        IntSet selected = new IntOpenHashSet(need);
        List<Card> chosen = new ArrayList<>(need);
        for (int uid : choices.picks) {
            if (chosen.size() >= need) break;
            Card card = held.get(uid);
            if (card != null && selected.add(uid)) chosen.add(card);
        }
        if (chosen.size() < need) {
            List<Card> rest = new ArrayList<>(player.hand.size() - chosen.size());
            for (Card card : player.hand) if (!selected.contains(card.uid)) rest.add(card);
            rest.sort((a, b) -> Integer.compare(cardPoints(b), cardPoints(a)));
            for (Card c : rest) {
                if (chosen.size() >= need) break;
                chosen.add(c);
                selected.add(c.uid);
            }
        }
        player.hand.removeIf(c -> selected.contains(c.uid));
        discardDeck.addAll(chosen);
        if (player.hand.size() == 1) player.hasShoutedMino = true;
        report.messageAll(Chat.translatable("game.minopp.play.discarded", player.name, chosen.size()));
    }

    public void numberSign(CardPlayer player, int number, boolean colorless, ActionReport report) {
        signNumber = Math.max(1, Math.min(9, number));
        if (colorless) currentColor = CardColor.COLORLESS;
        report.messageAll(Chat.translatable("game.minopp.play.number_sign", player.name, signNumber));
    }

    public void joker(CardPlayer player, ActionReport report) {
        currentColor = CardColor.WILD;
        report.messageAll(Chat.translatable("game.minopp.play.joker", player.name));
    }

    public void timesTwo(CardPlayer player, ActionReport report) {
        CardPlayer victim = nextPlayer();
        if (victim.equals(player)) return;
        int n = Math.max(1, victim.hand.size());
        TargetedEffects.draw(this, player, List.of(victim), n, true, report);
        report.messageAll(Chat.translatable("game.minopp.play.times_two", victim.name, n));
    }

    public void rollDice(CardPlayer player, int sides, ActionReport report) {
        CardPlayer victim = nextPlayer();
        int roll = 1 + random.nextInt(sides);
        diceSides = sides;
        diceResult = roll;
        diceRoller = victim.uuid;
        diceSeq++;
        if (!victim.equals(player)) {
            TargetedEffects.draw(this, player, List.of(victim), roll, true, report);
        }
        report.messageAll(Chat.translatable("game.minopp.play.dice", victim.name, sides, roll));
    }

    public void revealOne(CardPlayer player, CardPlayer target, ActionReport report) {
        if (target == null) return;
        shownUntil.put(target.uuid, System.currentTimeMillis() + HAND_REVEAL_MS);
        report.messageAll(Chat.translatable("game.minopp.play.reveal_one", player.name, target.name));
    }

    public void recycle(CardPlayer player, CardPlayer target, ActionReport report) {
        CardDecisions.recycle(this, player, target);
    }

    /**
     * Three sevens guarantee a discard choice; otherwise the coin decides between discarding and drawing seven.
     */
    public void luckySeven(CardPlayer player, ActionReport report) {
        player = deAmputate(player);
        if (player == null || player.eliminated) return;
        long sevens = player.hand.stream()
                .filter(c -> {
                    CardFace f = face(c);
                    return f.isNumber() && f.number == 7;
                })
                .count();
        luckyPlayer = player.uuid;
        luckySeq++;
        if (sevens >= 3 || random.nextBoolean()) {
            luckyResult = sevens >= 3 ? LUCKY_SEVENS : LUCKY_HEADS;
            CardDecisions.discard(this, player, 7);
        } else {
            luckyResult = LUCKY_TAILS;
            drawCards(player, 7, report);
            report.messageAll(Chat.translatable("game.minopp.play.lucky_lose", player.name));
        }
    }

    public void attachBalloon(CardPlayer player, ActionReport report) {
        balloonHolder = player.uuid;
        balloonFuse = 3 + random.nextInt(6);
        report.messageAll(Chat.translatable("game.minopp.play.balloon", player.name));
    }

    public void swapHands(CardPlayer initiator, CardPlayer target, ActionReport report) {
        initiator = deAmputate(initiator);
        target = deAmputate(target);
        if (initiator == null || target == null
                || initiator.eliminated
                || target.eliminated
                || initiator.equals(target)) return;
        List<Card> a = new ArrayList<>(initiator.hand);
        initiator.hand.clear();
        initiator.hand.addAll(target.hand);
        target.hand.clear();
        target.hand.addAll(a);
        handTransferred(initiator);
        handTransferred(target);
        lastSwapFromUuid = initiator.uuid;
        lastSwapToUuid = target.uuid;
        handMoveKind = 7;
        handMoveCounter++;
    }

    public void swapHands(CardPlayer initiator, CardPlayer target) {
        swapHands(initiator, target, null);
    }

    private void rotateHands(ActionReport report) {
        List<CardPlayer> active = activePlayers();
        int size = active.size();
        if (size <= 1) return;
        List<List<Card>> oldHands = new ArrayList<>();
        for (CardPlayer p : active) {
            oldHands.add(new ArrayList<>(p.hand));
            p.hand.clear();
        }
        for (int i = 0; i < size; i++) {
            int to = isAntiClockwise ? (i - 1 + size) % size : (i + 1) % size;
            active.get(to).hand.addAll(oldHands.get(i));
            handTransferred(active.get(to));
        }
        handMoveKind = 0;
        handMoveCounter++;
    }

    private static void handTransferred(CardPlayer player) {
        for (Card card : player.hand) card.owner = player.uuid;
        player.hasShoutedMino = false;
    }

    public void doDiscardCard(CardPlayer requestedPlayer, Card requestedCard, ActionReport report) {
        Objects.requireNonNull(report, "report");
        if (report.shouldDestroyGame || requestedCard == null) return;
        CardPlayer player = deAmputate(requestedPlayer);
        if (player == null || player.eliminated) return;
        Card card = heldCard(player, requestedCard.uid);
        if (card == null || topCard != null && card.uid == topCard.uid) return;
        if (debug && !separateDiscardPile) {
            for (String required : TableConfig.rulesForCard(face(card).typeId)) {
                if (GameRules.DISCARD_PILE.equals(required)) {
                    setDebugRule(GameRules.get(required), true);
                    break;
                }
            }
        }
        signNumber = -1;
        if (topCard != null) playedCards().add(topCard);
        topCard = card;
        card.owner = player.uuid;
        player.hand.remove(card);
        report.sound(GameSounds.PLAY, 0);
    }

    private void reshuffle() {
        List<Card> available = separateDiscardPile && !playedDeck.isEmpty() ? playedDeck : discardDeck;
        if (available.isEmpty()) return;
        Collections.shuffle(available, random);
        deck.addAll(0, available);
        available.clear();
    }

    private static AutoPlayer timeoutPlayer() {
        AutoPlayer player = new AutoPlayer();
        player.aiForgetChance = 0;
        return player;
    }

    private int turnTimeLimitTicks() {
        return GameRules.get(GameRules.TURN_TIME_LIMIT)
                .clamp(config().getInt(GameRules.TURN_TIME_LIMIT)) * 20;
    }

    private void resetTurnTimer() {
        int limit = turnTimeLimitTicks();
        turnTimeTicks = limit == 0 ? -1 : limit;
        turnTimeSnapshot = System.nanoTime();
        automaticDrawPlayer = null;
    }

    /**
     * Returns the room play countdown, or -1 when disabled or paused; clients estimate between snapshots.
     */
    public int turnSecondsRemaining() {
        int limit = turnTimeLimitTicks();
        if (limit == 0 || awaitingCutIn || !decisions.isEmpty() || isTurnTransitioning()) return -1;
        int remaining = turnTimeTicks < 0 ? limit : Math.min(turnTimeTicks, limit);
        if (tableEntity != null && tableEntity.getWorld() != null && tableEntity.getWorld().isRemote) {
            long elapsed = Math.max(0, (System.nanoTime() - turnTimeSnapshot) / 50_000_000L);
            remaining -= (int) Math.min(remaining, elapsed);
        }
        return (remaining + 19) / 20;
    }

    private ActionReport playAfterTimeout() {
        CardPlayer player = currentPlayer();
        int serial = turnSerial;
        resetTurnTimer();
        ActionReport report = TIMEOUT_PLAYER.playAtGame(this, player, null);
        if (!report.isFail && !report.shouldDestroyGame
                && currentPlayer().equals(player)
                && serial == turnSerial
                && (suspendedDraw != null || currentPlayerPhase == PlayerActionPhase.DISCARD_DRAWN)) {
            automaticDrawPlayer = player.uuid;
        }
        return report;
    }

    /**
     * Advances persisted turn timers once per server tick. Decisions and jump-in windows pause the room timer.
     */
    public ActionReport tickTurnTimers() {
        long now = System.currentTimeMillis();
        boolean expired = revealUntil > 0 && revealUntil <= now;
        if (expired) revealUntil = 0;
        expired |= peekUntil.values()
                .removeIf(until -> until <= now);
        expired |= shownUntil.values()
                .removeIf(until -> until <= now);
        expired |= targetedPeeks.values()
                .removeIf((Long until) -> until <= now);
        ActionReport report = tickActionTimers();
        return report != null || !expired ? report : ActionReport.builder(this, currentPlayer());
    }

    private ActionReport tickActionTimers() {
        if (!decisions.isEmpty()) return null;
        if (isTurnTransitioning()) {
            turnTransition = turnTransition.advance();
            if (tableEntity != null) tableEntity.markDirty();
            if (turnTransition.remainingTicks() > 0) return null;
            ResumePoint continuation = transitionResume;
            transitionResume = ResumePoint.NONE;
            resetTurnTimer();
            ActionReport report = ActionReport.builder(this, currentPlayer());
            if (continuation == ResumePoint.INITIAL_TURN) startInitialTurn(report);
            else startTurnHooks(report, decisionRepeatsTurn);
            return report;
        }
        int limit = turnTimeLimitTicks();
        if ((awaitingCutIn || hurryTicks >= 0 || limit > 0) && tableEntity != null) tableEntity.markDirty();
        if (awaitingCutIn) {
            if (cutInTicks < 0) cutInTicks = config().getInt(GameRules.JUMP_IN_SECONDS) * 20;
            return --cutInTicks <= 0 ? resolveStuckPenalty() : null;
        }
        if (automaticDrawPlayer != null) {
            boolean finishDraw = automaticDrawPlayer.equals(currentPlayer().uuid)
                    && currentPlayerPhase == PlayerActionPhase.DISCARD_DRAWN;
            automaticDrawPlayer = null;
            if (finishDraw) return playAfterTimeout();
        }
        if (hurryTicks >= 0 && --hurryTicks <= 0) return hurryTimeout();
        if (limit == 0) return null;
        if (turnTimeTicks < 0 || turnTimeTicks > limit) turnTimeTicks = limit;
        if (--turnTimeTicks > 0) return null;
        ActionReport report = playAfterTimeout();
        report.messageAll(Chat.translatable("game.minopp.play.turn_timeout"));
        return report;
    }

    private ActionReport hurryTimeout() {
        hurryTicks = -1;
        CardPlayer late = currentPlayer();
        ActionReport report = ActionReport.builder(this, late);
        drawCards(late, 1, report);
        report.messageAll(Chat.translatable("game.minopp.play.too_slow", late.name));
        ActionReport end = checkEndConditions(late, report);
        if (end == null) advanceTurn(report);
        return end != null ? end : report;
    }

    public static final int HURRY_TICKS = 6 * 20;

    public List<Card> drawCards(CardPlayer cardPlayer, int count, ActionReport report) {
        if (count <= 0 || report != null && report.shouldDestroyGame) return List.of();
        cardPlayer = deAmputate(cardPlayer);
        if (cardPlayer == null || cardPlayer.eliminated) return List.of();
        if (trapArmed && count > 0) {
            trapArmed = false;
            count = addCardCounts(count, 3);
            if (report != null) {
                report.messageAll(Chat.translatable("game.minopp.play.trap_sprung", cardPlayer.name));
                report.sound(new ResourceLocation("minecraft", "random.explode"), 0, 0.4f, 1.3f);
            }
        }
        List<Card> drawn = drawCardsRaw(cardPlayer, count, report);
        if (report != null && report.shouldDestroyGame) return drawn;
        UUID partner = links.get(cardPlayer.uuid);
        if (partner != null && !drawn.isEmpty()) {
            CardPlayer p = deAmputate(partner);
            if (p != null && !p.eliminated) drawCardsRaw(p, drawn.size(), report);
        }
        return drawn;
    }

    private List<Card> drawCardsRaw(CardPlayer cardPlayer, int count, ActionReport report) {
        if (count <= 0) return List.of();
        if (deck.isEmpty()) reshuffle();
        if (deck.isEmpty()) return List.of();
        List<Card> drawn = new ArrayList<>(Math.min(count, deck.size()));
        if (isDebugger(cardPlayer)) {
            int shown = Math.min(count, deck.size());
            for (int i = 0; i < shown; i++) {
                Card card = deck.get(deck.size() - 1 - i);
                card.owner = cardPlayer.uuid;
                drawn.add(card);
            }
            if (shown > 0) Collections.rotate(deck, shown);
            debugDrawn.addAll(drawn);
            debugDrawSeq += shown;
            if (debugDrawn.size() > 12) debugDrawn.subList(0, debugDrawn.size() - 12)
                    .clear();
        } else {
            for (int i = 0; i < count; i++) {
                if (deck.isEmpty()) reshuffle();
                if (deck.isEmpty()) break;
                Card card = deck.remove(deck.size() - 1);
                card.owner = cardPlayer.uuid;
                drawn.add(card);
                cardPlayer.hand.add(card);
            }
        }
        GameSounds.draws(report, drawn.size(), 0);
        if (!drawn.isEmpty() && cardPlayer.hand.size() > 1) cardPlayer.hasShoutedMino = false;
        GameHooks.drawn(this, cardPlayer, drawn, report);
        return drawn;
    }

    public boolean doDrawCard(CardPlayer cardPlayer, int drawCount, ActionReport report) {
        return drawCount >= 0 && drawCards(cardPlayer, drawCount, report).size() >= drawCount;
    }

    private void applyMercy(ActionReport report) {
        if (!rule(GameRules.MERCY)) return;
        int limit = config().getInt(GameRules.MERCY_LIMIT);
        for (CardPlayer p : players) {
            if (report.shouldDestroyGame) return;
            if (p.eliminated || p.hand.size() < limit || isDebugger(p)) continue;
            if (rule(GameRules.COINS) && !p.coinUsed && !p.coinNoMercy) {
                // an unspent Mercy coin saves its holder from being knocked out
                p.coinUsed = true;
                p.coinUseSeq++;
                p.coinLocked = true;
                mercySwap(p, report);
                report.messageAll(Chat.translatable("game.minopp.coin.saved", p.name));
                continue;
            }
            removeEliminatedSkips(players.indexOf(p));
            p.eliminated = true;
            discardDeck.addAll(0, p.hand);
            p.hand.clear();
            links.remove(p.uuid);
            links.values()
                    .removeIf(u -> u.equals(p.uuid));
            report.messageAll(Chat.translatable("game.minopp.play.mercy", p.name, limit));
            GameSounds.elimination(report);
        }
    }

    private void removeEliminatedSkips(int eliminatedIndex) {
        if (skipCount <= 0 || extraTurn || forcedNext != null) return;
        int active = activePlayerCount();
        int index = currentPlayerIndex;
        for (int distance = 1; distance <= active && distance <= skipCount; distance++) {
            index = nextActiveIndex(index);
            if (index == eliminatedIndex) {
                skipCount -= 1 + (skipCount - distance) / active;
                return;
            }
        }
    }

    public List<CardColor> colors() {
        return config().colors(darkSide);
    }

    public CardColor mostCommonColor(CardPlayer player) {
        List<CardColor> colors = colors();
        int[] counts = new int[CardColor.values().length];
        for (Card c : player.hand) counts[face(c).color.ordinal()]++;
        CardColor best = colors.get(random.nextInt(colors.size()));
        for (CardColor c : colors) if (counts[c.ordinal()] > counts[best.ordinal()]) best = c;
        return best;
    }

    public PendingDecision decisionFor(UUID uuid) {
        for (PendingDecision d : decisions) if (d.player.equals(uuid) && !d.isAnswered()) return d;
        return null;
    }

    /**
     * Opens a batch of one custom decision type and defers advancement until every participant has answered.
     */
    public void openDecisions(List<PendingDecision> batch) {
        openDecisions(batch, DecisionTypes.Continuation.ADVANCE_TURN);
    }

    /**
     * Selects the continuation when the engine has no pending draw or turn stage to resume.
     * Recorded engine stages take precedence and survive chained decisions and saves.
     */
    public void openDecisions(List<PendingDecision> batch, DecisionTypes.Continuation continuation) {
        if (continuation == null) throw new IllegalArgumentException("Decision continuation cannot be null");
        if (batch.isEmpty()) throw new IllegalArgumentException("Decision batch cannot be empty");
        if (!decisions.isEmpty()) throw new IllegalStateException("Another decision batch is already pending");
        String typeId = batch.get(0).typeId;
        Set<UUID> participants = new HashSet<>();
        for (PendingDecision decision : batch) {
            CardPlayer player = deAmputate(decision.player);
            if (decision.type != PendingDecision.Type.CUSTOM || !typeId.equals(decision.typeId)
                    || player == null
                    || player.eliminated
                    || decision.isAnswered()
                    || !participants.add(decision.player)) {
                throw new IllegalArgumentException("Invalid custom decision batch");
            }
            DecisionTypes.get(typeId);
        }
        decisions.addAll(batch);
        decisionContinuation = continuation;
        deferAdvance = true;
    }

    public CardPlayer deAmputate(CardPlayer playerWithoutHand) {
        for (CardPlayer player : players) if (player.equals(playerWithoutHand)) return player;
        return null;
    }

    public CardPlayer deAmputate(UUID uuid) {
        if (uuid == null) return null;
        for (CardPlayer player : players) if (player.uuid.equals(uuid)) return player;
        return null;
    }

    public enum PlayerActionPhase {
        DISCARD_HAND,
        DISCARD_DRAWN,
        CHAIN,
        BRING,
        SPEED,
        FAST,
    }

    private static List<Card> readCards(NBTTagList list) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < list.tagCount(); i++) cards.add(Card.fromTag(list.getCompoundTagAt(i)));
        return cards;
    }

    private static NBTTagList writeCards(List<Card> cards) {
        NBTTagList list = new NBTTagList();
        for (Card card : cards) list.appendTag(card.toTag());
        return list;
    }

    private static void readDeadlines(NBTTagList list, Map<UUID, Long> deadlines) {
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            if (NbtUtil.hasUUID(entry, "player"))
                deadlines.put(NbtUtil.getUUID(entry, "player"), entry.getLong("until"));
        }
    }

    private static NBTTagList writeDeadlines(Map<UUID, Long> deadlines) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<UUID, Long> entry : deadlines.entrySet()) {
            NBTTagCompound tag = new NBTTagCompound();
            NbtUtil.putUUID(tag, "player", entry.getKey());
            tag.setLong("until", entry.getValue());
            list.appendTag(tag);
        }
        return list;
    }

    public CardGame(NBTTagCompound tag) {
        revealUntil = tag.getLong("revealUntil");
        readDeadlines(tag.getTagList("peekUntil", 10), peekUntil);
        readDeadlines(tag.getTagList("shownUntil", 10), shownUntil);
        NBTTagList peeks = tag.getTagList("targetedPeeks", 10);
        long now = System.currentTimeMillis();
        for (int i = 0; i < peeks.tagCount(); i++) {
            NBTTagCompound peek = peeks.getCompoundTagAt(i);
            if (NbtUtil.hasUUID(peek, "viewer") && NbtUtil.hasUUID(peek, "target") && peek.getLong("until") > now) {
                targetedPeeks.put(
                        new HandPeek(NbtUtil.getUUID(peek, "viewer"), NbtUtil.getUUID(peek, "target")),
                        peek.getLong("until"));
            }
        }
        if (tag.hasKey("resumePoint")) resumePoint = ResumePoint.valueOf(tag.getString("resumePoint"));
        if (tag.hasKey("turnTransition", 10))
            turnTransition = TurnTransitionNbt.read(tag.getCompoundTag("turnTransition"));
        if (turnTransition != null && tag.hasKey("transitionResume"))
            transitionResume = ResumePoint.valueOf(tag.getString("transitionResume"));
        if (tag.hasKey("suspendedDraw", 10)) {
            NBTTagCompound draw = tag.getCompoundTag("suspendedDraw");
            suspendedDraw = new DrawProgress(
                    NbtUtil.getUUID(draw, "player"),
                    Math.max(0, draw.getInteger("count")),
                    Math.max(0, draw.hasKey("attempts") ? draw.getInteger("attempts") : draw.getInteger("count")),
                    draw.getInteger("lastUid"),
                    draw.getBoolean("toMatch"));
        }
        skipCount = Math.max(0, tag.getInteger("skipCount"));
        extraTurn = tag.getBoolean("extraTurn");
        cutInTicks = tag.hasKey("cutInTicks") ? tag.getInteger("cutInTicks") : -1;
        hurryTicks = tag.hasKey("hurryTicks") ? tag.getInteger("hurryTicks") : -1;
        turnTimeTicks = tag.hasKey("turnTimeTicks") ? Math.max(-1, tag.getInteger("turnTimeTicks")) : -1;
        if (NbtUtil.hasUUID(tag, "automaticDrawPlayer"))
            automaticDrawPlayer = NbtUtil.getUUID(tag, "automaticDrawPlayer");
        decisionRepeatsTurn = tag.getBoolean("decisionRepeatsTurn");
        extensionData = (NBTTagCompound) tag.getCompoundTag("extensions")
                .copy();
        if (tag.hasKey("decisionContinuation")) {
            decisionContinuation = DecisionTypes.Continuation.valueOf(tag.getString("decisionContinuation"));
        }
        currentPlayerIndex = tag.getInteger("currentPlayer");
        pendingDraw = Math.max(0, tag.getInteger("pendingDraw"));
        lastDrawValue = Math.max(0, tag.getInteger("lastDrawValue"));
        pendingDrawSource = NbtUtil.hasUUID(tag, "pendingDrawSource") ? NbtUtil.getUUID(tag, "pendingDrawSource")
                : null;
        awaitingCutIn = tag.getBoolean("awaitingCutIn");
        try {
            currentPlayerPhase = PlayerActionPhase.valueOf(tag.getString("currentPlayerPhase"));
        } catch (IllegalArgumentException e) {
            currentPlayerPhase = PlayerActionPhase.DISCARD_HAND;
        }
        drawnCardUid = tag.hasKey("drawnCard") ? tag.getInteger("drawnCard") : -1;
        chainNumber = tag.hasKey("chainNumber") ? tag.getInteger("chainNumber") : -1;
        turnSerial = tag.getInteger("turnSerial");
        trapArmed = tag.getBoolean("trapArmed");
        hurryTurns = tag.getInteger("hurryTurns");
        if (tag.hasKey("gameId")) id = tag.getLong("gameId");
        tossHeads = NbtUtil.hasUUID(tag, "tossHeads") ? NbtUtil.getUUID(tag, "tossHeads") : null;
        tossTails = NbtUtil.hasUUID(tag, "tossTails") ? NbtUtil.getUUID(tag, "tossTails") : null;
        tossHeadsUp = tag.getBoolean("tossHeadsUp");
        tossSeq = tag.getInteger("tossSeq");
        signNumber = tag.hasKey("signNumber") ? tag.getInteger("signNumber") : -1;
        diceSides = tag.getInteger("diceSides");
        diceResult = tag.getInteger("diceResult");
        diceSeq = tag.getInteger("diceSeq");
        diceRoller = NbtUtil.hasUUID(tag, "diceRoller") ? NbtUtil.getUUID(tag, "diceRoller") : null;
        luckyPlayer = NbtUtil.hasUUID(tag, "luckyPlayer") ? NbtUtil.getUUID(tag, "luckyPlayer") : null;
        luckyResult = tag.getInteger("luckyResult");
        luckySeq = tag.getInteger("luckySeq");
        revealedOne = NbtUtil.hasUUID(tag, "revealedOne") ? NbtUtil.getUUID(tag, "revealedOne") : null;
        revealOneTurns = tag.getInteger("revealOneTurns");
        debug = tag.getBoolean("debug");
        debugHold = tag.getBoolean("debugHold");
        debugNext = tag.hasKey("debugNext") ? tag.getInteger("debugNext") : -1;
        debugger = NbtUtil.hasUUID(tag, "debugger") ? NbtUtil.getUUID(tag, "debugger") : null;
        debugDrawSeq = tag.getInteger("debugDrawSeq");
        debugShoutSeq = tag.getInteger("debugShoutSeq");
        debugShoutBy = NbtUtil.hasUUID(tag, "debugShoutBy") ? NbtUtil.getUUID(tag, "debugShoutBy") : null;
        debugUid = Math.max(2_000_000, tag.getInteger("debugUid"));
        debugSide = tag.getBoolean("debugSide");
        debugDrawn.clear();
        NBTTagList drawnTag = tag.getTagList("debugDrawn", 10);
        for (int i = 0; i < drawnTag.tagCount(); i++) debugDrawn.add(Card.fromTag(drawnTag.getCompoundTagAt(i)));
        debugHand.clear();
        NBTTagList debugHandTag = tag.getTagList("debugHand", 10);
        for (int i = 0; i < debugHandTag.tagCount(); i++) debugHand.add(Card.fromTag(debugHandTag.getCompoundTagAt(i)));
        speedLevel = Math.max(1, tag.getInteger("speedLevel"));
        pendingSpeed = tag.getInteger("pendingSpeed");
        playedThisTurn = tag.getInteger("playedThisTurn");
        revealTurns = tag.getInteger("revealTurns");
        nemesis.clear();
        NBTTagList nemesisTag = tag.getTagList("nemesis", 10);
        for (int i = 0; i < nemesisTag.tagCount(); i++) {
            NBTTagCompound l = nemesisTag.getCompoundTagAt(i);
            nemesis.put(NbtUtil.getUUID(l, "a"), NbtUtil.getUUID(l, "b"));
        }
        hiddenCounts.clear();
        NBTTagList hidden = tag.getTagList("hiddenCounts", 8);
        for (int i = 0; i < hidden.tagCount(); i++) {
            try {
                hiddenCounts.add(UUID.fromString(hidden.getStringTagAt(i)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        isAntiClockwise = tag.getBoolean("isAntiClockwise");
        deck = readCards(tag.getTagList("deck", 10));
        discardDeck = readCards(tag.getTagList("discardDeck", 10));
        playedDeck.addAll(readCards(tag.getTagList("playedDeck", 10)));
        separateDiscardPile = tag.getBoolean("separateDiscardPile");
        topCard = Card.fromTag(tag.getCompoundTag("topCard"));
        CardColor color = CardColor.byId(tag.getString("color"));
        currentColor = color == null ? CardColor.WILD : color;
        darkSide = tag.getBoolean("darkSide");
        players = new ArrayList<>();
        NBTTagList playersTag = tag.getTagList("players", 10);
        for (int i = 0; i < playersTag.tagCount(); i++) players.add(new CardPlayer(playersTag.getCompoundTagAt(i)));
        lastSwapFromUuid = NbtUtil.hasUUID(tag, "lastSwapFrom") ? NbtUtil.getUUID(tag, "lastSwapFrom") : null;
        lastSwapToUuid = NbtUtil.hasUUID(tag, "lastSwapTo") ? NbtUtil.getUUID(tag, "lastSwapTo") : null;
        handMoveCounter = tag.getInteger("handMove");
        handMoveKind = tag.getInteger("handMoveKind");
        challengeable = NbtUtil.hasUUID(tag, "challengeable") ? NbtUtil.getUUID(tag, "challengeable") : null;
        challengeableHadColor = tag.getBoolean("challengeableHadColor");
        NBTTagList decisionsTag = tag.getTagList("decisions", 10);
        for (int i = 0; i < decisionsTag.tagCount(); i++)
            decisions.add(PendingDecision.fromTag(decisionsTag.getCompoundTagAt(i)));
        NBTTagList linksTag = tag.getTagList("links", 10);
        for (int i = 0; i < linksTag.tagCount(); i++) {
            NBTTagCompound l = linksTag.getCompoundTagAt(i);
            links.put(NbtUtil.getUUID(l, "a"), NbtUtil.getUUID(l, "b"));
        }
        danceOwner = NbtUtil.hasUUID(tag, "danceOwner") ? NbtUtil.getUUID(tag, "danceOwner") : null;
        balloonHolder = NbtUtil.hasUUID(tag, "balloonHolder") ? NbtUtil.getUUID(tag, "balloonHolder") : null;
        balloonFuse = tag.getInteger("balloonFuse");
        forcedNext = NbtUtil.hasUUID(tag, "forcedNext") ? NbtUtil.getUUID(tag, "forcedNext") : null;
    }

    public NBTTagCompound toTag() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("resumePoint", resumePoint.name());
        if (suspendedDraw != null) {
            NBTTagCompound draw = new NBTTagCompound();
            NbtUtil.putUUID(draw, "player", suspendedDraw.player);
            draw.setInteger("count", suspendedDraw.count);
            draw.setInteger("attempts", suspendedDraw.attempts);
            draw.setInteger("lastUid", suspendedDraw.lastUid);
            draw.setBoolean("toMatch", suspendedDraw.toMatch);
            tag.setTag("suspendedDraw", draw);
        }
        tag.setInteger("skipCount", skipCount);
        tag.setBoolean("extraTurn", extraTurn);
        tag.setInteger("cutInTicks", cutInTicks);
        tag.setInteger("hurryTicks", hurryTicks);
        tag.setInteger("turnTimeTicks", turnTimeTicks);
        if (turnTransition != null) tag.setTag("turnTransition", TurnTransitionNbt.write(turnTransition));
        if (isTurnTransitioning()) tag.setString("transitionResume", transitionResume.name());
        tag.setBoolean("decisionRepeatsTurn", decisionRepeatsTurn);
        if (automaticDrawPlayer != null) NbtUtil.putUUID(tag, "automaticDrawPlayer", automaticDrawPlayer);
        tag.setTag("extensions", extensionData.copy());
        if (!decisions.isEmpty()) {
            tag.setString("decisionContinuation", decisionContinuation.name());
        }
        tag.setInteger("currentPlayer", currentPlayerIndex);
        tag.setInteger("pendingDraw", pendingDraw);
        tag.setInteger("lastDrawValue", lastDrawValue);
        if (pendingDrawSource != null) NbtUtil.putUUID(tag, "pendingDrawSource", pendingDrawSource);
        tag.setBoolean("awaitingCutIn", awaitingCutIn);
        tag.setString("currentPlayerPhase", currentPlayerPhase.name());
        tag.setInteger("drawnCard", drawnCardUid);
        tag.setInteger("chainNumber", chainNumber);
        tag.setInteger("turnSerial", turnSerial);
        tag.setBoolean("trapArmed", trapArmed);
        tag.setInteger("hurryTurns", hurryTurns);
        tag.setLong("gameId", id);
        if (tossHeads != null) NbtUtil.putUUID(tag, "tossHeads", tossHeads);
        if (tossTails != null) NbtUtil.putUUID(tag, "tossTails", tossTails);
        tag.setBoolean("tossHeadsUp", tossHeadsUp);
        tag.setInteger("tossSeq", tossSeq);
        tag.setInteger("signNumber", signNumber);
        tag.setInteger("diceSides", diceSides);
        tag.setInteger("diceResult", diceResult);
        tag.setInteger("diceSeq", diceSeq);
        if (diceRoller != null) NbtUtil.putUUID(tag, "diceRoller", diceRoller);
        if (luckyPlayer != null) NbtUtil.putUUID(tag, "luckyPlayer", luckyPlayer);
        tag.setInteger("luckyResult", luckyResult);
        tag.setInteger("luckySeq", luckySeq);
        if (revealedOne != null) NbtUtil.putUUID(tag, "revealedOne", revealedOne);
        tag.setInteger("revealOneTurns", revealOneTurns);
        if (debug) {
            tag.setBoolean("debug", true);
            tag.setBoolean("debugHold", debugHold);
            tag.setInteger("debugNext", debugNext);
            if (debugger != null) NbtUtil.putUUID(tag, "debugger", debugger);
            tag.setInteger("debugDrawSeq", debugDrawSeq);
            tag.setInteger("debugShoutSeq", debugShoutSeq);
            if (debugShoutBy != null) NbtUtil.putUUID(tag, "debugShoutBy", debugShoutBy);
            tag.setInteger("debugUid", debugUid);
            tag.setBoolean("debugSide", debugSide);
            NBTTagList drawnTag = new NBTTagList();
            for (Card c : debugDrawn) drawnTag.appendTag(c.toTag());
            tag.setTag("debugDrawn", drawnTag);
            NBTTagList debugHandTag = new NBTTagList();
            for (Card c : debugHand) debugHandTag.appendTag(c.toTag());
            tag.setTag("debugHand", debugHandTag);
        }
        tag.setInteger("speedLevel", speedLevel);
        tag.setInteger("pendingSpeed", pendingSpeed);
        tag.setInteger("playedThisTurn", playedThisTurn);
        tag.setInteger("revealTurns", revealTurns);
        tag.setLong("revealUntil", revealUntil);
        tag.setTag("peekUntil", writeDeadlines(peekUntil));
        tag.setTag("shownUntil", writeDeadlines(shownUntil));
        NBTTagList peeks = new NBTTagList();
        for (Object2LongMap.Entry<HandPeek> entry : targetedPeeks.object2LongEntrySet()) {
            NBTTagCompound peek = new NBTTagCompound();
            NbtUtil.putUUID(peek, "viewer", entry.getKey().viewer);
            NbtUtil.putUUID(peek, "target", entry.getKey().target);
            peek.setLong("until", entry.getLongValue());
            peeks.appendTag(peek);
        }
        tag.setTag("targetedPeeks", peeks);
        NBTTagList nemesisTag = new NBTTagList();
        for (Map.Entry<UUID, UUID> e : nemesis.entrySet()) {
            NBTTagCompound l = new NBTTagCompound();
            NbtUtil.putUUID(l, "a", e.getKey());
            NbtUtil.putUUID(l, "b", e.getValue());
            nemesisTag.appendTag(l);
        }
        tag.setTag("nemesis", nemesisTag);
        NBTTagList hidden = new NBTTagList();
        for (UUID u : hiddenCounts) hidden.appendTag(new NBTTagString(u.toString()));
        tag.setTag("hiddenCounts", hidden);
        tag.setBoolean("isAntiClockwise", isAntiClockwise);
        tag.setTag("deck", writeCards(deck));
        tag.setTag("discardDeck", writeCards(discardDeck));
        tag.setTag("playedDeck", writeCards(playedDeck));
        tag.setBoolean("separateDiscardPile", separateDiscardPile);
        tag.setTag("topCard", topCard.toTag());
        tag.setString("color", currentColor.id());
        tag.setBoolean("darkSide", darkSide);
        NBTTagList playersTag = new NBTTagList();
        for (CardPlayer p : players) playersTag.appendTag(p.toTag());
        tag.setTag("players", playersTag);
        if (lastSwapFromUuid != null) NbtUtil.putUUID(tag, "lastSwapFrom", lastSwapFromUuid);
        if (lastSwapToUuid != null) NbtUtil.putUUID(tag, "lastSwapTo", lastSwapToUuid);
        tag.setInteger("handMove", handMoveCounter);
        tag.setInteger("handMoveKind", handMoveKind);
        if (challengeable != null) NbtUtil.putUUID(tag, "challengeable", challengeable);
        tag.setBoolean("challengeableHadColor", challengeableHadColor);
        NBTTagList decisionsTag = new NBTTagList();
        for (PendingDecision d : decisions) decisionsTag.appendTag(d.toTag());
        tag.setTag("decisions", decisionsTag);
        NBTTagList linksTag = new NBTTagList();
        for (Map.Entry<UUID, UUID> e : links.entrySet()) {
            NBTTagCompound l = new NBTTagCompound();
            NbtUtil.putUUID(l, "a", e.getKey());
            NbtUtil.putUUID(l, "b", e.getValue());
            linksTag.appendTag(l);
        }
        tag.setTag("links", linksTag);
        if (danceOwner != null) NbtUtil.putUUID(tag, "danceOwner", danceOwner);
        if (balloonHolder != null) NbtUtil.putUUID(tag, "balloonHolder", balloonHolder);
        tag.setInteger("balloonFuse", balloonFuse);
        if (forcedNext != null) NbtUtil.putUUID(tag, "forcedNext", forcedNext);
        return tag;
    }
}
