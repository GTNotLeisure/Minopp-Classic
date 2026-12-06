package com.hfstudio.minopp.render;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import com.hfstudio.minopp.render.EffectFrame.Camera;
import com.hfstudio.minopp.render.TableFx.Particles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

public class TableEffectPlatform {
    @FunctionalInterface
    public interface ParticleEmitter {
        void spawn(double x, double y, double z, double vx, double vy, double vz);
    }

    private static final Map<String, ParticleEmitter> PARTICLES = new HashMap<>();

    static {
        register("largesmoke", ParticleTypes.LARGE_SMOKE);
        register("portal", ParticleTypes.PORTAL);
        register("fireworksSpark", ParticleTypes.FIREWORK);
        register("lava", ParticleTypes.LAVA);
        register("happyVillager", ParticleTypes.HAPPY_VILLAGER);
        register("witchMagic", ParticleTypes.WITCH);
        register("note", ParticleTypes.NOTE);
        register("heart", ParticleTypes.HEART);
        register("angryVillager", ParticleTypes.ANGRY_VILLAGER);
        register("crit", ParticleTypes.CRIT);
        register("cloud", ParticleTypes.CLOUD);
        register("flame", ParticleTypes.FLAME);
        register("largeexplode", ParticleTypes.EXPLOSION);
    }

    private TableEffectPlatform() {
    }

    public static void register(String name, ParticleOptions options) {
        Objects.requireNonNull(options, "options");
        register(name, (x, y, z, vx, vy, vz) -> Minecraft.getInstance().level.addParticle(options, x, y, z, vx, vy, vz));
    }

    public static void register(String name, ParticleEmitter emitter) {
        PARTICLES.put(Objects.requireNonNull(name, "name"), Objects.requireNonNull(emitter, "emitter"));
    }

    public static Camera camera(BlockPos origin, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.getMainCamera();
        var at = mc.getCameraEntity().getEyePosition(partialTick);
        return new Camera(camera.getYRot(), camera.getXRot(), at.x - origin.getX(), at.y - origin.getY(), at.z - origin.getZ());
    }

    public static Particles particles(BlockPos origin) {
        return new Emitter(origin.immutable());
    }

    private record Emitter(BlockPos origin) implements Particles {
        @Override
        public boolean enabled() {
            return Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL;
        }

        @Override
        public void spawn(String name, double x, double y, double z, double vx, double vy, double vz) {
            ParticleEmitter particle = PARTICLES.get(name);
            if (particle != null) particle.spawn(
                    origin.getX() + x, origin.getY() + y, origin.getZ() + z, vx, vy, vz);
        }
    }
}
