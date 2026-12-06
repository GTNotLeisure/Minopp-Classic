package com.hfstudio.minopp.render;

import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.Random;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.render.Dice.Point;
import com.hfstudio.minopp.render.Dice.Roll;
import com.hfstudio.minopp.render.EffectMesh.VertexSink;

public class TableRollMotion {
    @FunctionalInterface
    public interface Sounds {
        void play(String name, double x, double y, double z, float volume, float pitch);
    }

    private final Random random;
    private static final double PILE_Y = .95, DIE_SIZE = .17, COIN_RADIUS = .11, COIN_THICKNESS = .026;
    private static final String HEADS = "minopp:textures/fx/coin_heads.png", TAILS = "minopp:textures/fx/coin_tails.png";
    private final Map<UUID, Integer> coins = new HashMap<>();
    private TableRolls previous;
    private long game;

    public TableRollMotion() {
        this(new Random());
    }

    public TableRollMotion(Random random) {
        this.random = random;
    }

    public void observe(TableCards cards, long now, boolean enabled, Consumer<TableAnimation> sink) {
        if (!cards.active()) {
            clear();
            return;
        }
        boolean first = previous == null || game != cards.game();
        if (first) {
            coins.clear();
            game = cards.game();
            previous = cards.rolls();
        }
        TableRolls rolls = cards.rolls();
        int seats = cards.hands().seats();
        var toss = rolls.toss();
        if (toss.sequence() != previous.toss().sequence() && toss.heads() >= 0 && toss.tails() >= 0) {
            if (enabled) {
                Point heads = head(toss.heads(), seats, 1.7), tails = head(toss.tails(), seats, 1.7);
                sink.accept(new TossAnimation(now, heads, tails, toss.headsUp()));
                sink.accept(coin(now, new double[]{1.5, PILE_Y + .9, .85}, toss.headsUp()));
                Point loser = toss.headsUp() ? tails : heads;
                sink.accept(TableEffectVisuals.plus(now + 2300, 1300, new EffectPoint(loser.x(), loser.y() + .45, loser.z()), 0xFFD040, "+4"));
            } else skipThrow();
        }
        var die = rolls.die();
        if (die.sequence() != previous.die().sequence() && die.sides() > 0 && die.seat() >= 0) {
            if (enabled) {
                Point h = head(die.seat(), seats, 1.35);
                double dx = h.x() - 1.5, dz = h.z() - 1.5, length = Math.max(1e-3, Math.hypot(dx, dz));
                dx /= length;
                dz /= length;
                double side = (random.nextDouble() - .5) * .5;
                double[] start = {h.x() - dx * .35, h.y(), h.z() - dz * .35};
                double[] target = {1.5 + dx * .45 - dz * side, PILE_Y, 1.5 + dz * .45 + dx * side};
                Roll roll = Dice.simulate(die.sides(), die.result(), random.nextLong(), start, target, PILE_Y + .01, DIE_SIZE);
                sink.accept(new ThrowAnimation(now, roll, false));
            } else skipThrow();
        }
        var lucky = rolls.lucky();
        if (lucky.sequence() != previous.lucky().sequence() && lucky.seat() >= 0) {
            if (enabled) {
                Point at = head(lucky.seat(), seats, 1.6);
                boolean win = lucky.result() != CardGame.LUCKY_TAILS;
                long lands = 200;
                if (lucky.result() != CardGame.LUCKY_SEVENS) {
                    Point h = head(lucky.seat(), seats, 1.35);
                    double dx = h.x() - 1.5, dz = h.z() - 1.5, length = Math.max(1e-3, Math.hypot(dx, dz));
                    ThrowAnimation coin = coin(now, new double[]{h.x() - dx / length * .35, h.y(), h.z() - dz / length * .35}, win);
                    sink.accept(coin);
                    lands = coin.roll.landingMillis();
                }
                sink.accept(TableEffectVisuals.plus(now + lands, 1500, new EffectPoint(at.x(), at.y() + .45, at.z()), win ? 0x60F070 : 0xFF4840, win ? "-7" : "+7"));
            } else if (lucky.result() != CardGame.LUCKY_SEVENS) skipThrow();
        }
        for (var player : cards.effects().players()) {
            if (player.coinUsed() && !first) {
                Integer previousSequence = coins.get(player.id());
                if (previousSequence != null && previousSequence == player.coinSequence()) continue;
                if (!enabled) {
                    skipThrow();
                    continue;
                }
                Point at = head(player.seat(), seats, 1.6), h = head(player.seat(), seats, 1.35);
                double dx = h.x() - 1.5, dz = h.z() - 1.5, length = Math.max(1e-3, Math.hypot(dx, dz));
                String top = "minopp:textures/fx/coin_" + (player.noMercy() ? "no_mercy" : "mercy") + ".png";
                String bottom = "minopp:textures/fx/coin_" + (player.noMercy() ? "mercy" : "no_mercy") + ".png";
                ThrowAnimation coin = coin(now, new double[]{h.x() - dx / length * .35, h.y(), h.z() - dz / length * .35}, true, top, bottom);
                sink.accept(coin);
                sink.accept(TableEffectVisuals.burst(now + coin.roll.landingMillis(), new EffectPoint(at.x(), at.y() + .6, at.z()), player.noMercy() ? 0xE02020 : 0xFFD040));
            }
        }
        coins.clear();
        for (var player : cards.effects().players())
            if (player.coinUsed()) coins.put(player.id(), player.coinSequence());
        previous = rolls;
    }

