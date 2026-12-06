package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

import com.hfstudio.minopp.util.Mth;

import java.util.function.IntPredicate;

public class HandLayout {
    public enum Mode {
        HUD, HAND, PREVIEW
    }

    public record Frame(float partialTicks, double zoomProgress, int handSize) {
    }

    public record Entry(int index, float x, float y, float width, float height, float angle) {
        public boolean contains(double mouseX, double mouseY) {
            double dx = mouseX - x, dy = mouseY - y;
            double radians = Math.toRadians(angle);
            return Math.abs(dx * Math.cos(radians) + dy * Math.sin(radians)) <= width / 2
                    && Math.abs(dy * Math.cos(radians) - dx * Math.sin(radians)) <= height / 2;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private int total, selected, start, rowStart, stackStart, pageSize;
    private float left, right, top;
    private long game, lastNanos;
    private List<Integer> cards = List.of();
    private final Map<Integer, Float> lifts = new HashMap<>();
    private final Set<Integer> visibleCards = new HashSet<>();
    private final Map<Integer, Float> horizontal = new HashMap<>();
    private float ease, raise;
    private boolean interactive;
    private IntPredicate playable = index -> false;

    public void cards(long game, List<Integer> identities) {
        if (this.game == game && cards.equals(identities)) return;
        if (this.game != game) {
            this.game = game;
            lifts.clear();
            horizontal.clear();
            raise = 0;
        }
        cards = List.copyOf(identities);
        total = cards.size();
        select(selected);
        Set<Integer> retained = Set.copyOf(cards);
        lifts.keySet().retainAll(retained);
        horizontal.keySet().retainAll(retained);
    }

    private int identity(int index) {
        return cards.size() == total ? cards.get(index) : index;
    }

    public List<Entry> entries() {
        return entries;
    }

    public int selected() {
        return selected;
    }

    public void select(int index) {
        selected = total == 0 ? 0 : Math.floorMod(index, total);
    }

    public void turnCarousel(int direction) {
        rowStart += direction;
        stackStart += direction;
    }

    public void turn(int direction) {
        turnCarousel(direction);
        select(selected + direction);
    }

    public int pageSize() {
        return pageSize;
    }

    public float left() {
        return left;
    }

    public float right() {
        return right;
    }

    public int turnNoticeTop(int height, boolean vertical) {
        int rowTop = vertical || entries.isEmpty() ? height - 72 : Math.round(top);
        return Math.max(28, rowTop - 28);
    }

    public float top() {
        return top;
    }

    public int hit(double x, double y) {
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry entry = entries.get(i);
            if (entry.contains(x, y)) return entry.index();
        }
        return -1;
    }

    public static int cardWidth(int width, int handScale) {
        return Math.round(Math.max(40, Math.min(60, width / 9)) * Math.max(.7f, handScale / 100f));
    }

    public static int previewHeight(int width, int handScale) {
        return Math.min(64, Math.round(cardWidth(width, handScale) * 8.9f / 5.6f / 2) + 28);
    }

    public void arrange(int width, int height, int count, int handScale, boolean vertical, boolean preview) {
        arrange(width, height, count, handScale, vertical, preview, index -> false);
    }

    public void arrange(int width, int height, int count, int handScale, boolean vertical, boolean preview,
                        IntPredicate playable) {
        arrange(width, height, count, handScale, vertical, preview ? Mode.PREVIEW : Mode.HAND, playable);
    }

    public void arrange(int width, int height, int count, int handScale, boolean vertical, Mode mode,
                        IntPredicate playable) {
        arrange(width, height, count, handScale, vertical, mode, playable, new Frame(1, 1, count));
    }

    public void arrange(int width, int height, int count, int handScale, boolean vertical, Mode mode,
                        IntPredicate playable, Frame frame) {
        boolean preview = mode == Mode.PREVIEW;
        interactive = mode == Mode.HAND;
        this.playable = playable;
        if (!vertical) {
            long now = System.nanoTime();
            float dt = Math.min(.1f, (now - lastNanos) / 1e9f);
            lastNanos = now;
            ease = 1 - (float) Math.exp(-dt * 14);
            if (preview) raise = 0;
            else raise += ((interactive ? 1 : 0) - raise) * ease;
        }
        entries.clear();
        total = count;
        select(selected);
        left = top = Float.MAX_VALUE;
        right = -Float.MAX_VALUE;
        if (count == 0) {
            pageSize = 0;
            return;
        }
        int cardWidth = cardWidth(width, handScale);
        int fitWidth = Math.max(cardWidth, Math.min(width - (preview ? 24 : 150), (int) (width * (preview ? .9 : .62))));
        int fit = vertical ? 24 : Math.max(3, (int) ((fitWidth - cardWidth) / (cardWidth * .34f)) + 1);
        pageSize = Math.min(count, fit);
        start = vertical ? stackStart : rowStart;
        if (count <= fit) start = 0;
        else {
            start = Math.floorMod(start, count);
            int distance = Math.floorMod(selected - start, count);
            if (distance >= fit) {
                int ahead = distance - fit + 1, behind = count - distance;
                start = ahead <= behind ? Math.floorMod(selected - fit + 1, count) : selected;
            }
            if (vertical) stackStart = start;
            else rowStart = start;
        }
        if (vertical) arrangeVertical(width, height, frame);
        else arrangeFan(width, height, cardWidth, fitWidth);
    }

