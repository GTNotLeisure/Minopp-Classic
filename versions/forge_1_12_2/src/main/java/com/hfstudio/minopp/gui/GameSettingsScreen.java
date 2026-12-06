package com.hfstudio.minopp.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.hfstudio.minopp.preview.PreviewTabs;

import net.minecraft.client.resources.I18n;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.init.SoundEvents;
import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.config.MinoConfig;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.hfstudio.minopp.config.DesignStore;
import com.hfstudio.minopp.config.Prefs;
import com.hfstudio.minopp.effect.SoundBank;
import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPack;
import com.hfstudio.minopp.game.CardType;
import com.hfstudio.minopp.game.CardTypes;
import com.hfstudio.minopp.game.Conflicts;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.HandMask;
import com.hfstudio.minopp.game.TableConfig;
import com.hfstudio.minopp.gui.ui.SearchMatch;
import com.hfstudio.minopp.gui.ui.SmoothScroll;
import com.hfstudio.minopp.gui.ui.UiDraw;
import com.hfstudio.minopp.gui.ui.RulePage;
import com.hfstudio.minopp.gui.ui.SettingsPreview;
import com.hfstudio.minopp.gui.ui.SettingsTileLayout;
import com.hfstudio.minopp.util.Chat;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.objects.Object2FloatMap;
import it.unimi.dsi.fastutil.objects.Object2FloatOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;

@SideOnly(Side.CLIENT)
public class GameSettingsScreen extends GuiScreen {

    public enum Tab {

        DESIGNS("tab_designs"),
        PACKS("tab_packs"),
        RULES("tab_rules"),
        CARDS("tab_cards"),
        GALLERY("tab_gallery"),
        TABLE("tab_table"),
        STYLE("tab_style"),
        SOUNDS("tab_sounds"),
        PERSONAL("tab_personal");

        final String icon;

        Tab(String icon) {
            this.icon = icon;
        }

        String label() {
            return Chat.translatable("gui.minopp.settings.tab." + name().toLowerCase())
                    .getFormattedText();
        }
    }

    private enum Kind {
        HEADER,
        DESIGN,
        PACK,
        RULE,
        CARD,
        THEME,
        INFO,
        PREF,
        GALLERY,
        SOUND_PACK,
        SOUND
    }

    private static class Tile {

        final String id;
        final Kind kind;
        final Object payload;
        int x, y, w, h;
        int[] prefLayout;
        String title = "";
        String searchExtra = "";
        final List<String> desc = new ArrayList<>();
        final List<String> controls = new ArrayList<>();
        /**
         * "Not recommended with" lines; set together with conflictKey.
         */
        final List<String> warn = new ArrayList<>();
        List<String> tooltip;
        String conflictKey;
        boolean clash;

        Tile(String id, Kind kind, Object payload) {
            this.id = id;
            this.kind = kind;
            this.payload = payload;
        }
    }

    private Tab tab;

    private final TableScreen parent;
    private final BiConsumer<NBTTagCompound, TableConfig> submit;
    private Consumer<SettingsEdit> editSubmit;
    private PreviewTabs previewTabs;
    private final TableConfig config = new TableConfig();
    private NBTTagCompound header;
    private long revision;
    private CardGame countdownGame;
    private final CountdownPanel countdown = new CountdownPanel(new PlatformSettingsCanvas(), I18n::format);
    private final Map<Tab, SmoothScroll> scrolls = new EnumMap<>(Tab.class);
    private final Object2FloatMap<String> hoverAnim = new Object2FloatOpenHashMap<>();
    private final List<ValuePill> valuePills = new ArrayList<>();

    private record ValuePill(String value, int x, int y, boolean custom) {
    }

    private final List<Tile> tiles = new ArrayList<>();
    private Tile hovered;
    private Tile infoTile;
    private long hoverStart;
    private long lastFrame = System.nanoTime();

    private int contentX, contentY, contentW, contentH, infoX, infoW;
    private boolean showInfo;

    private static String query = "";
    private final Map<String, Boolean> matchCache = new HashMap<>();
    private GuiTextField search, numberField;
    private String editingId;
    private Tile mouseTile;
    private String navId;
    private boolean navTabs;
    private int lastMouseX = Integer.MIN_VALUE, lastMouseY;
    private Object2IntMap<CardFace> effective = new Object2IntOpenHashMap<>();
    private int[] keyQ = new int[4], keyE = new int[4];

    private static final List<CardFace> THEME_TILE_FACES = List.of(
            new CardFace("number", CardColor.RED, 1),
            new CardFace("number", CardColor.YELLOW, 2),
            new CardFace("number", CardColor.GREEN, 3),
            new CardFace("number", CardColor.BLUE, 4),
            new CardFace("wild_draw4", CardColor.WILD, -1));
    private static final List<CardFace> THEME_INFO_FACES = List.of(
            new CardFace("number", CardColor.RED, 5),
            new CardFace("number", CardColor.BLUE, 3),
            new CardFace("skip", CardColor.GREEN, -1),
            new CardFace("wild", CardColor.WILD, -1));
    private final Object2IntMap<CardPack.Entry> effectiveCounts = new Object2IntOpenHashMap<>();
    private int cachedContentHeight;
    private Tab builtTab;
    private String builtQuery, soundChoices;
    private long resources = -1, cardTypes = -1, cardPacks = -1, conflictRevision = -1;
    private long ruleRevision = -1, dependencyRevision = -1;
    private int prefCount = -1, soundPackCount = -1, soundSlotCount = -1;
    private final Map<TableConfig, ConfigView> configViews = new IdentityHashMap<>();
    private final String[] designNames = new String[DesignStore.SLOTS];
    private final TableConfig[] designConfigs = new TableConfig[DesignStore.SLOTS];
    private final Map<CardPack, List<CardFace>> packSamples = new HashMap<>();
    private final Map<CardPack.Entry, List<CardFace>> entrySamples = new HashMap<>();
    private final Int2ObjectMap<Map<String, List<String>>> wrappedText = new Int2ObjectOpenHashMap<>();

    private static class ConfigView {

        private final Map<String, Integer> rules, counts;
        private final List<String> packs;
        private final int deckSize;
        private List<CardFace> preview;
        private Set<String> activeConflicts;

        private ConfigView(TableConfig config) {
            rules = new HashMap<>(config.rules);
            counts = new HashMap<>(config.counts);
            packs = new ArrayList<>(config.packs);
            deckSize = config.effectiveDeckSize();
        }

        private boolean matches(TableConfig config) {
            return rules.equals(config.rules) && counts.equals(config.counts) && sameOrder(packs, config.packs);
        }
    }

    private static boolean sameOrder(List<?> cached, Collection<?> current) {
        if (cached.size() != current.size()) return false;
        Iterator<?> iterator = current.iterator();
        for (Object item : cached) if (!Objects.equals(item, iterator.next())) return false;
        return true;
    }

    private ConfigView configView(TableConfig config) {
        return configViews.computeIfAbsent(config, ConfigView::new);
    }

    private boolean expandedPalette;

    private void refreshTiles() {
        long nextResources = CardThemes.INSTANCE.resourceRevision();
        long nextTypes = CardTypes.revision(), nextPacks = CardPack.revision(), nextConflicts = Conflicts.revision();
        long nextRules = GameRules.revision(), nextDependencies = TableConfig.dependencyRevision();
        boolean catalogChanged = cardTypes != nextTypes || cardPacks != nextPacks
                || ruleRevision != nextRules
                || dependencyRevision != nextDependencies;
        boolean nextPalette = config.getBool(GameRules.EIGHT_COLORS);
        boolean paletteChanged = expandedPalette != nextPalette;
        expandedPalette = nextPalette;
        boolean contentChanged = catalogChanged || paletteChanged
                || resources != nextResources
                || conflictRevision != nextConflicts;
        if (catalogChanged || paletteChanged) {
            configViews.clear();
            packSamples.clear();
            entrySamples.clear();
            facePacks = null;
        }
        if (contentChanged) galleryCache = null;
        cardTypes = nextTypes;
        cardPacks = nextPacks;
        resources = nextResources;
        conflictRevision = nextConflicts;
        ruleRevision = nextRules;
        dependencyRevision = nextDependencies;
        boolean configChanged = configViews.entrySet()
                .removeIf(
                        entry -> !entry.getValue()
                                .matches(entry.getKey()));
        if (!configViews.containsKey(config)) configChanged = true;
        configView(config);
        boolean designsChanged = false;
        if (tab == Tab.DESIGNS) {
            for (int i = 0; i < DesignStore.SLOTS; i++) {
                DesignStore.Design design = DesignStore.get(i);
                TableConfig config = design == null ? null : design.config;
                String name = design == null ? null : design.name;
                if (designConfigs[i] != config || !Objects.equals(designNames[i], name)) designsChanged = true;
                designConfigs[i] = config;
                designNames[i] = name;
                if (config != null) configView(config);
            }
        }
        int nextPrefs = Prefs.all()
                .size(),
                nextSoundPacks = SoundBank.packs()
                        .size(),
                nextSoundSlots = SoundBank.slots()
                        .size();
        boolean extensionsChanged = prefCount != nextPrefs || soundPackCount != nextSoundPacks
                || soundSlotCount != nextSoundSlots;
        prefCount = nextPrefs;
        soundPackCount = nextSoundPacks;
        soundSlotCount = nextSoundSlots;
        boolean soundsChanged = !Objects.equals(soundChoices, MinoConfig.display.soundPacks);
        soundChoices = MinoConfig.display.soundPacks;
        if (builtTab == tab && Objects.equals(builtQuery, query)
                && !contentChanged
                && !configChanged
                && !designsChanged
                && !extensionsChanged
                && !(soundsChanged && tab == Tab.SOUNDS)) return;
        matchCache.clear();
        wrappedText.clear();
        buildTiles();
        int bottom = 0;
        for (Tile tile : tiles) bottom = Math.max(bottom, tile.y + tile.h);
        cachedContentHeight = bottom + 6;
        if (infoTile != null) {
            String id = infoTile.id;
            for (Tile tile : tiles) if (tile.id.equals(id)) infoTile = tile;
        }
        configViews.keySet()
                .removeIf(config -> {
                    if (config == this.config) return false;
                    for (TableConfig design : designConfigs) if (config == design) return false;
                    return true;
                });
        builtTab = tab;
        builtQuery = query;
    }

    private List<String> wrap(String text, int width) {
        return wrappedText.computeIfAbsent(width, key -> new HashMap<>())
                .computeIfAbsent(text, value -> fontRenderer.listFormattedStringToWidth(value, width));
    }

