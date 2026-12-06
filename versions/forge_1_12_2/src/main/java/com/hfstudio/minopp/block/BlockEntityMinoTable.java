package com.hfstudio.minopp.block;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.LinkedHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.ITickable;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.config.MinoConfig;
import com.hfstudio.minopp.entity.TableBot;
import com.hfstudio.minopp.entity.BotNames;
import com.hfstudio.minopp.entity.TableBotLifecycle;
import com.hfstudio.minopp.effect.TableEffects;
import com.hfstudio.minopp.game.ActionMessage;
import com.hfstudio.minopp.game.ActionReport;
import com.hfstudio.minopp.util.NbtUtil;
import com.hfstudio.minopp.game.AutoPlayer;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardFace;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.TableAttendance;
import com.hfstudio.minopp.game.RoundSummary;
import com.hfstudio.minopp.game.HandMask;
import com.hfstudio.minopp.gui.TableSnapshot;
import com.hfstudio.minopp.gui.NoticeTimeline;
import com.hfstudio.minopp.gui.TableNotice;
import com.hfstudio.minopp.gui.TableEffectList;
import com.hfstudio.minopp.render.TableCards;
import com.hfstudio.minopp.render.TableCardsData;
import com.hfstudio.minopp.render.TableHandMotion;
import com.hfstudio.minopp.gui.ColorChoice;
import com.hfstudio.minopp.gui.ColorChoiceData;
import com.hfstudio.minopp.gui.PlatformText;
import com.hfstudio.minopp.platform.RoundSummaryData;
import com.hfstudio.minopp.game.TableConfig;
import com.hfstudio.minopp.game.Teams;
import com.hfstudio.minopp.item.HandItem;
import com.hfstudio.minopp.util.Chat;

