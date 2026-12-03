package com.hfstudio.minopp.render;

import com.hfstudio.minopp.Mino;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = "minopp", bus = Bus.MOD, value = Dist.CLIENT)
public class ClientRegistration {


    @SubscribeEvent
    public static void screens(FMLClientSetupEvent event) {
        DisplayConfig.FILE.load();
        ModList.get().getModContainerById("minopp").orElseThrow().registerExtensionPoint(ConfigScreenFactory.class,
                () -> new ConfigScreenFactory((client, parent) -> DisplayConfig.screen(parent)));
        event.enqueueWork(() -> MenuScreens.register(Mino.TABLE_MENU.get(), TableScreen::new));
    }

    @SubscribeEvent
    public static void register(RegisterRenderers event) {
        event.registerEntityRenderer(Mino.BOT.get(), ArmorStandRenderer::new);
        event.registerBlockEntityRenderer(Mino.TABLE_ENTITY.get(), TableRenderer::new);
    }
}
