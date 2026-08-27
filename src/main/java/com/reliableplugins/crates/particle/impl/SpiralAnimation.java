package com.reliableplugins.crates.particle.impl;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.Color;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.ParticleUtil;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.reliableplugins.crates.particle.CrateAnimation;
import org.joml.Vector3d;

import java.util.List;

public class SpiralAnimation implements CrateAnimation {

    private final Color primaryColor;
    private final Color secondaryColor;

    // ===== CONFIG =====
    private static final int SAMPLES = 14;
    private static final int EMIT_PER_RENDER = 3;

    private static final double RADIUS = 0.55;
    private static final double HEIGHT = 1.60;
    private static final double TURNS = 1.25;
    private static final double ANGULAR_SPEED = 3.2;

    private static final float SCALE_BOTTOM = 1.6f;
    private static final float SCALE_TOP = 0.45f;

    // ===== STATE =====
    private int nextSampleIndex = 0;
    private long startNanos = -1L;
    private double lastBaseHash = Double.NaN;

    public SpiralAnimation(Color color) {
        this.primaryColor = color;
        this.secondaryColor = shiftHue(color, 15f);
    }

    public SpiralAnimation() {
        this(new Color((byte) 255, (byte) 120, (byte) 40));
    }

    @Override
    public void render(Store<EntityStore> store,
                       List<Ref<EntityStore>> viewers,
                       Vector3d base,
                       double t,
                       PlayerRef camera) {

        // Reset when used on a different crate position
        double baseHash = stableBaseHash(base);
        if (Double.isNaN(lastBaseHash) || baseHash != lastBaseHash) {
            lastBaseHash = baseHash;
            nextSampleIndex = 0;
            startNanos = System.nanoTime();
        }

        // Reset loop BEFORE emission (prevents stacked particles)
        if (nextSampleIndex >= SAMPLES) {
            nextSampleIndex = 0;
            startNanos = System.nanoTime();
        }

        if (startNanos < 0) {
            startNanos = System.nanoTime();
        }

        double seconds =
                (System.nanoTime() - startNanos) / 1_000_000_000.0;

        double phase = hashPhase(base);

        int toEmit = Math.min(
                EMIT_PER_RENDER,
                SAMPLES - nextSampleIndex
        );

        for (int i = 0; i < toEmit; i++) {

            // Reverse temporal order so motion is bottom → top
            int s = (SAMPLES - 1) - nextSampleIndex++;

            double u = (double) s / (SAMPLES - 1);

            double y = base.y + u * HEIGHT;

            double angle =
                    (u * TURNS * Math.PI * 2)
                            + (seconds * ANGULAR_SPEED)
                            + phase;

            double r = RADIUS * (1.0 - 0.25 * u);

            double x1 = base.x + Math.cos(angle) * r;
            double z1 = base.z + Math.sin(angle) * r;

            float scale = (float) (
                    SCALE_BOTTOM * Math.pow(1.0 - u, 1.4)
                            + SCALE_TOP * u
            );

            spawnStreak(store, viewers, x1, y, z1, angle, scale, primaryColor);

            double x2 = base.x + Math.cos(angle + Math.PI) * r;
            double z2 = base.z + Math.sin(angle + Math.PI) * r;

            spawnStreak(
                    store,
                    viewers,
                    x2,
                    y,
                    z2,
                    angle + Math.PI,
                    scale,
                    secondaryColor
            );
        }
    }

    private void spawnStreak(Store<EntityStore> store,
                             List<Ref<EntityStore>> viewers,
                             double x, double y, double z,
                             double angle,
                             float scale,
                             Color color) {

        float yaw = (float) Math.toDegrees(angle + Math.PI / 2);
        float pitch = (float) Math.toDegrees(Math.sin(angle) * 0.20);

        ParticleUtil.spawnParticleEffect(
                "Crate_Spiral_Streak",
                new Vector3d(x, y, z),
                yaw,
                pitch,
                0f,
                scale,
                color,
                viewers,
                store
        );
    }

    private static Color shiftHue(Color color, float hueDelta) {
        int r = color.red & 0xFF;
        int g = color.green & 0xFF;
        int b = color.blue & 0xFF;

        float[] hsb = java.awt.Color.RGBtoHSB(r, g, b, null);
        hsb[0] = (hsb[0] + hueDelta / 360f) % 1.0f;
        if (hsb[0] < 0) hsb[0] += 1.0f;

        int rgb = java.awt.Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]);
        return new Color(
                (byte) ((rgb >> 16) & 0xFF),
                (byte) ((rgb >> 8) & 0xFF),
                (byte) (rgb & 0xFF)
        );
    }

    private double hashPhase(Vector3d base) {
        long h = 1469598103934665603L;
        h ^= Double.doubleToLongBits(base.x);
        h *= 1099511628211L;
        h ^= Double.doubleToLongBits(base.y);
        h *= 1099511628211L;
        h ^= Double.doubleToLongBits(base.z);
        h *= 1099511628211L;
        return ((h & 0xFFFF) / (double) 0xFFFF) * Math.PI * 2;
    }

    private static double stableBaseHash(Vector3d base) {
        long h = 1469598103934665603L;
        h ^= Double.doubleToLongBits(base.x);
        h *= 1099511628211L;
        h ^= Double.doubleToLongBits(base.y);
        h *= 1099511628211L;
        h ^= Double.doubleToLongBits(base.z);
        h *= 1099511628211L;
        return (double) (h & 0xFFFFFFFFL);
    }
}
