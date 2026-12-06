package com.hfstudio.minopp.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class PlatformFeedback {
    private PlatformFeedback() {
    }

    public static void notice(String key, Object[] args) {
        Minecraft.getInstance().gui.hud.setOverlayMessage(Component.translatable(key, args), false);
    }
}
