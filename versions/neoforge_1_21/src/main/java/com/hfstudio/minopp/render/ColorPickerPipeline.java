package com.hfstudio.minopp.render;

import java.util.OptionalDouble;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.renderer.RenderStateShard.LineStateShard;
import net.minecraft.client.renderer.RenderType;

public class ColorPickerPipeline extends RenderType {
    public static final RenderType FILL = create("minopp_color_picker", DefaultVertexFormat.POSITION_COLOR,
            Mode.QUADS, 32768, false, false, CompositeState.builder().setShaderState(new ShaderStateShard(WorldShaders::color))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).createCompositeState(false));
    public static final RenderType PILE_FRAME = create("minopp_draw_pile_frame", DefaultVertexFormat.POSITION_COLOR,
            Mode.QUADS, 32768, false, false, CompositeState.builder().setShaderState(new ShaderStateShard(WorldShaders::color))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    public static final RenderType OUTLINE = create("minopp_color_picker_outline", DefaultVertexFormat.POSITION_COLOR_NORMAL,
            Mode.LINES, 1536, false, false, CompositeState.builder().setShaderState(RENDERTYPE_LINES_SHADER)
                    .setLineState(new LineStateShard(OptionalDouble.of(2))).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL).createCompositeState(false));

    public static final RenderType TARGET_OUTLINE = targetOutline("minopp_revealed_target", 1);
    public static final RenderType TARGET_HOVER = targetOutline("minopp_revealed_target_hover", 2);

    private static RenderType targetOutline(String name, double width) {
        return create(name, DefaultVertexFormat.POSITION_COLOR_NORMAL, Mode.LINES, 1536, false, false,
                CompositeState.builder().setShaderState(RENDERTYPE_LINES_SHADER)
                        .setLineState(new LineStateShard(OptionalDouble.of(width))).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }

    private ColorPickerPipeline(String name, VertexFormat format, Mode mode, int size,
                                boolean affectsCrumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, affectsCrumbling, sort, setup, clear);
    }
}