    public GameSettingsScreen(TableScreen parent, Tab initial) {
        this(parent, initial, (header, draft) -> Mino.NETWORK.sendToServer(
                new ApplySettings(parent.inventorySlots.windowId, header.getLong("settingsSession"), draft.toTag())));
        editSubmit = edit -> Mino.NETWORK.sendToServer(new ApplySettings(parent.inventorySlots.windowId,
                header.getLong("settingsSession"), edit, edit.kind() == SettingsEdit.Kind.APPLY ? config.toTag() : null));
    }

    public GameSettingsScreen(TableScreen parent, Tab initial, BiConsumer<NBTTagCompound, TableConfig> submit) {
        this.parent = parent;
        this.submit = submit;
        this.tab = initial;
        if (initial == Tab.GALLERY) query = "";
        for (Tab t : Tab.values()) scrolls.put(t, new SmoothScroll());
    }

    public static GameSettingsScreen preview() {
        GameSettingsScreen screen = new GameSettingsScreen(null, Tab.valueOf(System.getProperty("minopp.uiPreviewTab", "PACKS")),
                (header, draft) -> {
                    header.setTag("tableConfig", draft.toTag());
                    header.setInteger("seatCount", draft.getInt(GameRules.MAX_PLAYERS));
                    header.setInteger("occupied", Math.min(header.getInteger("occupied"), draft.getInt(GameRules.MAX_PLAYERS)));
                });
        TableConfig config = new TableConfig();
        config.set(GameRules.MAX_PLAYERS, 8);
        config.setPackEnabled(CardPack.NO_MERCY, true);
        config.setCount("weekend:wild_time_balloon", 2);
        NBTTagCompound header = new NBTTagCompound();
        header.setBoolean("manager", true);
        header.setInteger("occupied", 5);
        header.setInteger("seatCount", 8);
        header.setTag("tableConfig", config.toTag());
        screen.updateHeader(header);
        screen.previewTabs = new PreviewTabs(System.getProperty("minopp.uiPreviewTab") == null, System.currentTimeMillis());
        return screen;
    }

    private void backToLobby() {
        if (parent != null) parent.backToLobby();
        else mc.displayGuiScreen(null);
    }

    public void updateGame(CardGame game) {
        countdownGame = game;
    }

    public void updateHeader(NBTTagCompound next) {
        long version = next.getLong("settingsView");
        if (header == null || revision != version) config.fromTag(next.getCompoundTag("tableConfig"));
        revision = version;
        header = next;
    }

    private boolean editable() {
        return !header.getBoolean("activeGame");
    }

    private void saveConfig() {
        saveConfig(SettingsEdit.APPLY);
    }

    private void saveConfig(SettingsEdit edit) {
        if (editSubmit != null) editSubmit.accept(edit);
        else submit.accept(header, config);
    }

    private String description(CardFace face) {
        String key = "game.minopp.card.type." + face.typeId + ".desc";
        return tr(I18n.hasKey(key) ? key : "gui.minopp.hand.card_number");
    }

    private static String tr(String key, Object... args) {
        return Chat.translatable(key, args)
                .getFormattedText();
    }

    private static boolean hasTr(String key) {
        return !I18n.format(key)
                .equals(key);
    }

    @Override
    public void initGui() {
        builtTab = null;
        Keyboard.enableRepeatEvents(true);
        int margin = 8;
        showInfo = width >= 380;
        infoW = showInfo ? Math.max(110, Math.min(170, (int) (width * 0.3))) : 0;
        infoX = width - margin - infoW;
        contentX = margin;
        contentY = 62;
        contentW = (showInfo ? infoX - 6 : width - margin) - contentX;
        contentH = height - 30 - contentY;
        search = new GuiTextField(0, fontRenderer, 10, height - 21, Math.min(150, width / 3), 14);
        search.setMaxStringLength(40);
        search.setText(query);
        numberField = null;
        editingId = null;
    }

    private int viewX() {
        return contentX + 6;
    }

    private int viewY() {
        return contentY + 6;
    }

    private int viewW() {
        return contentW - 18;
    }

    private int viewH() {
        return contentH - 12;
    }

    private int grid(List<Tile> list, int startY, int tileW, int tileH, int gap) {
        int cols = Math.max(1, (viewW() + gap) / (tileW + gap));
        int used = cols * tileW + (cols - 1) * gap;
        int x0 = (viewW() - used) / 2;
        int i = 0;
        int y = startY;
        for (Tile t : list) {
            t.x = x0 + (i % cols) * (tileW + gap);
            t.y = startY + (i / cols) * (tileH + gap);
            t.w = tileW;
            t.h = tileH;
            y = t.y + tileH + gap;
            i++;
        }
        return list.isEmpty() ? startY : y;
    }

    private int header(String text, int y) {
        Tile h = new Tile("h:" + text + y, Kind.HEADER, null);
        h.title = text;
        h.x = 0;
        h.y = y;
        h.w = viewW();
        h.h = 14;
        tiles.add(h);
        return y + 18;
    }

    private void buildTiles() {
        tiles.clear();
        TableConfig cfg = config;
        // Reserve 5px above tiles for badges and hover glow.
        int y = 8;
        switch (tab) {
            case DESIGNS -> {
                List<Tile> list = new ArrayList<>();
                for (int i = 0; i < DesignStore.SLOTS; i++) {
                    DesignStore.Design d = DesignStore.get(i);
                    Tile t = new Tile("design:" + i, Kind.DESIGN, i);
                    if (d != null) {
                        t.title = tr("gui.minopp.design.name", d.name);
                        t.desc.add(describePacks(d.config));
                        t.desc.add(
                                tr(
                                        "gui.minopp.design.summary",
                                        configView(d.config).deckSize,
                                        d.config.getInt(GameRules.MAX_PLAYERS)));
                        t.controls.add(tr("gui.minopp.controls.design_apply"));
                        t.controls.add(tr("gui.minopp.controls.design_overwrite"));
                        t.controls.add(tr("gui.minopp.controls.design_delete"));
                    } else {
                        t.title = tr("gui.minopp.design.empty");
                        t.desc.add(tr("gui.minopp.design.empty.desc"));
                        t.controls.add(tr("gui.minopp.controls.design_save"));
                    }
                    list.add(t);
                }
                place(list, y, 112, 72, 8);
            }
            case PACKS -> {
                List<Tile> list = new ArrayList<>();
                for (CardPack pack : CardPack.all()) {
                    if (pack.backSideOnly) continue;
                    Tile t = new Tile("pack:" + pack.id, Kind.PACK, pack);
                    t.title = tr(pack.langKey());
                    t.desc.add(tr(pack.langKey() + ".desc"));
                    t.desc.add(tr("gui.minopp.pack.players", pack.minPlayers, pack.maxPlayers));
                    t.controls.add(tr("gui.minopp.controls.pack_left"));
                    t.controls.add(tr("gui.minopp.controls.pack_right"));
                    list.add(t);
                }
                place(list, y, 64, 70, 8);
            }
            case RULES -> {
                for (GameRules.Category cat : RulePage.HOUSE_GROUPS) {
                    String name = tr(
                            "gui.minopp.rule_category." + cat.name()
                                    .toLowerCase());
                    List<Tile> list = filter(ruleTiles(cat), name);
                    if (list.isEmpty()) continue;
                    y = header(name, y);
                    tiles.addAll(list);
                    y = grid(list, y, RulePage.TILE_WIDTH, RulePage.TILE_HEIGHT, RulePage.GAP) + 2;
                }
            }
            case CARDS -> {
                effectiveCounts.clear();
                effective = new Object2IntOpenHashMap<>();
                for (boolean back : new boolean[]{false, true}) {
                    cfg.faceCounts(back)
                            .forEach((face, count) -> {
                                if (count > 0) effective.merge(face, count, Integer::sum);
                            });
                }
                Set<CardFace> shown = new HashSet<>();
                for (CardPack pack : CardPack.all()) {
                    String packName = tr(pack.langKey());
                    List<Tile> list = new ArrayList<>();
                    for (CardPack.Entry entry : pack.entries) {
                        List<CardFace> faces = pack.faces(entry.key(), expandedPalette);
                        if (shown.containsAll(faces)) continue;
                        shown.addAll(faces);
                        Tile t = new Tile(
                                "card:" + TableConfig.countKey(pack, entry),
                                Kind.CARD,
                                new Object[]{pack, entry});
                        t.searchExtra = packName;
                        CardType type = CardTypes.get(entry.typeId());
                        t.title = type.numbered ? tr("gui.minopp.cards.numbers", numbers(entry.numbers()))
                                : tr("game.minopp.card.type." + entry.typeId());
                        t.desc.add(description(faces.get(0)));
                        int def = entry.count();
                        int c = effectiveCount(pack, entry);
                        if (entry.single()) {
                            t.desc.add(
                                    tr(
                                            "gui.minopp.cards.count_wild",
                                            entry.totalCards(c, expandedPalette),
                                            entry.totalCards(def, expandedPalette)));
                        } else {
                            t.desc
                                    .add(tr("gui.minopp.cards.count_color", c, entry.totalCards(c, expandedPalette), def));
                        }
                        String linked = ruleNames(TableConfig.rulesForCard(entry.typeId()));
                        if (!linked.isEmpty()) t.desc.add(tr("gui.minopp.cards.enables", linked));
                        String others = sharedWith(pack, faces);
                        if (!others.isEmpty()) t.desc.add(tr("gui.minopp.cards.shared", others));
                        conflicts(t, Conflicts.card(entry.typeId()), cfg);
                        t.controls.add(tr("gui.minopp.controls.card_left"));
                        t.controls.add(tr("gui.minopp.controls.card_right"));
                        t.controls.add(tr("gui.minopp.controls.card_ctrl"));
                        list.add(t);
                    }
                    list = filter(list, packName);
                    if (list.isEmpty()) continue;
                    y = header(packName, y);
                    tiles.addAll(list);
                    y = grid(list, y, 34, 52, 6) + 2;
                }
            }
            case TABLE -> {
                String name = tr("gui.minopp.rule_category.table");
                List<Tile> list = filter(ruleTiles(GameRules.Category.TABLE), name);
                if (!list.isEmpty()) {
                    y = header(name, y);
                    tiles.addAll(list);
                    y = grid(list, y, RulePage.TILE_WIDTH, RulePage.TILE_HEIGHT, RulePage.GAP) + 2;
                }
                if (query.isEmpty()) {
                    Tile info = new Tile("deckinfo", Kind.INFO, null);
                    info.title = tr("gui.minopp.table.deck_title");
                    tiles.add(info);
                    info.x = 0;
                    info.y = y;
                    info.w = viewW();
                    info.h = 40;
                }
            }
            case STYLE -> {
                List<Tile> list = new ArrayList<>();
                for (CardThemes.Theme theme : CardThemes.INSTANCE.all()) {
                    Tile t = new Tile("theme:" + theme.id(), Kind.THEME, theme);
                    String nameKey = "gui.minopp.theme." + theme.id();
                    t.title = I18n.hasKey(nameKey) ? tr(nameKey) : theme.name();
                    t.desc.add(tr("gui.minopp.style.desc"));
                    t.controls.add(tr("gui.minopp.controls.theme"));
                    list.add(t);
                }
                place(list, y, 112, 72, 8);
            }
            case PERSONAL -> {
                List<Tile> list = new ArrayList<>();
                for (Prefs.Pref p : Prefs.all()) {
                    Tile t = new Tile("pref:" + p.id(), Kind.PREF, p);
                    t.title = tr(p.langKey());
                    t.desc.add(tr(p.langKey() + ".desc"));
                    t.controls.add(tr(switch (p.type()) {
                        case BOOL -> "gui.minopp.controls.rule_toggle";
                        case CHOICE -> "gui.minopp.controls.pref_choice";
                        case INT -> "gui.minopp.controls.pref_int";
                    }));
                    list.add(t);
                }
                for (Tile t : filter(list, "")) {
                    t.x = 0;
                    t.y = y;
                    t.w = viewW() - 4;
                    t.h = 18;
                    tiles.add(t);
                    y += 21;
                }
            }
            case SOUNDS -> {
                String packsName = tr("gui.minopp.sound.packs");
                List<Tile> packs = new ArrayList<>();
                for (SoundBank.Pack pack : SoundBank.packs()) {
                    Tile t = new Tile("soundpack:" + pack.id(), Kind.SOUND_PACK, pack.id());
                    t.title = tr(pack.langKey());
                    if (hasTr(pack.langKey() + ".desc")) t.desc.add(tr(pack.langKey() + ".desc"));
                    t.controls.add(tr("gui.minopp.controls.sound_pack"));
                    packs.add(t);
                }
                packs = filter(packs, packsName);
                if (!packs.isEmpty()) {
                    y = header(packsName, y);
                    tiles.addAll(packs);
                    y = grid(packs, y, 76, 62, 6) + 2;
                }
                Set<String> groups = new LinkedHashSet<>(List.of("game", "effects"));
                for (SoundBank.Slot s : SoundBank.slots()) groups.add(s.group());
                for (String group : groups) {
                    String groupKey = "gui.minopp.sound.group." + group;
                    String groupName = hasTr(groupKey) ? tr(groupKey) : group;
                    List<Tile> list = new ArrayList<>();
                    for (SoundBank.Slot s : SoundBank.slots()) {
                        if (!s.group()
                                .equals(group)) continue;
                        Tile t = new Tile("sound:" + s.id(), Kind.SOUND, s);
                        t.searchExtra = groupName;
                        t.title = tr(s.langKey());
                        t.desc.add(
                                tr(
                                        "gui.minopp.sound.using",
                                        tr(
                                                SoundBank.getPack(SoundBank.choice(s.id()))
                                                        .langKey())));
                        t.controls.add(tr("gui.minopp.controls.sound"));
                        list.add(t);
                    }
                    list = filter(list, groupName);
                    if (list.isEmpty()) continue;
                    y = header(groupName, y);
                    tiles.addAll(list);
                    y = grid(list, y, 76, 62, 6) + 2;
                }
            }
            case GALLERY -> {
                // Reuse tiles across filtering and layout passes.
                if (galleryCache == null) galleryCache = buildGallery();
                for (Map.Entry<String, List<Tile>> e : galleryCache.entrySet()) {
                    List<Tile> list = filter(e.getValue(), e.getKey());
                    if (list.isEmpty()) continue;
                    y = header(e.getKey(), y);
                    tiles.addAll(list);
                    y = grid(list, y, 34, 52, 6) + 2;
                }
            }
        }
    }

