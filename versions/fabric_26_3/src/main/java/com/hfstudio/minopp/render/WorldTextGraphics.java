package com.hfstudio.minopp.render;

import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.feature.TextFeatureRenderer.Content;
import net.minecraft.client.renderer.feature.TextFeatureRenderer.Submit;
import net.minecraft.util.FormattedCharSequence;
import net.fabricmc.fabric.api.client.rendering.v1.SubmitRenderPhases;
import net.fabricmc.fabric.api.client.rendering.v1.FabricOrderedSubmitNodeCollector;
import org.joml.Matrix4f;
import com.hfstudio.minopp.gui.PlatformText;
import com.mojang.blaze3d.vertex.PoseStack;

public class WorldTextGraphics {
    private WorldTextGraphics() {
    }

    public static void text(FormattedCharSequence text, float x, float y, int color, boolean shadow,
                            DisplayMode mode, int light, PoseStack pose, OrderedSubmitNodeCollector collector) {
        ((FabricOrderedSubmitNodeCollector) collector).submitCustom(SubmitRenderPhases.TRANSLUCENT_CUSTOM_GEOMETRY,
                new Submit(new Matrix4f(pose.last().pose()), mode, light,
                        new Content.Text(x, y, text, shadow, PlatformText.fontColor(color), 0, 0)));
    }

    public static void background(float x0, float y0, float x1, float y1, int color,
                                  DisplayMode mode, int light, PoseStack pose, OrderedSubmitNodeCollector collector) {
        ((FabricOrderedSubmitNodeCollector) collector).submitCustom(SubmitRenderPhases.TRANSLUCENT_CUSTOM_GEOMETRY,
                new Submit(new Matrix4f(pose.last().pose()), mode, light,
                        new Content.StandaloneBackground(x0, y0, x1, y1, color)));
    }
}
