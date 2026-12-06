package com.hfstudio.minopp.block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.hfstudio.minopp.config.GameplayConfig;
import com.hfstudio.minopp.config.PlatformConfig;
import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.effect.TableEffects;
import com.hfstudio.minopp.entity.TableBot;
import com.hfstudio.minopp.entity.TableBotBase;
import com.hfstudio.minopp.entity.BotNames;
import com.hfstudio.minopp.entity.TableBotLifecycle;
import com.hfstudio.minopp.game.ActionMessage;
import com.hfstudio.minopp.game.ActionReport;
import com.hfstudio.minopp.util.NbtUtil;
import com.hfstudio.minopp.game.AutoPlayer;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.TableAttendance;
import com.hfstudio.minopp.game.RoundSummary;
import com.hfstudio.minopp.game.HandMask;
import com.hfstudio.minopp.platform.RoundSummaryData;
import com.hfstudio.minopp.game.TableConfig;
import com.hfstudio.minopp.game.Teams;
import com.hfstudio.minopp.gui.CardModels;
import com.hfstudio.minopp.gui.PlatformTableMenu;
import com.hfstudio.minopp.gui.PlatformText;
import com.hfstudio.minopp.gui.SettingsNetwork;
import com.hfstudio.minopp.gui.TableSnapshot;
import com.hfstudio.minopp.gui.NoticeTimeline;
import com.hfstudio.minopp.gui.TableNotice;
import com.hfstudio.minopp.gui.TableEffectList;
import com.hfstudio.minopp.render.TableCards;
import com.hfstudio.minopp.render.TableCardsData;
import com.hfstudio.minopp.render.TableHandMotion;
import com.hfstudio.minopp.gui.ColorChoice;
import com.hfstudio.minopp.gui.ColorChoiceData;
import com.hfstudio.minopp.item.HandBinding;
import com.hfstudio.minopp.Mino;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.SimpleMenuProvider;

public class TableEntity extends BlockEntity {

    private final TableEffects effects = new TableEffects();
    private final TableBotLifecycle botLifecycle = new TableBotLifecycle(this);

    public void disposeTable() {
        endRound();
        botLifecycle.dispose();
        lobby.restore(List.of());
        setChanged();
    }

    protected ItemStack award = ItemStack.EMPTY;
    protected final TableLobby lobby = new TableLobby();
    public final TableConfig config = new TableConfig();
    private static final Codec<Map<UUID, UUID>> TOKENS = Codec.unboundedMap(UUIDUtil.STRING_CODEC, UUIDUtil.CODEC);
    private final Map<UUID, UUID> handTokens = new HashMap<>();
    private final Map<UUID, Integer> scores = new LinkedHashMap<>();
    private final Map<UUID, String> scoreNames = new HashMap<>();
    private UUID lastPlayedBy;
    private RoundSummary summary = RoundSummary.EMPTY;
    private GameData idleView = new GameData();
    private Component idleState = Component.translatable("game.minopp.play.no_game");
    private GameData clientView = new GameData();
    private final Map<UUID, ServerPlayer> viewers = new HashMap<>();


    private TableCards tableCards = TableCards.EMPTY;
    private final TableHandMotion handMotion = new TableHandMotion();

    public TableHandMotion handMotion() {
        return handMotion;
    }

    public TableCards tableCards() {
        return tableCards;
    }

    private ColorChoice colorChoice = ColorChoice.NONE;
    private long colorChoiceRevision;
    private long colorChoiceSince;

    public ColorChoice colorChoice() {
        return colorChoice;
    }

    public long colorChoiceSince() {
        return colorChoiceSince;
    }

