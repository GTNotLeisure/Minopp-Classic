package com.hfstudio.minopp.config;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(modid = "minopp")
@Mod.EventBusSubscriber(modid = "minopp")
public class MinoConfig {
    @Config.LangKey("minopp.gui.config.gameplay")
    public static final Gameplay gameplay = new Gameplay();
    @Config.LangKey("minopp.gui.config.display")
    public static final Display display = new Display();

    public static class Gameplay {
        @Config.LangKey("minopp.gui.config.gameplay.allowpeeking")
        @Config.Comment("Let tables enable hand peeking. When disabled, the server hides other hands and deck order.")
        public boolean allowPeeking = true;
        @Config.LangKey("minopp.gui.config.gameplay.everyonecanmanagebots")
        @Config.Comment("Let every player manage table bots. Otherwise only the host and operators may do so.")
        public boolean everyoneCanManageBots = false;
    }

    public static class Display {
        @Config.LangKey("minopp.gui.config.display.cardtheme")
        @Config.Comment("Theme id from an installed resource pack.")
        public String cardTheme = "classic";
        @Config.LangKey("gui.minopp.pref.hudX")
        @Config.Comment("Horizontal position of the game info text.")
        @Config.RangeInt(min = -10000, max = 10000)
        public int guiXPosition = 1;
        @Config.LangKey("gui.minopp.pref.hudY")
        @Config.Comment("Vertical position of the game info text.")
        @Config.RangeInt(min = -10000, max = 10000)
        public int guiYPosition = 30;
        @Config.LangKey("gui.minopp.pref.hudScale")
        @Config.Comment("Size of the game info text, in percent.")
        @Config.RangeInt(min = 50, max = 200)
        public int guiScale = 100;
        @Config.LangKey("gui.minopp.pref.handScale")
        @Config.Comment("Size of the cards in your hand, in percent.")
        @Config.RangeInt(min = 70, max = 150)
        public int handScale = 100;
        @Config.LangKey("minopp.gui.config.display.enablegamehistorygui")
        @Config.Comment("Show the game info text and reminders.")
        public boolean enableGameHistoryGUI = true;
        @Config.LangKey("minopp.gui.config.display.classicinteraction")
        @Config.Comment("Fan the hand vertically; scroll to pick a card and right-click the table to play it.")
        public boolean classicInteraction = false;
        @Config.LangKey("gui.minopp.pref.cardInfo")
        @Config.Comment("Show the name, points and effect of the selected special card.")
        public boolean cardInfo = true;
        @Config.LangKey("gui.minopp.pref.tableEffects")
        @Config.Comment("Play the animations on the table.")
        public boolean tableEffects = true;
        @Config.LangKey("minopp.gui.config.display.showothersthemes")
        @Config.Comment("Show other players' cards in their own theme when installed.")
        public boolean showOthersThemes = true;
        @Config.LangKey("gui.minopp.sound.packs")
        @Config.Comment("Sound pack per event, as slot=pack;... Set in the table's Sounds tab.")
        public String soundPacks = "";
    }

    @SubscribeEvent
    public static void changed(ConfigChangedEvent.OnConfigChangedEvent event) {
        if ("minopp".equals(event.getModID())) ConfigManager.sync("minopp", Config.Type.INSTANCE);
    }
}
