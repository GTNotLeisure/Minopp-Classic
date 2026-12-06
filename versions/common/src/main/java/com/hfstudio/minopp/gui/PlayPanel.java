package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.function.Consumer;
import java.util.function.BiConsumer;

import it.unimi.dsi.fastutil.ints.IntLinkedOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import com.hfstudio.minopp.data.GameList;
import com.hfstudio.minopp.game.CardDecisions;
import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.gui.ChoiceFrame.Kind;
import com.hfstudio.minopp.config.Prefs;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.render.TableWorldView;
import com.hfstudio.minopp.render.HandFanVisibility;
import net.minecraft.core.BlockPos;
import com.hfstudio.minopp.data.StackData;
import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.util.NbtUtil;
import com.hfstudio.minopp.game.DecisionTypes;
import com.hfstudio.minopp.game.PendingDecision;
import com.hfstudio.minopp.gui.ui.ChoiceButton;
import com.hfstudio.minopp.gui.ui.SettingsDraw;
import com.hfstudio.minopp.gui.ui.SideColumnLayout;
import com.hfstudio.minopp.gui.ui.UiButton;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

public class PlayPanel {
    private static final Set<String> PLAIN = Set.of("number", "draw2", "reverse", "skip", "wild", "wild_draw4");
    private final SettingsCanvas canvas;
    private final SettingsDraw ui;
    private final SettingsFont font;
    private final MessagePanel messages;
    private final StatusPanel statusPanel;
    private final CountdownPanel countdown;
    private final ChoiceFrame choiceFrame;
    private final DecisionPresenter decisionPresenter;
    private final ColorPickerInput colorPicker = new ColorPickerInput();
    private final BiConsumer<Boolean, Integer> colorHover;
    private boolean colorRing, sharedColor;
    private long sharedColorView;
    private int sharedColorHover = -1;
    private BlockPos tablePosition;
    private final RevealedPanel revealedPanel;
    private final RevealedTargets revealedTargets;
    private final NoticePanel notices;
    private NoticeTimeline noticeTimeline = new NoticeTimeline();
    private final CoinPanel coin;
    private final DebugPanel debugPanel;
    private final IntFunction<ItemStack> stack;
    private final IntConsumer activate;
    private final Runnable back;
    private final Consumer<int[]> submit;
    private final Consumer<UUID> doubt;
    private final Set<Integer> pressedKeys = new HashSet<>();
    private int hintBottom, hintWidth;
    private long resources = -1;
    private String hintText = "";
    private List<String> hintLines = List.of();
    private final Set<Integer> enabledCards = new HashSet<>();
    private final Map<Integer, Boolean> playableCards = new HashMap<>();
    private final IntSet picked = new IntLinkedOpenHashSet();
    private boolean selecting, waiting, choiceShout, choiceFlex;
    private int pickLimit;
    private int targetLimit;
    private Card choiceCard;
    private int messageTop;
    private UUID lastPlayedBy;
    private String noticeText;
    private long noticeUntil;
    private String choiceStep = "";
    private String tableState = "";
    private boolean revealedAvailable;
    private final Map<UUID, Integer> targetSeats = new HashMap<>();
    private String viewContext = "";
    private final PlayViewState state = new PlayViewState();
    private List<Card> previewCards = List.of();
    private boolean searchFound = true;
    private int edgeDirection;
    private long edgeSince, edgeLast;

    private final CardGrid grid = new CardGrid();
    private final CardGridSelection selection = new CardGridSelection(grid, picked);
    private final HandLayout hand = HandSession.LOCAL.layout();
    private final HandMotion motion = HandSession.LOCAL.motion();
    private final HandPainter handPainter;
    private final TablePileInput pileInput = new TablePileInput();
    private final ChoiceKeyNavigation navigation = new ChoiceKeyNavigation();
    private final List<UiButton> controls = new ArrayList<>();
    private final List<UiButton> options = new ArrayList<>();
    private final List<UiButton> decisionOptions = new ArrayList<>();
    private String optionContext = "";
    private int optionPage, optionPages = 1;
    private final List<Card> cards = new ArrayList<>();
    private List<Card> visibleCards = List.of();
    private SettingsField search;
    private String query = "";
    private String panel = "";
    private long view;
    private long focusSequence;
    private CardGame game;
    private CardPlayer me;
    private PlayerPicker picker;
    private RadialChoiceLayout ring;
    private SideColumnLayout side;
    private int width, height;
    private int mouseX, mouseY;
    private int handMouseX = Integer.MIN_VALUE, handMouseY = Integer.MIN_VALUE;

    public PlayPanel(SettingsCanvas canvas, IntFunction<ItemStack> stack, IntConsumer activate, Consumer<int[]> submit, Consumer<String> debug, Consumer<UUID> doubt, Consumer<DecisionReply> answer, BiConsumer<Boolean, Integer> colorHover, Runnable back) {
        this.canvas = canvas;
        this.ui = new SettingsDraw(canvas);
        handPainter = new HandPainter(canvas, ui);
        this.font = new SettingsFont(canvas);
        this.messages = new MessagePanel(canvas);
        this.statusPanel = new StatusPanel(canvas);
        this.countdown = new CountdownPanel(canvas, I18n::get);
        this.choiceFrame = new ChoiceFrame(canvas);
        this.decisionPresenter = new DecisionPresenter(answer, () -> press(50));
        this.revealedPanel = new RevealedPanel(canvas, I18n::get, () -> press(46));
        this.revealedTargets = new RevealedTargets(canvas, I18n::get);
        this.notices = new NoticePanel(canvas);
        this.coin = new CoinPanel(canvas, I18n::get, this::press);
        this.debugPanel = new DebugPanel(canvas, I18n::get, debug);
        this.stack = stack;
        this.activate = activate;
        this.back = back;
        this.submit = submit;
        this.doubt = doubt;
        this.colorHover = colorHover;
    }

    private void resetLayout() {
        width = 0;
        if (search != null) search.setFocused(false);
        controls.clear();
        options.clear();
        navigation.setOptions(List.of());
        selection.release();
        decisionPresenter.init();
    }

    public void init() {
        resetLayout();
        revealedPanel.init();
        if ("choice".equals(panel) && "color".equals(choiceStep)) {
            colorPicker.close();
            updateColorPicker(mouseX, mouseY);
        }
    }

    public void tick() {
        if (search != null && ("hand".equals(panel) || "overview".equals(panel))) canvas.tickField(search);
    }

    private boolean enabled(int slot) {
        return slot >= 0 && slot < 54 && StackData.get(stack.apply(slot), "view") != null;
    }

    private void press(int slot) {
        if (!enabled(slot)) return;
        if ("hand".equals(panel) && (slot == 46 && !ownTurn() || slot == 47 && !canShout())) return;
        if (slot == 46 && "hand".equals(panel)) TurnAttention.LOCAL.pedal();
        activate.accept(slot);
    }

    private boolean ownTurn() {
        return me != null && game.currentPlayer().equals(me) && !game.awaitingCutIn && !game.isTurnTransitioning();
    }

    private void openRevealed(UUID holder) {
        if (!enabled(52)) return;
        revealedPanel.focus(holder);
        press(52);
    }

    private boolean canShout() {
        return me != null && !me.hasShoutedMino && (me.hand.size() == 1 || me.hand.size() == 2 && ownTurn());
    }

    private void notice(String key, Object... args) {
        noticeText = I18n.get(key, args);
        noticeUntil = System.currentTimeMillis() + 2500;
        canvas.actionBar(key, args);
    }

    private boolean canDoubt(CardPlayer target) {
        return target != null && !target.eliminated && !target.equals(me) && !target.equals(game.currentPlayer())
                && !target.hasShoutedMino && target.hand.size() == 1;
    }

