package com.hfstudio.minopp.effect;

import java.util.UUID;

public record GrantRewardEffectEvent(UUID player) implements EffectEvent {
}
