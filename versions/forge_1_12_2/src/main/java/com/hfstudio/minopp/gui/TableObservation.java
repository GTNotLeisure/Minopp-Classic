package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.item.HandItem;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.RayTraceResult;

public record TableObservation(BlockEntityMinoTable table, boolean holding, boolean showStatus, boolean pointed) {
    public static TableObservation capture() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) return new TableObservation(null, false, false, false);
        BlockEntityMinoTable held = HandItem.displayTable(mc.player);
        BlockEntityMinoTable looked = mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == RayTraceResult.Type.BLOCK
                ? TableBlock.get(mc.world, mc.objectMouseOver.getBlockPos()) : null;
        if (looked != null && !looked.inReach(mc.player)) looked = null;
        return new TableObservation(held == null ? looked : held, held != null,
                held == null || looked == null || held == looked, looked != null && (held == null || held == looked));
    }
}