    private void doubt() {
        PendingDecision pending = game.decisionFor(me.uuid);
        if (pending != null && pending.type == PendingDecision.Type.CHALLENGE) {
            press(0);
            return;
        }
        var hit = Minecraft.getInstance().hitResult;
        CardPlayer target = hit instanceof EntityHitResult entity ? game.deAmputate(entity.getEntity().getUUID()) : null;
        if (!canDoubt(target))
            target = game.deAmputate(lastPlayedBy);
        if (!canDoubt(target)) {
            target = null;
            for (CardPlayer candidate : game.players)
                if (canDoubt(candidate)) {
                    if (target != null) {
                        notice("gui.minopp.controls.doubt_target", ControlBindings.display(HandAction.DOUBT));
                        return;
                    }
                    target = candidate;
                }
        }
        if (target == null) notice("gui.minopp.controls.no_doubt_target");
        else doubt.accept(target.uuid);
    }

    private boolean handAction(HandAction action, boolean shift) {
        if (action == null || me == null) return false;
        switch (action) {
            case HAND -> back.run();
            case PREVIOUS, NEXT -> selectHand(hand.selected() + (action == HandAction.PREVIOUS ? -1 : 1)
                    * (shift ? hand.pageSize() : 1));
            case SHOUT -> press(47);
            case DRAW -> press(46);
            case DOUBT -> doubt();
            case STACK -> {
                if (game.pendingDraw <= 0) return false;
                playSelected();
            }
            case PLAY, CONFIRM -> playSelected();
            default -> {
                return false;
            }
        }
        return true;
    }

    private void selectHand(int index) {
        int previous = hand.selected();
        hand.select(index);
        if (previous != hand.selected()) {
            canvas.sound("minecraft:ui.button.click", 1.9f, .25f);
            TurnAttention.LOCAL.pedal();
        }
    }

    private void playSelected() {
        if (!visibleCards.isEmpty())
            activateCard(visibleCards.get(hand.selected()));
    }

    private boolean choiceAction(HandAction action) {
        if (action == null || me == null) return false;
        if (action == HandAction.SHOUT) {
            press(47);
            return true;
        }
        if (action == HandAction.DOUBT) {
            doubt();
            return true;
        }
        if (action == HandAction.PREVIOUS || action == HandAction.NEXT) {
            int direction = action == HandAction.PREVIOUS ? -1 : 1;
            if ("overview".equals(panel) || selecting) grid.scroll(direction);
            else if (picker != null) picker.scroll(direction);
            else navigation.move(direction);
            return true;
        }
        if (action != HandAction.PLAY && action != HandAction.CONFIRM) return false;
        if ("overview".equals(panel)) return true;
        if (selecting) {
            if (picked.size() == pickLimit && pickLimit > 0) sendSelection(picked.toIntArray());
        } else if (picker != null && (targetLimit > 0 || "targets".equals(choiceStep))) {
            if (targetLimit == 0 || picker.selected.size() == targetLimit) confirmTargets();
        } else {
            UiButton focused = navigation.selected();
            if (focused != null) chooseOption(focused);
            else if (colorOption(colorPicker.hovered()) != null) chooseOption(colorOption(colorPicker.hovered()));
            else {
                PendingDecision pending = game.decisionFor(me.uuid);
                if (pending != null && pending.type == PendingDecision.Type.CHALLENGE) press(1);
            }
        }
        return true;
    }

    private void prepareHints() {
        String text = I18n.get(Prefs.get("classicInteraction").value() != 0 ? "gui.minopp.hand.hint_classic" : "gui.minopp.hand.hint",
                ControlBindings.display(HandAction.PREVIOUS), ControlBindings.display(HandAction.NEXT),
                ControlBindings.display(HandAction.PLAY), ControlBindings.display(HandAction.DRAW),
                ControlBindings.display(HandAction.SHOUT), ControlBindings.display(HandAction.DOUBT),
                ControlBindings.display(HandAction.STACK), ControlBindings.display(HandAction.HAND));
        if (hintText.equals(text) && hintWidth == width) return;
        hintText = text;
        hintWidth = width;
        String separator = "  ·  ";
        List<String> groups = new ArrayList<>();
        String line = "";
        for (String part : text.split(Pattern.quote(separator))) {
            String next = line.isEmpty() ? part : line + separator + part;
            if (!line.isEmpty() && font.getStringWidth(next) > width - 24) {
                groups.add(line);
                line = part;
            } else line = next;
        }
        if (!line.isEmpty()) groups.add(line);
        hintLines = new ArrayList<>();
        for (String group : groups) hintLines.addAll(font.listFormattedStringToWidth(group, width - 24));
        hintBottom = 6 + hintLines.size() * 12;
    }

    private void drawHints() {
        int y = 6;
        for (String line : hintLines) {
            ui.centeredHint(font, line, width / 2, y, width - 24, 0xFFE8E8E8);
            y += 12;
        }
    }


