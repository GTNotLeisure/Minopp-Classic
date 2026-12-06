package com.hfstudio.minopp.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.SettingsThemes;
import net.minecraftforge.client.event.ModelEvent.ModifyBakingResult;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = "minopp", bus = Bus.MOD, value = Dist.CLIENT)
public class ClientRegistration {

    @SubscribeEvent
    public static void layers(RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ClassicBotModel.LAYER, ClassicBotModel::layer);
    }

    @SubscribeEvent
    public static void shaders(RegisterShadersEvent event) {
        WorldShaders.register(event.getResourceProvider(), DefaultVertexFormat.POSITION_COLOR_TEX, event::registerShader);
    }

    @SubscribeEvent
    public static void models(ModifyBakingResult event) {
        ModelResourceLocation key = new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minopp", "hand_cards"), "inventory");
        event.getModels().computeIfPresent(key, (id, model) -> new HandFanModel(model));
        ModelResourceLocation table = new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath("minopp", "mino_table"), "inventory");
        event.getModels().computeIfPresent(table, (id, model) -> new TableItemModel(model));
    }

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(SettingsThemes.INSTANCE);
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        ControlBindings.register(event::register);
    }


    @SubscribeEvent
    public static void screens(FMLClientSetupEvent event) {
        DisplayConfig.FILE.load();
        ModList.get().getModContainerById("minopp").orElseThrow().registerExtensionPoint(ConfigScreenFactory.class,
                () -> new ConfigScreenFactory((client, parent) -> DisplayConfig.screen(parent)));
        event.enqueueWork(() -> MenuScreens.register(Mino.TABLE_MENU.get(), TableScreen::new));
    }

    @SubscribeEvent
    public static void register(RegisterRenderers event) {
        event.registerEntityRenderer(EntityType.ITEM, TableItemEntityRendererBase::new);
        event.registerEntityRenderer(Mino.BOT.get(), TableBotRenderer::new);
        event.registerBlockEntityRenderer(Mino.TABLE_ENTITY.get(), TableRenderer::new);
    }
}
