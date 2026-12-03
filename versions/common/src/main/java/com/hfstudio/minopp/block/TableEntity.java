package com.hfstudio.minopp.block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.hfstudio.minopp.config.GameplayConfig;
import com.hfstudio.minopp.config.PlatformConfig;
import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.effect.TableEffects;
import com.hfstudio.minopp.entity.TableBot;
import com.hfstudio.minopp.game.ActionMessage;
import com.hfstudio.minopp.game.ActionReport;
import com.hfstudio.minopp.game.AutoPlayer;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.TableAttendance;
import com.hfstudio.minopp.game.TableConfig;
import com.hfstudio.minopp.game.Teams;
import com.hfstudio.minopp.gui.CardModels;
import com.hfstudio.minopp.gui.PlatformTableMenu;
import com.hfstudio.minopp.item.HandBinding;
import com.hfstudio.minopp.Mino;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.SimpleMenuProvider;

public class TableEntity extends BlockEntity {

    private final TableEffects effects = new TableEffects();
    protected ItemStack award = ItemStack.EMPTY;
    protected final TableLobby lobby = new TableLobby();
    public final TableConfig config = new TableConfig();
    private static final Codec<Map<UUID, UUID>> TOKENS = Codec.unboundedMap(UUIDUtil.STRING_CODEC, UUIDUtil.CODEC);
    private final Map<UUID, UUID> handTokens = new HashMap<>();
    private final Map<UUID, Integer> scores = new HashMap<>();
    private static final Codec<Map<UUID, Integer>> SCORES = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT);
    private UUID host;
    private UUID owner;
    private long idleDeadline;
    private final TableAttendance attendance = new TableAttendance();
    private final AutoPlayer botStrategy = new AutoPlayer();
    private long nextBotAction;
    private static final String[] BOT_NAMES = {"Pudding", "Luna", "Dusty", "Pepper", "Mochi", "Biscuit", "Nova", "Ziggy",
            "Clover", "Maple", "Pixel", "Sprout", "Tofu", "Juniper", "Waffle", "Comet", "Hazel", "Noodle", "Bean", "Pebble"};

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
        return tag;
    }

    protected void readView(int model, int layers) {
        topModel = model;
        deckLayers = Math.max(0, Math.min(5, layers));
    }

    private boolean updateView() {
        int model = game == null || game.topCard == null ? 0 : CardModels.modelId(game.topFace());
        int layers = game == null ? 0 : Math.min(5, (game.deck.size() + 7) / 8);
        if (topModel == model && deckLayers == layers) return false;
        readView(model, layers);
        return true;
    }

    public TableEntity(BlockPos pos, BlockState state) {
        super(Mino.TABLE_ENTITY.get(), pos, state);
    }

    public void use(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        if (game == null) {
            if (player.isSecondaryUseActive()) {
                if (lobby.leave(player.getUUID())) {
                    restoreHost();
                    changed();
                }
                return;
            }
            int seat = lobby.join(player.getUUID(), player.getName().getString(), player.position(), getBlockPos(), config.getInt(GameRules.MAX_PLAYERS));
            if (seat < 0) {
                if (isHost(player)) {
                    open(serverPlayer);
                    return;
                }
                player.sendSystemMessage(Component.translatable("game.minopp.debug.no_seat"));
                return;
            }
            restoreHost();
            changed();
        }
        HandBinding.recover(this, serverPlayer);
        open(serverPlayer);
    }

    public void open(ServerPlayer serverPlayer) {
        serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, viewer) -> new PlatformTableMenu(id, inventory, this),
                Component.translatable("gui.minopp.seats.title")));
    }

    public void setAward(ItemStack stack) {
        award = stack.copy();
        setChanged();
    }

    private void score(ServerLevel level, List<CardPlayer> winners) {
        int target = config.getInt(GameRules.SCORE_TARGET);
        if (target <= 0 || winners.isEmpty()) return;
        List<CardPlayer> others = new ArrayList<>(game.players);
        others.removeAll(winners);
        int points = game.handPoints(others);
        CardPlayer leader = null;
        int best = -1;
        for (CardPlayer winner : winners) {
            int total = scores.merge(winner.uuid, points, (a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b));
            broadcast(level, Component.translatable("game.minopp.play.points", winner.name, CardGame.formatPoints(points),
                    CardGame.formatPoints(total), target));
            if (total > best) {
                leader = winner;
                best = total;
            }
        }
        if (best >= target && leader != null) {
            broadcast(level, Component.translatable("game.minopp.play.match_won", leader.name, best));
            scores.clear();
        }
    }

    public boolean mayManageBots(Player player) {
        return isHost(player) || GameplayConfig.FILE.instance().everyoneCanManageBots;
    }

    public void addBot(Player player) {
        if (game != null || !mayManageBots(player) || !(level instanceof ServerLevel serverLevel)) return;
        int capacity = config.getInt(GameRules.MAX_PLAYERS);
        int index = lobby.freeSeat(capacity);
        if (index < 0) return;
        String name = BOT_NAMES[index % BOT_NAMES.length];
        TableBot bot = TableBot.seat(serverLevel, worldPosition, index, capacity, name);
        if (bot != null) {
            lobby.addBot(index, bot.getUUID(), name);
            changed();
        }
    }

    public void removeBot(Player player, TableLobby.Seat seat) {
        if (game != null || !mayManageBots(player) || !lobby.isBot(seat.player())) return;
        releaseSeat(seat);
        changed();
    }

    public void nextTeam(Player player, TableLobby.Seat seat) {
        if (game != null || !Teams.enabled(config) || !(seat.player().equals(player.getUUID()) || seat.bot() && isHost(player)))
            return;
        lobby.nextTeam(seat, Teams.count(config));
        changed();
    }

    public void start(Player player) {
        if (game != null || !isHost(player) || lobby.occupied().size() < 2) return;
        List<CardPlayer> players = new ArrayList<>();
        for (TableLobby.Seat seat : lobby.occupied()) {
            CardPlayer participant = new CardPlayer(seat.player(), seat.name());
            participant.seat = seat.index();
            participant.bot = seat.bot();
            participant.team = seat.team();
            players.add(participant);
        }
        if (Teams.enabled(config)) {
            int teams = Teams.count(config);
            Teams.normalize(players, teams);
            Component problem = Teams.problem(players, teams);
            if (problem != null) {
                player.sendSystemMessage(problem);
                return;
            }
        }
        handTokens.clear();
        game = new CardGame(players);
        game.tableEntity = this;
        CardPlayer initiator = game.deAmputate(player.getUUID());
        if (initiator == null) initiator = new CardPlayer(player.getUUID(), player.getName().getString());
        handle(game.initiate(initiator, config.getInt(GameRules.INITIAL_HAND)), player);
        if (game != null && level instanceof ServerLevel serverLevel) {
            for (CardPlayer seat : players) {
                ServerPlayer recipient = serverLevel.getServer().getPlayerList().getPlayer(seat.uuid);
                if (recipient != null) HandBinding.recover(this, recipient);
            }
        }
    }

    public boolean isHost(Player player) {
        return player instanceof ServerPlayer server && (PlatformConfig.operator(server)
                || player.getUUID().equals(onlineHost()));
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

    public void handle(ActionReport report, Player actor) {
        if (report == null || !(level instanceof ServerLevel serverLevel) || game == null) return;
        for (ActionMessage message : report.messages) {
            if (message.type() == ActionMessage.Type.FAIL) {
                if (actor != null) actor.sendSystemMessage(message.message());
            } else broadcast(serverLevel, message.message());
        }
        if (report.state != null) broadcast(serverLevel, report.state.message());
        if (report.winners != null) score(serverLevel, report.winners);
        effects.accept(serverLevel, worldPosition, report.effects, award);
        if (report.shouldDestroyGame) endRound();
        if (!report.isFail || report.shouldDestroyGame || report.state != null || !report.effects.isEmpty()) changed();
    }

    private void endRound() {
        game = null;
        handTokens.clear();
        attendance.endRound();
        nextBotAction = 0;
    }

    private void broadcast(ServerLevel level, Component text) {
        for (CardPlayer participant : game.players) {
            ServerPlayer recipient = level.getServer().getPlayerList().getPlayer(participant.uuid);
            if (recipient != null) recipient.sendSystemMessage(text);
        }
    }

    public void tick(ServerLevel level) {
        effects.tick(level, worldPosition);
        long now = level.getGameTime();
        if (now % 20 == 0) checkAttendance(level, now);
        if (game == null) return;
        handle(game.tickDecisions(System.currentTimeMillis(), uuid -> level.getServer().getPlayerList().getPlayer(uuid) != null), null);
        if (game != null) handle(game.tickTurnTimers(), null);
        if (game == null || game.isTurnTransitioning() || game.awaitingCutIn || !game.decisions.isEmpty()) return;
        CardPlayer current = game.currentPlayer();
        if (current.bot) {
            if (now < nextBotAction) return;
            nextBotAction = now + 10 + level.getRandom().nextInt(30);
        } else {
            if (now % 20 != 0) return;
            if (present(level, current.uuid)) {
                attendance.present(current.uuid);
                return;
            }
            if (!attendance.ready(current.uuid, now)) return;
            if (attendance.startCovering(current.uuid))
                broadcast(level, Component.translatable("game.minopp.play.stand_in", current.name));
        }
        handle(botStrategy.playAtGame(game, current, level.getServer()), null);
    }

    private boolean present(ServerLevel level, UUID id) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
        return player != null && player.isAlive() && inReach(player);
    }

    private void checkAttendance(ServerLevel level, long now) {
        restoreHost();
        List<TableLobby.Seat> seats = lobby.occupied();
        boolean attended = false;
        for (TableLobby.Seat seat : seats) {
            if (seat.bot() || !present(level, seat.player())) continue;
            attended = true;
            attendance.present(seat.player());
        }
        long deadline = TableAttendance.idleDeadline(idleDeadline, now, !seats.isEmpty() && !attended);
        if (deadline != idleDeadline) {
            idleDeadline = deadline;
            setChanged();
        }
        if (deadline == 0 || now < deadline) return;
        idleDeadline = 0;
        endRound();
        seats.forEach(this::releaseSeat);
        restoreHost();
        changed();
    }

    protected CompoundTag saveMatch() {
        GameData data = new GameData();
        TOKENS.encodeStart(NbtOps.INSTANCE, handTokens).result().ifPresent(value -> data.tag().put("handTokens", value));
        SCORES.encodeStart(NbtOps.INSTANCE, scores).result().ifPresent(value -> data.tag().put("scores", value));
        data.put("config", config.toTag());
        if (game != null) data.put("game", game.toTag());
        if (owner != null) data.putString("owner", owner.toString());
        if (idleDeadline != 0) data.putLong("idleDeadline", idleDeadline);
        return data.tag();
    }

    protected void loadMatch(CompoundTag tag) {
        GameData data = new GameData(tag);
        handTokens.clear();
        if (tag.contains("handTokens"))
            TOKENS.parse(NbtOps.INSTANCE, tag.get("handTokens")).result().ifPresent(handTokens::putAll);
        scores.clear();
        if (tag.contains("scores")) SCORES.parse(NbtOps.INSTANCE, tag.get("scores")).result().ifPresent(scores::putAll);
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
        revision++;
        if (updateView() && level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        setChanged();
    }
}