    private void refresh(String nextPanel, GameData snapshot, int width, int height) {
        long nextResources = font.resourceRevision();
        if (view == snapshot.getLong("view") && panel.equals(nextPanel) && this.width == width && this.height == height
                && resources == nextResources) return;
        boolean sameLayout = this.width == width && this.height == height && resources == nextResources;
        Integer previousFocus = navigation.focusedId();
        List<UiButton> previousControls = new ArrayList<>(controls);
        List<UiButton> previousOptions = new ArrayList<>(options);
        String previousPanel = panel, previousContext = viewContext;
        if ("revealed".equals(previousPanel) && !"revealed".equals(nextPanel)) revealedPanel.clear();
        long previousGame = game == null ? 0 : game.id;
        if (resources != nextResources) hintWidth = -1;
        resources = nextResources;
        if ("hand".equals(panel) && ("overview".equals(nextPanel) || "revealed".equals(nextPanel)))
            state.forget(panel);
        else if (search != null)
            state.save(panel, new PlayViewState.Saved(viewContext, query, grid.page(), search.isFocused(),
                    new ArrayList<>(picked), picker == null ? List.of() : picker.selected, picker == null ? 0 : picker.page()));
        boolean newSnapshot = game == null || view != snapshot.getLong("view");
        if (newSnapshot) waiting = false;
        view = snapshot.getLong("view");
        panel = nextPanel;
        this.width = width;
        this.height = height;
        if (newSnapshot) game = new CardGame(snapshot.compound("game"));
        game.config().fromTag(snapshot.compound("tableConfig"));
        state.game(game.id);
        if ("hand".equals(previousPanel) && "choice".equals(panel)) state.forget("choice");
        if ("hand".equals(previousPanel) && "choice".equals(panel)
                && game.decisionFor(Minecraft.getInstance().player.getUUID()) != null) state.forget("hand");
        viewContext = "choice".equals(panel) ? snapshot.getString("selectionKey") : "";
        boolean samePage = previousGame == game.id && previousPanel.equals(panel) && previousContext.equals(viewContext);
        if (previousGame != game.id || "choice".equals(previousPanel) && "hand".equals(panel))
            handMouseX = handMouseY = Integer.MIN_VALUE;
        if (!samePage && "overview".equals(panel)) state.forget(panel);
        PlayViewState.Saved saved = state.restore(panel, viewContext);
        query = saved.query();
        me = game.deAmputate(Minecraft.getInstance().player.getUUID());
        if (newSnapshot)
            HandSession.LOCAL.update(game, me, SettingsThemes.INSTANCE.selected().id(), System.currentTimeMillis());
        side = SideColumnLayout.of(width, height, font.lineHeight(), "hand".equals(panel) ? .18f : .25f);
        int searchRow = enabled(52) ? 3 : 2;
        int searchHeight = Math.max(font.lineHeight() + 5, side.controlHeight() * 3 / 4);
        if (samePage && sameLayout && search != null) {
            search.x = side.left();
            search.y = side.buttonTop(searchRow) - side.gap() - searchHeight;
            search.width = side.width();
            search.height = searchHeight;
        } else {
            if (search != null) search.setFocused(false);
            search = new SettingsField(canvas, side.left(), side.buttonTop(searchRow) - side.gap() - searchHeight, side.width(), searchHeight);
            search.setMaxStringLength("hand".equals(panel) ? 40 : 80);
            search.setText(query);
            search.setFocused(saved.searchFocused() && ("hand".equals(panel) || "overview".equals(panel)));
        }
        controls.clear();
        options.clear();
        decisionOptions.clear();
        cards.clear();
        enabledCards.clear();
        playableCards.clear();
        selection.release();
        GameList entries = snapshot.list("cards", 10);
        for (int i = 0; i < entries.size(); i++) {
            GameData entry = entries.compound(i);
            Card card = new Card(entry.getInt("uid"), CardFace.fromTag(entry.compound("face")), null);
            cards.add(card);
            if (entry.getBoolean("enabled")) enabledCards.add(card.uid);
        }
        selecting = snapshot.getBoolean("selecting");
        picked.clear();
        picked.addAll(saved.cards());
        pickLimit = snapshot.getInt("pickLimit");
        Set<Integer> available = new HashSet<>();
        for (Card card : cards) available.add(card.uid);
        if (selecting) picked.removeIf(uid -> !available.contains(uid));
        targetLimit = snapshot.getInt("targetLimit");
        int choiceUid = snapshot.getInt("choiceCard");
        choiceCard = me == null ? null : me.hand.stream().filter(card -> card.uid == choiceUid).findFirst().orElse(null);
        choiceStep = snapshot.getString("choiceStep");
        choiceShout = snapshot.getBoolean("choiceShout");
        choiceFlex = snapshot.getBoolean("choiceFlex");
        colorRing = snapshot.getBoolean("colorRing");
        tablePosition = BlockPos.of(snapshot.getLong("pos"));
        tableState = PlatformText.display(snapshot.getString("state"));
        lastPlayedBy = NbtUtil.hasUUID(snapshot, "lastPlayedBy") ? NbtUtil.getUUID(snapshot, "lastPlayedBy") : null;
        revealedAvailable = snapshot.getBoolean("revealedAvailable");
        if ("custom".equals(choiceStep)) {
            if (!optionContext.equals(viewContext)) optionPage = 0;
            optionContext = viewContext;
            var choices = snapshot.list("decisionOptions", 10);
            for (int i = 0; i < choices.size(); i++) {
                var choice = choices.compound(i);
                decisionOptions.add(new ChoiceButton(choice.getInt("value"), 0, 0, 80, 20,
                        I18n.get(choice.getString("label"))));
            }
        }
        if (Minecraft.getInstance().level.getBlockEntity(BlockPos.of(snapshot.getLong("pos"))) instanceof TableEntity table) {
            game.tableEntity = table;
            HandSession.LOCAL.turn().bind(TableWorldView.motion(table), table::tableCards);
            noticeTimeline = table.notices();
        }
        noticeTimeline.observe(game.id, true, snapshot.getLong("stateRevision"), snapshot.getString("state"));
        picker = null;
        ring = null;
        targetSeats.clear();
        List<CardPlayer> players = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        PendingDecision pending = me == null ? null : game.decisionFor(me.uuid);
        for (int i = 0; i < 45; i++) {
            ItemStack item = stack.apply(i);
            if (item.isEmpty()) continue;
            if (StackData.get(item, "face") instanceof CompoundTag) {
                continue;
            } else if (StackData.get(item, "player") instanceof CompoundTag tag) {
                GameData data = new GameData(tag);
                CardPlayer player = new CardPlayer(UUID.fromString(data.getString("uuid")), data.getString("name"));
                player.seat = i;
                players.add(player);
                targetSeats.put(player.uuid, data.getInt("seat"));
                counts.add(data.getInt("cards"));
            } else {
                int accent = "number".equals(choiceStep) ? 0xFFE0A21A : 0;
                if ("color".equals(choiceStep) || pending != null && pending.type == PendingDecision.Type.ROULETTE_COLOR)
                    for (var color : game.colors()) if (color.ordinal() == i) accent = color.rgb;
                int buttonWidth = "number".equals(choiceStep) ? 22 : "color".equals(choiceStep) ? 56
                        : pending != null && pending.type == PendingDecision.Type.CHALLENGE ? 100
                        : pending != null && pending.type == PendingDecision.Type.ROULETTE_COLOR ? 60 : 80;
                UiButton button = new ChoiceButton(i, 0, 0, buttonWidth, 20, item.getHoverName().getString(), accent);
                button.enabled = enabled(i);
                options.add(button);
            }
        }
        if (!players.isEmpty() || "targets".equals(choiceStep)) {
            picker = new PlayerPicker(players, counts, targetLimit);
            picker.layoutRadial(width / 2, height / 2, side.boundary() + 8, 48, width - 8, choiceBottom() - 4);
            for (CardPlayer player : players)
                if (saved.targets().contains(player.uuid)) picker.selected.add(player.uuid);
            picker.scroll(saved.targetPage());
        }
        if (!options.isEmpty()) ring = RadialChoiceLayout.arrange(options, font, width / 2, height / 2,
                side.boundary() + 8, 36, width - 8, height - previewHeight() - 4);
        navigation.setOptions(options);
        previewCards = me == null ? new ArrayList<>() : new ArrayList<>(me.hand);
        previewCards.sort((a, b) -> a.compareTo(b, game.darkSide));
        if (!"hand".equals(panel)) hand.cards(game.id, previewCards.stream().map(card -> card.uid).toList());
        filter();
        if ("hand".equals(panel) && focusSequence != snapshot.getLong("focusSequence")) {
            focusSequence = snapshot.getLong("focusSequence");
            query = "";
            search.setText("");
            filter();
            for (int i = 0; i < visibleCards.size(); i++)
                if (visibleCards.get(i).uid == snapshot.getInt("focusedCard")) selectHand(i);
        }
        grid.scroll(saved.page());
        if ("hand".equals(panel)) {
            addControl(47, 0, 0xFFE0A21A);
            addControl(46, 1, 0xFF2A7FD4);
            addControl(50, enabled(52) ? 3 : 2, 0xFF8A2FB0);
            if (enabled(52)) addControl(52, 2, 0xFF2A7FD4);
        } else if ("overview".equals(panel)) {
            int pageWidth = Math.max(font.lineHeight() * 2, Math.round((width - side.boundary()) * .06f));
            for (int slot : new int[]{45, 53})
                controls.add(new UiButton(slot, side.boundary() + side.left() + (slot == 45 ? 0 : pageWidth + side.gap()),
                        side.buttonTop(0), pageWidth, side.controlHeight(), slot == 45 ? "<" : ">"));
            addControl(51, 0, 0xFF2A9F4A);
            UiButton backButton = new ChoiceButton(46, width - side.left() - Math.round((width - side.boundary()) * .18f),
                    side.buttonTop(0), Math.round((width - side.boundary()) * .18f), side.controlHeight(), stack.apply(46).getHoverName().getString());
            controls.add(backButton);
        } else {
            addControl(50, 0, 0xFF2A7FD4);
        }
        if (targetLimit > 0 || "targets".equals(choiceStep))
            controls.add(new UiButton(-4, side.boundary() + 8, 24, 80, 20, I18n.get("gui.minopp.choice.confirm")));
        if ("choice".equals(panel) && enabled(46)) {
            boolean circle = "color".equals(choiceStep) || "number".equals(choiceStep);
            controls.add(new UiButton(46, width - (circle ? 68 : 88), 24, circle ? 60 : 80, circle ? 18 : 20,
                    stack.apply(46).getHoverName().getString()));
        }
        if (selecting) layoutCardControls();
        if ("custom".equals(choiceStep)) layoutDecisionOptions();
        if (samePage) {
            UiButton.restoreHover(previousControls, controls);
            UiButton.restoreHover(previousOptions, options);
            if (sameLayout) navigation.restoreFocus(previousFocus);
        }
    }

