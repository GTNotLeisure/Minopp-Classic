package com.hfstudio.minopp.block;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.config.MinoConfig;
import com.hfstudio.minopp.entity.TableBot;
import com.hfstudio.minopp.effect.TableEffects;
import com.hfstudio.minopp.game.ActionMessage;
import com.hfstudio.minopp.game.ActionReport;
import com.hfstudio.minopp.game.AutoPlayer;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardFace;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.TableAttendance;
import com.hfstudio.minopp.game.TableConfig;
import com.hfstudio.minopp.game.Teams;
import com.hfstudio.minopp.item.HandItem;
import com.hfstudio.minopp.util.Chat;

public class BlockEntityMinoTable extends TileEntity implements ITickable {
    public final TableConfig config = new TableConfig();
    private final CardPlayer[] seats = new CardPlayer[GameRules.get(GameRules.MAX_PLAYERS).max()];
    private final AutoPlayer strategy = new AutoPlayer();
    private final TableAttendance attendance = new TableAttendance();
    private final TableEffects effects = new TableEffects();
    private NBTTagCompound scores = new NBTTagCompound();
    private NBTTagCompound tokens = new NBTTagCompound();
    private UUID owner;
    private UUID lastHost;
    private CardGame game;
    private long revision;
    private long nextBotTurn;
    private long idleDeadline;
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

    public void use(EntityPlayer player) {
        if (!inReach(player)) return;
        CardPlayer seat = seat(player.getUniqueID());
        if (game == null && player.isSneaking()) {
            if (seat != null) {
                seats[seat.seat] = null;
                changed();
            }
            return;
        }
        if (game == null && seat == null) {
            int index = freeSeat();
            if (index >= 0) {
                seat = new CardPlayer(player);
                seat.seat = index;
                seats[index] = seat;
                changed();
            } else if (!canManage(player)) {
                player.sendMessage(Chat.translatable("game.minopp.debug.no_seat"));
                return;
            }
        }
        if (game != null) HandItem.recover(this, player);
        open(player);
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
        int i = freeSeat();
        if (game != null || !mayManageBots(player) || i < 0) return;
        TableBot bot = new TableBot(world);
        double angle = 2 * Math.PI * i / config.getInt(GameRules.MAX_PLAYERS);
        bot.setPosition(pos.getX() + 1.5 + 2.15 * Math.sin(angle), pos.getY(), pos.getZ() + 1.5 - 2.15 * Math.cos(angle));
        bot.setNoGravity(true);
        bot.setEntityInvulnerable(true);
        bot.setCustomNameTag("MinoBot #" + (i + 1));
        bot.setAlwaysRenderNameTag(true);
        bot.getEntityData().setLong("table", pos.toLong());
        if (!world.spawnEntity(bot)) return;
        CardPlayer member = new CardPlayer(bot.getUniqueID(), bot.getName());
        member.bot = true;
        member.seat = i;
        seats[i] = member;
        changed();
    }

    private void release(CardPlayer seat) {
        seats[seat.seat] = null;
        if (seat.bot && world instanceof WorldServer server && server.getEntityFromUuid(seat.uuid) instanceof TableBot bot)
            bot.setDead();
    }

    public void clearBots(EntityPlayer player) {
        if (game != null || !mayManageBots(player)) return;
        for (CardPlayer p : occupied()) if (p.bot) release(p);
        changed();
    }

    public void updateSettings(EntityPlayer player, Runnable edit) {
        if (game != null || !canManage(player)) return;
        edit.run();
        for (CardPlayer p : occupied()) if (p.seat >= config.getInt(GameRules.MAX_PLAYERS)) release(p);
        Teams.normalize(occupied(), Teams.count(config));
        changed();
    }

    public void nextTeam(EntityPlayer player, CardPlayer p) {
        if (game == null && Teams.enabled(config) && (p.uuid.equals(player.getUniqueID()) || p.bot && canManage(player))) {
            p.team = (p.team + 1) % Teams.count(config);
            changed();
        }
    }

    public void start(EntityPlayer caller) {
        if (game != null || !canManage(caller)) return;
        List<CardPlayer> players = new ArrayList<>();
        for (CardPlayer p : occupied()) players.add(p.seatCopy());
        if (players.size() < 2) {
            caller.sendMessage(Chat.translatable("game.minopp.play.no_enough_player"));
            return;
        }
        if (Teams.enabled(config)) {
            Teams.normalize(players, Teams.count(config));
            ITextComponent error = Teams.problem(players, Teams.count(config));
            if (error != null) {
                caller.sendMessage(error);
                return;
            }
        }
        game = new CardGame(players);
        game.tableEntity = this;
        handle(game.initiate(new CardPlayer(caller), config.getInt(GameRules.INITIAL_HAND)), caller);
        if (game != null) for (EntityPlayer p : world.playerEntities) if (inReach(p)) HandItem.recover(this, p);
    }

    private void endRound() {
        game = null;
        tokens = new NBTTagCompound();
        attendance.endRound();
    }