    private Map<String, List<Tile>> galleryCache;

    private Map<String, List<Tile>> buildGallery() {
        Map<String, List<Tile>> out = new LinkedHashMap<>();
        Map<String, List<CardType>> byPack = new LinkedHashMap<>();
        for (CardPack pack : CardPack.all()) byPack.put(pack.id, new ArrayList<>());
        for (CardType type : CardTypes.all()) {
            if (type.id.equals(HandMask.HIDDEN_TYPE)) continue;
            List<CardType> into = byPack.get(CardPack.alias(type.packId));
            if (into != null) into.add(type);
        }
        for (Map.Entry<String, List<CardType>> e : byPack.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            CardPack pack = CardPack.get(e.getKey());
            String packName = tr(pack.langKey());
            List<Tile> list = new ArrayList<>();
            for (CardType type : e.getValue()) {
                boolean dark = pack.backSideOnly;
                CardFace face = new CardFace(
                        type.id,
                        type.wild ? CardColor.WILD : dark ? CardColor.PINK : CardColor.RED,
                        type.numbered ? 7 : -1);
                Tile t = new Tile("gallery:" + type.id, Kind.GALLERY, face);
                t.searchExtra = packName;
                t.title = tr("game.minopp.card.type." + type.id);
                t.desc.add(
                        tr(
                                "gui.minopp.gallery.points",
                                type.numbered ? tr("gui.minopp.gallery.face_value") : CardGame.formatPoints(type.points)));
                t.desc.add(description(face));
                List<String> packs = new ArrayList<>();
                for (CardPack p : CardPack.all()) {
                    for (CardPack.Entry entry : p.entries) {
                        if (entry.typeId()
                                .equals(type.id) && !packs.contains(tr(p.langKey()))) packs.add(tr(p.langKey()));
                    }
                }
                if (!packs.isEmpty()) t.desc.add(tr("gui.minopp.gallery.packs", String.join(", ", packs)));
                conflicts(t, Conflicts.card(type.id), null);
                list.add(t);
            }
            out.put(packName, list);
        }
        return out;
    }

    /**
     * Prefs shown as a text box instead of a slider; switched by the button next to them.
     */
    private static final Set<String> typingPrefs = new HashSet<>();
    private final Map<String, GuiTextField> prefFields = new HashMap<>();
    private Prefs.Pref dragPref;
    private int dragX1, dragX2;
    private int prefMouseX, prefMouseY;

    private void prefMouse(int mouseX, int mouseY) {
        prefMouseX = mouseX - viewX();
        prefMouseY = (int) (mouseY - viewY()
                + scrolls.get(tab)
                .offset());
    }

    private static Prefs.Pref pref(String id) {
        return Prefs.get(id);
    }

    /**
     * Where a row's parts start: control, control end, slider/text switch, reset button.
     */
    private int[] prefLayout(Tile t, Prefs.Pref p) {
        if (t.prefLayout != null) return t.prefLayout;
        int resetW = Math.max(32, fontRenderer.getStringWidth(tr("controls.reset")) + 12);
        int reset = t.x + t.w - resetW;
        int mode = p.type() == Prefs.Type.INT ? reset - 3 - t.h : reset;
        int start = t.x + Math.max(70, t.w * 2 / 5);
        t.prefLayout = new int[]{start, mode - 3, mode, reset};
        return t.prefLayout;
    }

    private boolean inRow(int x1, int y1, int x2, int y2) {
        return prefMouseX >= x1 && prefMouseX < x2 && prefMouseY >= y1 && prefMouseY < y2;
    }

    // the HUD can be dragged anywhere on screen; typing still reaches the full range
    private int sliderMin(Prefs.Pref p) {
        return p.id()
                .equals("hudX")
                || p.id()
                .equals("hudY") ? 0 : p.min();
    }

    private int sliderMax(Prefs.Pref p) {
        return p.id()
                .equals("hudX") ? width - 20
                : p.id()
                .equals("hudY") ? height - 20 : p.max();
    }

    private static String prefValue(Prefs.Pref p, int v) {
        return p.format(v);
    }

    private GuiTextField prefField(Prefs.Pref p) {
        return prefFields.computeIfAbsent(p.id(), id -> {
            GuiTextField f = new GuiTextField(0, fontRenderer, 0, 0, 40, 14);
            f.setMaxStringLength(6);
            f.setText(String.valueOf(p.value()));
            return f;
        });
    }

    private void commitPrefField(String id) {
        GuiTextField f = prefFields.get(id);
        Prefs.Pref p = pref(id);
        try {
            p.change(Integer.parseInt(f.getText()));
        } catch (NumberFormatException ignored) {
        }
        f.setFocused(false);
        f.setText(String.valueOf(p.value()));
    }