    private void layoutDecisionOptions() {
        int longest = decisionOptions.stream().mapToInt(option -> font.getStringWidth(option.displayString) + 16)
                .max().orElse(22);
        int radius = Math.min(120, Math.min(width / 2 - side.boundary() - 8, choiceBottom() - height / 2 - 4));
        int pageSize = Math.max(2, Math.min(8, (int) (2 * Math.PI * Math.max(12, radius)
                / Math.hypot(Math.min(160, longest), 20))));
        optionPages = Math.max(1, (decisionOptions.size() + pageSize - 1) / pageSize);
        optionPage = Math.floorMod(optionPage, optionPages);
        int from = optionPage * pageSize;
        options.clear();
        options.addAll(decisionOptions.subList(from, Math.min(decisionOptions.size(), from + pageSize)));
        ring = RadialChoiceLayout.arrange(options, font, width / 2, height / 2,
                side.boundary() + 8, 36, width - 8, height - previewHeight() - 4);
        navigation.setOptions(options);
        controls.removeIf(control -> control.id == -5 || control.id == -6);
        if (optionPages > 1) {
            controls.add(new UiButton(-5, side.boundary() + 8, 24, 30, 18, "<"));
            controls.add(new UiButton(-6, width - 38, 24, 30, 18, ">"));
        }
    }

    private void turnDecisionPage(int direction) {
        optionPage += direction;
        layoutDecisionOptions();
    }

    private void chooseOption(UiButton option) {
        if (!option.enabled) return;
        if ("custom".equals(choiceStep)) sendSelection(new int[]{option.id});
        else press(option.id);
    }

    private void addControl(int slot, int row, int accent) {
        ItemStack item = stack.apply(slot);
        if (item.isEmpty()) return;
        UiButton button = new ChoiceButton(slot, side.left(), side.buttonTop(row), side.width(), side.controlHeight(), item.getHoverName().getString(), accent);
        button.enabled = enabled(slot);
        controls.add(button);
    }

    private void filter() {
        visibleCards = cards.stream().filter(card -> CardTooltips.matches(game.face(card), query)).toList();
        searchFound = query.isEmpty() || !visibleCards.isEmpty();
        if ("hand".equals(panel) && !searchFound) visibleCards = List.copyOf(cards);
        if ("hand".equals(panel)) hand.cards(game.id, visibleCards.stream().map(card -> card.uid).toList());
        grid.setCards(visibleCards);
        layoutGrid();
    }

    private int previewHeight() {
        return HandLayout.previewHeight(width - side.boundary(), Prefs.get("handScale").value());
    }

    private int choiceBottom() {
        return height - previewHeight();
    }

    private boolean cardDecision() {
        PendingDecision pending = me == null ? null : game.decisionFor(me.uuid);
        return "choice".equals(panel) && pending != null && pending.type == PendingDecision.Type.CUSTOM
                && (CardDecisions.RECYCLE.equals(pending.typeId) || CardDecisions.SWAP.equals(pending.typeId)
                || CardDecisions.DISCARD.equals(pending.typeId));
    }

    private boolean discardDecision() {
        PendingDecision pending = me == null ? null : game.decisionFor(me.uuid);
        return pending != null && CardDecisions.DISCARD.equals(pending.typeId);
    }

    private int gridBottomInset() {
        return discardDecision() ? 94 : 70;
    }

    private void layoutGrid() {
        if ("overview".equals(panel)) {
            search.y = Math.round(height * .105f);
            search.width = Math.round((width - side.boundary()) * .42f);
            search.x = side.boundary() + ((width - side.boundary()) - search.width) / 2;
            grid.layoutFromTopIn(side.boundary(), width - side.boundary(), height, 24,
                    search.y + search.height + side.gap(), height - side.buttonTop(0) + font.lineHeight() + side.gap() * 2);
        } else if (selecting && !cardDecision()) {
            grid.layoutIn(side.boundary(), width - side.boundary(), height, 8, 50, 58 + previewHeight());
        } else {
            grid.layoutIn(side.boundary(), width - side.boundary(), height, 24, 64, gridBottomInset() + previewHeight());
        }
    }

    private void confirmTargets() {
        sendSelection(targetLimit == 0 ? new int[0] : picker.selected.stream().mapToInt(targetSeats::get).toArray());
    }

    private void sendSelection(int[] ids) {
        if (cardDecision()) {
            if (waiting) return;
            waiting = true;
            selection.release();
        }
        if (targetLimit > 0 && choiceCard != null && choiceCard.light.isNumber() && game.face(choiceCard).number == 7)
            HandFanVisibility.LOCAL.hide(game.id, me.uuid, System.currentTimeMillis());
        submit.accept(ids);
    }

    private void layoutCardControls() {
        int center = side.boundary() + (width - side.boundary()) / 2;
        int confirmWidth = Math.max(80, font.getStringWidth(I18n.get("gui.minopp.choice.confirm_count", pickLimit, pickLimit)) + 12);
        UiButton cancel = controls.stream().filter(control -> control.id == 46).findFirst().orElse(null);
        if (cancel != null) controls.remove(cancel);
        int left = center - (confirmWidth + (!cardDecision() && cancel != null ? 84 : 0)) / 2;
        UiButton confirm = new UiButton(-2, left, choiceBottom() - 26, confirmWidth, 20, "");
        if (cardDecision()) {
            controls.add(confirm);
            controls.add(new UiButton(45, side.boundary() + 6, choiceBottom() - gridBottomInset() + 8, 30, 20, "<"));
            controls.add(new UiButton(53, width - 36, choiceBottom() - gridBottomInset() + 8, 30, 20, ">"));
            PendingDecision pending = game.decisionFor(me.uuid);
            if (CardDecisions.RECYCLE.equals(pending.typeId)) {
                int buttonWidth = Math.min(200, width - side.boundary() - 24);
                controls.add(new UiButton(51, center - buttonWidth / 2, 38, buttonWidth, 18, stack.apply(51).getHoverName().getString()));
            }
        }
        if (!cardDecision() || discardDecision()) {
            String random = I18n.get("gui.minopp.choice.random");
            int randomWidth = Math.max(80, font.getStringWidth(random) + 12);
            controls.add(new UiButton(-3, center - randomWidth / 2, choiceBottom() - 50, randomWidth, 20, random));
        }
        if (!cardDecision()) {
            controls.add(confirm);
            if (cancel != null) {
                cancel.xPosition = left + confirmWidth + 4;
                cancel.yPosition = choiceBottom() - 26;
                controls.add(cancel);
            }
        }
    }

    public void draw(String panel, GameData snapshot, int width, int height, int mx, int my) {
        refresh(panel, snapshot, width, height);
        motion.advance(System.currentTimeMillis());
        pileInput.open(tablePosition.asLong());
        pileInput.hover(mx, my, "hand".equals(panel) && ownTurn());
        PendingDecision pending = me == null ? null : game.decisionFor(me.uuid);
        if ("choice".equals(panel) && pending != null) WorldHandClient.decisionOpened(pending.id);
        decisionPresenter.update(game, me, pending,
                "choice".equals(panel), this::createDecisionView);
        decisionPresenter.resize(width, height, font.resourceRevision());
        DecisionView custom = decisionPresenter.current();
        if (custom != null) {
            closeColorPicker();
            custom.draw(width, height, mx, my);
            mouseX = mx;
            mouseY = my;
            return;
        }
        if ("revealed".equals(panel)) {
            closeColorPicker();
            revealedPanel.draw(game, me.uuid, width, height, mx, my, SettingsThemes.INSTANCE::themeFor,
                    card -> CardTooltips.lines(font, game, card, width));
            mouseX = mx;
            mouseY = my;
            return;
        }
        navigation.updatePointer(mx, my);
        if (selecting) {
            if (waiting || !ControlBindings.primaryMouseHeld()) selection.release();
            else selection.drag(mx, my, System.currentTimeMillis());
        }
        updateColorPicker(mx, my);
        switch (panel) {
            case "hand" -> drawHandPage(mx, my);
            case "overview" -> drawOverviewPage(mx, my);
            default -> drawChoicePage(mx, my);
        }
        mouseX = mx;
        mouseY = my;
    }

