package com.hfstudio.minopp.render;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.render.CardMesh.Artwork;
import com.hfstudio.minopp.render.EffectMesh.VertexSink;
import com.hfstudio.minopp.render.CardFxRegistry.Context;
import com.hfstudio.minopp.render.CardFxRegistry.Renderer;

public class TableEffectVisuals {
    private static final int[][] BALLOON = EffectShapes.balloonVoxels();

    private TableEffectVisuals() {
    }

    public static TableAnimation skip(long start, EffectPoint at) {
        return new Skip(start, at);
    }

    public static TableAnimation reverse(long start, int color, boolean anti) {
        return new Reverse(start, color, anti);
    }

    public static TableAnimation skipSign(long start, int color) {
        return new SkipSign(start, color);
    }

    public static TableAnimation shock(long start, int color) {
        return new Shock(start, color);
    }

    public static TableAnimation burst(long start, EffectPoint at, int color) {
        return new Burst(start, at, color);
    }

    public static TableAnimation plus(long start, int duration, EffectPoint at, int color, String text) {
        return new Plus(start, duration, at, color, text);
    }

    public static TableAnimation shout(long start, EffectPoint at) {
        return new Shout(start, at);
    }

    public static TableAnimation coin(long start, EffectPoint at) {
        return new Coin(start, at);
    }

    public static TableAnimation symbol(long start, EffectPoint at, CardFace face, String theme) {
        return new Symbol(start, at, face, theme);
    }

    public static TableAnimation flip(long start, CardFace before, CardFace after, boolean dark, String theme) {
        return new Flip(start, before, after, dark, theme);
    }

    public static TableAnimation pillar(long start, CardColor chosen, boolean blocks, EffectPoint direction, List<CardColor> colors) {
        return new Pillar(start, chosen, blocks, direction, colors);
    }

    public static TableAnimation draw(long start, int color, int count, EffectPoint victim) {
        return new Draw(start, color, count, victim);
    }

    public static TableAnimation roulette(long start) {
        return new Roulette(start);
    }

    public static TableAnimation custom(long start, int duration, EffectPoint at, Renderer renderer, Context context) {
        return new Custom(start, duration, at, renderer, context);
    }

    private abstract static class Visual extends TableAnimation {
        protected final EffectPoint at;
        protected final int color;

        protected Visual(long start, int duration, EffectPoint at, int color) {
            super(start, duration);
            this.at = at;
            this.color = color & 0xFFFFFF;
        }

    }

    private static class Skip extends Visual {
        private Skip(long start, EffectPoint at) {
            super(start, 1600, at, 0);
        }

        @Override
        public boolean obscuresBalloon() {
            return false;
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            float t = progress(frame.now()), scale = .55f * EffectScene.overshoot(Math.min(1, t / .25f));
            double bounce = Math.abs(Math.sin(t * Math.PI * 4)) * (1 - t) * .25;
            EffectPose pose = EffectPose.billboard(at.add(0, bounce, 0), frame, 1, false)
                    .rotateZ((float) Math.sin(t * Math.PI * 6) * 14 * (1 - t)).scale(scale, scale, scale);
            EffectMesh.Builder mesh = new EffectMesh.Builder();
            sprite(mesh, pose, "minopp:textures/fx/skip.png", EffectScene.fadeOut(t, .8f), false);
            scene.mesh(mesh.build());
        }
    }

    private static class Shock extends Visual {
        private Shock(long start, int color) {
            super(start, 500, new EffectPoint(1.5, .95, 1.5), color);
        }

        @Override
        public boolean obscuresBalloon() {
            return false;
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            float t = progress(frame.now()), eased = 1 - (1 - t) * (1 - t);
            double radius = .2 + eased * .8, pixel = 1 / 16.0;
            int count = (int) (radius * 60), tint = argb(color, (1 - t) * .9f);
            EffectMesh.Builder mesh = new EffectMesh.Builder();
            VertexSink out = EffectPose.at(at.add(0, .004, 0)).vertices(mesh.vertices(null, false));
            Set<Long> seen = new HashSet<>();
            for (int i = 0; i < count; i++) {
                double angle = Math.PI * 2 * i / count;
                long gx = Math.round(Math.cos(angle) * radius / pixel), gz = Math.round(Math.sin(angle) * radius / pixel);
                if (!seen.add(gx * 100003 + gz)) continue;
                float x = (float) (gx * pixel - pixel / 2), z = (float) (gz * pixel - pixel / 2), p = (float) pixel;
                out.vertex(x, 0, z, 0, 0, tint);
                out.vertex(x, 0, z + p, 0, 0, tint);
                out.vertex(x + p, 0, z + p, 0, 0, tint);
                out.vertex(x + p, 0, z, 0, 0, tint);
            }
            scene.mesh(mesh.build());
        }
    }