public class BlockEntityMinoTable extends TileEntity implements ITickable {
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(pos).grow(20);
    }

    public final TableConfig config = new TableConfig();
    private final CardPlayer[] seats = new CardPlayer[GameRules.get(GameRules.MAX_PLAYERS).max()];
    private final AutoPlayer strategy = new AutoPlayer();
    private final TableAttendance attendance = new TableAttendance();
    private final TableEffects effects = new TableEffects();
    private final TableBotLifecycle botLifecycle = new TableBotLifecycle(this);

    public void disposeTable() {
        endRound();
        botLifecycle.dispose();
        Arrays.fill(seats, null);
        markDirty();
    }

    private final Map<UUID, Integer> scores = new LinkedHashMap<>();
    private NBTTagCompound scoreNames = new NBTTagCompound();
    private UUID lastPlayedBy;
    private RoundSummary summary = RoundSummary.EMPTY;
    private NBTTagCompound idleView = new NBTTagCompound();
    private ITextComponent idleState = Chat.translatable("game.minopp.play.no_game");
    private NBTTagCompound clientView = new NBTTagCompound();
    private final Map<UUID, EntityPlayerMP> viewers = new HashMap<>();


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
        if (world == null || world.isRemote || colorChoice.equals(next)) return;
        colorChoice = next;
        colorChoiceRevision++;
        world.notifyBlockUpdate(pos, world.getBlockState(pos), world.getBlockState(pos), 2);
    }

    public void clearColorChoice(UUID player) {
        if (Objects.equals(colorChoice.player(), player)) colorChoice(ColorChoice.NONE);
    }

    private void readColorChoice(NBTTagCompound tag) {
        long revision = tag.getLong("revision");
        if (revision < colorChoiceRevision) return;
        ColorChoice next = ColorChoiceData.read(tag);
        if (!Objects.equals(colorChoice.player(), next.player()) || colorChoice.ring() != next.ring()
                || !colorChoice.colors().equals(next.colors())) colorChoiceSince = System.currentTimeMillis();
        colorChoice = next;
        colorChoiceRevision = revision;
    }

    private final NoticeTimeline notices = new NoticeTimeline(PlatformText.encode(Chat.translatable("game.minopp.play.no_game")));

    public NoticeTimeline notices() {
        return notices;
    }


    public UUID lastPlayedBy() {
        return lastPlayedBy;
    }

    public NBTTagCompound clientView() {
        return clientView;
    }

    public void updateClientView(NBTTagCompound data) {
        clientView = data;
        lastPlayedBy = NbtUtil.hasUUID(data, "lastPlayedBy") ? NbtUtil.getUUID(data, "lastPlayedBy") : null;
        config.fromTag(data.getCompoundTag("tableConfig"));
        demo = data.getBoolean("demo");
        game = data.hasKey("game") ? new CardGame(data.getCompoundTag("game")) : null;
        if (game != null) game.tableEntity = this;
        idleState = Chat.fromJson(data.getString("state"));
        summary = RoundSummaryData.read(data.getCompoundTag("summary"));
        observeMessages(data.getBoolean("activeGame"), data.getLong("gameId"), data.getLong("stateRevision"), data.getString("state"));
    }

    public void observeMessages(boolean active, long game, long revision, String state) {
        notices.observe(game, active, revision, state);
    }

    private NBTTagCompound gameView() {
        NBTTagCompound full = new NBTTagCompound();
        if (game != null) full.setTag("game", game.toTag());
        return full;
    }

    public NBTTagCompound snapshot(UUID viewer) {
        return snapshot(viewer, gameView());
    }

    private NBTTagCompound snapshot(UUID viewer, NBTTagCompound full) {
        NBTTagCompound data = HandMask.clientTableTag(full, viewer, config.getBool(GameRules.FLIP_BACKS),
                MinoConfig.gameplay.allowPeeking && config.getBool(GameRules.PEEK_HANDS));
        data.setTag("tableConfig", config.toTag());
        data.setBoolean("demo", demo);
        data.setLong("revision", revision);
        data.setLong("pos", pos.toLong());
        data.setString("state", Chat.toJson(idleState));
        data.setTag("summary", RoundSummaryData.write(summary));
        data.setLong("stateRevision", stateRevision);
        data.setBoolean("activeGame", game != null);
        data.setLong("gameId", game == null ? 0 : game.id);
        if (lastPlayedBy != null) NbtUtil.putUUID(data, "lastPlayedBy", lastPlayedBy);
        return data;
    }

    public void watch(EntityPlayerMP player) {
        if (!inReach(player)) return;
        viewers.put(player.getUniqueID(), player);
        Mino.NETWORK.sendTo(new TableSnapshot(player.dimension, pos, snapshot(player.getUniqueID())), player);
    }

    private void trimViewers() {
        viewers.values().removeIf(player -> !inReach(player)
                || world.getMinecraftServer().getPlayerList().getPlayerByUUID(player.getUniqueID()) != player);
    }

    private void syncViews() {
        if (!(world instanceof WorldServer server)) return;
        for (CardPlayer seat : occupied()) {
            if (seat.bot) continue;
            EntityPlayerMP player = server.getMinecraftServer().getPlayerList().getPlayerByUUID(seat.uuid);
            if (player != null && inReach(player)) viewers.put(player.getUniqueID(), player);
        }
        trimViewers();
        if (viewers.isEmpty()) return;
        NBTTagCompound full = gameView();
        for (EntityPlayerMP viewer : viewers.values())
            Mino.NETWORK.sendTo(new TableSnapshot(viewer.dimension, pos, snapshot(viewer.getUniqueID(), full)), viewer);
    }

    public NBTTagCompound idleView() {
        return idleView;
    }

    public RoundSummary summary() {
        return summary;
    }

    public ITextComponent state() {
        return idleState.createCopy();
    }

    private NBTTagCompound tokens = new NBTTagCompound();
    private UUID owner;
    private UUID lastHost;
    private CardGame game;


    private long revision;
    private long idleDeadline;
    private boolean demo;
    private long stateRevision;
    private long sentStateRevision;
    private ItemStack award = ItemStack.EMPTY;

    public CardGame game() {
        return game;
    }

    public long revision() {
        return revision;
    }

    public List<CardPlayer> occupied() {
        List<CardPlayer> result = new ArrayList<>();
        for (CardPlayer seat : seats) if (seat != null) result.add(seat);
        return result;
    }

    public void setOwner(UUID id) {
        owner = id;
        markDirty();
    }

    public boolean isDemo() {
        return demo;
    }

    public void setDemo(boolean enabled) {
        demo = enabled;
        revision++;
        markDirty();
        world.notifyBlockUpdate(pos, world.getBlockState(pos), world.getBlockState(pos), 2);
        syncViews();
    }

    public boolean controlsAllowed(EntityPlayer player) {
        if (!demo) return true;
        player.sendMessage(Chat.translatable("game.minopp.play.table_in_demo"));
        return false;
    }

    private void setState(ITextComponent state) {
        idleState = state;
        stateRevision++;
    }

    public void force(EntityPlayerMP player, boolean draw, int count) {
        if (!player.canUseCommand(2, "minopp") || HandItem.boundTable(player) != this) return;
        CardPlayer member = game.deAmputate(player.getUniqueID());
        ActionReport report = ActionReport.builder(game, member);
        if (draw) game.doDrawCard(member, count, report);
        else if (!member.hand.isEmpty()) game.doDiscardCard(member, member.hand.get(0), report);
        handle(report, player);
    }

    public void setAward(ItemStack stack) {
        award = stack.copy();
        markDirty();
    }

    public boolean inReach(EntityPlayer player) {
        return !isInvalid() && player.world == world && player.getDistanceSq(pos.getX() + 1.5, pos.getY() + 0.5, pos.getZ() + 1.5) <= 256;
    }

    private UUID host() {
        if (world.getMinecraftServer() == null) return null;
        var online = world.getMinecraftServer().getPlayerList();
        if (owner != null && online.getPlayerByUUID(owner) != null) return owner;
        for (CardPlayer seat : seats)
            if (seat != null && !seat.bot && online.getPlayerByUUID(seat.uuid) != null) return seat.uuid;
        return null;
    }

    public boolean canManage(EntityPlayer player) {
        UUID host = host();
        return player.canUseCommand(2, "minopp") || player.getUniqueID().equals(host) || owner == null && host == null;
    }

    public String hostName() {
        UUID id = host();
        if (id == null) return "";
        return world.getMinecraftServer().getPlayerList().getPlayerByUUID(id).getName();
    }

    public String scoreSummary() {
        StringBuilder text = new StringBuilder();
        for (var entry : scores.entrySet()) {
            String id = entry.getKey().toString();
            String name = scoreNames.hasKey(id, 8) ? scoreNames.getString(id) : "?";
            text.append("  §f").append(name).append(" §6").append(entry.getValue());
        }
        return text.toString();
    }

    public boolean managementAllowed(EntityPlayer player) {
        if (canManage(player)) return true;
        String name = hostName();
        player.sendMessage(Chat.translatable("game.minopp.play.host_only", name.isEmpty() ? "?" : name));
        return false;
    }

    private boolean botManagementAllowed(EntityPlayer player) {
        if (mayManageBots(player)) return true;
        player.sendMessage(Chat.translatable("game.minopp.play.bot_permission"));
        return false;
    }

    public boolean mayManageBots(EntityPlayer player) {
        return canManage(player) || MinoConfig.gameplay.everyoneCanManageBots;
    }

    private CardPlayer seat(UUID id) {
        for (CardPlayer seat : seats) if (seat != null && seat.uuid.equals(id)) return seat;
        return null;
    }

    public boolean hasBot(UUID id) {
        CardPlayer seat = seat(id);
        return seat != null && seat.bot;
    }

    public NBTTagCompound botConfig(UUID id) {
        if (!(world instanceof WorldServer server) || !(server.getEntityFromUuid(id) instanceof TableBot bot))
            return null;
        NBTTagCompound config = bot.settings();
        config.setInteger("entity", bot.getEntityId());
        return config;
    }

    public void configureBot(EntityPlayer player, UUID id, NBTTagCompound settings, boolean remove) {
        if (!player.canUseCommand(2, "") || !hasBot(id) || !(world instanceof WorldServer server)
                || !(server.getEntityFromUuid(id) instanceof TableBot bot)) return;
        CardPlayer seat = seat(id);
        if (remove) {
            if (game != null) {
                player.sendMessage(Chat.translatable("game.minopp.play.bot_round_active"));
                return;
            }
            release(seat);
        } else {
            bot.updateSettings(settings);
            String name = bot.getName();
            seat.name = name;
            if (game != null && game.deAmputate(id) != null) game.deAmputate(id).name = name;
        }
        changed();
    }

    public void use(EntityPlayer player) {
        if (!inReach(player) || !controlsAllowed(player)) return;
        if (!player.isSneaking()) {
            if (game != null) {
                HandItem.recover(this, player);
                return;
            }
            if (joinPlayer(player) < 0 && !canManage(player)) {
                player.sendMessage(Chat.translatable("game.minopp.debug.no_seat"));
                return;
            }
        }
        player.openGui(Mino.instance, 1, world, pos.getX(), pos.getY(), pos.getZ());
    }

    public int joinPlayer(EntityPlayer player) {
        if (game != null) return -1;
        CardPlayer previous = seat(player.getUniqueID());
        int index = SeatPlacement.choose(player.posX - pos.getX() - 1.5, player.posZ - pos.getZ() - 1.5,
                config.getInt(GameRules.MAX_PLAYERS), candidate -> seats[candidate] == null || seats[candidate] == previous);
        if (index < 0) return -1;
        CardPlayer member = new CardPlayer(player);
        member.seat = index;
        if (previous != null) {
            member.team = previous.team;
            seats[previous.seat] = null;
        }
        seats[index] = member;
        Teams.normalize(occupied(), Teams.count(config));
        changed();
        return index;
    }

    public void open(EntityPlayer player) {
        player.openGui(Mino.instance, 0, world, pos.getX(), pos.getY(), pos.getZ());
    }

    public UUID token(UUID player) {
        return tokens.getUniqueId(player.toString());
    }

    public UUID renew(UUID player) {
        UUID value = UUID.randomUUID();
        tokens.setUniqueId(player.toString(), value);
        markDirty();
        return value;
    }

    private int freeSeat() {
        for (int i = 0; i < config.getInt(GameRules.MAX_PLAYERS); i++) if (seats[i] == null) return i;
        return -1;
    }

    public void addBot(EntityPlayer player) {
        addBots(player, 1);
    }

    public void addBots(EntityPlayer player, int limit) {
        if (game != null || !botManagementAllowed(player)) return;
        int added = 0;
        while (added < limit) {
            int i = freeSeat();
            if (i < 0 || !spawnBot(i)) break;
            added++;
        }
        if (added > 0) changed();
        else player.sendMessage(Chat.translatable("game.minopp.play.table_full"));
    }

    private boolean spawnBot(int i) {
        TableBot bot = new TableBot(world);
        bot.seatAt(pos, i, config.getInt(GameRules.MAX_PLAYERS));
        bot.setCustomNameTag(BotNames.available(occupied().stream().map(member -> member.name).toList(), world.rand::nextInt));
        bot.getEntityData().setLong("table", pos.toLong());
        if (!world.spawnEntity(bot)) return false;
        CardPlayer member = new CardPlayer(bot.getUniqueID(), bot.getName());
        member.bot = true;
        member.seat = i;
        if (Teams.enabled(config)) member.team = Teams.smallest(occupied(), Teams.count(config));
        seats[i] = member;
        return true;
    }

    public boolean enrollBot(TableBot bot) {
        if (game != null || bot.world != world) return false;
        int capacity = config.getInt(GameRules.MAX_PLAYERS);
        if (freeSeat() < 0) return false;
        int index = SeatPlacement.choose(bot.posX - pos.getX() - 1.5, bot.posZ - pos.getZ() - 1.5,
                capacity, candidate -> seats[candidate] == null);
        if (index < 0) return false;
        CardPlayer member = new CardPlayer(bot.getUniqueID(), bot.hasCustomName() ? bot.getName() : BotNames.random(world.rand::nextInt));
        member.bot = true;
        member.seat = index;
        seats[index] = member;
        Teams.normalize(occupied(), Teams.count(config));
        changed();
        return true;
    }

    private void release(CardPlayer seat) {
        seats[seat.seat] = null;
        if (seat.bot && world instanceof WorldServer server && server.getEntityFromUuid(seat.uuid) instanceof TableBot bot)
            bot.setDead();
    }

    public void clearBots(EntityPlayer player) {
        removeBots(player, seats.length);
    }

    public void removeBots(EntityPlayer player, int limit) {
        if (game != null || !botManagementAllowed(player)) return;
        int removed = 0;
        for (int i = seats.length - 1; i >= 0 && removed < limit; i--) {
            if (seats[i] == null || !seats[i].bot) continue;
            release(seats[i]);
            removed++;
        }
        if (removed > 0) changed();
        player.sendMessage(Chat.translatable(removed == 0 ? "game.minopp.play.no_bots" : "game.minopp.play.bots_removed", removed));
    }

    public void leave(EntityPlayer player) {
        CardPlayer member = seat(player.getUniqueID());
        if (game != null || member == null) return;
        release(member);
        changed();
    }

    public void resetSeats(EntityPlayer player) {
        if (game != null || !managementAllowed(player)) return;
        TableEffectList.seatAction((WorldServer) world, pos, occupied().stream().map(member -> member.uuid).toList());
        for (CardPlayer member : occupied()) release(member);
        scores.clear();
        scoreNames = new NBTTagCompound();
        setState(Chat.translatable("game.minopp.play.seats_reset", player.getName()));
        changed();
    }

    public void autoTeams(EntityPlayer player) {
        if (game != null || !Teams.enabled(config) || !managementAllowed(player)) return;
        Teams.autoAssign(occupied(), Teams.count(config));
        changed();
    }

    public void updateSettings(EntityPlayer player, Runnable edit) {
        if (game != null || !managementAllowed(player)) return;
        edit.run();
        refreshConfiguration();
    }

    public void configure(NBTTagCompound settings) {
        config.fromTag(settings);
        refreshConfiguration();
    }

    private void refreshConfiguration() {
        for (CardPlayer p : occupied()) if (p.seat >= config.getInt(GameRules.MAX_PLAYERS)) release(p);
        Teams.normalize(occupied(), Teams.count(config));
        changed();
    }

    public void nextTeam(EntityPlayer player, CardPlayer p) {
        nextTeam(player, p, 1);
    }

    public void nextTeam(EntityPlayer player, CardPlayer p, int direction) {
        if (game == null && Teams.enabled(config) && (p.uuid.equals(player.getUniqueID()) || world.getMinecraftServer().getPlayerList().getPlayerByUUID(p.uuid) == null && canManage(player))) {
            p.team = Math.floorMod(Math.max(0, p.team) + direction, Teams.count(config));
            changed();
        }
    }

    public void start(EntityPlayer caller) {
        start(caller, null);
    }

    public void start(EntityPlayer caller, UUID debugger) {
        start(caller, debugger, null);
    }

    public void startBot(UUID bot) {
        if (hasBot(bot)) start(null, null, bot);
    }

    private void start(EntityPlayer caller, UUID debugger, UUID bot) {
        if (game != null || bot == null && debugger == null && !managementAllowed(caller)) return;
        List<CardPlayer> players = new ArrayList<>();
        for (CardPlayer p : occupied()) players.add(p.seatCopy());
        if (players.size() < (debugger == null ? 2 : 1)) {
            if (caller != null) caller.sendMessage(Chat.translatable("game.minopp.play.no_enough_player"));
            return;
        }
        if (debugger == null && Teams.enabled(config)) {
            Teams.normalize(players, Teams.count(config));
            ITextComponent error = Teams.problem(players, Teams.count(config));
            if (error != null) {
                if (caller != null) caller.sendMessage(error);
                else {
                    setState(error);
                    changed();
                }
                return;
            }
        }
        AxisAlignedBB area = new AxisAlignedBB(pos.getX() - 9, pos.getY() - 9, pos.getZ() - 9,
                pos.getX() + 11, pos.getY() + 11, pos.getZ() + 11);
        List<Entity> entities = world.getEntitiesWithinAABB(Entity.class, area);
        for (CardPlayer participant : players) {
            Entity found = entities.stream().filter(entity -> entity.getUniqueID().equals(participant.uuid)).findFirst().orElse(null);
            if (found == null) {
                endRound();
                setState(Chat.translatable("game.minopp.play.player_unavailable", participant.name));
                changed();
                return;
            }
            if (found instanceof EntityPlayer) participant.bot = false;
            else if (found instanceof TableBot) participant.bot = true;
            seat(participant.uuid).bot = participant.bot;
        }
        summary = RoundSummary.EMPTY;
        game = new CardGame(players);
        lastPlayedBy = null;
        game.tableEntity = this;
        if (debugger != null) {
            game.debug = true;
            game.debugger = debugger;
            game.debugHold = true;
        }
        ActionReport report = game.initiate(bot == null ? new CardPlayer(caller) : game.deAmputate(bot), config.getInt(GameRules.INITIAL_HAND));
        if (!report.shouldDestroyGame) {
            for (EntityPlayer p : world.playerEntities) if (inReach(p)) HandItem.recover(this, p);
            TableEffectList.seatAction((WorldServer) world, pos, occupied().stream().map(member -> member.uuid).toList());
        }
        handle(report, caller);
    }

    private void stopRound(CardPlayer initiator) {
        ActionReport report = ActionReport.builder(game, initiator).gameDestroyed();
        report.shouldDestroyGame = true;
        handle(report, null);
    }

    private void endRound() {
        if (game != null)
            TableEffectList.seatAction((WorldServer) world, pos, occupied().stream().map(member -> member.uuid).toList());
        HandItem.clear(this);
        colorChoice(ColorChoice.NONE);
        game = null;
        lastPlayedBy = null;
        tokens = new NBTTagCompound();
        attendance.endRound();
    }

    public void debug(EntityPlayerMP player, String action) {
        if (!inReach(player) || !TableCommand.canDebug(player)) return;
        if (!action.equals("start") && (game == null || !game.isDebugger(game.deAmputate(player.getUniqueID()))))
            return;
        debugCommand(player, action);
    }

    public void debugCommand(EntityPlayerMP player, String action) {
        if (!TableCommand.canDebug(player)) return;
        if (action.equals("start")) {
            if (game != null) stopRound(new CardPlayer(player));
            else endRound();
            if (seat(player.getUniqueID()) == null && joinPlayer(player) < 0) {
                player.sendMessage(Chat.translatable("game.minopp.debug.no_seat"));
                return;
            }
            start(player, player.getUniqueID());
            if (game != null) player.sendMessage(Chat.translatable("game.minopp.debug.started"));
        } else if (game != null && game.debug) {
            if (action.equals("hold")) {
                game.debugHold = !game.debugHold;
                changed();
                player.sendMessage(Chat.translatable(game.debugHold ? "game.minopp.debug.hold_on" : "game.minopp.debug.hold_off"));
            } else if (action.equals("stop")) {
                stopRound(new CardPlayer(player));
                changed();
                player.sendMessage(Chat.translatable("game.minopp.debug.stopped"));
            } else handle(game.debugAction(action), player);
        }
    }

    public void stop(EntityPlayer player) {
        if (game != null && managementAllowed(player)) {
            stopRound(new CardPlayer(player));
            changed();
        }
    }

    private void sendNotice(EntityPlayerMP player, ActionMessage message) {
        Mino.NETWORK.sendTo(new TableNotice(world.provider.getDimension(), pos, message.type(), PlatformText.encode(message.message())), player);
    }

    private void broadcastNotice(ActionMessage message) {
        for (CardPlayer participant : occupied()) {
            EntityPlayerMP recipient = world.getMinecraftServer().getPlayerList().getPlayerByUUID(participant.uuid);
            if (recipient != null) sendNotice(recipient, message);
        }
    }

    private void broadcast(ITextComponent text) {
        broadcastNotice(new ActionMessage(ActionMessage.Type.MESSAGE_ALL, text));
    }

    public void handlePlayerAction(ActionReport report, EntityPlayer actor) {
        if (report != null && !report.isFail) lastPlayedBy = actor.getUniqueID();
        handle(report, actor);
    }

    public void handle(ActionReport report, EntityPlayer actor) {
        if (report == null) return;
        if (report.state != null) setState(report.state.message().createCopy());
        if (report.winners != null) {
            summary = RoundSummary.score(game, report.winners, scores, config.getInt(GameRules.SCORE_TARGET));
            if (summary.target() > 0) for (CardPlayer winner : report.winners)
                scoreNames.setString(winner.uuid.toString(), winner.name);
            if (!summary.matchWinner().isEmpty()) scoreNames = new NBTTagCompound();

            if (summary.target() > 0) for (RoundSummary.Entry entry : summary.entries()) {
                if (entry.winner())
                    broadcast(Chat.translatable("game.minopp.play.points", entry.name(), CardGame.formatPoints(entry.gained()),
                            CardGame.formatPoints(entry.total()), summary.target()));
            }
            if (!summary.matchWinner().isEmpty()) {
                int best = summary.entries().stream().filter(RoundSummary.Entry::winner).mapToInt(RoundSummary.Entry::total).max().orElse(0);
                broadcast(Chat.translatable("game.minopp.play.match_won", summary.matchWinner(), best));
            }
        }
        if (report.shouldDestroyGame) endRound();
        for (ActionMessage message : report.messages) {
            if (message.type() == ActionMessage.Type.FAIL) {
                if (actor instanceof EntityPlayerMP recipient) sendNotice(recipient, message);
            } else if (message.type() == ActionMessage.Type.MESSAGE_ALL) broadcastNotice(message);
        }
        effects.accept((WorldServer) world, pos, report.effects, award);
        if (!report.isFail || report.shouldDestroyGame || report.state != null || !report.effects.isEmpty()) changed();
    }

    private boolean present(UUID id) {
        if (botLifecycle.isPresent(id)) return true;
        EntityPlayer player = world.getPlayerEntityByUUID(id);
        return player != null && player.isEntityAlive() && inReach(player) && HandItem.hasItem(this, player);
    }

    private boolean nearby(UUID id) {
        EntityPlayer player = world.getPlayerEntityByUUID(id);
        return player != null && player.isEntityAlive() && inReach(player);
    }

    @Override
    public void update() {
        if (world.isRemote) return;
        long now = world.getTotalWorldTime();
        botLifecycle.tick(now);
        if (now % 20 == 0) {
            if (colorChoice.player() != null && !present(colorChoice.player())) colorChoice(ColorChoice.NONE);
            trimViewers();
            UUID host = host();
            if (!Objects.equals(host, lastHost)) {
                lastHost = host;
                revision++;
            }
            boolean occupied = false, attended = false;
            for (CardPlayer p : seats) {
                if (p == null) continue;
                occupied = true;
                if (!p.bot && nearby(p.uuid)) {
                    attended = true;
                    if (game != null && present(p.uuid)) attendance.present(p.uuid);
                }
            }
            long deadline = TableAttendance.idleDeadline(idleDeadline, now, occupied && !attended && !demo);
            if (deadline != idleDeadline) {
                idleDeadline = deadline;
                markDirty();
            }
            if (deadline != 0 && now >= deadline) {
                idleDeadline = 0;
                endRound();
                for (CardPlayer p : occupied()) release(p);
                setState(Chat.translatable("game.minopp.play.no_game"));
                changed();
            }
        }
        if (game == null) return;
        if (game.refreshDebugCatalog()) changed();
        if (now % 20 == 0) for (EntityPlayer player : world.playerEntities) HandItem.recover(this, player, false);
        handle(game.tickTurnTimers(), null);
        if (game == null || now % 10 != 0) return;
        if (!game.decisions.isEmpty()) {
            handle(game.tickDecisions(System.currentTimeMillis(), uuid -> AutoPlayer.isOnlinePlayer(world.getMinecraftServer(), uuid)), null);
            return;
        }
        if (game.isTurnTransitioning() || game.awaitingCutIn) return;
        CardPlayer current = game.currentPlayer();
        if (now % 20 != 0) return;
        if (present(current.uuid)) {
            attendance.present(current.uuid);
            return;
        }
        if (!attendance.ready(current.uuid, now)) return;
        if (attendance.startCovering(current.uuid))
            broadcast(Chat.translatable("game.minopp.play.stand_in", current.name));
        strategy.aiForgetChance = 0;
        handle(strategy.playAtGame(game, current, world.getMinecraftServer()), null);
    }

    private CardFace topFace;

    public CardFace topFace() {
        return topFace;
    }

    private void changed() {
        colorChoice(ColorChoice.NONE);
        revision++;
        markDirty();
        CardFace next = game == null || game.topCard == null ? null : game.topFace();
        TableCards nextCards = TableCards.capture(game, config.getBool(GameRules.FLIP_BACKS), tableCards, lastPlayedBy);
        if (!Objects.equals(topFace, next) || !tableCards.equals(nextCards) || game == null || sentStateRevision != stateRevision) {
            sentStateRevision = stateRevision;
            tableCards = nextCards;
            topFace = next;
            var state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 2);
        }
        syncViews();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (lastPlayedBy != null) NbtUtil.putUUID(tag, "lastPlayedBy", lastPlayedBy);
        tag.setTag("bots", botLifecycle.write());
        NBTTagList list = new NBTTagList();
        for (CardPlayer p : occupied()) list.appendTag(p.toTag());
        tag.setTag("seats", list);
        tag.setTag("rules", config.toTag());
        if (owner != null) tag.setUniqueId("owner", owner);
        if (game != null) tag.setTag("game", game.toTag());
        tag.setLong("idleDeadline", idleDeadline);
        tag.setBoolean("demo", demo);
        tag.setLong("stateRevision", stateRevision);
        tag.setTag("tokens", tokens.copy());
        NBTTagCompound savedScores = new NBTTagCompound();
        scores.forEach((id, value) -> savedScores.setInteger(id.toString(), value));
        tag.setTag("scores", savedScores);
        tag.setTag("scoreNames", scoreNames.copy());
        tag.setTag("summary", RoundSummaryData.write(summary));
        tag.setString("idleState", Chat.toJson(idleState));
        if (!award.isEmpty()) tag.setTag("award", award.writeToNBT(new NBTTagCompound()));
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        lastPlayedBy = NbtUtil.hasUUID(tag, "lastPlayedBy") ? NbtUtil.getUUID(tag, "lastPlayedBy") : null;
        botLifecycle.read(tag.getTagList("bots", 10));
        config.fromTag(tag.getCompoundTag("rules"));
        Arrays.fill(seats, null);
        NBTTagList list = tag.getTagList("seats", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            CardPlayer p = new CardPlayer(list.getCompoundTagAt(i));
            if (p.seat >= 0 && p.seat < seats.length) seats[p.seat] = p;
        }
        game = tag.hasKey("game") ? new CardGame(tag.getCompoundTag("game")) : null;
        if (game != null) game.tableEntity = this;
        topFace = game == null || game.topCard == null ? null : game.topFace();
        tableCards = TableCards.capture(game, config.getBool(GameRules.FLIP_BACKS), TableCards.EMPTY, lastPlayedBy);
        owner = tag.hasUniqueId("owner") ? tag.getUniqueId("owner") : null;
        idleDeadline = tag.getLong("idleDeadline");
        demo = tag.getBoolean("demo");
        stateRevision = tag.getLong("stateRevision");
        tokens = tag.getCompoundTag("tokens").copy();
        scores.clear();
        NBTTagCompound savedScores = tag.getCompoundTag("scores");
        for (String id : savedScores.getKeySet()) scores.put(UUID.fromString(id), savedScores.getInteger(id));
        scoreNames = tag.getCompoundTag("scoreNames").copy();
        summary = RoundSummaryData.read(tag.getCompoundTag("summary"));
        idleState = tag.hasKey("idleState") ? Chat.fromJson(tag.getString("idleState")) : Chat.translatable("game.minopp.play.no_game");
        award = new ItemStack(tag.getCompoundTag("award"));
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("x", pos.getX());
        tag.setInteger("y", pos.getY());
        tag.setInteger("z", pos.getZ());
        tag.setString("id", "minopp:mino_table");
        if (topFace != null) tag.setTag("face", topFace.toTag());
        tag.setTag("summary", RoundSummaryData.write(summary));
        NBTTagCompound idle = new NBTTagCompound();
        idle.setString("state", Chat.toJson(idleState));
        idle.setLong("stateRevision", stateRevision);
        idle.setLong("gameId", game == null ? 0 : game.id);
        idle.setBoolean("activeGame", game != null);
        idle.setBoolean("demo", demo);
        idle.setInteger("occupied", occupied().size());
        idle.setInteger("seatCount", config.getInt(GameRules.MAX_PLAYERS));
        idle.setInteger("deck", game == null ? config.effectiveDeckSize() : 0);
        idle.setTag("cards", TableCardsData.write(tableCards));
        idle.setTag("colorChoice", ColorChoiceData.write(colorChoice, colorChoiceRevision));
        tag.setTag("idle", idle);
        return tag;
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        topFace = tag.hasKey("face") ? CardFace.fromTag(tag.getCompoundTag("face")) : null;
        summary = RoundSummaryData.read(tag.getCompoundTag("summary"));
        idleView = tag.getCompoundTag("idle").copy();
        demo = idleView.getBoolean("demo");
        observeMessages(idleView.getBoolean("activeGame"), idleView.getLong("gameId"), idleView.getLong("stateRevision"), idleView.getString("state"));
        idleState = Chat.fromJson(idleView.getString("state"));
        readColorChoice(idleView.getCompoundTag("colorChoice"));
        tableCards = TableCardsData.read(idleView.getCompoundTag("cards"));
        handMotion.update(tableCards, System.currentTimeMillis());
        if (!idleView.getBoolean("activeGame")) {
            game = null;
            lastPlayedBy = null;
            clientView = new NBTTagCompound();
        }
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager network, SPacketUpdateTileEntity packet) {
        handleUpdateTag(packet.getNbtCompound());
    }
}
