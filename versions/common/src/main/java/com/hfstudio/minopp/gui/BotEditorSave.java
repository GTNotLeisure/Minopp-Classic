package com.hfstudio.minopp.gui;

import java.util.UUID;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.entity.TableBotBase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public record BotEditorSave(UUID bot, CompoundTag config, boolean remove) {
    public static BotEditorSave read(FriendlyByteBuf input) {
        UUID bot = input.readUUID();
        boolean remove = input.readBoolean();
        return new BotEditorSave(bot, remove ? null : input.readNbt(), remove);
    }

    public void write(FriendlyByteBuf output) {
        output.writeUUID(bot);
        output.writeBoolean(remove);
        if (!remove) output.writeNbt(config);
    }

    public void apply(ServerPlayer player) {
        if (!remove && config == null) return;
        var target = ((ServerLevel) player.level()).getEntity(bot);
        if (target instanceof TableBotBase entity)
            entity.configure(player, remove ? null : new GameData(config), remove);
    }
}