    private static class Burst extends Visual {
        private Burst(long start, EffectPoint at, int color) {
            super(start, 900, at, color);
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            float t = progress(frame.now());
            scene.mesh(EffectShapes.cubes(at.x(), at.y(), at.z(), t * duration / 1000f, start,
                    new int[]{color, 0xFFFFFF}, 14, .06f, 1.6f, EffectScene.fadeOut(t, .7f)));
        }
    }

    private static class Plus extends Visual {
        private final String text;
        private final int[] palette;

        private Plus(long start, int duration, EffectPoint at, int color, String text) {
            super(start, duration, at, color);
            this.text = text;
            palette = new int[]{this.color, EffectShapes.shade(this.color, 1.3f), 0xFFFFFF};
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            float t = progress(frame.now()), out = EffectScene.fadeOut(t, .75f);
            double width = .3 + .05 * Math.sin(t * Math.PI * 4), height = 2.3 * EffectScene.easeOutCubic(t / .2f);
            beam(scene, frame, at.add(0, -1.75, 0), width * .7, width * 1.3, height, color, .55f * out);
            text(scene, text, at.add(0, t * .15, 0), t, .05f, 0xFFFFFF, 0);
            scene.mesh(EffectShapes.cubes(at.x(), at.y() - .3, at.z(), t * duration / 1000f, start,
                    palette, 12, .05f, 1.1f, out));
        }
    }

    private static class Shout extends Visual {
        private Shout(long start, EffectPoint at) {
            super(start, 1800, at, 0xFFE040);
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            float t = progress(frame.now());
            text(scene, "MINO!", at.add(0, t * .25, 0), t, .04f, color,
                    (float) Math.sin(t * Math.PI * 3) * 9 * (1 - t) - 8);
            scene.mesh(EffectShapes.cubes(at.x(), at.y(), at.z(), t * duration / 1000f, start,
                    new int[]{0xFFE040, 0xFFFFFF, 0xFFB020}, 14, .05f, 1.3f, EffectScene.fadeOut(t, .8f)));
        }
    }

    private static class Coin extends Visual {
        private Coin(long start, EffectPoint at) {
            super(start, 1600, at, 0);
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            float t = progress(frame.now());
            double height = Math.sin(Math.min(1, t / .85f) * Math.PI) * .85;
            EffectPose pose = EffectPose.billboard(at.add(0, height, 0), frame, 1, false)
                    .rotateX(t * 1800).scale(.34f, .34f, .34f);
            EffectMesh.Builder mesh = new EffectMesh.Builder();
            for (int i = 0; i < 3; i++)
                sprite(mesh, pose.copy().translate(0, 0, (i - 1) * .05f),
                        "minopp:textures/fx/coin.png", EffectScene.fadeOut(t, .85f), i == 2);
            scene.mesh(mesh.build());
        }
    }

    private static class Symbol extends Visual {
        private final CardFace face;
        private final String theme;

        private Symbol(long start, EffectPoint at, CardFace face, String theme) {
            super(start, 1300, at, face.color.isWild() ? 0x2A2630 : face.color.rgb);
            this.face = face;
            this.theme = theme;
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            float t = progress(frame.now()), scale = .5f * EffectScene.overshoot(Math.min(1, t / .25f));
            float alpha = EffectScene.fadeOut(t, .72f);
            EffectPose pose = EffectPose.billboard(at.add(0, t * .25, 0), frame, 1, false)
                    .rotateZ((float) Math.sin(t * Math.PI * 4) * 10 * (1 - t)).scale(scale, scale, scale);
            EffectMesh.Builder mesh = new EffectMesh.Builder();
            EffectShapes.symbolDisc(pose.vertices(mesh.vertices(null, true)), color, alpha);
            String texture = frame.art().symbol(face, theme);
            if (texture != null) sprite(mesh, pose.translate(0, 0, -.06f).scale(1.15f, 1.8f, 1), texture, alpha, false);
            scene.mesh(mesh.build());
        }
    }

