package com.hfstudio.minopp.effect;

import java.util.UUID;

public record PlayerGlowEffectEvent(UUID player, int ticks) implements EffectEvent {
    @Override
    public Type<PlayerGlowEffectEvent> type() {
        return EffectEvents.PLAYER_GLOW;
    }

    @Override
    public void encode(EffectBuffer buffer) {
        buffer.writeUUID(player);
        buffer.writeInt(ticks);
    }

    public static PlayerGlowEffectEvent decode(EffectBuffer buffer) {
        return new PlayerGlowEffectEvent(buffer.readUUID(), buffer.readInt());
    }

    @Override
    public void summonClient(ClientContext context) {
        context.glow(player, ticks);
    }
}
