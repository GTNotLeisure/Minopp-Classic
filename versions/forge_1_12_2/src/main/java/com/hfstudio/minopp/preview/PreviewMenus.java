package com.hfstudio.minopp.preview;

import java.util.ArrayList;
import java.util.List;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.gui.MenuOpenRequest;
import com.hfstudio.minopp.gui.MenuOpenRequest.View;
import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.gui.TableOpen;
import com.hfstudio.minopp.gui.WorldHandClient;
import net.minecraft.client.Minecraft;

public class PreviewMenus {
    private PreviewMenus() {
    }

    public static void tick() {
        boolean handPreview = System.getProperty("minopp.previewHandScreen") != null;
        boolean teamsPreview = System.getProperty("minopp.previewTeams") != null;
        boolean colorPreview = System.getProperty("minopp.previewColorPicker") != null;
        if (!handPreview && !teamsPreview && !colorPreview) return;
        var minecraft = Minecraft.getMinecraft();
        var context = handPreview || colorPreview ? WorldHandClient.context() : null;
        if (handPreview && context != null) {
            Mino.NETWORK.sendToServer(new TableOpen(new MenuOpenRequest(context.table(), context.game().id, context.revision(), View.HAND, -1, false)));
            return;
        }
        if (teamsPreview) {
            for (var entry : minecraft.world.loadedTileEntityList) {
                if (!(entry instanceof BlockEntityMinoTable table) || !table.inReach(minecraft.player) || table.idleView().getInteger("occupied") < 3)
                    continue;
                Mino.NETWORK.sendToServer(new TableOpen(new MenuOpenRequest(table.getPos().toLong(), 0, 0, View.LOBBY, -1, false)));
                return;
            }
        }
        if (colorPreview && context != null && !context.me().hand.isEmpty()) {
            List<Card> hand = new ArrayList<>(context.me().hand);
            hand.sort((a, b) -> a.compareTo(b, context.game().darkSide));
            String wanted = System.getProperty("minopp.previewChoiceCard");
            Card pick = hand.get(0);
            for (Card card : hand) if (context.game().face(card).type().id.equals(wanted)) pick = card;
            boolean color = wanted == null || context.game().face(pick).type().choiceFor(false).needsColor();
            Mino.NETWORK.sendToServer(new TableOpen(new MenuOpenRequest(context.table(), context.game().id, context.revision(), View.CHOICE, pick.uid, color)));
        }
    }
}
