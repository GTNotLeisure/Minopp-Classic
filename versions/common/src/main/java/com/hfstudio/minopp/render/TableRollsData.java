package com.hfstudio.minopp.render;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.render.TableRolls.Die;
import com.hfstudio.minopp.render.TableRolls.Toss;
import com.hfstudio.minopp.render.TableRolls.Lucky;

public class TableRollsData {
    private TableRollsData() {
    }

    public static GameData write(TableRolls rolls) {
        GameData tag = new GameData();
        tag.putInt("diceSeq", rolls.die().sequence());
        tag.putInt("diceSeat", rolls.die().seat());
        tag.putInt("diceSides", rolls.die().sides());
        tag.putInt("diceResult", rolls.die().result());
        tag.putInt("tossSeq", rolls.toss().sequence());
        tag.putInt("tossHeads", rolls.toss().heads());
        tag.putInt("tossTails", rolls.toss().tails());
        tag.putBoolean("tossHeadsUp", rolls.toss().headsUp());
        tag.putInt("luckySeq", rolls.lucky().sequence());
        tag.putInt("luckySeat", rolls.lucky().seat());
        tag.putInt("luckyResult", rolls.lucky().result());
        return tag;
    }

    public static TableRolls read(GameData tag) {
        if (!tag.contains("diceSeq")) return TableRolls.EMPTY;
        return new TableRolls(new Die(tag.getInt("diceSeq"), tag.getInt("diceSeat"), tag.getInt("diceSides"), tag.getInt("diceResult")),
                new Toss(tag.getInt("tossSeq"), tag.getInt("tossHeads"), tag.getInt("tossTails"), tag.getBoolean("tossHeadsUp")),
                new Lucky(tag.getInt("luckySeq"), tag.getInt("luckySeat"), tag.getInt("luckyResult")));
    }
}
