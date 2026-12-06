package com.hfstudio.minopp.render;

import com.hfstudio.minopp.config.PlatformConfig;

import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;
import net.minecraft.client.gui.screens.Screen;

public class DisplayConfig {

    public enum Theme {
        CLASSIC, WINTER, NOIR
    }

    public static final ConfigClassHandler<DisplayConfig> FILE = PlatformConfig.handler("client", DisplayConfig.class);

    @SerialEntry
    public Theme cardTheme = Theme.CLASSIC;

    @SerialEntry
    public boolean tableEffects = true;

    @SerialEntry
    public String themeId = "";
    @SerialEntry
    public String soundPacks = "";
    @SerialEntry
    public int guiXPosition = 1;
    @SerialEntry
    public int guiYPosition = 30;
    @SerialEntry
    public int guiScale = 100;
    @SerialEntry
    public int handScale = 100;
    @SerialEntry
    public boolean enableGameHistoryGUI = true;
    @SerialEntry
    public boolean classicInteraction = false;
    @SerialEntry
    public boolean cardInfo = true;
    @SerialEntry
    public boolean showOthersThemes = true;

    public static Screen screen(Screen parent) {
        return ModConfigScreen.create(parent);
    }
}
