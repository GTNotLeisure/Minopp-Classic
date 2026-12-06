package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.render.TurnVisuals;

public class HandCallouts {
    private record Notice(String text, long since) {
    }

    private final List<Notice> notices = new ArrayList<>();
    private long game;
    private int top, hand, move, debug;

    public void update(CardGame game, CardPlayer me, long now) {
        int nextTop = game.topCard == null ? -1 : game.topCard.uid;
        if (this.game != game.id) {
            notices.clear();
            this.game = game.id;
        } else {
            if (nextTop != top && game.topCard != null && (game.debug || !me.uuid.equals(game.topCard.owner))) {
                CardFace face = game.topFace();
                if ((TurnVisuals.isSkip(face.type().id) || face.type().matchKey.equals("skip")) && TurnVisuals.skippedSeats(game).contains(me.seat))
                    notices.add(new Notice(null, now));
            }
            int gained = game.isDebugger(me) ? game.debugDrawSeq - debug : game.handMoveCounter == move ? me.hand.size() - hand : 0;
            if (gained > 0) notices.add(new Notice("+" + gained, now));
        }
        top = nextTop;
        hand = me.hand.size();
        move = game.handMoveCounter;
        debug = game.debugDrawSeq;
        notices.removeIf(notice -> now - notice.since() > 1200);
    }

    public void draw(SettingsCanvas canvas, SettingsFont font, int width, int height, long now) {
        notices.removeIf(notice -> now - notice.since() > 1200);
        for (Notice notice : notices) {
            float t = (now - notice.since()) / 1200f, u = Math.min(1, t / .22f), c = 1.70158f * 1.5f, v = u - 1;
            float scale = 1 + (c + 1) * v * v * v + c * v * v;
            float alpha = t < .75f ? 1 : Math.max(0, 1 - (t - .75f) / .25f);
            canvas.push();
            canvas.translate(width / 2f, height - Math.min(70, height * .2f) - t * 14, 0);
            canvas.scale(scale, scale, 1);
            if (notice.text() == null) {
                canvas.rotate((float) Math.sin(t * Math.PI * 8) * 10 * (1 - t));
                canvas.texture("minopp:textures/fx/skip.png", -40, -40, 80, 80, (int) (alpha * 255) << 24 | 0xFFFFFF);
            } else {
                canvas.scale(4, 4, 1);
                int x = -font.getStringWidth(notice.text()) / 2, color = Math.max(8, (int) (alpha * 255)) << 24;
                font.drawString(notice.text(), x + 1, -3, color | 0x2A1000);
                font.drawString(notice.text(), x, -4, color | 0xFFFFFF);
            }
            canvas.pop();
        }
    }

    public void clear() {
        notices.clear();
        game = 0;
    }
}
