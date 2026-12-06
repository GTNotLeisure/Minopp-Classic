package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.PendingDecision;
import com.hfstudio.minopp.game.Teams;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public class GameStatusText {
    public static final int PULSE = 0x01000000;

    public record Line(String text, int color) {
    }

    private GameStatusText() {
    }

    public static List<Line> lines(CardGame game, CardPlayer player, boolean compact, String state, boolean revealedAvailable) {
        List<Line> lines = new ArrayList<>();
        CardPlayer current = game.currentPlayer();
        lines.add(new Line(I18n.get("gui.minopp.play.game_active"), 0xFF7090FF));
        if (game.debug)
            lines.add(new Line(I18n.get(game.debugHold ? "gui.minopp.debug.hold_on" : "gui.minopp.debug.hold_off"), 0xFFFF60FF));
        PendingDecision decision = player == null ? null : game.decisionFor(player.uuid);
        int seconds = decision == null ? game.turnSecondsRemaining() : (int) Math.max(0, (decision.deadline - System.currentTimeMillis() + 999) / 1000);
        if (seconds >= 0)
            lines.add(new Line(I18n.get(decision == null ? "gui.minopp.play.turn_time" : "gui.minopp.decision.time", seconds),
                    seconds <= 5 ? 0xFFFF7050 : 0xFFFFE070));
        if (player != null && player.eliminated)
            lines.add(new Line(I18n.get("gui.minopp.play.eliminated"), 0xFFFF5555));
        else if (game.isTurnTransitioning())
            lines.add(new Line(I18n.get("gui.minopp.play.turn_handoff", current.name), 0xFFFFD85A));
        else if (current.equals(player)) {
            String key = game.pendingDraw > 0 ? "gui.minopp.play.must_answer" : "gui.minopp.play." + game.currentPlayerPhase.name().toLowerCase(Locale.ROOT);
            lines.add(new Line(I18n.get(key, game.pendingDraw), PULSE));
        } else lines.add(new Line(I18n.get("gui.minopp.play.turn_other", current.name), 0xFFAAAAAA));
        String direction = I18n.get("gui.minopp.play.direction." + (game.isAntiClockwise ? "ccw" : "cw"));
        if (game.pendingDraw > 0) direction += ", " + I18n.get("gui.minopp.play.draw_accumulate", game.pendingDraw);
        if (game.darkSide) direction += ", " + I18n.get("gui.minopp.play.dark_side");
        lines.add(new Line(direction, 0xFFAAAAAA));
        if (player != null && game.config().getBool(GameRules.FLEX_POWER))
            lines.add(new Line(I18n.get(player.powerOn ? "gui.minopp.play.power_on" : "gui.minopp.play.power_off"),
                    player.powerOn ? 0xFF55FF55 : 0xFFFF5555));
        if (game.danceOwner != null) {
            CardPlayer owner = game.deAmputate(game.danceOwner);
            lines.add(new Line(I18n.get("gui.minopp.play.dance_active", owner == null ? "?" : owner.name), 0xFFFF88FF));
        }
        if (game.balloonHolder != null) {
            CardPlayer holder = game.deAmputate(game.balloonHolder);
            boolean own = player != null && player.uuid.equals(game.balloonHolder);
            String text = own ? I18n.get("gui.minopp.play.balloon_self")
                    : I18n.get("gui.minopp.play.balloon_holder", holder == null ? "?" : holder.name);
            lines.add(new Line(text, 0xFFFF6666));
        }
        if (player != null && game.links.containsKey(player.uuid)) {
            CardPlayer partner = game.deAmputate(game.links.get(player.uuid));
            lines.add(new Line(I18n.get("gui.minopp.play.linked_with", partner == null ? "?" : partner.name), 0xFF88CCFF));
        }
        if (!game.decisions.isEmpty()) lines.add(new Line(I18n.get("game.minopp.play.waiting_decision"), 0xFFFFAA00));
        if (!compact) {
            if (player != null && revealedAvailable)
                lines.add(new Line(I18n.get("gui.minopp.reveal.hint", ControlBindings.display(HandAction.HAND)), 0xFF88CCFF));
            if (player != null)
                lines.add(new Line(I18n.get("gui.minopp.hand.overview_hint", ControlBindings.display(HandAction.HAND)), 0xFF88CCFF));
            lines.add(new Line("", 0));
        }
        CardFace top = game.topFace();
        MutableComponent topText = Component.translatable("gui.minopp.play.top_card", PlatformText.formatted(top.getDisplayName()));
        if (top.isWild() || game.currentColor != top.color)
            topText.append(", ").append(Component.translatable("gui.minopp.play.top_card_wild_color", Component.translatable(game.currentColor.langKey())));
        lines.add(new Line(PlatformText.formatted(topText), 0xFFFFFFDD));
        StringBuilder counts = new StringBuilder();
        for (CardPlayer other : game.players) {
            if (counts.length() > 0) counts.append("  ");
            counts.append(other.equals(current) ? "§e" : other.eliminated ? "§8" : "§7")
                    .append(other.name.length() > 8 ? other.name.substring(0, 8) : other.name).append(':')
                    .append(other.eliminated ? "x" : game.hiddenCounts.contains(other.uuid) && !other.equals(player) ? "?" : other.hand.size());
            if (other.team >= 0) counts.append(Teams.format(other.team)).append('[').append(other.team + 1).append(']');
        }
        Minecraft.getInstance().font.getSplitter().splitLines(counts.toString(), 260, Style.EMPTY)
                .forEach(part -> lines.add(new Line(PlatformText.formatted(part), 0xFFAAAAAA)));
        if (!compact) {
            lines.add(new Line("", 0));
            for (String part : state.split("\n")) lines.add(new Line(part, -1));
        }
        return lines;
    }
}
