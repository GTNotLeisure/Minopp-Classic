package com.hfstudio.minopp.effect;

import java.util.Optional;
import java.util.UUID;

public record SoundEffectEvent(int delay, Optional<UUID> player, String sound, float volume,
                               float pitch) implements EffectEvent {
    public SoundEffectEvent(int delay, Optional<UUID> player, String sound) {
        this(delay, player, sound, 1, 1);
    }

    @Override
    public Type<SoundEffectEvent> type() {
        return EffectEvents.SOUND;
    }

    @Override
    public int timeOffset() {
        return delay;
    }

    @Override
    public Optional<UUID> recipient() {
        return player;
    }

    @Override
    public void encode(EffectBuffer buffer) {
        buffer.writeInt(delay);
        buffer.writeBoolean(player.isPresent());
        player.ifPresent(buffer::writeUUID);
        buffer.writeString(sound);
        buffer.writeFloat(volume);
        buffer.writeFloat(pitch);
    }

    public static SoundEffectEvent decode(EffectBuffer buffer) {
        int delay = buffer.readInt();
        Optional<UUID> player = buffer.readBoolean() ? Optional.of(buffer.readUUID()) : Optional.empty();
        return new SoundEffectEvent(delay, player, buffer.readString(), buffer.readFloat(), buffer.readFloat());
    }

    @Override
    public void summonClient(ClientContext context) {
        context.sound(sound, volume, pitch);
    }
}
