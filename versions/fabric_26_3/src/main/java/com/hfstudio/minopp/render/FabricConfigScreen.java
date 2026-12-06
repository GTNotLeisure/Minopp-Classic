package com.hfstudio.minopp.render;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;

public class FabricConfigScreen {
    private FabricConfigScreen() {
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof OptionsScreen)
                Screens.getWidgets(screen).add(Button.builder(Component.literal("Mino++"),
                        button -> client.gui.setScreen(DisplayConfig.screen(screen))).bounds(8, 8, 100, 20).build());
        });
    }
}
