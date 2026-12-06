package com.hfstudio.minopp.render;

import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;

public class FlatIconGraphics {
    private FlatIconGraphics() {
    }

    public static boolean isFast() {
        return Minecraft.getInstance().options.graphicsPreset().get() == GraphicsPreset.FAST;
    }
}