    private static class Flip extends Visual {
        private final CardFace before, after;
        private final boolean dark;
        private final String theme;

        private Flip(long start, CardFace before, CardFace after, boolean dark, String theme) {
            super(start, 1400, new EffectPoint(1.5, .95, 1.5), 0);
            this.before = before;
            this.after = after;
            this.dark = dark;
            this.theme = theme;
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            float t = progress(frame.now());
            float rise = t < .2f ? EffectScene.easeOutCubic(t / .2f) : t > .82f ? 1 - EffectScene.easeOutCubic((t - .82f) / .18f) : 1;
            float turn = Math.max(0, Math.min(1, (t - .22f) / .5f));
            float degrees = (float) (.5 - .5 * Math.cos(turn * Math.PI)) * 180, size = .1f * (.6f + .4f * rise);
            EffectPose pose = EffectPose.billboard(at.add(0, .05 + rise * .75, 0), frame, .3f * rise, true)
                    .rotateY(degrees).scale(size, -size, size);
            boolean back = degrees > 90;
            CardFace shown = back ? after : before;
            List<Artwork> layers = shown == null ? frame.art().back(null, back == dark, theme) : frame.art().layers(shown, theme);
            EffectMesh.Builder mesh = new EffectMesh.Builder();
            bent(mesh, pose, layers, 5.6f, 8.9f, (float) Math.sin(turn * Math.PI) * .12f, back);
            scene.mesh(mesh.build());
            if (t > .5f) {
                int rgb = after == null || after.color.isWild() ? (dark ? 0x8A3CFF : 0xFFD040) : after.color.rgb & 0xFFFFFF;
                scene.mesh(EffectShapes.cubes(at.x(), at.y() + .8, at.z(), (t - .5f) * duration / 1000f, start,
                        new int[]{rgb, 0xFFFFFF, EffectShapes.shade(rgb, .7f)}, 20, .06f, 1.4f, EffectScene.fadeOut(t, .8f)));
            }
        }
    }

    private static class Pillar extends Visual {
        private final CardColor chosen;
        private final boolean blocks;
        private final EffectPoint direction;
        private final List<CardColor> colors;

        private Pillar(long start, CardColor chosen, boolean blocks, EffectPoint direction, List<CardColor> colors) {
            super(start, 1300, new EffectPoint(1.5, .95, 1.5), chosen.rgb);
            this.chosen = chosen;
            this.blocks = blocks;
            this.direction = direction;
            this.colors = List.copyOf(colors);
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            float t = progress(frame.now());
            double fx = direction.x(), fz = direction.z(), length = Math.max(1e-6, Math.hypot(fx, fz));
            fx /= length;
            fz /= length;
            double spread = colors.size() > 4 ? .58 : .44;
            int pick = Math.max(0, colors.indexOf(chosen));
            float lift = EffectScene.easeOutCubic(t / .22f), pull = Math.max(0, Math.min(1, (t - .3f) / .3f));
            pull *= pull;
            EffectMesh.Builder mesh = new EffectMesh.Builder();
            VertexSink out = EffectPose.at(new EffectPoint(at.x(), .95 - .005 - .3 * pull, at.z())).vertices(mesh.vertices(null, true));
            for (int q = 0; q < colors.size(); q++) {
                boolean picked = q == pick;
                double height = (picked ? .55 + .25 * lift : .24) * (1 - .85 * pull), y0 = picked ? .12 * lift : 0;
                if (height <= .005) continue;
                int rgb = colors.get(q).rgb & 0xFFFFFF;
                double angle = 2 * Math.PI * q / colors.size(), dx = fx * Math.cos(angle) + fz * Math.sin(angle), dz = fz * Math.cos(angle) - fx * Math.sin(angle);
                double middle = Math.atan2(dz, dx), grow = picked ? 1 + .22 * lift : 1;
                if (blocks) {
                    double cx = dx * spread * (1 - pull), cz = dz * spread * (1 - pull), k = 1 - .6 * pull;
                    EffectShapes.frustum(out, cx, cz, .15 * k * grow, .18 * k * grow * (picked ? 1.15 : 1), y0, y0 + height, rgb);
                    if (pull <= 0) EffectShapes.topArrow(out, cx, cz, middle, -.07, .09, .07, y0 + height + .004);
                } else {
                    double k = 1 - .9 * pull, ox = Math.cos(middle) * .05 * k, oz = Math.sin(middle) * .05 * k;
                    EffectShapes.ringPiece(out, ox, oz, middle - Math.PI / colors.size(), middle + Math.PI / colors.size(),
                            0, .56 * k * grow * (picked ? 1.12 : 1.04), .5 * k * grow, y0, y0 + height, rgb);
                    if (pull <= 0) EffectShapes.topArrow(out, ox, oz, middle, .18, .36, .085, y0 + height + .004);
                }
            }
            scene.mesh(mesh.build());
            if (t >= .55f) {
                float alpha = EffectScene.fadeOut(t, .85f);
                scene.mesh(EffectShapes.cubes(at.x(), .95 + .2, at.z(), (t - .55f) * duration / 1000f, start,
                        new int[]{color, EffectShapes.shade(color, 1.3f), EffectShapes.shade(color, .75f)}, 30, .09f, 1.9f, alpha));
                beam(scene, frame, new EffectPoint(at.x(), .95, at.z()), .3, .3,
                        2.2 * Math.min(1, (t - .55f) / .1f), color, .5f * alpha);
            }
        }
    }

