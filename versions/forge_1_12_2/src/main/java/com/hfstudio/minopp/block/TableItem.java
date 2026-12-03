package com.hfstudio.minopp.block;

import com.hfstudio.minopp.Mino;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class TableItem extends ItemBlock {
    public TableItem() {
        super(Mino.TABLE);
        setRegistryName(Mino.TABLE.getRegistryName());
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumFacing side,
                                float x, float y, float z, IBlockState state) {
        for (TableBlock.Part part : TableBlock.Part.values()) {
            BlockPos other = part.position(pos);
            if (!player.canPlayerEdit(other, side, stack) || !world.isBlockModifiable(player, other)) return false;
        }
        return super.placeBlockAt(stack, player, world, pos, side, x, y, z, state);
    }
}
