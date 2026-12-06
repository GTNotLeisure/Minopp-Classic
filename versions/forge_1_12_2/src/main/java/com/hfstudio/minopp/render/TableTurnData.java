package com.hfstudio.minopp.render;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import com.hfstudio.minopp.game.TurnTransition;

public class TableTurnData {
    private TableTurnData() {
    }

    public static NBTTagCompound write(TableTurn turn) {
        NBTTagCompound tag = new NBTTagCompound();
        if (turn.player() == null) return tag;
        tag.setString("player", turn.player().toString());
        tag.setString("name", turn.name());
        tag.setInteger("serial", turn.serial());
        tag.setInteger("seat", turn.seat());
        tag.setInteger("color", turn.color());
        tag.setBoolean("ready", turn.ready());
        tag.setBoolean("transitioning", turn.transitioning());
        tag.setBoolean("paused", turn.paused());
        if (turn.transition() != null) {
            TurnTransition motion = turn.transition();
            NBTTagCompound transition = new NBTTagCompound();
            transition.setInteger("from", motion.fromSeat());
            transition.setInteger("to", motion.toSeat());
            transition.setBoolean("reverse", motion.antiClockwise());
            transition.setInteger("remaining", motion.remainingTicks());
            tag.setTag("motion", transition);
        }
        return tag;
    }

    public static TableTurn read(NBTTagCompound tag) {
        if (!tag.hasKey("player")) return TableTurn.EMPTY;
        NBTTagCompound motion = tag.getCompoundTag("motion");
        return new TableTurn(tag.getInteger("serial"), UUID.fromString(tag.getString("player")), tag.getString("name"),
                tag.getInteger("seat"), tag.getInteger("color"), tag.getBoolean("ready"), tag.getBoolean("transitioning"), tag.getBoolean("paused"),
                tag.hasKey("motion") ? new TurnTransition(motion.getInteger("from"), motion.getInteger("to"),
                        motion.getBoolean("reverse"), motion.getInteger("remaining")) : null);
    }
}
