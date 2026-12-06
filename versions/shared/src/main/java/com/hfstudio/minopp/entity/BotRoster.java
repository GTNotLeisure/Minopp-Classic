package com.hfstudio.minopp.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class BotRoster<E, C> {
    public record Member(UUID id, int seat, String name) {
    }

    public record Chunk(int x, int z) {
    }

    public record Saved<C>(UUID id, C config, Chunk chunk) {
    }

    public interface Host<E, C> {
        List<Member> members();

        E find(UUID id);

        boolean alive(E entity);

        C config(E entity);

        Chunk chunk(E entity);

        Chunk home(Member member);

        boolean loaded(Chunk chunk);

        E spawn(Member member, C config);

        void remove(E entity);

        void changed();
    }

    private final Host<E, C> host;
    private final Map<UUID, State<E, C>> states = new HashMap<>();

    private static class State<E, C> {
        private E entity;
        private C config;
        private Chunk chunk;
        private long retryAt;
    }

    public BotRoster(Host<E, C> host) {
        this.host = host;
    }

    public void tick(long now) {
        List<Member> members = host.members();
        Set<UUID> present = new HashSet<>();
        for (Member member : members) present.add(member.id());
        Iterator<Map.Entry<UUID, State<E, C>>> entries = states.entrySet().iterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            if (present.contains(entry.getKey())) continue;
            if (entry.getValue().entity != null) host.remove(entry.getValue().entity);
            entries.remove();
            host.changed();
        }
        for (Member member : members) {
            State<E, C> state = states.computeIfAbsent(member.id(), key -> {
                State<E, C> added = new State<>();
                added.chunk = host.home(member);
                return added;
            });
            E found = host.find(member.id());
            if (state.entity != null && (!host.alive(state.entity) || state.entity != found)) {
                capture(state);
                state.entity = null;
            }
            if (found != null && host.alive(found)) {
                state.entity = found;
                if (now % 20 == 0 || state.config == null) capture(state);
                continue;
            }
            if (now < state.retryAt) continue;
            state.retryAt = now + 20;
            if (!host.loaded(state.chunk) || !host.loaded(host.home(member))) continue;
            state.entity = host.spawn(member, state.config);
            if (state.entity != null) capture(state);
        }
    }

    private void capture(State<E, C> state) {
        C config = host.config(state.entity);
        Chunk chunk = host.chunk(state.entity);
        if (!Objects.equals(config, state.config) || !chunk.equals(state.chunk)) {
            state.config = config;
            state.chunk = chunk;
            host.changed();
        }
    }

    public List<Saved<C>> snapshot() {
        List<Saved<C>> saved = new ArrayList<>();
        for (Member member : host.members()) {
            State<E, C> state = states.computeIfAbsent(member.id(), key -> {
                State<E, C> added = new State<>();
                added.chunk = host.home(member);
                return added;
            });
            E previous = state.entity;
            if (previous != null) capture(state);
            E found = host.find(member.id());
            state.entity = found != null && host.alive(found) ? found : null;
            if (state.entity != null && state.entity != previous) capture(state);
            saved.add(new Saved<>(member.id(), state.config, state.chunk));
        }
        return saved;
    }

    public void restore(List<Saved<C>> saved) {
        states.clear();
        for (Saved<C> row : saved) {
            State<E, C> state = new State<>();
            state.config = row.config();
            state.chunk = row.chunk();
            states.put(row.id(), state);
        }
    }

    public void dispose() {
        for (State<E, C> state : states.values()) if (state.entity != null) host.remove(state.entity);
        states.clear();
    }
}
