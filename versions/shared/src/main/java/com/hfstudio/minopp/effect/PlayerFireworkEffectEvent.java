package com.hfstudio.minopp.effect;

import java.util.UUID;

public record PlayerFireworkEffectEvent(int delay, UUID player) implements EffectEvent {
    @Override
    public Type<PlayerFireworkEffectEvent> type() {
        return EffectEvents.PLAYER_FIREWORK;
    }

    @Override
    public int timeOffset() {
        return delay;
    }

    @Override
    public void encode(EffectBuffer buffer) {
        buffer.writeInt(delay);
        buffer.writeUUID(player);
    }

    public static PlayerFireworkEffectEvent decode(EffectBuffer buffer) {
        return new PlayerFireworkEffectEvent(buffer.readInt(), buffer.readUUID());
    }

    @Override
    public void summonClient(ClientContext context) {
        context.firework(player);
    }
}
