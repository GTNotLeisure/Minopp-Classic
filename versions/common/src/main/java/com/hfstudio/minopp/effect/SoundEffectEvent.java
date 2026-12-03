package com.hfstudio.minopp.effect;

import java.util.Optional;
import java.util.UUID;

public record SoundEffectEvent(int delay, Optional<UUID> player, String sound, float volume,
                               float pitch) implements EffectEvent {

    public SoundEffectEvent(int delay, Optional<UUID> player, String sound) {
        this(delay, player, sound, 1, 1);
    }
}
