package com.hfstudio.minopp.render;

import com.hfstudio.minopp.block.MinoTableEntity;
import com.hfstudio.minopp.gui.ColorChoice;
import com.hfstudio.minopp.gui.SettingsThemes;
import com.hfstudio.minopp.gui.ColorPickerInput;
import com.hfstudio.minopp.gui.TablePileInput;
import com.hfstudio.minopp.render.ColorPickerMesh.Projection;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.AABB;

public class TableRenderer implements BlockEntityRenderer<MinoTableEntity> {

    private final Map<MinoTableEntity, TableCardMesh.Cache> cards = new WeakHashMap<>();
    private final Map<MinoTableEntity, ColorPickerGeometry> pickers = new WeakHashMap<>();

    public TableRenderer(Context context) {

    }

    @Override
    public void render(MinoTableEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (buffers instanceof WorldBuffers) {
            draw(table, partialTick, pose, buffers, light);
            return;
        }
        BufferSource source = buffers instanceof BufferSource nativeSource ? nativeSource
                : Minecraft.getInstance().renderBuffers().bufferSource();
        try (WorldBuffers ordered = new WorldBuffers(buffers, source)) {
            draw(table, partialTick, pose, ordered, light);
        }
    }

    private void draw(MinoTableEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        light = LevelRenderer.getLightColor(table.getLevel(), table.getBlockPos().above());
        var themes = SettingsThemes.INSTANCE;
        CardMesh mesh = cards.computeIfAbsent(table, key -> new TableCardMesh.Cache())
                .update(table.tableCards(), themes.selected().id(), themes::themeFor, TableCardArt.INSTANCE, themes.resourceRevision());
        TableCardGraphics.draw(mesh, pose, buffers, light);
        TablePileInput input = TablePileInput.activeAt(table.getBlockPos().asLong());
        if (input != null && table.tableCards().active()) input.project(projection(pose));
        if (TablePileState.highlighted(table, Minecraft.getInstance().screen == null))
            TableCardGraphics.frame(pose, buffers, System.currentTimeMillis());
        renderPicker(table, pose, buffers);
        var world = TableWorldView.capture(table, partialTick,
                Minecraft.getInstance().screen instanceof TableScreen screen && screen.isHandPanel());
        TableWorldGraphics.revealed(world.revealed(), projection(pose), pose, buffers);
        TableWorldGraphics.draw(world, pose, buffers);
        TableCardGraphics.draw(TableCardMesh.flight(table.handMotion().poses(System.currentTimeMillis()),
                themes.selected().id(), TableCardArt.INSTANCE), pose, buffers, light);
    }

    // NeoForge queries the renderer; Forge 1.20.1 queries the block entity.
    public AABB getRenderBoundingBox(MinoTableEntity table) {
        return new AABB(table.getBlockPos()).inflate(20);
    }

    private void renderPicker(MinoTableEntity table, PoseStack pose, MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        ColorPickerInput input = ColorPickerInput.activeAt(table.getBlockPos().asLong());
        ColorChoice choice = input == null || mc.player == null ? table.colorChoice() : input.choice(mc.player.getUUID());
        ColorPickerMesh mesh = pickers.computeIfAbsent(table, key -> new ColorPickerGeometry())
                .update(choice, input == null ? table.colorChoiceSince() : input.openedAt());
        if (mesh == null) return;
        ColorPickerGraphics.draw(mesh, pose, buffers);
        if (input == null) return;
        mesh.project(input, projection(pose));
    }

    private Projection projection(PoseStack pose) {
        Minecraft mc = Minecraft.getInstance();
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
        int width = mc.getWindow().getGuiScaledWidth(), height = mc.getWindow().getGuiScaledHeight();
        return (x, y, z) -> {
            Vector4f point = projection.transform(new Vector4f(x, y, z, 1));
            if (point.w <= 0 || point.z < -point.w || point.z > point.w) return null;
            return new ColorPickerMesh.ScreenPoint((point.x / point.w + 1) * width / 2,
                    (1 - point.y / point.w) * height / 2);
        };
    }
}
