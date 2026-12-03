package com.hfstudio.minopp.game;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class GameSounds {

    private GameSounds() {
    }

    private static final Map<String, CardSound> CARD_SOUNDS = new HashMap<>();

    @FunctionalInterface
    public interface CardSound {

        void play(ActionReport report, CardType type, boolean flex);
    }

    /**
     * Replaces the type-specific sound sequence; the ordinary card placement sound remains.
     */
    public static void register(String typeId, CardSound sound) {
        Objects.requireNonNull(sound, "sound");
        if (!CardTypes.exists(typeId)) throw new IllegalArgumentException("Unknown card type: " + typeId);
        if (CARD_SOUNDS.putIfAbsent(typeId, sound) != null) {
            throw new IllegalArgumentException("Card sound already registered: " + typeId);
        }
    }

    public static final String PLAY = "minopp:game.play";
    public static final String DRAW = "minopp:game.draw";
    public static final String DRAW_MULTI = "minopp:game.draw_multi";
    public static final String PASS = "minopp:game.pass";
    public static final String TURN = "minopp:game.turn_notice";
    public static final String TURN_AGAIN = "minopp:game.turn_notice_again";
    public static final String WIN = "minopp:game.win";
    public static final String HAND_CHANGE = "minopp:game.hand_change";

    private static String mc(String name) {
        return "minecraft:" + name;
    }

    public static void draws(ActionReport report, int count, int startOffset) {
        if (report == null || count <= 0) return;
        int shown = Math.min(count, 6);
        for (int i = 0; i < shown; i++) {
            report.sound(DRAW, startOffset + i * 130, 0.8f, 0.9f + i * 0.06f);
        }
        if (count >= 4) report.sound(DRAW_MULTI, startOffset + shown * 130 + 150, 0.9f, 1f);
    }

    public static void deal(ActionReport report, int cards) {
        int n = Math.min(cards, 10);
        for (int i = 0; i < n; i++) report.sound(DRAW, i * 70, 0.5f, 1.1f + (i % 3) * 0.08f);
    }

    public static void turn(ActionReport report, CardPlayer player, boolean again, int offset) {
        report.sound(again ? TURN_AGAIN : TURN, offset, player, 0.8f, 1f);
    }

    public static void cardPlayed(ActionReport report, CardType type, boolean flex) {
        CardSound custom = CARD_SOUNDS.get(type.id);
        if (custom != null) {
            custom.play(report, type, flex);
            return;
        }
        String id = type.id;
        if (type.isDraw() && !flex) {
            report.sound(mc("entity.arrow.hit_player"), 120, 0.7f, 1.15f);
        }
        if (id.equals("wild_smoke")) {
            report.sound(mc("block.fire.extinguish"), 80, 0.6f, 0.8f);
        } else if (id.equals("wild_echo")) {
            report.sound(mc("entity.experience_orb.pickup"), 80, 0.5f, 1.2f);
            report.sound(mc("entity.experience_orb.pickup"), 260, 0.4f, 1.2f);
        } else if (id.equals("wild_crossfade") || id.equals("wild_even_out") || id.equals("wild_card_storm")) {
            report.sound(HAND_CHANGE, 150, 1f, 1f);
        } else if (id.equals("wild_surprise")) {
            for (int i = 0; i < 3; i++) report.sound(mc("block.note_block.pling"), 80 + i * 110, 0.6f, 1f + i * 0.25f);
        } else if (id.equals("wild_booby_trap")) {
            report.sound(mc("entity.tnt.primed"), 100, 0.6f, 1.0f);
        } else if (id.equals("wild_hurry_up")) {
            for (int i = 0; i < 4; i++) report.sound(mc("block.note_block.hat"), 80 + i * 150, 0.8f, 1.6f);
        } else if (id.equals("wild_shield")) {
            report.sound(mc("block.anvil.land"), 100, 0.3f, 1.6f);
        } else if (id.equals("wild_trickster")) {
            report.sound(mc("entity.enderman.teleport"), 100, 0.6f, 1.2f);
        } else if (id.equals("wild_surge") || id.equals("wild_team_play")) {
            report.sound(mc("entity.player.levelup"), 100, 0.4f, 1.4f);
        } else if (id.equals("wild_team_draw4")) {
            report.sound(mc("entity.arrow.hit_player"), 120, 0.8f, 1.0f);
        } else if (id.equals("blaster")) {
            report.sound(mc("entity.firework_rocket.blast"), 100, 0.9f, 0.8f);
        } else if (id.equals("wild_blast_all")) {
            report.sound(mc("entity.firework_rocket.large_blast"), 100, 0.9f, 0.9f);
            report.sound(mc("entity.firework_rocket.blast"), 300, 0.7f, 1.1f);
        } else if (id.contains("trade") || id.contains("swap")) {
            report.sound(HAND_CHANGE, 150, 1f, 1f);
        } else if (id.equals("gift")) {
            report.sound(mc("entity.experience_orb.pickup"), 100, 0.6f, 1.7f);
        } else if (id.equals("bonus_turn")) {
            report.sound(mc("entity.player.levelup"), 100, 0.4f, 1.6f);
        } else if (id.equals("wild_cyclone")) {
            report.sound(mc("entity.ender_dragon.flap"), 80, 0.5f, 1.3f);
            report.sound(HAND_CHANGE, 300, 0.8f, 1.2f);
        } else if (id.equals("wild_thief")) {
            report.sound(mc("entity.item.pickup"), 120, 0.8f, 0.6f);
        } else if (id.contains("skip")) {
            report.sound(mc("block.note_block.snare"), 100, 0.9f, 0.8f);
            if (id.equals("skip_everyone") || id.equals("aw_skip_two") || (flex && id.equals("flex_skip")))
                report.sound(mc("block.note_block.snare"), 230, 0.9f, 0.8f);
        } else if (id.contains("reverse")) {
            report.sound(mc("entity.arrow.shoot"), 100, 0.6f, 1.6f);
        } else if (id.equals("flip")) {
            report.sound(mc("entity.ender_dragon.flap"), 80, 0.45f, 1.8f);
        } else if (id.contains("discard_all")) {
            report.sound(mc("entity.item.pickup"), 120, 0.8f, 0.7f);
            report.sound(mc("entity.item.pickup"), 220, 0.8f, 0.9f);
        } else if (id.equals("wild_color_roulette") || id.equals("wild_draw_color")) {
            for (int i = 0; i < 4; i++) report.sound(mc("ui.button.click"), 100 + i * 90, 0.5f, 1.6f - i * 0.1f);
        } else if (id.equals("wild_time_balloon")) {
            report.sound(mc("entity.tnt.primed"), 100, 0.5f, 1.4f);
        } else if (id.equals("wild_dance_floor")) {
            report.sound(mc("block.note_block.harp"), 80, 0.8f, 1.0f);
            report.sound(mc("block.note_block.harp"), 200, 0.8f, 1.26f);
            report.sound(mc("block.note_block.harp"), 320, 0.8f, 1.5f);
        } else if (id.equals("wild_rebound")) {
            report.sound(mc("entity.arrow.shoot"), 80, 0.7f, 0.8f);
            report.sound(mc("entity.arrow.hit_player"), 260, 0.8f, 0.9f);
        } else if (id.equals("wild_hand_shuffle") || id.equals("aw_forced_swap")) {
            report.sound(HAND_CHANGE, 150, 1f, 1f);
        } else if (id.equals("wild_fifty_fifty")) {
            report.sound(mc("entity.experience_orb.pickup"), 100, 0.7f, 0.7f);
            report.sound(mc("entity.experience_orb.pickup"), 260, 0.7f, 1.3f);
        } else if (type.wild) {
            report.sound(mc("entity.experience_orb.pickup"), 100, 0.5f, 1.4f);
        }
        if (flex) report.sound(mc("entity.player.levelup"), 60, 0.35f, 1.8f);
    }

    public static void elimination(ActionReport report) {
        report.sound(mc("entity.generic.explode"), 0, 0.35f, 1.5f);
    }

    public static void balloonPop(ActionReport report) {
        report.sound(mc("entity.firework_rocket.blast"), 0, 1f, 1.2f);
    }
}
