package com.hfstudio.minopp.gui;

import java.util.List;
import java.util.function.Predicate;

import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.gui.HandLayout.Mode;
import com.hfstudio.minopp.gui.ui.SettingsDraw;
import com.hfstudio.minopp.util.Mth;

public class HandPainter {
    public record View(int width, int height, float originX, int cardWidth, boolean vertical, Mode mode,
                       String theme, float deckX, float deckY) {
    }

    private final SettingsCanvas canvas;
    private final SettingsDraw ui;
    private final SettingsFont font;

    public HandPainter(SettingsCanvas canvas, SettingsDraw ui) {
        this.canvas = canvas;
        this.ui = ui;
        font = new SettingsFont(canvas);
    }

    public void draw(View view, CardGame game, CardPlayer me, List<Card> cards, HandLayout layout,
                     HandMotion motion, Predicate<Card> playable, long now) {
        boolean ownTurn = view.mode() != Mode.PREVIEW && me != null && game.currentPlayer().equals(me)
                && !game.awaitingCutIn && !game.isTurnTransitioning();
        float pulse = (float) (.5 + .5 * Math.sin(now / 1600.0 * Math.PI * 2));
        int cardHeight = Math.round(view.cardWidth() * 8.9f / 5.6f);
        if (!view.vertical()) motion.remember(layout, cards, 0, view.cardWidth(), cardHeight);
        for (HandLayout.Entry entry : layout.entries()) {
            Card card = cards.get(entry.index());
            if (!view.vertical() && motion.arriving(card.uid)) continue;
            boolean selected = entry.index() == layout.selected(), allowed = playable.test(card);
            int corner = Math.max(1, (int) entry.width() * 3 / 32);
            canvas.push();
            canvas.translate(entry.x(), entry.y(), 0);
            canvas.rotate(entry.angle());
            if (!view.vertical() && selected) {
                float scale = layout.popScale(entry.index());
                canvas.scale(scale, scale, 1);
            }
            canvas.translate(-entry.width() / 2, -entry.height() / 2, 0);
            if (view.vertical() && selected && ownTurn) {
                String name = CardTooltips.name(game.face(card));
                font.drawStringWithShadow(name, -font.getStringWidth(name) - 10, 10, 0xFFFFFFDD);
            }
            if (selected)
                rect(view.vertical() ? 3 : 2, 3, entry.width(), entry.height(), corner, 0x60000000);
            if (!view.vertical() && game.awaitingCutIn && !game.currentPlayer().equals(me) && allowed)
                rect(-3, -3, entry.width() + 6, entry.height() + 6, corner + 3,
                        (0x60 + (int) (0x9F * pulse)) << 24 | 0xFFD700);
            if (ownTurn && allowed)
                rect(-2, -2, entry.width() + 4, entry.height() + 4, corner + 2,
                        (0xA0 + (int) (0x5F * pulse)) << 24 | 0xFFD43A);
            ui.face(game.face(card), view.theme(), 0, 0, entry.width(), entry.height());
            if (view.vertical() && !selected)
                ui.corner(game.face(card), view.theme(), 3, 2, Math.max(8, (me.hand.size() > 20 ? 12 : 20) - 4));
            float shade = !ownTurn ? view.vertical() ? .5f : .35f : allowed ? 0 : view.vertical() ? .3f : .45f;
            if (selected && !view.vertical() && view.mode() == Mode.HAND) shade *= .5f;
            if (shade > 0) rect(0, 0, entry.width(), entry.height(), corner, (int) (shade * 255) << 24 | 0x222222);
            if (view.vertical() && game.awaitingCutIn && !game.currentPlayer().equals(me) && allowed) {
                float cutInPulse = (float) (.5 + .5 * Math.sin(now / 300.0));
                rect(-2, -2, entry.width() + 4, entry.height() + 4, corner + 2,
                        (int) (0x90 * cutInPulse) << 24 | 0xFFD700);
            }
            canvas.pop();
        }
        int contentWidth = view.width() - Math.round(view.originX());
        if (!view.vertical()) {
            for (HandMotion.Flight flight : motion.flights(contentWidth, view.height(), now)) {
                if (flight.card() != null) drawPose(flight.card());
                if (flight.pulse() != null) {
                    HandMotion.Pulse ring = flight.pulse();
                    canvas.ring(ring.x(), ring.y(), ring.inner(), ring.outer(), ring.color());
                }
            }
            for (HandMotion.Pose pose : motion.arrivalPoses(game, layout, cards, view.theme(), contentWidth, view.height(),
                    0, view.cardWidth(), cardHeight, view.deckX(), view.deckY(), now))
                drawPose(pose);
            if (view.mode() == Mode.HAND) selectedTitle(view, game, cards, layout);
        }
        if (view.mode() != Mode.PREVIEW)
            for (HandMotion.Pose pose : motion.debugPoses(view.width(), view.height(), view.cardWidth(), cardHeight,
                    view.deckX(), view.deckY(), now))
                drawPose(pose);
    }

    private void selectedTitle(View view, CardGame game, List<Card> cards, HandLayout layout) {
        for (HandLayout.Entry entry : layout.entries()) {
            if (entry.index() != layout.selected()) continue;
            String name = CardTooltips.name(game.face(cards.get(entry.index())));
            float angle = (float) Math.toRadians(entry.angle());
            int width = font.getStringWidth(name);
            int x = Math.round(entry.x() + (float) Math.sin(angle) * (entry.height() / 2 + 8));
            int y = Math.round(entry.y() - (float) Math.cos(angle) * (entry.height() / 2 + 8)) - 6;
            x = Mth.clamp(x, width / 2 + 6, view.width() - width / 2 - 6);
            ui.roundRect(x - width / 2 - 4, y - 2, x + width / 2 + 4, y + 10, 3, 0xA0000000);
            font.drawStringWithShadow(name, x - width / 2, y, -1);
            return;
        }
    }

    private void rect(float x, float y, float width, float height, int corner, int color) {
        ui.roundRect(Math.round(x), Math.round(y), Math.round(x + width), Math.round(y + height), corner, color);
    }

    private void drawPose(HandMotion.Pose pose) {
        canvas.push();
        canvas.translate(pose.x(), pose.y(), 0);
        canvas.rotate(pose.angle());
        canvas.scale(pose.scaleX(), pose.scaleY(), 1);
        canvas.shearY(pose.shear());
        canvas.translate(-pose.width() / 2, -pose.height() / 2, 0);
        int color = (int) (pose.alpha() * 255) << 24 | 0xFFFFFF;
        if (!pose.showBack()) ui.face(pose.front(), pose.theme(), 0, 0, pose.width(), pose.height(), color);
        else if (pose.back() != null) ui.face(pose.back(), pose.theme(), 0, 0, pose.width(), pose.height(), color);
        else ui.back(pose.theme(), false, 0, 0, pose.width(), pose.height(), color);
        if (pose.fade() < 1) rect(0, 0, pose.width(), pose.height(), Math.max(1, (int) pose.width() * 3 / 32),
                (int) ((1 - pose.fade()) * 200) << 24 | 0xFFFFFF);
        canvas.pop();
    }
}
