package com.hfstudio.minopp.render;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.SettingsThemes;
import com.hfstudio.minopp.gui.SettingsNetwork;
import com.hfstudio.minopp.item.ItemTooltips;
import com.hfstudio.minopp.gui.ColorPickerInput;
import com.hfstudio.minopp.gui.TablePileInput;
import com.hfstudio.minopp.gui.RevealedWorldTargets;
import com.hfstudio.minopp.gui.WorldHandClient;
import com.hfstudio.minopp.preview.PreviewClient;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

public class ClientRegistration implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        DisplayConfig.FILE.load();
        FabricConfigScreen.register();
        SettingsNetwork.registerClient();
        ControlBindings.register(KeyBindingHelper::registerKeyBinding);
        MenuScreens.register(Mino.TABLE_MENU.get(), TableScreen::new);
        EntityModelLayerRegistry.registerModelLayer(ClassicBotModel.LAYER, ClassicBotModel::layer);
        EntityRendererRegistry.register(Mino.BOT.get(), TableBotRenderer::new);
        EntityRendererRegistry.register(EntityType.ITEM, TableItemEntityRendererBase::new);
        BlockEntityRenderers.register(Mino.TABLE_ENTITY.get(), FabricTableRenderer::new);
        var table = new TableItemRenderer();
        var hand = new HandFanItemRenderer();
        BuiltinItemRendererRegistry.INSTANCE.register(Mino.TABLE_ITEM.get(), table::renderByItem);
        BuiltinItemRendererRegistry.INSTANCE.register(Mino.HAND.get(), hand::renderByItem);
        ModelLoadingPlugin.register(plugin -> plugin.modifyModelAfterBake().register((model, context) -> {
            ModelResourceLocation id = context.id() instanceof ModelResourceLocation location ? location : null;
            if (id == null) return model;
            if (id.equals(TABLE_MODEL)) return new TableItemModel(model);
            if (id.equals(HAND_MODEL)) return new HandFanModel(model);
            return model;
        }));
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return Mino.id("themes");
            }

            @Override
            public void onResourceManagerReload(ResourceManager resources) {
                SettingsThemes.INSTANCE.onResourceManagerReload(resources);
            }
        });
        CoreShaderRegistrationCallback.EVENT.register(context -> {
            context.register(Mino.id("world_color"), DefaultVertexFormat.POSITION_COLOR, WorldShaders::setColor);
            context.register(Mino.id("world_texture"), DefaultVertexFormat.POSITION_COLOR_TEX, WorldShaders::setTexture);
        });
        ItemTooltipCallback.EVENT.register((stack, context, lines) -> ItemTooltips.append(stack, Minecraft.getInstance().player, lines));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SettingsThemes.INSTANCE.tick();
            PreviewClient.tick();
            WorldHandClient.tick(client.screen == null);
            if (client.level == null) HudRegistration.clear();
        });
        WorldRenderEvents.START.register(context -> {
            ColorPickerInput.beginWorldFrame();
            TablePileInput.beginWorldFrame();
            RevealedWorldTargets.LOCAL.beginFrame();
        });
        WorldRenderEvents.LAST.register(context -> TableWorldGraphics.markers(context.tickDelta(),
                context.matrixStack(), context.camera(), Minecraft.getInstance().renderBuffers().bufferSource()));
        HudRenderCallback.EVENT.register((graphics, delta) -> HudRegistration.render(graphics, delta));
    }

    private static final ModelResourceLocation TABLE_MODEL = new ModelResourceLocation(Mino.id("mino_table"), "inventory");
    private static final ModelResourceLocation HAND_MODEL = new ModelResourceLocation(Mino.id("hand_cards"), "inventory");
}
