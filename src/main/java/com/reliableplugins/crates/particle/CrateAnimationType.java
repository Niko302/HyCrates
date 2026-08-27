package com.reliableplugins.crates.particle;

import com.hypixel.hytale.protocol.Color;
import com.reliableplugins.crates.particle.impl.OrbitRingsAnimation;
import com.reliableplugins.crates.particle.impl.SphereAnimation;
import com.reliableplugins.crates.particle.impl.SpiralAnimation;

public enum CrateAnimationType {

    NONE,
    SPIRAL_STREAKS,
    SPHERE_RING,
    BOUNCY_RING
    ;

    public CrateAnimation create(ParticleSettings settings) {
        if (this == NONE) return null;

        Color color = settings != null ? settings.getColor() : new Color((byte) 255, (byte) 255, (byte) 255);

        return switch (this) {
            case SPIRAL_STREAKS -> new SpiralAnimation(color);
            case SPHERE_RING -> new SphereAnimation(color);
            case BOUNCY_RING -> new OrbitRingsAnimation(color);
            case NONE -> null;
        };
    }
}
