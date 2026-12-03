package com.hfstudio.minopp.block;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

public class TableCommand extends CommandBase {
    public String getName() {
        return "minopp";
    }

    public String getUsage(ICommandSender sender) {
        return "/minopp set_table_award";
    }

    public int getRequiredPermissionLevel() {
        return 2;
    }

    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length != 1 || !args[0].equals("set_table_award")) throw new WrongUsageException(getUsage(sender));
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        Vec3d eye = player.getPositionEyes(1);
        RayTraceResult hit = player.world.rayTraceBlocks(eye, eye.add(player.getLookVec().scale(6)));
        BlockEntityMinoTable table = hit == null ? null : TableBlock.get(player.world, hit.getBlockPos());
        if (table == null) table = TableBlock.get(player.world, player.getPosition().down());
        if (table == null) throw new CommandException("game.minopp.debug.no_table");
        table.setAward(player.getHeldItemMainhand());
    }
}
