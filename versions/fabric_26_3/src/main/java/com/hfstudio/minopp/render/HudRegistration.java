package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.PlatformSettingsCanvas;
import com.hfstudio.minopp.gui.TableHud;
import com.hfstudio.minopp.gui.HudScreen;
import com.hfstudio.minopp.gui.WorldHandClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class HudRegistration {
    private static final PlatformSettingsCanvas CANVAS = new PlatformSettingsCanvas();
    private static final TableHud HUD = new TableHud(CANVAS);

    private HudRegistration() {
    }

    public static void render(GuiGraphicsExtractor graphics, float partialTick) {
        WorldHandClient.frame(partialTick);

        Minecraft client = Minecraft.getInstance();
        HudScreen screen = client.gui.screen() == null ? HudScreen.WORLD
                : client.gui.screen() instanceof TableScreen panel && panel.drawsGameHud() ? HudScreen.GAME_PANEL : HudScreen.OTHER;
        CANVAS.draw(graphics, () -> HUD.draw(!client.gui.hud.isHidden(), screen));
    }

    public static void clear() {
        HUD.clear();
    }
}
