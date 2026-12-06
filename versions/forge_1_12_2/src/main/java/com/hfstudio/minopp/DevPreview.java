package com.hfstudio.minopp;

import java.util.List;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.entity.BotPose;
import com.hfstudio.minopp.game.ActionReport;
import com.hfstudio.minopp.game.AutoPlayer;
import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPack;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.PlayContext;
import com.hfstudio.minopp.game.TableConfig;
import com.hfstudio.minopp.preview.PreviewOptions;
import com.hfstudio.minopp.preview.PreviewSession;
import com.hfstudio.minopp.render.EffectPoint;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

public class DevPreview implements PreviewSession.Host {
    private static DevPreview instance;
    private final MinecraftServer server;
    private final PreviewOptions options;
    private final PreviewSession session;
    private final AutoPlayer ai = new AutoPlayer();
    private EntityPlayerMP player;
    private BlockPos core;
    private int scriptStep;

    private DevPreview(MinecraftServer server) {
        this.server = server;
        options = PreviewOptions.read();
        session = new PreviewSession(options);
    }

    public static void tick(MinecraftServer server) {
        if (!PreviewOptions.enabled() || server.getPlayerList().getPlayers().isEmpty()) return;
        if (instance == null || instance.server != server) instance = new DevPreview(server);
        instance.player = server.getPlayerList().getPlayers().get(0);
        instance.session.tick(instance);
    }

    public static void stop() {
        instance = null;
    }

    private WorldServer level() {
        return (WorldServer) player.world;
    }

    private BlockEntityMinoTable table() {
        return core != null && level().getTileEntity(core) instanceof BlockEntityMinoTable table ? table : null;
    }

    @Override
    public boolean tableReady() {
        return table() != null;
    }

    @Override
    public void setup() {
        WorldServer level = level();
        level.setWorldTime(6000);
        core = new BlockPos(player.posX - 1, player.getEntityBoundingBox().minY + options.sky(), player.posZ - 6);
        for (int dx = -14; dx <= 16; dx++)
            for (int dz = -14; dz <= 16; dz++)
                for (int dy = 0; dy < 4; dy++) level.setBlockToAir(core.add(dx, dy, dz));
        var state = Mino.TABLE.getDefaultState();
        level.setBlockState(core, state, 3);
        Mino.TABLE.onBlockPlacedBy(level, core, state, player, new ItemStack(Mino.TABLE));
        BlockEntityMinoTable table = table();
        table.config.set(GameRules.MAX_PLAYERS, options.players());
        table.configure(table.config.toTag());
        EffectPoint spot = EffectPoint.seat(options.players() / 2, options.players());
        teleport(core.getX() + spot.x(), core.getY(), core.getZ() + spot.z() + .9, 180, options.pitch());
    }

    private void teleport(double x, double y, double z, float yaw, float pitch) {
        player.connection.setPlayerLocation(x, y, z, yaw, pitch);
    }

    @Override
    public void seat() {
        BlockEntityMinoTable table = table();
        int seat = table.joinPlayer(player);
        PreviewOptions.Camera camera = options.camera();
        if (camera != null) {
            player.capabilities.isFlying = true;
            player.sendPlayerAbilities();
            teleport(core.getX() + 1.5 + camera.x(), core.getY() + camera.y(), core.getZ() + 1.5 + camera.z(),
                    (float) Math.toDegrees(Math.atan2(camera.x(), -camera.z())),
                    (float) Math.toDegrees(Math.atan2(camera.y() + .62, Math.hypot(camera.x(), camera.z()))));
        } else if (seat >= 0) {
            BotPose.Position spot = BotPose.seat(seat, options.players());
            double dx = spot.x() - 1.5, dz = spot.z() - 1.5;
            double length = Math.max(1e-3, Math.hypot(dx, dz));
            teleport(core.getX() + spot.x() + dx / length * .5, core.getY(), core.getZ() + spot.z() + dz / length * .5,
                    (float) Math.toDegrees(Math.atan2(dx, -dz)), player.rotationPitch);
        }
        table.addBots(player, options.players());
        player.inventory.setInventorySlotContents(8, new ItemStack(Mino.TABLE));
    }

    @Override
    public void configureTeams() {
        BlockEntityMinoTable table = table();
        table.config.set(GameRules.TEAM_MODE, 1);
        table.config.set(GameRules.TEAM_COUNT, options.teams());
        table.configure(table.config.toTag());
    }

    @Override
    public int players() {
        return table().occupied().size();
    }

    @Override
    public void start(String mode) {
        BlockEntityMinoTable table = table();
        configureMode(table.config, mode);
        if (options.debug()) table.config.set(GameRules.FLIP_MODE, 1);
        table.configure(table.config.toTag());
        table.start(player, options.debug() ? player.getUniqueID() : null);
        player.inventory.currentItem = 0;
    }

    private void configureMode(TableConfig config, String mode) {
        config.resetToPreset(mode);
        config.set(GameRules.MAX_PLAYERS, options.players());
        config.set(GameRules.SEVEN_ZERO, 1);
        config.set(GameRules.JUMP_IN, 1);
        if (mode.equals(CardPack.CLASSIC)) {
            config.setCount("no_mercy:discard_all", 2);
            config.setCount("weekend:wild_time_balloon", 2);
            config.setCount("jungle:wild_rebound", 2);
        }
        options.rules().forEach(config::set);
        options.deck().forEach(config::setCount);
    }

    @Override
    public boolean hasGame() {
        return table().game() != null;
    }

    @Override
    public void play(int ticks) {
        BlockEntityMinoTable table = table();
        CardGame game = table.game();
        if (ticks % 30 != 0 || game.awaitingCutIn || game.isTurnTransitioning() || !game.decisions.isEmpty()) {
            if (!game.decisions.isEmpty() && ticks % 30 == 0) {
                ActionReport report = game.tickDecisions(Long.MAX_VALUE, id -> false);
                if (report != null) table.handle(report, null);
            }
            return;
        }
        CardPlayer me = game.deAmputate(player.getUniqueID());
        if (game.debug) {
            if (ticks % 60 == 0 && me != null) playScripted(table, game, me);
        } else if (me != null && game.currentPlayer().equals(me)) {
            table.handle(ai.playAtGame(game, me, server), player);
        }
    }

    private void playScripted(BlockEntityMinoTable table, CardGame game, CardPlayer me) {
        String id = options.script().get(scriptStep++ % options.script().size());
        if (id.equals("draw")) {
            table.handle(game.debugAction("draw"), player);
            return;
        }
        if (id.equals("shout")) {
            for (CardPlayer member : game.players) member.hasShoutedMino = false;
            game.players.get(scriptStep % game.players.size()).hasShoutedMino = true;
            table.handle(ActionReport.builder(game, me), player);
            return;
        }
        List<CardColor> colors = game.colors();
        Card pick = null;
        for (Card card : me.hand) {
            CardFace face = game.face(card);
            if (face.type().id.equals(id) && (face.isWild() || face.color == colors.get(scriptStep % colors.size()))) {
                pick = card;
                break;
            }
        }
        if (pick == null) for (Card card : me.hand)
            if (game.face(card).type().id.equals(id)) {
                pick = card;
                break;
            }
        if (me.hand.isEmpty()) {
            table.handle(game.debugAction("refill"), player);
            return;
        }
        if (pick == null) pick = me.hand.get(scriptStep % me.hand.size());
        PlayContext.PlayChoices choices = new PlayContext.PlayChoices();
        choices.color = colors.get((scriptStep / 2) % 4);
        table.handle(game.playCard(me, pick.uid, choices), player);
    }
}
