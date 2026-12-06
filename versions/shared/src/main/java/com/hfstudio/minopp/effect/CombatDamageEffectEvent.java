package com.hfstudio.minopp.effect;

import java.util.UUID;
import java.util.Objects;

public record CombatDamageEffectEvent(UUID source, UUID target, int amount) implements EffectEvent {
    public CombatDamageEffectEvent {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(target, "target");
        if (amount < 0) throw new IllegalArgumentException("Damage cannot be negative");
    }

    @Override
    public Type<CombatDamageEffectEvent> type() {
        return EffectEvents.COMBAT_DAMAGE;
    }

    @Override
    public void encode(EffectBuffer buffer) {
        buffer.writeUUID(source);
        buffer.writeUUID(target);
        buffer.writeInt(amount);
    }

    public static CombatDamageEffectEvent decode(EffectBuffer buffer) {
        return new CombatDamageEffectEvent(buffer.readUUID(), buffer.readUUID(), buffer.readInt());
    }

    @Override
    public void summonServer(ServerContext context) {
        context.damage(source, target, amount);
    }
}
