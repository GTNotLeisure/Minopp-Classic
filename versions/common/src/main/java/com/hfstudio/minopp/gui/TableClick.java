package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.data.StackData;
import com.hfstudio.minopp.data.TagValues;

import net.minecraft.nbt.LongTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public record TableClick(int container, int slot, long view, boolean control, int button) {

    public TableClick(int container, int slot, long view, boolean control) {
        this(container, slot, view, control, 0);
    }

    public static TableClick read(FriendlyByteBuf input) {
        return new TableClick(input.readVarInt(), input.readUnsignedByte(), input.readLong(), input.readBoolean(), input.readUnsignedByte());
    }

    public void write(FriendlyByteBuf output) {
        output.writeVarInt(container);
        output.writeByte(slot);
        output.writeLong(view);
        output.writeBoolean(control);
        output.writeByte(button);
    }

    public static void send(int container, int slot, ItemStack stack, boolean control) {
        send(container, slot, stack, control, 0);
    }

    public static void send(int container, int slot, ItemStack stack, boolean control, int button) {
        if (StackData.get(stack, "view") instanceof LongTag view)
            SettingsNetwork.send(new TableClick(container, slot, TagValues.number(view).longValue(), control, button));
    }

    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof TableMenu menu && menu.containerId == container)
            menu.press(slot, view, control, player, button);
    }
}
