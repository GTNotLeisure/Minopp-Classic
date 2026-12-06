package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.hfstudio.minopp.render.EffectMesh.VertexSink;

public class Dice {
    private Dice() {
    }

    public static final int FPS = 60;
    private static final int SUBSTEPS = 8, MAX_FRAMES = FPS * 4;
    private static final double GRAVITY = -14, RESTITUTION = 0.38, FRICTION = 0.5;
    private static final double TABLE_CENTER = 1.5, TABLE_REACH = 1.2;


    private static class Poly {

        private final double[][] v;
        private final int[][] faces;
        private final double[][] normals;

        private final int[] values;
        private final boolean vertexValues;
        private final double inradius;

        private double[][][] uv;

        private Poly(double[][] v, int[][] faces, double[][] normals, int[] values, boolean vertexValues, double inradius) {
            this.v = v;
            this.faces = faces;
            this.normals = normals;
            this.values = values;
            this.vertexValues = vertexValues;
            this.inradius = inradius;
        }


        private double[] upFor(int result) {
            for (int i = 0; i < values.length; i++) {
                if (values[i] == result) return vertexValues ? v[i] : normals[i];
            }
            return vertexValues ? v[0] : normals[0];
        }
    }

    private static final Map<Integer, Poly> POLYS = new HashMap<>();

    private static Poly poly(int sides) {
        return POLYS.computeIfAbsent(sides, s -> {
            Poly p = build(s);
            if (s == 4) matchD4(p);
            p.uv = atlasUv(s, p);
            return p;
        });
    }

    // the face art of each die, one tile per number (the D4: one per face) in rows of COLS
    private static int cols(int sides) {
        return switch (sides) {
            case 4 -> 2;
            case 6 -> 3;
            case 8, 12 -> 4;
            default -> 5;
        };
    }

    private static int tiles(int sides) {
        return sides;
    }

    private static int rows(int sides) {
        return (tiles(sides) + cols(sides) - 1) / cols(sides);
    }


    private static final int[][] D4_TILES = {{2, 1, 3}, {3, 1, 4}, {2, 3, 4}, {2, 4, 1}};

    private static int d4Tile(Poly p, int[] face) {
        for (int t = 0; t < D4_TILES.length; t++) {
            int hit = 0;
            for (int i : face) for (int n : D4_TILES[t]) if (p.values[i] == n) hit++;
            if (hit == 3) return t;
        }
        return 0;
    }

    private static int vertexWith(Poly p, int[] face, int value) {
        for (int i : face) if (p.values[i] == value) return i;
        return face[0];
    }

    // numbers the corners so that every face reads like its art, not mirrored
    private static void matchD4(Poly p) {
        int[][] perms = {{1, 2, 3, 4}, {1, 2, 4, 3}, {1, 3, 2, 4}, {1, 3, 4, 2}, {1, 4, 2, 3},
                {1, 4, 3, 2}};
        for (int[] perm : perms) {
            System.arraycopy(perm, 0, p.values, 0, 4);
            boolean ok = true;
            for (int f = 0; f < p.faces.length && ok; f++) {
                int[] face = p.faces[f];
                int[] tile = D4_TILES[d4Tile(p, face)];
                double[] c = centroid(p, face);
                double[] up = sub(p.v[vertexWith(p, face, tile[0])], c);
                double[] right = cross(up, p.normals[f]);
                ok = dot(sub(p.v[vertexWith(p, face, tile[2])], c), right)
                        > dot(sub(p.v[vertexWith(p, face, tile[1])], c), right);
            }
            if (ok) return;
        }
    }

    private static double[] centroid(Poly p, int[] face) {
        double[] c = new double[3];
        for (int i : face) for (int k = 0; k < 3; k++) c[k] += p.v[i][k] / face.length;
        return c;
    }

