package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.render.TableFramePose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemFrameRenderer.class)
public abstract class ItemFrameMixin {
    @Unique
    private static final RenderStateDataKey<Boolean> MINOPP_FLAT_ICON = RenderStateDataKey.create(() -> "minopp:flat_icon_frame");

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ItemFrame;Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;F)V", at = @At("TAIL"))
    private void minopp$extract(ItemFrame frame, ItemFrameRenderState state, float partialTick, CallbackInfo callback) {
        state.setData(MINOPP_FLAT_ICON, frame.getItem().is(Mino.HAND.get()) || frame.getItem().is(Mino.COUPON.get()));
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V", ordinal = 3))
    private void minopp$offset(ItemFrameRenderState state, PoseStack pose, SubmitNodeCollector collector,
                               CameraRenderState camera, CallbackInfo callback) {
        if (Boolean.TRUE.equals(state.getData(MINOPP_FLAT_ICON)))
            pose.translate(TableFramePose.beforeX(state.rotation), TableFramePose.beforeY(state.rotation), 0);
    }
}
