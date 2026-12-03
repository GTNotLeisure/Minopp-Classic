package com.hfstudio.minopp.effect;

import java.util.UUID;

public record PlayerGlowEffectEvent(UUID player, int ticks) implements EffectEvent {
}
