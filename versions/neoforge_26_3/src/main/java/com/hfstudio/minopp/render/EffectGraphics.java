package com.hfstudio.minopp.render;

import com.hfstudio.minopp.render.EffectScene.Mesh;
import com.hfstudio.minopp.render.EffectScene.Text;
import com.hfstudio.minopp.render.EffectScene.Facing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;

public class EffectGraphics implements EffectScene.Canvas {
    private final PoseStack pose;
    private final SubmitNodeCollector collector;
    private final CameraRenderState camera;
    private int order;

    private EffectGraphics(PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        this.pose = pose;
        this.collector = collector;
        this.camera = camera;
    }

    public static int draw(EffectScene scene, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        return draw(scene, pose, collector, camera, 0);
    }

    public static int draw(EffectScene scene, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, int previousOrder) {
        EffectGraphics graphics = new EffectGraphics(pose, collector, camera);
        graphics.order = previousOrder;
        scene.draw(graphics);
        return graphics.order;
    }

    @Override
    public void mesh(Mesh mesh) {
        pose.pushPose();
        pose.translate(mesh.x(), mesh.y(), mesh.z());
        if (mesh.facing() == Facing.CAMERA) {
            pose.rotate(camera.orientation);
            pose.scale(1, 1, -1);
        } else if (mesh.facing() == Facing.HORIZONTAL) pose.rotate(Axis.YP.rotationDegrees(-camera.yRot));
        for (EffectMesh.Batch batch : mesh.geometry().batches())
            collector.order(++order).submitCustomGeometry(pose, EffectPipeline.type(batch), (transform, out) ->
                    batch.emit((x, y, z, u, v, color) -> {
                        out.addVertex(transform.pose(), x, y, z).setColor(color);
                        if (batch.texture() != null) out.setUv(u, v);
                    }));
        pose.popPose();
    }

    @Override
    public void text(Text text) {
        var font = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(text.x(), text.y(), text.z());
        pose.rotate(camera.orientation);
        pose.scale(1, 1, -1);
        pose.rotate(Axis.ZP.rotationDegrees(text.tilt()));
        pose.scale(text.scale(), -text.scale(), text.scale());
        int left = -font.width(text.value()) / 2;
        var glyphs = Component.literal(text.value()).getVisualOrderText();
        pose.pushPose();
        pose.translate(.9f, .9f, .3f);
        WorldTextGraphics.text(glyphs, left, -4, text.color() & 0xFF000000 | 0x2A1000, false,
                DisplayMode.NORMAL, 0xF000F0, pose, collector.order(++order));
        pose.popPose();
        WorldTextGraphics.text(glyphs, left, -4, text.color(), false,
                DisplayMode.NORMAL, 0xF000F0, pose, collector.order(++order));
        pose.popPose();
    }
}
