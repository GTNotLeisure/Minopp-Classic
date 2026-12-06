package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.hfstudio.minopp.game.Card;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;

public class HandMotion {
    public record Pose(CardFace front, CardFace back, String theme, float x, float y, float width, float height,
                       float angle, float scaleX, float scaleY, float shear, float alpha, float fade,
                       boolean showBack) {
    }

    public record Pulse(float x, float y, float inner, float outer, int color) {
    }

    public record Flight(Pose card, Pulse pulse) {
    }

    private record Departure(CardFace face, String theme, HandLayout.Entry from, long since) {
    }

    private record Ghost(CardFace face, CardFace back, String theme, long since, float offset) {
    }

    private final Map<Integer, HandLayout.Entry> last = new HashMap<>();
    private final Map<Integer, Long> incoming = new HashMap<>();
    private final Map<Integer, Card> current = new HashMap<>();
    private final List<Departure> departures = new ArrayList<>();
    private final List<Ghost> ghosts = new ArrayList<>();
    private long game;
    private UUID player;
    private int debugSequence;

    public void update(CardGame game, CardPlayer me, String theme, long now) {
        if (me == null) {
            clear();
            return;
        }
        if (this.game != game.id || !me.uuid.equals(player)) {
            clear();
            this.game = game.id;
            player = me.uuid;
            debugSequence = game.debugDrawSeq;
            for (Card card : me.hand) {
                current.put(card.uid, card);
            }
            return;
        }
        Set<Integer> present = new HashSet<>();
        List<Card> fresh = new ArrayList<>();
        for (Card card : me.hand) {
            present.add(card.uid);
            if (!current.containsKey(card.uid)) fresh.add(card);
        }
        if (game.topCard != null && current.containsKey(game.topCard.uid) && !present.contains(game.topCard.uid)) {
            HandLayout.Entry from = last.get(game.topCard.uid);
            if (from != null) departures.add(new Departure(game.topFace(), theme, from, now));
        }
        fresh.sort((first, second) -> first.compareTo(second, game.darkSide));
        if (fresh.size() <= 8 && !game.isDebugger(me))
            for (int i = 0; i < fresh.size(); i++) incoming.put(fresh.get(i).uid, now + 140L * i);
        if (game.debug && game.isDebugger(me) && game.debugDrawSeq != debugSequence) {
            int count = Math.min(game.debugDrawn.size(), Math.max(0, game.debugDrawSeq - debugSequence));
            for (int i = 0; i < count; i++) {
                Card card = game.debugDrawn.get(game.debugDrawn.size() - count + i);
                ghosts.add(new Ghost(game.face(card), card.backFace(game.darkSide), theme, now + 120L * i,
                        i - (count - 1) / 2f));
            }
        }
        debugSequence = game.debugDrawSeq;
        current.clear();
        for (Card card : me.hand) current.put(card.uid, card);
        incoming.keySet().retainAll(present);
    }

    public void advance(long now) {
        incoming.values().removeIf(since -> now - since > 1000);
        departures.removeIf(flight -> now - flight.since() > 600);
        ghosts.removeIf(ghost -> now - ghost.since() > 1000);
    }

    public boolean arriving(int uid) {
        return incoming.containsKey(uid);
    }

    public void remember(HandLayout layout, List<Card> cards, float originX, float cardWidth, float cardHeight) {
        last.clear();
        for (HandLayout.Entry entry : layout.entries())
            last.put(cards.get(entry.index()).uid,
                    new HandLayout.Entry(entry.index(), entry.x() + originX, entry.y(), cardWidth, cardHeight, entry.angle()));
    }

    public List<Pose> poses(CardGame game, HandLayout layout, List<Card> cards, String theme,
                            int width, int height, float originX, float cardWidth, float cardHeight,
                            float deckX, float deckY, long now) {
        if (departures.isEmpty() && incoming.isEmpty() && ghosts.isEmpty()) return List.of();
        List<Pose> result = new ArrayList<>();
        for (Flight flight : flights(width, height, now)) if (flight.card() != null) result.add(flight.card());
        result.addAll(arrivalPoses(game, layout, cards, theme, width, height, originX, cardWidth, cardHeight, deckX, deckY, now));
        addGhosts(result, width, height, cardWidth, cardHeight, deckX, deckY, now);
        return result;
    }

    public List<Flight> flights(int width, int height, long now) {
        if (departures.isEmpty()) return List.of();
        List<Flight> result = new ArrayList<>(departures.size());
        for (Departure flight : departures)
            result.add(new Flight(departurePose(flight, width, height, now), departurePulse(flight, width, height, now)));
        return result;
    }

