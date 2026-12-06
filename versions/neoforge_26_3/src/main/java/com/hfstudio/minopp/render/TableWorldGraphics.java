package com.hfstudio.minopp.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.hfstudio.minopp.gui.RevealedWorldTargets;
import com.hfstudio.minopp.gui.PlatformText;
import com.hfstudio.minopp.render.TableWorldView.PlayerMarker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;

public class TableWorldGraphics {
    private TableWorldGraphics() {
    }

    public static void revealed(RevealedWorldTargets.Scene scene, PoseStack pose, OrderedSubmitNodeCollector collector) {
        if (scene.markers().isEmpty()) return;
        collector.submitCustomGeometry(pose, ColorPickerPipeline.TARGET, (transform, out) ->
                RevealedWorldTargets.LOCAL.lines(scene, (x0, y0, z0, x1, y1, z1, color, width) -> {
                    float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
                    float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                    out.addVertex(transform.pose(), x0, y0, z0).setColor(color).setNormal(transform, dx / length, dy / length, dz / length).setLineWidth(width);
                    out.addVertex(transform.pose(), x1, y1, z1).setColor(color).setNormal(transform, dx / length, dy / length, dz / length).setLineWidth(width);
                }));
    }

    public static int draw(TableWorldView view, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        return draw(view, pose, collector, camera, 0);
    }

    public static int draw(TableWorldView view, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, int firstOrder) {
        if (view == TableWorldView.EMPTY) return firstOrder;
        int order = label(view.topLabel(), 1.5f, 1.11f, 1.5f, .009f, 0xFFFFFFFF, true, pose, collector, camera, firstOrder);
        order = EffectGraphics.draw(view.effects(), pose, collector, camera, order - 1) + 1;
        mesh(view.scene().trail(), pose, collector.order(order++), false);
        mesh(view.scene().arrows(), pose, collector.order(order), true);
        return order;
    }

    public static void marker(PlayerMarker marker, PoseStack pose, OrderedSubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(marker.x() - camera.pos.x, marker.y() - camera.pos.y, marker.z() - camera.pos.z);
        var scene = marker.scene();
        mesh(scene.arrows(), pose, collector, true);
        if (scene.flash() > 0) {
            var head = scene.head();
            int color = (int) (255 * scene.flash()) << 24 | marker.color() & 0xFFFFFF;
            float scale = Math.min(.018f, 1.8f / Math.max(1, Minecraft.getInstance().font.width(marker.label())));
            label(marker.label(), head.x(), head.y() + .8f, head.z(), scale, color, false, pose, collector, camera);
        }
        pose.popPose();
    }

    public static void marker(PlayerMarker marker, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, int firstOrder) {
        pose.pushPose();
        pose.translate(marker.x() - camera.pos.x, marker.y() - camera.pos.y, marker.z() - camera.pos.z);
        var scene = marker.scene();
        mesh(scene.arrows(), pose, collector.order(firstOrder), true);
        if (scene.flash() > 0) {
            var head = scene.head();
            int color = (int) (255 * scene.flash()) << 24 | marker.color() & 0xFFFFFF;
            float scale = Math.min(.018f, 1.8f / Math.max(1, Minecraft.getInstance().font.width(marker.label())));
            markerLabel(marker.label(), head.x(), head.y() + .8f, head.z(), scale, color, pose, collector, camera, firstOrder + 1);
        }
        pose.popPose();
    }

    private static void mesh(WorldMesh mesh, PoseStack pose, OrderedSubmitNodeCollector collector, boolean depthWrite) {
        collector.submitCustomGeometry(pose, depthWrite ? ColorPickerPipeline.FILL : ColorPickerPipeline.PILE_FRAME,
                (transform, out) -> mesh.emit((x, y, z, color) -> out.addVertex(transform.pose(), x, y, z).setColor(color)));
    }

    private static void label(Component text, float x, float y, float z, float scale, int color, boolean layered,
                              PoseStack pose, OrderedSubmitNodeCollector collector, CameraRenderState camera) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(x, y, z);
        pose.rotate(camera.orientation);
        pose.scale(scale, -scale, layered ? -scale : scale);
        int width = mc.font.width(text), left = -width / 2;
        int background = layered ? (int) ((mc.options.chatOpacity().get() * .25f + .1f) * 255) << 24
                : (int) ((color >>> 24) * .4f) << 24;
        collector.submitTextBackground(pose, left - (layered ? 1 : 2), layered ? -1 : 0,
                layered ? width / 2 + 1 : left + width + 2, layered ? 8 : mc.font.lineHeight, background, DisplayMode.SEE_THROUGH, 0xF000F0);
        collector.submitText(pose, left, 0, text.getVisualOrderText(), !layered, DisplayMode.SEE_THROUGH, 0xF000F0,
                PlatformText.fontColor(layered ? 0x20FFFFFF : color), 0, 0);
        if (layered)
            collector.submitText(pose, left, 0, text.getVisualOrderText(), false, DisplayMode.NORMAL, 0xF000F0,
                    PlatformText.fontColor(color), 0, 0);
        pose.popPose();
    }

    private static int label(Component text, float x, float y, float z, float scale, int color, boolean layered,
                             PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, int firstOrder) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(x, y, z);
        pose.rotate(camera.orientation);
        pose.scale(scale, -scale, layered ? -scale : scale);
        int width = mc.font.width(text), left = -width / 2;
        int background = layered ? (int) ((mc.options.chatOpacity().get() * .25f + .1f) * 255) << 24
                : (int) ((color >>> 24) * .4f) << 24;
        int order = firstOrder;
        WorldTextGraphics.background(left - (layered ? 1 : 2), layered ? -1 : 0,
                layered ? width / 2 + 1 : left + width + 2, layered ? 8 : mc.font.lineHeight,
                background, DisplayMode.SEE_THROUGH, 0xF000F0, pose, collector.order(order++));
        var glyphs = text.getVisualOrderText();
        WorldTextGraphics.text(glyphs, left, 0, layered ? 0x20FFFFFF : color, !layered,
                DisplayMode.SEE_THROUGH, 0xF000F0, pose, collector.order(order++));
        if (layered)
            WorldTextGraphics.text(glyphs, left, 0, color, false, DisplayMode.NORMAL, 0xF000F0,
                    pose, collector.order(order++));
        pose.popPose();
        return order;
    }

    private static void markerLabel(Component text, float x, float y, float z, float scale, int color,
                                    PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, int firstOrder) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(x, y, z);
        pose.rotate(camera.orientation);
        pose.scale(scale, -scale, scale);
        int width = mc.font.width(text), left = -width / 2;
        WorldTextGraphics.background(left - 2, 0, left + width + 2, mc.font.lineHeight,
                (int) ((color >>> 24) * .4f) << 24, DisplayMode.SEE_THROUGH, 0xF000F0,
                pose, collector.order(firstOrder));
        WorldTextGraphics.text(text.getVisualOrderText(), left, 0, color, true, DisplayMode.SEE_THROUGH,
                0xF000F0, pose, collector.order(firstOrder + 1));
        pose.popPose();
    }
}