    private void drawPrefRow(Tile t, float hoverA) {
        Prefs.Pref p = (Prefs.Pref) t.payload;
        int v = p.value();
        int[] l = prefLayout(t, p);
        int y1 = t.y, y2 = t.y + t.h;
        UiDraw.roundRect(t.x, y1, t.x + t.w, y2, 4, (0x30 + (int) (hoverA * 0x40)) << 24);
        UiDraw.marquee(
                fontRenderer,
                t.title,
                t.x + 6,
                y1 + (t.h - 8) / 2f,
                l[0] - t.x - 12,
                1f,
                v == p.def() ? 0xFFFFFFFF : 0xFFFFE070);
        switch (p.type()) {
            case BOOL -> rowButton(
                    l[0],
                    y1 + 1,
                    l[1],
                    y2 - 1,
                    tr(v != 0 ? "options.on" : "options.off"),
                    v != 0 ? 0xFF55FF55 : 0xFFFF5555,
                    true);
            case CHOICE -> rowButton(
                    l[0],
                    y1 + 1,
                    l[1],
                    y2 - 1,
                    tr(
                            p.langKey() + "."
                                    + p.choices()
                                    .get(v)),
                    0xFFFFFFFF,
                    true);
            case INT -> {
                boolean typing = typingPrefs.contains(p.id());
                if (typing) {
                    GuiTextField f = prefField(p);
                    if (!f.isFocused() && !f.getText()
                            .equals(String.valueOf(v))) f.setText(String.valueOf(v));
                    f.x = l[0] + 1;
                    f.y = y1 + 2;
                    f.width = l[1] - l[0] - 2;
                    f.height = t.h - 4;
                    f.drawTextBox();
                } else {
                    slider(p, l[0], y1 + 1, l[1], y2 - 1, v);
                }
                rowButton(l[2], y1 + 1, l[3] - 3, y2 - 1, "", 0, true);
                modeGlyph((l[2] + l[3] - 3) / 2, (y1 + y2) / 2, typing);
            }
        }
        boolean changed = v != p.def();
        rowButton(l[3], y1 + 1, t.x + t.w, y2 - 1, tr("controls.reset"), changed ? 0xFFFFFFFF : 0xFF8A7070, changed);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void rowButton(int x1, int y1, int x2, int y2, String text, int color, boolean enabled) {
        boolean hot = enabled && inRow(x1, y1, x2, y2);
        if (!enabled) UiDraw.roundFrame(x1, y1, x2, y2, 3, 1, 0xFF2A0C0C, 0xFF4A2222, 0xFF361818);
        else UiDraw.roundFrame(
                x1,
                y1,
                x2,
                y2,
                3,
                1,
                hot ? UiDraw.GLOW : 0xFF1A0606,
                hot ? 0xFFB03A30 : 0xFF84261E,
                hot ? 0xFF7A2018 : 0xFF581410);
        if (!text.isEmpty()) UiDraw
                .fittedCentered(fontRenderer, text, (x1 + x2) / 2f, y1 + (y2 - y1 - 8) / 2f + 1, x2 - x1 - 6, color);
    }

    private void modeGlyph(int cx, int cy, boolean typing) {
        UiDraw.icon(typing ? "mode_slider" : "mode_text", cx - 8, cy - 8, 16);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void slider(Prefs.Pref p, int x1, int y1, int x2, int y2, int v) {
        int lo = sliderMin(p), hi = sliderMax(p);
        float f = hi > lo ? Math.max(0f, Math.min(1f, (v - lo) / (float) (hi - lo))) : 0f;
        boolean hot = dragPref == p || inRow(x1, y1, x2, y2);
        UiDraw.roundFrame(x1, y1, x2, y2, 3, 1, hot ? UiDraw.GLOW : 0xFF1A0606, 0xFF2A0A0A, 0xFF1A0606);
        int fill = x1 + 1 + Math.round((x2 - x1 - 2) * f);
        if (fill > x1 + 2) UiDraw.roundRect(x1 + 1, y1 + 1, fill, y2 - 1, 2, 0xFFC04A34, 0xFF8A2A1C);
        int k = Math.max(x1 + 3, Math.min(x2 - 3, fill));
        UiDraw.roundFrame(k - 3, y1 - 1, k + 3, y2 + 1, 2, 1, 0xFF202020, 0xFFF4F4F4, 0xFFB4B4B4);
        UiDraw.fittedCentered(
                fontRenderer,
                prefValue(p, v),
                (x1 + x2) / 2f,
                y1 + (y2 - y1 - 8) / 2f + 1,
                x2 - x1 - 6,
                0xFFFFFFFF);
    }

    private void dragSlider() {
        Prefs.Pref p = dragPref;
        float f = Math.max(0f, Math.min(1f, (prefMouseX - dragX1) / (float) Math.max(1, dragX2 - dragX1)));
        int lo = sliderMin(p), hi = sliderMax(p);
        p.apply(lo + Math.round(f * (hi - lo) / p.step()) * p.step());
    }

    private void clickPrefRow(Tile t, int button, boolean shift, boolean ctrl) {
        Prefs.Pref p = (Prefs.Pref) t.payload;
        int v = p.value();
        if (navId != null) {
            int dir = button == 1 ? -1 : 1;
            p.change(switch (p.type()) {
                case BOOL -> v == 0 ? 1 : 0;
                case CHOICE -> v + dir;
                case INT -> ctrl ? p.def() : v + dir * p.step() * (shift ? 10 : 1);
            });
            click();
            return;
        }
        int[] l = prefLayout(t, p);
        int mx = prefMouseX;
        if (mx >= l[3]) {
            if (v != p.def()) {
                p.change(p.def());
                click();
            }
            return;
        }
        if (mx < l[0]) return;
        switch (p.type()) {
            case BOOL -> p.change(v == 0 ? 1 : 0);
            case CHOICE -> p.change(v + (button == 1 ? -1 : 1));
            case INT -> {
                if (mx >= l[2]) {
                    if (!typingPrefs.remove(p.id())) {
                        typingPrefs.add(p.id());
                        GuiTextField f = prefField(p);
                        f.setText(String.valueOf(v));
                        f.setFocused(true);
                        f.setCursorPositionEnd();
                    }
                } else if (mx < l[1]) {
                    if (typingPrefs.contains(p.id())) {
                        GuiTextField f = prefField(p);
                        if (button == 1) f.setText("");
                        f.mouseClicked(mx, prefMouseY, 0);
                        return;
                    }
                    dragPref = p;
                    dragX1 = l[0] + 3;
                    dragX2 = l[1] - 3;
                    dragSlider();
                    return;
                } else return;
            }
        }
        click();
    }

    private void place(List<Tile> list, int y, int tileW, int tileH, int gap) {
        list = filter(list, "");
        tiles.addAll(list);
        grid(list, y, tileW, tileH, gap);
    }

    private List<Tile> filter(List<Tile> list, String groupName) {
        if (query.isEmpty()) return list;
        if (!groupName.isEmpty() && cachedMatch("group:" + groupName, groupName)) return list;
        List<Tile> out = new ArrayList<>();
        for (Tile t : list) {
            Boolean match = matchCache.get(t.id);
            if (match != null) {
                if (match) out.add(t);
                continue;
            }
            StringBuilder sb = new StringBuilder(t.title).append('\n')
                    .append(t.searchExtra);
            for (String d : t.desc)
                sb.append('\n')
                        .append(d);
            if (cachedMatch(t.id, sb.toString())) out.add(t);
        }
        return out;
    }

    private boolean cachedMatch(String id, String text) {
        Boolean b = matchCache.get(id);
        if (b == null) {
            b = SearchMatch.matches(text, query);
            matchCache.put(id, b);
        }
        return b;
    }

    private int effectiveCount(CardPack pack, CardPack.Entry entry) {
        if (effectiveCounts.containsKey(entry)) return effectiveCounts.getInt(entry);
        int count = 0;
        for (CardFace face : pack.faces(entry.key(), expandedPalette)) count = Math.max(count, effective.getInt(face));
        effectiveCounts.put(entry, count);
        return count;
    }

    private static String ruleNames(String[] ids) {
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            GameRules.Rule r = GameRules.get(id);
            if (r == null) continue;
            if (sb.length() > 0) sb.append(", ");
            sb.append(tr(r.langKey()));
        }
        return sb.toString();
    }

    private Map<CardFace, Set<CardPack>> facePacks;

    private String sharedWith(CardPack owner, List<CardFace> faces) {
        if (facePacks == null) {
            facePacks = new HashMap<>();
            for (CardPack pack : CardPack.all())
                for (CardPack.Entry e : pack.entries)
                    for (CardFace f : pack.faces(e.key(), expandedPalette))
                        facePacks.computeIfAbsent(f, k -> new LinkedHashSet<>())
                                .add(pack);
        }
        Set<String> names = new LinkedHashSet<>();
        for (CardFace f : faces)
            for (CardPack pack : facePacks.getOrDefault(f, Set.of())) if (pack != owner) names.add(tr(pack.langKey()));
        return String.join(", ", names);
    }

    private List<Tile> ruleTiles(GameRules.Category cat) {
        List<Tile> list = new ArrayList<>();
        for (GameRules.Rule r : GameRules.byCategory(cat)) {
            Tile t = new Tile("rule:" + r.id(), Kind.RULE, r);
            t.title = tr(r.langKey());
            t.desc.add(tr(r.langKey() + ".desc"));
            String needs = ruleNames(TableConfig.requiredRules(r.id()));
            if (!needs.isEmpty()) t.desc.add(tr("gui.minopp.rule.needs", needs));
            conflicts(t, Conflicts.rule(r.id()), config);
            if (r.bool()) {
                t.controls.add(tr("gui.minopp.controls.rule_toggle"));
            } else {
                int[] presets = GameRules.presets(r.id());
                if (presets != null) {
                    StringBuilder sb = new StringBuilder();
                    for (int p : presets) {
                        if (sb.length() > 0) sb.append(" / ");
                        sb.append(ruleValue(r, p));
                    }
                    t.desc.add(tr("gui.minopp.rule.presets", sb.toString()));
                    t.controls.add(
                            tr(
                                    GameRules.isChoice(r.id()) ? "gui.minopp.controls.rule_choice"
                                            : "gui.minopp.controls.rule_preset"));
                } else {
                    t.desc.add(tr("gui.minopp.rule.range", r.min(), r.max()));
                    t.controls.add(tr("gui.minopp.controls.rule_int"));
                }
                if (!GameRules.isChoice(r.id())) t.controls.add(tr("gui.minopp.controls.rule_input"));
            }
            list.add(t);
        }
        return list;
    }

    private String ruleValue(GameRules.Rule rule, int value) {
        String label = GameRules.valueLangKey(rule.id(), value);
        if (label != null) return tr(label);
        if (rule.id()
                .equals(GameRules.TURN_TIME_LIMIT)) {
            return value == 0 ? tr("gui.minopp.rule.turnTimeLimit.unlimited")
                    : tr("gui.minopp.rule.turnTimeLimit.seconds", value);
        }
        if (value == 0 && rule.id()
                .equals(GameRules.SCORE_TARGET)) return tr("gui.minopp.rule.scoreTarget.single");
        return String.valueOf(value);
    }

    private static String numbers(int[] numbers) {
        if (numbers.length == 0) return "";
        if (numbers.length > 3 && numbers[numbers.length - 1] - numbers[0] == numbers.length - 1) {
            return numbers[0] + "-" + numbers[numbers.length - 1];
        }
        StringBuilder sb = new StringBuilder();
        for (int n : numbers) {
            if (sb.length() > 0) sb.append(',');
            sb.append(n);
        }
        return sb.toString();
    }

    private static String describePacks(TableConfig cfg) {
        StringBuilder sb = new StringBuilder();
        for (String id : cfg.packs) {
            CardPack p = CardPack.get(id);
            if (p == null) continue;
            if (sb.length() > 0) sb.append(" + ");
            sb.append(tr(p.langKey()));
        }
        if (!cfg.counts.isEmpty()) sb.append(" (+")
                .append(cfg.counts.size())
                .append(')');
        return sb.toString();
    }

    private int contentHeight() {
        return cachedContentHeight;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (previewTabs != null)
            tab = Tab.values()[previewTabs.advance(tab.ordinal(), Tab.values().length, System.currentTimeMillis())];
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;

        refreshTiles();
        SmoothScroll scroll = scrolls.get(tab);
        scroll.setBounds(contentHeight(), viewH());
        float offset = scroll.update();

        UiDraw.background(width, height);
        UiDraw.outlinedText(
                fontRenderer,
                tr(tab == Tab.GALLERY ? "gui.minopp.hand.encyclopedia" : "gui.minopp.settings.title"),
                10,
                8,
                2f,
                UiDraw.TITLE_YELLOW,
                UiDraw.OUTLINE_DARK);
        String sub = !editable() ? TextFormatting.RED + tr("gui.minopp.settings.locked")
                : tr(
                "gui.minopp.settings.subtitle",
                header.getInteger("occupied"),
                header.getInteger("seatCount"));
        fontRenderer.drawStringWithShadow(sub, width - 10 - fontRenderer.getStringWidth(sub), 14, 0xFFFFFFFF);
        if (mc.player != null)
            countdown.draw(countdownGame, mc.player.getUniqueID(), width * 3 / 4, 22, width / 2 - 20);

        drawTabs(mouseX, mouseY, dt);

        UiDraw.panel(contentX, contentY, contentX + contentW, contentY + contentH);
        if (lastMouseX != Integer.MIN_VALUE && (mouseX != lastMouseX || mouseY != lastMouseY)) {
            navId = null;
            navTabs = false;
        }
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        hovered = null;
        mouseTile = null;
        boolean inView = mouseX >= viewX() && mouseX < viewX() + viewW()
                && mouseY >= viewY()
                && mouseY < viewY() + viewH();
        prefMouse(mouseX, mouseY);
        UiDraw.scissor(viewX() - 5, viewY() - 4, viewW() + 10, viewH() + 4);
        GL11.glPushMatrix();
        GL11.glTranslatef(viewX(), viewY() - offset, 0);
        Tile editing = null;
        valuePills.clear();
        for (Tile t : tiles) {
            if (t.id.equals(editingId)) editing = t;
            int sx = viewX() + t.x, sy = (int) (viewY() + t.y - offset);
            if (sy + t.h < viewY() - 10 || sy > viewY() + viewH() + 10) continue;
            boolean mouseOver = inView && !scroll.isDragging()
                    && t.kind != Kind.HEADER
                    && mouseX >= sx
                    && mouseX < sx + t.w
                    && mouseY >= sy
                    && mouseY < sy + t.h;
            if (mouseOver) mouseTile = t;
            boolean hover = navId != null ? t.id.equals(navId) : mouseOver;
            if (hover) hovered = t;
            float a = hoverAnim.getFloat(t.id);
            a += ((hover ? 1f : 0f) - a) * Math.min(1, dt * 16);
            hoverAnim.put(t.id, a);
            drawTile(t, a, hover);
        }
        for (ValuePill pill : valuePills) valuePill(pill.value(), pill.x(), pill.y(), pill.custom());
        GL11.glPopMatrix();
        UiDraw.endScissor();
        if (editingId != null) {
            if (editing == null || !editable()) {
                closeEditor(editing != null);
            } else {
                int sy = (int) (viewY() + editing.y - offset);
                numberField.x = viewX() + editing.x + editing.w / 2 - 16;
                numberField.y = sy + editing.h - (editing.kind == Kind.CARD ? 12 : 25);
                if (numberField.y > viewY() - 8 && numberField.y < viewY() + viewH()) {
                    GL11.glPushMatrix();
                    GL11.glTranslatef(0, 0, 120);
                    numberField.drawTextBox();
                    GL11.glPopMatrix();
                }
            }
        }
        int barX = contentX + contentW - 9;
        boolean barHover = mouseX >= barX - 3 && mouseX <= barX + 7 && mouseY >= viewY() && mouseY <= viewY() + viewH();
        scroll.drawBar(barX, viewY(), viewH(), barHover);

        if (hovered != infoTile && hovered != null) {
            infoTile = hovered;
            hoverStart = System.currentTimeMillis();
        }
        if (showInfo) drawInfoPanel();
        drawBottomBar(mouseX, mouseY);

        boolean rowTip = hovered == null || hovered.kind != Kind.PREF
                || dragPref == null && prefMouseX < prefLayout(hovered, (Prefs.Pref) hovered.payload)[0];
        if (hovered != null && rowTip
                && (navId == null || !showInfo)
                && System.currentTimeMillis() - hoverStart > 350) {
            if (hovered.tooltip == null) {
                hovered.tooltip = new ArrayList<>();
                hovered.tooltip.add(hovered.title);
                for (String d : hovered.desc) hovered.tooltip.addAll(wrap(d, 200));
                hovered.tooltip.addAll(hovered.warn);
                for (String c : hovered.controls) hovered.tooltip.add(TextFormatting.GRAY + c);
            }
            List<String> lines = hovered.tooltip;
            int tx = mouseX, ty = mouseY;
            if (navId != null) {
                tx = viewX() + hovered.x + hovered.w;
                ty = (int) (viewY() + hovered.y - offset);
            }
            UiDraw.tooltip(fontRenderer, lines, tx, ty, width, height);
        }
    }

    private int tabWidth() {
        // Allow long tab names to extend over the info column.
        return Math.min(64, (width - 8 - contentX - 32) / Tab.values().length - 2);
    }

    private int tabX(int i) {
        return contentX + 14 + i * (tabWidth() + 2);
    }

    private void drawTabs(int mouseX, int mouseY, float dt) {
        int tw = tabWidth();
        keyQ = keyCap("Q", contentX, 39, mouseX, mouseY);
        keyE = keyCap("E", tabX(Tab.values().length), 39, mouseX, mouseY);
        for (Tab t : Tab.values()) {
            int x = tabX(t.ordinal()), y = 32;
            boolean sel = t == tab;
            boolean hover = mouseX >= x && mouseX < x + tw && mouseY >= y && mouseY < y + 28;
            if (sel && navTabs) {
                float pulse = 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() % 100000L / 160.0);
                UiDraw.roundRect(
                        x - 4,
                        y - 4,
                        x + tw + 4,
                        y + 32,
                        8,
                        ((int) (pulse * 220) << 24) | (UiDraw.GLOW & 0xFFFFFF));
            }
            if (sel) {
                UiDraw.roundFrame(x - 1, y - 1, x + tw + 1, y + 29, 5, 2, UiDraw.GLOW, 0xFFE0402A, 0xFFA01A14);
            } else {
                UiDraw.roundRect(
                        x,
                        y,
                        x + tw,
                        y + 28,
                        5,
                        hover ? 0xD0A02020 : 0xB0801414,
                        hover ? 0xD0701010 : 0xB0600C0C);
            }
            UiDraw.icon(t.icon, x + tw / 2f - 8, y + 1, 16);
            UiDraw.fittedCentered(
                    fontRenderer,
                    t.label(),
                    x + tw / 2f,
                    y + 18,
                    tw - 4,
                    sel ? UiDraw.TITLE_YELLOW : 0xFFFFFFFF);
        }
    }

