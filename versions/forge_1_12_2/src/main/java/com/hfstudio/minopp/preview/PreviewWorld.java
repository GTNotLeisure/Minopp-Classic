package com.hfstudio.minopp.preview;

import com.hfstudio.minopp.gui.CardThemes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

public class PreviewWorld {
    private static final String WORLD_NAME = "minopp_preview";

    private PreviewWorld() {
    }

    public static void open(Minecraft minecraft) {
        minecraft.gameSettings.pauseOnLostFocus = false;
        String theme = System.getProperty("minopp.previewTheme");
        if (theme != null) CardThemes.INSTANCE.select(CardThemes.INSTANCE.get(theme));
        minecraft.getSaveLoader().flushCache();
        if (!minecraft.getSaveLoader().deleteWorldDirectory(WORLD_NAME))
            throw new IllegalStateException("Cannot reset development preview world");
        minecraft.launchIntegratedServer(WORLD_NAME, "Mino Preview", new WorldSettings(1425, GameType.CREATIVE, false, false, WorldType.FLAT));
    }
}
