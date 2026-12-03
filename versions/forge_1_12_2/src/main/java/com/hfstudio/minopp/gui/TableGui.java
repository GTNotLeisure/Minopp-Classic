package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableBlock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class TableGui implements IGuiHandler {
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        var table = TableBlock.get(world, new BlockPos(x, y, z));
        return table == null || !table.inReach(player) ? null : new TableMenu(player, table);
    }

    @SideOnly(Side.CLIENT)
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return new TableScreen(player);
    }
}
