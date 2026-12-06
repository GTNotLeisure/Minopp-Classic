package com.hfstudio.minopp.platform;

import net.minecraft.nbt.NBTTagCompound;

import com.hfstudio.minopp.game.TurnTransition;

public class TurnTransitionNbt {

    private TurnTransitionNbt() {
    }

    public static NBTTagCompound write(TurnTransition transition) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("fromSeat", transition.fromSeat());
        tag.setInteger("toSeat", transition.toSeat());
        tag.setBoolean("antiClockwise", transition.antiClockwise());
        tag.setInteger("remainingTicks", transition.remainingTicks());
        return tag;
    }

    public static TurnTransition read(NBTTagCompound tag) {
        return new TurnTransition(
                tag.getInteger("fromSeat"),
                tag.getInteger("toSeat"),
                tag.getBoolean("antiClockwise"),
                tag.getInteger("remainingTicks"));
    }
}
