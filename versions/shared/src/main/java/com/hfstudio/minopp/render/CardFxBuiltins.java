package com.hfstudio.minopp.render;

import java.util.Set;

import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.render.TableFxView.Player;

public class CardFxBuiltins {
    private CardFxBuiltins() {
    }

    private static final Set<String> OWN_FX = Set.of(
            "wild",
            "wild_draw4",
            "flip",
            "wild_fifty_fifty",
            "wild_color_roulette",
            "wild_time_balloon",
            "wild_sudden_death",
            "wild_final_attack",
            "wild_d4",
            "wild_d6",
            "wild_d8",
            "wild_d12",
            "wild_d20",
            "wild_lucky_seven");

    public static boolean isSkip(String id) {
        return switch (id) {
            case "skip", "skip_everyone", "aw_skip", "aw_skip_two", "flex_skip", "reverse_skip" -> true;
            default -> false;
        };
    }

    private static void particlesFor(String particle, int count, double spread, String... ids) {
        for (String id : ids) CardFxRegistry.register(id, ctx -> ctx.particles(particle, count, spread));
    }

    public static void register() {
        particlesFor("largesmoke", 24, 0.6, "wild_smoke");
        particlesFor(
                "portal",
                40,
                1.2,
                "wild_cyclone",
                "wild_hand_shuffle",
                "wild_crossfade",
                "wild_swap_hands",
                "trade_hands");
        particlesFor("fireworksSpark", 20, 0.6, "wild_card_storm", "wild_surprise", "wild_trickster");
        particlesFor("lava", 12, 0.6, "wild_booby_trap", "blaster", "wild_blast_all");
        particlesFor("happyVillager", 20, 1.2, "wild_shield");
        particlesFor("witchMagic", 24, 0.6, "wild_surge", "wild_echo", "wild_thief");
        particlesFor("note", 10, 0.6, "wild_dance_floor");
        particlesFor("heart", 8, 0.6, "gift", "bonus_turn");
        particlesFor(
                "angryVillager",
                8,
                0.6,
                "wild_draw6",
                "wild_draw10",
                "wild_plus6",
                "wild_reverse_plus6",
                "wild_color_roulette");
        particlesFor("crit", 24, 0.6, "discard_all", "double_discard_all", "wild_even_out", "wild_pile_up");
        particlesFor("cloud", 10, 0.6, "wild_time_balloon");
        particlesFor("crit", 30, 0.8, "wild_discard_all");
        particlesFor("lava", 16, 0.8, "wild_final_attack");
        particlesFor("largesmoke", 30, 1.2, "wild_sudden_death");
        particlesFor("happyVillager", 14, 0.6, "play_again_10");
        particlesFor("flame", 12, 0.6, "wild_hurry_up");
        CardFxRegistry.register("wild_color_roulette", ctx -> ctx.roulette());
        for (String sign : new String[]{"number_sign", "wild_number_sign"}) {
            CardFxRegistry.register(
                    sign,
                    ctx -> ctx.bigText(
                            "#" + Math.max(1, ctx.view().effects().signNumber()),
                            ctx.face().color.isWild() || ctx.face().color == CardColor.COLORLESS ? 0xD0D0D8
                                    : ctx.face().color.rgb & 0xFFFFFF,
                            ctx.pile()
                                    .add(0, 1.6, 0),
                            250,
                            1400));
        }
        CardFxRegistry.register("joker", ctx -> ctx.particles("fireworksSpark", 36, 1.1));
        CardFxRegistry.register(
                "wild_times_two",
                ctx -> ctx.bigText(
                        "x2",
                        0xFF5040,
                        ctx.pile()
                                .add(0, 1.7, 0),
                        300,
                        1300));
        CardFxRegistry.register(
                face -> !face.type().numbered && !OWN_FX.contains(face.type().id)
                        && !isSkip(face.type().id)
                        && !face.type().matchKey.equals("skip")
                        && !face.type().matchKey.equals("reverse")
                        && !face.type()
                        .isDraw(),
                ctx -> ctx.symbolPop(
                        ctx.pile()
                                .add(0, 1.3, 0),
                        0));
        CardFxRegistry.register("reveal_hands", ctx -> {
            for (Player p : ctx.view().effects().players()) {
                if (p.id().equals(ctx.view().owner())) continue;
                ctx.symbolPop(ctx.head(p.seat(), 1.85), 250);
            }
        });
        for (String speed : new String[]{"speed_up", "wild_double_speed"}) {
            CardFxRegistry.register(speed, ctx -> {
                ctx.bigText(
                        "\u00bb\u00bb",
                        0x60E0FF,
                        ctx.pile()
                                .add(0, 1.8, 0),
                        300,
                        1200);
                ctx.particles("fireworksSpark", 24, 1.0);
            });
        }
        CardFxRegistry.register(
                "wild_sudden_death",
                ctx -> ctx.bigText(
                        "24",
                        0xD02020,
                        ctx.pile()
                                .add(0, 1.75, 0),
                        900,
                        1500));
        CardFxRegistry.register(
                "wild_final_attack",
                ctx -> ctx.bigText(
                        "!!!",
                        0xFF8A1E,
                        ctx.pile()
                                .add(0, 1.75, 0),
                        900,
                        1400));
    }

}
