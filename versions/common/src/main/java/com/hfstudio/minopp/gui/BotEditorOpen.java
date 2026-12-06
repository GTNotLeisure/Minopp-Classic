package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.data.GameData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public record BotEditorOpen(int entity, CompoundTag config) {
    public static BotEditorOpen read(FriendlyByteBuf input) {
        return new BotEditorOpen(input.readVarInt(), input.readNbt());
    }

    public void write(FriendlyByteBuf output) {
        output.writeVarInt(entity);
        output.writeNbt(config);
    }

    public static class Client {
        private Client() {
        }

        public static void apply(BotEditorOpen message) {
            if (message.config != null) BotEditorScreen.open(message.entity, new GameData(message.config));
        }
    }
}
