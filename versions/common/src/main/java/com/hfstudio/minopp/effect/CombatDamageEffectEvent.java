package com.hfstudio.minopp.effect;

import java.util.UUID;

public record CombatDamageEffectEvent(UUID source, UUID target, int amount) implements EffectEvent {
}
