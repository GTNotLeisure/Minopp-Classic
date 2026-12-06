package com.hfstudio.minopp.render;


import com.hfstudio.minopp.gui.RevealedWorldTargets;

import com.hfstudio.minopp.preview.PreviewClient;

import com.hfstudio.minopp.Mino;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.WorldHandClient;
import com.hfstudio.minopp.gui.SettingsThemes;
import com.hfstudio.minopp.gui.ColorPickerInput;
import com.hfstudio.minopp.gui.TablePileInput;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "minopp", dist = Dist.CLIENT)
public class ClientRegistration {


    public ClientRegistration(IEventBus bus, ModContainer container) {
        bus.addListener(FlatItemFrames::register);
        NeoForge.EVENT_BUS.addListener(FlatItemFrames::render);
        NeoForge.EVENT_BUS.addListener(HudRegistration::render);
        NeoForge.EVENT_BUS.addListener(HudRegistration::fov);
        NeoForge.EVENT_BUS.addListener(HudRegistration::hand);
        NeoForge.EVENT_BUS.addListener(HudRegistration::hotbar);
        NeoForge.EVENT_BUS.addListener(WorldHandInput::key);
        NeoForge.EVENT_BUS.addListener(WorldHandInput::mouse);
        NeoForge.EVENT_BUS.addListener(WorldHandInput::use);
        NeoForge.EVENT_BUS.addListener(WorldHandInput::scroll);
        DisplayConfig.FILE.load();
        container.registerExtensionPoint(IConfigScreenFactory.class, (owner, parent) -> DisplayConfig.screen(parent));
        bus.addListener(ClientRegistration::register);
        bus.addListener(ClientRegistration::layers);
        bus.addListener(ClientRegistration::blocks);
        bus.addListener(ClientRegistration::specialModels);
        bus.addListener(ClientRegistration::itemModels);
        bus.addListener(ClientRegistration::pipelines);
        bus.addListener(ClientRegistration::screens);
        bus.addListener(ClientRegistration::keys);
        bus.addListener(ClientRegistration::reload);
        NeoForge.EVENT_BUS.addListener(ClientRegistration::tick);
        NeoForge.EVENT_BUS.addListener(ClientRegistration::extracted);
        NeoForge.EVENT_BUS.addListener(PlayerMarkerRenderer::extract);
        NeoForge.EVENT_BUS.addListener(PlayerMarkerRenderer::render);
        NeoForge.EVENT_BUS.addListener(WorldFeatureRenderer::register);
    }

    private static void specialModels(RegisterSpecialModelRendererEvent event) {
        event.register(Identifier.fromNamespaceAndPath("minopp", "hand_fan"), HandFanItemRenderer.Unbaked.CODEC);
    }

    private static void itemModels(RegisterItemModelsEvent event) {
        event.register(Identifier.fromNamespaceAndPath("minopp", "flat_icon"), FlatIconModel.Unbaked.CODEC);
        event.register(Identifier.fromNamespaceAndPath("minopp", "table"), TableItemModel.Unbaked.CODEC);
    }

    private static void blocks(RegisterClientExtensionsEvent event) {
        event.registerBlock(new TableBlockEffects(), Mino.TABLE.get());
    }

    private static void pipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(TableGraphics.GUI_UNCULLED_PIPELINE);
        ColorPickerPipeline.registerPipelines(event::registerPipeline, event::registerOitPipelineSet);
        EffectPipeline.registerPipelines(event::registerPipeline, event::registerOitPipelineSet);
    }

    private static void reload(AddClientReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath("minopp", "themes"), SettingsThemes.INSTANCE);
    }

    private static void extracted(ExtractLevelRenderStateEvent event) {
        ColorPickerInput.beginWorldFrame();
        TablePileInput.beginWorldFrame();
        RevealedWorldTargets.LOCAL.beginFrame();
        Minecraft mc = Minecraft.getInstance();
        for (var state : event.getRenderState().blockEntityRenderStates)
            if (state instanceof TableRenderer.State table)
                TableRenderer.projectInput(table, event.getRenderState().cameraRenderState,
                        mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
    }

    private static void tick(ClientTickEvent.Post event) {
        SettingsThemes.INSTANCE.tick();
        PreviewClient.tick();
        WorldHandClient.tick(Minecraft.getInstance().gui.screen() == null);
        if (Minecraft.getInstance().level == null) HudRegistration.clear();
    }

    private static void screens(RegisterMenuScreensEvent event) {
        event.register(Mino.TABLE_MENU.get(), TableScreen::new);
    }

    private static void keys(RegisterKeyMappingsEvent event) {
        event.registerCategory(ControlBindings.CATEGORY);
        ControlBindings.register(event::register);
    }

    private static void layers(RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ClassicBotModel.LAYER, ClassicBotModel::layer);
    }

    private static void register(RegisterRenderers event) {
        event.registerEntityRenderer(EntityTypes.ITEM, TableItemEntityRenderer::new);
        event.registerEntityRenderer(Mino.BOT.get(), TableBotRenderer::new);
        event.registerBlockEntityRenderer(Mino.TABLE_ENTITY.get(), TableRenderer::new);
    }
}