    public void clear() {
        previous = null;
        game = 0;
        coins.clear();
    }

    private static Point head(int seat, int seats, double lift) {
        double angle = seat * Math.PI * 2 / Math.max(1, seats), dx = Math.sin(angle), dz = -Math.cos(angle);
        double scale = 1.5 / Math.max(Math.abs(dx), Math.abs(dz));
        double x = dx * scale, z = dz * scale, length = Math.max(1e-3, Math.hypot(x, z));
        return new Point(1.5 + x + x / length * .45, .94 + lift, 1.5 + z + z / length * .45);
    }

    private void skipThrow() {
        random.nextDouble();
        random.nextLong();
    }

    private ThrowAnimation coin(long now, double[] start, boolean heads) {
        return coin(now, start, heads, HEADS, TAILS);
    }

    private ThrowAnimation coin(long now, double[] start, boolean heads, String top, String bottom) {
        double dx = start[0] - 1.5, dz = start[2] - 1.5, length = Math.max(1e-3, Math.hypot(dx, dz));
        double side = (random.nextDouble() - .5) * .4;
        double[] target = {1.5 + dx / length * .42 - dz / length * side, PILE_Y, 1.5 + dz / length * .42 + dx / length * side};
        return new ThrowAnimation(now, Dice.simulateCoin(heads, random.nextLong(), start, target,
                PILE_Y + .01, COIN_RADIUS, COIN_THICKNESS), top, bottom);
    }

    private static class ThrowAnimation extends TableAnimation {
        private final Roll roll;
        private final boolean coin;
        private final String top, bottom;
        private int heard;

        private ThrowAnimation(long start, Roll roll, boolean coin) {
            super(start, (int) (roll.frames() * 1000L / Dice.FPS) + (coin ? 2400 : 2200));
            this.roll = roll;
            this.coin = coin;
            top = HEADS;
            bottom = TAILS;
        }

        private ThrowAnimation(long start, Roll roll, String top, String bottom) {
            super(start, (int) (roll.frames() * 1000L / Dice.FPS) + 2400);
            this.roll = roll;
            coin = true;
            this.top = top;
            this.bottom = bottom;
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            long now = frame.now();
            double seconds = (now - start) / 1000.0;
            while (heard < roll.bounceCount() && roll.bounce(heard) <= seconds * Dice.FPS) {
                Point at = roll.position(roll.bounce(heard));
                frame.sounds().play(coin ? "random.click" : "step.wood", at.x(), at.y(), at.z(),
                        (coin ? .45f : .55f) / (1 + heard), coin ? 1.9f + .05f * heard : 1.5f + .1f * heard);
                heard++;
            }
            float alpha = EffectScene.fadeOut(progress(now), coin ? .9f : .88f);
            scene.mesh(coin ? Dice.coin(roll, seconds, COIN_RADIUS, COIN_THICKNESS, top, bottom, 0xD9A42A, alpha)
                    : Dice.mesh(roll, seconds, DIE_SIZE, alpha));
            if (!coin && seconds > roll.settledSeconds()) {
                float progress = (float) Math.min(1, (seconds - roll.settledSeconds()) / (duration / 1000.0 - roll.settledSeconds()));
                Point at = Dice.position(roll, seconds);
                int color = switch (roll.sides()) {
                    case 4 -> 0x3CAA50;
                    case 6 -> 0xD23228;
                    case 8 -> 0xE6BE1E;
                    case 12 -> 0x286ED2;
                    default -> 0x8C46C8;
                };
                scene.text(String.valueOf(roll.result()), (float) at.x(), (float) at.y() + .32f, (float) at.z(), progress, .035f, color, 0);
            }
        }
    }

