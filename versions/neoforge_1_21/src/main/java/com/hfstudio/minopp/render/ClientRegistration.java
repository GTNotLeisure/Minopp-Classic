package com.hfstudio.minopp.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import com.hfstudio.minopp.gui.RevealedWorldTargets;

import com.hfstudio.minopp.preview.PreviewClient;

import com.hfstudio.minopp.Mino;
import net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.client.Minecraft;
import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.WorldHandClient;
import com.hfstudio.minopp.gui.SettingsThemes;
import com.hfstudio.minopp.gui.ColorPickerInput;
import com.hfstudio.minopp.gui.TablePileInput;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;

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
        NeoForge.EVENT_BUS.addListener(TableItemFrames::render);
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
        bus.addListener(ClientRegistration::models);
        bus.addListener(ClientRegistration::items);
        bus.addListener(ClientRegistration::screens);
        bus.addListener(ClientRegistration::keys);
        bus.addListener(ClientRegistration::reload);
        bus.addListener(ClientRegistration::shaders);
        NeoForge.EVENT_BUS.addListener(ClientRegistration::tick);
        NeoForge.EVENT_BUS.addListener(ClientRegistration::beginFrame);
        NeoForge.EVENT_BUS.addListener(ClientRegistration::markers);
    }

    private static void items(RegisterClientExtensionsEvent event) {
        event.registerItem(new HandFanItemRenderer(), Mino.HAND.get());
        event.registerItem(new TableItemRenderer(), Mino.TABLE_ITEM.get());
        event.registerBlock(new TableBlockEffects(), Mino.TABLE.get());
    }

    private static void markers(RenderLevelStageEvent event) {
        if (event.getStage() != Stage.AFTER_LEVEL) return;
        var pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(event.getModelViewMatrix());
        TableWorldGraphics.markers(event.getPartialTick().getGameTimeDeltaPartialTick(false), pose, event.getCamera(),
                Minecraft.getInstance().renderBuffers().bufferSource());
        pose.popPose();
    }

    private static void models(ModifyBakingResult event) {
        ModelResourceLocation key = ModelResourceLocation.inventory(ResourceLocation.fromNamespaceAndPath("minopp", "hand_cards"));
        event.getModels().computeIfPresent(key, (id, model) -> new HandFanModel(model));
        ModelResourceLocation table = ModelResourceLocation.inventory(ResourceLocation.fromNamespaceAndPath("minopp", "mino_table"));
        event.getModels().computeIfPresent(table, (id, model) -> new TableItemModel(model));
    }

    private static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(SettingsThemes.INSTANCE);
    }

    private static void shaders(RegisterShadersEvent event) {
        WorldShaders.register(event.getResourceProvider(), DefaultVertexFormat.POSITION_TEX_COLOR, event::registerShader);
    }

    private static void beginFrame(RenderFrameEvent.Pre event) {
        ColorPickerInput.beginWorldFrame();
        TablePileInput.beginWorldFrame();
        RevealedWorldTargets.LOCAL.beginFrame();
    }

    private static void tick(ClientTickEvent.Post event) {
        SettingsThemes.INSTANCE.tick();
        PreviewClient.tick();
        WorldHandClient.tick(Minecraft.getInstance().screen == null);
        if (Minecraft.getInstance().level == null) HudRegistration.clear();
    }

    private static void screens(RegisterMenuScreensEvent event) {
        event.register(Mino.TABLE_MENU.get(), TableScreen::new);
    }

    private static void keys(RegisterKeyMappingsEvent event) {
        ControlBindings.register(event::register);
    }

    private static void layers(RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ClassicBotModel.LAYER, ClassicBotModel::layer);
    }

    private static void register(RegisterRenderers event) {
        event.registerEntityRenderer(EntityType.ITEM, TableItemEntityRendererBase::new);
        event.registerEntityRenderer(Mino.BOT.get(), TableBotRenderer::new);
        event.registerBlockEntityRenderer(Mino.TABLE_ENTITY.get(), TableRenderer::new);
    }
}