    // each face is laid on its tile with one corner up (an edge for the D6) and stretched to the tile's bounds,
    // which is how the art was cut
    private static double[][][] atlasUv(int sides, Poly p) {
        int cols = cols(sides), rows = rows(sides);
        double[][][] out = new double[p.faces.length][][];
        for (int f = 0; f < p.faces.length; f++) {
            int[] face = p.faces[f];
            double[] c = centroid(p, face);
            double[][] local = new double[face.length][2];
            int tile;
            if (sides == 4) {
                tile = d4Tile(p, face);
                int[] corners = D4_TILES[tile];
                for (int k = 0; k < face.length; k++) {
                    int value = p.values[face[k]];
                    local[k] = value == corners[0] ? new double[]{0.5, 0.03}
                            : value == corners[1] ? new double[]{0.03, 0.97} : new double[]{0.97, 0.97};
                }
            } else {
                tile = p.values[f] - 1;
                double[] top = sides == 6 ? mid(p.v[face[0]], p.v[face[1]]) : p.v[face[0]];
                double[] up = norm(sub(top, c));
                double[] right = cross(up, p.normals[f]);
                double minX = 9, maxX = -9, minY = 9, maxY = -9;
                for (int k = 0; k < face.length; k++) {
                    double[] d = sub(p.v[face[k]], c);
                    local[k] = new double[]{dot(d, right), dot(d, up)};
                    minX = Math.min(minX, local[k][0]);
                    maxX = Math.max(maxX, local[k][0]);
                    minY = Math.min(minY, local[k][1]);
                    maxY = Math.max(maxY, local[k][1]);
                }
                for (double[] l : local) {
                    l[0] = 0.015 + 0.97 * (l[0] - minX) / (maxX - minX);
                    l[1] = 0.015 + 0.97 * (maxY - l[1]) / (maxY - minY);
                }
            }
            out[f] = new double[face.length][];
            for (int k = 0; k < face.length; k++) {
                out[f][k] = new double[]{(tile % cols + local[k][0]) / cols, (tile / cols + local[k][1]) / rows};
            }
        }
        return out;
    }