    private void drawHandPage(int mx, int my) {
        prepareHints();
        drawHand(mx, my);
        coin.draw(game, me, width, height);
        status();
        HandSession.LOCAL.turn().draw(game, me.uuid, ui, font, I18n::get,
                width / 2, hand.turnNoticeTop(height, Prefs.get("classicInteraction").value() != 0), width - 32);
        drawControls(mx, my);
        if (game.isDebugger(me)) debugPanel.draw(game.config(), width,
                hintBottom + 16 + revealedTargets.height(game, me.uuid, width), mx, my);
        drawHints();
        search.setTextColor(searchFound ? -1 : 0xFFFF6060);
        search.drawTextBox();
        if (query.isEmpty() && !search.isFocused()) font.drawStringWithShadow(I18n.get("gui.minopp.hand.search"),
                search.x + 4, search.y + (search.height - font.lineHeight()) / 2, 0xFF808080);
        ui.centeredHint(font,
                I18n.get("gui.minopp.hand.count", visibleCards.isEmpty() ? 0 : hand.selected() + 1, visibleCards.size()),
                side.centerX(), search.y - side.gap() - font.lineHeight(), side.width(), 0xFFFFE070);
        coin.tooltip(game, me, mx, my, width, height);
        drawCardInfo();
        if (noticeText != null && System.currentTimeMillis() < noticeUntil) {
            int textWidth = font.getStringWidth(noticeText), y = hintBottom + 4;
            ui.roundRect(width / 2 - textWidth / 2 - 6, y - 3, width / 2 + textWidth / 2 + 5, y + 10, 4, 0xC0401010);
            font.drawStringWithShadow(noticeText, width / 2f - textWidth / 2f, y, 0xFFFFE0A0);
        }
        revealedTargets.draw(game, me.uuid, width, hintBottom + 6, mx, my, tablePosition.asLong());
        revealedTargets.tooltip(mx, my, width, height);
    }

    private void drawOverviewPage(int mx, int my) {
        drawSideFrame();
        status();
        messages.draw(noticeTimeline, side.left(), side.top(), side.width(),
                side.buttonTop(0) - side.gap() - side.top(), mx, my, messageTop - side.top());
        drawChoiceFrame(mx, my);
        search.drawTextBox();
        drawGrid(mx, my);
        drawGridPage();
        drawControls(mx, my);
        drawGridTooltip(mx, my);
    }

    private void drawChoicePage(int mx, int my) {
        boolean ordinary = game.decisionFor(me.uuid) == null;
        boolean cardDecision = cardDecision();
        drawChoiceFrame(mx, my);
        if (selecting || cardDecision) {
            drawGrid(mx, my);
            if (cardDecision) drawGridPage();
        }
        if (ordinary) {
            drawPlayerPicker(mx, my);
            choiceFrame.markers(choiceShout ? I18n.get("gui.minopp.play.cursor.shout") : null,
                    choiceFlex ? I18n.get("gui.minopp.play.cursor.flex") : null, side.boundary(), choiceBottom());
        }
        drawSideFrame();
        status();
        if (!ordinary && !cardDecision) drawPlayerPicker(mx, my);
        if (ring != null) ring.draw(ui, canvas);
        navigation.drawFocus(ui);
        drawControls(mx, my);
        preview();
        drawPreviewTooltip(mx, my);
        if (selecting || cardDecision) drawGridTooltip(mx, my);
    }

    private void drawSideFrame() {
        ui.roundRect(0, 0, side.boundary() - 4, height, 0, 0xD0181010, 0xE0200404);
        countdown.draw(game, me.uuid, side.boundary() + (width - side.boundary()) / 2f,
                6, width - side.boundary() - 16);
        HandSession.LOCAL.turn().draw(game, me.uuid, ui, font, I18n::get,
                side.boundary() + (width - side.boundary()) / 2, Math.max(36, height - previewHeight() - 18), width - side.boundary() - 24);
    }

    private void drawGrid(int mx, int my) {
        if (!cards.isEmpty()) grid.draw(ui, SettingsThemes.INSTANCE.selected().id(), false, mx, my, picked::contains);
    }

    private void drawGridPage() {
        choiceFrame.centered(I18n.get("gui.minopp.hand.page", grid.page() + 1, grid.pages()),
                side.boundary() + (width - side.boundary()) / 2,
                "overview".equals(panel) ? side.buttonTop(0) - font.lineHeight() - side.gap()
                        : choiceBottom() - gridBottomInset() + 14, 0xFFE8E8E8);
    }

    private void drawPlayerPicker(int mx, int my) {
        if (picker == null) return;
        picker.draw(canvas, ui, font, mx, my);
        if (picker.pages() > 1)
            choiceFrame.centered(I18n.get("gui.minopp.hand.page", picker.page() + 1, picker.pages()),
                    side.boundary() + (width - side.boundary()) / 2, choiceBottom() - 46, 0xFFE8E8E8);
    }

    private void drawControls(int mx, int my) {
        if ("choice".equals(panel)) for (UiButton control : controls)
            if (control.id == 50) drawControl(control, mx, my);
        for (UiButton option : options) option.draw(ui, font, mx, my);
        for (UiButton control : controls)
            if (!"choice".equals(panel) || control.id != 50) drawControl(control, mx, my);
    }

    private void drawControl(UiButton control, int mx, int my) {
        if ("hand".equals(panel) && control.id == 46) {
            control.enabled = ownTurn();
            control.displayString = I18n.get(game.currentPlayerPhase == CardGame.PlayerActionPhase.DISCARD_HAND
                    ? "gui.minopp.hand.draw" : "gui.minopp.hand.pass");
        } else if ("hand".equals(panel) && control.id == 47) control.enabled = canShout();
        if (control.id == -2) {
            control.displayString = I18n.get("gui.minopp.choice.confirm_count", picked.size(), pickLimit);
            control.enabled = !waiting && pickLimit > 0 && picked.size() == pickLimit;
        } else if (control.id == -3) control.enabled = !waiting && pickLimit > 0 && pickLimit <= cards.size();
        else if (control.id == -4)
            control.enabled = targetLimit == 0 || picker != null && picker.selected.size() == targetLimit;
        else if (control.id == 45) control.enabled = grid.page() > 0;
        else if (control.id == 53) control.enabled = grid.page() + 1 < grid.pages();
        if (decisionExpired()) control.enabled = false;
        control.draw(ui, font, mx, my);
    }

    private void drawPreviewTooltip(int mx, int my) {
        if (mx < side.boundary() || my < height - previewHeight()) return;
        int hit = hand.hit(mx - side.boundary(), my);
        if (hit >= 0 && hit < previewCards.size())
            ui.tooltip(font, CardTooltips.lines(font, game, previewCards.get(hit), width), mx, my, width, height);
    }

    private void drawGridTooltip(int mx, int my) {
        if (selection.isDragging()) return;
        Card hover = grid.hit(mx, my, picked::contains);
        if (hover != null) ui.tooltip(font, CardTooltips.lines(font, game, hover, width), mx, my, width, height);
    }


    private UiButton colorOption(int index) {
        if (!"choice".equals(panel) || !"color".equals(choiceStep) || index < 0 || index >= game.colors().size())
            return null;
        int id = game.colors().get(index).ordinal();
        return options.stream().filter(option -> option.id == id && option.enabled).findFirst().orElse(null);
    }

    private void updateColorPicker(int mx, int my) {
        if (!"choice".equals(panel) || !"color".equals(choiceStep) || decisionExpired()) {
            closeColorPicker();
            return;
        }
        colorPicker.open(tablePosition.asLong(), game.id, viewContext, game.colors(), colorRing, me.seat, game.config().getInt(GameRules.MAX_PLAYERS));
        UiButton focused = navigation.selected();
        int hovered = -1;
        if (focused != null) {
            for (int i = 0; i < game.colors().size(); i++)
                if (game.colors().get(i).ordinal() == focused.id) hovered = i;
        } else if (mx >= side.boundary() && my < choiceBottom()) hovered = colorPicker.hitTest(mx, my);
        colorPicker.hover(hovered);
        if (!sharedColor || sharedColorView != view || sharedColorHover != hovered) {
            colorHover.accept(true, hovered);
            sharedColor = true;
            sharedColorView = view;
            sharedColorHover = hovered;
        }
    }

