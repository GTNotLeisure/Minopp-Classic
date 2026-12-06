package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.item.ItemTooltips;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import com.hfstudio.minopp.render.HandFanModel;
import com.hfstudio.minopp.render.HandFanItemRenderer;
import com.hfstudio.minopp.render.TableItemModel;
import com.hfstudio.minopp.render.TableItemRenderer;
import com.hfstudio.minopp.render.TableItemEntityRenderer;
import com.hfstudio.minopp.render.TableWorldGraphics;
import com.hfstudio.minopp.render.TableWorldView;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.entity.TableBot;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.render.CardRenderRegistry;
import com.hfstudio.minopp.gui.CardThemes.Theme;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.Item;
import net.minecraft.entity.item.EntityItem;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = "minopp", value = Side.CLIENT)
public class ClientModels extends TileEntitySpecialRenderer<BlockEntityMinoTable> {
    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        ItemTooltips.append(event.getItemStack(), event.getEntityPlayer(), event.getToolTip());
    }

    @SubscribeEvent
    public static void markers(RenderWorldLastEvent event) {
        TableWorldGraphics.markers(event.getPartialTicks());
    }

    @SubscribeEvent
    public static void models(ModelBakeEvent event) {
        ModelResourceLocation key = new ModelResourceLocation(Mino.HAND.getRegistryName(), "inventory");
        event.getModelRegistry().putObject(key, new HandFanModel(event.getModelRegistry().getObject(key)));
        ModelResourceLocation table = new ModelResourceLocation(Mino.TABLE.getRegistryName(), "inventory");
        event.getModelRegistry().putObject(table, new TableItemModel(event.getModelRegistry().getObject(table)));
    }

    @SubscribeEvent
    public static void register(ModelRegistryEvent event) {
        ControlBindings.register();
        Mino.HAND.setTileEntityItemStackRenderer(new HandFanItemRenderer());
        Item.getItemFromBlock(Mino.TABLE).setTileEntityItemStackRenderer(new TableItemRenderer());
        ((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager()).registerReloadListener(CardThemes.INSTANCE);
        for (Item item : new Item[]{Item.getItemFromBlock(Mino.TABLE), Mino.HAND, Mino.COUPON}) {
            ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
        }
        RenderingRegistry.registerEntityRenderingHandler(TableBot.class, TableBotRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityItem.class, TableItemEntityRenderer::new);
        ClientRegistry.bindTileEntitySpecialRenderer(BlockEntityMinoTable.class, new ClientModels());
    }

    public static void drawFace(CardFace face, int x, int y) {
        drawFace(face, CardThemes.INSTANCE.selected(), x, y, 12, 16);
    }

    public static void drawFace(CardFace face, Theme theme, int x, int y, int width, int height) {
        for (String layer : CardRenderRegistry.layers(face)) {
            ResourceLocation art = CardThemes.INSTANCE.texture(theme, layer);
            if (art != null)
                draw(art, x, y, width, height, CardRenderRegistry.layerTint(face, theme.tint(), art.getPath()));
        }
        GlStateManager.color(1, 1, 1, 1);
    }

    public static void drawBack(Theme theme, int x, int y, int width, int height) {
        draw(theme, "back", x, y, width, height, 0xFFFFFF);
    }

    public static void drawFace2D(CardFace face, String theme, float x, float y, float width, float height) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(width, height, 1);
        GlStateManager.enableBlend();
        drawFace(face, CardThemes.INSTANCE.get(theme), 0, 0, 1, 1);
        GlStateManager.popMatrix();
    }

    public static void drawBack2D(String theme, boolean dark, float x, float y, float width, float height) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(width, height, 1);
        GlStateManager.enableBlend();
        draw(CardThemes.INSTANCE.get(theme), dark ? "back_dark" : "back", 0, 0, 1, 1, 0xFFFFFF);
        GlStateManager.popMatrix();
    }

    private static void draw(Theme theme, String layer, int x, int y, int width, int height, int tint) {
        ResourceLocation art = CardThemes.INSTANCE.texture(theme, layer);
        if (art == null) return;
        draw(art, x, y, width, height, tint);
    }

    private static void draw(ResourceLocation art, int x, int y, int width, int height, int tint) {
        GlStateManager.color((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f, 1);
        Minecraft.getMinecraft().getTextureManager().bindTexture(art);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, width, height, width, height);
    }

    @Override
    public void render(BlockEntityMinoTable table, double x, double y, double z, float partial, int stage, float alpha) {
        TableCardRenderer.draw(table, x, y, z);
        ColorPickerRenderer.projectPile(table, x, y, z);
        ColorPickerRenderer.draw(table, x, y, z);
        TableWorldGraphics.draw(TableWorldView.capture(table, partial,
                Minecraft.getMinecraft().currentScreen instanceof TableScreen screen && screen.isHandPanel()), x, y, z);
        TableCardRenderer.flights(table, x, y, z);
    }
}
