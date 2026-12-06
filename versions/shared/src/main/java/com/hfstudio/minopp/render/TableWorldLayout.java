package com.hfstudio.minopp.render;

import com.hfstudio.minopp.render.TableTurnMotion.Frame;
import com.hfstudio.minopp.render.WorldMesh.VertexSink;

public class TableWorldLayout {
    public record Point(float x, float y, float z, float height) {
    }

    @FunctionalInterface
    public interface Seats {
        Point position(int seat);
    }

    public record Scene(WorldMesh arrows, WorldMesh trail, Point head, float flash) {
        public static final Scene EMPTY = new Scene(WorldMesh.EMPTY, WorldMesh.EMPTY, null, 0);
    }

    private TableWorldLayout() {
    }

    public static Scene build(Frame frame, Seats seats, boolean effects) {
        if (frame.turn().player() == null || frame.turn().seat() < 0) return Scene.EMPTY;
        Point target = seats.position(frame.turn().seat());
        double angle = Math.atan2(target.x() - 1.5, 1.5 - target.z()), delta = 0;
        if (frame.transition() != null && frame.transition().fromSeat() >= 0 && frame.progress() < 1) {
            Point from = seats.position(frame.transition().fromSeat());
            double start = Math.atan2(from.x() - 1.5, 1.5 - from.z());
            int direction = frame.transition().antiClockwise() ? -1 : 1;
            double distance = (angle - start) * direction;
            distance -= Math.floor(distance / (Math.PI * 2)) * Math.PI * 2;
            if (distance < .001) distance = Math.PI * 2;
            delta = distance * direction;
            float raw = frame.progress();
            angle = start + delta * raw * raw * (3 - 2 * raw);
        }
        WorldMesh.Builder trail = new WorldMesh.Builder();
        double sine = Math.sin(angle), cosine = Math.cos(angle);
        // Rotate X by 90 degrees before Y; the arrow lies flat on the table.
        WorldMesh.Builder flat = new WorldMesh.Builder();
        TurnArrowMesh.draw((x, y, z, color) -> flat.vertex((float) (1.5 + sine * 1.46 + cosine * x * 1.7 - sine * y * 1.7),
                1.08f - z * .65f, (float) (1.5 - cosine * 1.46 + sine * x * 1.7 + cosine * y * 1.7), color), frame.turn().color());
        if (effects && frame.progress() < 1) {
            double length = Math.copySign(Math.min(Math.abs(delta), 1.2), delta);
            for (int i = 0; i < 20; i++) {
                double a = angle - length + length * i / 20, b = a + length / 20;
                int color = (int) (i / 20f * .5f * 255) << 24 | frame.turn().color() & 0xFFFFFF;
                vertex(trail, a, 1.15, color);
                vertex(trail, b, 1.15, color);
                vertex(trail, b, 1.23, color);
                vertex(trail, a, 1.23, color);
            }
        }
        return new Scene(flat.build(), trail.build(), null, 0);
    }

    public static Scene marker(Frame frame, Point target) {
        if (frame.turn().player() == null || frame.turn().seat() < 0 || target.height() <= 0) return Scene.EMPTY;
        Point head = new Point(target.x(), target.y() + target.height() + .3f
                + .12f * (1 + (float) Math.cos(frame.age() * Math.PI * 2 / 1800)), target.z(), 0);
        double yaw = Math.toRadians(25 + frame.age() % 6000 * 360d / 6000);
        float c = (float) Math.cos(yaw), s = (float) Math.sin(yaw);
        WorldMesh.Builder arrow = new WorldMesh.Builder();
        TurnArrowMesh.draw((x, y, z, color) -> arrow.vertex(head.x() + x * c + z * s, head.y() + y,
                head.z() - x * s + z * c, color), frame.turn().color());
        return new Scene(arrow.build(), WorldMesh.EMPTY, head, frame.flash());
    }

    private static void vertex(VertexSink out, double angle, double radius, int color) {
        out.vertex((float) (1.5 + Math.sin(angle) * radius), 1.035f, (float) (1.5 - Math.cos(angle) * radius), color);
    }
}
