package com.hfstudio.minopp.render;

import com.hfstudio.minopp.render.EffectScene.Mesh;
import com.hfstudio.minopp.render.EffectScene.Text;
import com.hfstudio.minopp.render.EffectScene.Facing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;

public class EffectGraphics implements EffectScene.Canvas {
    private final PoseStack pose;
    private final MultiBufferSource buffers;

    private EffectGraphics(PoseStack pose, MultiBufferSource buffers) {
        this.pose = pose;
        this.buffers = buffers;
    }

    public static void draw(EffectScene scene, PoseStack pose, MultiBufferSource buffers) {
        WorldBuffers.flush(buffers);
        scene.draw(new EffectGraphics(pose, buffers));
    }

    @Override
    public void mesh(Mesh mesh) {
        pose.pushPose();
        pose.translate(mesh.x(), mesh.y(), mesh.z());
        if (mesh.facing() == Facing.CAMERA) {
            pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            // Convert the native camera basis to Classic's mirrored XY billboard.
            pose.scale(1, 1, -1);
        } else if (mesh.facing() == Facing.HORIZONTAL)
            pose.mulPose(Axis.YP.rotationDegrees(-Minecraft.getInstance().gameRenderer.getMainCamera().getYRot()));
        EffectVertices.draw(mesh.geometry(), pose, buffers);
        pose.popPose();
    }

    @Override
    public void text(Text text) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(text.x(), text.y(), text.z());
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(1, 1, -1);
        pose.mulPose(Axis.ZP.rotationDegrees(text.tilt()));
        pose.scale(text.scale(), -text.scale(), text.scale());
        int left = -mc.font.width(text.value()) / 2;
        pose.pushPose();
        pose.translate(.9f, .9f, .3f);
        mc.font.drawInBatch(text.value(), left, -4, text.color() & 0xFF000000 | 0x2A1000, false,
                pose.last().pose(), buffers, DisplayMode.NORMAL, 0, 0xF000F0);
        flush();
        pose.popPose();
        mc.font.drawInBatch(text.value(), left, -4, text.color(), false, pose.last().pose(), buffers,
                DisplayMode.NORMAL, 0, 0xF000F0);
        flush();
        pose.popPose();
    }

    private void flush() {
        WorldBuffers.flush(buffers);
    }
}