    private static class SkipSign extends Visual {
        private SkipSign(long start, int color) {
            super(start, 1300, new EffectPoint(1.5, .95, 1.5), color);
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            float t = progress(frame.now());
            EffectPose pose = symbolPose(at, frame, t, (1 - EffectScene.easeOutCubic(t / .5f)) * 360);
            EffectMesh.Builder mesh = new EffectMesh.Builder();
            VertexSink out = pose.vertices(mesh.vertices(null, true));
            for (int i = 0; i < 20; i++) {
                double a = Math.PI * 2 * i / 20, b = Math.PI * 2 * (i + 1) / 20;
                EffectShapes.prism(out, new double[]{Math.cos(a) * .3, Math.cos(a) * .42, Math.cos(b) * .42, Math.cos(b) * .3},
                        new double[]{Math.sin(a) * .3, Math.sin(a) * .42, Math.sin(b) * .42, Math.sin(b) * .3}, .14, color, 1);
            }
            EffectShapes.box2(out, 0, 0, Math.PI / 4, .64, .12, .14, color, 1);
            scene.mesh(mesh.build());
        }
    }

    private static class Reverse extends Visual {
        private final boolean anti;

        private Reverse(long start, int color, boolean anti) {
            super(start, 1300, new EffectPoint(1.5, .95, 1.5), color);
            this.anti = anti;
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            float t = progress(frame.now());
            EffectPose pose = symbolPose(at, frame, t, 0)
                    .rotateZ(45 + (anti ? 1 : -1) * EffectScene.easeOutCubic(t / .7f) * 180);
            EffectMesh.Builder mesh = new EffectMesh.Builder();
            VertexSink out = pose.vertices(mesh.vertices(null, true));
            EffectShapes.arrow(out, .02, .14, 1, .14, color, 1);
            EffectShapes.arrow(out, -.02, -.14, -1, .14, EffectShapes.shade(color, .9f), 1);
            scene.mesh(mesh.build());
        }
    }

    private static class Draw extends Visual {
        private final int count;
        private final EffectPoint victim;

        private Draw(long start, int color, int count, EffectPoint victim) {
            super(start, 1500, new EffectPoint(1.5, .95, 1.5), color);
            this.count = Math.max(1, Math.min(5, count));
            this.victim = victim;
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            float t = progress(frame.now());
            EffectMesh.Builder mesh = new EffectMesh.Builder();
            for (int i = 0; i < count; i++) {
                float ti = t - i * .07f;
                if (ti <= 0) continue;
                float pop = EffectScene.overshoot(Math.min(1, ti / .22f));
                float fly = victim == null ? 0 : EffectScene.easeOutCubic((ti - .55f) / .35f);
                float off = i - (count - 1) / 2f;
                double x = at.x() + (victim == null ? 0 : (victim.x() - at.x()) * fly), z = at.z() + (victim == null ? 0 : (victim.z() - at.z()) * fly);
                double y = at.y() + .6 + Math.sin(fly * Math.PI) * .5 - fly * .1;
                float scale = pop * (1 - fly * .6f) * EffectScene.fadeOut(t, .92f);
                if (scale <= .01f) continue;
                EffectPose pose = EffectPose.billboard(new EffectPoint(x, y, z), frame, .5f, true)
                        .translate(off * .36 * (1 - fly), 0, off * .03).rotateZ(-off * 12 * (1 - fly) + fly * 200).scale(scale, scale, scale);
                EffectShapes.cardSlab(pose.vertices(mesh.vertices(null, true)), .42, .62, .07, color, 1);
            }
            scene.mesh(mesh.build());
        }
    }

