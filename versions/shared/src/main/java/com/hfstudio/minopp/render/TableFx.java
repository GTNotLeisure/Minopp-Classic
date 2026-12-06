package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.render.CardFxRegistry.Context;
import com.hfstudio.minopp.render.CardFxRegistry.Effects;
import com.hfstudio.minopp.render.CardFxRegistry.Renderer;
import com.hfstudio.minopp.render.EffectMesh.VertexSink;
import com.hfstudio.minopp.render.TableFxView.Player;

public class TableFx {
    public interface Particles {
        boolean enabled();

        void spawn(String name, double x, double y, double z, double vx, double vy, double vz);
    }

    private static final Random RANDOM = new Random();

    static {
        CardFxBuiltins.register();
    }

    private final TableRollMotion rolls = new TableRollMotion(RANDOM);
    private final List<TableAnimation> animations = new ArrayList<>();
    private final Set<UUID> shouted = new HashSet<>();
    private TableCards previous;
    private long lastFrame;
    private int balloonSeat = -1;
    private EffectPoint balloonPosition;
    private float ringAngle, ringSpeed = 1;

    public EffectScene update(EffectFrame frame, boolean enabled, Particles particles) {
        TableCards cards = frame.table();
        long now = frame.now();
        if (!cards.active()) {
            clear();
            return EffectScene.EMPTY;
        }
        boolean first = previous == null || previous.game() != cards.game();
        if (first) {
            clear();
            lastFrame = now;
        }
        float dt = Math.min(.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        boolean turned = !first && cards.hands().reverse() != previous.hands().reverse();
        if (turned) ringSpeed = 9;
        TableFxView view = cards.effects();
        int seats = cards.hands().seats();
        for (Player p : view.players())
            if (enabled && !first && p.shouted() && !shouted.contains(p.id()))
                animations.add(TableEffectVisuals.shout(now, EffectPoint.head(p.seat(), seats, 1.95)));
        shouted.clear();
        for (Player p : view.players()) if (p.shouted()) shouted.add(p.id());
        if (enabled && !first && view.shoutSequence() != previous.effects().shoutSequence() && view.shoutSeat() >= 0)
            animations.add(TableEffectVisuals.shout(now, EffectPoint.head(view.shoutSeat(), seats, 1.95)));
        rolls.observe(cards, now, enabled, animations::add);
        if (enabled && !first && cards.dark() != previous.dark())
            animations.add(TableEffectVisuals.flip(now, view.alternate(), cards.top(), cards.dark(), frame.theme()));
        if (!first && previous.effects().balloonHolder() != null && view.balloonHolder() == null && balloonSeat >= 0) {
            EffectPoint at = balloonPosition;
            if (enabled) animations.add(TableEffectVisuals.burst(now, at, 0xE83030));
            particles(particles, "largeexplode", at, 1, 0);
        }
        Sink sink = new Sink(cards, frame.theme(), now, enabled, particles);
        if (!first && view.topUid() != previous.effects().topUid()) {
            CardFace face = cards.top();
            if (enabled) animations.add(TableEffectVisuals.shock(now, cards.currentColor().rgb));
            Context context = new Context(cards, face, now, sink);
            CardFxRegistry.dispatch(context);
            if (enabled && !context.defaultsCancelled()) {
                String id = face.type().id;
                int rgb = context.color();
                boolean reverse = face.type().matchKey.equals("reverse") || id.contains("reverse");
                if (reverse || turned) {
                    sink.reverse(rgb);
                    turned = false;
                } else if (CardFxBuiltins.isSkip(id) || face.type().matchKey.equals("skip")) sink.skipSymbol(rgb);
                if (face.type().isDraw()) {
                    int amount = view.pendingDraw() > 0 ? view.pendingDraw() : face.type().drawValue;
                    EffectPoint at = view.victimSeat() >= 0 ? EffectPoint.head(view.victimSeat(), seats, 1.75) : new EffectPoint(1.5, .95 + 1.75, 1.5);
                    sink.text("+" + amount, rgb, at, face.isWild() ? 1000 : 250, 1400);
                    if (!face.isWild()) sink.slabs(face.type().drawValue, rgb);
                }
                if (CardFxBuiltins.isSkip(id) || id.equals("reverse") && cards.hands().players().stream().filter(hand -> hand.active()).count() == 2)
                    sink.skipSigns();
                if (face.isWild() && !face.type().keepsColor && cards.currentColor() != CardColor.WILD)
                    sink.pillar(face.type().isDraw());
            }
        }
        if (!first && view.topUid() == previous.effects().topUid() && previous.currentColor() == CardColor.WILD
                && cards.currentColor() != CardColor.WILD && cards.top().isWild() && !cards.top().type().id.equals("wild_color_roulette"))
            sink.pillar(cards.top().type().isDraw());
        if (enabled && turned) animations.add(TableEffectVisuals.reverse(now, 0xFFD43A, cards.hands().reverse()));
        previous = cards;
        ringSpeed += (1 - ringSpeed) * Math.min(1, dt * 1.5f);
        ringAngle += dt * 22 * ringSpeed * (cards.hands().reverse() ? 1 : -1);
        EffectScene.Builder scene = new EffectScene.Builder();
        scene.mesh(directionRing());
        if (view.balloonHolder() != null && view.balloonSeat() >= 0) {
            balloonSeat = view.balloonSeat();
            boolean busy = false;
            for (TableAnimation animation : animations) busy |= animation.started(now) && animation.obscuresBalloon();
            EffectPoint at = frame.balloon() == null
                    ? balloonSeat(balloonSeat, seats, cards.turn().player().equals(view.balloonHolder())) : frame.balloon();
            balloonPosition = at;
            TableEffectVisuals.balloon(frame, scene, at, view.balloonFuse(), busy);
        }
        expire(now, enabled);
        int frameEffects = animations.size();
        for (int i = 0; i < frameEffects; i++) {
            TableAnimation animation = animations.get(i);
            if (animation.started(now)) animation.draw(frame, scene);
        }
        return scene.build();
    }

    public void expire(long now, boolean enabled) {
        if (!enabled) animations.clear();
        else animations.removeIf(animation -> animation.expired(now));
    }

    public void clear() {
        previous = null;
        lastFrame = 0;
        balloonSeat = -1;
        balloonPosition = null;
        ringAngle = 0;
        ringSpeed = 1;
        shouted.clear();
        animations.clear();
        rolls.clear();
    }

    private static EffectPoint balloonSeat(int seat, int seats, boolean currentTurn) {
        EffectPoint at = EffectPoint.seat(seat, seats);
        return at.add((at.x() - 1.5) * .15, 1.6 + PlayerDecorations.balloonHeadGap(currentTurn), (at.z() - 1.5) * .15);
    }

    private static void particles(Particles particles, String name, EffectPoint at, int count, double spread) {
        if (!particles.enabled()) return;
        for (int i = 0; i < count; i++) {
            double ox = (RANDOM.nextDouble() - .5) * spread, oz = (RANDOM.nextDouble() - .5) * spread;
            double vy = name.equals("note") ? RANDOM.nextDouble() : .02 + RANDOM.nextDouble() * .06;
            particles.spawn(name, at.x() + ox, at.y() + RANDOM.nextDouble() * .2, at.z() + oz, ox * .05, vy, oz * .05);
        }
    }

    private class Sink implements Effects {
        private final TableCards cards;
        private final String theme;
        private final long now;
        private final boolean enabled;
        private final Particles particles;

        private Sink(TableCards cards, String theme, long now, boolean enabled, Particles particles) {
            this.cards = cards;
            this.theme = theme;
            this.now = now;
            this.enabled = enabled;
            this.particles = particles;
        }

        @Override
        public void skipSymbol(int rgb) {
            if (enabled) animations.add(TableEffectVisuals.skipSign(now, rgb));
        }

        @Override
        public void skipSigns() {
            if (enabled) for (int seat : cards.effects().skipped())
                animations.add(TableEffectVisuals.skip(now, EffectPoint.head(seat, cards.hands().seats(), 1.5)));
        }

        @Override
        public void reverse(int rgb) {
            if (enabled) animations.add(TableEffectVisuals.reverse(now, rgb, cards.hands().reverse()));
        }

        @Override
        public void pillar(boolean blocks) {
            if (!enabled) return;
            EffectPoint direction = new EffectPoint(0, 0, 1);
            for (Player player : cards.effects().players())
                if (player.id().equals(cards.owner())) {
                    EffectPoint at = EffectPoint.seat(player.seat(), cards.hands().seats());
                    direction = new EffectPoint(at.x() - 1.5, 0, at.z() - 1.5);
                    break;
                }
            animations.add(TableEffectVisuals.pillar(now, cards.currentColor(), blocks, direction, cards.effects().colors()));
        }

        @Override
        public void slabs(int count, int rgb) {
            if (!enabled) return;
            int seat = cards.effects().victimSeat();
            EffectPoint victim = seat < 0 ? null : EffectPoint.seat(seat, cards.hands().seats()).add(0, .4, 0);
            animations.add(TableEffectVisuals.draw(now, rgb, count, victim));
        }

        @Override
        public void text(String text, int rgb, EffectPoint at, long delay, int duration) {
            if (enabled) animations.add(TableEffectVisuals.plus(now + delay, duration, at, rgb, text));
        }

        @Override
        public void symbol(CardFace face, EffectPoint at, long delay) {
            if (enabled) animations.add(TableEffectVisuals.symbol(now + delay, at, face, theme));
        }

        @Override
        public void roulette() {
            if (enabled) animations.add(TableEffectVisuals.roulette(now));
        }

        @Override
        public void coin(EffectPoint at) {
            if (enabled) animations.add(TableEffectVisuals.coin(now, at));
        }

        @Override
        public void burst(EffectPoint at, int rgb, long delay) {
            if (enabled) animations.add(TableEffectVisuals.burst(now + delay, at, rgb));
        }

        @Override
        public void particles(String name, int count, double spread) {
            if (enabled) TableFx.particles(particles, name, new EffectPoint(1.5, 1.05, 1.5), count, spread);
        }

        @Override
        public void custom(EffectPoint at, long delay, int duration, Renderer renderer, Context context) {
            if (enabled) animations.add(TableEffectVisuals.custom(now + delay, duration, at, renderer, context));
        }
    }

    private EffectMesh directionRing() {
        EffectMesh.Builder mesh = new EffectMesh.Builder();
        VertexSink out = mesh.vertices("minopp:textures/fx/direction.png", false);
        double angle = Math.toRadians(ringAngle), c = Math.cos(angle), s = Math.sin(angle);
        int color = (int) (Math.min(1, .85f + (ringSpeed - 1) * .05f) * 255) << 24 | 0xFFFFFF;
        ringVertex(out, -.5, -.5, previous.hands().reverse() ? 1 : 0, 1, c, s, color);
        ringVertex(out, .5, -.5, previous.hands().reverse() ? 0 : 1, 1, c, s, color);
        ringVertex(out, .5, .5, previous.hands().reverse() ? 0 : 1, 0, c, s, color);
        ringVertex(out, -.5, .5, previous.hands().reverse() ? 1 : 0, 0, c, s, color);
        return mesh.build();
    }

    private static void ringVertex(VertexSink out, double x, double y, float u, float v, double c, double s, int color) {
        out.vertex((float) (1.5 + (c * x - s * y) * 1.75), .945f,
                (float) (1.5 + (-s * x - c * y) * 1.75), u, v, color);
    }
}