    private void closeColorPicker() {
        colorPicker.close();
        if (sharedColor) colorHover.accept(false, -1);
        sharedColor = false;
        sharedColorHover = -1;
    }

    private DecisionView createDecisionView(DecisionActions actions) {
        return DecisionScreens.create(tablePosition, me, game.decisionFor(me.uuid), canvas, actions);
    }

    public void suspend() {
        resetLayout();
        if ("hand".equals(panel)) query = "";
        revealedPanel.clear();
        RevealedWorldTargets.LOCAL.clear();
        closeColorPicker();
        pileInput.close();
        pressedKeys.clear();
        messages.release();
        debugPanel.release();
        decisionPresenter.suspend();
    }

    public void close() {
        suspend();
        decisionPresenter.close();
    }

    private void drawChoiceFrame(int mx, int my) {
        int center = side.boundary() + (width - side.boundary()) / 2;
        int y = ring == null ? 48 : ring.top();
        Kind kind;
        String title;
        PendingDecision pending = me == null ? null : game.decisionFor(me.uuid);
        if ("overview".equals(panel)) {
            kind = Kind.OVERVIEW;
            y = Math.round(height * .06f);
            title = I18n.get("gui.minopp.hand.overview");
        } else if (cardDecision()) {
            kind = Kind.CARD_DECISION;
            y = 22;
            title = I18n.get(CardDecisions.SWAP.equals(pending.typeId)
                    ? pending.data.contains("offered") ? "gui.minopp.decision.swap_take" : "gui.minopp.decision.swap_give"
                    : DecisionTypes.get(pending.typeId).titleKey());
        } else if (pending == null && ("color".equals(choiceStep) || "number".equals(choiceStep))) {
            kind = "color".equals(choiceStep) ? Kind.COLOR : Kind.NUMBER;
            center = width / 2;
            y = ring == null ? 40 : ring.top();
            title = I18n.get(kind == Kind.COLOR ? "gui.minopp.wild_selection.title" : "gui.minopp.choice.number");
        } else if (selecting) {
            kind = Kind.PICKS;
            y = grid.top() - 18;
            title = I18n.get("gui.minopp.choice.pick", pickLimit, picked.size(), pickLimit);
            if (grid.pages() > 1) title += "  " + I18n.get("gui.minopp.hand.page", grid.page() + 1, grid.pages());
        } else if (pending == null && "targets".equals(choiceStep)) {
            kind = Kind.TARGETS;
            y = Math.max(58, picker == null ? 40 : picker.top()) - 16;
            title = I18n.get(targetLimit > 1 ? "gui.minopp.choice.targets" : "gui.minopp.swap_card_selection.title", targetLimit);
        } else {
            kind = pending != null && pending.type == PendingDecision.Type.CUSTOM ? Kind.CUSTOM : Kind.DECISION;
            if (ring != null) center = width / 2;
            title = pending == null ? I18n.get("gui.minopp.choice.confirm")
                    : I18n.get(pending.type == PendingDecision.Type.CUSTOM ? DecisionTypes.get(pending.typeId).titleKey()
                    : "gui.minopp.decision." + pending.type.name().toLowerCase(Locale.ROOT), game.pendingDraw);
        }
        choiceFrame.draw(kind, title, side.boundary(), width, height, center, y);
        if (kind == Kind.COLOR) {
            choiceFrame.centered(I18n.get("gui.minopp.wild_selection.hint", game.colors().size(),
                    ControlBindings.display(HandAction.PREVIOUS), ControlBindings.display(HandAction.NEXT),
                    ControlBindings.display(HandAction.CONFIRM)), width / 2, y + 15, 0xFFDDDDDD);
            UiButton focused = navigation.selected();
            UiButton selectedColor = focused != null ? focused : colorOption(colorPicker.hovered());
            if (selectedColor != null) for (CardColor color : game.colors())
                if (color.ordinal() == selectedColor.id) {
                    String name = I18n.get(color.langKey());
                    choiceFrame.colorLabel(name, color.rgb,
                            focused == null ? mx : focused.xPosition + focused.width / 2 - font.getStringWidth(name) / 2 - 12,
                            focused == null ? my : focused.yPosition - 8);
                    break;
                }
        }
    }

    private HandLayout.Frame handFrame() {
        return new HandLayout.Frame(TurnAttention.LOCAL.partialTicks(), TurnAttention.LOCAL.handZoomProgress(), me.hand.size());
    }

    private void drawHand(int mx, int my) {
        hand.arrange(width, height, visibleCards.size(), Prefs.get("handScale").value(), Prefs.get("classicInteraction").value() != 0,
                HandLayout.Mode.HAND, index -> ownTurn() && playable(visibleCards.get(index)), handFrame());
        drawFan(hand, visibleCards, false);
        HandSession.LOCAL.callouts().draw(canvas, font, width, height, System.currentTimeMillis());
        int hovered = hand.hit(mx, my);
        if (handMouseX != Integer.MIN_VALUE && hovered >= 0 && (mx != handMouseX || my != handMouseY))
            selectHand(hovered);
        handMouseX = mx;
        handMouseY = my;
        edgeTurn(mx, my);
    }

    private void drawFan(HandLayout layout, List<Card> cards, boolean preview) {
        float originX = preview ? side.boundary() : 0;
        int cw = HandLayout.cardWidth(preview ? width - side.boundary() : width, Prefs.get("handScale").value());
        handPainter.draw(new HandPainter.View(width, height, originX, cw,
                        !preview && Prefs.get("classicInteraction").value() != 0,
                        preview ? HandLayout.Mode.PREVIEW : HandLayout.Mode.HAND, SettingsThemes.INSTANCE.selected().id(),
                        pileInput.x(width * .5f), pileInput.y(height * .25f)), game, me, cards, layout, motion,
                this::playable, System.currentTimeMillis());
    }

    private boolean playable(Card card) {
        return playableCards.computeIfAbsent(card.uid, uid -> me != null && game.decisions.isEmpty()
                && (ownTurn() ? game.canPlay(me, card) : game.whyCannotPlay(me, card, false) == null));
    }

    private void drawCardInfo() {
        if (visibleCards.isEmpty() || Prefs.get("cardInfo").value() == 0) return;
        Card card = visibleCards.get(hand.selected());
        CardFace face = game.face(card);
        if (PLAIN.contains(face.typeId)) return;
        int maxWidth = Math.min(380, width - 40);
        List<String> lines = new ArrayList<>(font.listFormattedStringToWidth(CardTooltips.description(face), maxWidth));
        lines.addAll(font.listFormattedStringToWidth(CardTooltips.packLine(face), maxWidth));
        int bandHeight = 24 + lines.size() * 11;
        int cardHeight = Math.round(HandLayout.cardWidth(width, Prefs.get("handScale").value()) * 8.9f / 5.6f);
        int y = Math.max(40, height - cardHeight / 2 - bandHeight / 2 - 6);
        ui.roundRect(0, y, width, y + bandHeight, 0, 0xD0181010);
        ui.roundRect(0, y - 1, width, y, 0, 0xFFE8B828);
        ui.roundRect(0, y + bandHeight, width, y + bandHeight + 1, 0, 0xFFE8B828);
        ui.fittedCentered(font, CardTooltips.title(game, card), width / 2f, y + 6, width - 12, 0xFFFFD040);
        for (int i = 0; i < lines.size(); i++)
            ui.fittedCentered(font, lines.get(i), width / 2f, y + 19 + i * 11, width - 12, 0xFFF0F0F0);
    }

    private void preview() {
        if (previewCards.isEmpty()) return;
        int contentWidth = width - side.boundary();
        int previewHeight = HandLayout.previewHeight(contentWidth, Prefs.get("handScale").value());
        hand.arrange(contentWidth, height, previewCards.size(), Prefs.get("handScale").value(), false,
                HandLayout.Mode.PREVIEW, index -> false, handFrame());
        canvas.scissor(side.boundary(), height - previewHeight, width, height);
        canvas.push();
        canvas.translate(side.boundary(), 0, 0);
        drawFan(hand, previewCards, true);
        canvas.pop();
        canvas.endScissor();
    }

