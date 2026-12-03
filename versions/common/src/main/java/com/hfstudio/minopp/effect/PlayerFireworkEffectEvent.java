package com.hfstudio.minopp.effect;

import java.util.UUID;

public record PlayerFireworkEffectEvent(int delay, UUID player) implements EffectEvent {
}
