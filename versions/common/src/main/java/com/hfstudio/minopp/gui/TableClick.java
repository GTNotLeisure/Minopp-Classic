package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.data.StackData;
import com.hfstudio.minopp.data.TagValues;

import net.minecraft.nbt.LongTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public record TableClick(int container, int slot, long view, boolean control) {

    public static TableClick read(FriendlyByteBuf input) {
        return new TableClick(input.readVarInt(), input.readUnsignedByte(), input.readLong(), input.readBoolean());
    }

    public void write(FriendlyByteBuf output) {
        output.writeVarInt(container);
        output.writeByte(slot);
        output.writeLong(view);
        output.writeBoolean(control);
    }

    public static void send(int container, int slot, ItemStack stack, boolean control) {
        if (StackData.get(stack, "view") instanceof LongTag view)
            SettingsNetwork.send(new TableClick(container, slot, TagValues.number(view).longValue(), control));
    }

    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof TableMenu menu && menu.containerId == container)
            menu.press(slot, view, control, player);
    }
}