    private static double[] mid(double[] a, double[] b) {
        return new double[]{(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2};
    }

    private static Poly build(int sides) {
        double p = (1 + Math.sqrt(5)) / 2, ip = 1 / p;
        return switch (sides) {
            case 4 -> make(
                    new double[][]{{1, 1, 1}, {1, -1, -1}, {-1, 1, -1}, {-1, -1, 1}},
                    new double[][]{{-1, -1, -1}, {-1, 1, 1}, {1, -1, 1}, {1, 1, -1}},
                    true);
            case 6 -> make(cube(), axes(), false);
            case 8 -> make(axes(), cube(), false);
            case 12 -> make(dodeca(p, ip), dualOfDodeca(p), false);
            default -> make(icosa(p), dualOfIcosa(p, ip), false);
        };
    }

    private static double[][] cube() {
        List<double[]> out = new ArrayList<>();
        for (int x = -1; x <= 1; x += 2)
            for (int y = -1; y <= 1; y += 2) for (int z = -1; z <= 1; z += 2) out.add(new double[]{x, y, z});
        return out.toArray(new double[0][]);
    }

    private static double[][] axes() {
        return new double[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    }

    private static double[][] icosa(double p) {
        List<double[]> out = new ArrayList<>();
        for (int a = -1; a <= 1; a += 2)
            for (int b = -1; b <= 1; b += 2) {
                out.add(new double[]{0, a, b * p});
                out.add(new double[]{a, b * p, 0});
                out.add(new double[]{b * p, 0, a});
            }
        return out.toArray(new double[0][]);
    }

    // face directions: the vertices of the dual solid, in the matching orientation
    private static double[][] dualOfDodeca(double p) {
        List<double[]> out = new ArrayList<>();
        for (int a = -1; a <= 1; a += 2)
            for (int b = -1; b <= 1; b += 2) {
                out.add(new double[]{0, a * p, b});
                out.add(new double[]{a * p, b, 0});
                out.add(new double[]{a, 0, b * p});
            }
        return out.toArray(new double[0][]);
    }

    private static double[][] dualOfIcosa(double p, double ip) {
        List<double[]> out = new ArrayList<>();
        Collections.addAll(out, cube());
        for (int a = -1; a <= 1; a += 2)
            for (int b = -1; b <= 1; b += 2) {
                out.add(new double[]{a * ip, 0, b * p});
                out.add(new double[]{0, a * p, b * ip});
                out.add(new double[]{a * p, b * ip, 0});
            }
        return out.toArray(new double[0][]);
    }

    private static double[][] dodeca(double p, double ip) {
        List<double[]> out = new ArrayList<>();
        Collections.addAll(out, cube());
        for (int a = -1; a <= 1; a += 2)
            for (int b = -1; b <= 1; b += 2) {
                out.add(new double[]{0, a * ip, b * p});
                out.add(new double[]{a * ip, b * p, 0});
                out.add(new double[]{a * p, 0, b * ip});
            }
        return out.toArray(new double[0][]);
    }

    // each face is the set of vertices furthest along its normal, sorted around the normal
    private static Poly make(double[][] verts, double[][] normals, boolean vertexValues) {
        double[][] v = new double[verts.length][];
        for (int i = 0; i < verts.length; i++) v[i] = norm(verts[i]);
        double[][] n = new double[normals.length][];
        for (int i = 0; i < normals.length; i++) n[i] = norm(normals[i]);
        int[][] faces = new int[n.length][];
        double inradius = 1;
        for (int f = 0; f < n.length; f++) {
            double max = -9;
            for (double[] x : v) max = Math.max(max, dot(x, n[f]));
            inradius = Math.min(inradius, max);
            List<Integer> ids = new ArrayList<>();
            for (int i = 0; i < v.length; i++) if (dot(v[i], n[f]) > max - 1e-6) ids.add(i);
            double[] c = new double[3];
            for (int i : ids) for (int k = 0; k < 3; k++) c[k] += v[i][k] / ids.size();
            double[] u = norm(sub(v[ids.get(0)], c)), w = cross(n[f], u);
            ids.sort((a, b) -> {
                double[] da = sub(v[a], c), db = sub(v[b], c);
                return Double.compare(Math.atan2(dot(da, w), dot(da, u)), Math.atan2(dot(db, w), dot(db, u)));
            });
            faces[f] = ids.stream()
                    .mapToInt(Integer::intValue)
                    .toArray();
        }
        int[] values = new int[vertexValues ? v.length : n.length];
        if (vertexValues) {
            for (int i = 0; i < values.length; i++) values[i] = i + 1;
        } else {
            // opposite faces add up to sides + 1, as on real dice
            int next = 1, total = n.length;
            for (int f = 0; f < total; f++) {
                if (values[f] != 0) continue;
                values[f] = next;
                for (int g = 0; g < total; g++) {
                    if (g != f && values[g] == 0 && dot(n[f], n[g]) < -0.999) values[g] = total + 1 - next;
                }
                next++;
            }
        }
        return new Poly(v, faces, n, values, vertexValues, inradius);
    }


    public static class Roll {

        private final int sides, result;
        private final List<double[]> pos = new ArrayList<>();
        private final List<double[]> rot = new ArrayList<>();
        private final List<Integer> bounces = new ArrayList<>();
        private int settleEnd;

        private Roll(int sides, int result) {
            this.sides = sides;
            this.result = result;
        }

        public int sides() {
            return sides;
        }

        public int result() {
            return result;
        }

        public double settledSeconds() {
            return settleEnd / (double) FPS;
        }

        public long landingMillis() {
            return settleEnd * 1000L / FPS;
        }

        public int bounceCount() {
            return bounces.size();
        }

        public int bounce(int index) {
            return bounces.get(index);
        }

        public Point position(int frame) {
            double[] p = pos.get(frame);
            return new Point(p[0], p[1], p[2]);
        }

        public int frames() {
            return pos.size();
        }
    }


    public static Roll simulate(int sides, int result, long seed, double[] start, double[] target, double floor, double r) {
        Poly poly = poly(sides);
        Roll roll = new Roll(sides, result);
        double[] q = fly(roll, poly.v, 0.36, seed, start, target, floor, r);
        int down = 0;
        for (int f = 1; f < poly.normals.length; f++) {
            if (rotate(q, poly.normals[f])[1] < rotate(q, poly.normals[down])[1]) down = f;
        }
        q = settle(roll, q, rotate(q, poly.normals[down]), floor + r * poly.inradius);
        // Rotate the face labels by a solid symmetry to preserve the simulated pose.
        double[] localUp = rotate(conj(q), new double[]{0, 1, 0});
        double[][] features = poly.vertexValues ? poly.v : poly.normals;
        double[] top = features[0];
        for (double[] f : features) if (dot(f, localUp) > dot(top, localUp)) top = f;
        turnArt(roll, symmetry(poly, poly.upFor(result), top));
        return roll;
    }


    public static Roll simulateCoin(boolean topUp, long seed, double[] start, double[] target, double floor, double r,
                                    double thickness) {
        Roll roll = new Roll(2, topUp ? 1 : 2);
        double h = thickness / 2 / r;
        int seg = 16;
        double[][] rim = new double[seg * 2][];
        for (int i = 0; i < seg; i++) {
            double a = Math.PI * 2 * i / seg;
            rim[i * 2] = new double[]{Math.cos(a), h, Math.sin(a)};
            rim[i * 2 + 1] = new double[]{Math.cos(a), -h, Math.sin(a)};
        }
        double[] q = fly(roll, rim, 0.3, seed, start, target, floor, r);
        boolean up = rotate(q, new double[]{0, 1, 0})[1] >= 0;
        q = settle(roll, q, rotate(q, new double[]{0, up ? -1 : 1, 0}), floor + thickness / 2);
        if (up != topUp) turnArt(roll, axisAngle(new double[]{1, 0, 0}, Math.PI));
        return roll;
    }

    private static void turnArt(Roll roll, double[] s) {
        roll.rot.replaceAll(a -> mul(a, s));
    }


    private static double[] fly(Roll roll, double[][] shape, double inertia, long seed, double[] start, double[] target,
                                double floor, double r) {
        Random rnd = new Random(seed);
        double flight = 0.42 + rnd.nextDouble() * 0.12;
        double[] x = start.clone();
        double[] v = {(target[0] - start[0]) / flight * 0.62, 0, (target[2] - start[2]) / flight * 0.62};
        v[1] = (floor + r - start[1] - 0.5 * GRAVITY * flight * flight) / flight;
        double[] q = norm4(
                new double[]{rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()});
        // a throw rolls forwards off the fingers, with some wobble
        double[] forward = cross(new double[]{0, 1, 0}, v);
        double roll0 = (0.5 + rnd.nextDouble() * 0.4) / r;
        double[] w = {forward[0] * roll0 + rnd.nextGaussian() * 4, rnd.nextGaussian() * 4,
                forward[2] * roll0 + rnd.nextGaussian() * 4};
        double[][] pts = new double[shape.length][];
        for (int i = 0; i < shape.length; i++)
            pts[i] = new double[]{shape[i][0] * r, shape[i][1] * r, shape[i][2] * r};
        double iinv = 1 / (inertia * r * r);
        double dt = 1.0 / (FPS * SUBSTEPS);
        ContactWork work = new ContactWork(shape.length);
        double[] spin = new double[4];
        double[] rotation = new double[4];
        int still = 0, lastHit = -99;
        for (int frame = 0; frame < MAX_FRAMES; frame++) {
            boolean touching = false;
            double hit = 0;
            for (int sub = 0; sub < SUBSTEPS; sub++) {
                v[1] += GRAVITY * dt;
                int contacts = 0;
                for (double[] p : pts) {
                    double[] arm = work.arms[contacts];
                    rotate(q, p, arm);
                    if (x[1] + arm[1] < floor + 0.002) contacts++;
                }
                if (contacts > 0) {
                    touching = true;
                    hit = Math.max(hit, contact(work, contacts, v, w, iinv));
                }
                for (int k = 0; k < 3; k++) x[k] += v[k] * dt;
                rotation[0] = 0;
                rotation[1] = w[0];
                rotation[2] = w[1];
                rotation[3] = w[2];
                mul(rotation, q, spin);
                for (int k = 0; k < 4; k++) rotation[k] = q[k] + spin[k] * dt / 2;
                norm4(rotation, q);
                double deepest = 0;
                for (double[] p : pts) {
                    rotate(q, p, work.rotated);
                    deepest = Math.max(deepest, floor - x[1] - work.rotated[1]);
                }
                x[1] += deepest;
                keepOnTable(x, v);
            }
            if (touching) {
                for (int k = 0; k < 3; k++) w[k] *= 0.97;
            }
            if (hit > 0.45 && frame - lastHit > 5) {
                roll.bounces.add(frame);
                lastHit = frame;
            }
            roll.pos.add(x.clone());
            roll.rot.add(q.clone());
            still = touching && Math.sqrt(dot(v, v)) < 0.04 && Math.sqrt(dot(w, w)) < 0.6 ? still + 1 : 0;
            if (still > 10) break;
        }
        return q;
    }

    private static class ContactWork {

        private final double[][] arms;
        private final double[] jn, jx, jz, bounce;
        private final double[] rotated = new double[3];

        private ContactWork(int capacity) {
            arms = new double[capacity][3];
            jn = new double[capacity];
            jx = new double[capacity];
            jz = new double[capacity];
            bounce = new double[capacity];
        }
    }

    // sequential impulses on the corners touching the table; returns the hardest impact speed
    private static double contact(ContactWork work, int n, double[] v, double[] w, double iinv) {
        double[][] arms = work.arms;
        double[] jn = work.jn, jx = work.jx, jz = work.jz, bounce = work.bounce;
        Arrays.fill(jn, 0, n, 0);
        Arrays.fill(jx, 0, n, 0);
        Arrays.fill(jz, 0, n, 0);
        double impact = 0;
        for (int i = 0; i < n; i++) {
            double[] a = arms[i];
            double vn = v[1] + (w[2] * a[0] - w[0] * a[2]);
            impact = Math.max(impact, -vn);
            bounce[i] = vn < -0.6 ? -RESTITUTION * vn : 0;
        }
        for (int it = 0; it < 8; it++) {
            for (int i = 0; i < n; i++) {
                double[] a = arms[i];
                double vy = v[1] + (w[2] * a[0] - w[0] * a[2]);
                double dj = (bounce[i] - vy) / (1 + iinv * (a[0] * a[0] + a[2] * a[2]));
                double nj = Math.max(0, jn[i] + dj);
                push(v, w, a, 0, nj - jn[i], 0, iinv);
                jn[i] = nj;
                double limit = FRICTION * jn[i];
                double vx = v[0] + (w[1] * a[2] - w[2] * a[1]);
                nj = Math.max(-limit, Math.min(limit, jx[i] - vx / (1 + iinv * (a[1] * a[1] + a[2] * a[2]))));
                push(v, w, a, nj - jx[i], 0, 0, iinv);
                jx[i] = nj;
                double vz = v[2] + (w[0] * a[1] - w[1] * a[0]);
                nj = Math.max(-limit, Math.min(limit, jz[i] - vz / (1 + iinv * (a[0] * a[0] + a[1] * a[1]))));
                push(v, w, a, 0, 0, nj - jz[i], iinv);
                jz[i] = nj;
            }
        }
        return impact;
    }

    private static void push(double[] v, double[] w, double[] arm, double px, double py, double pz, double iinv) {
        v[0] += px;
        w[0] += (arm[1] * pz - arm[2] * py) * iinv;
        v[1] += py;
        w[1] += (arm[2] * px - arm[0] * pz) * iinv;
        v[2] += pz;
        w[2] += (arm[0] * py - arm[1] * px) * iinv;
    }

    // Constrain the roll to the table rim.
    private static void keepOnTable(double[] x, double[] v) {
        double dx = x[0] - TABLE_CENTER, dz = x[2] - TABLE_CENTER, d = Math.sqrt(dx * dx + dz * dz);
        if (d < TABLE_REACH) return;
        double out = (v[0] * dx + v[2] * dz) / d;
        if (out <= 0) return;
        v[0] -= 1.4 * out * dx / d;
        v[2] -= 1.4 * out * dz / d;
    }

    // the last few degrees onto the face it lies nearest to, falling faster as it goes
    private static double[] settle(Roll roll, double[] q, double[] down, double restY) {
        double[] fix = fromTo(down, new double[]{0, -1, 0});
        double angle = 2 * Math.acos(Math.min(1, Math.abs(fix[0])));
        double[] q1 = mul(fix, q);
        double[] from = roll.pos.get(roll.frames() - 1);
        int n = 2 + (int) (angle * 14);
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n, e = t * t;
            roll.pos.add(new double[]{from[0], from[1] + (restY - from[1]) * e, from[2]});
            roll.rot.add(slerp(q, q1, e));
        }
        roll.settleEnd = roll.frames();
        return q1;
    }


    private static double[] symmetry(Poly p, double[] from, double[] to) {
        double[] a = p.v[0];
        int k = 1;
        while (Math.abs(dot(a, p.v[k])) > 0.99) k++;
        double ab = dot(a, p.v[k]);
        double[][] f1 = frame(a, p.v[k]);
        for (double[] vi : p.v)
            for (double[] vj : p.v) {
                if (Math.abs(dot(vi, vj) - ab) > 1e-6) continue;
                double[][] f2 = frame(vi, vj);
                double[][] m = new double[3][3];
                for (int r = 0; r < 3; r++)
                    for (int c = 0; c < 3; c++) {
                        for (int e = 0; e < 3; e++) m[r][c] += f2[e][r] * f1[e][c];
                    }
                double[] moved = apply(m, from);
                if (Math.sqrt(dot(sub(moved, to), sub(moved, to))) > 1e-6 || !onto(p, m)) continue;
                return quat(m);
            }
        return new double[]{1, 0, 0, 0};
    }

    private static double[][] frame(double[] a, double[] b) {
        double[] e1 = norm(sub(b, new double[]{a[0] * dot(a, b), a[1] * dot(a, b), a[2] * dot(a, b)}));
        return new double[][]{a, e1, cross(a, e1)};
    }

    private static double[] apply(double[][] m, double[] v) {
        return new double[]{m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
                m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2], m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2]};
    }

    private static boolean onto(Poly p, double[][] m) {
        for (double[] v : p.v) {
            double[] u = apply(m, v);
            boolean found = false;
            for (double[] w : p.v)
                if (Math.abs(dot(u, w) - 1) < 1e-6) {
                    found = true;
                    break;
                }
            if (!found) return false;
        }
        return true;
    }

    private static double[] quat(double[][] m) {
        double tr = m[0][0] + m[1][1] + m[2][2];
        if (tr > 0) {
            double s = Math.sqrt(tr + 1) * 2;
            return norm4(
                    new double[]{s / 4, (m[2][1] - m[1][2]) / s, (m[0][2] - m[2][0]) / s, (m[1][0] - m[0][1]) / s});
        }
        if (m[0][0] > m[1][1] && m[0][0] > m[2][2]) {
            double s = Math.sqrt(1 + m[0][0] - m[1][1] - m[2][2]) * 2;
            return norm4(
                    new double[]{(m[2][1] - m[1][2]) / s, s / 4, (m[0][1] + m[1][0]) / s, (m[0][2] + m[2][0]) / s});
        }
        if (m[1][1] > m[2][2]) {
            double s = Math.sqrt(1 + m[1][1] - m[0][0] - m[2][2]) * 2;
            return norm4(
                    new double[]{(m[0][2] - m[2][0]) / s, (m[0][1] + m[1][0]) / s, s / 4, (m[1][2] + m[2][1]) / s});
        }
        double s = Math.sqrt(1 + m[2][2] - m[0][0] - m[1][1]) * 2;
        return norm4(new double[]{(m[1][0] - m[0][1]) / s, (m[0][2] + m[2][0]) / s, (m[1][2] + m[2][1]) / s, s / 4});
    }

    private static final int COIN_SEGMENTS = 24;
    private static final double[][] COIN_RIM = coinRim();
    private static final double[][] COIN_NORMALS = coinNormals();
    private static final double[][] COIN_FACE_NORMALS = {{0, 1, 0}, {0, -1, 0}};

    private static double[][] coinRim() {
        double[][] rim = new double[COIN_SEGMENTS + 1][2];
        for (int i = 0; i <= COIN_SEGMENTS; i++) {
            double angle = Math.PI * 2 * i / COIN_SEGMENTS;
            rim[i][0] = Math.cos(angle);
            rim[i][1] = Math.sin(angle);
        }
        return rim;
    }

    private static double[][] coinNormals() {
        double[][] normals = new double[COIN_SEGMENTS][3];
        for (int i = 0; i < COIN_SEGMENTS; i++) {
            double a0 = Math.PI * 2 * i / COIN_SEGMENTS, a1 = Math.PI * 2 * (i + 1) / COIN_SEGMENTS;
            double angle = (a0 + a1) / 2;
            normals[i][0] = Math.cos(angle);
            normals[i][2] = Math.sin(angle);
        }
        return normals;
    }

    private static double[] pose(Roll roll, double seconds, double[] rotation) {
        double fi = Math.min(roll.frames() - 1, Math.max(0, seconds * FPS));
        int i0 = (int) fi, i1 = Math.min(roll.frames() - 1, i0 + 1);
        double f = fi - i0;
        double[] a = roll.pos.get(i0), b = roll.pos.get(i1);
        slerp(roll.rot.get(i0), roll.rot.get(i1), f, rotation);
        return new double[]{a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f};
    }


    public record Point(double x, double y, double z) {
    }

    public record Badge(String texture, int columns, int rows, int tile, float aspect, float turn, boolean triangle) {
    }

    private static final double[] LIGHT = norm(new double[]{.35, 1, .25});

    public static Point position(Roll roll, double seconds) {
        double[] at = pose(roll, seconds, new double[4]);
        return new Point(at[0], at[1], at[2]);
    }

    public static EffectMesh mesh(Roll roll, double seconds, double radius, float alpha) {
        Poly poly = poly(roll.sides);
        double[] q = new double[4], at = pose(roll, seconds, q);
        EffectMesh.Builder mesh = new EffectMesh.Builder();
        VertexSink out = mesh.vertices("minopp:textures/fx/dice_d" + roll.sides + ".png", true);
        for (int f = 0; f < poly.faces.length; f++) {
            int[] face = poly.faces[f];
            double[][] uv = poly.uv[f];
            int g = (int) (255 * (.6 + .4 * Math.max(0, dot(rotate(q, poly.normals[f]), LIGHT))));
            int color = (int) (alpha * 255) << 24 | g << 16 | g << 8 | g;
            for (int k = 1; k + 1 < face.length; k++) {
                vertex(out, poly.v[face[0]], uv[0], q, at, radius, color);
                vertex(out, poly.v[face[k]], uv[k], q, at, radius, color);
                vertex(out, poly.v[face[k + 1]], uv[k + 1], q, at, radius, color);
                vertex(out, poly.v[face[k + 1]], uv[k + 1], q, at, radius, color);
            }
        }
        return mesh.build();
    }

    public static EffectMesh coin(Roll roll, double seconds, double radius, double thickness,
                                  String top, String bottom, int rimRgb, float alpha) {
        double[] q = new double[4], at = pose(roll, seconds, q);
        double h = thickness / 2 / radius;
        EffectMesh.Builder mesh = new EffectMesh.Builder();
        VertexSink rim = mesh.vertices(null, true);
        for (int i = 0; i < COIN_SEGMENTS; i++) {
            double[] start = COIN_RIM[i], end = COIN_RIM[i + 1];
            int color = (int) (alpha * 255) << 24 | shade(rimRgb, .55 + .45 * Math.max(0, dot(rotate(q, COIN_NORMALS[i]), LIGHT)));
            vertex(rim, start[0], -h, start[1], 0, 0, q, at, radius, color);
            vertex(rim, end[0], -h, end[1], 0, 0, q, at, radius, color);
            vertex(rim, end[0], h, end[1], 0, 0, q, at, radius, color);
            vertex(rim, start[0], h, start[1], 0, 0, q, at, radius, color);
        }
        for (int side = 0; side < 2; side++) {
            VertexSink out = mesh.vertices(side == 0 ? top : bottom, true);
            double y = side == 0 ? h : -h;
            int g = (int) (255 * (.6 + .4 * Math.max(0, dot(rotate(q, COIN_FACE_NORMALS[side]), LIGHT))));
            int color = (int) (alpha * 255) << 24 | g << 16 | g << 8 | g;
            for (int i = 0; i < COIN_SEGMENTS; i++) {
                vertex(out, 0, y, 0, .5, .5, q, at, radius, color);
                coinVertex(out, COIN_RIM[i], y, side, q, at, radius, color);
                coinVertex(out, COIN_RIM[i + 1], y, side, q, at, radius, color);
                coinVertex(out, COIN_RIM[i + 1], y, side, q, at, radius, color);
            }
        }
        return mesh.build();
    }

    private static void coinVertex(VertexSink out, double[] point, double y, int side, double[] q,
                                   double[] at, double radius, int color) {
        vertex(out, point[0], y, point[1], .5 + .5 * point[0] * (side == 0 ? 1 : -1), .5 + .5 * point[1], q, at, radius, color);
    }

    private static void vertex(VertexSink out, double[] point, double[] uv, double[] q, double[] at,
                               double radius, int color) {
        vertex(out, point[0], point[1], point[2], uv[0], uv[1], q, at, radius, color);
    }

    private static void vertex(VertexSink out, double x, double y, double z, double u, double v,
                               double[] q, double[] at, double radius, int color) {
        double rw = -q[1] * x - q[2] * y - q[3] * z;
        double rx = q[0] * x + q[2] * z - q[3] * y;
        double ry = q[0] * y - q[1] * z + q[3] * x;
        double rz = q[0] * z + q[1] * y - q[2] * x;
        out.vertex((float) (at[0] + (-rw * q[1] + rx * q[0] - ry * q[3] + rz * q[2]) * radius),
                (float) (at[1] + (-rw * q[2] + rx * q[3] + ry * q[0] - rz * q[1]) * radius),
                (float) (at[2] + (-rw * q[3] - rx * q[2] + ry * q[1] + rz * q[0]) * radius), (float) u, (float) v, color);
    }

    public static Badge badge(int sides, int result) {
        int tile = result - 1;
        float turn = 0;
        if (sides == 4) {
            outer:
            for (int t = 0; t < D4_TILES.length; t++)
                for (int k = 0; k < 3; k++)
                    if (D4_TILES[t][k] == result) {
                        tile = t;
                        turn = k == 0 ? 0 : k == 1 ? 120 : -120;
                        break outer;
                    }
        }
        return new Badge("minopp:textures/fx/dice_d" + sides + "_hud.png", cols(sides), rows(sides), tile,
                sides == 6 ? 1 : sides == 12 ? 1.04f : 1.13f, turn, sides == 4 || sides == 8 || sides == 20);
    }

    private static int shade(int rgb, double k) {
        int r = (int) Math.min(255, (rgb >> 16 & 255) * k), g = (int) Math.min(255, (rgb >> 8 & 255) * k),
                b = (int) Math.min(255, (rgb & 255) * k);
        return r << 16 | g << 8 | b;
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] add(double[] a, double[] b) {
        return new double[]{a[0] + b[0], a[1] + b[1], a[2] + b[2]};
    }

    private static double[] conj(double[] q) {
        return new double[]{q[0], -q[1], -q[2], -q[3]};
    }

    private static double[] sub(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] norm(double[] a) {
        double l = Math.sqrt(dot(a, a));
        return l < 1e-12 ? new double[]{0, 1, 0} : new double[]{a[0] / l, a[1] / l, a[2] / l};
    }

    private static double[] norm4(double[] q) {
        double[] out = new double[4];
        norm4(q, out);
        return out;
    }

    private static void norm4(double[] q, double[] out) {
        double l = Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3]);
        for (int i = 0; i < 4; i++) out[i] = q[i] / l;
    }

    private static double[] mul(double[] a, double[] b) {
        double[] out = new double[4];
        mul(a, b, out);
        return out;
    }

    private static void mul(double[] a, double[] b, double[] out) {
        out[0] = a[0] * b[0] - a[1] * b[1] - a[2] * b[2] - a[3] * b[3];
        out[1] = a[0] * b[1] + a[1] * b[0] + a[2] * b[3] - a[3] * b[2];
        out[2] = a[0] * b[2] - a[1] * b[3] + a[2] * b[0] + a[3] * b[1];
        out[3] = a[0] * b[3] + a[1] * b[2] - a[2] * b[1] + a[3] * b[0];
    }

    private static double[] axisAngle(double[] axis, double angle) {
        double s = Math.sin(angle / 2);
        return new double[]{Math.cos(angle / 2), axis[0] * s, axis[1] * s, axis[2] * s};
    }

    private static double[] rotate(double[] q, double[] v) {
        double[] out = new double[3];
        rotate(q, v, out);
        return out;
    }

    private static void rotate(double[] q, double[] v, double[] out) {
        double rw = q[0] * 0 - q[1] * v[0] - q[2] * v[1] - q[3] * v[2];
        double rx = q[0] * v[0] + q[1] * 0 + q[2] * v[2] - q[3] * v[1];
        double ry = q[0] * v[1] - q[1] * v[2] + q[2] * 0 + q[3] * v[0];
        double rz = q[0] * v[2] + q[1] * v[1] - q[2] * v[0] + q[3] * 0;
        double w = q[0], x = -q[1], y = -q[2], z = -q[3];
        out[0] = rw * x + rx * w + ry * z - rz * y;
        out[1] = rw * y - rx * z + ry * w + rz * x;
        out[2] = rw * z + rx * y - ry * x + rz * w;
    }

    private static double[] fromTo(double[] a, double[] b) {
        double d = dot(a, b);
        if (d > 0.99999) return new double[]{1, 0, 0, 0};
        if (d < -0.99999) return axisAngle(
                norm(cross(a, Math.abs(a[0]) < 0.9 ? new double[]{1, 0, 0} : new double[]{0, 0, 1})),
                Math.PI);
        double[] c = cross(a, b);
        return norm4(new double[]{1 + d, c[0], c[1], c[2]});
    }

    private static double[] slerp(double[] a, double[] b, double t) {
        double[] out = new double[4];
        slerp(a, b, t, out);
        return out;
    }

    private static void slerp(double[] a, double[] b, double t, double[] out) {
        double d = a[0] * b[0] + a[1] * b[1] + a[2] * b[2] + a[3] * b[3];
        boolean negate = d < 0;
        if (negate) d = -d;
        if (d > 0.9995) {
            for (int i = 0; i < 4; i++) {
                double component = negate ? -b[i] : b[i];
                out[i] = a[i] + (component - a[i]) * t;
            }
            norm4(out, out);
            return;
        }
        double th = Math.acos(d), s = Math.sin(th);
        double wa = Math.sin((1 - t) * th) / s, wb = Math.sin(t * th) / s;
        for (int i = 0; i < 4; i++) out[i] = a[i] * wa + (negate ? -b[i] : b[i]) * wb;
    }
}
