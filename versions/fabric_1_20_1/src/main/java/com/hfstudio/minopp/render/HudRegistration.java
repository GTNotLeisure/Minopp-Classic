package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.PlatformSettingsCanvas;
import com.hfstudio.minopp.gui.TableHud;
import com.hfstudio.minopp.gui.HudScreen;
import com.hfstudio.minopp.gui.WorldHandClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class HudRegistration {
    private static final PlatformSettingsCanvas CANVAS = new PlatformSettingsCanvas();
    private static final TableHud HUD = new TableHud(CANVAS);

    private HudRegistration() {
    }

    public static void render(GuiGraphics graphics, float partialTick) {
        WorldHandClient.frame(partialTick);
        CANVAS.begin(graphics);
        Minecraft client = Minecraft.getInstance();
        HudScreen screen = client.screen == null ? HudScreen.WORLD
                : client.screen instanceof TableScreen panel && panel.drawsGameHud() ? HudScreen.GAME_PANEL : HudScreen.OTHER;
        HUD.draw(!client.options.hideGui, screen);
    }

    public static void clear() {
        HUD.clear();
    }
}