    private int[] keyCap(String key, int x, int y, int mouseX, int mouseY) {
        int w = 11, h = 13;
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        UiDraw.roundFrame(
                x,
                y,
                x + w,
                y + h,
                2,
                1,
                hover ? UiDraw.GLOW : 0xFF8A8A8A,
                hover ? 0xFF5A5A5A : 0xFF3A3A3A,
                0xFF2A2A2A);
        fontRenderer.drawString(key, x + 3, y + 3, hover ? 0xFFFFFFFF : 0xFFE0E0E0);
        GL11.glColor4f(1, 1, 1, 1);
        return new int[]{x, y, w, h};
    }

    private static boolean inside(int[] r, int mx, int my) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    private void drawTile(Tile t, float hoverA, boolean hovered) {
        TableConfig cfg = config;
        boolean editable = editable();
        if (t.kind == Kind.HEADER) {
            UiDraw.roundRect(t.x, t.y, t.x + t.w, t.y + t.h, 4, 0x60000000);
            fontRenderer.drawStringWithShadow(t.title, t.x + 6, t.y + 3, UiDraw.TITLE_YELLOW);
            GL11.glColor4f(1, 1, 1, 1);
            return;
        }
        if (t.kind == Kind.INFO) {
            drawDeckInfo(t);
            return;
        }
        if (t.kind == Kind.PREF) {
            drawPrefRow(t, hoverA);
            return;
        }
        int lift = (int) (hoverA * 2);
        int x1 = t.x, y1 = t.y - lift, x2 = t.x + t.w, y2 = t.y + t.h - lift;
        Boolean checked = null;
        String count = null;
        ResourceLocation tileIcon = null;
        boolean four = false, locked = false, dim = false;
        boolean customCount = false;

        if (hoverA > 0.02f) {
            int glowA = (int) (hoverA * 200);
            UiDraw.roundRect(x1 - 3, y1 - 3, x2 + 3, y2 + 3, 7, (glowA << 24) | (UiDraw.GLOW & 0xFFFFFF));
        }
        switch (t.kind) {
            case DESIGN -> {
                int slot = (Integer) t.payload;
                DesignStore.Design d = DesignStore.get(slot);
                if (d == null) {
                    boolean green = slot % 2 == 0;
                    UiDraw.roundFrame(
                            x1,
                            y1,
                            x2,
                            y2,
                            6,
                            2,
                            0xFFFFFFFF,
                            green ? 0xFF6CC24A : 0xFF2A9AE0,
                            green ? 0xFF2F8A2A : 0xFF0A5AB0);
                    UiDraw.image("plus", (x1 + x2) / 2f - 12, (y1 + y2) / 2f - 12, 24, 24);
                } else {
                    UiDraw.roundFrame(
                            x1,
                            y1,
                            x2,
                            y2,
                            6,
                            2,
                            0xFFFFFFFF,
                            slot % 3 == 1 ? 0xFF4A3A10 : 0xFFF07A30,
                            slot % 3 == 1 ? 0xFF1A1206 : 0xFFC0201A);
                    drawFan(packPreview(d.config), CardThemes.INSTANCE.selected().id(), (x1 + x2) / 2f, y2 - 18, 22);
                    UiDraw.fittedCentered(fontRenderer, t.title, (x1 + x2) / 2f, y2 - 12, t.w - 8, 0xFFFFFFFF);
                    checked = d.config.sameAs(cfg) ? Boolean.TRUE : null;
                }
            }
            case PACK -> {
                CardPack pack = (CardPack) t.payload;
                boolean on = cfg.isPackEnabled(pack.id);
                UiDraw.roundFrame(x1, y1, x2, y2, 6, 2, 0xFFFFFFFF, UiDraw.TILE_TOP, UiDraw.TILE_BOTTOM);
                drawFan(packFaces(pack), CardThemes.INSTANCE.selected().id(), (x1 + x2) / 2f, y1 + 46, 20);
                UiDraw.fittedCentered(fontRenderer, t.title, (x1 + x2) / 2f, y2 - 11, t.w - 6, 0xFFFFFFFF);
                checked = on;
                locked = !editable;
            }
            case RULE -> {
                GameRules.Rule r = (GameRules.Rule) t.payload;
                int v = cfg.getInt(r.id());
                tileIcon = UiDraw.iconTexture(r.id(), 32);
                if (r.bool()) {
                    checked = v != 0;
                    dim = v == 0;
                } else {
                    if (v == 0 && r.id()
                            .equals(GameRules.DECK_COPIES)) count = "A";
                    else count = ruleValue(r, v);
                }
                locked = !editable;
            }
            case CARD -> {
                Object[] p = (Object[]) t.payload;
                CardPack pack = (CardPack) p[0];
                CardPack.Entry entry = (CardPack.Entry) p[1];
                int c = effectiveCount(pack, entry);
                UiDraw.roundRect(x1, y1, x2, y2, 4, 0x80000000);
                ClientModels.drawFace2D(
                        entrySamples(entry).get(0),
                        CardThemes.INSTANCE.selected().id(),
                        x1 + 2,
                        y1 + 2,
                        t.w - 4,
                        t.h - 4);
                checked = c > 0;
                dim = c == 0;
                count = String.valueOf(c);
                four = !entry.single();
                locked = !editable;
                customCount = cfg.hasOverride(pack, entry);
            }
            case SOUND_PACK -> {
                String pack = (String) t.payload;
                tileIcon = SoundBank.getPack(pack).icon();
                checked = SoundBank.allUse(pack);
            }
            case SOUND -> {
                SoundBank.Slot s = (SoundBank.Slot) t.payload;
                String pack = SoundBank.choice(s.id());
                tileIcon = SoundBank.getPack(pack).icon();
                dim = pack.equals(SoundBank.SILENT);
                customCount = !pack.equals(SoundBank.DEFAULT);
                count = tr(
                        SoundBank.getPack(pack)
                                .langKey());
            }
            case GALLERY -> {
                CardFace face = (CardFace) t.payload;
                UiDraw.roundRect(x1, y1, x2, y2, 4, 0x80000000);
                ClientModels.drawFace2D(face, CardThemes.INSTANCE.selected().id(), x1 + 2, y1 + 2, t.w - 4, t.h - 4);
                CardType type = face.type();
                count = type.numbered ? "0-9" : CardGame.formatPoints(type.points);
            }
            case THEME -> {
                CardThemes.Theme theme = (CardThemes.Theme) t.payload;
                UiDraw.roundFrame(x1, y1, x2, y2, 6, 2, 0xFFFFFFFF, 0xFFF0A040, 0xFFD06020);
                List<CardFace> faces = THEME_TILE_FACES;
                drawFan(faces, theme.id(), x1 + t.w * 0.42f, y2 - 16, 24);
                ClientModels.drawBack2D(theme.id(), false, x2 - 30, y1 + 8, 24, 36);
                UiDraw.fittedCentered(fontRenderer, t.title, (x1 + x2) / 2f, y2 - 12, t.w - 8, 0xFFFFFFFF);
                checked = theme.id()
                        .equals(CardThemes.INSTANCE.selected().id()) ? Boolean.TRUE : null;
            }
            default -> {
            }
        }
        if (tileIcon != null) {
            UiDraw.roundFrame(x1, y1, x2, y2, 6, 2, 0xFFFFFFFF, UiDraw.TILE_TOP, UiDraw.TILE_BOTTOM);
            UiDraw.texture(tileIcon, (x1 + x2) / 2f - 16, SettingsTileLayout.iconY(y1, y2, 32, t.title, count), 32, 32);
            if (!hovered || t.conflictKey == null)
                UiDraw.fittedCentered(fontRenderer, t.title, (x1 + x2) / 2f, SettingsTileLayout.titleY(y2), t.w - 6, 0xFFFFFFFF);
        }
        if (dim) UiDraw.roundRect(x1, y1, x2, y2, 6, 0x5A000000);
        if (checked != null) {
            if (checked || t.kind == Kind.RULE || t.kind == Kind.PACK) {
                UiDraw.image(checked ? "badge_check" : "badge_check_off", x2 - 10, y1 - 3, 12, 12);
            }
        }
        if (four) UiDraw.image("badge_four", x1 + 2, y1 + 2, 10, 10);
        if (count != null && !t.id.equals(editingId)) {
            int pillY = t.kind == Kind.CARD || t.kind == Kind.GALLERY ? y2 - 11 : SettingsTileLayout.valueY(y2);
            valuePills.add(new ValuePill(count, (x1 + x2) / 2, pillY, customCount));
        }
        if (locked) UiDraw.image("badge_lock", x1 + 2, four ? y1 + 12 : y1 + 2, 10, 10);
        if (t.conflictKey != null) UiDraw.image(t.clash ? "badge_warn_on" : "badge_warn", x1 + 2, y2 - 12, 10, 10);
        if (tileIcon != null && hovered && t.conflictKey != null) {
            int color = dim ? 0xFFA5A5A5 : 0xFFFFFFFF;
            GL11.glPushMatrix();
            GL11.glTranslatef(0, 0, 50);
            UiDraw.fittedCentered(fontRenderer, t.title, (x1 + x2) / 2f, SettingsTileLayout.titleY(y2), t.w - 6, color);
            GL11.glPopMatrix();
        }
    }

