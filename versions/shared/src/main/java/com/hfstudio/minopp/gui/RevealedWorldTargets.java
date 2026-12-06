package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.hfstudio.minopp.render.ColorPickerMesh.Projection;
import com.hfstudio.minopp.render.ColorPickerMesh.ScreenPoint;

public class RevealedWorldTargets {
    public record Marker(UUID player, float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
                         double distance) {
    }

    public record Scene(long table, long game, UUID viewer, List<Marker> markers, UUID hovered) {
        public static final Scene EMPTY = new Scene(0, 0, null, List.of(), null);

        public Scene(long table, long game, UUID viewer, List<Marker> markers) {
            this(table, game, viewer, markers, null);
        }

        public Scene {
            markers = List.copyOf(markers);
        }
    }

    @FunctionalInterface
    public interface LineSink {
        void line(float x0, float y0, float z0, float x1, float y1, float z1, int color, float width);
    }

    private record Hit(UUID player, float left, float top, float right, float bottom, double distance) {
    }

    public static final RevealedWorldTargets LOCAL = new RevealedWorldTargets();
    private final List<Hit> hits = new ArrayList<>();
    private Scene shown = Scene.EMPTY;
    private UUID hovered;

    public void beginFrame() {
        hits.clear();
        shown = Scene.EMPTY;
    }

    public void clear() {
        beginFrame();
        hovered = null;
    }

    public Scene project(Scene scene, Projection projection) {
        if (scene.markers().isEmpty()) return Scene.EMPTY;
        hits.clear();
        shown = scene;
        List<Marker> visible = new ArrayList<>();
        for (Marker marker : scene.markers()) {
            float left = Float.MAX_VALUE, top = Float.MAX_VALUE, right = -Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
            boolean clipped = false;
            for (int corner = 0; corner < 8; corner++) {
                ScreenPoint point = projection.project((corner & 1) == 0 ? marker.minX() : marker.maxX(),
                        (corner & 2) == 0 ? marker.minY() : marker.maxY(),
                        (corner & 4) == 0 ? marker.minZ() : marker.maxZ());
                if (point == null) {
                    clipped = true;
                    break;
                }
                left = Math.min(left, point.x());
                top = Math.min(top, point.y());
                right = Math.max(right, point.x());
                bottom = Math.max(bottom, point.y());
            }
            if (clipped) continue;
            hits.add(new Hit(marker.player(), left, top, right, bottom, marker.distance()));
            visible.add(marker);
        }
        return new Scene(scene.table(), scene.game(), scene.viewer(), visible, hovered);
    }

    public UUID hit(long table, long game, UUID viewer, int x, int y) {
        if (shown.table() != table || shown.game() != game || !viewer.equals(shown.viewer())) return null;
        UUID best = null;
        double nearest = Double.MAX_VALUE;
        for (Hit hit : hits) {
            if (x < hit.left() || x > hit.right() || y < hit.top() || y > hit.bottom()) continue;
            if (hit.distance() < nearest) {
                nearest = hit.distance();
                best = hit.player();
            }
        }
        return best;
    }

    public void hover(UUID player) {
        hovered = player;
    }

    public void lines(Scene scene, LineSink out) {
        for (Marker marker : scene.markers()) {
            boolean hot = marker.player().equals(scene.hovered());
            int color = hot ? 0xF2FFDB4C : 0x7266BFFF;
            float width = hot ? 2 : 1;
            for (int axis = 0; axis < 3; axis++) {
                for (int corner = 0; corner < 4; corner++) {
                    float x = axis == 0 ? marker.minX() : (corner & 1) == 0 ? marker.minX() : marker.maxX();
                    float y = axis == 1 ? marker.minY() : (corner & (axis == 0 ? 1 : 2)) == 0 ? marker.minY() : marker.maxY();
                    float z = axis == 2 ? marker.minZ() : (corner & 2) == 0 ? marker.minZ() : marker.maxZ();
                    out.line(x, y, z, axis == 0 ? marker.maxX() : x, axis == 1 ? marker.maxY() : y,
                            axis == 2 ? marker.maxZ() : z, color, width);
                }
            }
        }
    }
}
