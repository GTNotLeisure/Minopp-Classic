package com.hfstudio.minopp.effect;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

public interface EffectEvent {
    Type<? extends EffectEvent> type();

    void encode(EffectBuffer buffer);

    default int timeOffset() {
        return 0;
    }

    default Optional<UUID> recipient() {
        return Optional.empty();
    }

    default void summonClient(ClientContext context) {
    }

    default void summonServer(ServerContext context) {
    }

    public record Type<T extends EffectEvent>(String id, Function<EffectBuffer, T> decoder) {
        public Type {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(decoder, "decoder");
            if (id.isBlank()) throw new IllegalArgumentException("Effect id cannot be blank");
        }
    }

    public interface ClientContext {
        void sound(String name, float volume, float pitch);

        void glow(UUID player, int ticks);

        void firework(UUID player);

        void seatAction();
    }

    public interface ServerContext {
        void reward(UUID player);

        void damage(UUID source, UUID target, int amount);
    }
}
