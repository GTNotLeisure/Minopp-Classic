package com.hfstudio.minopp.preview;

import java.util.ArrayList;
import java.util.List;

import com.hfstudio.minopp.block.TableDirectory;
import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.gui.MenuOpenRequest;
import com.hfstudio.minopp.gui.MenuOpenRequest.View;
import com.hfstudio.minopp.gui.SettingsNetwork;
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
        var minecraft = Minecraft.getInstance();
        var context = handPreview || colorPreview ? WorldHandClient.context() : null;
        if (handPreview && context != null) {
            SettingsNetwork.send(new TableOpen(new MenuOpenRequest(context.table(), context.game().id, context.revision(), View.HAND, -1, false)));
            return;
        }
        if (teamsPreview) {
            for (var table : TableDirectory.loaded(minecraft.level)) {
                if (!table.inReach(minecraft.player) || table.idleView().getInt("occupied") < 3) continue;
                SettingsNetwork.send(new TableOpen(new MenuOpenRequest(table.getBlockPos().asLong(), 0, 0, View.LOBBY, -1, false)));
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
            SettingsNetwork.send(new TableOpen(new MenuOpenRequest(context.table(), context.game().id, context.revision(), View.CHOICE, pick.uid, color)));
        }
    }
}
