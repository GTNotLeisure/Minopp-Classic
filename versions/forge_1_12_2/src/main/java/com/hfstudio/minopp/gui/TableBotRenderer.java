package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.entity.TableBot;
import com.hfstudio.minopp.render.BotSkins;
import com.hfstudio.minopp.render.ClassicBotModel;
import com.hfstudio.minopp.render.ClassicBotHeldItemLayer;
import net.minecraft.client.model.ModelBiped.ArmPose;
import net.minecraft.util.EnumHandSide;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.util.ResourceLocation;

public class TableBotRenderer extends RenderBiped<TableBot> {
    public TableBotRenderer(RenderManager manager) {
        super(manager, new ClassicBotModel(), 0.5F);
        layerRenderers.removeIf(layer -> layer.getClass() == LayerHeldItem.class);
        addLayer(new ClassicBotHeldItemLayer(this));
    }

    @Override
    protected ResourceLocation getEntityTexture(TableBot bot) {
        return BotSkins.get(bot.getSkin()).texture();
    }

    @Override
    public void doRender(TableBot bot, double x, double y, double z, float yaw, float partialTick) {
        ClassicBotModel model = (ClassicBotModel) mainModel;
        boolean right = bot.getPrimaryHand() == EnumHandSide.RIGHT;
        model.rightArmPose = (right ? bot.getHeldItemMainhand() : bot.getHeldItemOffhand()).isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
        model.leftArmPose = (right ? bot.getHeldItemOffhand() : bot.getHeldItemMainhand()).isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
        super.doRender(bot, x, y - (bot.isSneaking() ? .125 : 0), z, yaw, partialTick);
    }
}
