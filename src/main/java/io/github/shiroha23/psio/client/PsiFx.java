package io.github.shiroha23.psio.client;

import net.minecraft.world.level.Level;
import vazkii.psi.client.fx.SparkleParticleData;
import vazkii.psi.client.fx.WispParticleData;

/**
 * Psi's sparkle and wisp particles. Psi 1.21.1-110 dropped its global proxy, so the particle options are spawned
 * directly. Only call these on the client side.
 */
public final class PsiFx {

    /** Sparkle with an explicit motion; {@code age} scales its lifetime. */
    public static void sparkle(Level level, double x, double y, double z, float r, float g, float b,
                               float motionX, float motionY, float motionZ, float size, int age) {
        level.addParticle(new SparkleParticleData(size, r, g, b, age, motionX, motionY, motionZ), x, y, z, motionX, motionY, motionZ);
    }

    /** Wisp with an explicit motion; {@code maxAgeMul} scales its lifetime. */
    public static void wisp(Level level, double x, double y, double z, float r, float g, float b, float size,
                            float motionX, float motionY, float motionZ, float maxAgeMul) {
        level.addParticle(new WispParticleData(size, r, g, b, maxAgeMul), x, y, z, motionX, motionY, motionZ);
    }

    private PsiFx() {
    }
}
