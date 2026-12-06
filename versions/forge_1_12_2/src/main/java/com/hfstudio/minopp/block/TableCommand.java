package com.hfstudio.minopp.block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.item.HandItem;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

public class TableCommand extends CommandBase {
    @Override
    public String getName() {
        return "minopp";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/minopp <shout|force_discard|force_draw [count]|set_table_award|set_table_demo <true|false>|debug [start|hold|stop|turn|next|...]>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    public static boolean canDebug(EntityPlayer player) {
        MinecraftServer server = player.getServer();
        return player.canUseCommand(2, "minopp") || server != null && server.isSinglePlayer()
                && player.getName().equals(server.getServerOwner());
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true;
    }

    private static void requireOperator(EntityPlayer player) throws CommandException {
        if (!player.canUseCommand(2, "minopp")) throw new CommandException("commands.generic.permission");
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) throw new WrongUsageException(getUsage(sender));
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        switch (args[0]) {
            case "shout" -> {
                if (!HandItem.shout(player)) throw new CommandException("game.minopp.play.no_game");
            }
            case "force_discard", "force_draw" -> {
                requireOperator(player);
                boolean draw = args[0].equals("force_draw");
                int count = draw && args.length > 1 ? parseInt(args[1], 1, 100) : 1;
                BlockEntityMinoTable table = HandItem.boundTable(player);
                if (table == null) throw new CommandException("game.minopp.play.no_game");
                table.force(player, draw, count);
            }
            case "set_table_award" -> {
                requireOperator(player);
                if (player.getHeldItemMainhand().isEmpty()) throw new CommandException("Requirement: Hold an item");
                under(player).setAward(player.getHeldItemMainhand());
                notifyCommandListener(sender, this, "Table award set");
            }
            case "set_table_demo" -> {
                requireOperator(player);
                if (args.length < 2) throw new WrongUsageException(getUsage(sender));
                under(player).setDemo(parseBoolean(args[1]));
                notifyCommandListener(sender, this, "Table demo set");
            }
            case "debug" -> {
                if (!canDebug(player)) throw new CommandException("commands.generic.permission");
                BlockEntityMinoTable table = nearest(player);
                if (table == null) throw new CommandException("game.minopp.debug.no_table");
                String action = args.length > 1 ? args[1] : "start";
                if (!action.equals("start") && (table.game() == null || !table.game().debug))
                    throw new CommandException("game.minopp.debug.not_debug");
                table.debugCommand(player, action);
            }
            default -> throw new WrongUsageException(getUsage(sender));
        }
    }

    private static BlockEntityMinoTable under(EntityPlayer player) throws CommandException {
        BlockPos pos = new BlockPos(player.posX, player.getEntityBoundingBox().minY - .2, player.posZ);
        BlockEntityMinoTable table = TableBlock.get(player.world, pos);
        if (table == null) throw new CommandException("Requirement: Stand on a table");
        return table;
    }

    private static BlockEntityMinoTable nearest(EntityPlayer player) {
        BlockEntityMinoTable best = null;
        double closest = 12 * 12;
        for (var entity : player.world.loadedTileEntityList) {
            if (!(entity instanceof BlockEntityMinoTable table)) continue;
            if (table.occupied().stream().anyMatch(member -> member.uuid.equals(player.getUniqueID()))) return table;
            double distance = player.getDistanceSq(table.getPos().getX() + 1.5, table.getPos().getY(), table.getPos().getZ() + 1.5);
            if (distance < closest) {
                best = table;
                closest = distance;
            }
        }
        return best;
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos targetPos) {
        if (args.length == 1) return getListOfStringsMatchingLastWord(args,
                "shout", "force_discard", "force_draw", "set_table_award", "set_table_demo", "debug");
        if (args.length == 2 && args[0].equals("set_table_demo"))
            return getListOfStringsMatchingLastWord(args, "true", "false");
        if (args.length == 2 && args[0].equals("debug")) {
            List<String> modes = new ArrayList<>(CardGame.DEBUG_ACTIONS);
            modes.add(0, "start");
            for (String rule : CardGame.DEBUG_RULES) modes.add("rule:" + rule);
            return getListOfStringsMatchingLastWord(args, modes);
        }
        return Collections.emptyList();
    }
}
