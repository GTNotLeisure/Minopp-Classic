package com.hfstudio.minopp.render;

import com.hfstudio.minopp.Mino;

import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = "minopp", dist = Dist.CLIENT)
public class ClientRegistration {


    public ClientRegistration(IEventBus bus, ModContainer container) {
        DisplayConfig.FILE.load();
        container.registerExtensionPoint(IConfigScreenFactory.class, (owner, parent) -> DisplayConfig.screen(parent));
        bus.addListener(ClientRegistration::register);
        bus.addListener(ClientRegistration::screens);
    }

    private static void screens(RegisterMenuScreensEvent event) {
        event.register(Mino.TABLE_MENU.get(), TableScreen::new);
    }

    private static void register(RegisterRenderers event) {
        event.registerEntityRenderer(Mino.BOT.get(), ArmorStandRenderer::new);
        event.registerBlockEntityRenderer(Mino.TABLE_ENTITY.get(), TableRenderer::new);
    }
}
