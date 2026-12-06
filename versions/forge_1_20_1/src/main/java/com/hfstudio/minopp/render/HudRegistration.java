package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.RevealedWorldTargets;

import com.hfstudio.minopp.preview.PreviewClient;

import com.hfstudio.minopp.gui.PlatformSettingsCanvas;
import com.hfstudio.minopp.gui.TableHud;
import com.hfstudio.minopp.gui.HudScreen;
import com.hfstudio.minopp.config.Prefs;
import com.hfstudio.minopp.gui.WorldHandClient;
import com.hfstudio.minopp.gui.TurnAttention;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import com.hfstudio.minopp.Mino;
import net.minecraftforge.client.event.RenderHandEvent;
import com.hfstudio.minopp.gui.SettingsThemes;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import com.hfstudio.minopp.gui.ColorPickerInput;
import com.hfstudio.minopp.gui.TablePileInput;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "minopp", value = Dist.CLIENT)
public class HudRegistration {
    private static final PlatformSettingsCanvas CANVAS = new PlatformSettingsCanvas();
    private static final TableHud HUD = new TableHud(CANVAS);

    private HudRegistration() {
    }

    @SubscribeEvent
    public static void markers(RenderLevelStageEvent event) {
        if (event.getStage() != Stage.AFTER_LEVEL) return;
        TableWorldGraphics.markers(event.getPartialTick(), event.getPoseStack(), event.getCamera(),
                Minecraft.getInstance().renderBuffers().bufferSource());
    }

    @SubscribeEvent
    public static void beginFrame(RenderTickEvent event) {
        if (event.phase == Phase.START) {
            ColorPickerInput.beginWorldFrame();
            TablePileInput.beginWorldFrame();
            RevealedWorldTargets.LOCAL.beginFrame();
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent event) {
        if (event.phase == Phase.END) {
            SettingsThemes.INSTANCE.tick();
            PreviewClient.tick();
            WorldHandClient.tick(Minecraft.getInstance().screen == null);
            if (Minecraft.getInstance().level == null) clear();
        }
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        WorldHandClient.frame(event.getPartialTick());
        CANVAS.begin(event.getGuiGraphics());
        Minecraft mc = Minecraft.getInstance();
        var screen = mc.screen;
        HudScreen hudScreen = screen == null ? HudScreen.WORLD
                : screen instanceof TableScreen panel && panel.drawsGameHud() ? HudScreen.GAME_PANEL : HudScreen.OTHER;
        HUD.draw(!mc.options.hideGui, hudScreen);
    }

    @SubscribeEvent
    public static void fov(ComputeFovModifierEvent event) {
        event.setNewFovModifier(event.getNewFovModifier() * TurnAttention.LOCAL.fov());
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        if (event.getItemStack().is(Mino.HAND.get())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void hotbar(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id()) && Prefs.get("classicInteraction").value() == 0
                && Minecraft.getInstance().screen instanceof TableScreen hand && hand.isHandPanel())
            event.setCanceled(true);
    }

    public static void clear() {
        HUD.clear();
    }
}
