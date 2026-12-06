package com.hfstudio.minopp.render;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.render.TableDropLayout.Offset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderEntityItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.ForgeHooksClient;

public class TableItemEntityRenderer extends Render<EntityItem> {
    private final RenderEntityItem nativeRenderer;
    private final RenderItem items;

    public TableItemEntityRenderer(RenderManager manager) {
        super(manager);
        items = Minecraft.getMinecraft().getRenderItem();
        nativeRenderer = new RenderEntityItem(manager, items);
        shadowSize = .15f;
        shadowOpaque = .75f;
    }

    @Override
    public void setRenderOutlines(boolean outlines) {
        super.setRenderOutlines(outlines);
        nativeRenderer.setRenderOutlines(outlines);
    }

    @Override
    public void doRender(EntityItem entity, double x, double y, double z, float yaw, float partialTick) {
        ItemStack stack = entity.getItem();
        Item item = stack.getItem();
        boolean table = item == Item.getItemFromBlock(Mino.TABLE);
        boolean flat = item == Mino.HAND || item == Mino.COUPON;
        if (!table && !flat) {
            nativeRenderer.doRender(entity, x, y, z, yaw, partialTick);
            return;
        }
        bindEntityTexture(entity);
        ITextureObject atlas = renderManager.renderEngine.getTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        atlas.setBlurMipmap(false, false);
        GlStateManager.enableRescaleNormal();
        GlStateManager.alphaFunc(516, .1f);
        GlStateManager.enableBlend();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.pushMatrix();
        IBakedModel model = items.getItemModelWithOverrides(stack, entity.world, null);
        boolean fast = flat && FlatIconGraphics.isFast();
        float bob = MathHelper.sin((entity.getAge() + partialTick) / 10 + entity.hoverStart) * .1f + .1f;
        GlStateManager.translate(x, y + bob + (fast ? 0 : .25f * model.getItemCameraTransforms().getTransform(TransformType.GROUND).scale.y), z);
        if (!fast)
            GlStateManager.rotate(((entity.getAge() + partialTick) / 20 + entity.hoverStart) * (180f / (float) Math.PI), 0, 1, 0);
        GlStateManager.color(1, 1, 1, 1);
        if (renderOutlines) {
            GlStateManager.enableColorMaterial();
            GlStateManager.enableOutlineMode(getTeamColor(entity));
        }
        int copies = fast ? FlatDropLayout.fastCopies(stack.getCount())
                : table ? TableDropLayout.copies(stack.getCount()) : FlatDropLayout.copies(stack.getCount());
        for (int copy = 0; copy < copies; copy++) {
            GlStateManager.pushMatrix();
            if (fast) {
                var offset = FlatDropLayout.fastOffset(copy);
                GlStateManager.translate(offset.x(), offset.y(), offset.z());
                GlStateManager.rotate(180 - renderManager.playerViewY, 0, 1, 0);
                FlatIconGraphics.draw(stack, model, TransformType.GROUND);
            } else if (table) {
                Offset offset = TableDropLayout.offset(copy);
                GlStateManager.translate(offset.x(), offset.y(), offset.z());
            } else {
                var offset = FlatDropLayout.offset(copies, copy);
                GlStateManager.translate(offset.x(), offset.y(), offset.z());
            }
            if (!fast) {
                IBakedModel transformed = ForgeHooksClient.handleCameraTransforms(model, TransformType.GROUND, false);
                items.renderItem(stack, transformed);
            }
            GlStateManager.popMatrix();
        }
        if (renderOutlines) {
            GlStateManager.disableOutlineMode();
            GlStateManager.disableColorMaterial();
        }
        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableBlend();
        bindEntityTexture(entity);
        atlas.restoreLastBlurMipmap();
        super.doRender(entity, x, y, z, yaw, partialTick);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityItem entity) {
        return TextureMap.LOCATION_BLOCKS_TEXTURE;
    }
}
