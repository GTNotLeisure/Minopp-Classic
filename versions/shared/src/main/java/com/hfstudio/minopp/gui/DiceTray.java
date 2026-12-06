package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.gui.ui.SettingsDraw;
import com.hfstudio.minopp.render.Dice;
import com.hfstudio.minopp.render.Dice.Badge;

public class DiceTray {
    private static final long LANDS_MS = 1800, SHOWN_MS = 6000;
    private Long game;
    private int sequence, sides, result;
    private long rolledAt;

    public boolean update(CardGame next, long now) {
        if (game == null || game != next.id) {
            game = next.id;
            sequence = next.diceSeq;
            rolledAt = 0;
        }
        if (sequence != next.diceSeq) {
            sequence = next.diceSeq;
            rolledAt = now;
            sides = next.diceSides;
            result = next.diceResult;
        }
        return rolledAt > 0 && now - rolledAt > LANDS_MS && now - rolledAt < LANDS_MS + SHOWN_MS;
    }

    public void draw(SettingsCanvas canvas, SettingsFont font, SettingsDraw ui, int right, int height, int size, long now) {
        long age = now - rolledAt - LANDS_MS;
        float in = Math.min(1, age / 250f), out = Math.min(1, (SHOWN_MS - age) / 500f);
        float scale = (1 + .25f * (float) Math.sin(in * Math.PI)) * Math.max(0, out);
        int x = right - size - 10, y = height - size - 26;
        float cx = x + size / 2f, cy = y + size / 2f;
        if (scale > .02f) {
            Badge badge = Dice.badge(sides, result);
            float w = size * scale * Math.min(1, badge.aspect()), h = size * scale / Math.max(1, badge.aspect());
            float pivot = badge.triangle() ? h * 2 / 3 - h / 2 : 0;
            canvas.push();
            canvas.translate(cx, cy + pivot, 0);
            canvas.rotate(badge.turn());
            canvas.translate(0, -pivot, 0);
            canvas.texture(badge.texture(), -w / 2, -h / 2, w, h,
                    new TextureRegion(badge.tile() % badge.columns(), badge.tile() / badge.columns(), 1, 1,
                            badge.columns(), badge.rows()), 0xFFFFFFFF);
            canvas.pop();
        }
        if (scale > .05f) {
            String label = "D" + sides;
            ui.drawStringWithBackdrop(font, label, (int) cx - font.getStringWidth(label) / 2, y + size + 3, 0xFFE8E8E8);
        }
    }

    public void clear() {
        game = null;
        sequence = sides = result = 0;
        rolledAt = 0;
    }
}
