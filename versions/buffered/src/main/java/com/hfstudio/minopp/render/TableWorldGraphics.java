package com.hfstudio.minopp.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.hfstudio.minopp.gui.RevealedWorldTargets;
import com.hfstudio.minopp.render.ColorPickerMesh.Projection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.network.chat.Component;

public class TableWorldGraphics {
    private TableWorldGraphics() {
    }

    public static void revealed(RevealedWorldTargets.Scene scene, Projection projection, PoseStack pose, MultiBufferSource buffers) {
        RevealedWorldTargets.Scene visible = RevealedWorldTargets.LOCAL.project(scene, projection);
        RevealedWorldTargets.LOCAL.lines(visible, (x0, y0, z0, x1, y1, z1, color, width) -> {
            TableTargetGraphics.line(pose, buffers, x0, y0, z0, x1, y1, z1, color, width);
        });
    }

    public static void draw(TableWorldView view, PoseStack pose, MultiBufferSource buffers) {
        if (view == TableWorldView.EMPTY) return;
        label(view.topLabel(), 1.5f, 1.11f, 1.5f, .009f, 0xFFFFFFFF, true, pose, buffers);
        EffectGraphics.draw(view.effects(), pose, buffers);
        TableCardGraphics.draw(view.scene().trail(), pose, buffers, false);
        TableCardGraphics.draw(view.scene().arrows(), pose, buffers, true);
        WorldBuffers.flush(buffers);
    }

    public static void markers(float partialTick, PoseStack pose, Camera camera, MultiBufferSource buffers) {
        if (buffers instanceof BufferSource source) {
            try (WorldBuffers ordered = new WorldBuffers(source)) {
                drawMarkers(partialTick, pose, camera, ordered);
            }
        } else drawMarkers(partialTick, pose, camera, buffers);
    }

    private static void drawMarkers(float partialTick, PoseStack pose, Camera camera, MultiBufferSource buffers) {
        var eye = camera.getPosition();
        for (var marker : TableWorldView.markers(partialTick)) {
            pose.pushPose();
            pose.translate(marker.x() - eye.x, marker.y() - eye.y, marker.z() - eye.z);
            var scene = marker.scene();
            TableCardGraphics.draw(scene.arrows(), pose, buffers, true);
            if (scene.flash() > 0) {
                var head = scene.head();
                int color = (int) (255 * scene.flash()) << 24 | marker.color() & 0xFFFFFF;
                float scale = Math.min(.018f, 1.8f / Math.max(1, Minecraft.getInstance().font.width(marker.label())));
                label(marker.label(), head.x(), head.y() + .8f, head.z(), scale, color, false, pose, buffers);
            }
            WorldBuffers.flush(buffers);
            pose.popPose();
        }
    }

    private static void label(Component text, float x, float y, float z, float scale, int color, boolean layered,
                              PoseStack pose, MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(scale, -scale, layered ? -scale : scale);
        int width = mc.font.width(text), left = -width / 2;
        int background = layered ? (int) ((mc.options.chatOpacity().get() * .25f + .1f) * 255) << 24
                : (int) ((color >>> 24) * .4f) << 24;
        TableCardGraphics.background(pose, buffers, left - (layered ? 1 : 2), layered ? -1 : 0,
                layered ? width / 2 + 1 : left + width + 2, layered ? 8 : mc.font.lineHeight, background);
        mc.font.drawInBatch(text, left, 0, layered ? 0x20FFFFFF : color, !layered, pose.last().pose(), buffers,
                DisplayMode.SEE_THROUGH, 0, 0xF000F0);
        if (layered)
            mc.font.drawInBatch(text, left, 0, color, false, pose.last().pose(), buffers, DisplayMode.NORMAL, 0, 0xF000F0);
        pose.popPose();
    }
}
