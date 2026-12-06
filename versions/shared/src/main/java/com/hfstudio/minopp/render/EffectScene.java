package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;

public record EffectScene(List<Command> commands) {
    public static final EffectScene EMPTY = new EffectScene(List.of());

    public EffectScene {
        commands = List.copyOf(commands);
    }

    public interface Command {
        void draw(Canvas canvas);
    }

    public interface Canvas {
        void mesh(Mesh mesh);

        void text(Text text);
    }

    public enum Facing {
        WORLD, CAMERA, HORIZONTAL
    }

    public record Mesh(EffectMesh geometry, float x, float y, float z, Facing facing) implements Command {
        @Override
        public void draw(Canvas canvas) {
            canvas.mesh(this);
        }
    }

    public record Text(String value, float x, float y, float z, float scale, float tilt, int color) implements Command {
        @Override
        public void draw(Canvas canvas) {
            canvas.text(this);
        }
    }

    public void draw(Canvas canvas) {
        for (Command command : commands) command.draw(canvas);
    }

    public static class Builder {
        private final List<Command> commands = new ArrayList<>();

        public void mesh(EffectMesh mesh) {
            commands.add(new Mesh(mesh, 0, 0, 0, Facing.WORLD));
        }

        public void billboard(EffectMesh mesh, float x, float y, float z) {
            commands.add(new Mesh(mesh, x, y, z, Facing.CAMERA));
        }

        public void horizontal(EffectMesh mesh, float x, float y, float z) {
            commands.add(new Mesh(mesh, x, y, z, Facing.HORIZONTAL));
        }

        public void append(EffectScene scene, EffectPoint offset) {
            scene.draw(new OffsetCanvas(new Canvas() {
                @Override
                public void mesh(Mesh mesh) {
                    commands.add(mesh);
                }

                @Override
                public void text(Text text) {
                    commands.add(text);
                }
            }, offset));
        }

        public void text(String value, float x, float y, float z, float progress, float size, int color, float tilt) {
            float out = fadeOut(progress, .8f);
            float scale = size * overshoot(Math.min(1, progress / .25f)) * (.7f + .3f * out);
            commands.add(new Text(value, x, y, z, scale, tilt, Math.max(8, (int) (out * 255)) << 24 | color & 0xFFFFFF));
        }

        public EffectScene build() {
            return commands.isEmpty() ? EMPTY : new EffectScene(commands);
        }
    }

    private record OffsetCanvas(Canvas target, EffectPoint offset) implements Canvas {
        @Override
        public void mesh(Mesh mesh) {
            target.mesh(new Mesh(mesh.geometry(), mesh.x() + (float) offset.x(), mesh.y() + (float) offset.y(),
                    mesh.z() + (float) offset.z(), mesh.facing()));
        }

        @Override
        public void text(Text text) {
            target.text(new Text(text.value(), text.x() + (float) offset.x(), text.y() + (float) offset.y(),
                    text.z() + (float) offset.z(), text.scale(), text.tilt(), text.color()));
        }
    }

    public static float overshoot(float value) {
        float c = 1.70158f * 1.5f, u = value - 1;
        return 1 + (c + 1) * u * u * u + c * u * u;
    }

    public static float fadeOut(float progress, float from) {
        return progress < from ? 1 : Math.max(0, 1 - (progress - from) / (1 - from));
    }

    public static float easeOutCubic(float value) {
        float u = 1 - Math.max(0, Math.min(1, value));
        return 1 - u * u * u;
    }
}
