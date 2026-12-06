package com.hfstudio.minopp.render;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

import com.hfstudio.minopp.render.TableWorldView.PlayerMarker;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher.PreparedFrame;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.AfterLevel;
import org.joml.Matrix4fStack;

public class PlayerMarkerRenderer {
    private static final ContextKey<List<PlayerMarker>> PLAYER_MARKERS =
            new ContextKey<>(Identifier.fromNamespaceAndPath("minopp", "player_markers"));
    private static final SubmitNodeStorage SUBMITS = new SubmitNodeStorage();

    private PlayerMarkerRenderer() {
    }

    public static void extract(ExtractLevelRenderStateEvent event) {
        event.getRenderState().setRenderData(PLAYER_MARKERS,
                TableWorldView.markers(event.getDeltaTracker().getGameTimeDeltaPartialTick(false)));
    }

    public static void render(AfterLevel event) {
        List<PlayerMarker> markers = event.getLevelRenderState().getRenderData(PLAYER_MARKERS);
        if (markers.isEmpty()) return;
        var renderer = Minecraft.getInstance().gameRenderer;
        var target = renderer.mainRenderTarget();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix().mul(event.getModelViewMatrix());
        try {
            for (PlayerMarker marker : markers) {
                TableWorldGraphics.marker(marker, event.getPoseStack(), SUBMITS,
                        event.getLevelRenderState().cameraRenderState, 0);
                try (PreparedFrame frame = renderer.featureRenderDispatcher().prepareFrame(SUBMITS);
                     RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                             () -> "Minopp player marker", target.getColorTextureView(), Optional.empty(),
                             target.getDepthTextureView(), OptionalDouble.empty())) {
                    RenderSystem.bindDefaultUniforms(pass);
                    FeatureRenderDispatcher.renderAllFeatures(pass, frame);
                }
            }
        } finally {
            modelView.popMatrix();
        }
    }
}
