package com.hfstudio.minopp.config;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(modid = "minopp")
@Mod.EventBusSubscriber(modid = "minopp")
public class MinoConfig {
    public static final Gameplay gameplay = new Gameplay();
    public static final Display display = new Display();

    public static class Gameplay {
        public boolean allowPeeking = true;
        public boolean everyoneCanManageBots = false;
    }

    public static class Display {
        public boolean showTableCards = true;
    }

    @SubscribeEvent
    public static void changed(ConfigChangedEvent.OnConfigChangedEvent event) {
        if ("minopp".equals(event.getModID())) ConfigManager.sync("minopp", Config.Type.INSTANCE);
    }
}
