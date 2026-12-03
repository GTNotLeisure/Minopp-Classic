package com.hfstudio.minopp.effect;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.util.ResourceLocation;

public record SoundEffectEvent(int delay, Optional<UUID> player, ResourceLocation sound, float volume,
                               float pitch) implements EffectEvent {
    public SoundEffectEvent(int delay, Optional<UUID> player, ResourceLocation sound) {
        this(delay, player, sound, 1, 1);
    }
}
