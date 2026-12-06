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
                && minecraft.gui.screen() instanceof TitleScreen) {
            worldLaunched = true;
            PreviewWorld.open(minecraft, minecraft.gui.screen());
        }
        if ((minecraft.level == null || minecraft.player == null) && System.getProperty("minopp.uiPreview") != null
                && minecraft.gui.screen() instanceof TitleScreen)
            minecraft.gui.setScreen(new SettingsPreviewScreen(minecraft.gui.screen()));
        if (minecraft.level != null && minecraft.player != null && minecraft.gui.screen() == null)
            PreviewMenus.tick();
    }
}
