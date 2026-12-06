package com.hfstudio.minopp.render;

import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.gui.TablePileInput;
import com.hfstudio.minopp.item.HandBinding;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class TablePileState {
    private TablePileState() {
    }

    public static boolean highlighted(TableEntity table, boolean worldInput) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || HandBinding.displayTable(mc.player) != table) return false;
        CardGame game = table.game();
        CardPlayer me = game == null ? null : game.deAmputate(mc.player.getUUID());
        if (me == null || !game.currentPlayer().equals(me) || game.awaitingCutIn || game.isTurnTransitioning())
            return false;
        TablePileInput input = TablePileInput.activeAt(table.getBlockPos().asLong());
        if (input != null && input.highlighted()) return true;
        return worldInput && pointed(table);
    }

    public static boolean pointed(TableEntity table) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.hitResult instanceof BlockHitResult hit)) return false;
        BlockState state = table.getLevel().getBlockState(hit.getBlockPos());
        if (!(state.getBlock() instanceof TableBlock) || !state.getValue(TableBlock.PART).origin(hit.getBlockPos()).equals(table.getBlockPos()))
            return false;
        AABB box = new AABB(.25, .94, .25, .75, .94 + 20f / 36 * .4f + .02, .75).move(table.getBlockPos());
        Vec3 from = mc.player.getEyePosition(), to = from.add(mc.player.getLookAngle().scale(20));
        return box.contains(from) || box.clip(from, to).isPresent();
    }
}
