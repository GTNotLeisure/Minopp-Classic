package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.data.GameData;
import net.minecraft.client.Minecraft;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public record TableSnapshot(GlobalPos table, CompoundTag data) {
    public static TableSnapshot read(FriendlyByteBuf input) {
        return new TableSnapshot(input.readGlobalPos(), input.readNbt());
    }

    public void write(FriendlyByteBuf output) {
        output.writeGlobalPos(table);
        output.writeNbt(data);
    }

    public static class Client {
        private Client() {
        }

        public static void apply(TableSnapshot message) {
            Minecraft mc = Minecraft.getInstance();
            if (message.data == null || mc.level == null || !mc.level.dimension().equals(message.table.dimension())
                    || !mc.level.hasChunkAt(message.table.pos())) return;
            if (mc.level.getBlockEntity(message.table.pos()) instanceof TableEntity table)
                table.updateClientView(new GameData(message.data));
        }
    }
}
