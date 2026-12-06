package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.FeatureRenderer;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import net.minecraft.client.renderer.feature.phase.FeatureRenderPhase;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.oit.OitStage;
import net.fabricmc.fabric.api.client.rendering.v1.FeatureRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.SubmitRenderPhases;
import net.fabricmc.fabric.api.client.rendering.v1.FabricOrderedSubmitNodeCollector;

public class WorldFeatureRenderer implements FeatureRenderer<WorldFeatureRenderer.Submit> {
    private static final FeatureRendererType<Submit> TYPE = FeatureRendererType.create("Minopp ordered world");
    private final CustomFeatureRenderer geometry = new CustomFeatureRenderer();
    private final TextFeatureRenderer text = new TextFeatureRenderer();
    private final ItemFeatureRenderer items = new ItemFeatureRenderer();
    private final List<List<Draw<?>>> groups = new ArrayList<>();
    private int geometryGroup, textGroup, itemGroup;

    public record Submit(List<SubmitNode> layers) implements SubmitNode {
        public Submit {
            layers = List.copyOf(layers);
        }

        @Override
        public FeatureRendererType<Submit> featureType() {
            return TYPE;
        }
    }

    private record Draw<S extends SubmitNode>(FeatureRenderer<S> renderer, int group, List<S> submits) {
        private void execute(FeatureFrameContext context, RenderPass pass) {
            renderer.executeGroup(context, null, pass, group, submits, true);
        }
    }

    public static void register() {
        FeatureRendererRegistry.register(TYPE, WorldFeatureRenderer::new);
    }

    public static void submit(SubmitNodeStorage layers, SubmitNodeCollector collector) {
        List<SubmitNode> ordered = new ArrayList<>();
        FeatureRenderPhase.Output output = new FeatureRenderPhase.Output() {
            @Override
            public void accept(SubmitNode submit, boolean strictlyOrdered) {
                ordered.add(submit);
            }

            @Override
            public <S extends SubmitNode> void acceptFeatureGroup(FeatureRendererType<S> type, Collection<S> submits,
                                                                  boolean strictlyOrdered) {
                ordered.addAll(submits);
            }
        };
        layers.drainPhases(phase -> phase.sortInto(output));
        ((FabricOrderedSubmitNodeCollector) collector.order(0)).submitCustom(SubmitRenderPhases.SOLID, new Submit(ordered));
    }

    @Override
    public void prepareGroup(FeatureFrameContext context, List<Submit> submits, boolean strictlyOrdered) {
        List<Draw<?>> draws = new ArrayList<>();
        for (Submit submit : submits) {
            for (SubmitNode layer : submit.layers()) {
                switch (layer) {
                    case CustomFeatureRenderer.Submit mesh ->
                            draws.add(prepare(context, geometry, geometryGroup++, List.of(mesh)));
                    case TextFeatureRenderer.Submit glyphs ->
                            draws.add(prepare(context, text, textGroup++, List.of(glyphs)));
                    case ItemFeatureRenderer.Submit item ->
                            draws.add(prepare(context, items, itemGroup++, List.of(item)));
                    default ->
                            throw new IllegalArgumentException("Unsupported ordered world feature: " + layer.featureType());
                }
            }
        }
        groups.add(draws);
    }

    private static <S extends SubmitNode> Draw<S> prepare(FeatureFrameContext context, FeatureRenderer<S> renderer,
                                                          int group, List<S> submits) {
        renderer.prepareGroup(context, submits, true);
        return new Draw<>(renderer, group, submits);
    }

    @Override
    public void executeGroup(FeatureFrameContext context, OitStage stage, RenderPass pass, int groupIndex,
                             List<Submit> submits, boolean strictlyOrdered) {
        for (Draw<?> draw : groups.get(groupIndex)) draw.execute(context, pass);
    }

    @Override
    public void finishExecute(FeatureFrameContext context) {
        geometry.finishExecute(context);
        text.finishExecute(context);
        items.finishExecute(context);
        groups.clear();
        geometryGroup = textGroup = itemGroup = 0;
    }
}
