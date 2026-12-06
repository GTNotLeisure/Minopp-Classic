package com.hfstudio.minopp.render;

import net.minecraft.nbt.NBTTagCompound;
import com.hfstudio.minopp.render.TableRolls.Die;
import com.hfstudio.minopp.render.TableRolls.Toss;
import com.hfstudio.minopp.render.TableRolls.Lucky;

public class TableRollsData {
    private TableRollsData() {
    }

    public static NBTTagCompound write(TableRolls rolls) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("diceSeq", rolls.die().sequence());
        tag.setInteger("diceSeat", rolls.die().seat());
        tag.setInteger("diceSides", rolls.die().sides());
        tag.setInteger("diceResult", rolls.die().result());
        tag.setInteger("tossSeq", rolls.toss().sequence());
        tag.setInteger("tossHeads", rolls.toss().heads());
        tag.setInteger("tossTails", rolls.toss().tails());
        tag.setBoolean("tossHeadsUp", rolls.toss().headsUp());
        tag.setInteger("luckySeq", rolls.lucky().sequence());
        tag.setInteger("luckySeat", rolls.lucky().seat());
        tag.setInteger("luckyResult", rolls.lucky().result());
        return tag;
    }

    public static TableRolls read(NBTTagCompound tag) {
        if (!tag.hasKey("diceSeq")) return TableRolls.EMPTY;
        return new TableRolls(new Die(tag.getInteger("diceSeq"), tag.getInteger("diceSeat"), tag.getInteger("diceSides"), tag.getInteger("diceResult")),
                new Toss(tag.getInteger("tossSeq"), tag.getInteger("tossHeads"), tag.getInteger("tossTails"), tag.getBoolean("tossHeadsUp")),
                new Lucky(tag.getInteger("luckySeq"), tag.getInteger("luckySeat"), tag.getInteger("luckyResult")));
    }
}
