package com.hfstudio.minopp.render;

import com.hfstudio.minopp.block.MinoTableEntity;
import com.hfstudio.minopp.gui.ColorChoice;
import com.hfstudio.minopp.gui.RevealedWorldTargets;
import com.hfstudio.minopp.gui.SettingsThemes;
import com.hfstudio.minopp.gui.ColorPickerInput;
import com.hfstudio.minopp.gui.TablePileInput;
import com.hfstudio.minopp.render.ColorPickerMesh.Projection;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.world.phys.AABB;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.LightCoordsUtil;

public class TableRenderer implements BlockEntityRenderer<MinoTableEntity, TableRenderer.State> {

    private final Map<MinoTableEntity, TableCardMesh.Cache> cards = new WeakHashMap<>();
    private final Map<MinoTableEntity, ColorPickerGeometry> pickers = new WeakHashMap<>();
    private final SubmitNodeStorage layers = new SubmitNodeStorage();

    public TableRenderer(Context context) {

    }

    public static class State extends BlockEntityRenderState {
        private CardMesh cards;
        private CardMesh flights;
        private ColorPickerMesh picker;
        private boolean pileHighlighted;
        private long extractedAt;
        private TableWorldView world;
        private RevealedWorldTargets.Scene revealed = RevealedWorldTargets.Scene.EMPTY;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MinoTableEntity table, State state, float partialTick, Vec3 camera, CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(table, state, partialTick, camera, breaking);
        state.pileHighlighted = TablePileState.highlighted(table, Minecraft.getInstance().gui.screen() == null);
        state.extractedAt = System.currentTimeMillis();
        state.world = TableWorldView.capture(table, partialTick,
                Minecraft.getInstance().gui.screen() instanceof TableScreen screen && screen.isHandPanel());
        state.revealed = RevealedWorldTargets.Scene.EMPTY;
        state.lightCoords = LightCoordsUtil.getLightCoords(table.getLevel(), table.getBlockPos().above());
        extractPicker(table, state);
        var themes = SettingsThemes.INSTANCE;
        state.cards = cards.computeIfAbsent(table, key -> new TableCardMesh.Cache())
                .update(table.tableCards(), themes.selected().id(), themes::themeFor, TableCardArt.INSTANCE, themes.resourceRevision());
        state.flights = TableCardMesh.flight(table.handMotion().poses(System.currentTimeMillis()),
                themes.selected().id(), TableCardArt.INSTANCE);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int order = TableCardGraphics.draw(state.cards, pose, layers, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        if (state.pileHighlighted)
            layers.order(order++).submitCustomGeometry(pose, ColorPickerPipeline.PILE_FRAME, (transform, out) ->
                    TablePileFrame.draw((x, y, z, color) -> out.addVertex(transform.pose(), x, y, z).setColor(color), state.extractedAt));
        order = submitPicker(state, pose, layers, order);
        TableWorldGraphics.revealed(state.revealed, pose, layers.order(order++));
        order = TableWorldGraphics.draw(state.world, pose, layers, camera, order);
        TableCardGraphics.draw(state.flights, pose, layers, state.lightCoords, OverlayTexture.NO_OVERLAY, order + 1);
        WorldFeatureRenderer.submit(layers, collector);
    }

    @Override
    public AABB getRenderBoundingBox(MinoTableEntity table) {
        return new AABB(table.getBlockPos()).inflate(20);
    }

    private void extractPicker(MinoTableEntity table, State state) {
        Minecraft mc = Minecraft.getInstance();
        ColorPickerInput input = ColorPickerInput.activeAt(table.getBlockPos().asLong());
        ColorChoice choice = input == null || mc.player == null ? table.colorChoice() : input.choice(mc.player.getUUID());
        state.picker = pickers.computeIfAbsent(table, key -> new ColorPickerGeometry())
                .update(choice, input == null ? table.colorChoiceSince() : input.openedAt());
    }

    public static void projectInput(State state, CameraRenderState camera, int width, int height) {
        ColorPickerInput input = ColorPickerInput.activeAt(state.blockPos.asLong());
        TablePileInput pile = TablePileInput.activeAt(state.blockPos.asLong());
        if (input == null && pile == null && state.world.revealed().markers().isEmpty()) return;
        Matrix4f projection = new Matrix4f(camera.projectionMatrix).mul(camera.viewRotationMatrix)
                .translate((float) (state.blockPos.getX() - camera.pos.x),
                        (float) (state.blockPos.getY() - camera.pos.y),
                        (float) (state.blockPos.getZ() - camera.pos.z));
        Projection project = (x, y, z) -> {
            Vector4f point = projection.transform(new Vector4f(x, y, z, 1));
            if (point.w <= 0 || point.z < 0 || point.z > point.w) return null;
            return new ColorPickerMesh.ScreenPoint((point.x / point.w + 1) * width / 2,
                    (1 - point.y / point.w) * height / 2);
        };
        state.revealed = RevealedWorldTargets.LOCAL.project(state.world.revealed(), project);
        if (!state.cards.batches().isEmpty() && pile != null) pile.project(project);
        if (state.picker != null && input != null) state.picker.project(input, project);
    }

    private int submitPicker(State state, PoseStack pose, SubmitNodeCollector collector, int firstOrder) {
        ColorPickerMesh mesh = state.picker;
        if (mesh == null) return firstOrder;
        int order = firstOrder;
        collector.order(order++).submitCustomGeometry(pose, ColorPickerPipeline.FILL, (transform, out) ->
                mesh.quads((x, y, z, color) -> out.addVertex(transform.pose(), x, y, z).setColor(color)));
        if (!mesh.hasOutline()) return order;
        collector.order(order++).submitCustomGeometry(pose, ColorPickerPipeline.OUTLINE, (transform, out) ->
                mesh.lines((x0, y0, z0, x1, y1, z1, color) -> {
                    float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
                    float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                    emitLine(out, transform, x0, y0, z0, color, dx / length, dy / length, dz / length);
                    emitLine(out, transform, x1, y1, z1, color, dx / length, dy / length, dz / length);
                }));
        return order;
    }

    private static void emitLine(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, int color,
                                 float nx, float ny, float nz) {
        out.addVertex(pose.pose(), x, y, z).setColor(color).setNormal(pose, nx, ny, nz).setLineWidth(2);
    }
}
