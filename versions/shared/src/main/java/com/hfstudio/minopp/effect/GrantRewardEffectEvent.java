package com.hfstudio.minopp.effect;

import java.util.UUID;

public record GrantRewardEffectEvent(UUID player) implements EffectEvent {
    @Override
    public Type<GrantRewardEffectEvent> type() {
        return EffectEvents.GRANT_REWARD;
    }

    @Override
    public void encode(EffectBuffer buffer) {
        buffer.writeUUID(player);
    }

    public static GrantRewardEffectEvent decode(EffectBuffer buffer) {
        return new GrantRewardEffectEvent(buffer.readUUID());
    }

    @Override
    public void summonServer(ServerContext context) {
        context.reward(player);
    }
}