    public void stop(EntityPlayer player) {
        if (game != null && canManage(player)) {
            endRound();
            changed();
        }
    }

    private void broadcast(ITextComponent message) {
        for (CardPlayer p : game.players) {
            EntityPlayerMP recipient = world.getMinecraftServer().getPlayerList().getPlayerByUUID(p.uuid);
            if (recipient != null) recipient.sendMessage(message);
        }
    }

    public void handle(ActionReport report, EntityPlayer actor) {
        if (report == null) return;
        for (ActionMessage msg : report.messages) {
            if (msg.type() == ActionMessage.Type.FAIL) {
                if (actor != null) actor.sendMessage(msg.message());
            } else broadcast(msg.message());
        }
        if (report.state != null) broadcast(report.state.message());
        if (report.winners != null && config.getInt(GameRules.SCORE_TARGET) > 0) {
            List<CardPlayer> others = new ArrayList<>(game.players);
            others.removeAll(report.winners);
            int points = game.handPoints(others);
            boolean won = false;
            for (CardPlayer winner : report.winners) {
                String key = winner.uuid.toString();
                int total = (int) Math.min(Integer.MAX_VALUE, (long) scores.getInteger(key) + points);
                scores.setInteger(key, total);
                broadcast(Chat.translatable("game.minopp.play.points", winner.name, points, total, config.getInt(GameRules.SCORE_TARGET)));
                if (total >= config.getInt(GameRules.SCORE_TARGET)) won = true;
            }
            if (won) scores = new NBTTagCompound();
        }
        effects.accept((WorldServer) world, pos, report.effects, award);
        if (report.shouldDestroyGame) endRound();
        if (!report.isFail || report.shouldDestroyGame || report.state != null || !report.effects.isEmpty()) changed();
    }

    private boolean present(UUID id) {
        EntityPlayer p = world.getPlayerEntityByUUID(id);
        return p != null && p.isEntityAlive() && inReach(p);
    }

    @Override
    public void update() {
        if (world.isRemote) return;
        long now = world.getTotalWorldTime();
        effects.tick((WorldServer) world, pos, now);
        if (now % 20 == 0) {
            UUID host = host();
            if (!Objects.equals(host, lastHost)) {
                lastHost = host;
                revision++;
            }
            boolean occupied = false, attended = false;
            for (CardPlayer p : seats) {
                if (p == null) continue;
                occupied = true;
                if (!p.bot && present(p.uuid)) {
                    attended = true;
                    attendance.present(p.uuid);
                }
            }
            long deadline = TableAttendance.idleDeadline(idleDeadline, now, occupied && !attended);
            if (deadline != idleDeadline) {
                idleDeadline = deadline;
                markDirty();
            }
            if (deadline != 0 && now >= deadline) {
                for (CardPlayer p : occupied()) release(p);
                idleDeadline = 0;
                endRound();
                changed();
            }
        }
        if (game == null) return;
        handle(game.tickDecisions(System.currentTimeMillis(), this::present), null);
        if (game != null) handle(game.tickTurnTimers(), null);
        if (game == null || game.isTurnTransitioning() || game.awaitingCutIn || !game.decisions.isEmpty()) return;
        CardPlayer current = game.currentPlayer();
        if (current.bot) {
            if (now < nextBotTurn) return;
            nextBotTurn = now + 10 + world.rand.nextInt(30);
        } else {
            if (now % 20 != 0 || present(current.uuid) || !attendance.ready(current.uuid, now)) return;
            if (attendance.startCovering(current.uuid))
                broadcast(Chat.translatable("game.minopp.play.stand_in", current.name));
        }
        handle(strategy.playAtGame(game, current, world.getMinecraftServer()), null);
    }

    private CardFace topFace;

    public CardFace topFace() {
        return topFace;
    }

    private void changed() {
        revision++;
        markDirty();
        CardFace next = game == null || game.topCard == null ? null : game.topFace();
        if (!Objects.equals(topFace, next)) {
            topFace = next;
            var state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 2);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList list = new NBTTagList();
        for (CardPlayer p : occupied()) list.appendTag(p.toTag());
        tag.setTag("seats", list);
        tag.setTag("rules", config.toTag());
        if (owner != null) tag.setUniqueId("owner", owner);
        if (game != null) tag.setTag("game", game.toTag());
        tag.setLong("idleDeadline", idleDeadline);
        tag.setTag("tokens", tokens.copy());
        tag.setTag("scores", scores.copy());
        if (!award.isEmpty()) tag.setTag("award", award.writeToNBT(new NBTTagCompound()));
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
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
        owner = tag.hasUniqueId("owner") ? tag.getUniqueId("owner") : null;
        idleDeadline = tag.getLong("idleDeadline");
        tokens = tag.getCompoundTag("tokens").copy();
        scores = tag.getCompoundTag("scores").copy();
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
        return tag;
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        topFace = tag.hasKey("face") ? CardFace.fromTag(tag.getCompoundTag("face")) : null;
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
