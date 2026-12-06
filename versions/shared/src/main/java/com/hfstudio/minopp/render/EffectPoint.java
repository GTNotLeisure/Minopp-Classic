package com.hfstudio.minopp.render;

public record EffectPoint(double x, double y, double z) {
    public EffectPoint add(double dx, double dy, double dz) {
        return new EffectPoint(x + dx, y + dy, z + dz);
    }

    public static EffectPoint seat(int seat, int seats) {
        double angle = seat * Math.PI * 2 / Math.max(1, seats), dx = Math.sin(angle), dz = -Math.cos(angle);
        double scale = 1.5 / Math.max(Math.abs(dx), Math.abs(dz));
        return new EffectPoint(1.5 + dx * scale, .94, 1.5 + dz * scale);
    }

    public static EffectPoint head(int seat, int seats, double lift) {
        EffectPoint at = seat(seat, seats);
        double dx = at.x - 1.5, dz = at.z - 1.5, length = Math.max(1e-3, Math.hypot(dx, dz));
        return at.add(dx / length * .45, lift, dz / length * .45);
    }
}