    public void colorChoice(ColorChoice next) {
        if (level == null || level.isClientSide() || colorChoice.equals(next)) return;
        colorChoice = next;
        colorChoiceRevision++;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    public void clearColorChoice(UUID player) {
        if (Objects.equals(colorChoice.player(), player)) colorChoice(ColorChoice.NONE);
    }

    private void readColorChoice(CompoundTag tag) {
        GameData data = new GameData(tag);
        long revision = data.getLong("revision");
        if (revision < colorChoiceRevision) return;
        ColorChoice next = ColorChoiceData.read(data);
        if (!Objects.equals(colorChoice.player(), next.player()) || colorChoice.ring() != next.ring()
                || !colorChoice.colors().equals(next.colors())) colorChoiceSince = System.currentTimeMillis();
        colorChoice = next;
        colorChoiceRevision = revision;
    }

    private final NoticeTimeline notices = new NoticeTimeline(PlatformText.encode(Component.translatable("game.minopp.play.no_game")));

    public NoticeTimeline notices() {
        return notices;
    }


    public UUID lastPlayedBy() {
        return lastPlayedBy;
    }

    public GameData clientView() {
        return clientView;
    }

    public void updateClientView(GameData data) {
        clientView = data;
        lastPlayedBy = NbtUtil.hasUUID(data, "lastPlayedBy") ? NbtUtil.getUUID(data, "lastPlayedBy") : null;
        config.fromTag(data.compound("tableConfig"));
        game = data.contains("game") ? new CardGame(data.compound("game")) : null;
        if (game != null) game.tableEntity = this;
        idleState = PlatformText.decode(data.getString("state"));
        demo = data.getBoolean("demo");
        summary = RoundSummaryData.read(data.compound("summary"));
        observeMessages(data.getBoolean("activeGame"), data.getLong("gameId"), data.getLong("stateRevision"), data.getString("state"));
    }

    public void observeMessages(boolean active, long game, long revision, String state) {
        notices.observe(game, active, revision, state);
    }

    private GameData gameView() {
        GameData full = new GameData();
        if (game != null) full.put("game", game.toTag());
        return full;
    }

    public GameData snapshot(UUID viewer) {
        return snapshot(viewer, gameView());
    }

    private GameData snapshot(UUID viewer, GameData full) {
        GameData data = HandMask.clientTableTag(full, viewer, config.getBool(GameRules.FLIP_BACKS),
                GameplayConfig.FILE.instance().allowPeeking && config.getBool(GameRules.PEEK_HANDS));
        data.put("tableConfig", config.toTag());
        data.putLong("revision", revision);
        data.putLong("pos", worldPosition.asLong());
        data.putString("state", PlatformText.encode(idleState));
        data.putBoolean("demo", demo);
        data.put("summary", RoundSummaryData.write(summary));
        data.putLong("stateRevision", stateRevision);
        data.putBoolean("activeGame", game != null);
        data.putLong("gameId", game == null ? 0 : game.id);
        if (lastPlayedBy != null) NbtUtil.putUUID(data, "lastPlayedBy", lastPlayedBy);
        return data;
    }

    public void watch(ServerPlayer player) {
        if (!inReach(player)) return;
        viewers.put(player.getUUID(), player);
        SettingsNetwork.send(player, new TableSnapshot(GlobalPos.of(player.level().dimension(), worldPosition), snapshot(player.getUUID()).tag()));
    }

    private void syncViews() {
        if (!(level instanceof ServerLevel server)) return;
        for (TableLobby.Seat seat : lobby.occupied()) {
            if (seat.bot()) continue;
            ServerPlayer player = server.getServer().getPlayerList().getPlayer(seat.player());
            if (player != null && inReach(player)) viewers.put(player.getUUID(), player);
        }
        viewers.values().removeIf(player -> !inReach(player) || server.getServer().getPlayerList().getPlayer(player.getUUID()) != player);
        if (viewers.isEmpty()) return;
        GameData full = gameView();
        GlobalPos pos = GlobalPos.of(level.dimension(), worldPosition);
        for (ServerPlayer viewer : viewers.values())
            SettingsNetwork.send(viewer, new TableSnapshot(pos, snapshot(viewer.getUUID(), full).tag()));
    }

    public GameData idleView() {
        return idleView;
    }

    public RoundSummary summary() {
        return summary;
    }

    public Component state() {
        return idleState.copy();
    }

    protected void readSummary(CompoundTag data) {
        summary = RoundSummaryData.read(new GameData(data));
    }

    protected void readIdleView(CompoundTag data) {
        idleView = new GameData(data);
        demo = idleView.getBoolean("demo");
        observeMessages(idleView.getBoolean("activeGame"), idleView.getLong("gameId"), idleView.getLong("stateRevision"), idleView.getString("state"));
        idleState = PlatformText.decode(idleView.getString("state"));
        readColorChoice(idleView.compound("colorChoice").tag());
        tableCards = TableCardsData.read(idleView.compound("cards"));
        handMotion.update(tableCards, System.currentTimeMillis());
        if (!idleView.getBoolean("activeGame")) {
            game = null;
            lastPlayedBy = null;
            clientView = new GameData();
        }
    }

    private static final Codec<Map<UUID, Integer>> SCORES = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT);
    private static final Codec<Map<UUID, String>> SCORE_NAMES = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.STRING);
    private UUID host;
    private UUID owner;
    private long idleDeadline;
    private boolean demo;
    private long stateRevision;
    private long sentStateRevision;
    private final TableAttendance attendance = new TableAttendance();
    private final AutoPlayer botStrategy = new AutoPlayer();


    public UUID handToken(UUID bearer) {
        return handTokens.get(bearer);
    }

    public UUID renewHandToken(UUID bearer) {
        UUID token = UUID.randomUUID();
        handTokens.put(bearer, token);
        setChanged();
        return token;
    }

    public boolean inReach(Player player) {
        return player.level() == level && !isRemoved() && player.distanceToSqr(worldPosition.getX() + 1.5,
                worldPosition.getY() + 0.5, worldPosition.getZ() + 1.5) <= 256;
    }

    private CardGame game;


    private long revision = UUID.randomUUID().getLeastSignificantBits();
    private int topModel;
    private int deckLayers;

    public int topModel() {
        return topModel;
    }

    public int deckLayers() {
        return deckLayers;
    }

    protected CompoundTag publicView() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("topModel", topModel);
        tag.putInt("deckLayers", deckLayers);
        tag.put("summary", RoundSummaryData.write(summary).tag());
        GameData idle = new GameData();
        idle.putString("state", PlatformText.encode(idleState));
        idle.putLong("stateRevision", stateRevision);
        idle.putLong("gameId", game == null ? 0 : game.id);
        idle.putBoolean("activeGame", game != null);
        idle.putBoolean("demo", demo);
        idle.putInt("occupied", lobby.occupied().size());
        idle.putInt("seatCount", config.getInt(GameRules.MAX_PLAYERS));
        idle.putInt("deck", game == null ? config.effectiveDeckSize() : 0);
        idle.put("cards", TableCardsData.write(tableCards));
        idle.put("colorChoice", ColorChoiceData.write(colorChoice, colorChoiceRevision));
        tag.put("idle", idle.tag());
        return tag;
    }

    protected void readView(int model, int layers) {
        topModel = model;
        deckLayers = Math.max(0, Math.min(5, layers));
    }

    private boolean updateView() {
        int model = game == null || game.topCard == null ? 0 : CardModels.modelId(game.topFace());
        int layers = game == null ? 0 : Math.min(5, (game.deck.size() + 7) / 8);
        TableCards nextCards = TableCards.capture(game, config.getBool(GameRules.FLIP_BACKS), tableCards, lastPlayedBy);
        if (topModel == model && deckLayers == layers && tableCards.equals(nextCards)) return false;
        tableCards = nextCards;
        readView(model, layers);
        return true;
    }

    public TableEntity(BlockPos pos, BlockState state) {
        super(Mino.TABLE_ENTITY.get(), pos, state);
    }

    public void use(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !controlsAllowed(player)) return;
        if (!player.isSecondaryUseActive()) {
            if (game != null) {
                HandBinding.recover(this, serverPlayer);
                return;
            }
            int seat = joinPlayer(player);
            if (seat < 0) {
                if (isHost(player)) {
                    open(serverPlayer);
                    return;
                }
                player.sendSystemMessage(Component.translatable("game.minopp.debug.no_seat"));
                return;
            }
        }
        serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                new PlatformTableMenu(id, inventory, this).openLobby(), Component.translatable("gui.minopp.seats.title")));
    }

    public int joinPlayer(Player player) {
        if (game != null) return -1;
        int index = lobby.join(player.getUUID(), player.getName().getString(), player.position(), getBlockPos(), config.getInt(GameRules.MAX_PLAYERS));
        if (index >= 0) {
            normalizeTeams();
            restoreHost();
            changed();
        }
        return index;
    }

    public void open(ServerPlayer serverPlayer) {
        serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, viewer) -> new PlatformTableMenu(id, inventory, this),
                Component.translatable("gui.minopp.seats.title")));
    }

    public void openBot(ServerPlayer player, UUID bot) {
        if (!inReach(player) || !PlatformConfig.operator(player) || !lobby.isBot(bot)) return;
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                new PlatformTableMenu(id, inventory, this).openBot(bot),
                Component.translatable("gui.minopp.bot_config.title")));
    }

    public GameData botConfig(UUID id) {
        if (!(level instanceof ServerLevel server) || !(server.getEntity(id) instanceof TableBot bot)) return null;
        GameData config = bot.settings();
        config.putInt("entity", bot.getId());
        return config;
    }

    public void configureBot(Player player, UUID id, GameData config, boolean remove) {
        if (!(player instanceof ServerPlayer operator) || !PlatformConfig.operator(operator)
                || !lobby.isBot(id) || !(level instanceof ServerLevel server)
                || !(server.getEntity(id) instanceof TableBot bot)) return;
        if (remove) {
            if (game != null) {
                player.sendSystemMessage(Component.translatable("game.minopp.play.bot_round_active"));
                return;
            }
            for (TableLobby.Seat seat : lobby.occupied()) if (seat.player().equals(id)) releaseSeat(seat);
        } else {
            bot.updateSettings(config);
            String name = bot.getName().getString();
            lobby.rename(id, name);
            if (game != null && game.deAmputate(id) != null) game.deAmputate(id).name = name;
        }
        changed();
    }

    public boolean isDemo() {
        return demo;
    }

    public void setDemo(boolean enabled) {
        demo = enabled;
        revision++;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        syncViews();
    }

    public boolean controlsAllowed(Player player) {
        if (!demo) return true;
        player.sendSystemMessage(Component.translatable("game.minopp.play.table_in_demo"));
        return false;
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        TableDirectory.register(this);
    }

    @Override
    public void setRemoved() {
        TableDirectory.remove(this);
        super.setRemoved();
    }

    private void setState(Component state) {
        idleState = state;
        stateRevision++;
    }

    public void force(ServerPlayer player, boolean draw, int count) {
        if (!PlatformConfig.operator(player) || HandBinding.boundTable(player) != this) return;
        CardPlayer member = game.deAmputate(player.getUUID());
        ActionReport report = ActionReport.builder(game, member);
        if (draw) game.doDrawCard(member, count, report);
        else if (!member.hand.isEmpty()) game.doDiscardCard(member, member.hand.get(0), report);
        handle(report, player);
    }

    public void setAward(ItemStack stack) {
        award = stack.copy();
        setChanged();
    }

    private void score(ServerLevel level, List<CardPlayer> winners) {
        int target = config.getInt(GameRules.SCORE_TARGET);
        summary = RoundSummary.score(game, winners, scores, target);
        if (target > 0) for (CardPlayer winner : winners) scoreNames.put(winner.uuid, winner.name);
        if (!summary.matchWinner().isEmpty()) scoreNames.clear();
        if (target > 0) for (RoundSummary.Entry entry : summary.entries()) {
            if (entry.winner()) broadcast(level, Component.translatable("game.minopp.play.points", entry.name(),
                    CardGame.formatPoints(entry.gained()), CardGame.formatPoints(entry.total()), target));
        }
        if (!summary.matchWinner().isEmpty()) {
            int best = summary.entries().stream().filter(RoundSummary.Entry::winner).mapToInt(RoundSummary.Entry::total).max().orElse(0);
            broadcast(level, Component.translatable("game.minopp.play.match_won", summary.matchWinner(), best));
        }
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    public boolean managementAllowed(Player player) {
        if (isHost(player)) return true;
        String name = hostName();
        player.sendSystemMessage(Component.translatable("game.minopp.play.host_only", name.isEmpty() ? "?" : name));
        return false;
    }

    private boolean botManagementAllowed(Player player) {
        if (mayManageBots(player)) return true;
        player.sendSystemMessage(Component.translatable("game.minopp.play.bot_permission"));
        return false;
    }

    public boolean mayManageBots(Player player) {
        return isHost(player) || GameplayConfig.FILE.instance().everyoneCanManageBots;
    }

    public void addBot(Player player) {
        if (game != null || !botManagementAllowed(player) || !(level instanceof ServerLevel serverLevel)) return;
        int capacity = config.getInt(GameRules.MAX_PLAYERS);
        int index = lobby.freeSeat(capacity);
        if (index < 0) {
            player.sendSystemMessage(Component.translatable("game.minopp.play.table_full"));
            return;
        }
        String name = BotNames.available(lobby.occupied().stream().map(TableLobby.Seat::name).toList(), serverLevel.getRandom()::nextInt);
        TableBot bot = TableBot.seat(serverLevel, worldPosition, index, capacity, name);
        if (bot != null) {
            lobby.addBot(index, bot.getUUID(), name);
            normalizeTeams();
            changed();
        } else player.sendSystemMessage(Component.translatable("game.minopp.play.table_full"));
    }

    public boolean enrollBot(TableBotBase bot) {
        if (game != null || bot.level() != level) return false;
        int capacity = config.getInt(GameRules.MAX_PLAYERS);
        if (lobby.freeSeat(capacity) < 0) return false;
        String name = bot.hasCustomName() ? bot.getName().getString() : BotNames.random(level.getRandom()::nextInt);
        int seat = lobby.join(bot.getUUID(), name, bot.position(), worldPosition, capacity);
        if (seat < 0) return false;
        lobby.addBot(seat, bot.getUUID(), name);
        normalizeTeams();
        changed();
        return true;
    }

    private void normalizeTeams() {
        List<TableLobby.Seat> seats = lobby.occupied();
        List<CardPlayer> players = new ArrayList<>();
        for (TableLobby.Seat seat : seats) {
            CardPlayer player = new CardPlayer(seat.player(), seat.name());
            player.team = seat.team();
            players.add(player);
        }
        Teams.normalize(players, Teams.count(config));
        for (int i = 0; i < players.size(); i++) lobby.setTeam(seats.get(i), players.get(i).team);
    }

    public void removeBot(Player player, TableLobby.Seat seat) {
        if (game != null || !botManagementAllowed(player) || !lobby.isBot(seat.player())) return;
        releaseSeat(seat);
        changed();
    }

    public void nextTeam(Player player, TableLobby.Seat seat) {
        nextTeam(player, seat, 1);
    }

    public void nextTeam(Player player, TableLobby.Seat seat, int direction) {
        if (game != null || !Teams.enabled(config) || !(seat.player().equals(player.getUUID()) || level.getServer().getPlayerList().getPlayer(seat.player()) == null && isHost(player)))
            return;
        lobby.setTeam(seat, Math.floorMod(Math.max(0, seat.team()) + direction, Teams.count(config)));
        changed();
    }

    public void leave(Player player) {
        if (game != null || !lobby.leave(player.getUUID())) return;
        restoreHost();
        changed();
    }

    public void resetSeats(Player player) {
        if (game != null || !managementAllowed(player)) return;
        TableEffectList.seatAction((ServerLevel) level, worldPosition, lobby.occupied().stream().map(TableLobby.Seat::player).toList());
        for (TableLobby.Seat seat : lobby.occupied()) releaseSeat(seat);
        scores.clear();
        scoreNames.clear();
        restoreHost();
        setState(Component.translatable("game.minopp.play.seats_reset", player.getName().getString()));
        changed();
    }

    public void autoTeams(Player player) {
        if (game != null || !managementAllowed(player) || !Teams.enabled(config)) return;
        int team = 0;
        for (TableLobby.Seat seat : lobby.occupied()) lobby.setTeam(seat, team++ % Teams.count(config));
        changed();
    }

    public void fillBots(Player player) {
        if (game != null || !botManagementAllowed(player)) return;
        int capacity = config.getInt(GameRules.MAX_PLAYERS);
        if (lobby.freeSeat(capacity) < 0) {
            player.sendSystemMessage(Component.translatable("game.minopp.play.table_full"));
            return;
        }
        while (lobby.freeSeat(capacity) >= 0) {
            int before = lobby.occupied().size();
            addBot(player);
            if (lobby.occupied().size() == before) return;
        }
    }

    public void clearBots(Player player, int limit) {
        if (game != null || !botManagementAllowed(player)) return;
        List<TableLobby.Seat> seats = lobby.occupied();
        int removed = 0;
        for (int i = seats.size() - 1; i >= 0 && removed < limit; i--) {
            if (!seats.get(i).bot()) continue;
            releaseSeat(seats.get(i));
            removed++;
        }
        if (removed > 0) changed();
        player.sendSystemMessage(Component.translatable(removed == 0 ? "game.minopp.play.no_bots" : "game.minopp.play.bots_removed", removed));
    }

    public void stop(Player player) {
        if (game == null || !managementAllowed(player)) return;
        stopRound(new CardPlayer(player));
        changed();
    }

    public String hostName() {
        UUID id = onlineHost();
        if (id == null || !(level instanceof ServerLevel server)) return "";
        ServerPlayer player = server.getServer().getPlayerList().getPlayer(id);
        return player == null ? "" : player.getName().getString();
    }

    public String scoreSummary() {
        StringBuilder text = new StringBuilder();
        for (var entry : scores.entrySet()) {
            String name = scoreNames.getOrDefault(entry.getKey(), "?");
            text.append("  §f").append(name).append(" §6").append(entry.getValue());
        }
        return text.toString();
    }

    public void start(Player player) {
        start(player, null);
    }

    public void start(Player player, UUID debugger) {
        start(player, debugger, null);
    }

    public void startBot(UUID bot) {
        if (lobby.isBot(bot)) start(null, null, bot);
    }

    private void start(Player player, UUID debugger, UUID bot) {
        if (game != null || bot == null && debugger == null && !managementAllowed(player)) return;
        if (lobby.occupied().size() < (debugger == null ? 2 : 1)) {
            if (player != null) player.sendSystemMessage(Component.translatable("game.minopp.play.no_enough_player"));
            return;
        }
        List<CardPlayer> players = new ArrayList<>();
        for (TableLobby.Seat seat : lobby.occupied()) {
            CardPlayer participant = new CardPlayer(seat.player(), seat.name());
            participant.seat = seat.index();
            participant.bot = seat.bot();
            participant.team = seat.team();
            players.add(participant);
        }
        if (debugger == null && Teams.enabled(config)) {
            int teams = Teams.count(config);
            Teams.normalize(players, teams);
            Component problem = Teams.problem(players, teams);
            if (problem != null) {
                if (player != null) player.sendSystemMessage(problem);
                else {
                    setState(problem);
                    changed();
                }
                return;
            }
        }
        AABB area = new AABB(worldPosition.getX() - 9, worldPosition.getY() - 9, worldPosition.getZ() - 9,
                worldPosition.getX() + 11, worldPosition.getY() + 11, worldPosition.getZ() + 11);
        List<Entity> entities = level.getEntities((Entity) null, area);
        for (CardPlayer participant : players) {
            Entity found = entities.stream().filter(entity -> entity.getUUID().equals(participant.uuid)).findFirst().orElse(null);
            if (found == null) {
                endRound();
                setState(Component.translatable("game.minopp.play.player_unavailable", participant.name));
                changed();
                return;
            }
            if (found instanceof Player) participant.bot = false;
            else if (found instanceof TableBotBase) participant.bot = true;
            lobby.setBot(participant.uuid, participant.bot);
        }
        handTokens.clear();
        summary = RoundSummary.EMPTY;
        game = new CardGame(players);
        lastPlayedBy = null;
        game.tableEntity = this;
        if (debugger != null) {
            game.debug = true;
            game.debugger = debugger;
            game.debugHold = true;
        }
        CardPlayer initiator = game.deAmputate(bot == null ? player.getUUID() : bot);
        if (initiator == null) initiator = new CardPlayer(player.getUUID(), player.getName().getString());
        ActionReport report = game.initiate(initiator, config.getInt(GameRules.INITIAL_HAND));
        if (!report.shouldDestroyGame && level instanceof ServerLevel serverLevel) {
            for (CardPlayer seat : players) {
                ServerPlayer recipient = serverLevel.getServer().getPlayerList().getPlayer(seat.uuid);
                if (recipient != null) HandBinding.recover(this, recipient);
            }
            TableEffectList.seatAction((ServerLevel) level, worldPosition, lobby.occupied().stream().map(TableLobby.Seat::player).toList());
        }
        handle(report, player);
    }

    public boolean isHost(Player player) {
        return player instanceof ServerPlayer server && (PlatformConfig.operator(server)
                || player.getUUID().equals(onlineHost()));
    }

    public void debug(ServerPlayer player, String action) {
        if (!inReach(player) || !PlatformConfig.debugger(player)) return;
        if (!action.equals("start") && (game == null || !game.isDebugger(game.deAmputate(player.getUUID())))) return;
        debugCommand(player, action);
    }

    public void debugCommand(ServerPlayer player, String action) {
        if (!PlatformConfig.debugger(player)) return;
        if (action.equals("start")) {
            if (game != null) stopRound(new CardPlayer(player));
            else endRound();
            if (lobby.occupied().stream().noneMatch(seat -> seat.player().equals(player.getUUID()))
                    && joinPlayer(player) < 0) {
                player.sendSystemMessage(Component.translatable("game.minopp.debug.no_seat"));
                return;
            }
            restoreHost();
            start(player, player.getUUID());
            if (game != null) player.sendSystemMessage(Component.translatable("game.minopp.debug.started"));
        } else if (game != null && game.debug) {
            if (action.equals("hold")) {
                game.debugHold = !game.debugHold;
                changed();
                player.sendSystemMessage(Component.translatable(game.debugHold ? "game.minopp.debug.hold_on" : "game.minopp.debug.hold_off"));
            } else if (action.equals("stop")) {
                stopRound(new CardPlayer(player));
                changed();
                player.sendSystemMessage(Component.translatable("game.minopp.debug.stopped"));
            } else handle(game.debugAction(action), player);
        }
    }

    public void setOwner(Player player) {
        owner = player.getUUID();
        restoreHost();
        setChanged();
    }

    public boolean mayBreak(Player player) {
        return isHost(player) || owner == null && onlineHost() == null;
    }

    private UUID onlineHost() {
        if (!(level instanceof ServerLevel server)) return host;
        var online = server.getServer().getPlayerList();
        if (owner != null && online.getPlayer(owner) != null) return owner;
        for (TableLobby.Seat seat : lobby.occupied()) {
            if (!seat.bot() && online.getPlayer(seat.player()) != null) return seat.player();
        }
        return null;
    }

    private void restoreHost() {
        UUID next = onlineHost();
        if (!Objects.equals(next, host)) {
            host = next;
            revision++;
        }
    }

    public TableLobby lobby() {
        return lobby;
    }

    public CardGame game() {
        return game;
    }

    public void configure(GameData settings) {
        config.fromTag(settings);
        trimSeats();
        normalizeTeams();
        restoreHost();
        changed();
    }

    private void trimSeats() {
        int capacity = config.getInt(GameRules.MAX_PLAYERS);
        for (TableLobby.Seat seat : lobby.occupied()) {
            if (seat.index() < capacity) continue;
            releaseSeat(seat);
        }
    }

    private void releaseSeat(TableLobby.Seat seat) {
        lobby.leave(seat.player());
        if (seat.bot() && level instanceof ServerLevel server && server.getEntity(seat.player()) instanceof TableBot bot)
            bot.discard();
    }

    public long revision() {
        return revision;
    }

    public void handlePlayerAction(ActionReport report, Player actor) {
        if (report != null && !report.isFail) lastPlayedBy = actor.getUUID();
        handle(report, actor);
    }

    public void handle(ActionReport report, Player actor) {
        if (report == null || !(level instanceof ServerLevel serverLevel) || game == null) return;
        if (report.state != null) setState(report.state.message().copy());
        if (report.winners != null) score(serverLevel, report.winners);
        if (report.shouldDestroyGame) endRound();
        for (ActionMessage message : report.messages) {
            if (message.type() == ActionMessage.Type.FAIL) {
                if (actor instanceof ServerPlayer recipient) sendNotice(recipient, message);
            } else if (message.type() == ActionMessage.Type.MESSAGE_ALL) broadcastNotice(message);
        }
        effects.accept(serverLevel, worldPosition, report.effects, award);
        if (!report.isFail || report.shouldDestroyGame || report.state != null || !report.effects.isEmpty()) changed();
    }

    private void stopRound(CardPlayer initiator) {
        ActionReport report = ActionReport.builder(game, initiator).gameDestroyed();
        report.shouldDestroyGame = true;
        handle(report, null);
    }

    private void endRound() {
        if (game != null)
            TableEffectList.seatAction((ServerLevel) level, worldPosition, lobby.occupied().stream().map(TableLobby.Seat::player).toList());
        HandBinding.clear(this);
        colorChoice(ColorChoice.NONE);
        game = null;
        lastPlayedBy = null;
        handTokens.clear();
        attendance.endRound();
    }

    private void sendNotice(ServerPlayer player, ActionMessage message) {
        SettingsNetwork.send(player, new TableNotice(GlobalPos.of(level.dimension(), worldPosition), message.type(), PlatformText.encode(message.message())));
    }

    private void broadcastNotice(ActionMessage message) {
        if (!(level instanceof ServerLevel server)) return;
        for (TableLobby.Seat participant : lobby.occupied()) {
            ServerPlayer recipient = server.getServer().getPlayerList().getPlayer(participant.player());
            if (recipient != null) sendNotice(recipient, message);
        }
    }

    private void broadcast(ServerLevel level, Component text) {
        broadcastNotice(new ActionMessage(ActionMessage.Type.MESSAGE_ALL, text));
    }

    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        botLifecycle.tick(now);
        if (now % 20 == 0) {
            if (colorChoice.player() != null && !present(level, colorChoice.player())) colorChoice(ColorChoice.NONE);
            checkAttendance(level, now);
            viewers.values().removeIf(player -> !inReach(player)
                    || level.getServer().getPlayerList().getPlayer(player.getUUID()) != player);
        }
        if (game == null) return;
        if (game.refreshDebugCatalog()) changed();
        if (now % 20 == 0) for (ServerPlayer player : level.players()) HandBinding.recover(this, player, false);
        handle(game.tickTurnTimers(), null);
        if (game == null || now % 10 != 0) return;
        if (!game.decisions.isEmpty()) {
            handle(game.tickDecisions(System.currentTimeMillis(), uuid -> AutoPlayer.isOnlinePlayer(level.getServer(), uuid)), null);
            return;
        }
        if (game.isTurnTransitioning() || game.awaitingCutIn) return;
        CardPlayer current = game.currentPlayer();
        if (now % 20 != 0) return;
        if (present(level, current.uuid)) {
            attendance.present(current.uuid);
            return;
        }
        if (!attendance.ready(current.uuid, now)) return;
        if (attendance.startCovering(current.uuid))
            broadcast(level, Component.translatable("game.minopp.play.stand_in", current.name));
        botStrategy.aiForgetChance = 0;
        handle(botStrategy.playAtGame(game, current, level.getServer()), null);
    }

    private boolean present(ServerLevel level, UUID id) {
        if (botLifecycle.isPresent(id)) return true;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
        return player != null && player.isAlive() && inReach(player) && HandBinding.hasItem(this, player);
    }

    private boolean nearby(ServerLevel level, UUID id) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
        return player != null && player.isAlive() && inReach(player);
    }

    private void checkAttendance(ServerLevel level, long now) {
        restoreHost();
        List<TableLobby.Seat> seats = lobby.occupied();
        boolean attended = false;
        for (TableLobby.Seat seat : seats) {
            if (seat.bot() || !nearby(level, seat.player())) continue;
            attended = true;
            if (game != null && present(level, seat.player())) attendance.present(seat.player());
        }
        long deadline = TableAttendance.idleDeadline(idleDeadline, now, !seats.isEmpty() && !attended && !demo);
        if (deadline != idleDeadline) {
            idleDeadline = deadline;
            setChanged();
        }
        if (deadline == 0 || now < deadline) return;
        idleDeadline = 0;
        endRound();
        seats.forEach(this::releaseSeat);
        setState(Component.translatable("game.minopp.play.no_game"));
        restoreHost();
        changed();
    }

    protected CompoundTag saveMatch() {
        GameData data = new GameData();
        if (lastPlayedBy != null) NbtUtil.putUUID(data, "lastPlayedBy", lastPlayedBy);
        data.put("bots", botLifecycle.write());
        data.putBoolean("demo", demo);
        data.putLong("stateRevision", stateRevision);
        TOKENS.encodeStart(NbtOps.INSTANCE, handTokens).result().ifPresent(value -> data.tag().put("handTokens", value));
        SCORES.encodeStart(NbtOps.INSTANCE, scores).result().ifPresent(value -> data.tag().put("scores", value));
        SCORE_NAMES.encodeStart(NbtOps.INSTANCE, scoreNames).result().ifPresent(value -> data.tag().put("scoreNames", value));
        data.put("summary", RoundSummaryData.write(summary));
        data.putString("idleState", PlatformText.encode(idleState));
        data.put("config", config.toTag());
        if (game != null) data.put("game", game.toTag());
        if (owner != null) data.putString("owner", owner.toString());
        if (idleDeadline != 0) data.putLong("idleDeadline", idleDeadline);
        return data.tag();
    }

    protected void loadMatch(CompoundTag tag) {
        GameData data = new GameData(tag);
        lastPlayedBy = NbtUtil.hasUUID(data, "lastPlayedBy") ? NbtUtil.getUUID(data, "lastPlayedBy") : null;
        botLifecycle.read(data.list("bots", 10));
        stateRevision = data.getLong("stateRevision");
        demo = data.getBoolean("demo");
        handTokens.clear();
        if (tag.contains("handTokens"))
            TOKENS.parse(NbtOps.INSTANCE, tag.get("handTokens")).result().ifPresent(handTokens::putAll);
        scores.clear();
        if (tag.contains("scores")) SCORES.parse(NbtOps.INSTANCE, tag.get("scores")).result().ifPresent(scores::putAll);
        scoreNames.clear();
        if (tag.contains("scoreNames"))
            SCORE_NAMES.parse(NbtOps.INSTANCE, tag.get("scoreNames")).result().ifPresent(scoreNames::putAll);
        summary = RoundSummaryData.read(data.compound("summary"));
        idleState = data.contains("idleState") ? PlatformText.decode(data.getString("idleState"))
                : Component.translatable("game.minopp.play.no_game");
        if (data.contains("config")) config.fromTag(data.compound("config"));
        game = data.contains("game") ? new CardGame(data.compound("game")) : null;
        if (game != null) game.tableEntity = this;
        updateView();
        if (game == null) trimSeats();
        String ownerKey = data.contains("owner") ? "owner" : "host";
        owner = data.contains(ownerKey) ? UUID.fromString(data.getString(ownerKey)) : null;
        idleDeadline = data.getLong("idleDeadline");
        restoreHost();
    }

    private void changed() {
        colorChoice(ColorChoice.NONE);
        revision++;
        boolean viewChanged = updateView();
        if (level != null && (viewChanged || game == null || sentStateRevision != stateRevision))
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        sentStateRevision = stateRevision;
        setChanged();
        syncViews();
    }
}
