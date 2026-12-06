package com.hfstudio.minopp.gui;

import java.util.UUID;

import com.hfstudio.minopp.effect.EffectEvent;
import com.hfstudio.minopp.effect.EffectQueue;
import com.hfstudio.minopp.effect.SoundBank;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class TableEffectClient {
    private static final EffectQueue QUEUE = new EffectQueue();
    private static Level world;

    private TableEffectClient() {
    }

    public record Context(Level level, BlockPos origin, boolean participant,
                          EffectQueue queue) implements EffectEvent.ClientContext {
        @Override
        public void sound(String name, float volume, float pitch) {
            var sound = SoundBank.resolve(name, volume, pitch);
            if (sound != null) PlatformAudio.play(sound, origin);
            if (participant) TurnAttention.LOCAL.pedal();
        }

        @Override
        public void glow(UUID player, int ticks) {
            queue.glow(player, ticks);
        }

        @Override
        public void firework(UUID player) {
            PlatformVisuals.firework(origin.asLong(), player);
        }

        @Override
        public void seatAction() {
            if (participant) PlatformVisuals.closeSeats();
        }
    }

    private static boolean current() {
        Level next = Minecraft.getInstance().level;
        if (world != next) {
            QUEUE.clear();
            world = next;
        }
        return world != null && Minecraft.getInstance().player != null;
    }

    public static void accept(TableEffectList message) {
        if (current() && world.dimension().equals(message.origin().dimension()))
            QUEUE.add(message.origin().pos().asLong(), message.events(), Minecraft.getInstance().player.getUUID(),
                    message.participant(), System.currentTimeMillis());
    }

    public static void tick() {
        if (!current()) return;
        QUEUE.tick(System.currentTimeMillis(), entry -> entry.event().summonClient(
                new Context(world, BlockPos.of(entry.origin()), entry.participant(), QUEUE)), PlatformVisuals::glow);
    }
}
