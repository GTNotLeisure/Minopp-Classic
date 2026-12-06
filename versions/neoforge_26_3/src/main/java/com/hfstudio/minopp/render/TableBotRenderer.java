package com.hfstudio.minopp.render;

import com.hfstudio.minopp.entity.TableBot;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.Identifier;

public class TableBotRenderer extends MobRenderer<TableBot, BotRenderState, ClassicBotModel> {
    public TableBotRenderer(EntityRendererProvider.Context context) {
        super(context, new ClassicBotModel(context.bakeLayer(ClassicBotModel.LAYER)), 0.5F);
        addLayer(new ItemInHandLayer<>(this));
    }

    @Override
    public BotRenderState createRenderState() {
        return new BotRenderState();
    }

    @Override
    public Identifier getTextureLocation(BotRenderState state) {
        return state.skin.body().texturePath();
    }

    @Override
    public void submit(BotRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        if (state.isCrouching) pose.translate(0, -.125, 0);
        super.submit(state, pose, collector, camera);
        pose.popPose();
    }

    @Override
    public void extractRenderState(TableBot bot, BotRenderState state, float partialTick) {
        super.extractRenderState(bot, state, partialTick);
        HumanoidMobRenderer.extractHumanoidRenderState(bot, state, partialTick, itemModelResolver);
        state.skin = BotSkins.get(bot.getSkin());
        state.rightArmPose = state.rightHandItemStack.isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
        state.leftArmPose = state.leftHandItemStack.isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
    }
}
