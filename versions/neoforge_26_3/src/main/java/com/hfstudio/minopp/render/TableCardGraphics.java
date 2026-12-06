package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.SettingsResources;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;

public class TableCardGraphics {
    private TableCardGraphics() {
    }

    public static void draw(CardMesh mesh, PoseStack pose, OrderedSubmitNodeCollector collector, int light, int overlay) {
        for (CardMesh.Batch batch : mesh.batches()) draw(batch, pose, collector, light, overlay);
    }

    public static int draw(CardMesh mesh, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int firstOrder) {
        int order = firstOrder;
        for (CardMesh.Batch batch : mesh.batches()) draw(batch, pose, collector.order(order++), light, overlay);
        return order;
    }

    private static void draw(CardMesh.Batch batch, PoseStack pose, OrderedSubmitNodeCollector collector, int light, int overlay) {
        collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(SettingsResources.id(batch.texture())), (transform, out) ->
                batch.emit((x, y, z, u, v, color, nx, ny, nz) -> out.addVertex(transform.pose(), x, y, z).setColor(color)
                        .setUv(u, v).setOverlay(overlay).setLight(light).setNormal(transform, nx, ny, nz)));
    }

    public static void outline(CardMesh mesh, PoseStack pose, SubmitNodeCollector collector, int color) {
        for (CardMesh.Batch batch : mesh.batches())
            collector.submitCustomGeometry(pose, RenderTypes.outline(SettingsResources.id(batch.texture())), (transform, out) ->
                    batch.emit((x, y, z, u, v, tint, nx, ny, nz) ->
                            out.addVertex(transform.pose(), x, y, z).setColor(color).setUv(u, v)));
    }
}
