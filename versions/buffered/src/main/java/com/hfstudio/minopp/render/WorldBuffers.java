package com.hfstudio.minopp.render;

import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType;

public class WorldBuffers implements MultiBufferSource, AutoCloseable {
    private final MultiBufferSource vertices;
    private final BufferSource source;
    private RenderType current;

    public WorldBuffers(BufferSource source) {
        this(source, source);
    }

    public WorldBuffers(MultiBufferSource vertices, BufferSource source) {
        this.vertices = vertices;
        this.source = source;
        source.endBatch();
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        if (current != type) {
            flush();
            current = type;
        }
        return vertices.getBuffer(type);
    }

    public void flush() {
        if (current == null) return;
        source.endBatch(current);
        current = null;
    }

    public void drawNative(Consumer<MultiBufferSource> draw) {
        flush();
        draw.accept(vertices);
        source.endBatch();
    }

    public static void flush(MultiBufferSource buffers) {
        if (buffers instanceof WorldBuffers ordered) ordered.flush();
        else if (buffers instanceof BufferSource source) source.endBatch();
    }

    public static void flush(MultiBufferSource buffers, RenderType type) {
        if (buffers instanceof WorldBuffers ordered) ordered.flush();
        else if (buffers instanceof BufferSource source) source.endBatch(type);
    }

    @Override
    public void close() {
        flush();
    }
}
