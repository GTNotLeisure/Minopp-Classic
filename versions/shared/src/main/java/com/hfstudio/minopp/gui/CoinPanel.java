package com.hfstudio.minopp.gui;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.IntConsumer;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.gui.ui.SettingsDraw;

public class CoinPanel {
    private final SettingsCanvas canvas;
    private final SettingsDraw ui;
    private final SettingsFont font;
    private final BiFunction<String, Object[], String> text;
    private final IntConsumer activate;
    private final CoinMotion motion;
    private final DiceTray dice;
    private int x, y, size;
    private boolean visible;

    public CoinPanel(SettingsCanvas canvas, BiFunction<String, Object[], String> text, IntConsumer activate) {
        this(canvas, text, activate, HandSession.LOCAL.coin(), HandSession.LOCAL.dice());
    }

    public CoinPanel(SettingsCanvas canvas, BiFunction<String, Object[], String> text, IntConsumer activate, CoinMotion motion, DiceTray dice) {
        this.motion = motion;
        this.dice = dice;
        this.canvas = canvas;
        this.text = text;
        this.activate = activate;
        ui = new SettingsDraw(canvas);
        font = new SettingsFont(canvas);
    }

    private String translate(String key, Object... args) {
        return text.apply(key, args);
    }

    public void draw(CardGame game, CardPlayer me, int width, int height) {
        long now = System.currentTimeMillis();
        boolean showDice = dice.update(game, now);
        visible = me != null && game.config().getBool(GameRules.COINS);
        size = showDice && visible ? 24 : 30;
        if (visible) drawCoin(game, me, width, height, now);
        if (showDice) dice.draw(canvas, font, ui, visible ? width - size - 10 - 8 : width, height, size, now);
    }

    private void drawCoin(CardGame game, CardPlayer me, int width, int height, long now) {
        CoinMotion.Frame frame = motion.update(game, me, now);
        boolean used = me.coinUsed && !game.isDebugger(me);
        x = width - size - 10;
        y = height - size - 26;
        float use = frame.use(), scaleX = frame.scaleX(), scale = frame.scale();
        float cx = x + size / 2f, cy = y + size / 2f;
        if (me.coinArmed) {
            float pulse = (float) (.5 + .5 * Math.sin(now / 1600.0 * Math.PI * 2));
            canvas.ring(cx, cy, size / 2f + 1, size / 2f + 4, (0x80 + (int) (0x7F * pulse)) << 24 | 0xFF3020);
        }
        if (use < 1) {
            float radius = size / 2f + use * 26;
            canvas.ring(cx, cy, radius - 2, radius, (int) ((1 - use) * 220) << 24 | 0xFFE070);
        }
        canvas.push();
        canvas.translate(x + size / 2f, y + size / 2f, 0);
        canvas.scale(scale * Math.max(.06f, scaleX), scale, 1);
        canvas.texture(me.coinNoMercy ? "minopp:textures/fx/coin_no_mercy.png" : "minopp:textures/fx/coin_mercy.png",
                -size / 2f, -size / 2f, size, size, used && use >= 1 ? 0xCC737373 : -1);
        canvas.pop();
        String label = translate(used ? "gui.minopp.coin.spent_label" : me.coinNoMercy ? "gui.minopp.coin.no_mercy" : "gui.minopp.coin.mercy");
        int labelWidth = font.getStringWidth(label);
        ui.drawStringWithBackdrop(font, label, Math.min(width - labelWidth - 4, (int) cx - labelWidth / 2),
                y + size + 3, used ? 0xFF909090 : me.coinNoMercy ? 0xFFFF6050 : 0xFFFFD860);
    }

    public boolean contains(int mouseX, int mouseY) {
        return visible && mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size;
    }

    public void tooltip(CardGame game, CardPlayer me, int mouseX, int mouseY, int width, int height) {
        if (!contains(mouseX, mouseY)) return;
        String side = me.coinNoMercy ? "gui.minopp.coin.no_mercy" : "gui.minopp.coin.mercy";
        List<String> tip = List.of(translate(side), translate(side + ".desc"),
                translate(game.isDebugger(me) ? "gui.minopp.coin.tip_debug" : me.coinUsed ? "gui.minopp.coin.spent_label"
                        : me.coinLocked ? "gui.minopp.coin.tip_use" : "gui.minopp.coin.tip_flip"));
        ui.tooltip(font, tip, mouseX, mouseY, width, height);
    }

    public boolean click(CardGame game, CardPlayer me, int mouseX, int mouseY, int button, boolean shift) {
        if (button != 0 || !contains(mouseX, mouseY)) return false;
        if (!me.coinUsed || game.isDebugger(me))
            activate.accept((game.isDebugger(me) ? shift : !me.coinLocked) ? 48 : 53);
        return true;
    }
}