    private void add(Entry entry) {
        entries.add(entry);
        left = Math.min(left, entry.x() - entry.width() / 2);
        right = Math.max(right, entry.x() + entry.width() / 2);
        top = Math.min(top, entry.y() - entry.height() / 2);
    }

    public float popScale(int index) {
        if (index != selected) return 1;
        float lift = lifts.getOrDefault(identity(index), 0f);
        return 1 + .12f * Math.max(0, Math.min(1, lift / 26));
    }

    private void arrangeFan(int width, int height, int cardWidth, int fitWidth) {
        visibleCards.clear();
        for (int i = 0; i < pageSize; i++) visibleCards.add(identity(Math.floorMod(start + i, total)));
        lifts.keySet().retainAll(visibleCards);
        int cardHeight = Math.round(cardWidth * 8.9f / 5.6f);
        float radius = cardHeight * 4.2f;
        float step = pageSize <= 1 ? 0 : Math.min(cardWidth * .62f, (fitWidth - cardWidth) / (float) (pageSize - 1));
        float angleStep = pageSize <= 1 ? 0 : Math.min(step / radius, (float) Math.toRadians(40) / (pageSize - 1));
        float rest = height + cardHeight * .12f, up = height - cardHeight * .5f - 8;
        float centerY = rest + (up - rest) * raise + radius;
        Entry raised = null;
        for (int i = 0; i < pageSize; i++) {
            int index = Math.floorMod(start + i, total);
            boolean chosen = index == selected;
            float angle = (i - (pageSize - 1) / 2f) * angleStep;
            int id = identity(index);
            float target = chosen ? interactive ? 26 : 10 : playable.test(index) ? 5 : 0;
            float lift = lifts.getOrDefault(id, 0f);
            lift += (target - lift) * ease;
            lifts.put(id, lift);
            float r = radius + lift;
            Entry entry = new Entry(index, width / 2f + (float) Math.sin(angle) * r,
                    centerY - (float) Math.cos(angle) * r, cardWidth, cardHeight,
                    (float) Math.toDegrees(angle));
            if (chosen) raised = entry;
            else add(entry);
        }
        if (raised != null) add(raised);
    }

    private void arrangeVertical(int width, int height, Frame frame) {
        int cardWidth = (int) (100.0 * Mth.lerp(frame.zoomProgress(), .93, 1.0));
        int cardHeight = (int) (cardWidth * 8.9 / 5.6);
        int spacing = frame.handSize() > 20 ? 12 : 20;
        int selectedPosition = Math.floorMod(selected - start, total);
        int selectedY = height - (cardHeight / 2 + spacing * (pageSize - selectedPosition));
        int offset = Math.max(0, 20 - selectedY);
        Random random = new Random(pageSize);
        Entry raised = null;
        for (int i = 0; i < pageSize; i++) {
            int index = Math.floorMod(start + i, total);
            int id = identity(index);
            int target = (index == selected ? -30 : 0) + random.nextInt(7) - 3;
            float xOffset = horizontal.getOrDefault(id, cardWidth + 10f);
            float x = width - 10 - cardWidth + (int) xOffset;
            horizontal.put(id, (float) Mth.lerp(8 * .05 * frame.partialTicks(), xOffset, target));
            int y = height - (cardHeight / 2 + spacing * (pageSize - i)) + offset;
            Entry entry = new Entry(index, x + cardWidth / 2f, y + cardHeight / 2f, cardWidth, cardHeight, 0);
            if (index == selected) raised = entry;
            else add(entry);
        }
        if (raised != null) add(raised);
    }

    public void resetStackAnimation() {
        horizontal.clear();
    }

    public void clear() {
        entries.clear();
        lifts.clear();
        visibleCards.clear();
        resetStackAnimation();
        cards = List.of();
        total = selected = start = rowStart = stackStart = pageSize = 0;
        lastNanos = game = 0;
        raise = 0;
        ease = 0;
        interactive = false;
        playable = index -> false;
    }
}
