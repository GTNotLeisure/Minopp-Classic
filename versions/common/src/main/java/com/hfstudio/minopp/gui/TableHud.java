package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.config.Prefs;
import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.render.TableWorldView;
import com.hfstudio.minopp.render.TablePileState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

public class TableHud {
    private final SettingsCanvas canvas;
    private final IdleTablePanel idle;
    private final StatusPanel status;
    private final NoticePanel notices;
    private final RevealedTargets targets;
    private final HandHud hand;
    private final TurnAlarm alarm;
    private final CursorHintPanel cursor;
    private TableEntity watched;
    private boolean requested;
    private long nextRequest;

    public TableHud(SettingsCanvas canvas) {
        this.canvas = canvas;
        idle = new IdleTablePanel(canvas, I18n::get);
        status = new StatusPanel(canvas);
        notices = new NoticePanel(canvas);
        targets = new RevealedTargets(canvas, I18n::get);
        hand = new HandHud(canvas, I18n::get, HandSession.LOCAL);
        alarm = new TurnAlarm(canvas, I18n::get);
        cursor = new CursorHintPanel(canvas, I18n::get);
    }

    public void clear() {
        RevealedWorldTargets.LOCAL.clear();
        hand.clear();
        watched = null;
        requested = false;
        nextRequest = 0;
    }

    public void draw(boolean visible) {
        draw(visible, HudScreen.WORLD);
    }

    public void draw(boolean visible, HudScreen screen) {
        Minecraft mc = Minecraft.getInstance();
        TableObservation observation = TableObservation.capture();
        TableEntity table = visible ? observation.table() : null;
        if (table != watched) {
            watched = table;
            requested = false;
            nextRequest = 0;
        }
        if (table == null) {
            hand.hide();
            if (mc.level == null) hand.clear();
            return;
        }
        long now = System.currentTimeMillis();
        GameData snapshot = table.clientView();
        if ((!snapshot.contains("revision") || !requested) && now >= nextRequest) {
            SettingsNetwork.send(new TableWatch(table.getBlockPos()));
            nextRequest = now + 1000;
            requested = true;
        }
        CardGame game = table.game();
        if (game == null) {
            hand.clear();
            GameData view = table.idleView();
            if (!view.getBoolean("activeGame")) {
                String message = view.getString("state");
                idle.draw(message.isEmpty() ? I18n.get("game.minopp.play.no_game") : PlatformText.display(message),
                        view.getInt("occupied"), view.getInt("seatCount"), view.getInt("deck"), table.summary(),
                        Prefs.get("hudX").value(), Prefs.get("hudY").value());
            }
            return;
        }
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        HandSession.LOCAL.turn().bind(TableWorldView.motion(table), table::tableCards);
        if (observation.holding() && screen != HudScreen.GAME_PANEL)
            hand.drawCards(game, game.deAmputate(mc.player.getUUID()), table.getBlockPos().asLong(), SettingsThemes.INSTANCE.selected().id(),
                    screenWidth, mc.getWindow().getGuiScaledHeight());
        else hand.hide();
        int revealHeight = observation.holding() && screen == HudScreen.WORLD ? targets.height(game, mc.player.getUUID(), screenWidth) : 0;
        if (screen != HudScreen.GAME_PANEL && Prefs.get("showGameInfo").value() != 0 && observation.showStatus()) {
            float scale = Math.max(.5f, Prefs.get("hudScale").value() / 100f);
            int x = Math.round(Prefs.get("hudX").value() / scale);
            int y = Math.round(Prefs.get("hudY").value() / scale);
            if (revealHeight > 0) y = Math.max(y, Math.round((revealHeight + 12) / scale));
            canvas.push();
            canvas.scale(scale, scale, 1);
            CardPlayer me = game.deAmputate(mc.player.getUUID());
            int width = Math.max(120, (int) (screenWidth / scale) / 2 - x - 8);
            int bottom = Math.round((mc.getWindow().getGuiScaledHeight() - 40) / scale);
            int used = status.draw(GameStatusText.lines(game, me, false, PlatformText.display(snapshot.getString("state")), revealHeight > 0),
                    x, y, width, bottom - y, false);
            notices.draw(table.notices(), x, y + used, width, bottom);
            canvas.pop();
            cursor.draw(game, me, observation.pointed(), observation.pointed() && TablePileState.pointed(table), ControlBindings.shoutHeld(),
                    ControlBindings.held(HandAction.FLEX_MODIFIER), screenWidth, mc.getWindow().getGuiScaledHeight());
            alarm.draw(screenWidth, mc.getWindow().getGuiScaledHeight());
        }
        if (observation.holding() && screen == HudScreen.WORLD)
            hand.drawTurn(game, mc.player.getUUID(), screenWidth, mc.getWindow().getGuiScaledHeight());
        if (observation.holding() && screen == HudScreen.WORLD)
            targets.draw(game, mc.player.getUUID(), screenWidth, 8, -1, -1);
    }
}
