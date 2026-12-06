package com.hfstudio.minopp.platform;

import java.util.ArrayList;
import java.util.List;

import com.hfstudio.minopp.game.RoundSummary;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

public class RoundSummaryData {
    private RoundSummaryData() {
    }

    public static NBTTagCompound write(RoundSummary summary) {
        NBTTagCompound data = new NBTTagCompound();
        NBTTagList entries = new NBTTagList();
        for (RoundSummary.Entry entry : summary.entries()) {
            NBTTagCompound row = new NBTTagCompound();
            row.setString("name", entry.name());
            row.setInteger("cards", entry.cards());
            row.setInteger("points", entry.points());
            row.setInteger("gained", entry.gained());
            row.setInteger("total", entry.total());
            row.setBoolean("winner", entry.winner());
            entries.appendTag(row);
        }
        data.setTag("entries", entries);
        data.setInteger("target", summary.target());
        data.setString("matchWinner", summary.matchWinner());
        return data;
    }

    public static RoundSummary read(NBTTagCompound data) {
        List<RoundSummary.Entry> entries = new ArrayList<>();
        NBTTagList rows = data.getTagList("entries", 10);
        for (int i = 0; i < rows.tagCount(); i++) {
            NBTTagCompound row = rows.getCompoundTagAt(i);
            entries.add(new RoundSummary.Entry(row.getString("name"), row.getInteger("cards"), row.getInteger("points"),
                    row.getInteger("gained"), row.getInteger("total"), row.getBoolean("winner")));
        }
        return new RoundSummary(entries, data.getInteger("target"), data.getString("matchWinner"));
    }
}