    private boolean browsePreview(int x, int y, int direction) {
        if (!"choice".equals(panel) || previewCards.isEmpty() || x < side.boundary()
                || y < height - HandLayout.previewHeight(width - side.boundary(), Prefs.get("handScale").value()))
            return false;
        if (direction != 0) hand.turn(direction);
        else {
            int hit = hand.hit(x - side.boundary(), y);
            if (hit >= 0) hand.select(hit);
        }
        return true;
    }

    private void edgeTurn(int x, int y) {
        int direction = 0;
        if (visibleCards.size() > hand.pageSize() && Prefs.get("classicInteraction").value() == 0
                && !search.isFocused() && y > hand.top() + 6) {
            if (x > hand.left() - 20 && x < hand.left() + 12) direction = -1;
            else if (x > hand.right() - 12 && x < hand.right() + 20) direction = 1;
        }
        long now = System.currentTimeMillis();
        if (direction == 0 || direction != edgeDirection) {
            edgeDirection = direction;
            edgeSince = edgeLast = now;
        } else if (now - edgeSince > 400 && now - edgeLast > 170) {
            edgeLast = now;
            selectHand(hand.selected() + direction);
        }
    }

    private void status() {
        if (me == null) return;
        if ("hand".equals(panel)) {
            if (Prefs.get("showGameInfo").value() == 0) return;
            float scale = Math.max(.5f, Prefs.get("hudScale").value() / 100f);
            int x = Math.round(Prefs.get("hudX").value() / scale);
            int y = Math.round(Prefs.get("hudY").value() / scale);
            int revealHeight = revealedTargets.height(game, me.uuid, width);
            if (revealHeight > 0) y = Math.max(y, Math.round((hintBottom + 18 + revealHeight) / scale));
            int wrap = Math.max(120, (int) (width / scale) / 2 - x - 8);
            int bottom = Math.round((search.y - side.gap() - font.lineHeight() - 4) / scale);
            canvas.push();
            canvas.scale(scale, scale, 1);
            int used = statusPanel.draw(GameStatusText.lines(game, me, false, tableState, revealedAvailable),
                    x, y, wrap, bottom - y, false);
            notices.draw(noticeTimeline, x, y + used, wrap, bottom);
            canvas.pop();
            return;
        }
        int available = side.buttonTop(0) - side.gap() - side.top();
        boolean compact = "overview".equals(panel);
        int used = statusPanel.draw(GameStatusText.lines(game, me, compact, tableState, revealedAvailable), side.left(), side.top(), side.width(),
                compact ? (available - 18) / 2 : available, compact);
        messageTop = side.top() + used + 6;
    }

    private boolean overControl(UiButton control, int x, int y) {
        return control.visible && x >= control.xPosition && x < control.xPosition + control.width
                && y >= control.yPosition && y < control.yPosition + control.height;
    }

    public void click(int x, int y, int button, int modifiers) {
        SettingsField.modifiers = modifiers;
        DecisionView custom = decisionPresenter.current();
        if (custom != null) {
            custom.click(x, y, button, modifiers);
            return;
        }
        if (decisionExpired()) return;
        if ("hand".equals(panel) && revealedTargets.click(x, y, button, this::openRevealed)) return;
        if ("hand".equals(panel) && coin.click(game, me, x, y, button, (modifiers & SettingsKeys.SHIFT) != 0)) return;
        if ("hand".equals(panel) && game.isDebugger(me) && debugPanel.pressScrollbar(x, y, button)) return;
        if ("hand".equals(panel) && button == 1) {
            if (!search.isFocused() && handAction(ControlBindings.mouse(button), (modifiers & SettingsKeys.SHIFT) != 0))
                return;
            back.run();
            return;
        }
        if ("revealed".equals(panel)) {
            revealedPanel.click(x, y, button);
            return;
        }
        if (search != null && ("hand".equals(panel) || "overview".equals(panel))) {
            search.mouseClicked(x, y, button);
            if (search.isFocused()) return;
        }
        if (button == 0 && browsePreview(x, y, 0)) return;
        if ("overview".equals(panel) && messages.press(x, y, button)) return;
        if (clickControls(x, y, button)) return;
        if ("hand".equals(panel) && game.isDebugger(me) && debugPanel.pressButton(x, y, button)) return;
        HandAction mouseAction = ControlBindings.mouse(button);
        if ("choice".equals(panel) && mouseAction != null) {
            navigation.updatePointer(x, y);
            choiceAction(mouseAction);
            return;
        }
        if (button == 0 && "choice".equals(panel) && "color".equals(choiceStep)
                && x >= side.boundary() && y < choiceBottom()) {
            UiButton projected = colorOption(colorPicker.hitTest(x, y));
            if (projected != null) {
                canvas.sound("minecraft:ui.button.click", 1, .25f);
                chooseOption(projected);
                return;
            }
        }
        if (picker != null && picker.click(x, y)) return;
        if ("hand".equals(panel)) {
            int hit = hand.hit(x, y);
            HandAction action = ControlBindings.mouse(button);
            if (action != null && !search.isFocused()) {
                if (hit >= 0) selectHand(hit);
                if (handAction(action, (modifiers & SettingsKeys.SHIFT) != 0)) return;
            }
            if (button != 0) return;
            if (hit < 0 && pileInput.contains(x, y)) {
                press(46);
                return;
            }
            if (hit >= 0 && hit < visibleCards.size()) {
                selectHand(hit);
                if ((modifiers & SettingsKeys.SHIFT) != 0) {
                    var setting = Prefs.get("cardInfo");
                    setting.change(setting.value() == 0 ? 1 : 0);
                    noticeText = I18n.get(setting.value() == 0 ? "gui.minopp.hand.info_off" : "gui.minopp.hand.info_on");
                    noticeUntil = System.currentTimeMillis() + 2500;
                } else activateCard(visibleCards.get(hit));
            } else revealedTargets.clickWorld(x, y, button, this::openRevealed);
        } else {
            if (button == 0) {
                if (selecting) {
                    if (!waiting && selection.press(x, y, pickLimit, System.currentTimeMillis()) && !cardDecision())
                        canvas.sound("minecraft:ui.button.click", 1.6f, .25f);
                } else {
                    Card card = grid.hit(x, y, picked::contains);
                    if (card != null) {
                        activateCard(card);
                        return;
                    }
                }
            }
            if ("overview".equals(panel) && (mouseAction == HandAction.SHOUT || mouseAction == HandAction.DOUBT))
                choiceAction(mouseAction);
        }
    }

    private boolean clickControls(int x, int y, int button) {
        if (button != 0) return false;
        if ("choice".equals(panel)) for (UiButton control : controls)
            if (control.id == 50 && clickControl(control, x, y)) return true;
        for (UiButton option : options)
            if (overControl(option, x, y)) {
                if (option.enabled) {
                    canvas.sound("minecraft:ui.button.click", 1, .25f);
                    chooseOption(option);
                }
                return true;
            }
        for (UiButton control : controls)
            if ((!"choice".equals(panel) || control.id != 50) && clickControl(control, x, y)) return true;
        return false;
    }

    private boolean clickControl(UiButton control, int x, int y) {
        if (!overControl(control, x, y)) return false;
        if (!control.enabled) return true;
        canvas.sound("minecraft:ui.button.click", 1, .25f);
        if (control.id == -5 || control.id == -6) {
            turnDecisionPage(control.id == -5 ? -1 : 1);
        } else if (control.id == -4) confirmTargets();
        else if (control.id == -2) sendSelection(picked.toIntArray());
        else if (control.id == -3) selection.selectRandom(pickLimit);
        else if (control.id == 45) grid.scroll(-1);
        else if (control.id == 53) grid.scroll(1);
        else press(control.id);
        return true;
    }


