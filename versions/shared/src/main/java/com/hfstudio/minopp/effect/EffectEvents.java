package com.hfstudio.minopp.effect;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class EffectEvents {
    private static final Map<String, EffectEvent.Type<?>> TYPES = new LinkedHashMap<>();
    public static final Map<String, EffectEvent.Type<?>> REGISTRY = Collections.unmodifiableMap(TYPES);
    public static final int EFFECT_RADIUS = 16;
    public static final EffectEvent.Type<SoundEffectEvent> SOUND = register(new EffectEvent.Type<>("minopp:sound", SoundEffectEvent::decode));
    public static final EffectEvent.Type<PlayerFireworkEffectEvent> PLAYER_FIREWORK = register(new EffectEvent.Type<>("minopp:player_firework", PlayerFireworkEffectEvent::decode));
    public static final EffectEvent.Type<PlayerGlowEffectEvent> PLAYER_GLOW = register(new EffectEvent.Type<>("minopp:player_glow", PlayerGlowEffectEvent::decode));
    public static final EffectEvent.Type<GrantRewardEffectEvent> GRANT_REWARD = register(new EffectEvent.Type<>("minopp:grant_reward", GrantRewardEffectEvent::decode));
    public static final EffectEvent.Type<SeatActionTakenEffectEvent> SEAT_ACTION_TAKEN = register(new EffectEvent.Type<>("minopp:seat_action_taken", SeatActionTakenEffectEvent::decode));
    public static final EffectEvent.Type<CombatDamageEffectEvent> COMBAT_DAMAGE = register(new EffectEvent.Type<>("minopp:combat_damage", CombatDamageEffectEvent::decode));

    private EffectEvents() {
    }

    public static <T extends EffectEvent> EffectEvent.Type<T> register(EffectEvent.Type<T> type) {
        Objects.requireNonNull(type, "type");
        if (TYPES.putIfAbsent(type.id(), type) != null)
            throw new IllegalArgumentException("Effect already registered: " + type.id());
        return type;
    }

    public static EffectEvent.Type<?> get(String id) {
        EffectEvent.Type<?> type = TYPES.get(id);
        if (type == null) throw new IllegalArgumentException("Unknown effect type: " + id);
        return type;
    }

    public static EffectEvent read(EffectBuffer buffer) {
        return get(buffer.readString()).decoder().apply(buffer);
    }

    public static void write(EffectEvent event, EffectBuffer buffer) {
        EffectEvent.Type<?> type = event.type();
        if (get(type.id()) != type)
            throw new IllegalArgumentException("Effect type does not match registration: " + type.id());
        buffer.writeString(type.id());
        event.encode(buffer);
    }
}