    private static class Roulette extends Visual {
        private long stoppedAt;

        private Roulette(long start) {
            super(start, 9000, new EffectPoint(1.5, .95 + .95, 1.5), 0);
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            long now = frame.now();
            List<CardColor> colors = frame.table().effects().colors();
            CardColor result = frame.table().currentColor();
            double sector = 360d / colors.size();
            if (stoppedAt == 0 && result != CardColor.WILD && colors.contains(result)) stoppedAt = now;
            double angle;
            float after = 0;
            if (stoppedAt == 0) angle = (now - start) * .9;
            else {
                double atStop = (stoppedAt - start) * .9, center = (colors.indexOf(result) + .5) * sector;
                double target = atStop + 540 + ((90 - center - atStop) % 360 + 720) % 360;
                angle = atStop + (target - atStop) * EffectScene.easeOutCubic((now - stoppedAt) / 1300f);
                after = Math.max(0, (now - stoppedAt - 1300) / 900f);
                if (after >= 1) return;
            }
            float scale = .5f * EffectScene.overshoot(Math.min(1, (now - start) / 300f)) * (1 - after);
            if (scale > .01f) {
                EffectPose pose = EffectPose.billboard(at.add(0, Math.sin((now - start) / 300.0) * .03, 0), frame, .4f, true).scale(scale, scale, scale);
                EffectMesh.Builder mesh = new EffectMesh.Builder();
                EffectShapes.prism(pose.vertices(mesh.vertices(null, true)), new double[]{-.12, .12, 0}, new double[]{1.2, 1.2, .98}, .12, 0xFFFFFF, 1);
                pose.rotateZ((float) angle);
                VertexSink out = pose.vertices(mesh.vertices(null, true));
                for (int q = 0; q < colors.size(); q++)
                    for (int i = 0; i < 6; i++) {
                        double a = Math.toRadians(q * sector + 2 + (sector - 4) * i / 6), b = Math.toRadians(q * sector + 2 + (sector - 4) * (i + 1) / 6);
                        EffectShapes.prism(out, new double[]{0, Math.cos(a), Math.cos(b)}, new double[]{0, Math.sin(a), Math.sin(b)}, .1, colors.get(q).rgb & 0xFFFFFF, 1);
                    }
                scene.mesh(mesh.build());
            }
            if (stoppedAt != 0 && now - stoppedAt > 1300) {
                int rgb = result.rgb & 0xFFFFFF;
                scene.mesh(EffectShapes.cubes(at.x(), at.y(), at.z(), (now - stoppedAt - 1300) / 1000f, start,
                        new int[]{rgb, EffectShapes.shade(rgb, 1.3f), 0xFFFFFF}, 24, .08f, 1.6f, 1 - after));
            }
        }
    }

    private static class Custom extends Visual {
        private final Renderer renderer;
        private final Context context;

        private Custom(long start, int duration, EffectPoint at, Renderer renderer, Context context) {
            super(start, duration, at, 0);
            this.renderer = renderer;
            this.context = context;
        }

        @Override
        public void draw(EffectFrame frame, EffectScene.Builder scene) {
            EffectScene.Builder local = new EffectScene.Builder();
            renderer.render(progress(frame.now()), context, frame, local);
            scene.append(local.build(), at);
        }
    }

    public static void balloon(EffectFrame frame, EffectScene.Builder scene, EffectPoint at, int fuse, boolean busy) {
        long now = frame.now();
        double y = at.y() + Math.sin(now % 100000L / 400.0) * .04;
        float size = .11f + Math.max(0, 8 - fuse) * .014f;
        float wobble = fuse <= 1 ? (float) Math.sin(now % 100000L / 45.0) * .01f : 0, v = (size + wobble) / 3.2f;
        double cx = at.x() - frame.camera().x(), cy = y - frame.camera().y(), cz = at.z() - frame.camera().z();
        float alpha = busy || cx * cx + cy * cy + cz * cz < 2.2 * 2.2 ? .3f : 1;
        EffectPose pose = new EffectPose().translate(at.x(), y, at.z()).rotateY(now % 36000L / 50f);
        EffectMesh.Builder mesh = new EffectMesh.Builder();
        VertexSink out = pose.vertices(mesh.vertices(null, alpha >= 1));
        for (int[] voxel : BALLOON) {
            int color = voxel[1] >= 2 && voxel[0] <= -1 && voxel[2] <= -1 ? 0xFF7070 : 0xD82828;
            EffectShapes.cube(out, voxel[0] * v, voxel[1] * v, voxel[2] * v, v, color, alpha, voxel[3]);
        }
        EffectShapes.cube(out, 0, -4 * v, 0, v * .8, 0xB01E1E, alpha, 63);
        for (int i = 0; i < 7; i++)
            EffectShapes.cube(out, Math.sin(i * .9) * .012, -4.6 * v - i * .065, 0, .022, 0xEEEEEE, alpha, 63);
        scene.mesh(mesh.build());
    }