    public void key(char c, int key, int modifiers) {
        key(c, key, 0, modifiers);
    }

    public void key(int c, int key, int modifiers) {
        key(c, key, 0, modifiers);
    }

    public void releaseKey(int key) {
        if (search != null) search.releaseKey();
        pressedKeys.remove(key);
        decisionPresenter.releaseKey(key);
    }

    public void key(char c, int key, int scanCode, int modifiers) {
        key((int) c, key, scanCode, modifiers);
    }

    public void key(int c, int key, int scanCode, int modifiers) {
        SettingsField.modifiers = modifiers;
        DecisionView custom = decisionPresenter.current();
        if (custom != null) {
            custom.key(c, key, scanCode, modifiers);
            return;
        }
        boolean repeat = key != 0 && !pressedKeys.add(key);
        if (decisionExpired()) return;
        if ("revealed".equals(panel)) {
            if (key == InputConstants.KEY_ESCAPE) press(46);
            else if (key == InputConstants.KEY_PAGEUP || key == InputConstants.KEY_PAGEDOWN)
                revealedPanel.page(key == InputConstants.KEY_PAGEUP ? -1 : 1);
            return;
        }
        if (search != null && search.isFocused()) {
            if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_RETURN) search.setFocused(false);
            else if (search.textboxKeyTyped(c, key)
                    && (!"hand".equals(panel) || !search.getText().equals(query))) {
                query = search.getText();
                filter();
                if ("hand".equals(panel)) hand.select(0);
            }
            return;
        }
        if (key == InputConstants.KEY_ESCAPE) {
            if ("hand".equals(panel) || "choice".equals(panel) && !cardDecision() && game.decisionFor(me.uuid) != null)
                back.run();
            else press(46);
            return;
        }
        HandAction action = ControlBindings.key(key, scanCode);
        if ("hand".equals(panel)) {
            if (ControlBindings.inventoryKey(key, scanCode) || ControlBindings.handKey(key, scanCode)) {
                back.run();
                return;
            }
            boolean vertical = Prefs.get("classicInteraction").value() != 0;
            int previous = vertical ? InputConstants.KEY_W : InputConstants.KEY_A;
            int next = vertical ? InputConstants.KEY_S : InputConstants.KEY_D;
            boolean shift = (modifiers & SettingsKeys.SHIFT) != 0;
            int direction = key == InputConstants.KEY_PAGEUP || shift && (key == previous || action == HandAction.PREVIOUS) ? -1
                    : key == InputConstants.KEY_PAGEDOWN || shift && (key == next || action == HandAction.NEXT) ? 1 : 0;
            if (direction != 0) {
                selectHand(hand.selected() + direction * hand.pageSize());
                return;
            }
            if (repeat && action != null && action != HandAction.PREVIOUS && action != HandAction.NEXT) return;
            if (handAction(action, (modifiers & SettingsKeys.SHIFT) != 0)) return;
        } else {
            if (repeat && ("choice".equals(panel) || action != null)
                    && action != HandAction.PREVIOUS && action != HandAction.NEXT) return;
            if (choiceAction(action)) return;
        }
        if (("hand".equals(panel) || "overview".equals(panel)) && key == InputConstants.KEY_F && action == null) {
            search.focusFromKey();
            return;
        }
        if (key == InputConstants.KEY_PAGEUP || key == InputConstants.KEY_PAGEDOWN) {
            int direction = key == InputConstants.KEY_PAGEUP ? -1 : 1;
            if ("custom".equals(choiceStep)) turnDecisionPage(direction);
            else if (picker != null) picker.scroll(direction);
            else grid.scroll(direction);
            return;
        }
        if ("hand".equals(panel)) {
            boolean vertical = Prefs.get("classicInteraction").value() != 0;
            int direction = key == InputConstants.KEY_UP || key == (vertical ? InputConstants.KEY_W : InputConstants.KEY_A) ? -1
                    : key == InputConstants.KEY_DOWN || key == (vertical ? InputConstants.KEY_S : InputConstants.KEY_D) ? 1 : 0;
            if (direction != 0) {
                selectHand(hand.selected() + direction);
                return;
            }
            if (key == InputConstants.KEY_Q && action == null && !repeat) {
                press(46);
                return;
            }
            return;
        }
        if (game.decisionFor(me.uuid) != null) return;
        if ("color".equals(choiceStep) || "number".equals(choiceStep)) {
            if (key == InputConstants.KEY_A) navigation.move(-1, 0);
            else if (key == InputConstants.KEY_D) navigation.move(1, 0);
            else if (key == InputConstants.KEY_W || key == InputConstants.KEY_UP) navigation.move(0, -1);
            else if (key == InputConstants.KEY_S || key == InputConstants.KEY_DOWN) navigation.move(0, 1);
        }
        if (action != null) return;
        if (("number".equals(choiceStep) || "color".equals(choiceStep)) && key >= InputConstants.KEY_1
                && key <= ("color".equals(choiceStep) ? InputConstants.KEY_8 : InputConstants.KEY_9)) {
            int index = key - InputConstants.KEY_1;
            if (index < options.size()) chooseOption(options.get(index));
        }
    }

    private void activateCard(Card card) {
        TurnAttention.LOCAL.pedal();
        if ("hand".equals(panel)) {
            PlayChoicePlan choice = PlayChoicePlan.capture(game, me, card, ControlBindings.held(HandAction.FLEX_MODIFIER));
            String reason = game.whyCannotPlay(me, card, choice.useFlex());
            if (reason != null) {
                canvas.actionBar(reason);
                return;
            }
        }
        if (enabledCards.contains(card.uid)) sendSelection(new int[]{card.uid});
    }

    private boolean decisionExpired() {
        PendingDecision decision = game == null || me == null ? null : game.decisionFor(me.uuid);
        return "choice".equals(panel) && decision != null && System.currentTimeMillis() >= decision.deadline;
    }

    public void drag(int x, int y, int button) {
        DecisionView custom = decisionPresenter.current();
        if (custom != null) {
            custom.drag(x, y, button);
            return;
        }
        if (button == 0) debugPanel.drag(y);
        if (button == 0) messages.drag(y);
        if (button == 0 && selecting && !waiting) selection.drag(x, y, System.currentTimeMillis());
    }

    public void release(int x, int y, int button) {
        if (decisionPresenter.current() == null && button == 0 && selecting && !waiting)
            selection.drag(x, y, System.currentTimeMillis());
        release(button);
    }

    public void release(int button) {
        DecisionView custom = decisionPresenter.current();
        if (custom != null) {
            custom.release(button);
            return;
        }
        if (button == 0) debugPanel.release();
        if (button == 0) messages.release();
        if (button == 0) selection.release();
    }

    public void scroll(double amount) {
        scroll(mouseX, mouseY, amount);
    }

    public void scroll(int mouseX, int mouseY, double amount) {
        DecisionView custom = decisionPresenter.current();
        if (custom != null) {
            custom.scroll(mouseX, mouseY, amount);
            return;
        }
        if ("hand".equals(panel) && revealedTargets.scroll(mouseX, mouseY, -(int) Math.signum(amount))) return;
        if ("hand".equals(panel) && game.isDebugger(me) && debugPanel.scroll(mouseX, mouseY, -(int) Math.signum(amount)))
            return;
        if ("revealed".equals(panel)) {
            revealedPanel.scroll(mouseY, -(int) Math.signum(amount));
            return;
        }
        if (browsePreview(mouseX, mouseY, -(int) Math.signum(amount))) return;
        if ("overview".equals(panel) && messages.scroll(mouseX, mouseY, -(int) Math.signum(amount))) return;
        if ("hand".equals(panel)) {
            int direction = -(int) Math.signum(amount);
            if (visibleCards.size() > hand.pageSize()) hand.turnCarousel(direction);
            selectHand(hand.selected() + direction);
        } else if (picker != null) picker.scroll(-(int) Math.signum(amount));
        else if (!"choice".equals(panel) || selecting) grid.scroll(-(int) Math.signum(amount));
    }
}
