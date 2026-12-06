package com.hfstudio.minopp.render;

import com.hfstudio.minopp.Mino;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.RenderItemInFrameEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@EventBusSubscriber(modid = "minopp", value = Side.CLIENT)
public class TableItemFrames {
    @SubscribeEvent
    public static void render(RenderItemInFrameEvent event) {
        Item item = event.getItem().getItem();
        if (item != Item.getItemFromBlock(Mino.TABLE) && item != Mino.HAND && item != Mino.COUPON) return;
        int rotation = event.getEntityItemFrame().getRotation();
        GlStateManager.translate(TableFramePose.x(rotation), TableFramePose.y(rotation), 0);
        if (item != Item.getItemFromBlock(Mino.TABLE) && FlatIconGraphics.isFast()) {
            Minecraft minecraft = Minecraft.getMinecraft();
            var stack = event.getItem();
            var model = minecraft.getRenderItem().getItemModelWithOverrides(stack, event.getEntityItemFrame().world, null);
            minecraft.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            ITextureObject atlas = minecraft.getTextureManager().getTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            atlas.setBlurMipmap(false, false);
            GlStateManager.pushMatrix();
            GlStateManager.scale(.5f, .5f, .5f);
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableRescaleNormal();
            GlStateManager.alphaFunc(516, .1f);
            RenderHelper.enableStandardItemLighting();
            FlatIconGraphics.draw(stack, model, TransformType.FIXED);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.popMatrix();
            atlas.restoreLastBlurMipmap();
            event.setCanceled(true);
        }
    }
}
