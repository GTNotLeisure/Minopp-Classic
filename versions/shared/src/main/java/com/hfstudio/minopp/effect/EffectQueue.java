package com.hfstudio.minopp.effect;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;
import java.util.function.Consumer;

public class EffectQueue {
    public record Entry(long origin, EffectEvent event, boolean participant, long due, long sequence) {
    }

    private final PriorityQueue<Entry> pending = new PriorityQueue<>(Comparator.comparingLong(Entry::due).thenComparingLong(Entry::sequence));
    private final Map<UUID, Integer> glows = new HashMap<>();
    private long sequence;

    public void add(long origin, List<EffectEvent> events, UUID self, boolean participant, long now) {
        for (EffectEvent event : events) {
            if (event.recipient().isEmpty() || event.recipient().get().equals(self))
                pending.add(new Entry(origin, event, participant, now + event.timeOffset(), sequence++));
        }
    }

    public void glow(UUID player, int ticks) {
        glows.put(player, ticks);
    }

    public void tick(long now, Consumer<Entry> apply, Consumer<UUID> glow) {
        while (!pending.isEmpty() && pending.peek().due() <= now) apply.accept(pending.remove());
        var iterator = glows.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            int remaining = entry.getValue() - 1;
            if (remaining <= 0) iterator.remove();
            else {
                entry.setValue(remaining);
                glow.accept(entry.getKey());
            }
        }
    }

    public void clear() {
        pending.clear();
        glows.clear();
        sequence = 0;
    }
}
