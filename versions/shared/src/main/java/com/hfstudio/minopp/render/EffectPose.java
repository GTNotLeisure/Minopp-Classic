package com.hfstudio.minopp.render;

import com.hfstudio.minopp.render.EffectMesh.VertexSink;

public class EffectPose {
    private final double[] matrix;

    public EffectPose() {
        matrix = new double[]{1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0};
    }

    private EffectPose(double[] matrix) {
        this.matrix = matrix;
    }

    public EffectPose copy() {
        return new EffectPose(matrix.clone());
    }

    public EffectPose translate(double x, double y, double z) {
        for (int i = 0; i < 3; i++) matrix[9 + i] += matrix[i] * x + matrix[3 + i] * y + matrix[6 + i] * z;
        return this;
    }

    public EffectPose scale(double x, double y, double z) {
        for (int i = 0; i < 3; i++) {
            matrix[i] *= x;
            matrix[3 + i] *= y;
            matrix[6 + i] *= z;
        }
        return this;
    }

    public EffectPose rotateX(double degrees) {
        return rotate(3, 6, degrees);
    }

    public EffectPose rotateY(double degrees) {
        return rotate(6, 0, degrees);
    }

    public EffectPose rotateZ(double degrees) {
        return rotate(0, 3, degrees);
    }

    private EffectPose rotate(int a, int b, double degrees) {
        double angle = Math.toRadians(degrees), c = Math.cos(angle), s = Math.sin(angle);
        for (int i = 0; i < 3; i++) {
            double x = matrix[a + i], y = matrix[b + i];
            matrix[a + i] = x * c + y * s;
            matrix[b + i] = y * c - x * s;
        }
        return this;
    }

    public VertexSink vertices(VertexSink out) {
        double[] m = matrix.clone();
        return (x, y, z, u, v, color) -> out.vertex((float) (m[9] + m[0] * x + m[3] * y + m[6] * z),
                (float) (m[10] + m[1] * x + m[4] * y + m[7] * z),
                (float) (m[11] + m[2] * x + m[5] * y + m[8] * z), u, v, color);
    }

    public static EffectPose at(EffectPoint at) {
        return new EffectPose().translate(at.x(), at.y(), at.z());
    }

    public static EffectPose billboard(EffectPoint at, EffectFrame frame, float pitchWeight, boolean mirrorBeforePitch) {
        EffectPose pose = at(at).rotateY(-frame.camera().yaw());
        if (mirrorBeforePitch) pose.scale(-1, 1, 1);
        pose.rotateX(frame.camera().pitch() * pitchWeight);
        if (!mirrorBeforePitch) pose.scale(-1, 1, 1);
        return pose;
    }
}