    private Pose departurePose(Departure flight, int width, int height, long now) {
        float targetX = width * .5f, targetY = height * .36f;
        float raw = (now - flight.since()) / 380f;
        float k = easeOut(raw);
        HandLayout.Entry from = flight.from();
        float alpha = raw < .7f ? 1 : Math.max(0, 1 - (raw - .7f) / .5f);
        if (alpha <= .01f) return null;
        float scale = 1 - .25f * k;
        return new Pose(flight.face(), null, flight.theme(), from.x() + (targetX - from.x()) * k,
                from.y() + (targetY - from.y()) * k - (float) Math.sin(k * Math.PI) * 24,
                from.width(), from.height(), from.angle() * (1 - k) + k * 8,
                scale, scale, 0, alpha, 1, false);
    }

    private Pulse departurePulse(Departure flight, int width, int height, long now) {
        float raw = (now - flight.since()) / 380f;
        if (raw <= .6f) return null;
        float k = Math.min(1, (raw - .6f) / .6f);
        float radius = 20 + k * 46;
        return new Pulse(width * .5f, height * .36f, radius - 3, radius,
                (int) ((1 - k) * 200) << 24 | 0xFFE070);
    }

    public List<Pose> arrivalPoses(CardGame game, HandLayout layout, List<Card> cards, String theme,
                                   int width, int height, float originX, float cardWidth, float cardHeight,
                                   float deckX, float deckY, long now) {
        if (incoming.isEmpty()) return List.of();
        List<Pose> result = new ArrayList<>();
        for (HandLayout.Entry entry : layout.entries()) {
            Card card = cards.get(entry.index());
            Long since = incoming.get(card.uid);
            if (since != null) {
                card = current.get(card.uid);
                addDraw(result, game.face(card), card.backFace(game.darkSide), theme, entry.x() + originX, entry.y(),
                        entry.angle(), cardWidth, cardHeight, (now - since) / 1000f,
                        width, height, deckX, deckY, false);
            }
        }
        return result;
    }

    public List<Pose> debugPoses(int width, int height, float cardWidth, float cardHeight, float deckX, float deckY, long now) {
        List<Pose> result = new ArrayList<>();
        addGhosts(result, width, height, cardWidth, cardHeight, deckX, deckY, now);
        return result;
    }

    private void addGhosts(List<Pose> result, int width, int height, float cardWidth, float cardHeight, float deckX, float deckY, long now) {
        for (Ghost ghost : ghosts)
            addDraw(result, ghost.face(), ghost.back(), ghost.theme(),
                    width * .5f + ghost.offset() * cardWidth * .7f, height - cardHeight * .75f,
                    (float) Math.toDegrees(ghost.offset() * .1f), cardWidth, cardHeight,
                    (now - ghost.since()) / 1000f, width, height, deckX, deckY, true);
    }

    public List<Pulse> pulses(int width, int height, long now) {
        if (departures.isEmpty()) return List.of();
        List<Pulse> result = new ArrayList<>();
        for (Departure flight : departures) {
            Pulse pulse = departurePulse(flight, width, height, now);
            if (pulse != null) result.add(pulse);
        }
        return result;
    }

    private static void addDraw(List<Pose> result, CardFace front, CardFace back, String theme,
                                float sx, float sy, float angle, float width, float height, float u,
                                int screenWidth, int screenHeight, float deckX, float deckY, boolean dissolve) {
        if (u < 0 || u >= 1) return;
        float mx = screenWidth * .5f, my = screenHeight * .42f;
        float x, y, scale, rotation, fade = 1;
        if (u < .45f) {
            float k = easeOut(u / .45f);
            x = deckX + (mx - deckX) * k;
            y = deckY + (my - deckY) * k - (float) Math.sin(k * Math.PI) * 30;
            scale = .4f + .75f * k;
            rotation = (float) Math.toDegrees((1 - k) * -.9f);
        } else if (u < .6f) {
            x = mx;
            y = my;
            scale = 1.15f;
            rotation = 0;
        } else {
            float k = (u - .6f) / .4f;
            k = k < .5f ? 4 * k * k * k : 1 - (float) Math.pow(-2 * k + 2, 3) / 2;
            x = mx + (sx - mx) * k;
            y = my + (sy - my) * k;
            scale = 1.15f - .15f * k;
            rotation = angle * k;
            if (dissolve) {
                scale *= 1 - k;
                fade = 1 - k;
            }
        }
        float flip = Math.min(1, u / .5f);
        float turn = (float) Math.abs(Math.cos(flip * Math.PI));
        float bend = (float) Math.sin(flip * Math.PI) * .35f;
        if (scale > .02f) result.add(new Pose(front, back, theme, x, y, width, height, rotation,
                scale * Math.max(.05f, turn), scale, bend, 1, fade, flip < .5f));
    }

    private static float easeOut(float t) {
        float u = 1 - Math.max(0, Math.min(1, t));
        return 1 - u * u * u;
    }

    public void clear() {
        last.clear();
        incoming.clear();
        current.clear();
        departures.clear();
        ghosts.clear();
        player = null;
    }
}
