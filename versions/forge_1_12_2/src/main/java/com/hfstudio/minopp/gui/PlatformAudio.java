package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.effect.SoundBank.Sound;
import com.hfstudio.minopp.effect.SoundNames;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound.AttenuationType;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;

public class PlatformAudio {
    private PlatformAudio() {
    }

    public static void ui(String name, float pitch, float volume) {
        Minecraft.getMinecraft().getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(SoundNames.legacy(name)),
                SoundCategory.MASTER, volume, pitch, false, 0, AttenuationType.NONE, 0, 0, 0));
    }

    public static void preview(String name, float pitch, float volume) {
        Minecraft mc = Minecraft.getMinecraft();
        SoundCategory category = SoundCategory.valueOf(SoundNames.category(name));
        if (mc.player == null) {
            mc.getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(SoundNames.legacy(name)),
                    category, .25f, pitch, false, 0, AttenuationType.NONE, 0, 0, 0));
            return;
        }
        mc.getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(SoundNames.legacy(name)),
                category, volume, pitch, false, 0, AttenuationType.LINEAR,
                (float) mc.player.posX, (float) mc.player.posY, (float) mc.player.posZ));
    }

    public static void play(Sound sound, BlockPos pos) {
        world(sound.name(), pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, sound.volume(), sound.pitch());
    }

    public static void world(String name, double x, double y, double z, float volume, float pitch) {
        Minecraft.getMinecraft().getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(SoundNames.legacy(name)),
                SoundCategory.valueOf(SoundNames.category(name)), volume, pitch, false, 0, AttenuationType.LINEAR, (float) x, (float) y, (float) z));
    }
}
