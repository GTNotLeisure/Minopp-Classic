package com.hfstudio.minopp.platform;

import java.util.ArrayList;
import java.util.List;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.data.GameList;
import com.hfstudio.minopp.game.RoundSummary;

public class RoundSummaryData {
    private RoundSummaryData() {
    }

    public static GameData write(RoundSummary summary) {
        GameData data = new GameData();
        GameList entries = new GameList();
        for (RoundSummary.Entry entry : summary.entries()) {
            GameData row = new GameData();
            row.putString("name", entry.name());
            row.putInt("cards", entry.cards());
            row.putInt("points", entry.points());
            row.putInt("gained", entry.gained());
            row.putInt("total", entry.total());
            row.putBoolean("winner", entry.winner());
            entries.add(row);
        }
        data.put("entries", entries);
        data.putInt("target", summary.target());
        data.putString("matchWinner", summary.matchWinner());
        return data;
    }

    public static RoundSummary read(GameData data) {
        List<RoundSummary.Entry> entries = new ArrayList<>();
        GameList rows = data.list("entries", 10);
        for (int i = 0; i < rows.size(); i++) {
            GameData row = rows.compound(i);
            entries.add(new RoundSummary.Entry(row.getString("name"), row.getInt("cards"), row.getInt("points"),
                    row.getInt("gained"), row.getInt("total"), row.getBoolean("winner")));
        }
        return new RoundSummary(entries, data.getInt("target"), data.getString("matchWinner"));
    }
}
