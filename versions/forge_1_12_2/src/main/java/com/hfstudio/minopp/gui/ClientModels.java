package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.entity.TableBot;
import com.hfstudio.minopp.config.MinoConfig;
import com.hfstudio.minopp.game.CardFace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.entity.RenderArmorStand;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.Item;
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
    public static void register(ModelRegistryEvent event) {
        for (Item item : new Item[]{Item.getItemFromBlock(Mino.TABLE), Mino.HAND, Mino.COUPON}) {
            ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
        }
        RenderingRegistry.registerEntityRenderingHandler(TableBot.class, RenderArmorStand::new);
        ClientRegistry.bindTileEntitySpecialRenderer(BlockEntityMinoTable.class, new ClientModels());
    }

    public static void drawFace(CardFace face, int x, int y) {
        String symbol = face.type().numbered && !face.type().customSymbol ? "num_" + face.number : "symbol_" + face.type().symbol;
        GlStateManager.color(1, 1, 1, 1);
        draw("frame_" + face.color.id(), x, y);
        draw(symbol, x, y);
    }

    private static void draw(String layer, int x, int y) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(Mino.id("textures/cards/classic/" + layer + ".png"));
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 12, 16, 12, 16);
    }

    @Override
    public void render(BlockEntityMinoTable table, double x, double y, double z, float partial, int stage, float alpha) {
        if (!MinoConfig.display.showTableCards || table.topFace() == null) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 1.25, y + 0.95, z + 1.25);
        GlStateManager.rotate(90, 1, 0, 0);
        GlStateManager.scale(0.035, 0.035, 0.035);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        drawFace(table.topFace(), 0, 0);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }
}
