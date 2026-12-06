package com.hfstudio.minopp.preview;

import com.hfstudio.minopp.gui.GameSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;

public class PreviewClient {
    private static boolean worldLaunched;

    private PreviewClient() {
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if ((minecraft.world == null || minecraft.player == null) && PreviewOptions.enabled() && !worldLaunched
                && minecraft.currentScreen instanceof GuiMainMenu) {
            worldLaunched = true;
            PreviewWorld.open(minecraft);
        }
        if ((minecraft.world == null || minecraft.player == null) && System.getProperty("minopp.uiPreview") != null
                && minecraft.currentScreen instanceof GuiMainMenu)
            minecraft.displayGuiScreen(GameSettingsScreen.preview());
        if (minecraft.world != null && minecraft.player != null && minecraft.currentScreen == null)
            PreviewMenus.tick();
    }
}
