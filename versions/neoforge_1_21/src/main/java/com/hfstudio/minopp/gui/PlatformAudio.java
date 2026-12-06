package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.effect.SoundBank.Sound;
import com.hfstudio.minopp.effect.SoundNames;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public class PlatformAudio {
    private PlatformAudio() {
    }

    public static void ui(String name, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(
                SettingsResources.id(SoundNames.modern(name))), pitch, volume));
    }

    public static void preview(String name, float pitch, float volume) {
        Minecraft mc = Minecraft.getInstance();
        SoundSource category = SoundSource.valueOf(SoundNames.category(name));
        if (mc.player == null) {
            mc.getSoundManager().play(new SimpleSoundInstance(SettingsResources.id(SoundNames.modern(name)),
                    category, .25f, pitch, SoundInstance.createUnseededRandom(), false, 0,
                    SoundInstance.Attenuation.NONE, 0, 0, 0, true));
            return;
        }
        SoundEvent sound = SoundEvent.createVariableRangeEvent(SettingsResources.id(SoundNames.modern(name)));
        mc.getSoundManager().play(new SimpleSoundInstance(sound, category, volume, pitch,
                SoundInstance.createUnseededRandom(), mc.player.getX(), mc.player.getY(), mc.player.getZ()));
    }

    public static void play(Sound sound, BlockPos pos) {
        world(sound.name(), pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, sound.volume(), sound.pitch());
    }

    public static void world(String name, double x, double y, double z, float volume, float pitch) {
        Minecraft.getInstance().level.playLocalSound(x, y, z,
                SoundEvent.createVariableRangeEvent(SettingsResources.id(SoundNames.modern(name))),
                SoundSource.valueOf(SoundNames.category(name)), volume, pitch, false);
    }
}
