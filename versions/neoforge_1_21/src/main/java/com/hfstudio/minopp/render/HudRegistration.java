package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.PlatformSettingsCanvas;
import com.hfstudio.minopp.gui.TableHud;
import com.hfstudio.minopp.gui.HudScreen;
import com.hfstudio.minopp.gui.WorldHandClient;
import com.hfstudio.minopp.gui.TurnAttention;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import com.hfstudio.minopp.config.Prefs;
import com.hfstudio.minopp.Mino;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

public class HudRegistration {
    private static final PlatformSettingsCanvas CANVAS = new PlatformSettingsCanvas();
    private static final TableHud HUD = new TableHud(CANVAS);

    private HudRegistration() {
    }

    public static void render(RenderGuiEvent.Post event) {
        WorldHandClient.frame(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        CANVAS.begin(event.getGuiGraphics());
        Minecraft mc = Minecraft.getInstance();
        var screen = mc.screen;
        HudScreen hudScreen = screen == null ? HudScreen.WORLD
                : screen instanceof TableScreen panel && panel.drawsGameHud() ? HudScreen.GAME_PANEL : HudScreen.OTHER;
        HUD.draw(!mc.options.hideGui, hudScreen);
    }

    public static void fov(ComputeFovModifierEvent event) {
        event.setNewFovModifier(event.getNewFovModifier() * TurnAttention.LOCAL.fov());
    }

    public static void hand(RenderHandEvent event) {
        if (event.getItemStack().is(Mino.HAND.get())) event.setCanceled(true);
    }

    public static void hotbar(RenderGuiLayerEvent.Pre event) {
        if (event.getName().equals(VanillaGuiLayers.HOTBAR) && Prefs.get("classicInteraction").value() == 0
                && Minecraft.getInstance().screen instanceof TableScreen hand && hand.isHandPanel())
            event.setCanceled(true);
    }

    public static void clear() {
        HUD.clear();
    }
}