    // Wrap conflicts at four names per line and highlight active conflicts in red.
    private void conflicts(Tile t, String key, TableConfig cfg) {
        List<String> others = Conflicts.of(key);
        if (others.isEmpty()) return;
        t.conflictKey = key;
        Set<String> active = Set.of();
        if (cfg != null) {
            ConfigView view = configView(cfg);
            if (view.activeConflicts == null) view.activeConflicts = Conflicts.activeKeys(cfg);
            active = view.activeConflicts;
        }
        boolean self = active.contains(key);
        String sep = tr("gui.minopp.conflict.sep");
        t.warn.add(TextFormatting.GOLD + tr("gui.minopp.conflict.title"));
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < others.size(); i++) {
            String o = others.get(i);
            boolean on = active.contains(o);
            if (on && self) t.clash = true;
            if (i % 4 != 0) line.append(TextFormatting.GOLD)
                    .append(sep);
            line.append(on ? TextFormatting.RED : TextFormatting.YELLOW)
                    .append(conflictName(o));
            if (i % 4 == 3 || i == others.size() - 1) {
                t.warn.add(line.toString());
                line.setLength(0);
            }
        }
        if (t.clash) t.warn.add(TextFormatting.RED + tr("gui.minopp.conflict.active"));
    }

    private String conflictName(String key) {
        if (key.startsWith("rule:")) {
            GameRules.Rule r = GameRules.get(key.substring(5));
            return r == null ? key : tr(r.langKey());
        }
        return tr("game.minopp.card.type." + key.substring(5));
    }

    private void valuePill(String value, int cx, int y, boolean customCount) {
        int textW = fontRenderer.getStringWidth(value) - 1;
        int pillW = textW + 8;
        int x1 = cx - pillW / 2;
        GL11.glPushMatrix();
        GL11.glTranslatef(0, 0, 50);
        UiDraw.roundFrame(
                x1,
                y,
                x1 + pillW,
                y + 11,
                4,
                1,
                UiDraw.OUTLINE_DARK,
                customCount ? 0xFFFFFFFF : 0xFFFFE15A,
                customCount ? 0xFFD8D8D8 : 0xFFF0B020);
        fontRenderer.drawString(value, x1 + 4, y + 2, 0xFF3A1A00);
        GL11.glPopMatrix();
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void drawDeckInfo(Tile t) {
        TableConfig cfg = config;
        UiDraw.roundRect(t.x, t.y, t.x + t.w, t.y + t.h, 5, 0x70000000);
        int size = configView(cfg).deckSize;
        int players = Math.max(
                header.getInteger("occupied"),
                2);
        int seatCopies = cfg.effectiveCopies(header.getInteger("seatCount"), size);
        int copies = cfg.effectiveCopies(players, size);
        fontRenderer.drawStringWithShadow(t.title, t.x + 6, t.y + 4, UiDraw.TITLE_YELLOW);
        fontRenderer.drawStringWithShadow(
                tr("gui.minopp.table.deck_now", size, copies, size * copies, players),
                t.x + 6,
                t.y + 16,
                0xFFFFFFFF);
        fontRenderer.drawStringWithShadow(
                tr("gui.minopp.table.deck_full", header.getInteger("seatCount"), seatCopies, size * seatCopies),
                t.x + 6,
                t.y + 27,
                0xFFCCCCCC);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private List<CardFace> entrySamples(CardPack.Entry entry) {
        return entrySamples.computeIfAbsent(entry, key -> {
            List<CardFace> samples = new ArrayList<>();
            for (int i = 0; i < (key.single() ? 1
                    : CardColor.forSide(key.dark(), expandedPalette)
                    .size()); i++)
                samples.add(SettingsPreview.sampleFace(key, i, expandedPalette));
            return samples;
        });
    }

    private List<CardFace> packFaces(CardPack pack) {
        return packSamples.computeIfAbsent(pack, SettingsPreview::buildPackFaces);
    }

    private List<CardFace> packPreview(TableConfig cfg) {
        ConfigView view = configView(cfg);
        if (view.preview == null) view.preview = SettingsPreview.buildPackPreview(cfg);
        return view.preview;
    }


    private static void drawFan(List<CardFace> faces, String theme, float cx, float bottom, float cardW) {
        float cardH = cardW * 1.5625f;
        int n = faces.size();
        for (int i = 0; i < n; i++) {
            float angle = fanAngle(i, n);
            GL11.glPushMatrix();
            GL11.glTranslatef(cx, bottom, 0);
            GL11.glRotatef(angle, 0, 0, 1);
            ClientModels.drawFace2D(faces.get(i), theme, -cardW / 2, -cardH, cardW, cardH);
            GL11.glPopMatrix();
        }
    }

    private static float fanAngle(int i, int n) {
        return n == 1 ? 0 : -24 + 48f * i / (n - 1);
    }

    private static void drawFanCentered(List<CardFace> faces, String theme, float cx, float top, float boxH,
                                        float cardW) {
        cardW = Math.min(cardW, (boxH - 12) / 1.5625f / 1.1f);
        float cardH = cardW * 1.5625f;
        int n = faces.size();
        float minY = 0, maxY = 0;
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(fanAngle(i, n));
            double sin = Math.sin(a), cos = Math.cos(a);
            for (int corner = 0; corner < 4; corner++) {
                float x = corner % 2 == 0 ? -cardW / 2 : cardW / 2;
                float y = (float) (x * sin + (corner < 2 ? -cardH : 0) * cos);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
        }
        drawFan(faces, theme, cx, top + boxH / 2f - (minY + maxY) / 2f, cardW);
    }

    private void drawInfoPanel() {
        int x1 = infoX, y1 = contentY, x2 = infoX + infoW, y2 = contentY + contentH;
        UiDraw.panel(x1, y1, x2, y2);
        Tile t = infoTile;
        List<String> texts = new ArrayList<>();
        IntList textColors = new IntArrayList();
        if (t == null) {
            texts.add(describePacks(config));
            textColors.add(0xFFFFFFFF);
            texts.add(tr("gui.minopp.design.summary", configView(config).deckSize, header.getInteger("seatCount")));
            textColors.add(0xFFFFFFFF);
        } else {
            for (String d : t.desc) {
                texts.add(d);
                textColors.add(0xFFFFFFFF);
            }
            for (String w : t.warn) {
                texts.add(w);
                textColors.add(0xFFFFD060);
            }
            for (String c : t.controls) {
                texts.add(c);
                textColors.add(0xFFBBBBBB);
            }
        }
        int py = y1 + 8, ph = Math.min(90, (y2 - y1) / 2);
        float textScale = 1f;
        int controlStart = t == null ? texts.size() : t.desc.size() + t.warn.size();
        int needed = wrappedHeight(texts, controlStart, infoW - 16, 1f);
        int avail = y2 - 6 - (py + ph + 32);
        if (needed > avail) {
            ph = Math.max(36, ph - (needed - avail));
            avail = y2 - 6 - (py + ph + 32);
            if (needed > avail) textScale = 0.75f;
            if (t != null && t.kind == Kind.RULE) ph = Math.max(ph, 40);
        }
        UiDraw.roundRect(x1 + 6, py, x2 - 6, py + ph, 5, 0x50000000);
        float cx = (x1 + x2) / 2f;
        if (t == null) {
            drawFanCentered(packPreview(config), CardThemes.INSTANCE.selected().id(), cx, py, ph, 30);
        } else {
            switch (t.kind) {
                case RULE -> {
                    float size = Math.min(64, ph - 8);
                    UiDraw.icon(((GameRules.Rule) t.payload).id(), cx - size / 2f, py + (ph - size) / 2f, size);
                }
                case CARD -> {
                    CardPack.Entry entry = (CardPack.Entry) ((Object[]) t.payload)[1];
                    List<CardFace> faces = entrySamples(entry);
                    drawFanCentered(faces, CardThemes.INSTANCE.selected().id(), cx, py, ph, 34);
                }
                case PACK -> drawFanCentered(
                        packFaces((CardPack) t.payload),
                        CardThemes.INSTANCE.selected().id(),
                        cx,
                        py,
                        ph,
                        32);
                case THEME -> {
                    String id = ((CardThemes.Theme) t.payload).id();
                    drawFanCentered(THEME_INFO_FACES, id, cx - 8, py, ph, 30);
                    ClientModels.drawBack2D(id, false, x2 - 40, py + 8, 28, 44);
                }
                case SOUND_PACK, SOUND -> {
                    String pack = t.kind == Kind.SOUND_PACK ? (String) t.payload
                            : SoundBank.choice(((SoundBank.Slot) t.payload).id());
                    float size = Math.min(64, ph - 8);
                    UiDraw.texture(
                            SoundBank.getPack(pack)
                                    .icon(),
                            cx - size / 2f,
                            py + (ph - size) / 2f,
                            size,
                            size);
                }
                case PREF -> {
                    Prefs.Pref p = (Prefs.Pref) t.payload;
                    int v = p.value();
                    String value = switch (p.type()) {
                        case BOOL -> tr(v != 0 ? "options.on" : "options.off");
                        case CHOICE -> tr(
                                p.langKey() + "."
                                        + p.choices()
                                        .get(v));
                        case INT -> prefValue(p, v);
                    };
                    float s = Math.min(2.5f, (infoW - 24) / (float) Math.max(1, fontRenderer.getStringWidth(value)));
                    UiDraw.scaledCentered(
                            fontRenderer,
                            value,
                            cx,
                            py + ph / 2f - 4 * s,
                            s,
                            v == p.def() ? 0xFFFFFFFF : 0xFFFFE070);
                }
                case GALLERY -> drawFanCentered(
                        List.of((CardFace) t.payload),
                        CardThemes.INSTANCE.selected().id(),
                        cx,
                        py,
                        ph,
                        40);
                case DESIGN -> {
                    DesignStore.Design d = DesignStore.get((Integer) t.payload);
                    if (d != null)
                        drawFanCentered(packPreview(d.config), CardThemes.INSTANCE.selected().id(), cx, py, ph, 30);
                    else UiDraw.image("plus", cx - 24, py + ph / 2f - 24, 48, 48);
                }
                default -> {
                }
            }
        }
        int hy = py + ph + 8;
        UiDraw.roundRect(x1 + 4, hy, x2 - 4, hy + 18, 4, 0xE0180404, 0xE0281010);
        String title = t == null ? tr("gui.minopp.settings.current") : t.title;
        UiDraw.fittedCentered(fontRenderer, title, cx, hy + 5, infoW - 14, UiDraw.TITLE_YELLOW);
        float ty = hy + 24;
        float lineH = 10 * textScale;
        int wrapW = (int) ((infoW - 16) / textScale);
        for (int i = 0; i < texts.size(); i++) {
            String text = texts.get(i);
            float fit = i >= controlStart ? fitScale(text, wrapW) : 0;
            if (fit > 0) {
                if (ty + lineH > y2 - 4) break;
                UiDraw.scaledCentered(
                        fontRenderer,
                        text,
                        cx,
                        ty + lineH * (1 - fit) / 2f,
                        textScale * fit,
                        textColors.getInt(i));
                ty += lineH;
            } else {
                for (String o : wrap(text, wrapW)) {
                    if (ty + lineH > y2 - 4) break;
                    UiDraw.scaledCentered(fontRenderer, o, cx, ty, textScale, textColors.getInt(i));
                    ty += lineH;
                }
            }
            ty += 3 * textScale;
        }
    }

    // short control hints are shrunk onto one line instead of wrapping mid-phrase (CJK has no spaces to break on)
    private float fitScale(String text, int width) {
        int w = fontRenderer.getStringWidth(text);
        if (w <= width) return 1f;
        float s = width / (float) w;
        return s >= 0.62f ? s : 0;
    }

    private int wrappedHeight(List<String> texts, int controlStart, int width, float scale) {
        int lines = 0;
        int w = (int) (width / scale);
        for (int i = 0; i < texts.size(); i++) {
            String t = texts.get(i);
            lines += i >= controlStart && fitScale(t, w) > 0 ? 1 : wrap(t, w).size();
        }
        return (int) Math.ceil((lines * 10 + texts.size() * 3) * scale);
    }

    private int[] pillBack = new int[4];
    private int[] pillSwitch = new int[4];

    private void drawBottomBar(int mouseX, int mouseY) {
        int y = height - 24;
        String back = tr("gui.minopp.settings.back");
        int bw = UiDraw.pillWidth(fontRenderer, "Esc", back);
        int bx = width - 8 - bw;
        boolean hb = mouseX >= bx && mouseX < bx + bw && mouseY >= y && mouseY < y + 18;
        UiDraw.pill(fontRenderer, bx, y, "Esc", back, hb);
        pillBack = new int[]{bx, y, bw, 18};
        int x = bx - 6;
        int searchRight = search.x + search.width + 8;
        String hint = tr(tab == Tab.DESIGNS ? "gui.minopp.settings.hint_designs" : "gui.minopp.settings.hint");
        int hw = UiDraw.pillWidth(fontRenderer, "Q/E", hint);
        pillSwitch = new int[4];
        if (x - hw > searchRight) {
            boolean hs = mouseX >= x - hw && mouseX < x && mouseY >= y && mouseY < y + 18;
            UiDraw.pill(fontRenderer, x - hw, y, "Q/E", hint, hs);
            pillSwitch = new int[]{x - hw, y, hw, 18};
            x -= hw + 6;
            String nav = tr("gui.minopp.settings.hint_nav");
            int nw = UiDraw.pillWidth(fontRenderer, "WASD", nav);
            if (x - nw > searchRight) UiDraw.pill(fontRenderer, x - nw, y, "WASD", nav, false);
        }
        search.drawTextBox();
        if (search.getText()
                .isEmpty() && !search.isFocused()) {
            fontRenderer
                    .drawString(tr("gui.minopp.settings.search"), search.x + 4, search.y + 3, 0xFF808080);
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        prefMouse(mouseX, mouseY);
        for (Map.Entry<String, GuiTextField> e : prefFields.entrySet()) {
            if (e.getValue()
                    .isFocused()) commitPrefField(e.getKey());
        }
        if (editingId != null) {
            if (mouseX >= numberField.x && mouseX < numberField.x + numberField.width
                    && mouseY >= numberField.y
                    && mouseY < numberField.y + numberField.height) {
                numberField.mouseClicked(mouseX, mouseY, button);
                return;
            }
            closeEditor(true);
        }
        search.mouseClicked(mouseX, mouseY, button);
        if (search.isFocused()) {
            if (button == 1) {
                search.setText("");
                updateQuery();
            }
            return;
        }
        if (inside(keyQ, mouseX, mouseY)) {
            switchTab(Tab.values()[(tab.ordinal() + Tab.values().length - 1) % Tab.values().length]);
            return;
        }
        if (inside(keyE, mouseX, mouseY)) {
            switchTab(Tab.values()[(tab.ordinal() + 1) % Tab.values().length]);
            return;
        }
        for (Tab t : Tab.values()) {
            int x = tabX(t.ordinal());
            if (mouseX >= x && mouseX < x + tabWidth() && mouseY >= 32 && mouseY < 60) {
                switchTab(t);
                return;
            }
        }
        if (inside(pillSwitch, mouseX, mouseY)) {
            int n = Tab.values().length;
            switchTab(Tab.values()[(tab.ordinal() + (button == 1 ? n - 1 : 1)) % n]);
            return;
        }
        if (inside(pillBack, mouseX, mouseY)) {
            backToLobby();
            return;
        }
        SmoothScroll scroll = scrolls.get(tab);
        if (scroll.mousePressed(mouseX, mouseY, contentX + contentW - 9, viewY(), viewH())) return;
        if (mouseTile != null) {
            navId = null;
            navTabs = false;
            onTileClicked(mouseTile, button);
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (dragPref != null) {
            prefMouse(mouseX, mouseY);
            dragSlider();
            return;
        }
        scrolls.get(tab)
                .mouseDragged(mouseY, viewY(), viewH());
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int state) {
        if (state >= 0 && dragPref != null) {
            dragPref.saver()
                    .run();
            dragPref = null;
        }
        if (state >= 0) scrolls.get(tab)
                .mouseReleased();
        super.mouseReleased(mouseX, mouseY, state);
    }

    public void scrollMouse() {

        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scrolls.get(tab)
                .scrollBy(-Integer.signum(wheel) * 36);
    }

    @Override
    public void keyTyped(char c, int key) throws IOException {
        for (Map.Entry<String, GuiTextField> e : prefFields.entrySet()) {
            GuiTextField f = e.getValue();
            if (!f.isFocused()) continue;
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER
                    || key == Keyboard.KEY_ESCAPE
                    || key == Keyboard.KEY_TAB) {
                commitPrefField(e.getKey());
            } else if (Character.isDigit(c) || c == '-' || c < 32 || key == Keyboard.KEY_DELETE) {
                f.textboxKeyTyped(c, key);
                Prefs.Pref p = pref(e.getKey());
                try {
                    p.apply(Integer.parseInt(f.getText()));
                } catch (NumberFormatException ignored) {
                }
            }
            return;
        }
        if (editingId != null) {
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
                closeEditor(true);
            } else if (key == Keyboard.KEY_ESCAPE) {
                closeEditor(false);
            } else if (Character.isDigit(c) || c < 32 || key == Keyboard.KEY_DELETE) {
                numberField.textboxKeyTyped(c, key);
                String digits = numberField.getText()
                        .replaceAll("[^0-9]", "");
                if (!digits.equals(numberField.getText())) numberField.setText(digits);
            }
            return;
        }
        if (search.isFocused()) {
            if (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_RETURN
                    || key == Keyboard.KEY_NUMPADENTER
                    || key == Keyboard.KEY_TAB) {
                search.setFocused(false);
            } else if (search.textboxKeyTyped(c, key)) {
                updateQuery();
            }
            return;
        }
        Tile focus = navId != null ? hovered : null;
        switch (key) {
            case Keyboard.KEY_Q -> switchTab(
                    Tab.values()[(tab.ordinal() + Tab.values().length - 1) % Tab.values().length]);
            case Keyboard.KEY_E -> switchTab(Tab.values()[(tab.ordinal() + 1) % Tab.values().length]);
            case Keyboard.KEY_W, Keyboard.KEY_UP -> navigate(0, -1);
            case Keyboard.KEY_S, Keyboard.KEY_DOWN -> navigate(0, 1);
            case Keyboard.KEY_A, Keyboard.KEY_LEFT -> navigate(-1, 0);
            case Keyboard.KEY_D, Keyboard.KEY_RIGHT -> navigate(1, 0);
            case Keyboard.KEY_RETURN, Keyboard.KEY_NUMPADENTER, Keyboard.KEY_SPACE -> {
                if (navTabs) navigate(0, 1);
                else if (focus != null) onTileClicked(focus, 0);
            }
            case Keyboard.KEY_R -> {
                if (focus != null) onTileClicked(focus, 1);
            }
            case Keyboard.KEY_SLASH -> search.setFocused(true);
            case Keyboard.KEY_F -> {
                if (isCtrlKeyDown()) search.setFocused(true);
            }
            case Keyboard.KEY_DELETE, Keyboard.KEY_X -> {
                Tile t = focus != null ? focus : mouseTile;
                if (t != null && t.kind == Kind.DESIGN) DesignStore.delete((Integer) t.payload);
            }
            case Keyboard.KEY_ESCAPE -> backToLobby();
            default -> super.keyTyped(c, key);
        }
    }

    private void updateQuery() {
        String q = search.getText()
                .trim();
        if (q.equals(query)) return;
        query = q;
        matchCache.clear();
        navId = null;
        for (SmoothScroll sc : scrolls.values()) sc.scrollTo(0);
    }

    private void navigate(int dx, int dy) {
        List<Tile> candidates = new ArrayList<>();
        for (Tile t : tiles) if (t.kind != Kind.HEADER && t.kind != Kind.INFO) candidates.add(t);
        Tile cur = null;
        for (Tile t : candidates) if (t.id.equals(navId)) cur = t;
        if (navTabs || cur == null) {
            if (navTabs && dx != 0) {
                switchTab(Tab.values()[(tab.ordinal() + Tab.values().length + dx) % Tab.values().length]);
                navTabs = true;
            } else if (dy < 0) {
                navTabs = true;
                navId = null;
            } else if (!candidates.isEmpty()) {
                navTabs = false;
                focusTile(candidates.get(0));
            }
            return;
        }
        float cx = cur.x + cur.w / 2f, cy = cur.y + cur.h / 2f;
        Tile best = null;
        float bestScore = Float.MAX_VALUE;
        for (Tile t : candidates) {
            if (t == cur) continue;
            float ddx = t.x + t.w / 2f - cx, ddy = t.y + t.h / 2f - cy;
            float score;
            if (dx != 0) {
                if (ddx * dx <= 0 || Math.abs(ddy) > cur.h / 2f) continue;
                score = Math.abs(ddx);
            } else {
                if (ddy * dy < cur.h / 2f) continue;
                score = Math.abs(ddy) + 2 * Math.abs(ddx);
            }
            if (score < bestScore) {
                bestScore = score;
                best = t;
            }
        }
        if (best != null) {
            focusTile(best);
        } else if (dy < 0) {
            navTabs = true;
            navId = null;
        }
    }

    private void focusTile(Tile t) {
        navId = t.id;
        SmoothScroll scroll = scrolls.get(tab);
        float off = scroll.offset();
        if (t.y - 22 < off) scroll.scrollTo(Math.max(0, t.y - 22));
        else if (t.y + t.h + 8 > off + viewH()) scroll.scrollTo(t.y + t.h + 8 - viewH());
        mc.getSoundHandler()
                .playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.8f));
    }

    private void openEditor(Tile t, int value) {
        editingId = t.id;
        numberField = new GuiTextField(0, fontRenderer, 0, -100, 32, 12);
        numberField.setMaxStringLength(5);
        numberField.setText(String.valueOf(value));
        numberField.setFocused(true);
        numberField.setCursorPositionEnd();
        numberField.setSelectionPos(0);
        click();
    }

    private void closeEditor(boolean commit) {
        String id = editingId;
        GuiTextField field = numberField;
        editingId = null;
        numberField = null;
        if (!commit || field.getText()
                .isEmpty()
                || !editable()) return;
        int v;
        try {
            v = Integer.parseInt(field.getText());
        } catch (NumberFormatException e) {
            return;
        }
        for (Tile t : tiles)
            if (t.id.equals(id)) {
                setValue(t, v);
                click();
                return;
            }
    }

    private void setValue(Tile t, int v) {
        TableConfig cfg = config;
        if (t.kind == Kind.CARD) {
            Object[] p = (Object[]) t.payload;
            String key = TableConfig.countKey((CardPack) p[0], (CardPack.Entry) p[1]);
            int nv = v < 0 ? -1 : Math.min(64, v);
            cfg.setCount(key, nv);
            saveConfig(new SettingsEdit(SettingsEdit.Kind.COUNT, key, nv));
        } else if (t.kind == Kind.RULE) {
            GameRules.Rule r = (GameRules.Rule) t.payload;
            int nv = r.clamp(v);
            if (r.id()
                    .equals(GameRules.SCORE_TARGET) && nv > 0) nv = Math.max(50, nv);
            cfg.set(r.id(), nv);
            saveConfig(new SettingsEdit(SettingsEdit.Kind.RULE, r.id(), nv));
        }
    }

    private void switchTab(Tab t) {
        if (t == tab) return;
        if (editingId != null) closeEditor(true);
        tab = t;
        infoTile = null;
        hovered = null;
        navId = null;
        mc.getSoundHandler()
                .playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.2f));
    }

    /**
     * Plays a slot the way it now sounds; false when it is silent.
     */
    private boolean playPreview(String slot) {
        SoundBank.Sound s = slot == null ? null : SoundBank.preview(slot);
        if (s == null) return false;
        PlatformAudio.preview(s.name(), s.pitch(), s.volume());
        return true;
    }

    private void click() {
        mc.getSoundHandler()
                .playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    private void onTileClicked(Tile t, int button) {
        TableConfig cfg = config;
        boolean shift = isShiftKeyDown();
        boolean ctrl = isCtrlKeyDown();
        if (t.kind == Kind.THEME) {
            CardThemes.INSTANCE.select((CardThemes.Theme) t.payload);
            click();
            return;
        }
        if (t.kind == Kind.PREF) {
            clickPrefRow(t, button, shift, ctrl);
            return;
        }
        if (t.kind == Kind.SOUND_PACK) {
            String pack = (String) t.payload;
            SoundBank.setAll(pack);
            if (!playPreview(pack.equals(SoundBank.SILENT) ? null : "turn_notice")) click();
            return;
        }
        if (t.kind == Kind.SOUND) {
            String slot = ((SoundBank.Slot) t.payload).id();
            List<String> options = SoundBank.options(slot);
            int i = Math.max(0, options.indexOf(SoundBank.choice(slot)));
            String next = ctrl ? SoundBank.DEFAULT
                    : options.get(Math.floorMod(i + (button == 1 ? -1 : 1), options.size()));
            SoundBank.set(slot, next);
            if (!playPreview(slot)) click();
            return;
        }
        if (t.kind == Kind.GALLERY) return;
        if (t.kind == Kind.DESIGN) {
            int slot = (Integer) t.payload;
            DesignStore.Design d = DesignStore.get(slot);
            if (d == null || button == 1) {
                DesignStore.put(slot, new DesignStore.Design(d == null ? DesignStore.nextName() : d.name, cfg.copy()));
            } else if (editable()) {
                cfg.fromTag(d.config.toTag());
                saveConfig();
            }
            click();
            return;
        }
        if (!editable()) return;
        switch (t.kind) {
            case PACK -> {
                CardPack pack = (CardPack) t.payload;
                if (button == 1) {
                    boolean on = !cfg.isPackEnabled(pack.id);
                    cfg.setPackEnabled(pack.id, on);
                    saveConfig(new SettingsEdit(SettingsEdit.Kind.PACK, pack.id, on ? 1 : 0));
                } else {
                    cfg.resetToPreset(pack.id);
                    saveConfig(new SettingsEdit(SettingsEdit.Kind.PRESET, pack.id, 0));
                }
            }
            case RULE -> {
                GameRules.Rule r = (GameRules.Rule) t.payload;
                int v = cfg.getInt(r.id());
                if (RulePage.opensEditor(r, button == 1, shift)) {
                    openEditor(t, v);
                    return;
                }
                int nv = RulePage.clickedValue(r, v, button == 1, shift, ctrl);
                cfg.set(r.id(), nv);
                saveConfig(new SettingsEdit(SettingsEdit.Kind.RULE, r.id(), nv));
            }
            case CARD -> {
                Object[] p = (Object[]) t.payload;
                CardPack pack = (CardPack) p[0];
                CardPack.Entry entry = (CardPack.Entry) p[1];
                String key = TableConfig.countKey(pack, entry);
                int c = effectiveCount(pack, entry);
                int nv;
                if (shift && button == 1) {
                    openEditor(t, c);
                    return;
                } else if (ctrl) {
                    nv = -1;
                } else if (shift) {
                    nv = 0;
                } else {
                    nv = Math.max(0, Math.min(64, c + (button == 1 ? 1 : -1)));
                }
                cfg.setCount(key, nv);
                saveConfig(new SettingsEdit(SettingsEdit.Kind.COUNT, key, nv));
            }
            default -> {
            }
        }
        click();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
