package com.hfstudio.minopp.render;

import com.hfstudio.minopp.entity.TableBot;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

public class TableBotRenderer extends MobRenderer<TableBot, ClassicBotModel> {
    public TableBotRenderer(EntityRendererProvider.Context context) {
        super(context, new ClassicBotModel(context.bakeLayer(ClassicBotModel.LAYER)), 0.5F);
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(TableBot bot) {
        return BotSkins.get(bot.getSkin()).texture();
    }

    @Override
    public void render(TableBot bot, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean right = bot.getMainArm() == HumanoidArm.RIGHT;
        model.rightArmPose = (right ? bot.getMainHandItem() : bot.getOffhandItem()).isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
        model.leftArmPose = (right ? bot.getOffhandItem() : bot.getMainHandItem()).isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
        pose.pushPose();
        if (bot.isCrouching()) pose.translate(0, -.125, 0);
        super.render(bot, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }
}
