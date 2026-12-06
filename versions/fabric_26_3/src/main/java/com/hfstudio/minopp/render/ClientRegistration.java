package com.hfstudio.minopp.render;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.SettingsThemes;
import com.hfstudio.minopp.gui.SettingsNetwork;
import com.hfstudio.minopp.gui.ColorPickerInput;
import com.hfstudio.minopp.gui.TablePileInput;
import com.hfstudio.minopp.gui.RevealedWorldTargets;
import com.hfstudio.minopp.gui.WorldHandClient;
import com.hfstudio.minopp.item.ItemTooltips;
import com.hfstudio.minopp.preview.PreviewClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.EntityTypes;

public class ClientRegistration implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        DisplayConfig.FILE.load();
        FabricConfigScreen.register();
        SettingsNetwork.registerClient();
        ControlBindings.register(KeyMappingHelper::registerKeyMapping);
        MenuScreens.register(Mino.TABLE_MENU.get(), TableScreen::new);
        ModelLayerRegistry.registerModelLayer(ClassicBotModel.LAYER, ClassicBotModel::layer);
        EntityRendererRegistry.register(Mino.BOT.get(), TableBotRenderer::new);
        EntityRendererRegistry.register(EntityTypes.ITEM, TableItemEntityRenderer::new);
        BlockEntityRendererRegistry.register(Mino.TABLE_ENTITY.get(), TableRenderer::new);
        ItemModels.ID_MAPPER.put(Mino.id("flat_icon"), FlatIconModel.Unbaked.CODEC);
        ItemModels.ID_MAPPER.put(Mino.id("table"), TableItemModel.Unbaked.CODEC);
        SpecialModelRenderers.ID_MAPPER.put(Mino.id("hand_fan"), HandFanItemRenderer.Unbaked.CODEC);
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(Mino.id("themes"), SettingsThemes.INSTANCE);
        RenderPipelines.register(TableGraphics.GUI_UNCULLED_PIPELINE);
        ColorPickerPipeline.registerPipelines(RenderPipelines::register, RenderPipelines::register);
        EffectPipeline.registerPipelines(RenderPipelines::register, RenderPipelines::register);
        WorldFeatureRenderer.register();
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> ItemTooltips.append(stack, Minecraft.getInstance().player, lines));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SettingsThemes.INSTANCE.tick();
            PreviewClient.tick();
            WorldHandClient.tick(client.gui.screen() == null);
            if (client.level == null) HudRegistration.clear();
        });
        LevelExtractionEvents.END_EXTRACTION.register(context -> {
            ColorPickerInput.beginWorldFrame();
            TablePileInput.beginWorldFrame();
            RevealedWorldTargets.LOCAL.beginFrame();
            Minecraft client = Minecraft.getInstance();
            for (var state : context.levelState().blockEntityRenderStates)
                if (state instanceof TableRenderer.State table)
                    TableRenderer.projectInput(table, context.levelState().cameraRenderState,
                            client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
            PlayerMarkerRenderer.extract(context);
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(PlayerMarkerRenderer::render);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Mino.id("hud"), (graphics, delta) -> HudRegistration.render(graphics, delta.getGameTimeDeltaPartialTick(false)));
    }
}