    private static class TossAnimation extends TableAnimation {
        private final Point heads, tails;
        private final boolean headsUp;

        private TossAnimation(long start, Point heads, Point tails, boolean headsUp) {
            super(start, 3200);
            this.heads = heads;
            this.tails = tails;
            this.headsUp = headsUp;
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            long now = frame.now();
            float t = progress(now), scale = EffectScene.overshoot(Math.min(1, t / .12f)) * .32f;
            smallCoin(scene, heads, HEADS, scale, t > .72f ? (headsUp ? 1 : -1) : 0, t);
            smallCoin(scene, tails, TAILS, scale, t > .72f ? (headsUp ? -1 : 1) : 0, t);
        }
    }

    private static void smallCoin(EffectScene.Builder scene, Point at, String texture, float scale, int verdict, float t) {
        if (scale <= .01f) return;
        float alpha = EffectScene.fadeOut(t, .9f);
        EffectMesh.Builder mesh = new EffectMesh.Builder();
        VertexSink out = mesh.vertices(texture, true);
        int color = (int) (alpha * 255) << 24 | 0xFFFFFF;
        out.vertex(-scale / 2, -scale / 2, 0, 0, 1, color);
        out.vertex(scale / 2, -scale / 2, 0, 1, 1, color);
        out.vertex(scale / 2, scale / 2, 0, 1, 0, color);
        out.vertex(-scale / 2, scale / 2, 0, 0, 0, color);
        if (verdict != 0) {
            VertexSink sign = mesh.vertices(null, true);
            float k = Math.min(1, (t - .72f) / .08f);
            if (verdict < 0) {
                box(sign, 0, 0, Math.PI / 4, .95 * k, .16, .02, 0xE02020, alpha, scale);
                box(sign, 0, 0, -Math.PI / 4, .95 * k, .16, .02, 0xE02020, alpha, scale);
            } else {
                box(sign, -.18, -.12, -Math.PI / 4, .36 * k, .16, .02, 0x30D040, alpha, scale);
                box(sign, .12, .06, Math.PI / 3.2, .72 * k, .16, .02, 0x30D040, alpha, scale);
            }
        }
        scene.billboard(mesh.build(), (float) at.x(), (float) (at.y() + Math.sin(t * Math.PI * 4) * .03), (float) at.z());
    }

    private static void box(VertexSink out, double cx, double cy, double angle, double length, double width,
                            double depth, int rgb, float alpha, float scale) {
        double c = Math.cos(angle), s = Math.sin(angle), hl = length / 2, hw = width / 2;
        double[] xs = {cx - c * hl + s * hw, cx + c * hl + s * hw, cx + c * hl - s * hw, cx - c * hl - s * hw};
        double[] ys = {cy - s * hl - c * hw, cy + s * hl - c * hw, cy + s * hl + c * hw, cy - s * hl + c * hw};
        prism(out, xs, ys, depth, rgb, alpha, scale);
    }

    private static void prism(VertexSink out, double[] xs, double[] ys, double depth, int rgb, float alpha, float scale) {
        int n = xs.length;
        float front = (float) (-depth / 2), back = -front;
        int color = (int) (alpha * 255) << 24 | rgb;
        for (int i = 1; i < n - 1; i++) {
            point(out, xs, ys, 0, front, scale, color);
            point(out, xs, ys, i, front, scale, color);
            point(out, xs, ys, i + 1, front, scale, color);
            point(out, xs, ys, i + 1, front, scale, color);
        }
        color = (int) (alpha * 255) << 24 | EffectShapes.shade(rgb, .45f);
        for (int i = 1; i < n - 1; i++) {
            point(out, xs, ys, 0, back, scale, color);
            point(out, xs, ys, i + 1, back, scale, color);
            point(out, xs, ys, i, back, scale, color);
            point(out, xs, ys, i, back, scale, color);
        }
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double dx = xs[j] - xs[i], dy = ys[j] - ys[i], ny = -dx / Math.max(1e-6, Math.hypot(dx, dy));
            color = (int) (alpha * 255) << 24 | EffectShapes.shade(rgb, (float) (.62 + .22 * Math.abs(ny) * Math.signum(ny) + .1));
            point(out, xs, ys, i, front, scale, color);
            point(out, xs, ys, i, back, scale, color);
            point(out, xs, ys, j, back, scale, color);
            point(out, xs, ys, j, front, scale, color);
        }
    }

    private static void point(VertexSink out, double[] xs, double[] ys, int i, float z, float scale, int color) {
        out.vertex((float) xs[i] * scale, (float) ys[i] * scale, z * scale, 0, 0, color);
    }

}
