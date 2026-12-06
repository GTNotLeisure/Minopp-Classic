package com.hfstudio.minopp.render;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardTypes;

public class CardFxRegistry {
    @FunctionalInterface
    public interface CardFx {
        void play(Context context);
    }

    @FunctionalInterface
    public interface Renderer {
        void render(float progress, Context context, EffectFrame frame, EffectScene.Builder scene);
    }

    public interface Effects {
        void skipSymbol(int rgb);

        void skipSigns();

        void reverse(int rgb);

        void pillar(boolean blocks);

        void slabs(int count, int rgb);

        void text(String text, int rgb, EffectPoint at, long delay, int duration);

        void symbol(CardFace face, EffectPoint at, long delay);

        void roulette();

        void coin(EffectPoint at);

        void burst(EffectPoint at, int rgb, long delay);

        void particles(String name, int count, double spread);

        void custom(EffectPoint at, long delay, int duration, Renderer renderer, Context context);
    }

    private record Match(Predicate<CardFace> when, CardFx effect) {
    }

    private static final Map<String, CardFx[]> BY_TYPE = new HashMap<>();
    private static Match[] matches = new Match[0];

    private CardFxRegistry() {
    }

    public static void register(String typeId, CardFx effect) {
        if (!CardTypes.exists(typeId)) throw new IllegalArgumentException("Unknown card type: " + typeId);
        Objects.requireNonNull(effect, "effect");
        CardFx[] previous = BY_TYPE.get(typeId);
        int size = previous == null ? 0 : previous.length;
        CardFx[] next = previous == null ? new CardFx[1] : Arrays.copyOf(previous, size + 1);
        next[size] = effect;
        BY_TYPE.put(typeId, next);
    }

    public static void register(Predicate<CardFace> when, CardFx effect) {
        Match match = new Match(Objects.requireNonNull(when, "when"), Objects.requireNonNull(effect, "effect"));
        Match[] next = Arrays.copyOf(matches, matches.length + 1);
        next[matches.length] = match;
        matches = next;
    }

    public static void dispatch(Context context) {
        CardFx[] effects = BY_TYPE.get(context.face.type().id);
        for (Match match : matches) if (match.when.test(context.face)) match.effect.play(context);
        if (effects != null) for (CardFx effect : effects) effect.play(context);
    }

    public static class Context {
        private final TableCards view;
        private final CardFace face;
        private final long now;
        private final Effects effects;
        private boolean defaultsCancelled;

        public Context(TableCards view, CardFace face, long now, Effects effects) {
            this.view = view;
            this.face = face;
            this.now = now;
            this.effects = effects;
        }

        public TableCards view() {
            return view;
        }

        public CardFace face() {
            return face;
        }

        public long now() {
            return now;
        }

        public void cancelDefaults() {
            defaultsCancelled = true;
        }

        public boolean defaultsCancelled() {
            return defaultsCancelled;
        }

        public int color() {
            return view.currentColor().isWild() ? 0xFFFFFF : view.currentColor().rgb & 0xFFFFFF;
        }

        public EffectPoint pile() {
            return new EffectPoint(1.5, .95, 1.5);
        }

        public EffectPoint head(int seat, double lift) {
            return EffectPoint.head(seat, view.hands().seats(), lift);
        }

        public int victimSeat() {
            return view.effects().victimSeat();
        }

        public void skipSymbol() {
            effects.skipSymbol(color());
        }

        public void skipSignsOverSkipped() {
            effects.skipSigns();
        }

        public void reverseArrows() {
            effects.reverse(color());
        }

        public void colorPillar(boolean blocks) {
            effects.pillar(blocks);
        }

        public void drawCards(int count) {
            effects.slabs(count, color());
        }

        public void bigText(String text, int rgb, EffectPoint at, long delay, int duration) {
            effects.text(text, rgb, at, delay, duration);
        }

        public void symbolPop(EffectPoint at, long delay) {
            effects.symbol(face, at, delay);
        }

        public void roulette() {
            effects.roulette();
        }

        public void coinToss(EffectPoint at) {
            effects.coin(at);
        }

        public void burst(EffectPoint at, int rgb, long delay) {
            effects.burst(at, rgb, delay);
        }

        public void particles(String name, int count, double spread) {
            effects.particles(name, count, spread);
        }

        public void custom(EffectPoint at, long delay, int duration, Renderer renderer) {
            effects.custom(at, delay, duration, renderer, this);
        }
    }
}
