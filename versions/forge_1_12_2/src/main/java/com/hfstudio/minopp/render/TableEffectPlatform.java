package com.hfstudio.minopp.render;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import com.hfstudio.minopp.render.EffectFrame.Camera;
import com.hfstudio.minopp.render.TableFx.Particles;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumParticleTypes;

public class TableEffectPlatform {
    @FunctionalInterface
    public interface ParticleEmitter {
        void spawn(double x, double y, double z, double vx, double vy, double vz);
    }

    private static final Map<String, ParticleEmitter> PARTICLES = new HashMap<>();

    static {
        register("largesmoke", EnumParticleTypes.SMOKE_LARGE);
        register("portal", EnumParticleTypes.PORTAL);
        register("fireworksSpark", EnumParticleTypes.FIREWORKS_SPARK);
        register("lava", EnumParticleTypes.LAVA);
        register("happyVillager", EnumParticleTypes.VILLAGER_HAPPY);
        register("witchMagic", EnumParticleTypes.SPELL_WITCH);
        register("note", EnumParticleTypes.NOTE);
        register("heart", EnumParticleTypes.HEART);
        register("angryVillager", EnumParticleTypes.VILLAGER_ANGRY);
        register("crit", EnumParticleTypes.CRIT);
        register("cloud", EnumParticleTypes.CLOUD);
        register("flame", EnumParticleTypes.FLAME);
        register("largeexplode", EnumParticleTypes.EXPLOSION_LARGE);
    }

    private TableEffectPlatform() {
    }

    public static void register(String name, EnumParticleTypes options) {
        Objects.requireNonNull(options, "options");
        register(name, (x, y, z, vx, vy, vz) -> Minecraft.getMinecraft().world.spawnParticle(options, x, y, z, vx, vy, vz));
    }

    public static void register(String name, ParticleEmitter emitter) {
        PARTICLES.put(Objects.requireNonNull(name, "name"), Objects.requireNonNull(emitter, "emitter"));
    }

    public static Camera camera(BlockPos origin, float partialTick) {
        Minecraft mc = Minecraft.getMinecraft();
        var camera = mc.getRenderManager();
        var at = mc.getRenderViewEntity().getPositionEyes(partialTick);
        return new Camera(camera.playerViewY, camera.playerViewX, at.x - origin.getX(),
                at.y - origin.getY(), at.z - origin.getZ());
    }

    public static Particles particles(BlockPos origin) {
        return new Emitter(origin.toImmutable());
    }

    private record Emitter(BlockPos origin) implements Particles {
        @Override
        public boolean enabled() {
            return Minecraft.getMinecraft().gameSettings.particleSetting != 2;
        }

        @Override
        public void spawn(String name, double x, double y, double z, double vx, double vy, double vz) {
            ParticleEmitter particle = PARTICLES.get(name);
            if (particle != null) particle.spawn(
                    origin.getX() + x, origin.getY() + y, origin.getZ() + z, vx, vy, vz);
        }
    }
}
