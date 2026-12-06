package com.hfstudio.minopp.preview;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;

public class PreviewClient {
    private static boolean worldLaunched;

    private PreviewClient() {
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if ((minecraft.level == null || minecraft.player == null) && PreviewOptions.enabled() && !worldLaunched
                && minecraft.screen instanceof TitleScreen) {
            worldLaunched = true;
            PreviewWorld.open(minecraft, minecraft.screen);
        }
        if ((minecraft.level == null || minecraft.player == null) && System.getProperty("minopp.uiPreview") != null
                && minecraft.screen instanceof TitleScreen)
            minecraft.setScreen(new SettingsPreviewScreen(minecraft.screen));
        if (minecraft.level != null && minecraft.player != null && minecraft.screen == null)
            PreviewMenus.tick();
    }
}
