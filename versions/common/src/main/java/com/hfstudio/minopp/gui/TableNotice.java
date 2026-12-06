package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.game.ActionMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;

public record TableNotice(GlobalPos table, ActionMessage.Type type, String text) {
    public static TableNotice read(FriendlyByteBuf input) {
        return new TableNotice(input.readGlobalPos(), input.readEnum(ActionMessage.Type.class), input.readUtf());
    }

    public void write(FriendlyByteBuf output) {
        output.writeGlobalPos(table);
        output.writeEnum(type);
        output.writeUtf(text);
    }

    public static class Client {
        private Client() {
        }

        public static void apply(TableNotice message) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || !mc.level.dimension().equals(message.table.dimension()) || !mc.level.hasChunkAt(message.table.pos()))
                return;
            if (mc.level.getBlockEntity(message.table.pos()) instanceof TableEntity table)
                table.notices().receive(message.type.name(), message.text);
        }
    }
}
