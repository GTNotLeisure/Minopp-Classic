package com.hfstudio.minopp.entity;

public class BotPose {
    public record Position(double x, double y, double z) {
    }

    public record Look(float yaw, float pitch) {
    }

    private BotPose() {
    }

    public static Position seat(int seat, int seats) {
        double angle = seat * Math.PI * 2 / Math.max(1, seats), x = Math.sin(angle), z = -Math.cos(angle);
        double scale = 1.5 / Math.max(Math.abs(x), Math.abs(z));
        double dx = x * scale, dz = z * scale, length = Math.max(1e-3, Math.hypot(dx, dz));
        return new Position(1.5 + dx + dx / length * .45, 0, 1.5 + dz + dz / length * .45);
    }

    public static Look look(double x, double eyeY, double z) {
        double dx = 1.5 - x, dy = 1 - eyeY, dz = 1.5 - z;
        return new Look((float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90,
                (float) (-Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180 / Math.PI));
    }

    public static boolean needsRecall(double x, double y, double z) {
        double dx = x - 1.5, dz = z - 1.5;
        boolean onTable = Math.abs(dx) < 1.5 && Math.abs(dz) < 1.5 && y > .5;
        return dx * dx + dz * dz > 25 || Math.abs(y) > 3 || onTable;
    }

    public static boolean suspend(double x, double y, double z) {
        double dx = x - 1.5, dz = z - 1.5;
        return dx * dx + dz * dz <= 3.5 * 3.5 && y >= -.2 && y <= .8;
    }
}
