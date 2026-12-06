package com.hfstudio.minopp.render;

import java.util.function.Consumer;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public class ColorPickerPipeline {
    private static final Identifier COLOR_SHADER = Identifier.fromNamespaceAndPath("minopp", "core/world_color");
    private static final OitPipelineSet OIT_COLOR = OitPipelineSet.builder(
            Identifier.fromNamespaceAndPath("minopp", "world_color"),
            RenderPipeline.builder(RenderPipelines.OIT_DEBUG_FILLED_SNIPPET).withFragmentShader(COLOR_SHADER)).build();
    public static final RenderPipeline FILL_PIPELINE = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("minopp", "pipeline/color_picker"))
            .withFragmentShader(COLOR_SHADER)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true)).build();
    public static final RenderPipeline OUTLINE_PIPELINE = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("minopp", "pipeline/color_picker_outline"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true)).build();
    public static final RenderPipeline PILE_FRAME_PIPELINE = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("minopp", "pipeline/draw_pile_frame"))
            .withFragmentShader(COLOR_SHADER)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)).build();
    public static final RenderType PILE_FRAME = RenderType.create("minopp_draw_pile_frame",
            RenderSetup.builder(PILE_FRAME_PIPELINE).setOitPipelines(OIT_COLOR).createRenderSetup());
    public static final RenderType FILL = RenderType.create("minopp_color_picker",
            RenderSetup.builder(FILL_PIPELINE).setOitPipelines(OIT_COLOR).createRenderSetup());
    public static final RenderType OUTLINE = RenderType.create("minopp_color_picker_outline",
            RenderSetup.builder(OUTLINE_PIPELINE).setOitPipelines(RenderPipelines.OIT_LINES_TRANSLUCENT).createRenderSetup());

    public static final RenderPipeline TARGET_PIPELINE = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("minopp", "pipeline/revealed_target"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)).build();
    public static final RenderType TARGET = RenderType.create("minopp_revealed_target",
            RenderSetup.builder(TARGET_PIPELINE).setOitPipelines(RenderPipelines.OIT_LINES_TRANSLUCENT).createRenderSetup());

    private ColorPickerPipeline() {
    }

    public static void registerPipelines(Consumer<RenderPipeline> register, Consumer<OitPipelineSet> registerOit) {
        register.accept(FILL_PIPELINE);
        register.accept(PILE_FRAME_PIPELINE);
        register.accept(OUTLINE_PIPELINE);
        register.accept(TARGET_PIPELINE);
        registerOit.accept(OIT_COLOR);
    }
}