    private static EffectPose symbolPose(EffectPoint at, EffectFrame frame, float t, float spin) {
        float up = Math.min(1, t / .22f);
        float scale = 1.05f * EffectScene.overshoot(up) * (t > .8f ? 1 - EffectScene.easeOutCubic((t - .8f) / .2f) : 1);
        return EffectPose.billboard(at.add(0, .3 + .55 * EffectScene.easeOutCubic(up) + Math.sin(t * Math.PI * 2) * .03, 0), frame, .55f, true)
                .rotateY(spin).scale(scale, scale, scale);
    }

    private static void beam(EffectScene.Builder scene, EffectFrame frame, EffectPoint at, double bottomWidth,
                             double topWidth, double height, int rgb, float alpha) {
        EffectMesh.Builder mesh = new EffectMesh.Builder();
        VertexSink out = EffectPose.at(at).rotateY(-frame.camera().yaw()).vertices(mesh.vertices(null, false));
        out.vertex((float) -bottomWidth, 0, 0, 0, 0, argb(rgb, alpha));
        out.vertex((float) bottomWidth, 0, 0, 0, 0, argb(rgb, alpha));
        out.vertex((float) topWidth, (float) height, 0, 0, 0, rgb & 0xFFFFFF);
        out.vertex((float) -topWidth, (float) height, 0, 0, 0, rgb & 0xFFFFFF);
        scene.mesh(mesh.build());
    }

    private static void sprite(EffectMesh.Builder mesh, EffectPose pose, String texture, float alpha, boolean mirror) {
        VertexSink out = pose.vertices(mesh.vertices(texture, true));
        int color = argb(0xFFFFFF, alpha);
        out.vertex(-.5f, -.5f, 0, mirror ? 1 : 0, 1, color);
        out.vertex(.5f, -.5f, 0, mirror ? 0 : 1, 1, color);
        out.vertex(.5f, .5f, 0, mirror ? 0 : 1, 0, color);
        out.vertex(-.5f, .5f, 0, mirror ? 1 : 0, 0, color);
    }

    private static void bent(EffectMesh.Builder mesh, EffectPose pose, List<Artwork> layers, float width,
                             float height, float bend, boolean mirror) {
        for (Artwork layer : layers) {
            if (layer.texture() == null) continue;
            VertexSink out = pose.vertices(mesh.vertices(layer.texture(), true));
            int tint = 0xFF000000 | layer.tint();
            for (int i = 0; i < 12; i++) {
                double u0 = i / 12.0, u1 = (i + 1) / 12.0, k0 = 2 * u0 - 1, k1 = 2 * u1 - 1;
                float x0 = (float) (-width / 2 + width * u0), x1 = (float) (-width / 2 + width * u1);
                float z0 = (float) (bend * width * (k0 * k0 - 1)), z1 = (float) (bend * width * (k1 * k1 - 1));
                float tu0 = (float) (mirror ? 1 - u0 : u0), tu1 = (float) (mirror ? 1 - u1 : u1);
                out.vertex(x0, -height / 2, z0, tu0, 0, tint);
                out.vertex(x1, -height / 2, z1, tu1, 0, tint);
                out.vertex(x1, height / 2, z1, tu1, 1, tint);
                out.vertex(x0, height / 2, z0, tu0, 1, tint);
            }
        }
    }

    private static void text(EffectScene.Builder scene, String text, EffectPoint at, float t, float size, int color, float tilt) {
        scene.text(text, (float) at.x(), (float) at.y(), (float) at.z(), t, size, color, tilt);
    }

    private static int argb(int rgb, float alpha) {
        return (int) (alpha * 255) << 24 | rgb & 0xFFFFFF;
    }
}
