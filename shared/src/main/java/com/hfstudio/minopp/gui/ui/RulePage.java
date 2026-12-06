package com.hfstudio.minopp.gui.ui;

import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.GameRules.Category;
import com.hfstudio.minopp.game.GameRules.Rule;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class RulePage {
    public static final List<Category> HOUSE_GROUPS = List.of(Category.HOUSE, Category.BASIC, Category.NO_MERCY, Category.MODES);
    public static final int TILE_WIDTH = 58;
    public static final int TILE_HEIGHT = 62;
    public static final int GAP = 8;

    public record Tile(Category group, Rule rule, int x, int y) {
    }

    private final List<Tile> tiles = new ArrayList<>();
    private int contentHeight;

    public void arrange(int width, boolean table, Predicate<Rule> matches) {
        tiles.clear();
        int columns = Math.max(1, (width + GAP) / (TILE_WIDTH + GAP));
        int left = (width - columns * TILE_WIDTH - (columns - 1) * GAP) / 2;
        int y = GAP;
        for (Category group : table ? List.of(Category.TABLE) : HOUSE_GROUPS) {
            int index = 0;
            for (Rule rule : GameRules.byCategory(group)) {
                if (!matches.test(rule)) continue;
                if (index == 0) {
                    tiles.add(new Tile(group, null, 0, y));
                    y += 18;
                }
                tiles.add(new Tile(group, rule, left + index % columns * (TILE_WIDTH + GAP),
                        y + index / columns * (TILE_HEIGHT + GAP)));
                index++;
            }
            if (index > 0) y += (index + columns - 1) / columns * (TILE_HEIGHT + GAP) + 2;
        }
        contentHeight = y;
    }

    public List<Tile> tiles() {
        return tiles;
    }

    public int contentHeight() {
        return contentHeight;
    }

    public Tile hit(int x, int y) {
        for (Tile tile : tiles) {
            if (tile.rule() != null && x >= tile.x() && x < tile.x() + TILE_WIDTH
                    && y >= tile.y() && y < tile.y() + TILE_HEIGHT) return tile;
        }
        return null;
    }

    public static boolean opensEditor(Rule rule, boolean right, boolean shift) {
        return !rule.bool() && right && shift && !GameRules.isChoice(rule.id());
    }

    public static int clickedValue(Rule rule, int value, boolean right, boolean shift, boolean control) {
        if (rule.bool()) return value == 0 ? 1 : 0;
        if (control) return rule.defaultValue();
        if (shift) return rule.min();
        int step = right ? 1 : -1;
        if (GameRules.presets(rule.id()) != null) return GameRules.stepPreset(rule.id(), value, step);
        return rule.clamp(value + step);
    }
}
