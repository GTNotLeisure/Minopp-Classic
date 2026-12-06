package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.render.TableHands.Hand;

public class TableHandMotion {
    public static final long DURATION_MS = 1200;

    public record Point(float x, float y, float z) {
    }

    public record Flight(Point from, Point to, int count, List<CardFace> backs, boolean dark, long since) {
        public Flight {
            backs = List.copyOf(backs);
        }
    }

    public record Pose(float x, float y, float z, float angle, int layer, CardFace back, boolean dark) {
    }

    private TableCards previous;
    private final List<Flight> flights = new ArrayList<>();
    private static final Point DECK = new Point(.5f, .94f, .5f);
    private static final Point CENTER = new Point(1.5f, .94f, 1.5f);

    public void update(TableCards cards, long now) {
        if (!cards.active() || previous == null || previous.game() != cards.game()) {
            flights.clear();
            previous = cards;
            return;
        }
        TableHands before = previous.hands(), after = cards.hands();
        if (after.move() != before.move()) {
            List<Hand> active = after.players().stream().filter(Hand::active).toList();
            switch (after.kind()) {
                case 0 -> {
                    int size = active.size();
                    for (int i = 0; i < size; i++) {
                        Hand from = active.get(i), to = active.get((i + (after.reverse() ? size - 1 : 1)) % size);
                        add(seat(from, after), seat(to, after), 5, to.backs(), cards.dark(), now);
                    }
                }
                case 7 -> {
                    Hand from = after.players().stream().filter(hand -> hand.player().equals(after.from())).findFirst().orElse(null);
                    Hand to = after.players().stream().filter(hand -> hand.player().equals(after.to())).findFirst().orElse(null);
                    if (from != null && to != null) {
                        add(seat(from, after), seat(to, after), to.count(), to.backs(), cards.dark(), now);
                        add(seat(to, after), seat(from, after), from.count(), from.backs(), cards.dark(), now);
                    }
                }
                case 1 -> {
                    for (Hand hand : active) add(seat(hand, after), CENTER, 4, hand.backs(), cards.dark(), now);
                }
                default -> {
                }
            }
        } else {
            for (Hand hand : after.players()) {
                if (hand.player().equals(cards.lastPlayedBy())) continue;
                Hand old = before.players().stream().filter(value -> value.player().equals(hand.player())).findFirst().orElse(null);
                int gained = hand.count() - (old == null ? 0 : old.count());
                if (gained > 0) {
                    List<CardFace> backs = hand.backs().subList(Math.max(0, hand.backs().size() - gained), hand.backs().size());
                    add(DECK, seat(hand, after), gained, backs, cards.dark(), now);
                }
            }
        }
        previous = cards;
        expire(now);
    }

    private void add(Point from, Point to, int count, List<CardFace> backs, boolean dark, long now) {
        flights.add(new Flight(from, to, Math.max(1, Math.min(count, 10)),
                backs.subList(Math.max(0, backs.size() - 10), backs.size()), dark, now));
    }

    private void expire(long now) {
        flights.removeIf(flight -> (now - flight.since()) / 1200f >= 1 + (flight.count() - 1) * .08f);
    }

    public List<Pose> poses(long now) {
        expire(now);
        List<Pose> result = new ArrayList<>();
        for (Flight flight : flights) {
            float angle = (float) Math.atan2(flight.to().z() - flight.from().z(), flight.to().x() - flight.from().x());
            for (int i = 0; i < flight.count(); i++) {
                float t = Math.max(0, Math.min(1, (now - flight.since()) / 1200f - i * .08f));
                t = t < .5f ? 2 * t * t : 1 - (-2 * t + 2) * (-2 * t + 2) / 2;
                result.add(new Pose(lerp(flight.from().x(), flight.to().x(), t),
                        lerp(flight.from().y(), flight.to().y(), t) + (float) Math.sin(t * Math.PI) * .5f,
                        lerp(flight.from().z(), flight.to().z(), t), angle, i,
                        flight.backs().isEmpty() ? null : visibleBack(flight.backs().get(i % flight.backs().size())), flight.dark()));
            }
        }
        return result;
    }

    private static CardFace visibleBack(CardFace face) {
        return face.isHidden() ? null : face;
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }

    private static Point seat(Hand hand, TableHands hands) {
        double angle = hand.seat() * Math.PI * 2 / Math.max(1, hands.seats());
        double x = Math.sin(angle), z = -Math.cos(angle), scale = 1.5 / Math.max(Math.abs(x), Math.abs(z));
        return new Point((float) (1.5 + x * scale), .94f, (float) (1.5 + z * scale));
    }
}
