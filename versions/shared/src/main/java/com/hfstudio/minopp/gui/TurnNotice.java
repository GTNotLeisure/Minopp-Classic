package com.hfstudio.minopp.gui;

import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Supplier;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.gui.ui.SettingsDraw;
import com.hfstudio.minopp.render.TableTurn;
import com.hfstudio.minopp.render.TableTurnMotion;
import com.hfstudio.minopp.render.TableCards;

public class TurnNotice {
    private TableTurnMotion motion = new TableTurnMotion();
    private Supplier<TableCards> scene;

    public void bind(TableTurnMotion motion, Supplier<TableCards> scene) {
        this.motion = motion;
        this.scene = scene;
    }

    public void draw(CardGame game, UUID viewer, SettingsDraw ui, SettingsFont font, BiFunction<String, Object[], String> text,
                     int center, int top, int maxWidth) {
        if (maxWidth < 40) return;
        long now = System.currentTimeMillis();
        TableTurn turn;
        if (scene == null) {
            turn = TableTurn.capture(game);
            motion.update(game.id, turn, game.isAntiClockwise, now);
        } else {
            TableCards cards = scene.get();
            turn = cards.turn();
            motion.update(cards, now);
        }
        int alpha = (int) (255 * motion.noticeAlpha(turn, now));
        if (alpha == 0) return;
        ui.centeredHint(font, text.apply(motion.labelKey(turn, viewer), new Object[]{turn.name()}), center, top, maxWidth,
                alpha << 24 | turn.color() & 0xFFFFFF);
    }

    public void clear() {
        scene = null;
        motion = new TableTurnMotion();
    }
}
