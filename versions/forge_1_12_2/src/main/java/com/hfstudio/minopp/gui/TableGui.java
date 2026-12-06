package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.entity.TableBot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class TableGui implements IGuiHandler {
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == 2) {
            if (!(world.getEntityByID(x) instanceof TableBot bot)) return null;
            if (player instanceof EntityPlayerMP server && bot.mayConfigure(server))
                Mino.NETWORK.sendTo(new BotEditorOpen(bot.getEntityId(), bot.settings()), server);
            return null;
        }
        var table = TableBlock.get(world, new BlockPos(x, y, z));
        if (table == null || !table.inReach(player)) return null;
        TableMenu menu = new TableMenu(player, table);
        return id == 1 ? menu.openLobby() : menu;
    }

    @SideOnly(Side.CLIENT)
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return id == 2 ? null : new TableScreen(player);
    }
}
