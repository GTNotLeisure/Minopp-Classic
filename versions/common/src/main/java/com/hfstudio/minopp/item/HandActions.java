package com.hfstudio.minopp.item;

import java.util.Locale;

import com.hfstudio.minopp.block.TableEntity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public class HandActions {

    private HandActions() {
    }

    public static void chat(ServerPlayer player, String text) {
        String call = text.toLowerCase(Locale.ROOT).replace(" ", "").replace("!", "").replace("\uFF01", "");
        if (!call.equals("mino") && !call.equals("uno") && !call.equals("minopp")) return;
        shout(player);
    }

    public static boolean shout(ServerPlayer player) {
        TableEntity table = HandBinding.boundTable(player);
        if (table == null) return false;
        table.handle(table.game().shoutMino(table.game().deAmputate(player.getUUID())), player);
        return true;
    }

    public static boolean attack(ServerPlayer player, Entity target) {
        TableEntity table = HandBinding.heldTable(player);
        if (table == null || table.game().deAmputate(target.getUUID()) == null) return false;
        table.handle(table.game().doubtMino(table.game().deAmputate(player.getUUID()), target.getUUID()), player);
        return true;
    }
}
