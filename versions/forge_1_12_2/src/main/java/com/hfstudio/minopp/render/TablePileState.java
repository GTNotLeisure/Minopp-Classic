package com.hfstudio.minopp.render;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.gui.TablePileInput;
import com.hfstudio.minopp.item.HandItem;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

public class TablePileState {
    private TablePileState() {
    }

    public static boolean highlighted(BlockEntityMinoTable table, boolean worldInput) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || HandItem.displayTable(mc.player) != table) return false;
        CardGame game = table.game();
        CardPlayer me = game == null ? null : game.deAmputate(mc.player.getUniqueID());
        if (me == null || !game.currentPlayer().equals(me) || game.awaitingCutIn || game.isTurnTransitioning())
            return false;
        TablePileInput input = TablePileInput.activeAt(table.getPos().toLong());
        if (input != null && input.highlighted()) return true;
        return worldInput && pointed(table);
    }

    public static boolean pointed(BlockEntityMinoTable table) {
        Minecraft mc = Minecraft.getMinecraft();
        RayTraceResult hit = mc.objectMouseOver;
        if (mc.player == null || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK
                || TableBlock.get(table.getWorld(), hit.getBlockPos()) != table) return false;
        AxisAlignedBB box = new AxisAlignedBB(.25, .94, .25, .75, .94 + 20f / 36 * .4f + .02, .75).offset(table.getPos());
        Vec3d from = mc.player.getPositionEyes(1), to = from.add(mc.player.getLook(1).scale(20));
        return box.contains(from) || box.calculateIntercept(from, to) != null;
    }
}
