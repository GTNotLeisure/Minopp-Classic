package com.hfstudio.minopp.render;

import java.util.List;

import com.hfstudio.minopp.render.TableWorldView.PlayerMarker;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;

public class PlayerMarkerRenderer {
    private static final RenderStateDataKey<List<PlayerMarker>> MARKERS = RenderStateDataKey.create(() -> "minopp:player_markers");

    private PlayerMarkerRenderer() {
    }

    public static void extract(LevelExtractionContext context) {
        context.levelState().setData(MARKERS, List.copyOf(TableWorldView.markers(context.deltaTracker().getGameTimeDeltaPartialTick(false))));
    }

    public static void render(LevelRenderContext context) {
        for (PlayerMarker marker : context.levelState().getDataOrDefault(MARKERS, List.of()))
            TableWorldGraphics.marker(marker, context.poseStack(), context.submitNodeCollector(), context.levelState().cameraRenderState, 0);
    }
}
